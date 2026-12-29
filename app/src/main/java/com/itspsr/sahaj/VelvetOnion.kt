package com.itspsr.sahaj

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.util.zip.GZIPInputStream

/**
 * Real .onion support for Velvet Browser (v0.7.0) — honest routes only.
 *
 * A plain Android WebView cannot resolve .onion names (they are not DNS;
 * they only exist inside the Tor network). Velvet therefore fetches
 * .onion pages itself through a SOCKS5 proxy — Orbot running on the
 * phone exposes one at 127.0.0.1:9050 — and hands the bytes to the
 * WebView via shouldInterceptRequest. Domain names are resolved by Tor
 * (SOCKS5 remote DNS), never by the phone's DNS, so nothing leaks.
 *
 * Scope, honestly: HTTP GET pages + subresources (images/CSS/JS) work,
 * redirects are followed, gzip/chunked decoded. Form POSTs, WebSockets
 * and HTTPS-onion certificate validation are not supported in Velvet
 * Lite — for those, the user's own Velvet Onion server route remains.
 * Normal https sites never touch this code and load direct.
 */
object VelvetOnion {

    const val ORBOT_HOST = "127.0.0.1"
    const val ORBOT_PORT = 9050
    const val ORBOT_PACKAGE = "org.torproject.android"

    // ---------- pure address logic (unit-tested) ----------

    fun hostOf(url: String): String? = try {
        URI(url.trim()).host?.lowercase()
    } catch (_: Exception) {
        null
    }

    fun isOnionUrl(url: String): Boolean {
        val host = hostOf(url) ?: return false
        return host == "onion" || host.endsWith(".onion")
    }

    fun isOnionInput(input: String): Boolean {
        val t = input.trim().lowercase()
        val noScheme = t.removePrefix("https://").removePrefix("http://")
        val host = noScheme.substringBefore("/").substringBefore(":")
        return host.endsWith(".onion")
    }

    /**
     * Normalise address-bar input: .onion -> http:// (Tor provides the
     * encryption; https-onion needs cert handling Velvet Lite lacks),
     * domain -> https://, anything else -> search.
     */
    fun normalizeAddress(input: String, home: String): String {
        val t = input.trim()
        if (t.isEmpty()) return home
        if (isOnionInput(t)) {
            val noScheme = t.removePrefix("https://").removePrefix("http://")
            return "http://$noScheme"
        }
        if (t.startsWith("http://") || t.startsWith("https://")) return t
        val looksLikeDomain =
            Regex("^[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(/.*)?$").matches(t)
        return if (looksLikeDomain) "https://$t"
        else "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(t, "UTF-8")
    }

    /** SOCKS5 greeting + CONNECT request bytes for a domain (pure). */
    fun socksConnectRequest(host: String, port: Int): ByteArray {
        val hostBytes = host.toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        // greeting: VER=5, NMETHODS=1, NO-AUTH
        out.write(byteArrayOf(5, 1, 0))
        // request: VER=5, CMD=CONNECT, RSV=0, ATYP=DOMAIN, len, host, port
        out.write(byteArrayOf(5, 1, 0, 3, hostBytes.size.toByte()))
        out.write(hostBytes)
        out.write((port shr 8) and 0xFF)
        out.write(port and 0xFF)
        return out.toByteArray()
    }

    /** Parse an HTTP response head (status + headers). Pure. */
    fun parseHead(head: String): Pair<Int, Map<String, String>> {
        val lines = head.split("\r\n")
        val status = lines.firstOrNull()
            ?.split(" ")?.getOrNull(1)?.toIntOrNull() ?: 0
        val headers = mutableMapOf<String, String>()
        for (line in lines.drop(1)) {
            val idx = line.indexOf(':')
            if (idx > 0) {
                headers[line.substring(0, idx).trim().lowercase()] =
                    line.substring(idx + 1).trim()
            }
        }
        return status to headers
    }

    /** Decode HTTP chunked transfer encoding. Pure. */
    fun dechunk(data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        var pos = 0
        while (pos < data.size) {
            var end = pos
            while (end + 1 < data.size &&
                !(data[end] == '\r'.code.toByte() && data[end + 1] == '\n'.code.toByte())
            ) end++
            if (end + 1 >= data.size) break
            val sizeText = String(data, pos, end - pos, Charsets.US_ASCII)
                .substringBefore(";").trim()
            val size = sizeText.toIntOrNull(16) ?: break
            if (size == 0) break
            val start = end + 2
            val take = minOf(size, data.size - start)
            if (take <= 0) break
            out.write(data, start, take)
            pos = start + size + 2
        }
        return out.toByteArray()
    }

    // ---------- network (background threads only) ----------

    /** True when Orbot's SOCKS5 proxy accepts a connection. */
    fun orbotReachable(timeoutMs: Int = 1200): Boolean = try {
        Socket().use { socket ->
            socket.connect(InetSocketAddress(ORBOT_HOST, ORBOT_PORT), timeoutMs)
            true
        }
    } catch (_: Exception) {
        false
    }

    data class OnionResponse(
        val status: Int,
        val contentType: String,
        val encoding: String,
        val body: ByteArray,
        val finalUrl: String
    )

    /**
     * Fetch an onion URL through Orbot SOCKS5. Follows up to
     * 5 redirects. Returns null on any failure (caller shows the
     * premium explainer, never a raw browser error page).
     */
    fun fetch(url: String, userAgent: String, depth: Int = 0): OnionResponse? {
        if (depth > 5) return null
        val uri = try { URI(url) } catch (_: Exception) { return null }
        val host = uri.host ?: return null
        if (!host.endsWith(".onion")) return null
        val port = if (uri.port > 0) uri.port else 80
        val path = buildString {
            append(if (uri.rawPath.isNullOrEmpty()) "/" else uri.rawPath)
            if (!uri.rawQuery.isNullOrEmpty()) append("?").append(uri.rawQuery)
        }
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ORBOT_HOST, ORBOT_PORT), 4000)
                socket.soTimeout = 30000
                val out: OutputStream = socket.getOutputStream()
                val input: InputStream = socket.getInputStream()

                // SOCKS5 handshake (greeting is first 3 bytes of request).
                val request = socksConnectRequest(host, port)
                out.write(request, 0, 3)
                out.flush()
                val greeting = ByteArray(2)
                if (!readFully(input, greeting) || greeting[0].toInt() != 5 ||
                    greeting[1].toInt() != 0
                ) return null
                out.write(request, 3, request.size - 3)
                out.flush()
                val replyHead = ByteArray(4)
                if (!readFully(input, replyHead) || replyHead[1].toInt() != 0) return null
                // Skip bound address + port.
                val skip = when (replyHead[3].toInt()) {
                    1 -> 4 + 2
                    3 -> {
                        val lenByte = ByteArray(1)
                        if (!readFully(input, lenByte)) return null
                        (lenByte[0].toInt() and 0xFF) + 2
                    }
                    4 -> 16 + 2
                    else -> return null
                }
                if (!readFully(input, ByteArray(skip))) return null

                // HTTP/1.1 GET over the Tor circuit.
                val http = buildString {
                    append("GET ").append(path).append(" HTTP/1.1\r\n")
                    append("Host: ").append(host).append("\r\n")
                    append("User-Agent: ").append(userAgent).append("\r\n")
                    append("Accept: text/html,application/xhtml+xml\r\n")
                    append("Accept-Encoding: gzip\r\n")
                    append("Connection: close\r\n\r\n")
                }
                out.write(http.toByteArray(Charsets.US_ASCII))
                out.flush()

                val raw = readAll(input, MAX_BYTES)
                val headEnd = indexOfHeadEnd(raw)
                if (headEnd < 0) return null
                val head = String(raw, 0, headEnd, Charsets.US_ASCII)
                val (status, headers) = parseHead(head)
                var body = raw.copyOfRange(headEnd + 4, raw.size)

                if (status in 301..308 && headers["location"] != null) {
                    val next = resolveRedirect(url, headers.getValue("location"))
                    return fetch(next, userAgent, depth + 1)
                }
                if (headers["transfer-encoding"]?.contains("chunked") == true) {
                    body = dechunk(body)
                }
                if (headers["content-encoding"]?.contains("gzip") == true) {
                    body = try {
                        GZIPInputStream(body.inputStream()).readBytes()
                    } catch (_: Exception) { body }
                }
                val contentType = headers["content-type"]
                    ?.substringBefore(";")?.trim() ?: "text/html"
                val encoding = headers["content-type"]
                    ?.substringAfter("charset=", "")?.trim()
                    ?.ifEmpty { "utf-8" } ?: "utf-8"
                OnionResponse(status, contentType, encoding, body, url)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveRedirect(base: String, location: String): String = try {
        URI(base).resolve(location).toString()
    } catch (_: Exception) {
        location
    }

    private fun readFully(input: InputStream, buf: ByteArray): Boolean {
        var read = 0
        while (read < buf.size) {
            val n = input.read(buf, read, buf.size - read)
            if (n < 0) return false
            read += n
        }
        return true
    }

    private fun readAll(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16384)
        while (out.size() < maxBytes) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun indexOfHeadEnd(data: ByteArray): Int {
        for (i in 0 until data.size - 3) {
            if (data[i] == '\r'.code.toByte() && data[i + 1] == '\n'.code.toByte() &&
                data[i + 2] == '\r'.code.toByte() && data[i + 3] == '\n'.code.toByte()
            ) return i
        }
        return -1
    }

    private const val MAX_BYTES = 12 * 1024 * 1024
}

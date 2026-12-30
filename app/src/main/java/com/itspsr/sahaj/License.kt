package com.itspsr.sahaj

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Sahaj Pro licensing (v0.8.0) — real Dodo Payments license keys.
 *
 * Flow: user buys Sahaj Pro (₹499 one-time, lifetime) at the Dodo
 * checkout, Dodo emails a license key, the user pastes it on the Pro
 * screen, and we activate it against Dodo's public license API
 * (same proven pattern as FormReady India). The key + activation
 * instance id live only in this phone's SharedPreferences — they are
 * excluded from backup export/import, and allowBackup is false.
 *
 * Privacy: the ONLY data sent is the license key itself (plus a
 * generic device label "Sahaj Android" on activation) to
 * live.dodopayments.com. No account, no analytics, nothing else.
 *
 * Offline policy (lifetime product): Pro keeps working offline
 * indefinitely. When the phone is online we re-validate at most
 * once a day; if Dodo says the key is no longer valid (refund /
 * revocation / deactivated elsewhere), Pro turns off and locked
 * selections reset to Free defaults via Prefs.enforceProGate().
 */
object LicenseLogic {
    /** Dodo business that sells Sahaj Pro. Keys from any other
     *  business are rejected (and the activation is rolled back). */
    const val BUSINESS_ID = "bus_0NuuxeDCGWsfmECke8VFd"

    /** Replaced with the real Dodo checkout link before release. */
    const val CHECKOUT_URL = "https://checkout.dodopayments.com/buy/pdt_0NvDmmw6aqJfzewKWClSp?quantity=1"

    const val PRICE_LABEL = "₹499"
    const val API_BASE = "https://live.dodopayments.com"
    const val REVALIDATE_AFTER_MS = 24L * 3600 * 1000

    fun normalizeKey(raw: String): String = raw.trim().replace(" ", "")

    /** A stored license counts as Pro only with key AND instance id. */
    fun isProState(key: String?, instanceId: String?): Boolean =
        !key.isNullOrBlank() && !instanceId.isNullOrBlank()

    fun shouldRevalidate(lastValidatedMs: Long, nowMs: Long): Boolean =
        nowMs - lastValidatedMs >= REVALIDATE_AFTER_MS

    /** Show only the tail of the key on screen, e.g. "••••-AB12". */
    fun maskKey(key: String): String {
        val k = normalizeKey(key)
        return if (k.length <= 4) "••••" else "••••" + k.takeLast(4)
    }

    sealed class ActivateOutcome {
        data class Success(val instanceId: String) : ActivateOutcome()
        /** Key belongs to another Dodo business/product. The caller
         *  must deactivate [instanceId] to free the consumed slot. */
        data class WrongBusiness(val instanceId: String) : ActivateOutcome()
        /** Bad key, or device/activation limit reached. */
        object InvalidOrLimit : ActivateOutcome()
        object ServerError : ActivateOutcome()
    }

    enum class ValidateOutcome { VALID, INVALID, UNKNOWN }

    private fun jsonString(body: String, field: String): String? {
        val m = Regex("\"" + Regex.escape(field) + "\"\\s*:\\s*\"([^\"]*)\"")
            .find(body) ?: return null
        return m.groupValues[1].ifBlank { null }
    }

    /**
     * Decide an /licenses/activate response. Fields used: `id`
     * (activation instance id) and `business_id` (must match ours).
     * The public endpoint does not return product/entitlement ids,
     * so business_id is the strongest product check available; a
     * key from another business is rejected and rolled back.
     */
    fun parseActivate(httpCode: Int, body: String): ActivateOutcome {
        if (httpCode >= 500) return ActivateOutcome.ServerError
        val id = jsonString(body, "id")
        if (httpCode !in 200..299 || id == null) {
            return ActivateOutcome.InvalidOrLimit
        }
        val business = jsonString(body, "business_id")
        if (business != null && business != BUSINESS_ID) {
            return ActivateOutcome.WrongBusiness(id)
        }
        return ActivateOutcome.Success(id)
    }

    /** Decide a /licenses/validate response (`valid` boolean).
     *  Anything ambiguous is UNKNOWN = keep Pro (offline-friendly). */
    fun parseValidate(httpCode: Int, body: String): ValidateOutcome {
        if (httpCode !in 200..299) return ValidateOutcome.UNKNOWN
        val m = Regex("\"valid\"\\s*:\\s*(true|false)").find(body)
            ?: return ValidateOutcome.UNKNOWN
        return if (m.groupValues[1] == "true") ValidateOutcome.VALID
        else ValidateOutcome.INVALID
    }

    fun jsonEscape(s: String): String = s
        .replace("\\", "\\\\").replace("\"", "\\\"")
        .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t")
}

/** Thin HTTP client for Dodo's public license endpoints. */
object LicenseClient {
    /** POST JSON; returns (httpCode, body). Throws IOException offline. */
    fun post(path: String, jsonBody: String): Pair<Int, String> {
        val conn = URL(LicenseLogic.API_BASE + path)
            .openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 12_000
            conn.readTimeout = 12_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return code to body
        } finally {
            conn.disconnect()
        }
    }

    fun activate(key: String): Pair<Int, String> = post(
        "/licenses/activate",
        "{\"license_key\":\"${LicenseLogic.jsonEscape(key)}\"," +
            "\"name\":\"Sahaj Android\"}"
    )

    fun validate(key: String, instanceId: String): Pair<Int, String> = post(
        "/licenses/validate",
        "{\"license_key\":\"${LicenseLogic.jsonEscape(key)}\"," +
            "\"license_key_instance_id\":\"${LicenseLogic.jsonEscape(instanceId)}\"}"
    )

    fun deactivate(key: String, instanceId: String): Pair<Int, String> = post(
        "/licenses/deactivate",
        "{\"license_key\":\"${LicenseLogic.jsonEscape(key)}\"," +
            "\"license_key_instance_id\":\"${LicenseLogic.jsonEscape(instanceId)}\"}"
    )
}

/** Background-thread license operations; callbacks run on that thread. */
object LicenseManager {
    private val revalidating = AtomicBoolean(false)

    sealed class ActivateResult {
        object Success : ActivateResult()
        object WrongProduct : ActivateResult()
        object InvalidOrLimit : ActivateResult()
        object Offline : ActivateResult()
        object ServerError : ActivateResult()
    }

    fun activateAsync(prefs: Prefs, rawKey: String, done: (ActivateResult) -> Unit) {
        val key = LicenseLogic.normalizeKey(rawKey)
        Thread {
            val result = try {
                val (code, body) = LicenseClient.activate(key)
                when (val outcome = LicenseLogic.parseActivate(code, body)) {
                    is LicenseLogic.ActivateOutcome.Success -> {
                        val now = System.currentTimeMillis()
                        prefs.saveLicense(key, outcome.instanceId, now)
                        ActivateResult.Success
                    }
                    is LicenseLogic.ActivateOutcome.WrongBusiness -> {
                        // Roll back so we don't eat a slot on their key.
                        try { LicenseClient.deactivate(key, outcome.instanceId) }
                        catch (_: Exception) { }
                        ActivateResult.WrongProduct
                    }
                    LicenseLogic.ActivateOutcome.InvalidOrLimit ->
                        ActivateResult.InvalidOrLimit
                    LicenseLogic.ActivateOutcome.ServerError ->
                        ActivateResult.ServerError
                }
            } catch (_: IOException) {
                ActivateResult.Offline
            } catch (_: Exception) {
                ActivateResult.ServerError
            }
            done(result)
        }.apply { isDaemon = true }.start()
    }

    /** Deactivate this device (frees a slot), then clear locally.
     *  Local clear happens even if the network call fails. */
    fun deactivateAsync(prefs: Prefs, done: () -> Unit) {
        val key = prefs.licenseKey
        val instanceId = prefs.licenseInstanceId
        Thread {
            if (!key.isNullOrBlank() && !instanceId.isNullOrBlank()) {
                try { LicenseClient.deactivate(key, instanceId) }
                catch (_: Exception) { /* still clear locally */ }
            }
            prefs.clearLicense()
            prefs.enforceProGate()
            done()
        }.apply { isDaemon = true }.start()
    }

    /**
     * Daily re-validation on app start. Offline/unknown keeps Pro;
     * an explicit "invalid" from Dodo (refund/revoked) turns Pro
     * off, resets locked selections, and calls [onRevoked].
     */
    fun maybeRevalidate(prefs: Prefs, onRevoked: () -> Unit) {
        if (!prefs.isPro()) return
        if (!LicenseLogic.shouldRevalidate(
                prefs.licenseLastValidated, System.currentTimeMillis())) return
        if (!revalidating.compareAndSet(false, true)) return
        val key = prefs.licenseKey ?: return
        val instanceId = prefs.licenseInstanceId ?: return
        Thread {
            try {
                val (code, body) = LicenseClient.validate(key, instanceId)
                when (LicenseLogic.parseValidate(code, body)) {
                    LicenseLogic.ValidateOutcome.VALID ->
                        prefs.licenseLastValidated = System.currentTimeMillis()
                    LicenseLogic.ValidateOutcome.INVALID -> {
                        prefs.clearLicense()
                        prefs.enforceProGate()
                        onRevoked()
                    }
                    LicenseLogic.ValidateOutcome.UNKNOWN -> { /* keep Pro */ }
                }
            } catch (_: Exception) {
                /* offline: keep Pro, retry next day */
            } finally {
                revalidating.set(false)
            }
        }.apply { isDaemon = true }.start()
    }
}

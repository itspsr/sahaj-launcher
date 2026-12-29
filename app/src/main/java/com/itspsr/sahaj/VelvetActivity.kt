package com.itspsr.sahaj

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayInputStream

/**
 * Velvet Browser — built into Sahaj Pro (not part of Free; free
 * users see an upsell screen here instead of the browser).
 *
 * Honest labelling:
 *  - "Velvet Lite" (this WebView browser) is private-by-default: no history
 *    or cookies kept after exit, basic tracker-host blocking. It is NOT Tor.
 *  - Full Tor browsing happens only through the user's own self-hosted
 *    Velvet Onion server (Settings in the ⋯ menu → Connect my server),
 *    which opens full-screen here.
 */
class VelvetActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var webView: WebView
    private lateinit var addressBar: EditText
    private lateinit var progressBar: ProgressBar
    private var premium = false

    // Tabs-lite: list of URLs; switching reloads in the single WebView.
    private val tabs = mutableListOf<String>()
    private var currentTab = 0

    private val trackerHosts = listOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "facebook.net", "connect.facebook.net", "analytics.twitter.com",
        "ads.yahoo.com", "adservice.google.com", "amazon-adsystem.com",
        "scorecardresearch.com", "hotjar.com", "mixpanel.com",
        "segment.io", "amplitude.com", "fullstory.com", "mouseflow.com",
        "criteo.com", "taboola.com", "outbrain.com", "moatads.com"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fitContent()
        handleBack { navigateBack() }
        prefs = Prefs(this)
        prefs.enforceProGate()
        premium = prefs.isPremium()
        if (!ProGate.velvetAllowed(prefs.isPro())) {
            buildUpsell()
            return
        }
        buildUi()
        val startUrl = intent?.data?.toString()
            ?: intent?.getStringExtra("url")
            ?: HOME
        tabs.add(startUrl)
        loadUrl(startUrl)
    }

    override fun onResume() {
        super.onResume()
        // Pro Preview may have been switched on from the upsell screen.
        if (::prefs.isInitialized && !::webView.isInitialized && prefs.isPro()) {
            recreate()
        }
    }

    /** Free plan: Velvet is Pro, so show the upsell instead of browsing. */
    private fun buildUpsell() {
        val col = Ui.column(this).apply {
            setBackgroundColor(Ui.background(prefs))
            setPadding(Ui.dp(this@VelvetActivity, 24f), Ui.dp(this@VelvetActivity, 48f),
                Ui.dp(this@VelvetActivity, 24f), Ui.dp(this@VelvetActivity, 32f))
        }
        col.addView(Ui.logoHeader(this, prefs, "Sahaj Pro"))
        col.addView(Ui.spacer(this, 16))
        col.addView(Ui.title(this, "Velvet Browser is part of Sahaj Pro"))
        col.addView(Ui.spacer(this, 12))
        col.addView(Ui.body(this,
            "Velvet is Sahaj's private-by-default browser: no history or " +
            "cookies kept after exit, basic tracker blocking, and full Tor " +
            "browsing through your own self-hosted Velvet Onion server.\n\n" +
            "Sahaj Pro also unlocks all 100 themes, 112 wallpapers, " +
            "100 icon styles, all 10 clock styles and full customisation. " +
            "Free keeps 10 / 10 / 10 and the full Clean Home.",
            dim = true))
        col.addView(Ui.spacer(this, 24))
        col.addView(TextView(this).apply {
            text = "See Sahaj Pro"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(prefs.accent)
            background = Ui.glass(this@VelvetActivity, 16f, 0x2E)
            setPadding(Ui.dp(this@VelvetActivity, 18f), Ui.dp(this@VelvetActivity, 15f),
                Ui.dp(this@VelvetActivity, 18f), Ui.dp(this@VelvetActivity, 15f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setOnClickListener {
                Ui.openPro(this@VelvetActivity,
                    "Velvet Browser is part of Sahaj Pro — 100 themes, " +
                    "112 wallpapers and 100 icon styles included.")
            }
            Ui.pressable(this, premium)
        })
        col.addView(Ui.spacer(this, 12))
        col.addView(TextView(this).apply {
            text = "Back"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Ui.TEXT)
            background = Ui.glass(this@VelvetActivity, 16f, 0x14)
            setPadding(Ui.dp(this@VelvetActivity, 18f), Ui.dp(this@VelvetActivity, 15f),
                Ui.dp(this@VelvetActivity, 18f), Ui.dp(this@VelvetActivity, 15f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setOnClickListener { finish() }
            Ui.pressable(this, premium)
        })
        setContentView(col)
        if (premium) Ui.entrance(col, true)
    }

    private fun buildUi() {
        val root = Ui.column(this).apply { setBackgroundColor(Ui.BG) }

        // Top bar: back / address / menu
        val topBar = Ui.row(this).apply {
            setPadding(Ui.dp(this@VelvetActivity, 10f), Ui.dp(this@VelvetActivity, 36f),
                Ui.dp(this@VelvetActivity, 10f), Ui.dp(this@VelvetActivity, 10f))
        }
        topBar.addView(navButton("‹") { if (webView.canGoBack()) webView.goBack() })
        topBar.addView(navButton("›") { if (webView.canGoForward()) webView.goForward() })

        addressBar = EditText(this).apply {
            hint = "Search or type a website"
            textSize = 14f
            setTextColor(Ui.TEXT)
            setHintTextColor(Ui.TEXT_DIM)
            background = Ui.glass(this@VelvetActivity, 16f)
            setPadding(Ui.dp(this@VelvetActivity, 16f), Ui.dp(this@VelvetActivity, 11f),
                Ui.dp(this@VelvetActivity, 16f), Ui.dp(this@VelvetActivity, 11f))
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_GO
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginStart = Ui.dp(this@VelvetActivity, 6f); marginEnd = Ui.dp(this@VelvetActivity, 6f) }
            setOnEditorActionListener { _, _, _ ->
                loadUrl(normalize(text.toString()))
                true
            }
            setOnFocusChangeListener { _, hasFocus -> if (hasFocus) selectAll() }
        }
        topBar.addView(addressBar)
        topBar.addView(navButton("↻") { webView.reload() })
        topBar.addView(navButton("⋯") { showMenu() })
        root.addView(topBar)

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressDrawable?.setTint(prefs.accent)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this@VelvetActivity, 2f))
        }
        root.addView(progressBar)

        val frame = FrameLayout(this)
        webView = WebView(this).apply {
            setBackgroundColor(Color.WHITE)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = !prefs.velvetPrivate
                databaseEnabled = false
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                loadWithOverviewMode = true
                useWideViewPort = true
                cacheMode = if (prefs.velvetPrivate) WebSettings.LOAD_NO_CACHE
                            else WebSettings.LOAD_DEFAULT
                if (prefs.velvetDesktop) {
                    userAgentString = DESKTOP_UA
                }
            }
            CookieManager.getInstance().setAcceptCookie(!prefs.velvetPrivate)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)

            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView, request: WebResourceRequest
                ): Boolean {
                    val url = request.url.toString()
                    if (url.startsWith("http://") || url.startsWith("https://")) return false
                    // tel:, mailto:, upi: etc. → hand to system
                    return try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        true
                    } catch (_: Exception) { true }
                }

                override fun shouldInterceptRequest(
                    view: WebView, request: WebResourceRequest
                ): WebResourceResponse? {
                    if (prefs.velvetBlockTrackers) {
                        val host = request.url.host?.lowercase().orEmpty()
                        if (trackerHosts.any { host == it || host.endsWith(".$it") }) {
                            return WebResourceResponse(
                                "text/plain", "utf-8", ByteArrayInputStream(ByteArray(0))
                            )
                        }
                    }
                    return null
                }

                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                    if (!addressBar.hasFocus()) addressBar.setText(url)
                    if (currentTab in tabs.indices) tabs[currentTab] = url
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView, newProgress: Int) {
                    progressBar.progress = newProgress
                    progressBar.visibility = if (newProgress >= 100) android.view.View.GONE
                                          else android.view.View.VISIBLE
                }
            }
        }
        frame.addView(webView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.addView(frame, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Bottom strip: tabs + private indicator
        val bottom = Ui.row(this).apply {
            setPadding(Ui.dp(this@VelvetActivity, 16f), Ui.dp(this@VelvetActivity, 8f),
                Ui.dp(this@VelvetActivity, 16f), Ui.dp(this@VelvetActivity, 14f))
            gravity = Gravity.CENTER
        }
        val tabLabel = TextView(this).apply {
            text = "Tabs"
            textSize = 12f
            letterSpacing = 0.14f
            setTextColor(Ui.TEXT)
            setPadding(Ui.dp(this@VelvetActivity, 14f), Ui.dp(this@VelvetActivity, 8f),
                Ui.dp(this@VelvetActivity, 14f), Ui.dp(this@VelvetActivity, 8f))
            background = Ui.glass(this@VelvetActivity, 14f)
            setOnClickListener { showTabs() }
        }
        val privateLabel = Ui.label(
            this,
            if (prefs.velvetPrivate) "Velvet Lite · Private · Not Tor" else "Velvet Lite",
            prefs.accent
        ).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                .apply { marginStart = Ui.dp(this@VelvetActivity, 16f) }
        }
        bottom.addView(tabLabel)
        bottom.addView(privateLabel)
        root.addView(bottom)

        setContentView(root)
        if (premium) Ui.entrance(topBar, true)
    }

    private fun navButton(text: String, action: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 20f
            setTextColor(Ui.TEXT)
            gravity = Gravity.CENTER
            setPadding(Ui.dp(this@VelvetActivity, 10f), Ui.dp(this@VelvetActivity, 8f),
                Ui.dp(this@VelvetActivity, 10f), Ui.dp(this@VelvetActivity, 8f))
            setOnClickListener { action() }
            Ui.pressable(this, premium)
        }

    private fun normalize(input: String): String {
        val t = input.trim()
        if (t.isEmpty()) return HOME
        if (t.startsWith("http://") || t.startsWith("https://")) return t
        val looksLikeDomain = Regex("^[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(/.*)?$").matches(t)
        return if (looksLikeDomain) "https://$t"
        else "https://duckduckgo.com/?q=" + Uri.encode(t)
    }

    private fun loadUrl(url: String) {
        addressBar.setText(url)
        webView.loadUrl(url)
    }

    private fun showTabs() {
        val labels = tabs.mapIndexed { i, url ->
            (if (i == currentTab) "● " else "○ ") + url.removePrefix("https://").take(48)
        }.toTypedArray()
        android.app.AlertDialog.Builder(this)
            .setTitle("Tabs (${tabs.size})")
            .setItems(labels) { _, which ->
                currentTab = which
                loadUrl(tabs[which])
            }
            .setPositiveButton("New tab") { _, _ ->
                tabs.add(HOME)
                currentTab = tabs.size - 1
                loadUrl(HOME)
            }
            .setNegativeButton("Close tab") { _, _ ->
                if (tabs.size > 1) {
                    tabs.removeAt(currentTab)
                    currentTab = currentTab.coerceAtMost(tabs.size - 1)
                    loadUrl(tabs[currentTab])
                }
            }
            .show()
    }

    private fun showMenu() {
        val server = prefs.velvetServerUrl
        val items = arrayOf(
            if (prefs.velvetPrivate) "Private mode: ON (tap to turn off)"
            else "Private mode: OFF (tap to turn on)",
            if (prefs.velvetDesktop) "Desktop site: ON" else "Desktop site: OFF",
            if (prefs.velvetBlockTrackers) "Tracker blocking: ON" else "Tracker blocking: OFF",
            if (server.isNotEmpty()) "Open my Velvet Onion server (Tor)"
            else "Connect my Velvet Onion server (Tor)",
            "Clear browsing data now",
            "Share page",
            "About Velvet"
        )
        android.app.AlertDialog.Builder(this)
            .setTitle("Velvet Browser")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> {
                        prefs.velvetPrivate = !prefs.velvetPrivate
                        Toast.makeText(this, "Private mode ${if (prefs.velvetPrivate) "ON" else "OFF"} — reopen the browser", Toast.LENGTH_SHORT).show()
                        recreate()
                    }
                    1 -> {
                        prefs.velvetDesktop = !prefs.velvetDesktop
                        webView.settings.userAgentString =
                            if (prefs.velvetDesktop) DESKTOP_UA else null
                        webView.reload()
                    }
                    2 -> prefs.velvetBlockTrackers = !prefs.velvetBlockTrackers
                    3 -> if (server.isNotEmpty()) loadUrl(server) else showConnectServer()
                    4 -> { clearBrowsingData(); Toast.makeText(this, "Browsing data cleared", Toast.LENGTH_SHORT).show() }
                    5 -> {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, webView.url ?: "")
                        }
                        startActivity(Intent.createChooser(share, "Share page"))
                    }
                    6 -> android.app.AlertDialog.Builder(this)
                        .setTitle("About Velvet")
                        .setMessage(
                            "Velvet Lite is Sahaj's built-in private browser: history and " +
                            "cookies are cleared on exit, with basic tracker blocking.\n\n" +
                            "This is NOT Tor. For real Tor browsing, connect your own " +
                            "self-hosted Velvet Onion server (⋯ menu) — the full Tor " +
                            "browser then runs here, full-screen."
                        )
                        .setPositiveButton("Got it", null)
                        .show()
                }
            }
            .show()
    }

    private fun showConnectServer() {
        val input = EditText(this).apply {
            hint = "https://your-velvet-server.example.com"
            setText(prefs.velvetServerUrl)
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Connect Velvet Onion server")
            .setMessage(
                "Enter the URL of your self-hosted Velvet Onion server. " +
                "That is what provides real Tor — Velvet Lite alone is not Tor."
            )
            .setView(input)
            .setPositiveButton("Connect") { _, _ ->
                val url = normalize(input.text.toString())
                prefs.velvetServerUrl = url
                loadUrl(url)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun clearBrowsingData() {
        try {
            webView.clearHistory()
            webView.clearCache(true)
            webView.clearFormData()
            CookieManager.getInstance().removeAllCookies(null)
            android.webkit.WebStorage.getInstance().deleteAllData()
        } catch (_: Exception) { }
    }

    @Deprecated("Back navigates web history first")
    override fun onBackPressed() = navigateBack()

    private fun navigateBack() {
        if (::webView.isInitialized && webView.canGoBack()) webView.goBack()
        else finish()
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            if (prefs.velvetPrivate) clearBrowsingData()
            try {
                (webView.parent as? ViewGroup)?.removeView(webView)
                webView.destroy()
            } catch (_: Exception) { }
        }
        super.onDestroy()
    }

    companion object {
        private const val HOME = "https://duckduckgo.com/"
        private const val DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36"
    }
}

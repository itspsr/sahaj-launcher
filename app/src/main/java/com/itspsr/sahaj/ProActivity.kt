package com.itspsr.sahaj

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.net.Uri
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Sahaj Pro (v0.9.1) — Free vs Pro, real payment.
 *
 * Free: 109 themes · 121 wallpapers · 100 icon styles · Flip Clock +
 * Thin Minimal · full Clean Home. Velvet Browser and advanced
 * customisation are Pro. Pro: 100 / 112 / 100, all 10 clock styles,
 * Velvet Browser, full customisation, plus the maker's modules.
 *
 * Pro is ₹499 one-time (lifetime), sold via Dodo Payments: buy at
 * the checkout, Dodo emails a license key, paste it here to
 * activate. The old demo-unlock toggle is gone. See License.kt.
 */
class ProActivity : Activity() {

    private lateinit var prefs: Prefs
    private var premium = false

    private data class Module(
        val name: String,
        val tagline: String,
        val description: String,
        val working: Boolean,
        val action: (() -> Unit)?
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        prefs.enforceProGate()
        premium = prefs.isPremium()
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        prefs.enforceProGate()
        buildUi()
    }

    private fun modules(): List<Module> = listOf(
        Module(
            "Velvet Browser",
            "Velvet Onion",
            "Sahaj's private-by-default browser: no history or cookies " +
                "kept after exit, basic tracker blocking, and full Tor " +
                "browsing through your own self-hosted Velvet Onion server.",
            working = true
        ) { startActivity(Intent(this, VelvetActivity::class.java)) },
        Module(
            "Ruko Shield",
            "RukoCheck India",
            "Paste a scam message, link or UPI request — get a Green/Yellow/Red " +
                "verdict with reasons. 100% on your phone, no data leaves it.",
            working = true
        ) { startActivity(Intent(this, RukoActivity::class.java)) },
        Module(
            "Train Widget",
            "TrainKahaHai",
            "Saved train status and PNR on your home screen. Type a train " +
                "number in search for a direct result. (Coming in the Pro release)",
            working = false, action = null
        ),
        Module(
            "FormReady Tools",
            "FormReady India",
            "Exam photo/signature exact-KB resizing without opening another " +
                "app. For SSC/IBPS forms. (Coming in the Pro release)",
            working = false, action = null
        ),
        Module(
            "BharatBox Connector",
            "BharatBox",
            "Connect your home BharatBox by QR — family photo widget and " +
                "backup status on the home screen. (Coming in the Pro release)",
            working = false, action = null
        ),
        Module(
            "Seller Mode",
            "DukaanDost",
            "Today's orders, credit reminders and a GST bill shortcut — a " +
                "home screen for shopkeepers. (Coming in the Pro release)",
            working = false, action = null
        ),
        Module(
            "Phone Security Check",
            "SurakshaAI",
            "A checklist of risky app permissions and scam settings. " +
                "(Coming in the Pro release)",
            working = false, action = null
        )
    )

    private fun buildUi() {
        val pro = prefs.isPro()
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Ui.background(prefs))
            isVerticalScrollBarEnabled = false
        }
        val col = Ui.column(this).apply {
            setPadding(Ui.dp(this@ProActivity, 24f), Ui.dp(this@ProActivity, 48f),
                Ui.dp(this@ProActivity, 24f), Ui.dp(this@ProActivity, 32f))
        }
        col.addView(Ui.logoHeader(this, prefs, "Sahaj Pro"))
        col.addView(Ui.spacer(this, 8))
        col.addView(Ui.title(this, "Free vs Pro"))
        col.addView(Ui.spacer(this, 6))
        col.addView(Ui.body(this,
            "The launcher stays free, with no ads. Pro unlocks the full " +
            "catalogue, Velvet Browser and full customisation.",
            dim = true))
        col.addView(Ui.spacer(this, 18))

        // Upsell banner (why the user landed here from a locked item).
        val upsell = intent?.getStringExtra("upsell")
        if (!upsell.isNullOrBlank() && !pro) {
            col.addView(TextView(this).apply {
                text = upsell
                textSize = 14.5f
                setTextColor(Ui.TEXT)
                setLineSpacing(0f, 1.35f)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = Ui.dp(this@ProActivity, 16f).toFloat()
                    setColor(android.graphics.Color.argb(0x2E,
                        android.graphics.Color.red(prefs.accent),
                        android.graphics.Color.green(prefs.accent),
                        android.graphics.Color.blue(prefs.accent)))
                    setStroke(Ui.dp(this@ProActivity, 0.7f).coerceAtLeast(1), prefs.accent)
                }
                setPadding(Ui.dp(this@ProActivity, 18f), Ui.dp(this@ProActivity, 14f),
                    Ui.dp(this@ProActivity, 18f), Ui.dp(this@ProActivity, 14f))
            })
            col.addView(Ui.spacer(this, 16))
        }

        // Current plan status.
        val statusCard = Ui.column(this).apply {
            background = Ui.glass(this@ProActivity, 20f, 0x1A)
            setPadding(Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 16f),
                Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 16f))
        }
        val statusRow = Ui.row(this)
        statusRow.addView(Ui.body(this, "Current plan").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        if (pro) statusRow.addView(Ui.proBadge(this, prefs.accent))
        statusCard.addView(statusRow)
        statusCard.addView(Ui.spacer(this, 4))
        statusCard.addView(Ui.body(this,
            if (pro) "Pro ★ — everything unlocked · license " +
                LicenseLogic.maskKey(prefs.licenseKey ?: "")
            else "Free — 109 themes · 121 wallpapers · 100 icon styles",
            dim = true).apply { textSize = 14f })
        col.addView(statusCard)
        col.addView(Ui.spacer(this, 16))

        // Free vs Pro comparison — matches the website/README exactly.
        col.addView(comparisonCard())
        col.addView(Ui.spacer(this, 12))
        col.addView(Ui.body(this,
            "Advanced customisation (Pro): auto icon-theme matching, " +
            "2K/4K/8K wallpaper rendering, swipe left/right actions, " +
            "Floating Glass and Minimal Line search bars, and home " +
            "layout presets beyond Classic Clean.\n" +
            "Free core stays fully usable: Clean Home, drawer list/grid, " +
            "alphabet rail, Hinglish search, favourites dock, widgets, " +
            "weather, labels, accent colours, font/icon size, Senior " +
            "Mode, Focus, backup and the AMOLED wallpaper variant.",
            dim = true).apply { textSize = 13.5f })
        col.addView(Ui.spacer(this, 22))

        col.addView(Ui.label(this, "Pro modules", prefs.accent))
        col.addView(Ui.spacer(this, 12))
        for (module in modules()) {
            col.addView(moduleCard(module, pro))
            col.addView(Ui.spacer(this, 12))
        }

        col.addView(Ui.spacer(this, 10))
        col.addView(if (pro) activeCard() else buyCard())

        scroll.addView(col)
        setContentView(scroll)
        if (premium) Ui.entrance(col, true)
    }

    private fun comparisonCard(): View {
        val card = Ui.column(this).apply {
            background = Ui.glass(this@ProActivity, 20f, 0x14)
            setPadding(Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 16f),
                Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 16f))
        }
        fun row(feature: String, free: String, pro: String, header: Boolean = false): View {
            val r = Ui.row(this).apply {
                setPadding(0, Ui.dp(this@ProActivity, 7f), 0, Ui.dp(this@ProActivity, 7f))
            }
            fun cell(text: String, weight: Float, accent: Boolean = false): TextView =
                TextView(this).apply {
                    this.text = text
                    textSize = if (header) 11f else 14f
                    if (header) letterSpacing = 0.16f
                    gravity = if (weight > 1f) Gravity.START else Gravity.END
                    setTextColor(when {
                        accent -> prefs.accent
                        header -> Ui.TEXT_DIM
                        else -> Ui.TEXT
                    })
                    typeface = if (header) Ui.TF_MEDIUM else Ui.TF_REGULAR
                    layoutParams = LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
                }
            r.addView(cell(if (header) feature.uppercase() else feature, 1.6f))
            r.addView(cell(if (header) free.uppercase() else free, 1f))
            r.addView(cell(if (header) pro.uppercase() else pro, 1f, accent = true))
            return r
        }
        val pro = prefs.isPro()
        card.addView(row("Feature", if (pro) "Free" else "Free ●", if (pro) "Pro ●" else "Pro", header = true))
        card.addView(row("🎨 Themes", "109", "109"))
        card.addView(row("🖼 Wallpapers", "121", "121"))
        card.addView(row("⬢ Icon styles", "100", "100"))
        card.addView(row("◷ Clock styles", "2", "10"))
        card.addView(row("🧅 Velvet Browser + .onion", "—", "Included"))
        card.addView(row("✦ Auto icon-theme matching", "—", "Included"))
        card.addView(row("▦ Wallpaper 2K / 4K / 8K", "Screen", "Included"))
        card.addView(row("↔ Swipe left/right actions", "—", "Included"))
        card.addView(row("⌕ Floating/Minimal search bar", "—", "Included"))
        card.addView(row("⌂ Home layout presets", "Classic", "All 4"))
        card.addView(row("♥ Clean Home, drawer, search", "Included", "Included"))
        card.addView(row("☁ Weather, widgets, favourites", "Included", "Included"))
        return card
    }

    private fun moduleCard(module: Module, unlocked: Boolean): View {
        val card = Ui.column(this).apply {
            background = Ui.glass(this@ProActivity, 20f, 0x14)
            setPadding(Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 18f),
                Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 18f))
        }
        val titleRow = Ui.row(this)
        titleRow.addView(Ui.body(this, module.name).apply {
            textSize = 18f
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        if (unlocked && module.working) {
            titleRow.addView(TextView(this).apply {
                text = "OPEN ›"
                textSize = 11f
                letterSpacing = 0.18f
                setTextColor(prefs.accent)
            })
        } else {
            titleRow.addView(Ui.proBadge(this, prefs.accent))
        }
        card.addView(titleRow)
        card.addView(Ui.spacer(this, 4))
        card.addView(Ui.label(this, module.tagline, Ui.TEXT_DIM))
        card.addView(Ui.spacer(this, 8))
        card.addView(Ui.body(this, module.description, dim = true).apply { textSize = 14f })
        if (!unlocked && module.name == "Velvet Browser") {
            card.addView(Ui.spacer(this, 8))
            card.addView(Ui.body(this,
                "Velvet Browser is part of Sahaj Pro — unlock it below.",
                dim = true).apply { textSize = 13f; setTextColor(prefs.accent) })
        }
        card.setOnClickListener {
            when {
                unlocked && module.working && module.action != null -> module.action.invoke()
                unlocked && !module.working ->
                    Toast.makeText(this, "${module.name} is coming in the Pro release", Toast.LENGTH_SHORT).show()
                module.name == "Velvet Browser" ->
                    Toast.makeText(this,
                        "Velvet Browser is part of Sahaj Pro — unlock it below",
                        Toast.LENGTH_LONG).show()
                else ->
                    Toast.makeText(this, "This is a Pro module — unlock Sahaj Pro below", Toast.LENGTH_SHORT).show()
            }
        }
        Ui.pressable(card, premium)
        return card
    }

    private fun accentButton(text: String, onClick: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 16f
            gravity = Gravity.CENTER
            typeface = Ui.TF_MEDIUM
            setTextColor(android.graphics.Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = Ui.dp(this@ProActivity, 16f).toFloat()
                setColor(prefs.accent)
            }
            setPadding(Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 15f),
                Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 15f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT)
            setOnClickListener { onClick() }
            Ui.pressable(this, premium)
        }

    private fun ghostButton(text: String, onClick: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 14.5f
            gravity = Gravity.CENTER
            setTextColor(Ui.TEXT)
            background = Ui.glass(this@ProActivity, 16f, 0x14)
            setPadding(Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 13f),
                Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 13f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT)
            setOnClickListener { onClick() }
            Ui.pressable(this, premium)
        }

    /** Free plan: price, Buy (Dodo checkout), license-key activation. */
    private fun buyCard(): View {
        val card = Ui.column(this).apply {
            background = Ui.glass(this@ProActivity, 20f, 0x1A)
            setPadding(Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 18f),
                Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 18f))
        }
        card.addView(Ui.body(this,
            "Sahaj Pro — ${LicenseLogic.PRICE_LABEL} one-time, lifetime").apply {
            textSize = 18f
        })
        card.addView(Ui.spacer(this, 6))
        card.addView(Ui.body(this,
            "Ek baar payment, hamesha Pro. No subscription, no ads. " +
            "Payment ke baad license key email par milegi — yahan paste " +
            "karke Activate karo. Key 2 devices par chalegi.",
            dim = true).apply { textSize = 13.5f })
        card.addView(Ui.spacer(this, 14))
        card.addView(accentButton("Buy Pro — ${LicenseLogic.PRICE_LABEL}") {
            try {
                startActivity(Intent(Intent.ACTION_VIEW,
                    Uri.parse(LicenseLogic.CHECKOUT_URL)))
            } catch (_: Exception) {
                Toast.makeText(this,
                    "Browser nahi khula — website se Buy karo: itspsr.github.io/sahaj-launcher",
                    Toast.LENGTH_LONG).show()
            }
        })
        card.addView(Ui.spacer(this, 18))
        card.addView(Ui.label(this, "License key hai? Activate karo", prefs.accent))
        card.addView(Ui.spacer(this, 10))
        val input = EditText(this).apply {
            hint = "License key paste karo"
            setHintTextColor(Ui.TEXT_DIM)
            setTextColor(Ui.TEXT)
            textSize = 15f
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            background = Ui.glass(this@ProActivity, 14f, 0x14)
            setPadding(Ui.dp(this@ProActivity, 16f), Ui.dp(this@ProActivity, 13f),
                Ui.dp(this@ProActivity, 16f), Ui.dp(this@ProActivity, 13f))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        card.addView(input)
        card.addView(Ui.spacer(this, 10))
        val status = Ui.body(this, "", dim = true).apply {
            textSize = 13.5f
            visibility = View.GONE
        }
        card.addView(ghostButton("Activate Pro") {
            val key = LicenseLogic.normalizeKey(input.text.toString())
            if (key.isBlank()) {
                status.text = "Pehle license key paste karo."
                status.visibility = View.VISIBLE
                return@ghostButton
            }
            status.text = "Verify ho raha hai…"
            status.visibility = View.VISIBLE
            LicenseManager.activateAsync(prefs, key) { result ->
                runOnUiThread {
                    when (result) {
                        LicenseManager.ActivateResult.Success -> {
                            IconStyler.clearCache()
                            Toast.makeText(this,
                                "★ Pro unlocked — 100/100 sab khul gaya!",
                                Toast.LENGTH_LONG).show()
                            buildUi()
                        }
                        LicenseManager.ActivateResult.WrongProduct ->
                            status.text = "Ye key Sahaj Pro ki nahi hai. " +
                                "Sahi key check karke dobara try karo."
                        LicenseManager.ActivateResult.InvalidOrLimit ->
                            status.text = "Key activate nahi hui — key galat hai " +
                                "ya 2-device limit full hai. Dusre device se " +
                                "deactivate karke try karo."
                        LicenseManager.ActivateResult.Offline ->
                            status.text = "Internet nahi mila. Online hoke " +
                                "dobara Activate dabao."
                        LicenseManager.ActivateResult.ServerError ->
                            status.text = "Server se jawab nahi aaya. " +
                                "Thodi der baad try karo."
                    }
                }
            }
        })
        card.addView(Ui.spacer(this, 8))
        card.addView(status)
        card.addView(Ui.spacer(this, 6))
        card.addView(Ui.body(this,
            "Payment Dodo Payments ke through hoga, merchant name FormReadyIndia dikhega. (UPI/card). " +
            "App sirf license key verify karta hai — koi aur data nahi jata.",
            dim = true).apply { textSize = 12f })
        return card
    }

    /** Pro plan: active license + deactivate-this-device. */
    private fun activeCard(): View {
        val card = Ui.column(this).apply {
            background = Ui.glass(this@ProActivity, 20f, 0x1A)
            setPadding(Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 18f),
                Ui.dp(this@ProActivity, 20f), Ui.dp(this@ProActivity, 18f))
        }
        card.addView(Ui.body(this, "Pro active hai ★").apply { textSize = 18f })
        card.addView(Ui.spacer(this, 6))
        card.addView(Ui.body(this,
            "License " + LicenseLogic.maskKey(prefs.licenseKey ?: "") +
            " is device par active hai. Phone badalna ho toh pehle yahan " +
            "se deactivate karo, phir naye phone par wahi key activate karo.",
            dim = true).apply { textSize = 13.5f })
        card.addView(Ui.spacer(this, 14))
        card.addView(ghostButton("Deactivate this device") {
            LicenseManager.deactivateAsync(prefs) {
                runOnUiThread {
                    IconStyler.clearCache()
                    Toast.makeText(this,
                        "Device deactivate ho gaya — back to Free (10/10/10)",
                        Toast.LENGTH_LONG).show()
                    buildUi()
                }
            }
        })
        return card
    }
}

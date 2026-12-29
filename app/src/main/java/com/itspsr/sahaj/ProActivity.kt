package com.itspsr.sahaj

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/**
 * Sahaj Pro — Pratik's repo ecosystem as Pro modules.
 * v0.1: modules are described honestly; Ruko Shield works behind the
 * developer test unlock. No fake payment flow — Play Billing is the
 * documented next step.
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
        premium = prefs.isPremium()
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        buildUi()
    }

    private fun modules(): List<Module> = listOf(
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
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Ui.background(prefs))
            isVerticalScrollBarEnabled = false
        }
        val col = Ui.column(this).apply {
            setPadding(Ui.dp(this@ProActivity, 24f), Ui.dp(this@ProActivity, 48f),
                Ui.dp(this@ProActivity, 24f), Ui.dp(this@ProActivity, 32f))
        }
        col.addView(Ui.label(this, "Sahaj Pro", prefs.accent))
        col.addView(Ui.spacer(this, 8))
        col.addView(Ui.title(this, "Pro modules"))
        col.addView(Ui.spacer(this, 6))
        col.addView(Ui.body(this,
            "The launcher stays free forever, with no ads. Pro adds the " +
            "maker's own tools inside the launcher — one payment, no subscription.",
            dim = true))
        col.addView(Ui.spacer(this, 22))

        val unlocked = prefs.proTestUnlock
        for (module in modules()) {
            col.addView(moduleCard(module, unlocked))
            col.addView(Ui.spacer(this, 12))
        }

        col.addView(Ui.spacer(this, 10))
        // Developer test unlock — clearly labelled, not a payment bypass for release.
        val devRow = Ui.row(this).apply {
            background = Ui.glass(this@ProActivity, 16f, 0x10)
            setPadding(Ui.dp(this@ProActivity, 18f), Ui.dp(this@ProActivity, 14f),
                Ui.dp(this@ProActivity, 18f), Ui.dp(this@ProActivity, 14f))
        }
        val devText = Ui.column(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        devText.addView(Ui.body(this, "Developer test unlock"))
        devText.addView(Ui.body(this,
            "For testing only. Real Pro payment will use Play Billing.",
            dim = true).apply { textSize = 12f })
        devRow.addView(devText)
        devRow.addView(Switch(this).apply {
            isChecked = unlocked
            setOnCheckedChangeListener { _, v ->
                prefs.proTestUnlock = v
                buildUi()
            }
        })
        col.addView(devRow)

        scroll.addView(col)
        setContentView(scroll)
        if (premium) Ui.entrance(col, true)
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
        titleRow.addView(TextView(this).apply {
            text = if (unlocked && module.working) "OPEN ›" else "PRO"
            textSize = 11f
            letterSpacing = 0.18f
            setTextColor(prefs.accent)
        })
        card.addView(titleRow)
        card.addView(Ui.spacer(this, 4))
        card.addView(Ui.label(this, module.tagline, Ui.TEXT_DIM))
        card.addView(Ui.spacer(this, 8))
        card.addView(Ui.body(this, module.description, dim = true).apply { textSize = 14f })
        card.setOnClickListener {
            when {
                unlocked && module.working && module.action != null -> module.action.invoke()
                unlocked && !module.working ->
                    Toast.makeText(this, "${module.name} is coming in the Pro release", Toast.LENGTH_SHORT).show()
                else ->
                    Toast.makeText(this, "This is a Pro module — preview it with the test unlock below", Toast.LENGTH_SHORT).show()
            }
        }
        Ui.pressable(card, premium)
        return card
    }
}

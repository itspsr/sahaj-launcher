package com.itspsr.sahaj

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView

/**
 * Ruko Shield (Pro) — working local scam checker.
 * Honest limits shown in-app: pattern-based warning, never a guarantee.
 */
class RukoActivity : Activity() {

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        prefs.enforceProGate()
        if (!prefs.isPro()) {
            Ui.openPro(this, "Ruko Shield is part of Sahaj Pro.")
            finish()
            return
        }
        val premium = prefs.isPremium()

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Ui.background(prefs))
            isVerticalScrollBarEnabled = false
        }
        val col = Ui.column(this).apply {
            setPadding(Ui.dp(this@RukoActivity, Ui.PAGE_PAD), Ui.dp(this@RukoActivity, Ui.PAGE_TOP),
                Ui.dp(this@RukoActivity, Ui.PAGE_PAD), Ui.dp(this@RukoActivity, 32f))
        }
        col.addView(Ui.label(this, "Ruko Shield · Pro", prefs.accent))
        col.addView(Ui.spacer(this, 8))
        col.addView(Ui.title(this, "Stop. Check.\nThen pay."))
        col.addView(Ui.spacer(this, 10))
        col.addView(Ui.body(this,
            "Paste a suspicious message, link or UPI request here. " +
            "The check happens on your phone — nothing leaves it.",
            dim = true))
        col.addView(Ui.spacer(this, 20))

        val input = EditText(this).apply {
            hint = "Paste a message or link…"
            textSize = 15f
            setTextColor(Ui.TEXT)
            setHintTextColor(Ui.TEXT_DIM)
            background = Ui.glass(this@RukoActivity, Ui.RADIUS_CARD)
            setLineSpacing(0f, 1.4f)
            setPadding(Ui.dp(this@RukoActivity, 18f), Ui.dp(this@RukoActivity, 16f),
                Ui.dp(this@RukoActivity, 18f), Ui.dp(this@RukoActivity, 16f))
            minLines = 4
            gravity = android.view.Gravity.TOP
        }
        col.addView(input)
        col.addView(Ui.spacer(this, 14))

        val resultBox = Ui.column(this).apply { visibility = View.GONE }
        val verdictView = Ui.title(this, "", 24f)
        val reasonsView = Ui.body(this, "", dim = true)
        resultBox.addView(verdictView)
        resultBox.addView(Ui.spacer(this, 8))
        resultBox.addView(reasonsView)
        col.addView(resultBox)
        col.addView(Ui.spacer(this, 16))

        val checkButton = TextView(this).apply {
            text = "CHECK NOW"
            textSize = 13f
            letterSpacing = 0.18f
            typeface = Ui.TF_MEDIUM
            gravity = android.view.Gravity.CENTER
            minimumHeight = Ui.dp(this@RukoActivity, 54f)
            setTextColor(Color.WHITE)
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = Ui.dp(this@RukoActivity, Ui.RADIUS_ROW).toFloat()
                setColor(prefs.accent)
            }
            setPadding(0, Ui.dp(this@RukoActivity, 16f), 0, Ui.dp(this@RukoActivity, 16f))
            setOnClickListener {
                val result = RukoEngine.check(input.text.toString())
                val (headline, color) = when (result.verdict) {
                    RukoEngine.Verdict.RED ->
                        "🔴 STOP — this looks like a scam (${result.score}/100)" to 0xFFE57373.toInt()
                    RukoEngine.Verdict.YELLOW ->
                        "🟡 CAREFUL — something is off (${result.score}/100)" to 0xFFFFD54F.toInt()
                    RukoEngine.Verdict.GREEN ->
                        "🟢 No scam pattern found (${result.score}/100)" to 0xFF81C784.toInt()
                }
                verdictView.text = headline
                verdictView.setTextColor(color)
                reasonsView.text = result.reasons.joinToString("\n") { "•  $it" } +
                    "\n\nNote: this is a pattern-based warning, not a guarantee. " +
                    "Never share your OTP/PIN with anyone. If fraud has happened, call 1930 immediately."
                resultBox.visibility = View.VISIBLE
                if (premium) Ui.entrance(resultBox, true)
            }
            Ui.pressable(this, premium)
        }
        col.addView(checkButton)

        scroll.addView(col)
        setContentView(scroll)
        if (premium) Ui.entrance(col, true)
    }
}

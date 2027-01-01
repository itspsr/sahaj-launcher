package com.itspsr.sahaj

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

abstract class PanelBase : Activity() {
    private lateinit var prefs: Prefs
    private lateinit var list: ScrollView
    protected lateinit var cards: LinearLayout
    private var ink = Color.WHITE
    private var tile = Color.DKGRAY
    private fun dp(n: Int) = Ui.dp(this, n.toFloat())

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        prefs = Prefs(this)
        drawPanel()
    }

    protected fun row(label: String, onTap: (() -> Unit)? = null) = TextView(this).apply {
        text = label
        setTextColor(ink)
        textSize = 15f
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(52)
        setPadding(dp(18),dp(13),dp(18),dp(13))
        background = GradientDrawable().apply {
            setColor(tile)
            cornerRadius = dp(16).toFloat()
        }
        layoutParams = LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(10) }
        if (onTap != null) setOnClickListener { onTap() }
    }

    private fun drawPanel() {
        val mode = prefs.panelStyle
        ink = if (mode == 3) 0xFF141720.toInt() else Color.WHITE
        tile = intArrayOf(0xFF334569.toInt(),0xFF272932.toInt(),0xFF111111.toInt(),Color.WHITE)[mode]
        val bg = intArrayOf(0xFF182747.toInt(),0xFF15161B.toInt(),Color.BLACK,0xFFEDEFF5.toInt())[mode]
        val root = Ui.column(this).apply {
            setBackgroundColor(bg)
            setPadding(dp(20),dp(24),dp(20),dp(12))
        }
        root.addView(row("‹   Panel") { finish() }.apply { textSize = 21f })
        val modes = Ui.row(this)
        Studio.panels.forEachIndexed { i, name ->
            modes.addView(row(name) {
                prefs.panelStyle = i
                drawPanel()
            }.apply {
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(0,0,0,0)
                if (mode == i) {
                    isSelected = true
                    setBackgroundColor(0xFFFFD58C.toInt())
                    setTextColor(Color.BLACK)
                }
                layoutParams = LinearLayout.LayoutParams(0,dp(48),1f).apply {
                    marginEnd = dp(6)
                    bottomMargin = dp(14)
                }
            })
        }
        root.addView(modes)
        cards = Ui.column(this)
        list = ScrollView(this).apply { addView(cards) }
        root.addView(list,LinearLayout.LayoutParams(-1,0,1f))
        addActions(root)
        setContentView(root)
        refresh()
    }

    protected abstract fun addActions(root: LinearLayout)
    abstract fun refresh()
}

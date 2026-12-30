package com.itspsr.sahaj

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*

/** Preserve the host views when changing cards. The child keeps its own touch handling. */
class WidgetDeck(context: Context, private val prefs: Prefs) : LinearLayout(context) {
    private val pages = ViewFlipper(context)
    private val counter = TextView(context)
    private val day = TextView(context)
    private fun dp(n:Int) = Ui.dp(context,n.toFloat())

    init {
        orientation = VERTICAL
        val strip = Ui.row(context).apply {
            background = Ui.frost(context,24f)
        }
        fun step(label:String,description:String,delta:Int) {
            strip.addView(TextView(context).apply {
                text = label
                textSize = 24f
                setTextColor(Ui.TEXT)
                gravity = Gravity.CENTER
                contentDescription = description
                setOnClickListener { show(delta) }
            }, LinearLayout.LayoutParams(dp(58),dp(48)))
        }
        step("‹","Previous widget",-1)
        counter.gravity = Gravity.CENTER
        counter.setTextColor(Ui.TEXT)
        counter.textSize = 14f
        strip.addView(counter,LinearLayout.LayoutParams(0,dp(48),1f))
        step("›","Next widget",1)
        addView(strip)
        addView(Ui.spacer(context,8))
        addView(pages, LinearLayout.LayoutParams(-1,-2))
        day.apply {
            gravity = Gravity.CENTER
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Ui.TEXT)
            background = Ui.frost(context,22f)
            setPadding(dp(8),dp(14),dp(8),dp(14))
        }
        append(day,-2)
    }

    fun update(date:String, battery:String, weather:String) {
        day.text = listOf(date,battery,weather).filter { it.isNotBlank() }.joinToString("\n")
    }

    fun append(child:View, heightPx:Int) {
        pages.addView(child,FrameLayout.LayoutParams(-1,heightPx))
    }

    fun show(delta:Int = 0) {
        val page = SignatureLogic.page(prefs.stackPage, delta, pages.childCount)
        if (prefs.stackPage != page) prefs.stackPage = page
        pages.displayedChild = page
        val name = if (page == 0) "Today" else "Widget"
        counter.text = "$name   ·   ${page+1} / ${pages.childCount}"
        if (delta != 0) counter.announceForAccessibility(counter.text)
    }
}

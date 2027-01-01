package com.itspsr.sahaj

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import java.util.Calendar
import java.util.Locale
import java.text.SimpleDateFormat
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*

/** Preserve the host views when changing cards. The child keeps its own touch handling. */
class WidgetDeck(context: Context, private val prefs: Prefs) : LinearLayout(context) {
    private val pages = ViewFlipper(context)
    private val counter = TextView(context)
    private val week = Ui.row(context)
    private var dateKey = ""
    private fun dp(n:Int) = Ui.dp(context,n.toFloat())

    init {
        orientation = VERTICAL
        val strip = Ui.row(context).apply {
            background = Ui.frost(context, Ui.RADIUS_CARD)
        }
        fun step(label:String,description:String,delta:Int) {
            strip.addView(TextView(context).apply {
                text = label
                textSize = 24f
                setTextColor(Ui.TEXT)
                gravity = Gravity.CENTER
                contentDescription = description
                setOnClickListener { show(delta) }
            }, LinearLayout.LayoutParams(dp(56),dp(48)))
        }
        step("‹","Previous widget",-1)
        counter.gravity = Gravity.CENTER
        counter.setTextColor(Ui.TEXT)
        counter.textSize = 13.5f
        counter.letterSpacing = 0.04f
        strip.addView(counter,LinearLayout.LayoutParams(0,dp(48),1f))
        step("›","Next widget",1)
        addView(strip)
        addView(Ui.spacer(context,10))
        addView(pages, LinearLayout.LayoutParams(-1,-2))
        week.background = Ui.frost(context, Ui.RADIUS_CARD)
        week.setPadding(dp(6),dp(6),dp(6),dp(6))
        append(week,-2)
    }

    fun update() {
        val date = Calendar.getInstance()
        val key = "${date.timeZone.id}/${date.get(Calendar.YEAR)}/${date.get(Calendar.DAY_OF_YEAR)}"
        if (key == dateKey) return
        dateKey = key
        week.removeAllViews()
        val day = SimpleDateFormat("EEE", Locale.getDefault())
        val full = SimpleDateFormat("EEEE, d MMMM",Locale.getDefault())
        val today = Math.floorMod(date.get(Calendar.DAY_OF_WEEK) - date.firstDayOfWeek,7)
        date.add(Calendar.DATE,-today)
        repeat(7) { i ->
            val time = date.timeInMillis
            val cell = TextView(context).apply {
                text = day.format(date.time).let { it.substring(0,it.offsetByCodePoints(0,1)) } + "\n" + date.get(Calendar.DAY_OF_MONTH)
                gravity = Gravity.CENTER
                textSize = 13.5f
                setLineSpacing(0f, 1.3f)
                minimumHeight = dp(56)
                contentDescription = "Open calendar for " + full.format(date.time)
                isSelected = i == today
                setTextColor(if (isSelected) Ui.BG else Ui.TEXT)
                if (isSelected) {
                    typeface = Typeface.DEFAULT_BOLD
                    background = android.graphics.drawable.GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        setColor(0xFFFFDAAC.toInt())
                    }
                }
                setOnClickListener {
                    val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                        .appendPath(time.toString()).build()
                    try { context.startActivity(Intent(Intent.ACTION_VIEW,uri)) }
                    catch (_: Exception) { Toast.makeText(context,"No calendar available",Toast.LENGTH_SHORT).show() }
                }
            }
            week.addView(cell,LinearLayout.LayoutParams(0,-2,1f))
            date.add(Calendar.DATE,1)
        }
    }

    fun append(child:View, heightPx:Int) {
        pages.addView(child,FrameLayout.LayoutParams(-1,heightPx))
    }

    fun show(delta:Int = 0) {
        val page = SignatureLogic.page(prefs.stackPage, delta, pages.childCount)
        if (prefs.stackPage != page) prefs.stackPage = page
        pages.displayedChild = page
        val controls = getChildAt(0) as LinearLayout
        for (i in intArrayOf(0,2)) controls.getChildAt(i).visibility =
            if (pages.childCount > 1) View.VISIBLE else View.GONE
        val name = if (page == 0) "Today" else "Widget"
        counter.text = "$name   ·   ${page+1} / ${pages.childCount}"
        if (delta != 0) counter.announceForAccessibility(counter.text)
    }
}

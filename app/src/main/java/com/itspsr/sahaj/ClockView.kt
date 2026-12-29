package com.itspsr.sahaj

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import android.view.animation.DecelerateInterpolator
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The Clean Home clock, drawn by hand (no assets, no fonts bundled).
 * Six styles: Flip Clock (two big tiles HH | MM with a split-flap line
 * and a subtle flip on minute change — original drawing inspired by the
 * classic flip-clock layout, no HTC assets), Thin Minimal, Bold Modern,
 * Analog Premium, LED Digital, Stacked.
 *
 * Battery: static drawing; only the flip style animates, once per minute,
 * for ~450ms, and only while the home screen is visible (the activity
 * drives updates from ACTION_TIME_TICK).
 */
class ClockView(context: Context) : View(context) {

    var style: Int = Customise.CLOCK_FLIP
    var sizePct: Int = 100          // 70..130
    var textColor: Int = Ui.TEXT
    var accentColor: Int = Data100.DEFAULT_ACCENT
    var premium: Boolean = true

    private var hour24 = 0
    private var minute = 0
    private var second = 0
    private var is24Hour = true
    private var amPm = ""

    // Flip animation state
    private var prevHourText = ""
    private var prevMinuteText = ""
    private var flipProgress = 1f   // 1 = settled
    private var flipAnimator: ValueAnimator? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    fun setTime(cal: Calendar, is24HourFormat: Boolean) {
        hour24 = cal.get(Calendar.HOUR_OF_DAY)
        minute = cal.get(Calendar.MINUTE)
        second = cal.get(Calendar.SECOND)
        is24Hour = is24HourFormat
        amPm = if (is24Hour) "" else if (hour24 < 12) "AM" else "PM"
        val (h, m) = Customise.hourMinute(hour24, minute, is24Hour)
        if (style == Customise.CLOCK_FLIP && premium &&
            prevMinuteText.isNotEmpty() && (m != prevMinuteText || h != prevHourText) &&
            isShown
        ) {
            startFlip()
        } else {
            prevHourText = h
            prevMinuteText = m
            flipProgress = 1f
        }
        invalidate()
    }

    private fun startFlip() {
        flipAnimator?.cancel()
        flipProgress = 0f
        flipAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 520
            interpolator = android.view.animation.PathInterpolator(0.3f, 0f, 0.2f, 1f)
            addUpdateListener {
                flipProgress = it.animatedValue as Float
                if (flipProgress >= 1f) {
                    val (h, m) = Customise.hourMinute(hour24, minute, is24Hour)
                    prevHourText = h
                    prevMinuteText = m
                }
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        flipAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    /** Height in dp for the current style/size, used by the layout. */
    fun desiredHeightDp(): Int {
        val base = when (style) {
            Customise.CLOCK_FLIP -> 150
            Customise.CLOCK_ANALOG -> 210
            Customise.CLOCK_STACKED -> 230
            else -> 120
        }
        return (base * sizePct / 100f).toInt().coerceAtLeast(70)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        when (style) {
            Customise.CLOCK_FLIP -> drawFlip(canvas, w, h)
            Customise.CLOCK_ANALOG -> drawAnalog(canvas, w, h)
            Customise.CLOCK_STACKED -> drawStacked(canvas, w, h)
            Customise.CLOCK_LED -> drawLed(canvas, w, h)
            Customise.CLOCK_NEON -> drawNeon(canvas, w, h)
            Customise.CLOCK_SERIF -> drawSerif(canvas, w, h)
            Customise.CLOCK_OUTLINE -> drawOutline(canvas, w, h)
            Customise.CLOCK_GRADIENT -> drawGradient(canvas, w, h)
            Customise.CLOCK_BOLD -> drawSimple(canvas, w, h, bold = true)
            else -> drawSimple(canvas, w, h, bold = false)
        }
    }

    private fun timeText(): String {
        val (hh, mm) = Customise.hourMinute(hour24, minute, is24Hour)
        return "$hh:$mm"
    }

    private fun drawSimple(canvas: Canvas, w: Float, h: Float, bold: Boolean) {
        textPaint.typeface = if (bold) Ui.TF_BOLD
            else Ui.TF_THIN
        textPaint.color = textColor
        textPaint.setShadowLayer(12f, 0f, 3f, Color.argb(140, 0, 0, 0))
        fitText("00:00", w * 0.92f, h * 0.82f)
        val fm = textPaint.fontMetrics
        canvas.drawText(timeText(), w / 2f, h / 2f - (fm.ascent + fm.descent) / 2f, textPaint)
        drawAmPm(canvas, w, h)
    }

    private fun drawNeon(canvas: Canvas, w: Float, h: Float) {
        textPaint.typeface = Ui.TF_LIGHT
        fitText("00:00", w * 0.92f, h * 0.82f)
        val fm = textPaint.fontMetrics
        val baseline = h / 2f - (fm.ascent + fm.descent) / 2f
        // Layered glow passes, then a bright core.
        textPaint.color = accentColor
        textPaint.setShadowLayer(46f, 0f, 0f, accentColor)
        canvas.drawText(timeText(), w / 2f, baseline, textPaint)
        textPaint.setShadowLayer(24f, 0f, 0f, accentColor)
        canvas.drawText(timeText(), w / 2f, baseline, textPaint)
        textPaint.color = Color.WHITE
        textPaint.setShadowLayer(10f, 0f, 0f, accentColor)
        canvas.drawText(timeText(), w / 2f, baseline, textPaint)
        textPaint.clearShadowLayer()
        drawAmPm(canvas, w, h)
    }

    private fun drawSerif(canvas: Canvas, w: Float, h: Float) {
        textPaint.typeface = Ui.TF_SERIF
        textPaint.color = textColor
        textPaint.setShadowLayer(12f, 0f, 3f, Color.argb(140, 0, 0, 0))
        fitText("00:00", w * 0.92f, h * 0.82f)
        val fm = textPaint.fontMetrics
        canvas.drawText(timeText(), w / 2f, h / 2f - (fm.ascent + fm.descent) / 2f, textPaint)
        // Elegant hairline + accent diamond under the time.
        val y = h * 0.9f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.6f
        paint.color = accentColor
        canvas.drawLine(w * 0.32f, y, w * 0.46f, y, paint)
        canvas.drawLine(w * 0.54f, y, w * 0.68f, y, paint)
        paint.style = Paint.Style.FILL
        val d = h * 0.035f
        val path = android.graphics.Path().apply {
            moveTo(w / 2f, y - d); lineTo(w / 2f + d, y)
            lineTo(w / 2f, y + d); lineTo(w / 2f - d, y); close()
        }
        canvas.drawPath(path, paint)
        drawAmPm(canvas, w, h)
    }

    private fun drawOutline(canvas: Canvas, w: Float, h: Float) {
        textPaint.typeface = Ui.TF_BOLD
        fitText("00:00", w * 0.94f, h * 0.84f)
        val fm = textPaint.fontMetrics
        val baseline = h / 2f - (fm.ascent + fm.descent) / 2f
        textPaint.style = Paint.Style.STROKE
        textPaint.strokeWidth = (textPaint.textSize * 0.022f).coerceAtLeast(2f)
        textPaint.color = textColor
        textPaint.setShadowLayer(10f, 0f, 2f, Color.argb(120, 0, 0, 0))
        canvas.drawText(timeText(), w / 2f, baseline, textPaint)
        textPaint.style = Paint.Style.FILL
        textPaint.clearShadowLayer()
        drawAmPm(canvas, w, h)
    }

    private fun drawGradient(canvas: Canvas, w: Float, h: Float) {
        textPaint.typeface = Ui.TF_BOLD
        fitText("00:00", w * 0.92f, h * 0.82f)
        val fm = textPaint.fontMetrics
        val baseline = h / 2f - (fm.ascent + fm.descent) / 2f
        textPaint.shader = android.graphics.LinearGradient(
            w * 0.12f, 0f, w * 0.88f, 0f,
            accentColor, Color.WHITE, android.graphics.Shader.TileMode.CLAMP
        )
        textPaint.setShadowLayer(14f, 0f, 3f, Color.argb(130, 0, 0, 0))
        canvas.drawText(timeText(), w / 2f, baseline, textPaint)
        textPaint.shader = null
        textPaint.clearShadowLayer()
        drawAmPm(canvas, w, h)
    }

    private fun drawLed(canvas: Canvas, w: Float, h: Float) {
        // Dark pill backdrop + glowing monospace digits.
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(120, 0, 0, 0)
        val rect = RectF(w * 0.08f, h * 0.16f, w * 0.92f, h * 0.84f)
        canvas.drawRoundRect(rect, h * 0.18f, h * 0.18f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        paint.color = Color.argb(70, 255, 255, 255)
        canvas.drawRoundRect(rect, h * 0.18f, h * 0.18f, paint)
        paint.style = Paint.Style.FILL

        textPaint.typeface = Typeface.MONOSPACE
        textPaint.color = accentColor
        textPaint.setShadowLayer(22f, 0f, 0f, accentColor)
        fitText("00:00", w * 0.76f, h * 0.52f)
        val fm = textPaint.fontMetrics
        canvas.drawText(timeText(), w / 2f, h / 2f - (fm.ascent + fm.descent) / 2f, textPaint)
        textPaint.clearShadowLayer()
        drawAmPm(canvas, w, h)
    }

    private fun drawStacked(canvas: Canvas, w: Float, h: Float) {
        val (hh, mm) = Customise.hourMinute(hour24, minute, is24Hour)
        textPaint.typeface = Ui.TF_BOLD
        textPaint.setShadowLayer(12f, 0f, 3f, Color.argb(140, 0, 0, 0))
        fitText("00", w * 0.7f, h * 0.46f)
        var fm = textPaint.fontMetrics
        textPaint.color = textColor
        canvas.drawText(hh, w / 2f, h * 0.26f - (fm.ascent + fm.descent) / 2f, textPaint)
        textPaint.color = accentColor
        fm = textPaint.fontMetrics
        canvas.drawText(mm, w / 2f, h * 0.74f - (fm.ascent + fm.descent) / 2f, textPaint)
        drawAmPm(canvas, w, h)
    }

    private fun drawAnalog(canvas: Canvas, w: Float, h: Float) {
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) * 0.46f
        // Dial: glass disc + hairline rim
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(46, 255, 255, 255)
        canvas.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.6f
        paint.color = Color.argb(90, 255, 255, 255)
        canvas.drawCircle(cx, cy, r, paint)
        // Hour ticks
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0 - 90)
            val major = i % 3 == 0
            val inner = r * if (major) 0.84f else 0.9f
            paint.strokeWidth = if (major) 4f else 2f
            paint.color = if (major) textColor else Color.argb(150, 255, 255, 255)
            paint.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(
                cx + (inner * cos(a)).toFloat(), cy + (inner * sin(a)).toFloat(),
                cx + (r * 0.95f * cos(a)).toFloat(), cy + (r * 0.95f * sin(a)).toFloat(),
                paint
            )
        }
        val (hourAngle, minuteAngle, _) =
            Customise.analogAngles(hour24, minute, second)
        fun hand(angleDeg: Float, length: Float, widthPx: Float, color: Int) {
            val a = Math.toRadians(angleDeg - 90.0)
            paint.strokeWidth = widthPx
            paint.color = color
            paint.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(cx, cy,
                cx + (length * cos(a)).toFloat(), cy + (length * sin(a)).toFloat(), paint)
        }
        hand(hourAngle, r * 0.52f, r * 0.055f, textColor)
        hand(minuteAngle, r * 0.78f, r * 0.04f, textColor)
        // No second hand: clock updates once a minute, so it would jump.
        // A short accent tail on the minute hand keeps the accent touch.
        hand(minuteAngle + 180f, r * 0.16f, r * 0.02f, accentColor)
        paint.style = Paint.Style.FILL
        paint.color = accentColor
        canvas.drawCircle(cx, cy, r * 0.045f, paint)
    }

    /**
     * Flip-tile clock: two big rounded tiles (HH | MM), split-flap line
     * across the middle, soft shadow. On minute change the tile flips:
     * the old top half folds down and the new bottom half unfolds.
     * All drawn here — no copied assets.
     */
    private fun drawFlip(canvas: Canvas, w: Float, h: Float) {
        val (hh, mm) = Customise.hourMinute(hour24, minute, is24Hour)
        val gap = w * 0.035f
        val tileW = min((w - gap) / 2f, h * 1.06f)
        val tileH = min(h * 0.94f, tileW * 0.98f)
        val totalW = tileW * 2 + gap
        val left = (w - totalW) / 2f
        val top = (h - tileH) / 2f
        drawFlipTile(canvas, RectF(left, top, left + tileW, top + tileH),
            prevHourText.ifEmpty { hh }, hh)
        drawFlipTile(canvas, RectF(left + tileW + gap, top, left + totalW, top + tileH),
            prevMinuteText.ifEmpty { mm }, mm)
        drawAmPm(canvas, w, h)
    }

    private fun drawFlipTile(canvas: Canvas, rect: RectF, oldText: String, newText: String) {
        val radius = rect.height() * 0.13f
        // Soft shadow
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(90, 0, 0, 0)
        canvas.drawRoundRect(
            RectF(rect.left, rect.top + rect.height() * 0.03f, rect.right, rect.bottom + rect.height() * 0.03f),
            radius, radius, paint)
        // Tile body: near-black glass so digits pop on any wallpaper
        paint.color = Color.argb(228, 10, 10, 13)
        canvas.drawRoundRect(rect, radius, radius, paint)
        // Top sheen
        paint.color = Color.argb(18, 255, 255, 255)
        canvas.save()
        canvas.clipRect(rect.left, rect.top, rect.right, rect.centerY())
        canvas.drawRoundRect(rect, radius, radius, paint)
        canvas.restore()

        textPaint.typeface = Ui.TF_BOLD
        textPaint.color = textColor
        textPaint.clearShadowLayer()
        fitText("00", rect.width() * 0.86f, rect.height() * 0.72f)
        val fm = textPaint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        val cx = rect.centerX()

        if (flipProgress >= 1f || oldText == newText) {
            canvas.drawText(newText, cx, baseline, textPaint)
        } else {
            val p = flipProgress
            // Settled halves: new top (revealed), old bottom (waiting)
            canvas.save()
            canvas.clipRect(rect.left, rect.top, rect.right, rect.centerY())
            canvas.drawText(newText, cx, baseline, textPaint)
            canvas.restore()
            canvas.save()
            canvas.clipRect(rect.left, rect.centerY(), rect.right, rect.bottom)
            canvas.drawText(oldText, cx, baseline, textPaint)
            canvas.restore()
            // Folding flap: first half old top folds down, then new bottom unfolds
            if (p < 0.5f) {
                val scaleY = 1f - p * 2f
                canvas.save()
                canvas.clipRect(rect.left, rect.top, rect.right, rect.centerY())
                canvas.translate(0f, rect.centerY())
                canvas.scale(1f, scaleY)
                canvas.translate(0f, -rect.centerY())
                canvas.drawText(oldText, cx, baseline, textPaint)
                canvas.restore()
                shadeFlap(canvas, rect, topHalf = true, alpha = (p * 2f * 90).toInt())
            } else {
                val scaleY = (p - 0.5f) * 2f
                canvas.save()
                canvas.clipRect(rect.left, rect.centerY(), rect.right, rect.bottom)
                canvas.translate(0f, rect.centerY())
                canvas.scale(1f, scaleY)
                canvas.translate(0f, -rect.centerY())
                canvas.drawText(newText, cx, baseline, textPaint)
                canvas.restore()
                shadeFlap(canvas, rect, topHalf = false, alpha = ((1f - p) * 2f * 90).toInt())
            }
        }
        // Split-flap line + side notches
        paint.color = Color.argb(160, 0, 0, 0)
        canvas.drawRect(rect.left, rect.centerY() - 1.2f, rect.right, rect.centerY() + 1.2f, paint)
        paint.color = Color.argb(60, 255, 255, 255)
        canvas.drawRect(rect.left, rect.centerY() + 1.2f, rect.right, rect.centerY() + 2.2f, paint)
        // Hairline rim
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.4f
        paint.color = Color.argb(70, 255, 255, 255)
        canvas.drawRoundRect(rect, radius, radius, paint)
        paint.style = Paint.Style.FILL
    }

    private fun shadeFlap(canvas: Canvas, rect: RectF, topHalf: Boolean, alpha: Int) {
        paint.color = Color.argb(alpha.coerceIn(0, 120), 0, 0, 0)
        if (topHalf) canvas.drawRect(rect.left, rect.top, rect.right, rect.centerY(), paint)
        else canvas.drawRect(rect.left, rect.centerY(), rect.right, rect.bottom, paint)
    }

    private fun drawAmPm(canvas: Canvas, w: Float, h: Float) {
        if (amPm.isEmpty()) return
        textPaint.typeface = Ui.TF_MEDIUM
        textPaint.color = accentColor
        textPaint.textSize = h * 0.11f
        textPaint.clearShadowLayer()
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(amPm, w * 0.97f, h * 0.2f, textPaint)
        textPaint.textAlign = Paint.Align.CENTER
    }

    // fitText cache: measureText on every draw (incl. flip animation
    // frames) was wasted work; size only changes with view size/style.
    private var fitKey = ""
    private var fitSize = 0f

    /** Set textPaint.textSize so [text] fits within maxW x maxH. */
    private fun fitText(text: String, maxW: Float, maxH: Float) {
        val key = "$style|${text.length}|${maxW.toInt()}|${maxH.toInt()}|" +
            (textPaint.typeface?.hashCode() ?: 0)
        if (key == fitKey && fitSize > 0f) {
            textPaint.textSize = fitSize
            return
        }
        var size = maxH
        textPaint.textSize = size
        val measured = textPaint.measureText(text)
        if (measured > maxW && measured > 0) size *= maxW / measured
        textPaint.textSize = size
        fitKey = key
        fitSize = size
    }
}

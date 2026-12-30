package com.itspsr.sahaj

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.graphics.Typeface
import android.util.LruCache
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Applies the 100 icon styles (10 shapes x 10 treatments) to any app icon
 * at draw time. Styled bitmaps live in a small LRU memory cache keyed by
 * component+style+size — no disk cache, no churn, decoded at display size.
 */
object IconStyler {

    // ~8MB of icons max; each icon is tiny (display size only).
    private val cache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun clearCache() = cache.evictAll()

    /** Synchronous cache peek so scrolling never spawns work for known icons. */
    fun peek(component: String, sizePx: Int, shape: Int, treatment: Int, accent: Int): Bitmap? =
        cache.get("$component|$shape|$treatment|$sizePx|$accent")

    fun styled(
        component: String,
        drawable: Drawable,
        sizePx: Int,
        shape: Int,
        treatment: Int,
        accent: Int,
        label: String = ""
    ): Bitmap {
        val key = "$component|$shape|$treatment|$sizePx|$accent"
        cache.get(key)?.let { return it }
        var raw = renderDrawable(drawable, sizePx)
        if (isMostlyTransparent(raw)) {
            // Some OEM/adaptive icons draw blank at shaped bounds. Retry a
            // plain full-bounds draw; if still blank, letter avatar wins —
            // an icon cell must NEVER be empty.
            raw.recycle()
            raw = renderDrawable(drawable, sizePx, plain = true)
            if (isMostlyTransparent(raw)) {
                raw.recycle()
                val ph = placeholder(label.ifEmpty { component }, sizePx, accent)
                cache.put(key, ph)
                return ph
            }
        }

        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val oc = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.colorFilter = treatmentFilter(treatment, accent)

        val path = shapePath(shape, sizePx.toFloat())
        if (path != null) {
            oc.save()
            oc.clipPath(path)
            if (treatment == 0 || treatment == 9) {
                val plate = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = android.graphics.LinearGradient(0f,0f,sizePx.toFloat(),sizePx.toFloat(),
                        Color.argb(126,Color.red(accent),Color.green(accent),Color.blue(accent)),
                        0xCC181A22.toInt(),android.graphics.Shader.TileMode.CLAMP)
                }
                oc.drawPath(path, plate)
                val inset = sizePx * when { treatment == 9 -> .19f; shape in 4..8 -> .13f; else -> .02f }
                oc.drawBitmap(raw,null,RectF(inset,inset,sizePx-inset,sizePx-inset),paint)
            } else oc.drawBitmap(raw, 0f, 0f, paint)
            oc.restore()
            // Hairline / neon edge
            val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = when (treatment) {
                    4 -> sizePx * 0.045f // neon edge
                    5 -> sizePx * 0.03f  // glass rim
                    else -> sizePx * 0.018f
                }
                color = when (treatment) {
                    4 -> accent
                    5 -> Color.argb(160, 255, 255, 255)
                    else -> Color.argb(38, 255, 255, 255)
                }
            }
            oc.drawPath(path, edge)
        } else {
            oc.drawBitmap(raw, 0f, 0f, paint)
        }
        if (treatment == 9) {
            val marker = Paint(Paint.ANTI_ALIAS_FLAG)
            marker.color = 0xFF171A25.toInt()
            oc.drawCircle(sizePx*.77f,sizePx*.77f,sizePx*.118f,marker)
            marker.color = accent
            oc.drawCircle(sizePx*.77f,sizePx*.77f,sizePx*.084f,marker)
        }
        if (treatment == 5) { // glass sheen, clipped to the icon shape
            val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(30, 255, 255, 255)
            }
            oc.save()
            if (path != null) oc.clipPath(path)
            else oc.clipRect(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
            oc.drawRect(0f, 0f, sizePx.toFloat(), sizePx * 0.42f, sheen)
            oc.restore()
        }
        raw.recycle()
        cache.put(key, out)
        return out
    }


    /**
     * Draw any icon drawable into a square bitmap, correctly.
     *
     * Adaptive icons (the norm since Android 8) are two 108dp layers meant
     * to be viewed through a 72dp window: each layer must be drawn with
     * ~25% overscan on every side, otherwise OEMs crop the glyph or, on
     * some builds, render a blank/transparent result. Legacy icons get a
     * small inset. The drawable is mutate()d first so shared constant-state
     * bounds are never corrupted for other users of the same icon.
     */
    private fun renderDrawable(drawable: Drawable, sizePx: Int, plain: Boolean = false): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        try {
            val d = drawable.mutate()
            if (!plain && d is AdaptiveIconDrawable) {
                val over = (sizePx * 0.25f).toInt()
                d.background?.let { bg ->
                    bg.mutate().setBounds(-over, -over, sizePx + over, sizePx + over)
                    bg.draw(canvas)
                }
                d.foreground?.let { fg ->
                    fg.mutate().setBounds(-over, -over, sizePx + over, sizePx + over)
                    fg.draw(canvas)
                }
                if (d.background == null && d.foreground == null) {
                    d.setBounds(0, 0, sizePx, sizePx)
                    d.draw(canvas)
                }
            } else {
                val inset = if (plain) 0 else (sizePx * 0.04f).toInt()
                d.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                d.draw(canvas)
            }
        } catch (_: Exception) {
            // Caller checks transparency and falls back to a letter avatar.
        }
        return bmp
    }

    /** True when >92% of sampled pixels are (near-)transparent. */
    private fun isMostlyTransparent(bmp: Bitmap): Boolean {
        val step = maxOf(1, bmp.width / 16)
        var total = 0
        var clear = 0
        var y = step / 2
        while (y < bmp.height) {
            var x = step / 2
            while (x < bmp.width) {
                total++
                if (Color.alpha(bmp.getPixel(x, y)) < 24) clear++
                x += step
            }
            y += step
        }
        return total == 0 || clear * 100 / total > 92
    }

    /**
     * Premium letter avatar shown instantly while the real icon loads, and
     * permanently if every icon source fails. Same app -> same colour.
     */
    fun placeholder(label: String, sizePx: Int, accent: Int): Bitmap {
        val key = "ph|$label|$sizePx|$accent"
        cache.get(key)?.let { return it }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SmartLogic.PLACEHOLDER_COLORS[SmartLogic.placeholderColorIndex(label)]
        }
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        canvas.drawRoundRect(rect, sizePx * 0.26f, sizePx * 0.26f, bg)
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1f, sizePx * 0.018f)
            color = Color.argb(70, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, sizePx * 0.26f, sizePx * 0.26f, rim)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 242, 237, 228)
            textAlign = Paint.Align.CENTER
            textSize = sizePx * 0.44f
            typeface = Ui.TF_LIGHT
        }
        val fm = text.fontMetrics
        val baseline = sizePx / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(SmartLogic.placeholderInitial(label), sizePx / 2f, baseline, text)
        cache.put(key, bmp)
        return bmp
    }

    private fun treatmentFilter(treatment: Int, accent: Int): ColorMatrixColorFilter? {
        val m = ColorMatrix()
        when (treatment) {
            0 -> return null // Original
            1 -> { // Mono accent: true luminance tinted with the accent colour
                val r = Color.red(accent) / 255f
                val g = Color.green(accent) / 255f
                val b = Color.blue(accent) / 255f
                m.set(
                    floatArrayOf(
                        0.299f * r, 0.587f * r, 0.114f * r, 0f, 6f,
                        0.299f * g, 0.587f * g, 0.114f * g, 0f, 6f,
                        0.299f * b, 0.587f * b, 0.114f * b, 0f, 6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            2 -> m.setSaturation(0f) // Grayscale
            3 -> { m.setSaturation(0.45f); m.postConcat(brightness(18f)) } // Pastel
            4 -> m.setSaturation(1.25f) // Neon edge (edge drawn separately)
            5 -> { m.setSaturation(0.85f); m.postConcat(brightness(10f)) } // Glass
            6 -> { m.setSaturation(0.72f); m.postConcat(scale(0.74f)) } // Dark (readable on black)
            7 -> { m.setSaturation(0.5f); m.postConcat(brightness(34f)) } // Light
            8 -> { // Duotone: shadows -> charcoal, highlights -> accent
                val r = Color.red(accent) / 255f
                val g = Color.green(accent) / 255f
                val b = Color.blue(accent) / 255f
                m.set(
                    floatArrayOf(
                        0.299f * r, 0.587f * r, 0.114f * r, 0f, 12f,
                        0.299f * g, 0.587f * g, 0.114f * g, 0f, 12f,
                        0.299f * b, 0.587f * b, 0.114f * b, 0f, 16f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            else -> return null
        }
        return ColorMatrixColorFilter(m)
    }

    private fun brightness(v: Float): ColorMatrix = ColorMatrix(
        floatArrayOf(
            1f, 0f, 0f, 0f, v,
            0f, 1f, 0f, 0f, v,
            0f, 0f, 1f, 0f, v,
            0f, 0f, 0f, 1f, 0f
        )
    )

    private fun scale(s: Float): ColorMatrix = ColorMatrix(
        floatArrayOf(
            s, 0f, 0f, 0f, 0f,
            0f, s, 0f, 0f, 0f,
            0f, 0f, s, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )

    private fun shapePath(shape: Int, s: Float): Path? {
        val r = RectF(0f, 0f, s, s)
        return when (shape) {
            0 -> Path().apply { addOval(r, Path.Direction.CW) } // Circle
            1 -> Path().apply { addRoundRect(r, s * 0.26f, s * 0.26f, Path.Direction.CW) } // Rounded
            2 -> Path().apply { addRoundRect(r, s * 0.38f, s * 0.38f, Path.Direction.CW) } // Squircle-ish
            3 -> Path().apply { addRect(r, Path.Direction.CW) } // Square
            4 -> Path().apply { // Teardrop
                moveTo(s * 0.5f, 0f)
                cubicTo(s * 0.95f, s * 0.18f, s, s * 0.55f, s * 0.86f, s * 0.82f)
                cubicTo(s * 0.72f, s, s * 0.28f, s, s * 0.14f, s * 0.82f)
                cubicTo(0f, s * 0.55f, s * 0.05f, s * 0.18f, s * 0.5f, 0f)
                close()
            }
            5 -> polygon(s, 6, -90.0) // Hexagon
            6 -> polygon(s, 4, -90.0) // Diamond
            7 -> Path().apply { // Pill
                addRoundRect(RectF(s * 0.08f, 0f, s * 0.92f, s), s * 0.42f, s * 0.42f, Path.Direction.CW)
            }
            8 -> Path().apply { // Arch
                moveTo(0f, s)
                lineTo(0f, s * 0.42f)
                cubicTo(0f, s * 0.12f, s * 0.22f, 0f, s * 0.5f, 0f)
                cubicTo(s * 0.78f, 0f, s, s * 0.12f, s, s * 0.42f)
                lineTo(s, s)
                close()
            }
            else -> null // Original
        }
    }

    private fun polygon(s: Float, sides: Int, startDeg: Double): Path {
        val p = Path()
        val cx = s / 2f
        val cy = s / 2f
        val rad = s * 0.48f
        for (i in 0 until sides) {
            val a = (startDeg + i * 360.0 / sides) * PI / 180.0
            val x = cx + (rad * cos(a)).toFloat()
            val y = cy + (rad * sin(a)).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        return p
    }
}

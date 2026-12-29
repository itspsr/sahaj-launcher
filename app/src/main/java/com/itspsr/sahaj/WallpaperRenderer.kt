package com.itspsr.sahaj

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders a wallpaper definition to a bitmap on demand. Nothing is bundled,
 * nothing is rendered in the background. Patterns are deliberately subtle —
 * fine lines, soft aurora glow, faint dots/grain — premium minimal, and
 * cheap to draw once.
 */
object WallpaperRenderer {

    /**
     * Render a wallpaper. [amoledVariant] forces the AMOLED pure-black
     * version: true #000 base areas (pixels fully off on OLED), gradient
     * and glow kept only as a whisper near the top. Every one of the 100
     * wallpapers has this variant. [config] lets huge 8K renders use
     * RGB_565 to halve memory.
     */
    fun render(
        def: Data100.WallpaperDef, width: Int, height: Int,
        amoledVariant: Boolean = false,
        config: Bitmap.Config = Bitmap.Config.ARGB_8888
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, config)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Base vertical gradient (AMOLED variant: pure black base)
        val top = if (amoledVariant) darken(def.topColor, 0.35f) else def.topColor
        val bottom = if (amoledVariant) Color.BLACK else def.bottomColor
        paint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            top, bottom, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null

        when (def.pattern) {
            Data100.Pattern.PLAIN -> softGlow(canvas, def, width, height, 0.16f)
            Data100.Pattern.AURORA -> {
                softGlow(canvas, def, width, height, 0.34f)
                auroraBands(canvas, def, width, height)
            }
            Data100.Pattern.LINES -> {
                softGlow(canvas, def, width, height, 0.14f)
                fineLines(canvas, def, width, height)
            }
            Data100.Pattern.DOTS -> {
                softGlow(canvas, def, width, height, 0.14f)
                dots(canvas, def, width, height)
            }
            Data100.Pattern.GRAIN -> {
                softGlow(canvas, def, width, height, 0.18f)
                grain(canvas, width, height)
            }
            Data100.Pattern.MESH -> {
                meshOrbs(canvas, def, width, height)
                grain(canvas, width, height)
            }
        }
        if (amoledVariant) {
            // Push the lower two-thirds to true black; glow survives up top.
            paint.shader = LinearGradient(
                0f, height * 0.3f, 0f, height * 0.85f,
                Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            paint.shader = null
        }
        // Gentle vignette for depth
        paint.shader = RadialGradient(
            width / 2f, height * 0.42f, height * 0.85f,
            Color.TRANSPARENT, Color.argb(90, 0, 0, 0), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        return bmp
    }

    private fun softGlow(c: Canvas, def: Data100.WallpaperDef, w: Int, h: Int, alpha: Float) {
        val glow = Color.argb(
            (alpha * 255).toInt(),
            Color.red(def.glowColor), Color.green(def.glowColor), Color.blue(def.glowColor)
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.72f, h * 0.2f, w * 0.95f,
                glow, Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
    }

    /**
     * Signature gradient mesh: three soft glow orbs (glow colour, a
     * shifted hue of it, and a deep shade) over the base gradient —
     * richer than a plain gradient, still AMOLED-friendly dark.
     */
    private fun meshOrbs(c: Canvas, def: Data100.WallpaperDef, w: Int, h: Int) {
        fun orb(cx: Float, cy: Float, radius: Float, color: Int, alpha: Int) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, radius,
                    Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color)),
                    Color.TRANSPARENT, Shader.TileMode.CLAMP
                )
            }
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        }
        val glow = def.glowColor
        // Hue-shifted companion colour (rotate channels for a mesh feel).
        val companion = Color.rgb(Color.blue(glow), Color.red(glow), Color.green(glow))
        orb(w * 0.78f, h * 0.16f, w * 0.95f, glow, 105)
        orb(w * 0.14f, h * 0.52f, w * 0.8f, companion, 62)
        orb(w * 0.62f, h * 0.88f, w * 0.9f, def.topColor, 90)
        orb(w * 0.3f, h * 0.3f, w * 0.5f, glow, 38)
    }

    private fun auroraBands(c: Canvas, def: Data100.WallpaperDef, w: Int, h: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = h * 0.055f
            strokeCap = Paint.Cap.ROUND
        }
        for (band in 0..2) {
            paint.color = Color.argb(
                26 - band * 6,
                Color.red(def.glowColor), Color.green(def.glowColor), Color.blue(def.glowColor)
            )
            val path = android.graphics.Path()
            val baseY = h * (0.24f + band * 0.09f)
            path.moveTo(-w * 0.1f, baseY)
            var x = 0f
            while (x <= w) {
                val y = baseY + (sin((x / w) * 3.4 + band * 1.3) * h * 0.045f).toFloat()
                path.lineTo(x, y)
                x += w / 24f
            }
            c.drawPath(path, paint)
        }
    }

    private fun fineLines(c: Canvas, def: Data100.WallpaperDef, w: Int, h: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                22, Color.red(def.glowColor), Color.green(def.glowColor), Color.blue(def.glowColor)
            )
            strokeWidth = 1.4f
        }
        val gap = h / 42f
        var y = gap
        while (y < h) {
            c.drawLine(0f, y, w.toFloat(), y - h * 0.06f, paint)
            y += gap
        }
    }

    private fun dots(c: Canvas, def: Data100.WallpaperDef, w: Int, h: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                34, Color.red(def.glowColor), Color.green(def.glowColor), Color.blue(def.glowColor)
            )
        }
        val gapX = w / 14f
        val gapY = h / 26f
        var row = 0
        var y = gapY
        while (y < h) {
            var x = gapX * (if (row % 2 == 0) 0.5f else 1f)
            while (x < w) {
                c.drawCircle(x, y, w * 0.004f + 1.2f, paint)
                x += gapX
            }
            y += gapY
            row++
        }
    }

    private fun grain(c: Canvas, w: Int, h: Int) {
        // Deterministic faint grain, drawn once into the bitmap.
        val rnd = Random(42)
        val paint = Paint().apply { color = Color.argb(14, 255, 255, 255) }
        repeat(2600) {
            c.drawPoint(rnd.nextFloat() * w, rnd.nextFloat() * h, paint)
        }
        paint.color = Color.argb(12, 0, 0, 0)
        repeat(1800) {
            c.drawPoint(rnd.nextFloat() * w, rnd.nextFloat() * h, paint)
        }
    }

    private fun darken(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt(),
        (Color.green(color) * factor).toInt(),
        (Color.blue(color) * factor).toInt()
    )

    /**
     * Apply to home + lock screen at the chosen resolution
     * (Screen / 2K / 4K / 8K long edge). Procedural rendering stays sharp
     * at any size; the phone may still downscale when applying. Huge
     * renders use RGB_565 and step down a level if memory runs out —
     * never crash the launcher over a wallpaper.
     */
    fun apply(
        ctx: Context, def: Data100.WallpaperDef,
        resMode: Int = Customise.RES_SCREEN, amoledVariant: Boolean = false
    ): Boolean {
        val dm = ctx.resources.displayMetrics
        val screenW = dm.widthPixels.coerceAtLeast(720)
        val screenH = dm.heightPixels.coerceAtLeast(1280)
        var mode = resMode
        while (true) {
            try {
                val (w, h) = Customise.wallpaperSize(screenW, screenH, mode)
                val config = if (mode >= Customise.RES_4K) Bitmap.Config.RGB_565
                    else Bitmap.Config.ARGB_8888
                val bmp = render(def, w, h, amoledVariant, config)
                val wm = WallpaperManager.getInstance(ctx)
                wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)
                try {
                    wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
                } catch (_: Exception) { /* some OEMs reject lock flag; home already set */ }
                bmp.recycle()
                return true
            } catch (_: OutOfMemoryError) {
                if (mode <= Customise.RES_SCREEN) return false
                mode-- // step down: 8K -> 4K -> 2K -> Screen
            } catch (_: Exception) {
                return false
            }
        }
    }
}

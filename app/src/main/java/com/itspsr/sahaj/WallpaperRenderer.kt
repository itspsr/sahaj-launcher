package com.itspsr.sahaj

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders a wallpaper definition to a bitmap on demand. Two photos are bundled,
 * nothing is rendered in the background.
 *
 * v0.7.0 "real aesthetic" composition — layered like a designed premium
 * wallpaper, not a flat gradient:
 *  1. deep near-black diagonal base (top colour melting into black),
 *  2. a large soft glow orb (dark-red family prominent) with a smaller
 *     ember companion, positioned deterministically per wallpaper id,
 *  3. one minimal geometric accent — a thin horizon arc / ring of light
 *     partially off-canvas, plus a faint diagonal light falloff,
 *  4. the pattern treatment (aurora / lines / dots / grain / mesh) kept
 *     whisper-subtle,
 *  5. fine film grain, vignette, and readability gradients at the top
 *     (clock) and bottom (dock/search) so text always reads.
 * Cheap to draw once; AMOLED variant pushes the base to true black.
 */
object WallpaperRenderer {

    fun render(
        def: Data100.WallpaperDef, width: Int, height: Int,
        amoledVariant: Boolean = false,
        config: Bitmap.Config = Bitmap.Config.ARGB_8888, resources: android.content.res.Resources
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, config)
        val canvas = Canvas(bmp)
        if (Studio.find(def.id) != null) { StudioArt.draw(canvas, def, resources, amoledVariant); return bmp }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        val w = width.toFloat()
        val h = height.toFloat()
        val rnd = Random(def.id * 2654435761L)

        // 1) Deep diagonal base: top colour -> blended mid -> near-black.
        val top = if (amoledVariant) darken(def.topColor, 0.4f) else def.topColor
        val mid = blend(top, def.bottomColor, 0.55f)
        val bottom = if (amoledVariant) Color.BLACK else def.bottomColor
        paint.shader = LinearGradient(
            0f, 0f, w * 0.35f, h,
            intArrayOf(top, mid, bottom),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Deterministic composition per wallpaper (same id = same art).
        val glowX = w * (0.64f + rnd.nextFloat() * 0.24f)
        val glowY = h * (0.13f + rnd.nextFloat() * 0.17f)
        val emberX = w * (0.08f + rnd.nextFloat() * 0.2f)
        val emberY = h * (0.62f + rnd.nextFloat() * 0.22f)
        val glowScale = if (amoledVariant) 0.55f else 1f

        // 2) Layered glow: wide halo, core, ember companion.
        // Restrained glow: composite centre stays deep, clock text reads.
        orb(canvas, glowX, glowY, w * 1.15f, def.glowColor, (46 * glowScale).toInt())
        orb(canvas, glowX, glowY, w * 0.55f, def.glowColor, (40 * glowScale).toInt())
        orb(canvas, glowX, glowY, w * 0.22f, lighten(def.glowColor, 0.3f),
            (26 * glowScale).toInt())
        orb(canvas, emberX, emberY, w * 0.72f, darken(def.glowColor, 0.62f),
            (34 * glowScale).toInt())
        orb(canvas, w * 0.5f, h * 1.04f, w * 0.95f, def.topColor,
            (66 * glowScale).toInt())

        // 3) Minimal geometry: horizon arc of light + diagonal falloff.
        horizonArc(canvas, def, w, h, glowX, glowScale)
        diagonalFalloff(canvas, def, w, h, glowScale)

        // 4) Pattern treatment, whisper-subtle.
        when (def.pattern) {
            Data100.Pattern.PLAIN -> Unit // composition alone is the art
            Data100.Pattern.AURORA -> auroraBands(canvas, def, width, height)
            Data100.Pattern.LINES -> fineLines(canvas, def, width, height)
            Data100.Pattern.DOTS -> dots(canvas, def, width, height)
            Data100.Pattern.GRAIN -> Unit // grain is global now (step 5)
            Data100.Pattern.MESH -> meshOrbs(canvas, def, width, height, glowScale)
        }

        // One cached composition per wallpaper. Keep the lower third quiet for labels.
        canvas.save()
        if (def.id / 5 % 2 == 1) canvas.scale(-1f,1f,w/2f,h/2f)
        val ink = Paint(Paint.ANTI_ALIAS_FLAG)
        val tint = def.glowColor
        val sky = lighten(tint,.45f)
        val offset = rnd.nextFloat() * .07f
        when (def.pattern) {
            Data100.Pattern.DOTS, Data100.Pattern.MESH -> {
                for (i in 0..3) {
                    val cx = w * (.14f + i*.25f)
                    val cy = h * (.35f + offset + (i%2)*.13f)
                    val r = w * (.12f + rnd.nextFloat()*.2f)
                    ink.style = if (def.pattern == Data100.Pattern.DOTS) Paint.Style.FILL else Paint.Style.STROKE
                    ink.strokeWidth = w*.065f
                    ink.shader = RadialGradient(cx-r*.44f,cy-r*.6f,r*1.8f,
                        intArrayOf(sky,tint,darken(tint,.13f),sky),floatArrayOf(0f,.24f,.84f,1f), Shader.TileMode.CLAMP)
                    ink.alpha = if (amoledVariant) 100 else 190
                    canvas.drawCircle(cx,cy,r,ink)
                }
            }
            else -> {
                val dunes = def.pattern == Data100.Pattern.GRAIN
                if (dunes) {
                    ink.color = sky
                    canvas.drawCircle(w*.64f,h*(.36f+offset),w*.18f,ink)
                }
                for (i in 0..4) {
                    val y = h*((if (dunes) .39f else .26f)+offset+i*.058f)
                    val curve = Path()
                    curve.moveTo(-w*.1f,y)
                    when (def.pattern) {
                        Data100.Pattern.LINES -> for (j in 0..12) {
                            curve.lineTo(w*j/12f,y + h*(rnd.nextFloat()*.053f-j*.005f))
                        }
                        Data100.Pattern.AURORA -> curve.cubicTo(w*.32f,y+h*.43f,w*.54f,y-h*.3f,w*1.1f,y+h*.08f)
                        else -> curve.cubicTo(w*.42f,y-h*.04f,w*.47f,y+h*.18f-i*h*.024f,w*1.1f,y+h*.12f)
                    }
                    curve.lineTo(w*1.1f,h)
                    curve.lineTo(-w*.1f,h)
                    ink.style = Paint.Style.FILL
                    ink.shader = LinearGradient(0f,y-h*.06f,0f,y+h*.18f,
                        blend(tint,bottom,i*.15f),bottom,Shader.TileMode.CLAMP)
                    ink.alpha = if (amoledVariant) 108 else 210
                    canvas.drawPath(curve,ink)
                    ink.style = Paint.Style.STROKE
                    ink.strokeWidth = w*.003f
                    ink.shader = LinearGradient(0f,0f,w,0f,Color.TRANSPARENT,sky,Shader.TileMode.MIRROR)
                    canvas.drawPath(curve,ink)
                }
            }
        }
        canvas.restore()

        // 5) Film grain (finer + fainter than v0.6), vignette, readability.
        grain(canvas, width, height, def.id)
        paint.shader = RadialGradient(
            w / 2f, h * 0.4f, h * 0.82f,
            Color.TRANSPARENT, Color.argb(112, 0, 0, 0), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        // Bottom readability gradient behind dock + search bar.
        paint.shader = LinearGradient(
            0f, h * 0.68f, 0f, h,
            Color.TRANSPARENT, Color.argb(120, 0, 0, 0), Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        // Top scrim behind status bar / date.
        paint.shader = LinearGradient(
            0f, 0f, 0f, h * 0.2f,
            Color.argb(64, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        if (amoledVariant) {
            // Push the lower two-thirds to true black; glow survives up top.
            paint.shader = LinearGradient(
                0f, h * 0.3f, 0f, h * 0.85f,
                Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null
        }
        return bmp
    }

    private fun orb(c: Canvas, cx: Float, cy: Float, radius: Float, color: Int, alpha: Int) {
        if (alpha <= 0) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(
                    Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color)),
                    Color.argb(alpha / 3, Color.red(color), Color.green(color), Color.blue(color)),
                    Color.argb(alpha / 8, Color.red(color), Color.green(color), Color.blue(color)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.55f, 0.82f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(cx - radius, cy - radius, cx + radius, cy + radius, paint)
    }

    /**
     * One thin arc of light sweeping low across the frame — the minimal
     * geometric signature. Drawn as a few concentric strokes with fading
     * alpha so it glows instead of looking like a hard line.
     */
    private fun horizonArc(
        c: Canvas, def: Data100.WallpaperDef, w: Float, h: Float,
        glowX: Float, glowScale: Float
    ) {
        val cx = glowX
        val cy = h * 1.28f
        val radius = h * 0.92f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val layers = listOf(
            Triple(h * 0.04f, 10, 0f),
            Triple(h * 0.016f, 18, 0f),
            Triple(h * 0.004f, 36, 0f)
        )
        for ((stroke, alpha, _) in layers) {
            paint.strokeWidth = stroke
            paint.color = Color.argb(
                (alpha * glowScale).toInt(),
                Color.red(def.glowColor), Color.green(def.glowColor), Color.blue(def.glowColor)
            )
            c.drawArc(
                RectF(cx - radius, cy - radius, cx + radius, cy + radius),
                196f, 148f, false, paint
            )
        }
    }

    /** Faint diagonal light falloff from the glow corner. */
    private fun diagonalFalloff(
        c: Canvas, def: Data100.WallpaperDef, w: Float, h: Float, glowScale: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                w, 0f, 0f, h * 0.75f,
                Color.argb((34 * glowScale).toInt(),
                    Color.red(def.glowColor), Color.green(def.glowColor),
                    Color.blue(def.glowColor)),
                Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w, h, paint)
    }

    /**
     * Signature mesh: extra soft orbs (hue-shifted companion + deep
     * shade) over the shared composition — richer, still dark.
     */
    private fun meshOrbs(
        c: Canvas, def: Data100.WallpaperDef, w: Int, h: Int, glowScale: Float
    ) {
        val glow = def.glowColor
        // Analogous companion: deepened glow (channel rotation turned
        // crimson into bright green — never again).
        val companion = darken(glow, 0.55f)
        orb(c, w * 0.14f, h * 0.46f, w * 0.78f, companion, (36 * glowScale).toInt())
        orb(c, w * 0.3f, h * 0.26f, w * 0.46f, glow, (34 * glowScale).toInt())
        orb(c, w * 0.84f, h * 0.78f, w * 0.66f, darken(glow, 0.6f),
            (44 * glowScale).toInt())
    }

    private fun auroraBands(c: Canvas, def: Data100.WallpaperDef, w: Int, h: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = h * 0.05f
            strokeCap = Paint.Cap.ROUND
        }
        for (band in 0..2) {
            paint.color = Color.argb(
                22 - band * 5,
                Color.red(def.glowColor), Color.green(def.glowColor), Color.blue(def.glowColor)
            )
            val path = Path()
            val baseY = h * (0.22f + band * 0.085f)
            path.moveTo(-w * 0.1f, baseY)
            var x = 0f
            while (x <= w) {
                val y = baseY + (sin((x / w) * 3.4 + band * 1.3) * h * 0.04f).toFloat()
                path.lineTo(x, y)
                x += w / 24f
            }
            c.drawPath(path, paint)
        }
    }

    private fun fineLines(c: Canvas, def: Data100.WallpaperDef, w: Int, h: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                16, Color.red(def.glowColor), Color.green(def.glowColor), Color.blue(def.glowColor)
            )
            strokeWidth = 1.2f
        }
        val gap = h / 48f
        var y = gap
        while (y < h) {
            c.drawLine(0f, y, w.toFloat(), y - h * 0.05f, paint)
            y += gap
        }
    }

    private fun dots(c: Canvas, def: Data100.WallpaperDef, w: Int, h: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                26, Color.red(def.glowColor), Color.green(def.glowColor), Color.blue(def.glowColor)
            )
        }
        val gapX = w / 14f
        val gapY = h / 26f
        var row = 0
        var y = gapY
        while (y < h) {
            var x = gapX * (if (row % 2 == 0) 0.5f else 1f)
            while (x < w) {
                c.drawCircle(x, y, w * 0.0035f + 1f, paint)
                x += gapX
            }
            y += gapY
            row++
        }
    }

    private fun grain(c: Canvas, w: Int, h: Int, seed: Int) {
        // Deterministic fine film grain, drawn once into the bitmap.
        // Count scales with area but is capped so 8K renders stay fast.
        val rnd = Random(42L + seed)
        val count = ((w.toLong() * h / 140).toInt()).coerceIn(6000, 26000)
        val paint = Paint().apply { color = Color.argb(13, 255, 255, 255) }
        repeat(count) {
            c.drawPoint(rnd.nextFloat() * w, rnd.nextFloat() * h, paint)
        }
        paint.color = Color.argb(9, 0, 0, 0)
        repeat(count * 2 / 3) {
            c.drawPoint(rnd.nextFloat() * w, rnd.nextFloat() * h, paint)
        }
    }

    private fun darken(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt(),
        (Color.green(color) * factor).toInt(),
        (Color.blue(color) * factor).toInt()
    )

    private fun lighten(color: Int, amount: Float): Int = Color.rgb(
        (Color.red(color) + (255 - Color.red(color)) * amount).toInt(),
        (Color.green(color) + (255 - Color.green(color)) * amount).toInt(),
        (Color.blue(color) + (255 - Color.blue(color)) * amount).toInt()
    )

    private fun blend(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt()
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
                // ARGB always: RGB_565 banded dark-red gradients badly.
                val bmp = render(def, w, h, amoledVariant, Bitmap.Config.ARGB_8888, ctx.resources)
                val wm = WallpaperManager.getInstance(ctx)
                val crop = android.graphics.Rect(0, 0, w, h)
                try {
                    wm.setBitmap(bmp, crop, true, WallpaperManager.FLAG_SYSTEM)
                } finally {
                    bmp.recycle()
                }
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

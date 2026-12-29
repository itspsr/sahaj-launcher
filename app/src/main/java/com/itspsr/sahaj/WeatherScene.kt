package com.itspsr.sahaj

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Live weather scene around the Clean Home clock (v0.5), drawn by hand:
 * drifting clouds when cloudy, rain streaks when rainy, a glowing sun
 * when sunny, wind streaks + leaves when windy, stars + the real moon
 * phase on a clear night, snowflakes, fog bands, subtle lightning.
 *
 * Battery contract: at most ~60 particles, ~30fps cap, animates ONLY
 * while the home screen is visible (activity calls start/stop), and is
 * fully static in Lite mode / when effects are Off. No sensors, no
 * services, nothing in the background.
 */
object WeatherSceneLogic {

    enum class Scene { CLEAR_DAY, CLEAR_NIGHT, CLOUDY, RAIN, SNOW, STORM, WINDY, FOG }

    val PREVIEW_NAMES = listOf(
        "Auto", "Cloudy", "Rain", "Sunny", "Windy", "Clear Night", "Snow", "Storm"
    )

    /** Preview picker index (1..7) -> scene; 0 = Auto (null). */
    fun previewScene(index: Int): Scene? = when (index) {
        1 -> Scene.CLOUDY
        2 -> Scene.RAIN
        3 -> Scene.CLEAR_DAY
        4 -> Scene.WINDY
        5 -> Scene.CLEAR_NIGHT
        6 -> Scene.SNOW
        7 -> Scene.STORM
        else -> null
    }

    /**
     * WMO weather code + day/night + wind -> scene. Pure, unit-tested.
     * Strong wind (>= 30 km/h) wins over clear/cloudy skies so the home
     * screen feels windy; rain/snow/storm always win over wind.
     */
    fun sceneFor(code: Int, isDay: Boolean, windKmh: Double): Scene = when (code) {
        95, 96, 99 -> Scene.STORM
        71, 73, 75, 77, 85, 86 -> Scene.SNOW
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Scene.RAIN
        45, 48 -> Scene.FOG
        else -> when {
            windKmh >= 30.0 -> Scene.WINDY
            code == 2 || code == 3 -> Scene.CLOUDY
            isDay -> Scene.CLEAR_DAY
            else -> Scene.CLEAR_NIGHT
        }
    }

    // ---------- moon phase (approximate, from date) ----------

    private const val SYNODIC_DAYS = 29.530588853
    // Known new moon: 11 Jan 2024, 11:57 UTC.
    private const val NEW_MOON_EPOCH_MS = 1704973020000L

    /** Moon phase 0..1 (0 = new, 0.25 = first quarter, 0.5 = full). */
    fun moonPhase(epochMs: Long): Double {
        val days = (epochMs - NEW_MOON_EPOCH_MS) / 86400000.0
        val p = (days / SYNODIC_DAYS) % 1.0
        return if (p < 0) p + 1.0 else p
    }

    /** Illuminated fraction 0..1 for a phase. */
    fun moonIllumination(phase: Double): Double =
        (1.0 - cos(2.0 * PI * phase)) / 2.0

    fun moonPhaseName(phase: Double): String = when {
        phase < 0.03 || phase > 0.97 -> "New Moon"
        phase < 0.22 -> "Waxing Crescent"
        phase < 0.28 -> "First Quarter"
        phase < 0.47 -> "Waxing Gibbous"
        phase < 0.53 -> "Full Moon"
        phase < 0.72 -> "Waning Gibbous"
        phase < 0.78 -> "Last Quarter"
        else -> "Waning Crescent"
    }
}

class WeatherSceneView(context: Context) : View(context) {

    var scene: WeatherSceneLogic.Scene = WeatherSceneLogic.Scene.CLEAR_NIGHT
        set(v) {
            if (field != v) { field = v; seedParticles() }
            invalidate()
        }
    /** 0 = off (draw nothing), 1 = subtle, 2 = full. */
    var intensity: Int = 2
    private val wide = with(resources.configuration) {
        WindowPolicy.twoColumns(screenWidthDp, screenHeightDp)
    }
    var animated: Boolean = true
    var accentColor: Int = Data100.DEFAULT_ACCENT

    private var running = false
    private var startMs = 0L
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private data class Particle(
        var x: Float, var y: Float, val speed: Float,
        val size: Float, val phase: Float
    )

    private var particles: List<Particle> = emptyList()
    private var stars: List<Particle> = emptyList()

    init {
        isClickable = false
        isFocusable = false
        seedParticles()
    }

    private fun seedParticles() {
        val rnd = Random(scene.ordinal * 7919 + 13)
        val count = when (scene) {
            WeatherSceneLogic.Scene.RAIN, WeatherSceneLogic.Scene.STORM -> 56
            WeatherSceneLogic.Scene.SNOW -> 44
            WeatherSceneLogic.Scene.WINDY -> 26
            WeatherSceneLogic.Scene.CLOUDY -> 6
            WeatherSceneLogic.Scene.FOG -> 5
            else -> 0
        }
        particles = List(count) {
            Particle(
                x = rnd.nextFloat(), y = rnd.nextFloat(),
                speed = 0.5f + rnd.nextFloat(),
                size = 0.6f + rnd.nextFloat() * 0.9f,
                phase = rnd.nextFloat() * 6.28f
            )
        }
        stars = List(46) {
            Particle(
                x = rnd.nextFloat(), y = rnd.nextFloat() * 0.55f,
                speed = 0.6f + rnd.nextFloat() * 1.6f,
                size = 0.7f + rnd.nextFloat() * 1.8f,
                phase = rnd.nextFloat() * 6.28f
            )
        }
    }

    fun start() {
        if (running || !animated || intensity == 0) { invalidate(); return }
        running = true
        if (startMs == 0L) startMs = System.currentTimeMillis()
        postInvalidateDelayed(FRAME_MS)
    }

    fun stop() {
        running = false
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    private fun nowSec(): Float =
        if (startMs == 0L) 0f else (System.currentTimeMillis() - startMs) / 1000f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (intensity == 0) return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val t = if (animated) nowSec() else 12f
        val alphaScale = if (intensity == 1) 0.55f else 1f
        when (scene) {
            WeatherSceneLogic.Scene.CLEAR_DAY -> drawSun(canvas, w, h, t, alphaScale)
            WeatherSceneLogic.Scene.CLEAR_NIGHT -> {
                drawStars(canvas, w, h, t, alphaScale)
                drawMoon(canvas, w, h, alphaScale)
            }
            WeatherSceneLogic.Scene.CLOUDY -> drawClouds(canvas, w, h, t, alphaScale, dark = false)
            WeatherSceneLogic.Scene.RAIN -> {
                drawClouds(canvas, w, h, t, alphaScale * 0.8f, dark = true)
                drawRain(canvas, w, h, t, alphaScale)
            }
            WeatherSceneLogic.Scene.SNOW -> drawSnow(canvas, w, h, t, alphaScale)
            WeatherSceneLogic.Scene.STORM -> {
                drawClouds(canvas, w, h, t, alphaScale, dark = true)
                drawRain(canvas, w, h, t, alphaScale)
                drawLightning(canvas, w, h, t, alphaScale)
            }
            WeatherSceneLogic.Scene.WINDY -> drawWind(canvas, w, h, t, alphaScale)
            WeatherSceneLogic.Scene.FOG -> drawFog(canvas, w, h, t, alphaScale)
        }
        if (running && animated && isShown) postInvalidateDelayed(FRAME_MS)
    }

    private fun a(base: Int, scale: Float): Int =
        (base * scale).toInt().coerceIn(0, 255)

    private fun drawSun(canvas: Canvas, w: Float, h: Float, t: Float, scale: Float) {
        val cx = w * (if (wide) 0.50f else 0.82f)
        val cy = h * (if (wide) 0.48f else 0.13f)
        val r = minOf(w, h) * 0.075f
        // Glow
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            cx, cy, r * 4.2f,
            Color.argb(a(120, scale), 255, 205, 110), Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 4.2f, paint)
        paint.shader = null
        // Rays, slowly rotating
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = r * 0.14f
        paint.color = Color.argb(a(150, scale), 255, 214, 130)
        for (i in 0 until 8) {
            val ang = t * 0.05f + i * (PI / 4).toFloat()
            val inner = r * 1.35f
            val outer = r * (1.8f + 0.12f * sin(t * 1.4f + i))
            canvas.drawLine(
                cx + inner * cos(ang), cy + inner * sin(ang),
                cx + outer * cos(ang), cy + outer * sin(ang), paint
            )
        }
        // Disc
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(a(235, scale), 255, 222, 150)
        canvas.drawCircle(cx, cy, r, paint)
        paint.color = Color.argb(a(255, scale), 255, 240, 200)
        canvas.drawCircle(cx, cy, r * 0.72f, paint)
    }

    private fun drawMoon(canvas: Canvas, w: Float, h: Float, scale: Float) {
        val cx = w * (if (wide) 0.50f else 0.82f)
        val cy = h * (if (wide) 0.48f else 0.13f)
        val r = minOf(w, h) * 0.07f
        val phase = WeatherSceneLogic.moonPhase(System.currentTimeMillis())
        val illum = WeatherSceneLogic.moonIllumination(phase).toFloat()
        // Bright halo, stronger near full moon
        paint.style = Paint.Style.FILL
        paint.shader = RadialGradient(
            cx, cy, r * 3.6f,
            Color.argb(a((60 + 110 * illum).toInt(), scale), 235, 238, 255),
            Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 3.6f, paint)
        paint.shader = null
        // Lit disc
        paint.color = Color.argb(a(242, scale), 240, 242, 248)
        canvas.drawCircle(cx, cy, r, paint)
        // Shadow disc offset by phase: crescent -> half -> gibbous -> full.
        // Waxing (phase<0.5): shadow retreats to the left; waning: to the right.
        val offset = illum * 2f * r // 0 = new (covered), r = half, 2r = full
        val shadowCx = if (phase < 0.5) cx - offset else cx + offset
        if (illum < 0.985f) {
            canvas.save()
            val clip = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
            canvas.clipPath(clip)
            paint.color = Color.argb(a(215, scale), 16, 18, 30)
            canvas.drawCircle(shadowCx, cy, r * 0.98f, paint)
            canvas.restore()
        }
        // Rim
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.4f
        paint.color = Color.argb(a(90, scale), 255, 255, 255)
        canvas.drawCircle(cx, cy, r, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawStars(canvas: Canvas, w: Float, h: Float, t: Float, scale: Float) {
        paint.style = Paint.Style.FILL
        for (s in stars) {
            val tw = 0.45f + 0.55f * (0.5f + 0.5f * sin(t * s.speed + s.phase))
            paint.color = Color.argb(a((200 * tw).toInt(), scale), 245, 246, 255)
            canvas.drawCircle(s.x * w, s.y * h, s.size, paint)
        }
    }

    private fun drawClouds(
        canvas: Canvas, w: Float, h: Float, t: Float, scale: Float, dark: Boolean
    ) {
        paint.style = Paint.Style.FILL
        val base = if (dark) 70 else 205
        val puffs = listOf(
            Triple(0f, 0f, 1f), Triple(0.55f, 0.12f, 0.78f),
            Triple(-0.55f, 0.14f, 0.72f), Triple(0.18f, -0.22f, 0.66f)
        )
        particles.forEachIndexed { i, p ->
            val drift = (p.x + t * 0.008f * p.speed) % 1.3f - 0.15f
            val cx = drift * w
            val cy = h * (0.07f + (i % 3) * 0.085f) + sin(t * 0.4f + p.phase) * h * 0.006f
            val r = w * 0.11f * p.size
            for ((dx, dy, rs) in puffs) {
                paint.color = Color.argb(
                    a(if (dark) 88 else 62, scale), base, base + 4, base + 14
                )
                canvas.drawCircle(cx + dx * r, cy + dy * r, r * rs, paint)
            }
        }
    }

    private fun drawRain(canvas: Canvas, w: Float, h: Float, t: Float, scale: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 2.2f
        paint.color = Color.argb(a(120, scale), 180, 205, 235)
        for (p in particles) {
            val fall = (p.y + t * 0.55f * p.speed) % 1.1f
            val x = (p.x - fall * 0.06f) * w
            val y = fall * h
            val len = h * 0.028f * p.size
            canvas.drawLine(x, y, x - len * 0.22f, y + len, paint)
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawSnow(canvas: Canvas, w: Float, h: Float, t: Float, scale: Float) {
        paint.style = Paint.Style.FILL
        for (p in particles) {
            val fall = (p.y + t * 0.045f * p.speed) % 1.05f
            val x = p.x * w + sin(t * 0.9f + p.phase) * w * 0.02f
            paint.color = Color.argb(a(210, scale), 250, 251, 255)
            canvas.drawCircle(x, fall * h, 2.4f * p.size + 1f, paint)
        }
    }

    private fun drawWind(canvas: Canvas, w: Float, h: Float, t: Float, scale: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        for ((i, p) in particles.withIndex()) {
            val travel = (p.x + t * 0.16f * p.speed) % 1.35f - 0.18f
            val x = travel * w
            val y = h * (0.08f + (i % 7) * 0.055f) + sin(t * 2f + p.phase) * h * 0.012f
            val len = w * 0.13f * p.size
            paint.strokeWidth = 2.4f
            paint.color = Color.argb(a(105, scale), 225, 235, 245)
            val path = Path().apply {
                moveTo(x, y)
                quadTo(x + len * 0.5f, y - h * 0.018f, x + len, y)
            }
            canvas.drawPath(path, paint)
            // A drifting leaf/accent dot riding the gust
            if (i % 3 == 0) {
                paint.style = Paint.Style.FILL
                paint.color = Color.argb(
                    a(170, scale),
                    Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)
                )
                canvas.drawCircle(x + len * 0.7f, y - h * 0.01f, 3.4f * p.size, paint)
                paint.style = Paint.Style.STROKE
            }
        }
        paint.style = Paint.Style.FILL
    }

    private fun drawFog(canvas: Canvas, w: Float, h: Float, t: Float, scale: Float) {
        paint.style = Paint.Style.FILL
        particles.forEachIndexed { i, p ->
            val drift = (p.x + t * 0.01f * p.speed) % 1.4f - 0.2f
            val cy = h * (0.12f + i * 0.09f)
            paint.color = Color.argb(a(46, scale), 215, 220, 228)
            canvas.drawOval(
                drift * w - w * 0.42f, cy - h * 0.035f,
                drift * w + w * 0.42f, cy + h * 0.035f, paint
            )
        }
    }

    private fun drawLightning(canvas: Canvas, w: Float, h: Float, t: Float, scale: Float) {
        // One subtle flash every ~4.5s, 140ms — never a strobe.
        val cycle = t % 4.5f
        if (cycle > 0.14f) return
        val fade = 1f - cycle / 0.14f
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(a((36 * fade).toInt(), scale), 255, 244, 190)
        canvas.drawRect(0f, 0f, w, h * 0.5f, paint)
        val bx = w * 0.68f
        val by = h * 0.1f
        val bolt = Path().apply {
            moveTo(bx, by)
            lineTo(bx - w * 0.035f, by + h * 0.075f)
            lineTo(bx - w * 0.005f, by + h * 0.075f)
            lineTo(bx - w * 0.045f, by + h * 0.16f)
            lineTo(bx + w * 0.03f, by + h * 0.062f)
            lineTo(bx - w * 0.002f, by + h * 0.062f)
            close()
        }
        paint.color = Color.argb(a((220 * fade).toInt(), scale), 255, 226, 120)
        canvas.drawPath(bolt, paint)
    }

    companion object {
        private const val FRAME_MS = 33L // ~30fps cap
    }
}

package com.itspsr.sahaj

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.hardware.*
import android.os.PowerManager
import android.view.View
import kotlin.math.*

/** A shaded planet with a perspective-projected belt. No surface or wallpaper service. */
class OrbitView(context: Context, private val premium: Boolean) : View(context), SensorEventListener {
    private val power = context.getSystemService(PowerManager::class.java)
    private val sensors = context.getSystemService(SensorManager::class.java)
    private val tilt = sensors?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
    private val matrix = FloatArray(9)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var sky: Shader? = null
    private var world: Shader? = null
    private var halo: Shader? = null
    private var radius = 1f
    private var phase = 0.0
    private var last = 0L
    private var dx = 0f
    private var dy = 0f
    private var active = false
    private var foreground = false
    private val stars = FloatArray(360).apply {
        val random = java.util.Random(83)
        for (i in indices) this[i] = random.nextFloat()
    }

    fun resumeHome(value: Boolean) {
        foreground = value
        sync()
    }

    private fun sync() {
        val visible = foreground && isAttachedToWindow && isShown && hasWindowFocus()
        val run = SignatureLogic.animate(premium,visible,ValueAnimator.areAnimatorsEnabled(),power?.isPowerSaveMode == true)
        if (run == active) return
        active = run
        last = 0
        if (active) {
            tilt?.let { sensors?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
            invalidate()
        } else sensors?.unregisterListener(this)
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        sync()
    }
    override fun onDetachedFromWindow() {
        resumeHome(false)
        super.onDetachedFromWindow()
    }
    override fun onSensorChanged(event: SensorEvent) {
        SensorManager.getRotationMatrixFromVector(matrix,event.values)
        dx += (matrix[6].coerceIn(-.6f,.6f) - dx) * .12f
        dy += (matrix[7].coerceIn(-.6f,.6f) - dy) * .12f
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSizeChanged(w:Int,h:Int,oldw:Int,oldh:Int) {
        if (w < 1 || h < 1) return
        radius = min(w*.238f,h*.143f)
        val r = radius
        sky = RadialGradient(w*.34f,h*.51f,h*.56f,0xFF243D68.toInt(),0xFF040613.toInt(),Shader.TileMode.CLAMP)
        world = RadialGradient(-r*.51f,-r*.74f,r*1.86f,
            intArrayOf(0xFFFFF1D2.toInt(),0xFFFFAD75.toInt(),0xFFCA5961.toInt(),0xFF411E4A.toInt(),0xFF0A1028.toInt()),
            floatArrayOf(0f,.16f,.35f,.57f,1f),Shader.TileMode.CLAMP)
        halo = RadialGradient(0f,0f,r*1.65f,0xAAFF9669.toInt(),Color.TRANSPARENT,Shader.TileMode.CLAMP)
    }

    override fun onDraw(c:Canvas) {
        val now = drawingTime
        if (active && last != 0L) phase += (now-last).coerceIn(0,80)*.00021
        last = now
        val r = radius
        paint.shader = sky
        paint.color = Color.WHITE
        c.drawPaint(paint)
        paint.shader = null
        for (i in stars.indices step 3) {
            paint.alpha = (50 + stars[i+2]*130).toInt()
            c.drawCircle(stars[i]*width + dx*r*.05f, stars[i+1]*height + dy*r*.05f,
                .7f + stars[i+2]*r*.006f,paint)
        }
        c.save()
        c.translate(width*.5f + dx*r*.18f,height*.551f + dy*r*.11f)
        c.rotate(-19f)
        paint.alpha = 255
        paint.shader = halo
        c.drawCircle(0f,0f,r*1.65f,paint)
        paint.shader = null
        belt(c,false)
        paint.color = Color.WHITE
        paint.shader = world
        c.drawCircle(0f,0f,r,paint)
        paint.shader = null
        belt(c,true)
        c.restore()
        if (active) {
            if (!ValueAnimator.areAnimatorsEnabled()) sync()
            else postInvalidateDelayed(32)
        }
    }

    private fun belt(c:Canvas,front:Boolean) {
        for (i in stars.indices) {
            val angle = i*2.39996323 + phase*(1.0 + .18*(i%3))
            val orbit = radius*(1.29f + stars[i]*.68f)
            val z = sin(angle).toFloat()*orbit
            if ((z >= 0) != front) continue
            val scale = 6f*radius/(6f*radius-z)
            paint.color = if (i%4 == 0) 0xEDFFDFC0.toInt() else 0xABB6DDFF.toInt()
            c.drawCircle(cos(angle).toFloat()*orbit*scale, z*(.22f+dy*.1f)*scale,
                max(.8f,radius*.006f)*scale*(1f+stars[i]),paint)
        }
    }
}

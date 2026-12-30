package com.itspsr.sahaj

import android.content.Context
import android.graphics.*
import android.view.View

/** Vector artwork for the four automatic positions. Custom shortcuts use app artwork. */
internal class HorizonIcon(context: Context, private val position: Int, private val tint: Int,
                           private val mono: Boolean) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glyph = Path()
    private val tile = Path().apply { addRoundRect(2f,2f,98f,98f,28f,28f,Path.Direction.CW) }
    private val colors = arrayOf(
        intArrayOf(0x63F891,0x10BD59,0x008844),
        intArrayOf(0x78D7FF,0x347BFA,0x1945BB),
        intArrayOf(0xCB94FF,0x7839F8,0x281882),
        intArrayOf(0xFFFFFF,0xCDD5E3,0x8992A7)
    )[position].map { it or Color.BLACK }.toIntArray()
    private val base = if (mono) intArrayOf(tint,0xFF252637.toInt(),0xFF0B0E14.toInt()) else colors
    private val finish = LinearGradient(20f,0f,76f,100f,base,null, Shader.TileMode.CLAMP)
    private val rim = LinearGradient(0f,0f,0f,97f,0xAAFFFFFF.toInt(),0x21FFFFFF,Shader.TileMode.CLAMP)
    private val lens = RadialGradient(47f,49f,22f,
        intArrayOf(0xFF548ABA.toInt(),0xFF11152B.toInt(),0xFF303C53.toInt(),0xFF090D15.toInt()),
        floatArrayOf(0f,.47f,.78f,1f),Shader.TileMode.CLAMP)

    init {
        when (position) {
            0 -> with(glyph) {
                moveTo(25f,25f); quadTo(31f,19f,38f,23f); lineTo(45f,39f)
                quadTo(46f,42f,38f,48f); quadTo(42f,58f,53f,63f)
                quadTo(59f,54f,63f,56f); lineTo(77f,62f)
                cubicTo(84f,70f,72f,82f,62f,78f)
                cubicTo(41f,72f,19f,48f,22f,31f); close()
            }
            1 -> with(glyph) {
                addRoundRect(19f,24f,81f,69f,20f,20f,Path.Direction.CW)
                moveTo(34f,64f); lineTo(30f,78f); lineTo(51f,67f); close()
            }
            2 -> with(glyph) {
                moveTo(16f,29f); quadTo(32f,22f,39f,37f); lineTo(50f,59f)
                cubicTo(58f,35f,67f,20f,86f,21f); lineTo(57f,76f)
                quadTo(50f,84f,43f,76f); close()
            }
        }
    }

    override fun onDraw(c: Canvas) {
        c.save()
        c.scale(width/100f,height/100f)
        paint.style = Paint.Style.FILL
        paint.shader = finish
        c.drawPath(tile,paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.25f
        paint.shader = rim
        c.drawPath(tile,paint)
        paint.style = Paint.Style.FILL
        paint.shader = null
        paint.color = Color.WHITE
        c.drawPath(glyph,paint)
        when (position) {
            1 -> {
                paint.color = if (mono) Color.DKGRAY else colors[1]
                for (i in 0..2) c.drawCircle(37f+13*i,46f,3.8f,paint)
            }
            2 -> {
                paint.style = Paint.Style.STROKE
                paint.color = 0xBBE2CEFF.toInt()
                paint.strokeWidth = 2.3f
                c.rotate(-29f,50f,50f)
                c.drawOval(8f,38f,92f,62f,paint)
            }
            3 -> {
                paint.color = 0xFF161923.toInt()
                c.drawRoundRect(15f,27f,85f,77f,13f,13f,paint)
                c.drawRoundRect(32f,20f,66f,36f,7f,7f,paint)
                paint.shader = lens
                c.drawCircle(50f,52f,22f,paint)
                paint.shader = null
                paint.color = Color.WHITE
                c.drawCircle(45f,46f,3f,paint)
                paint.color = 0xFFFF674D.toInt()
                c.drawCircle(76f,36f,3f,paint)
            }
        }
        c.restore()
    }
}

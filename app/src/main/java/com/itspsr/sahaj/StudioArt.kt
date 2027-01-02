package com.itspsr.sahaj

import android.content.res.Resources
import android.graphics.*

internal object StudioArt {
    fun draw(c: Canvas, def: Data100.WallpaperDef, res: Resources, black: Boolean) {
        val w = c.width.toFloat()
        val h = c.height.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val id = def.id
        c.drawColor(Color.BLACK)
        if (id == 201) return
        p.shader = LinearGradient(0f,0f,w,h,def.topColor,def.bottomColor,Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,w,h,p)
        p.shader = null
        when (id) {
            209 -> {
                // Oblique folds of satin, separated by fine copper highlights.
                c.save()
                c.rotate(-18f,w*.5f,h*.47f)
                for (i in 0..6) {
                    val y = h*(.26f+i*.065f)
                    val fold = Path().apply {
                        moveTo(-w,y+h*.06f)
                        cubicTo(w*.1f,y-h*.27f,w*.48f,y+h*.23f,w*2f,y-h*.19f)
                        lineTo(w*2f,h*2f); lineTo(-w,h*2f); close()
                    }
                    p.shader = LinearGradient(0f,y-h*.085f,0f,y+h*.105f,
                        intArrayOf(0xFF04050C.toInt(),0xFF232430.toInt(),0xFF090A14.toInt(),Color.BLACK),
                        floatArrayOf(0f,.34f,.68f,1f),Shader.TileMode.CLAMP)
                    p.style = Paint.Style.FILL
                    c.drawPath(fold,p)
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = w*(if (i==3) .009f else .003f)
                    val x = w*(.18f+i*.11f)
                    p.shader = LinearGradient(x-w*.6f,y,x+w*.34f,y,
                        intArrayOf(0x00594745,0xFF8B462E.toInt(),0xFFFFDAB0.toInt(),0x00594745),
                        floatArrayOf(0f,.34f,.61f,1f),Shader.TileMode.CLAMP)
                    c.drawPath(fold,p)
                }
                c.restore()
                p.style = Paint.Style.FILL
            }
            210 -> {
                // Translucent loops with a moving focal point along the curve.
                c.save()
                c.translate(w*.5f,h*.49f)
                p.style = Paint.Style.STROKE
                p.strokeWidth = w*.004f
                p.shader = LinearGradient(-w*.48f,0f,w*.48f,0f,
                    intArrayOf(0x704453E0,0xFFB8F6FF.toInt(),0x675641BC,0xFAFBA9FF.toInt()),
                    null,Shader.TileMode.CLAMP)
                repeat(88) { i ->
                    c.rotate(1.7f)
                    c.drawOval(-w*.53f,-w*(.11f+i*.0018f),w*.53f,w*.24f,p)
                }
                c.restore()
                p.style = Paint.Style.FILL
            }
            211 -> {
                p.shader = RadialGradient(w*.66f,h*.43f,w*.54f,0xFFFFCA82.toInt(),0x00FA5777,Shader.TileMode.CLAMP)
                c.drawRect(0f,0f,w,h,p)
                p.shader = LinearGradient(0f,h*.32f,0f,h*.55f,0xFFFFE8A8.toInt(),0xFFFF6847.toInt(),Shader.TileMode.CLAMP)
                c.drawCircle(w*.66f,h*.43f,w*.187f,p)
                for (i in 0..5) {
                    val y = h*(.45f+i*.055f)
                    val ridge = Path().apply {
                        moveTo(0f,y)
                        for (j in 0..85) {
                            val t = j/85f
                            lineTo(w*t,y+h*(.043f*kotlin.math.sin(t*6f+i*2f)+.005f*kotlin.math.cos(t*46f+i)))
                        }
                        lineTo(w,h); lineTo(0f,h); close()
                    }
                    p.shader = LinearGradient(0f,y-h*.06f,0f,y+h*.09f,
                        Color.rgb(175-i*31,74-i*12,101-i*13),def.bottomColor,Shader.TileMode.CLAMP)
                    c.drawPath(ridge,p)
                }
            }
            200, 208 -> {
                val palette = if (id == 200) listOf(0xFF817A,0xFE355E,0x882FC3,0x37146C)
                    else listOf(0x3CFEF1,0x0B98EE,0x3040CE,0x19175C)
                palette.forEachIndexed { i, color ->
                    val y = h * (0.35f + i * .13f)
                    val path = Path().apply {
                        moveTo(0f, y)
                        cubicTo(.38f*w,y-h*.29f,w*.56f,y+h*.29f,w,y-.1f*h)
                        lineTo(w,h); lineTo(0f,h); close()
                    }
                    p.shader = LinearGradient(0f,y-h*.1f,w,y+h*.28f,color or Color.BLACK,
                        def.topColor,Shader.TileMode.CLAMP)
                    c.drawPath(path,p)
                }
            }
            202, 207 -> {
                for (i in 0..9) {
                    val x = w * (.07f * i - .35f)
                    p.shader = LinearGradient(x,0f,x+w*.52f,0f,
                        if (id==202) 0xFFFFFFFF.toInt() else 0xFF444658.toInt(),
                        def.topColor,Shader.TileMode.CLAMP)
                    c.save()
                    c.rotate(-32f,w*.5f,h*.5f)
                    c.drawRoundRect(x,h*.24f+i*h*.03f,x+w*.55f,h*1.6f,w*.26f,w*.26f,p)
                    c.restore()
                }
            }
            203, 206 -> {
                val image = BitmapFactory.decodeResource(res,
                    if (id==203) R.drawable.studio_0 else R.drawable.studio_1)
                val scale = if (id==203) maxOf(w/image.width,h/image.height)
                    else minOf(w*.92f/image.width,h*.50f/image.height)
                val dx = image.width*scale/2
                val dy = image.height*scale/2
                c.drawBitmap(image,null,RectF(w/2-dx,h/2-dy,w/2+dx,h/2+dy),p)
                image.recycle()
            }
            204 -> {
                p.color = def.glowColor
                p.strokeWidth = w*.003f
                for (i in -13..13) {
                    p.alpha = 90
                    c.drawLine(w*.5f,h*.48f,w*.5f+w*i*.16f,h,p)
                }
                for (i in 1..18) {
                    val y = h*(.48f+i*i*.0016f)
                    c.drawLine(0f,y,w,y,p)
                }
                p.alpha = 230
                p.typeface = Typeface.MONOSPACE
                p.textSize = w*.12f
                c.drawText(">_",w*.42f,h*.45f,p)
            }
            205 -> {
                c.save()
                c.translate(w*.5f,h*.50f)
                repeat(12) {
                    p.color = if (it%2==0) def.glowColor else 0xFF79CEB8.toInt()
                    c.drawOval(-w*.10f,-w*.46f,w*.10f,0f,p)
                    c.rotate(30f)
                }
                p.color = def.topColor
                c.drawCircle(0f,0f,w*.13f,p)
                c.restore()
            }
        }
        p.alpha = 255
        p.shader = LinearGradient(0f,0f,0f,h,
            intArrayOf(0x99000000.toInt(),0,0,0xA6000000.toInt()),
            floatArrayOf(0f,.35f,.62f,1f),Shader.TileMode.CLAMP)
        if (id != 202) c.drawRect(0f,0f,w,h,p)
        if (black) c.drawColor(0x88000000.toInt())
    }
}

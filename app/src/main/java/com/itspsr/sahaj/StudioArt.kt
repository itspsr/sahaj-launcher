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

package com.itspsr.sahaj

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Sahaj design language (v0.7.0: darker, more minimal): deep AMOLED
 * near-black, warm off-white type, one restrained accent (crimson by
 * default), thinner hairlines, calmer glass. Generous whitespace,
 * thin type, letter-spaced small-caps labels. Static RenderEffect
 * blur on Android 12+ only — never per-frame blur.
 */
object Ui {
    const val BG = 0xFF050506.toInt()          // deep near-black
    const val BG_AMOLED = 0xFF000000.toInt()   // true black
    const val TEXT = 0xFFF5F1EA.toInt()        // warm off-white
    const val TEXT_DIM = 0xFFABA49A.toInt()   // readable dim on black
    const val HAIRLINE = 0x1FFFFFFF            // white 12% — thinner

    fun dp(ctx: Context, v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics).toInt()

    // Typefaces are created once and reused — Typeface.create() inside
    // list bind / onDraw was a real scroll-jank source (v0.7.0 fix).
    val TF_LIGHT: Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    val TF_THIN: Typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
    val TF_MEDIUM: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    val TF_REGULAR: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    val TF_BOLD: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
    val TF_SERIF: Typeface = Typeface.create("serif", Typeface.NORMAL)

    fun background(prefs: Prefs): Int = if (prefs.amoled) BG_AMOLED else BG

    /** Glass surface: translucent fill + hairline border. Blur is applied
     *  separately via [applyStaticBlur] on Android 12+ static surfaces. */
    fun glass(ctx: Context, cornerDp: Float = 20f, fillAlpha: Int = 0x16): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(ctx, cornerDp).toFloat()
            setColor(Color.argb(fillAlpha, 255, 255, 255))
            setStroke(dp(ctx, 0.7f).coerceAtLeast(1), HAIRLINE)
        }
    }

    /** One-shot static blur (Android 12+). The view's own content blurs
     *  softly; used only on dock/search surfaces, never during scroll. */
    fun applyStaticBlur(view: View, premium: Boolean) {
        if (!premium || Build.VERSION.SDK_INT < 31) return
        try {
            view.setRenderEffect(
                android.graphics.RenderEffect.createBlurEffect(
                    18f, 18f, android.graphics.Shader.TileMode.CLAMP
                )
            )
        } catch (_: Exception) { /* translucent fallback already in place */ }
    }

    fun label(ctx: Context, text: String, accent: Int): TextView =
        TextView(ctx).apply {
            this.text = text.uppercase()
            textSize = 11f
            setTextColor(accent)
            typeface = TF_MEDIUM
            letterSpacing = 0.22f
        }

    fun title(ctx: Context, text: String, sizeSp: Float = 28f): TextView =
        TextView(ctx).apply {
            this.text = text
            textSize = sizeSp
            setTextColor(TEXT)
            typeface = TF_LIGHT
            letterSpacing = 0.01f
        }

    fun body(ctx: Context, text: String, dim: Boolean = false): TextView =
        TextView(ctx).apply {
            this.text = text
            textSize = 15f
            setTextColor(if (dim) TEXT_DIM else TEXT)
            setLineSpacing(0f, 1.35f)
        }

    /** Premium entrance: short fade + rise. One-shot, GPU-cheap. */
    fun entrance(view: View, premium: Boolean, delayMs: Long = 0) {
        if (!premium) return
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = dp(view.context, 12f).toFloat()
        view.animate()
            .alpha(1f).translationY(0f)
            .setDuration(260)
            .setStartDelay(delayMs)
            .setInterpolator(android.view.animation.PathInterpolator(0.2f, 0f, 0f, 1f))
            .withLayer()
            .start()
    }

    /** Press feedback: gentle scale, spring back. */
    fun pressable(view: View, premium: Boolean) {
        if (!premium) return
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN ->
                    v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start()
                android.view.MotionEvent.ACTION_UP,
                android.view.MotionEvent.ACTION_CANCEL ->
                    v.animate().scaleX(1f).scaleY(1f).setDuration(160)
                        .setInterpolator(DecelerateInterpolator(2f)).start()
            }
            false
        }
    }

    fun column(ctx: Context): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
    }

    fun row(ctx: Context): LinearLayout = LinearLayout(ctx).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    fun spacer(ctx: Context, heightDp: Int): View = View(ctx).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(ctx, heightDp.toFloat()))
    }

    /** Small "PRO" pill shown on locked Free-plan items. */
    fun proBadge(ctx: Context, accent: Int): TextView = TextView(ctx).apply {
        text = "PRO"
        textSize = 9.5f
        letterSpacing = 0.16f
        gravity = Gravity.CENTER
        setTextColor(accent)
        typeface = TF_MEDIUM
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(ctx, 8f).toFloat()
            setColor(Color.argb(0x2E, Color.red(accent), Color.green(accent), Color.blue(accent)))
            setStroke(dp(ctx, 0.7f).coerceAtLeast(1), accent)
        }
        setPadding(dp(ctx, 7f), dp(ctx, 3f), dp(ctx, 7f), dp(ctx, 3f))
    }

    /** Header row: the app's own launcher icon next to the eyebrow label. */
    fun logoHeader(ctx: Context, prefs: Prefs, eyebrow: String): LinearLayout {
        val row = row(ctx)
        try {
            val icon = ImageView(ctx).apply {
                setImageDrawable(ctx.packageManager.getApplicationIcon(ctx.packageName))
                val px = dp(ctx, 28f)
                layoutParams = LinearLayout.LayoutParams(px, px)
                    .apply { marginEnd = dp(ctx, 10f) }
                contentDescription = "Sahaj logo"
            }
            row.addView(icon)
        } catch (_: Exception) { /* label-only header still works */ }
        row.addView(label(ctx, eyebrow, prefs.accent))
        return row
    }

    /** Open the Pro screen with an upsell message explaining the lock. */
    fun openPro(ctx: Context, upsell: String) {
        ctx.startActivity(
            android.content.Intent(ctx, ProActivity::class.java)
                .putExtra("upsell", upsell)
        )
    }
}

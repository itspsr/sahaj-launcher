package com.itspsr.sahaj

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Sahaj design language (v0.9.2 polish): deep AMOLED near-black, warm
 * off-white type, one restrained accent (crimson by default), thin
 * hairlines, calm glass, generous whitespace, quiet typography.
 * One spacing/radius/type scale for every section — home, drawer,
 * search, settings, themes, icons, wallpapers, Pro, Velvet, Studio —
 * and every touch target at least 48dp. Glass is a translucent fill +
 * hairline border only — no RenderEffect blur (readability).
 */
object Ui {
    const val BG = 0xFF050506.toInt()          // deep near-black
    const val BG_AMOLED = 0xFF000000.toInt()   // true black
    const val TEXT = 0xFFF5F1EA.toInt()        // warm off-white
    const val TEXT_DIM = 0xFFABA49A.toInt()   // readable dim on black
    const val HAIRLINE = 0x1FFFFFFF            // white 12% — thinner

    // ---- v0.9.2 design tokens (dp / sp) ----
    const val PAGE_PAD = 24f        // page side padding, every section
    const val PAGE_TOP = 48f        // page top padding under status bar
    const val RADIUS_CARD = 20f     // cards / sheets
    const val RADIUS_CHIP = 14f     // chips / segmented controls / tabs
    const val RADIUS_ROW = 16f      // action rows / buttons / inputs
    const val TOUCH_MIN = 48f       // minimum touch target, everywhere
    const val SECTION_GAP = 32      // spacer between settings sections

    fun frost(ctx: Context, radius: Float) = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(0xCC45546A.toInt(),0xC1182132.toInt(),0xCC283147.toInt())
    ).apply {
        cornerRadius = dp(ctx,radius).toFloat()
        setStroke(dp(ctx,1f).coerceAtLeast(1),0x55FFFFFF)
    }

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

    /** Glass surface: translucent fill + hairline border. */
    fun glass(ctx: Context, cornerDp: Float = 20f, fillAlpha: Int = 0x1F): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(ctx, cornerDp).toFloat()
            setColor(Color.argb(fillAlpha, 255, 255, 255))
            setStroke(dp(ctx, 0.7f).coerceAtLeast(1), HAIRLINE)
        }
    }

    fun label(ctx: Context, text: String, accent: Int): TextView =
        TextView(ctx).apply {
            this.text = text.uppercase()
            textSize = 11f
            setTextColor(accent)
            typeface = TF_MEDIUM
            letterSpacing = 0.20f
            includeFontPadding = false
        }

    fun title(ctx: Context, text: String, sizeSp: Float = 28f): TextView =
        TextView(ctx).apply {
            this.text = text
            textSize = sizeSp
            setTextColor(TEXT)
            typeface = TF_LIGHT
            letterSpacing = 0.005f
            includeFontPadding = false
        }

    fun body(ctx: Context, text: String, dim: Boolean = false): TextView =
        TextView(ctx).apply {
            this.text = text
            textSize = 15f
            setTextColor(if (dim) TEXT_DIM else TEXT)
            setLineSpacing(0f, 1.42f)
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
        setPadding(dp(ctx, 8f), dp(ctx, 4f), dp(ctx, 8f), dp(ctx, 4f))
    }

    /** Hairline divider, full width, consistent everywhere. */
    fun divider(ctx: Context): View = View(ctx).apply {
        setBackgroundColor(HAIRLINE)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 0.7f).coerceAtLeast(1))
    }

    /**
     * The one button style: 52dp tall, 16dp radius. Primary = accent
     * fill; ghost = calm glass. Used by Pro, Velvet and Ruko so every
     * section's actions look and feel identical.
     */
    fun button(
        ctx: Context, text: String, accent: Int,
        primary: Boolean = false, premium: Boolean = true,
        onClick: () -> Unit
    ): TextView = TextView(ctx).apply {
        this.text = text
        textSize = 15f
        gravity = Gravity.CENTER
        typeface = TF_MEDIUM
        minimumHeight = dp(ctx, 52f)
        setTextColor(if (primary) Color.WHITE else TEXT)
        background = if (primary) GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(ctx, RADIUS_ROW).toFloat()
            setColor(accent)
        } else glass(ctx, RADIUS_ROW, 0x14)
        setPadding(dp(ctx, 20f), dp(ctx, 14f), dp(ctx, 20f), dp(ctx, 14f))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT)
        setOnClickListener { onClick() }
        pressable(this, premium)
    }

    /** Quiet centred empty/loading state: title + one dim line. */
    fun emptyState(ctx: Context, title: String, detail: String): LinearLayout =
        column(ctx).apply {
            gravity = Gravity.CENTER
            setPadding(dp(ctx, 32f), dp(ctx, 40f), dp(ctx, 32f), dp(ctx, 40f))
            addView(TextView(ctx).apply {
                text = title
                textSize = 16f
                typeface = TF_LIGHT
                gravity = Gravity.CENTER
                setTextColor(TEXT)
            })
            addView(spacer(ctx, 6))
            addView(body(ctx, detail, dim = true).apply {
                textSize = 13.5f
                gravity = Gravity.CENTER
            })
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

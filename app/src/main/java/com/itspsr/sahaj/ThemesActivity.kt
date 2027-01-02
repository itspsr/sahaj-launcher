package com.itspsr.sahaj

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/**
 * 112 themes · 124 wallpapers · 100 icon styles (all free).
 * Free plan: 10 / 10 / 10 (see [ProGate]); locked items show a PRO
 * badge, a dimmed preview, and open the Pro screen when tapped —
 * they are never applied. Previews are tiny rendered bitmaps /
 * gradient drawables, generated on demand.
 */
class ThemesActivity : Activity() {

    private lateinit var prefs: Prefs
    private var premium = false
    private lateinit var content: FrameLayout
    private var tab = 0 // 0 themes, 1 wallpapers, 2 icons
    private var appIcon: Drawable? = null

    // Wallpaper preview cache: getView used to re-render a 180x320
    // bitmap (grain included) on EVERY bind with no recycling — the
    // single biggest scroll-jank source in the app. Now previews are
    // rendered once per wallpaper+AMOLED state and views recycle.
    private val previewCache = object : android.util.LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    private fun previewBitmap(def: Data100.WallpaperDef, black: Boolean = prefs.wallpaperAmoled): Bitmap {
        val key = "${def.id}|$black"
        previewCache.get(key)?.let { return it }
        val bmp = WallpaperRenderer.render(
            def, 180, 288, amoledVariant = black, resources = resources)
        previewCache.put(key, bmp)
        return bmp
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        prefs.enforceProGate()
        premium = prefs.isPremium()
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        // Plan may have changed on the Pro screen.
        prefs.enforceProGate()
        buildUi()
    }

    private fun buildUi() {
        val root = Ui.column(this).apply {
            setBackgroundColor(Ui.background(prefs))
            setPadding(Ui.dp(this@ThemesActivity, Ui.PAGE_PAD), Ui.dp(this@ThemesActivity, Ui.PAGE_TOP),
                Ui.dp(this@ThemesActivity, Ui.PAGE_PAD), Ui.dp(this@ThemesActivity, 16f))
        }
        root.addView(Ui.logoHeader(this, prefs, "Sahaj"))
        root.addView(Ui.spacer(this, 8))
        root.addView(Ui.title(this, "Themes"))
        root.addView(Ui.spacer(this, 6))
        root.addView(Ui.body(this, "Free  ·  112 themes  ·  124 wallpapers  ·  100 icon styles", dim = true))
        root.addView(Ui.spacer(this, 14))

        val tabRow = Ui.row(this)
        val tabNames = listOf("Themes", "Wallpapers", "Icons")
        val tabViews = mutableListOf<TextView>()
        fun refreshTabs() {
            tabViews.forEachIndexed { i, tv ->
                tv.setTextColor(if (i == tab) prefs.accent else Ui.TEXT_DIM)
                tv.background = if (i == tab) Ui.glass(this, Ui.RADIUS_CHIP) else null
            }
        }
        tabNames.forEachIndexed { i, name ->
            val tv = TextView(this).apply {
                text = name.uppercase()
                textSize = 12f
                minimumHeight = Ui.dp(context, Ui.TOUCH_MIN)
                letterSpacing = 0.12f
                typeface = Ui.TF_MEDIUM
                gravity = Gravity.CENTER
                setPadding(Ui.dp(this@ThemesActivity, 2f), Ui.dp(this@ThemesActivity, 11f),
                    Ui.dp(this@ThemesActivity, 2f), Ui.dp(this@ThemesActivity, 11f))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { if (i > 0) marginStart = Ui.dp(this@ThemesActivity, 8f) }
                setOnClickListener {
                    tab = i
                    refreshTabs()
                    showTab()
                }
            }
            tabViews.add(tv)
            tabRow.addView(tv)
        }
        root.addView(tabRow)
        root.addView(Ui.spacer(this, 16))

        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
        refreshTabs()
        showTab()
        if (premium) Ui.entrance(content, true, 60)
    }

    private fun showTab() {
        content.removeAllViews()
        when (tab) {
            0 -> content.addView(themeGrid())
            1 -> content.addView(wallpaperGrid())
            else -> content.addView(iconStyleGrid())
        }
    }

    private fun previewDrawable(def: Data100.WallpaperDef): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(def.topColor, def.bottomColor)
        ).apply {
            cornerRadius = Ui.dp(this@ThemesActivity, 18f).toFloat()
            setStroke(1, Ui.HAIRLINE)
        }

    private fun card(
        title: String, subtitle: String,
        bg: Drawable, locked: Boolean = false
    ): View {
        val col = Ui.column(this)
        val previewWrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this@ThemesActivity, 120f))
        }
        previewWrap.addView(ImageView(this).apply {
            setImageDrawable(bg)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                cornerRadius = Ui.dp(this@ThemesActivity, 18f).toFloat()
            }
            clipToOutline = true
            alpha = if (locked) 0.45f else 1f
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        })
        if (locked) {
            previewWrap.addView(Ui.proBadge(this, prefs.accent), FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            ).apply {
                topMargin = Ui.dp(this@ThemesActivity, 8f)
                marginEnd = Ui.dp(this@ThemesActivity, 8f)
            })
        }
        col.addView(previewWrap)
        col.addView(Ui.spacer(this, 8))
        col.addView(TextView(this).apply {
            text = title
            textSize = 13.5f
            typeface = Ui.TF_MEDIUM
            setTextColor(if (locked) Ui.TEXT_DIM else Ui.TEXT)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        col.addView(TextView(this).apply {
            text = subtitle
            textSize = 11.5f
            setTextColor(Ui.TEXT_DIM)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        col.setPadding(Ui.dp(this, 4f), Ui.dp(this, 4f), Ui.dp(this, 4f), Ui.dp(this, 8f))
        col.minimumHeight = Ui.dp(this, Ui.TOUCH_MIN)
        Ui.pressable(col, premium)
        return col
    }

    private fun grid(columns: Int, adapter: BaseAdapter, onClick: (Int) -> Unit): GridView =
        GridView(this).apply {
            numColumns = columns
            horizontalSpacing = Ui.dp(this@ThemesActivity, 12f)
            verticalSpacing = Ui.dp(this@ThemesActivity, 14f)
            isVerticalScrollBarEnabled = false
            setAdapter(adapter)
            setOnItemClickListener { _, _, pos, _ -> onClick(pos) }
        }

    private fun themeGrid(): View {
        val designs = Studio.themes + Data100.themes.sortedBy { it.id * 37 % 100 }
        val pro = prefs.isPro()
        val adapter = object : BaseAdapter() {
            override fun getCount() = designs.size
            override fun getItem(p: Int) = designs[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, convertView: View?, parent: ViewGroup): View {
                val theme = designs[p]
                val wp = Data100.wallpaperById(if (ProGate.wallpaperAllowed(pro, theme.wallpaperId)) theme.wallpaperId else ProGate.DEFAULT_WALLPAPER_ID)
                val selected = prefs.themeId == theme.id && prefs.wallpaperId == wp.id
                val locked = !ProGate.themeAllowed(pro, theme.id)
                return card(
                    (if (selected) "● " else "") + theme.name,
                    (if (locked) "PRO · " else "") +
                        IconStyles.name(theme.iconShape, theme.iconTreatment) +
                        if (theme.amoled) " · AMOLED" else "",
                    BitmapDrawable(resources, previewBitmap(wp, theme.amoled)),
                    locked = locked
                )
            }
        }
        return grid(2, adapter) { pos ->
            val theme = designs[pos]
            if (!ProGate.themeAllowed(prefs.isPro(), theme.id)) {
                Ui.openPro(this,
                    "This theme is part of Sahaj Pro — Velvet Browser, 10 clock " +
                    "styles and advanced customisation (₹499 lifetime).")
                return@grid
            }
            Studio.find(theme.id)?.let { look ->
                prefs.clockStyle = look.clock
                prefs.clockColorMode = 0
                prefs.searchBarStyle = look.bar
                prefs.drawerMotion = look.motion
                prefs.wallpaperDim = 0
            }
            prefs.themeId = theme.id
            // A free theme never applies a locked wallpaper/treatment:
            // e.g. free theme 9 points at classic wallpaper 9 (Pro),
            // so it keeps the free Signature default instead.
            val wallpaperId = if (ProGate.wallpaperAllowed(prefs.isPro(), theme.wallpaperId))
                theme.wallpaperId else ProGate.DEFAULT_WALLPAPER_ID
            prefs.orbitOn = false
            prefs.wallpaperId = wallpaperId
            prefs.iconShape = theme.iconShape
            prefs.iconTreatment =
                if (ProGate.iconStyleAllowed(prefs.isPro(), theme.iconShape, theme.iconTreatment))
                    theme.iconTreatment else 0
            prefs.accent = theme.accent
            prefs.amoled = theme.amoled
            prefs.wallpaperAmoled = theme.amoled
            prefs.dynamicAccent = false
            // A theme defines its icon treatment; auto-matching would
            // silently override it, so applying a theme turns auto off.
            prefs.autoIconTheme = false
            IconStyler.clearCache()
            applyWallpaperAsync(Data100.wallpaperById(wallpaperId),
                "Theme applied: ${theme.name}")
            showTab()
        }
    }

    private fun wallpaperGrid(): View {
        val pro = prefs.isPro()
        val wrap = Ui.column(this)
        val controls = Ui.column(this)
        controls.addView(Ui.body(this, "Studio and classic wallpapers · Home only", dim = true))
        controls.addView(Ui.spacer(this, 10))
        val toggleRow = Ui.row(this)
        toggleRow.addView(Ui.body(this, "AMOLED variant").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        toggleRow.minimumHeight = Ui.dp(this, 56f)
        toggleRow.addView(Switch(this).apply {
            minimumHeight = Ui.dp(this@ThemesActivity, Ui.TOUCH_MIN)
            minimumWidth = Ui.dp(this@ThemesActivity, Ui.TOUCH_MIN)
            isChecked = prefs.wallpaperAmoled
            setOnCheckedChangeListener { _, v ->
                prefs.wallpaperAmoled = v
                showTab()
            }
        })
        controls.addView(toggleRow)
        controls.addView(Ui.spacer(this, 10))
        val resRow = Ui.row(this)
        Customise.RESOLUTION_NAMES.forEachIndexed { i, name ->
            val locked = !ProGate.resolutionAllowed(pro, i)
            resRow.addView(TextView(this).apply {
                text = if (locked) "$name · PRO" else name.uppercase()
                textSize = if (locked) 10.5f else 12f
                letterSpacing = 0.08f
                gravity = Gravity.CENTER
                minimumHeight = Ui.dp(this@ThemesActivity, Ui.TOUCH_MIN)
                setTextColor(
                    if (i == prefs.wallpaperRes) prefs.accent else Ui.TEXT_DIM)
                background = Ui.glass(this@ThemesActivity, Ui.RADIUS_CHIP,
                    if (i == prefs.wallpaperRes) 0x33 else 0x14)
                setPadding(Ui.dp(this@ThemesActivity, 8f), Ui.dp(this@ThemesActivity, 11f),
                    Ui.dp(this@ThemesActivity, 8f), Ui.dp(this@ThemesActivity, 11f))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { if (i > 0) marginStart = Ui.dp(this@ThemesActivity, 8f) }
                setOnClickListener {
                    if (locked) {
                        Ui.openPro(this@ThemesActivity,
                            "2K / 4K / 8K wallpaper rendering is part of Sahaj Pro — " +
                            "Onion browsing, 10 clock styles and advanced customisation (₹499 lifetime).")
                    } else {
                        prefs.wallpaperRes = i
                        showTab()
                    }
                }
            })
        }
        controls.addView(resRow)
        controls.addView(Ui.spacer(this, 14))
        wrap.addView(controls)
        val pickerWallpapers = Studio.papers + Data100.signatureWallpapers + Data100.wallpapers.sortedBy { it.id * 37 % 100 }
        val adapter = object : BaseAdapter() {
            override fun getCount() = pickerWallpapers.size
            override fun getItem(p: Int) = pickerWallpapers[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, convertView: View?, parent: ViewGroup): View {
                val wp = pickerWallpapers[p]
                val bg = BitmapDrawable(resources, previewBitmap(wp, prefs.wallpaperAmoled && wp.id != 202))
                val selected = prefs.wallpaperId == wp.id
                val locked = !ProGate.wallpaperAllowed(pro, wp.id)
                return card(
                    (if (selected) "● " else "") + wp.name,
                    (if (locked) "PRO · " else "") +
                        (if (wp.signature) "Signature · " else if (wp.premium) "Premium · " else "") +
                        (if (Studio.find(wp.id) != null) "Studio" else "Classic") + if (pro) " · 2K · 4K · 8K" else "",
                    bg,
                    locked = locked
                )
            }
        }
        val g = grid(3, adapter) { pos ->
            val wp = pickerWallpapers[pos]
            if (!ProGate.wallpaperAllowed(prefs.isPro(), wp.id)) {
                Ui.openPro(this,
                    "This wallpaper is part of Sahaj Pro — Velvet Browser, 10 clock " +
                    "styles and advanced customisation (₹499 lifetime).")
                return@grid
            }
            prefs.orbitOn = false
            prefs.wallpaperId = wp.id
            if (Studio.find(wp.id) != null) prefs.wallpaperDim = 0
            if (wp.id == 202) prefs.wallpaperAmoled = false
            // Accent follows the wallpaper so clock/labels/icons agree.
            prefs.accent = Data100.readableAccent(wp.glowColor)
            prefs.dynamicAccent = false
            IconStyler.clearCache() // icons follow the new wallpaper
            applyWallpaperAsync(wp, "Wallpaper applied: ${wp.name}")
            showTab()
        }
        wrap.addView(g, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    /** All 100 icon styles in one grid, previewed on Sahaj's own icon. */
    private fun iconStyleGrid(): View {
        val pro = prefs.isPro()
        val wrap = Ui.column(this)
        wrap.addView(Ui.body(this,
            "All 100 styles are free. Choose a shape and finish below.",
            dim = true))
        wrap.addView(Ui.spacer(this, 12))

        // Auto icon theme matching: Pro only.
        val autoRow = Ui.row(this)
        autoRow.addView(Ui.body(this, "Match icons to wallpaper (auto)").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        if (!pro) {
            autoRow.addView(Ui.proBadge(this, prefs.accent).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = Ui.dp(this@ThemesActivity, 10f) }
            })
        }
        autoRow.minimumHeight = Ui.dp(this, 56f)
        var resettingAuto = false
        autoRow.addView(Switch(this).apply {
            minimumHeight = Ui.dp(this@ThemesActivity, Ui.TOUCH_MIN)
            minimumWidth = Ui.dp(this@ThemesActivity, Ui.TOUCH_MIN)
            isChecked = prefs.autoIconTheme && pro
            setOnCheckedChangeListener { sw, v ->
                if (resettingAuto) return@setOnCheckedChangeListener
                if (v && !prefs.isPro()) {
                    resettingAuto = true
                    (sw as Switch).isChecked = false
                    resettingAuto = false
                    Ui.openPro(this@ThemesActivity,
                        "Auto icon-theme matching is part of Sahaj Pro — " +
                        "₹499 lifetime with onion browsing and 10 clock styles.")
                } else {
                    prefs.autoIconTheme = v
                    IconStyler.clearCache()
                    showTab()
                }
            }
        })
        wrap.addView(autoRow)
        wrap.addView(Ui.spacer(this, 16))

        wrap.addView(Ui.label(this, "Accent colour", prefs.accent))
        wrap.addView(Ui.spacer(this, 10))
        val accentRow = Ui.row(this)
        for ((name, color) in Data100.accents) {
            val dot = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    if (prefs.accent == color) setStroke(Ui.dp(this@ThemesActivity, 2f), Color.WHITE)
                }
                layoutParams = FrameLayout.LayoutParams(
                    Ui.dp(this@ThemesActivity, 34f), Ui.dp(this@ThemesActivity, 34f),
                    Gravity.CENTER)
            }
            val swatch = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    Ui.dp(this@ThemesActivity, Ui.TOUCH_MIN),
                    Ui.dp(this@ThemesActivity, Ui.TOUCH_MIN))
                contentDescription = name
                addView(dot)
                setOnClickListener {
                    prefs.accent = color
                    prefs.dynamicAccent = false
                    IconStyler.clearCache()
                    showTab()
                }
                Ui.pressable(this, premium)
            }
            accentRow.addView(swatch)
        }
        wrap.addView(accentRow)
        wrap.addView(Ui.spacer(this, 16))

        val iconPx = Ui.dp(this, 52f)
        val adapter = object : BaseAdapter() {
            override fun getCount() = IconStyles.count
            override fun getItem(p: Int) = p
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, convertView: View?, parent: ViewGroup): View {
                val shapeIdx = ProGate.iconShapeOf(p)
                val treatmentIdx = ProGate.iconTreatmentOf(p)
                val locked = !ProGate.iconStyleAllowed(pro, shapeIdx, treatmentIdx)
                val selected = prefs.iconShape == shapeIdx &&
                    prefs.iconTreatment == treatmentIdx && !prefs.autoIconTheme
                val cell = Ui.column(this@ThemesActivity).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(Ui.dp(this@ThemesActivity, 4f), Ui.dp(this@ThemesActivity, 10f),
                        Ui.dp(this@ThemesActivity, 4f), Ui.dp(this@ThemesActivity, 8f))
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = Ui.dp(this@ThemesActivity, Ui.RADIUS_ROW).toFloat()
                        setColor(Color.argb(if (selected) 0x2E else 0x0D, 255, 255, 255))
                        if (selected) setStroke(
                            Ui.dp(this@ThemesActivity, 1.5f).coerceAtLeast(1), prefs.accent)
                    }
                }
                val iconWrap = FrameLayout(this@ThemesActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(iconPx, iconPx)
                }
                val preview = ImageView(this@ThemesActivity).apply {
                    alpha = if (locked) 0.45f else 1f
                    layoutParams = FrameLayout.LayoutParams(iconPx, iconPx)
                }
                val drawable = sahajIcon()
                if (drawable != null) {
                    preview.setImageBitmap(IconStyler.styled(
                        "sahaj-preview", drawable, iconPx,
                        shapeIdx, treatmentIdx, prefs.accent, "Sahaj"))
                } else {
                    preview.setImageBitmap(
                        IconStyler.placeholder("Sahaj", iconPx, prefs.accent))
                }
                iconWrap.addView(preview)
                if (locked) {
                    iconWrap.addView(Ui.proBadge(this@ThemesActivity, prefs.accent),
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            Gravity.TOP or Gravity.END))
                }
                cell.addView(iconWrap)
                cell.addView(Ui.spacer(this@ThemesActivity, 6))
                cell.addView(TextView(this@ThemesActivity).apply {
                    text = (if (selected) "● " else "") + IconStyles.name(shapeIdx, treatmentIdx)
                    textSize = 10.5f
                    gravity = Gravity.CENTER
                    setLineSpacing(0f, 1.25f)
                    setTextColor(when {
                        selected -> prefs.accent
                        locked -> Ui.TEXT_DIM
                        else -> Ui.TEXT
                    })
                    maxLines = 2
                })
                Ui.pressable(cell, premium)
                return cell
            }
        }
        wrap.addView(grid(4, adapter) { pos ->
            val shapeIdx = ProGate.iconShapeOf(pos)
            val treatmentIdx = ProGate.iconTreatmentOf(pos)
            if (!ProGate.iconStyleAllowed(prefs.isPro(), shapeIdx, treatmentIdx)) {
                Ui.openPro(this,
                    "This icon style is part of Sahaj Pro — Velvet Browser, 10 clock " +
                    "styles and advanced customisation (₹499 lifetime).")
                return@grid
            }
            val autoWasOn = prefs.autoIconTheme
            prefs.iconShape = shapeIdx
            prefs.iconTreatment = treatmentIdx
            if (autoWasOn) prefs.autoIconTheme = false
            IconStyler.clearCache()
            Toast.makeText(this,
                if (autoWasOn)
                    "Auto icon theme off — ${IconStyles.name(shapeIdx, treatmentIdx)} applied"
                else "Icon style: ${IconStyles.name(shapeIdx, treatmentIdx)}",
                Toast.LENGTH_SHORT).show()
            showTab()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    private fun sahajIcon(): Drawable? {
        if (appIcon == null) {
            appIcon = try {
                packageManager.getApplicationIcon(packageName)
            } catch (_: Exception) { null }
        }
        return appIcon
    }

    private fun applyWallpaperAsync(def: Data100.WallpaperDef, successMsg: String) {
        Toast.makeText(this, "Applying…", Toast.LENGTH_SHORT).show()
        val resolution = prefs.wallpaperRes
        val black = prefs.wallpaperAmoled
        val context = applicationContext
        wallpaperQueue.execute {
            val ok = WallpaperRenderer.apply(context, def, resolution, black)
            runOnUiThread {
                Toast.makeText(
                    this,
                    if (ok) successMsg else "Could not apply the wallpaper — try from phone settings",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    companion object {
        private val wallpaperQueue = java.util.concurrent.Executors.newSingleThreadExecutor()
    }
}

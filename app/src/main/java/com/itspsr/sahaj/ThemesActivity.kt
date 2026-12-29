package com.itspsr.sahaj

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * 100 themes · 100 wallpapers · 100 icon styles.
 * Previews are tiny rendered bitmaps / gradient drawables, generated
 * on demand and recycled by the grid. Applying a theme sets wallpaper,
 * icon shape+treatment, accent and AMOLED in one tap.
 */
class ThemesActivity : Activity() {

    private lateinit var prefs: Prefs
    private var premium = false
    private lateinit var content: FrameLayout
    private var tab = 0 // 0 themes, 1 wallpapers, 2 icons

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        premium = prefs.isPremium()

        val root = Ui.column(this).apply {
            setBackgroundColor(Ui.background(prefs))
            setPadding(Ui.dp(this@ThemesActivity, 24f), Ui.dp(this@ThemesActivity, 48f),
                Ui.dp(this@ThemesActivity, 24f), Ui.dp(this@ThemesActivity, 16f))
        }
        root.addView(Ui.label(this, "Sahaj", prefs.accent))
        root.addView(Ui.spacer(this, 8))
        root.addView(Ui.title(this, "Themes"))
        root.addView(Ui.spacer(this, 6))
        root.addView(Ui.body(this,
            "100 themes · 100 AMOLED wallpapers (2K/4K/8K) · 100 icon styles — all on your phone, no downloads.",
            dim = true))
        root.addView(Ui.spacer(this, 20))

        val tabRow = Ui.row(this)
        val tabNames = listOf("Themes", "Wallpapers", "Icons")
        val tabViews = mutableListOf<TextView>()
        fun refreshTabs() {
            tabViews.forEachIndexed { i, tv ->
                tv.setTextColor(if (i == tab) prefs.accent else Ui.TEXT_DIM)
                tv.background = if (i == tab) Ui.glass(this, 14f) else null
            }
        }
        tabNames.forEachIndexed { i, name ->
            val tv = TextView(this).apply {
                text = name.uppercase()
                textSize = 12f
                letterSpacing = 0.14f
                gravity = Gravity.CENTER
                setPadding(Ui.dp(this@ThemesActivity, 16f), Ui.dp(this@ThemesActivity, 11f),
                    Ui.dp(this@ThemesActivity, 16f), Ui.dp(this@ThemesActivity, 11f))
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
            else -> content.addView(iconStyleList())
        }
    }

    private fun previewDrawable(def: Data100.WallpaperDef): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(def.topColor, def.bottomColor)
        ).apply {
            cornerRadius = Ui.dp(this@ThemesActivity, 16f).toFloat()
            setStroke(1, Ui.HAIRLINE)
        }

    private fun card(title: String, subtitle: String, bg: android.graphics.drawable.Drawable): View {
        val col = Ui.column(this)
        val preview = View(this).apply {
            background = bg
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this@ThemesActivity, 120f))
        }
        col.addView(preview)
        col.addView(Ui.spacer(this, 8))
        col.addView(TextView(this).apply {
            text = title
            textSize = 13f
            setTextColor(Ui.TEXT)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        col.addView(TextView(this).apply {
            text = subtitle
            textSize = 11f
            setTextColor(Ui.TEXT_DIM)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        col.setPadding(Ui.dp(this, 6f), Ui.dp(this, 6f), Ui.dp(this, 6f), Ui.dp(this, 10f))
        Ui.pressable(col, premium)
        return col
    }

    private fun grid(columns: Int, adapter: BaseAdapter, onClick: (Int) -> Unit): GridView =
        GridView(this).apply {
            numColumns = columns
            horizontalSpacing = Ui.dp(this@ThemesActivity, 10f)
            verticalSpacing = Ui.dp(this@ThemesActivity, 10f)
            isVerticalScrollBarEnabled = false
            setAdapter(adapter)
            setOnItemClickListener { _, _, pos, _ -> onClick(pos) }
        }

    private fun themeGrid(): View {
        val adapter = object : BaseAdapter() {
            override fun getCount() = Data100.themes.size
            override fun getItem(p: Int) = Data100.themes[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, convertView: View?, parent: ViewGroup): View {
                val theme = Data100.themes[p]
                val wp = Data100.wallpapers[theme.wallpaperId]
                val selected = prefs.themeId == theme.id
                return card(
                    (if (selected) "● " else "") + theme.name,
                    "${IconStyles.name(theme.iconShape, theme.iconTreatment)}" +
                        if (theme.amoled) " · AMOLED" else "",
                    previewDrawable(wp)
                )
            }
        }
        return grid(2, adapter) { pos ->
            val theme = Data100.themes[pos]
            prefs.themeId = theme.id
            prefs.wallpaperId = theme.wallpaperId
            prefs.iconShape = theme.iconShape
            prefs.iconTreatment = theme.iconTreatment
            prefs.accent = theme.accent
            prefs.amoled = theme.amoled
            prefs.dynamicAccent = false
            IconStyler.clearCache()
            applyWallpaperAsync(Data100.wallpapers[theme.wallpaperId], "Theme applied: ${theme.name}")
            showTab()
        }
    }

    private fun wallpaperGrid(): View {
        val wrap = Ui.column(this)
        val controls = Ui.column(this)
        controls.addView(Ui.body(this,
            "Every wallpaper has an AMOLED pure-black variant and renders " +
            "at Screen / 2K / 4K / 8K when applied (your phone may downscale).",
            dim = true))
        controls.addView(Ui.spacer(this, 10))
        val toggleRow = Ui.row(this)
        toggleRow.addView(Ui.body(this, "AMOLED variant").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        toggleRow.addView(android.widget.Switch(this).apply {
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
            resRow.addView(TextView(this).apply {
                text = name.uppercase()
                textSize = 12f
                letterSpacing = 0.12f
                gravity = Gravity.CENTER
                setTextColor(if (i == prefs.wallpaperRes) prefs.accent else Ui.TEXT_DIM)
                background = Ui.glass(this@ThemesActivity, 14f,
                    if (i == prefs.wallpaperRes) 0x33 else 0x14)
                setPadding(Ui.dp(this@ThemesActivity, 12f), Ui.dp(this@ThemesActivity, 11f),
                    Ui.dp(this@ThemesActivity, 12f), Ui.dp(this@ThemesActivity, 11f))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { if (i > 0) marginStart = Ui.dp(this@ThemesActivity, 8f) }
                setOnClickListener {
                    prefs.wallpaperRes = i
                    showTab()
                }
            })
        }
        controls.addView(resRow)
        controls.addView(Ui.spacer(this, 14))
        wrap.addView(controls)
        val adapter = object : BaseAdapter() {
            override fun getCount() = Data100.wallpapers.size
            override fun getItem(p: Int) = Data100.wallpapers[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, convertView: View?, parent: ViewGroup): View {
                val wp = Data100.wallpapers[p]
                // Small real render (pattern included), cheap at preview size.
                val bmp: Bitmap = WallpaperRenderer.render(wp, 180, 320, amoledVariant = prefs.wallpaperAmoled)
                val bg = BitmapDrawable(resources, bmp).apply {
                    // Rounded corners via layering is overkill; hairline frame instead.
                }
                val selected = prefs.wallpaperId == wp.id
                return card(
                    (if (selected) "● " else "") + wp.name,
                    (if (wp.premium) "Premium · " else "") + "AMOLED · 2K · 4K · 8K",
                    bg
                )
            }
        }
        val g = grid(3, adapter) { pos ->
            val wp = Data100.wallpapers[pos]
            prefs.wallpaperId = wp.id
            IconStyler.clearCache() // icons follow the new wallpaper
            applyWallpaperAsync(wp, "Wallpaper applied: ${wp.name}")
            showTab()
        }
        wrap.addView(g, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return wrap
    }

    private fun iconStyleList(): View {
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        val col = Ui.column(this)
        col.addView(Ui.body(this,
            "10 shapes × 10 treatments = 100 styles, applied to every app icon. " +
            "With Auto icon theme on (Settings), icons follow the wallpaper instead.",
            dim = true))
        col.addView(Ui.spacer(this, 14))
        val autoRow = Ui.row(this)
        autoRow.addView(Ui.body(this, "Match icons to wallpaper (auto)").apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        autoRow.addView(android.widget.Switch(this).apply {
            isChecked = prefs.autoIconTheme
            setOnCheckedChangeListener { _, v ->
                prefs.autoIconTheme = v
                IconStyler.clearCache()
                showTab()
            }
        })
        col.addView(autoRow)
        col.addView(Ui.spacer(this, 18))

        col.addView(Ui.label(this, "Shape", prefs.accent))
        col.addView(Ui.spacer(this, 10))
        col.addView(chipGrid(IconStyles.SHAPES, prefs.iconShape) { prefs.iconShape = it })
        col.addView(Ui.spacer(this, 20))
        col.addView(Ui.label(this, "Treatment", prefs.accent))
        col.addView(Ui.spacer(this, 10))
        col.addView(chipGrid(IconStyles.TREATMENTS, prefs.iconTreatment) { prefs.iconTreatment = it })
        col.addView(Ui.spacer(this, 20))
        col.addView(Ui.label(this, "Accent colour", prefs.accent))
        col.addView(Ui.spacer(this, 10))
        val accentRow = Ui.row(this)
        for ((name, color) in Data100.accents) {
            val swatch = View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    if (prefs.accent == color) setStroke(Ui.dp(this@ThemesActivity, 2f), Color.WHITE)
                }
                layoutParams = LinearLayout.LayoutParams(
                    Ui.dp(this@ThemesActivity, 34f), Ui.dp(this@ThemesActivity, 34f)
                ).apply { marginEnd = Ui.dp(this@ThemesActivity, 12f) }
                contentDescription = name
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
        col.addView(accentRow)
        scroll.addView(col)
        return scroll
    }

    private fun chipGrid(items: List<String>, selected: Int, onPick: (Int) -> Unit): View {
        val col = Ui.column(this)
        var row = Ui.row(this)
        items.forEachIndexed { i, name ->
            if (i % 3 == 0 && i > 0) {
                col.addView(row)
                col.addView(Ui.spacer(this, 8))
                row = Ui.row(this)
            }
            val chip = TextView(this).apply {
                text = name
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(if (i == selected) prefs.accent else Ui.TEXT)
                background = Ui.glass(this@ThemesActivity, 14f, if (i == selected) 0x33 else 0x14)
                setPadding(Ui.dp(this@ThemesActivity, 10f), Ui.dp(this@ThemesActivity, 11f),
                    Ui.dp(this@ThemesActivity, 10f), Ui.dp(this@ThemesActivity, 11f))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    .apply { if (i % 3 > 0) marginStart = Ui.dp(this@ThemesActivity, 8f) }
                setOnClickListener {
                    onPick(i)
                    IconStyler.clearCache()
                    showTab()
                }
            }
            row.addView(chip)
        }
        col.addView(row)
        return col
    }

    private fun applyWallpaperAsync(def: Data100.WallpaperDef, successMsg: String) {
        Toast.makeText(this, "Applying…", Toast.LENGTH_SHORT).show()
        Thread {
            val ok = WallpaperRenderer.apply(this, def, prefs.wallpaperRes, prefs.wallpaperAmoled)
            runOnUiThread {
                Toast.makeText(
                    this,
                    if (ok) successMsg else "Could not apply the wallpaper — try from phone settings",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }.start()
    }
}

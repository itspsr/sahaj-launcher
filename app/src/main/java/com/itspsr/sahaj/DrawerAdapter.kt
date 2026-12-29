package com.itspsr.sahaj

import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

internal sealed class Row {
    data class Header(val text: String) : Row()
    data class App(val entry: AppEntry, val label: String, val favourite: Boolean) : Row()
    data class FolderRow(val folder: Prefs.Folder) : Row()
    data class Action(val title: String, val subtitle: String, val kind: String, val payload: String) : Row()
}

// ---------- adapter ----------

internal fun MainActivity.buildAdapter(): BaseAdapter = object : BaseAdapter() {
    override fun getCount(): Int = rows.size
    override fun getItem(position: Int): Any = rows[position]
    override fun getItemId(position: Int): Long = position.toLong()
    override fun getViewTypeCount(): Int = 4
    override fun getItemViewType(position: Int): Int =
        when (rows[position]) {
            is Row.Header -> 0
            is Row.App -> 1
            is Row.FolderRow -> 2
            is Row.Action -> 3
        }
    override fun isEnabled(position: Int): Boolean = rows[position] !is Row.Header

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val row = rows[position]
        if (row is Row.Header) {
            val tv = (convertView as? TextView) ?: Ui.label(this@buildAdapter, "", accent).apply {
                setPadding(Ui.dp(this@buildAdapter, 2f), Ui.dp(this@buildAdapter, 20f),
                    0, Ui.dp(this@buildAdapter, 10f))
            }
            tv.text = row.text.uppercase()
            tv.setTextColor(accent)
            return tv
        }
        if (row is Row.FolderRow || row is Row.Action) {
            val grid0 = prefs.gridMode
            val holder0: Holder
            val view0: LinearLayout
            if (convertView is LinearLayout && convertView.tag is Holder &&
                (convertView.tag as Holder).gridMode == grid0
            ) {
                view0 = convertView; holder0 = convertView.tag as Holder
            } else {
                holder0 = Holder().apply { gridMode = grid0 }
                view0 = LinearLayout(this@buildAdapter).apply {
                    orientation = if (grid0) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
                    gravity = if (grid0) Gravity.CENTER else Gravity.CENTER_VERTICAL
                    setPadding(Ui.dp(this@buildAdapter, 4f), Ui.dp(this@buildAdapter, 9f),
                        Ui.dp(this@buildAdapter, 4f), Ui.dp(this@buildAdapter, 9f))
                }
                holder0.icon = ImageView(this@buildAdapter)
                holder0.label = TextView(this@buildAdapter).apply {
                    setTextColor(Ui.TEXT)
                    ellipsize = android.text.TextUtils.TruncateAt.END
                }
                view0.addView(holder0.icon); view0.addView(holder0.label)
                view0.tag = holder0
            }
            val px0 = Ui.dp(this@buildAdapter,
                (prefs.iconSizeDp + if (prefs.seniorMode) 14 else 0).toFloat())
            holder0.icon.layoutParams = LinearLayout.LayoutParams(px0, px0).apply {
                if (!grid0) marginEnd = Ui.dp(this@buildAdapter, 18f)
                if (grid0) gravity = Gravity.CENTER_HORIZONTAL
            }
            holder0.label.layoutParams = LinearLayout.LayoutParams(
                if (grid0) ViewGroup.LayoutParams.MATCH_PARENT else 0,
                ViewGroup.LayoutParams.WRAP_CONTENT, if (grid0) 0f else 1f
            ).apply { if (grid0) topMargin = Ui.dp(this@buildAdapter, 7f) }
            holder0.label.gravity = if (grid0) Gravity.CENTER else Gravity.START
            when (row) {
                is Row.FolderRow -> {
                    holder0.icon.setImageBitmap(
                        IconStyler.placeholder(row.folder.name, px0, accent))
                    holder0.label.text =
                        "${row.folder.name}  ·  ${row.folder.components.size} apps"
                    applyLabelStyle(holder0.label, small = grid0)
                    if (prefs.seniorMode) holder0.label.textSize += 4f
                }
                is Row.Action -> {
                    holder0.icon.setImageBitmap(
                        IconStyler.placeholder(row.title, px0, accent))
                    holder0.label.text = "${row.title}\n${row.subtitle}"
                    holder0.label.textSize = if (grid0) 12f else 15f
                    holder0.label.setTextColor(accent)
                }
                else -> {}
            }
            if (row is Row.FolderRow) holder0.label.setTextColor(Ui.TEXT)
            return view0
        }
        row as Row.App
        val grid = prefs.gridMode
        val holder: Holder
        val view: LinearLayout
        if (convertView is LinearLayout && convertView.tag is Holder &&
            (convertView.tag as Holder).gridMode == grid
        ) {
            view = convertView
            holder = convertView.tag as Holder
        } else {
            holder = Holder().apply { gridMode = grid }
            view = LinearLayout(this@buildAdapter).apply {
                background = android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(
                        Color.argb(46, Color.red(accent), Color.green(accent), Color.blue(accent))
                    ), null, null
                )
                orientation = if (grid) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
                gravity = if (grid) Gravity.CENTER else Gravity.CENTER_VERTICAL
                setPadding(Ui.dp(this@buildAdapter, 4f), Ui.dp(this@buildAdapter, 9f),
                    Ui.dp(this@buildAdapter, 4f), Ui.dp(this@buildAdapter, 9f))
                if (grid) setPadding(Ui.dp(this@buildAdapter, 4f), Ui.dp(this@buildAdapter, 6f),
                    Ui.dp(this@buildAdapter, 4f), Ui.dp(this@buildAdapter, 6f))
            }
            holder.icon = ImageView(this@buildAdapter)
            holder.label = TextView(this@buildAdapter).apply {
                setTextColor(Ui.TEXT)
                maxLines = if (grid) 1 else 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                gravity = if (grid) Gravity.CENTER else Gravity.START
            }
            view.addView(holder.icon)
            view.addView(holder.label)
            view.tag = holder
        }
        val iconDp = prefs.iconSizeDp + if (prefs.seniorMode) 14 else 0
        val iconPx = Ui.dp(this@buildAdapter, iconDp.toFloat())
        holder.icon.layoutParams = LinearLayout.LayoutParams(iconPx, iconPx).apply {
            if (!grid) marginEnd = Ui.dp(this@buildAdapter, 18f)
            if (grid) gravity = Gravity.CENTER_HORIZONTAL
        }
        holder.label.text = row.label
        holder.label.visibility =
            if (prefs.drawerLabels || prefs.seniorMode) View.VISIBLE else View.GONE
        applyLabelStyle(holder.label, small = grid)
        if (prefs.seniorMode) holder.label.textSize += 4f
        if (row.favourite && !grid && prefs.labelStyle != 2) {
            holder.label.typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        }
        holder.label.layoutParams = LinearLayout.LayoutParams(
            if (grid) ViewGroup.LayoutParams.MATCH_PARENT else 0,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            if (grid) 0f else 1f
        ).apply { if (grid) topMargin = Ui.dp(this@buildAdapter, 7f) }

        // Icon: cached styled bitmap, else letter avatar instantly,
        // real logo swaps in async. Never a blank cell (v0.1 bug).
        val entry = row.entry
        holder.boundComponent = entry.component
        bindIcon(holder.icon, entry, iconPx)

        // Staggered entrance for favourites on first show (premium only, one-shot).
        if (premium && !entrancePlayed && position < 10 && query.isEmpty()) {
            Ui.entrance(view, true, position * 35L)
        }
        return view
    }
}

private class Holder {
    lateinit var icon: ImageView
    lateinit var label: TextView
    var boundComponent: String? = null
    var gridMode: Boolean = false
}

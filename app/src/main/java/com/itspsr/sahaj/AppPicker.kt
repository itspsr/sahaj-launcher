package com.itspsr.sahaj

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

/**
 * Searchable app picker (glass dialog) — used to choose the 5 favourite
 * apps on the home screen, from home (long-press a slot) and Settings.
 * Includes a "Velvet Browser" entry (pseudo-component [VELVET]).
 */
object AppPicker {

    const val VELVET = "sahaj:velvet"
    const val AUTO = ""

    fun show(
        ctx: Context,
        apps: List<AppEntry>,
        title: String,
        velvetLabel: String = "Velvet Browser",
        labelOf: (AppEntry) -> String,
        onPick: (String) -> Unit
    ) {
        val dialog = Dialog(ctx)
        val col = Ui.column(ctx).apply {
            background = Ui.glass(ctx, Ui.RADIUS_CARD, 0xF2)
            setPadding(Ui.dp(ctx, 20f), Ui.dp(ctx, 20f), Ui.dp(ctx, 20f), Ui.dp(ctx, 12f))
        }
        col.addView(Ui.title(ctx, title, 19f))
        col.addView(Ui.spacer(ctx, 12))
        val search = EditText(ctx).apply {
            hint = "Search apps"
            textSize = 15f
            setTextColor(Ui.TEXT)
            setHintTextColor(Ui.TEXT_DIM)
            background = Ui.glass(ctx, Ui.RADIUS_ROW)
            minimumHeight = Ui.dp(ctx, 52f)
            setPadding(Ui.dp(ctx, 16f), Ui.dp(ctx, 14f), Ui.dp(ctx, 16f), Ui.dp(ctx, 14f))
            isSingleLine = true
        }
        col.addView(search)
        col.addView(Ui.spacer(ctx, 8))

        // Rows: (display label, component to store)
        var rows: List<Pair<String, String>> = emptyList()
        fun buildRows(query: String) {
            val q = query.trim().lowercase()
            val base = mutableListOf(
                "Auto (smart default)" to AUTO,
                velvetLabel to VELVET
            )
            base += apps.map { labelOf(it) to it.component }
            rows = if (q.isEmpty()) base
                else base.filter { it.first.lowercase().contains(q) }
        }
        buildRows("")

        val adapter = object : BaseAdapter() {
            override fun getCount() = rows.size
            override fun getItem(p: Int) = rows[p]
            override fun getItemId(p: Int) = p.toLong()
            override fun getView(p: Int, convertView: View?, parent: ViewGroup): View {
                val tv = (convertView as? TextView) ?: TextView(ctx).apply {
                    textSize = 15.5f
                    setTextColor(Ui.TEXT)
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    minimumHeight = Ui.dp(ctx, 52f)
                    setPadding(Ui.dp(ctx, 6f), Ui.dp(ctx, 13f), Ui.dp(ctx, 6f), Ui.dp(ctx, 13f))
                }
                tv.text = rows[p].first
                return tv
            }
        }
        val list = ListView(ctx).apply {
            divider = null
            dividerHeight = 0
            isVerticalScrollBarEnabled = false
            setAdapter(adapter)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(ctx, 380f)
            )
            setOnItemClickListener { _, _, pos, _ ->
                val picked = rows.getOrNull(pos)?.second ?: return@setOnItemClickListener
                dialog.dismiss()
                onPick(picked)
            }
        }
        val empty = Ui.emptyState(ctx, "No apps found",
            "Try a shorter name.").apply { visibility = View.GONE }
        col.addView(list)
        col.addView(empty)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                buildRows(s?.toString().orEmpty())
                adapter.notifyDataSetChanged()
                empty.visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
                list.visibility = if (rows.isEmpty()) View.GONE else View.VISIBLE
            }
        })

        dialog.setContentView(col)
        dialog.window?.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
        )
        dialog.window?.setLayout(
            (ctx.resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }
}

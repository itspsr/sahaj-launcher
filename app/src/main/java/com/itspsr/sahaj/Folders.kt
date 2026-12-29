package com.itspsr.sahaj

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

// ---------- pop-up folders ----------

internal fun MainActivity.createFolderDialog(seed: AppEntry) {
    val input = EditText(this).apply {
        hint = "Folder name (e.g. Work, Social, Money)"
        setTextColor(Ui.TEXT)
    }
    android.app.AlertDialog.Builder(this)
        .setTitle("New pop-up folder")
        .setView(input)
        .setPositiveButton("Create") { _, _ ->
            val name = input.text.toString().trim().ifEmpty { "Folder" }
            prefs.folders = prefs.folders + Prefs.Folder(name, listOf(seed.component))
            rebuildRows()
            Toast.makeText(this, "Folder created — long-press apps to add them",
                Toast.LENGTH_LONG).show()
        }
        .setNegativeButton("Cancel", null)
        .show()
}

internal fun MainActivity.addToFolderDialog(entry: AppEntry) {
    val folders = prefs.folders
    if (folders.isEmpty()) {
        createFolderDialog(entry)
        return
    }
    showGlassMenu("Add to which folder?", folders.map { folder ->
        folder.name to {
            if (entry.component !in folder.components) {
                prefs.folders = folders.map {
                    if (it.name == folder.name)
                        it.copy(components = it.components + entry.component)
                    else it
                }
                rebuildRows()
            }
            Toast.makeText(this, "Added to ${folder.name}", Toast.LENGTH_SHORT).show()
        }
    })
}

internal fun MainActivity.showFolderMenu(folder: Prefs.Folder) {
    showGlassMenu(folder.name, listOf(
        "Open" to { showFolderPopup(folder) },
        "Rename" to {
            val input = EditText(this).apply { setText(folder.name); setTextColor(Ui.TEXT) }
            android.app.AlertDialog.Builder(this)
                .setTitle("Folder rename")
                .setView(input)
                .setPositiveButton("Save") { _, _ ->
                    val name = input.text.toString().trim().ifEmpty { folder.name }
                    prefs.folders = prefs.folders.map {
                        if (it.name == folder.name) it.copy(name = name) else it
                    }
                    rebuildRows()
                }
                .setNegativeButton("Cancel", null)
                .show()
        },
        "Delete folder" to {
            prefs.folders = prefs.folders.filter { it.name != folder.name }
            rebuildRows()
        }
    ))
}

/** Glass pop-up grid of the folder's apps, icons + labels. */
internal fun MainActivity.showFolderPopup(folder: Prefs.Folder) {
    val byComponent = visibleApps().associateBy { it.component }
    val apps = folder.components.mapNotNull { byComponent[it] }
    if (apps.isEmpty()) {
        Toast.makeText(this, "This folder is empty", Toast.LENGTH_SHORT).show()
        return
    }
    val dialog = android.app.Dialog(this)
    val col = Ui.column(this).apply {
        background = Ui.glass(this@showFolderPopup, 26f, 0xE6)
        setPadding(Ui.dp(this@showFolderPopup, 22f), Ui.dp(this@showFolderPopup, 20f),
            Ui.dp(this@showFolderPopup, 22f), Ui.dp(this@showFolderPopup, 18f))
    }
    col.addView(Ui.title(this, folder.name, 20f))
    col.addView(Ui.spacer(this, 14))
    val grid = GridView(this).apply {
        numColumns = 4
        horizontalSpacing = Ui.dp(this@showFolderPopup, 10f)
        verticalSpacing = Ui.dp(this@showFolderPopup, 16f)
    }
    grid.adapter = object : BaseAdapter() {
        override fun getCount() = apps.size
        override fun getItem(position: Int) = apps[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val entry = apps[position]
            val cell = (convertView as? LinearLayout) ?: Ui.column(this@showFolderPopup).apply {
                gravity = Gravity.CENTER
                addView(ImageView(this@showFolderPopup))
                addView(TextView(this@showFolderPopup).apply {
                    gravity = Gravity.CENTER
                })
            }
            val icon = cell.getChildAt(0) as ImageView
            val label = cell.getChildAt(1) as TextView
            val px = Ui.dp(this@showFolderPopup, 52f)
            icon.layoutParams = LinearLayout.LayoutParams(px, px)
                .apply { gravity = Gravity.CENTER_HORIZONTAL }
            label.text = displayLabel(entry)
            label.visibility = if (prefs.drawerLabels) View.VISIBLE else View.GONE
            applyLabelStyle(label, small = true)
            label.gravity = Gravity.CENTER
            bindIcon(icon, entry, px)
            return cell
        }
    }
    grid.setOnItemClickListener { _, _, pos, _ ->
        dialog.dismiss()
        launchApp(apps[pos])
    }
    col.addView(grid)
    dialog.setContentView(col)
    dialog.window?.setBackgroundDrawable(
        android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
    )
    dialog.window?.setLayout(
        (resources.displayMetrics.widthPixels * 0.88).toInt(),
        ViewGroup.LayoutParams.WRAP_CONTENT
    )
    dialog.show()
    if (premium) Ui.entrance(col, true)
}

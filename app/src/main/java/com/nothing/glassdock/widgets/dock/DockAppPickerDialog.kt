package com.nothing.glassdock.widgets.dock

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.nothing.glassdock.R

/**
 * Searchable app chooser dialog for selecting dock shortcut slots.
 */
object DockAppPickerDialog {

    data class AppEntry(val label: String, val packageName: String, val icon: Drawable)

    fun loadInstalledApps(pm: PackageManager): List<AppEntry> {
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(mainIntent, 0)
            .map {
                AppEntry(
                    label = it.loadLabel(pm).toString(),
                    packageName = it.activityInfo.packageName,
                    icon = it.loadIcon(pm)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun show(
        context: Context,
        slotIndex: Int,
        apps: List<AppEntry>,
        onAppSelected: (packageName: String) -> Unit
    ) {
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 8)
        }
        val searchBox = EditText(context).apply {
            hint = "Search apps..."
            setSingleLine()
        }
        val listView = ListView(context)
        container.addView(searchBox)
        container.addView(listView)

        val filtered = apps.toMutableList()
        val adapter = object : ArrayAdapter<AppEntry>(context, R.layout.item_app_picker, filtered) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView ?: LayoutInflater.from(context)
                    .inflate(R.layout.item_app_picker, parent, false)
                val item = getItem(position)!!
                row.findViewById<ImageView>(R.id.app_icon).setImageDrawable(item.icon)
                row.findViewById<TextView>(R.id.app_label).text = item.label
                return row
            }
        }
        listView.adapter = adapter

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase().orEmpty()
                filtered.clear()
                if (q.isEmpty()) {
                    filtered.addAll(apps)
                } else {
                    filtered.addAll(apps.filter { it.label.lowercase().contains(q) })
                }
                adapter.notifyDataSetChanged()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle("Choose App for Slot ${slotIndex + 1}")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .create()

        listView.setOnItemClickListener { _, _, position, _ ->
            onAppSelected(filtered[position].packageName)
            dialog.dismiss()
        }

        dialog.show()
    }
}

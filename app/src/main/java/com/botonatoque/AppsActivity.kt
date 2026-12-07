package com.botonatoque

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView

/** Lista las apps instaladas para marcar en cuáles se activan los botones → toque. */
class AppsActivity : Activity() {

    private val pkgs = ArrayList<String>()
    private lateinit var listView: ListView
    private var saved: Set<String> = emptySet()

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pm = packageManager
        val found = LinkedHashMap<String, String>()
        for (cat in listOf(Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_LEANBACK_LAUNCHER)) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(cat)
            for (ri in pm.queryIntentActivities(intent, 0)) {
                val pkg = ri.activityInfo.packageName
                if (pkg == packageName) continue
                if (!found.containsKey(pkg)) found[pkg] = ri.loadLabel(pm).toString()
            }
        }
        val sorted = found.entries.sortedBy { it.value.lowercase() }
        saved = Store.loadApps(this)

        val labels = ArrayList<String>()
        for (e in sorted) {
            pkgs.add(e.key)
            labels.add("${e.value}   (${e.key})")
        }

        listView = ListView(this)
        val pad = (24 * resources.displayMetrics.density).toInt()
        listView.setPadding(pad, pad, pad, pad)
        listView.choiceMode = ListView.CHOICE_MODE_MULTIPLE
        listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_multiple_choice, labels)
        for ((i, p) in pkgs.withIndex()) {
            if (p in saved) listView.setItemChecked(i, true)
        }
        listView.setOnItemClickListener { _, _, _, _ -> save() }
        setContentView(listView)
    }

    private fun save() {
        val checked = listView.checkedItemPositions
        val out = HashSet<String>()
        for (i in pkgs.indices) {
            if (checked.get(i)) out.add(pkgs[i])
        }
        // Conserva apps guardadas que ya no aparecen en la lista.
        for (p in saved) {
            if (p !in pkgs) out.add(p)
        }
        Store.saveApps(this, out)
    }
}

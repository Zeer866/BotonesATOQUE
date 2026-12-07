package com.botonatoque

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var adapter: ArrayAdapter<String>
    private val keys = ArrayList<Int>()
    private val labels = ArrayList<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        val pad = (32 * d).toInt()

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(pad, pad, pad, pad)

        val title = TextView(this)
        title.text = "Botón → Toque"
        title.textSize = 28f
        root.addView(title)

        status = TextView(this)
        status.textSize = 16f
        status.setPadding(0, 0, 0, (12 * d).toInt())
        root.addView(status)

        root.addView(button("1) Activar el servicio de accesibilidad") { openAccessibility() })
        root.addView(button("2) Elegir en qué juegos funciona") {
            startActivity(Intent(this, AppsActivity::class.java))
        })
        root.addView(button("3) Agregar un botón → toque") {
            startActivity(Intent(this, CaptureActivity::class.java))
        })
        root.addView(button("4) Ver registro de diagnóstico") { showLog() })

        val hint = TextView(this)
        hint.text = "Botones configurados (OK sobre uno para borrarlo):"
        hint.textSize = 16f
        hint.setPadding(0, (16 * d).toInt(), 0, (8 * d).toInt())
        root.addView(hint)

        val list = ListView(this)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, pos, _ -> confirmDelete(keys[pos]) }
        root.addView(list, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun button(text: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = text
        b.isAllCaps = false
        b.setOnClickListener { onClick() }
        return b
    }

    private fun refresh() {
        val maps = Store.loadMappings(this)
        keys.clear()
        labels.clear()
        for ((k, p) in maps) {
            keys.add(k)
            labels.add("${Store.keyName(k)}  →  X ${(p.x * 100).roundToInt()}%   Y ${(p.y * 100).roundToInt()}%")
        }
        adapter.notifyDataSetChanged()
        val on = if (serviceEnabled()) "ACTIVO" else "DESACTIVADO"
        status.text = "Servicio: $on   ·   Juegos: ${Store.loadApps(this).size}   ·   Botones: ${maps.size}"
    }

    private fun serviceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val cn = ComponentName(this, TapService::class.java)
        val full = cn.flattenToString()
        val short = cn.flattenToShortString()
        return enabled.split(':').any { it.equals(full, true) || it.equals(short, true) }
    }

    private fun openAccessibility() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this,
                "Abre Ajustes → Sistema → Accesibilidad y activa Botón a Toque",
                Toast.LENGTH_LONG).show()
        }
    }

    private fun showLog() {
        val text = DebugLog.read(this).ifEmpty { "(el registro está vacío)" }
        AlertDialog.Builder(this)
            .setTitle("Registro de diagnóstico")
            .setMessage(text)
            .setPositiveButton("Cerrar", null)
            .setNegativeButton("Borrar") { _, _ -> DebugLog.clear(this) }
            .show()
    }

    private fun confirmDelete(key: Int) {
        AlertDialog.Builder(this)
            .setTitle("¿Borrar ${Store.keyName(key)}?")
            .setPositiveButton("Borrar") { _, _ ->
                val m = Store.loadMappings(this)
                m.remove(key)
                Store.saveMappings(this, m)
                refresh()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}

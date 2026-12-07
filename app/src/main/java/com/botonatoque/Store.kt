package com.botonatoque

import android.content.Context
import android.content.SharedPreferences
import android.view.KeyEvent
import org.json.JSONObject

/** Posición del toque como fracción de la pantalla (0.0 a 1.0). */
data class TapPoint(val x: Float, val y: Float)

object Store {
    private const val PREFS = "boton_a_toque"
    private const val KEY_MAP = "mappings"
    private const val KEY_APPS = "apps"

    fun prefs(c: Context): SharedPreferences =
        c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadMappings(c: Context): LinkedHashMap<Int, TapPoint> {
        val out = LinkedHashMap<Int, TapPoint>()
        val raw = prefs(c).getString(KEY_MAP, null) ?: return out
        try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val p = obj.getJSONObject(k)
                out[k.toInt()] = TapPoint(p.getDouble("x").toFloat(), p.getDouble("y").toFloat())
            }
        } catch (e: Exception) {
            // Datos dañados: se ignoran.
        }
        return out
    }

    fun saveMappings(c: Context, map: Map<Int, TapPoint>) {
        val obj = JSONObject()
        for ((k, p) in map) {
            val point = JSONObject()
            point.put("x", p.x.toDouble())
            point.put("y", p.y.toDouble())
            obj.put(k.toString(), point)
        }
        prefs(c).edit().putString(KEY_MAP, obj.toString()).apply()
    }

    fun loadApps(c: Context): Set<String> =
        HashSet(prefs(c).getStringSet(KEY_APPS, emptySet()) ?: emptySet())

    fun saveApps(c: Context, apps: Set<String>) {
        prefs(c).edit().putStringSet(KEY_APPS, HashSet(apps)).apply()
    }

    fun keyName(code: Int): String =
        KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
}

package com.botonatoque

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Servicio de accesibilidad que intercepta los botones configurados y los convierte
 * en un toque sostenido en pantalla: al presionar el botón el "dedo" baja, y al soltarlo sube.
 * Solo actúa dentro de las apps elegidas por el usuario.
 */
class TapService : AccessibilityService() {

    private class Hold(val path: Path) {
        var stroke: GestureDescription.StrokeDescription? = null
        var release = false
    }

    private val handler = Handler(Looper.getMainLooper())
    private val active = LinkedHashMap<Int, Hold>()
    private var inFlight = false
    private var mappings: Map<Int, TapPoint> = emptyMap()
    private var apps: Set<String> = emptySet()
    private var currentPkg: String? = null

    private val prefListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> reload() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        reload()
        Store.prefs(this).registerOnSharedPreferenceChangeListener(prefListener)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        Store.prefs(this).unregisterOnSharedPreferenceChangeListener(prefListener)
        releaseAll()
        return super.onUnbind(intent)
    }

    private fun reload() {
        mappings = Store.loadMappings(this)
        apps = Store.loadApps(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg in IGNORED_PACKAGES) return
        if (pkg != currentPkg) {
            currentPkg = pkg
            releaseAll()
        }
    }

    override fun onInterrupt() {
        releaseAll()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val pkg = currentPkg ?: return false
        if (pkg !in apps) return false
        val point = mappings[event.keyCode] ?: return false
        when (event.action) {
            KeyEvent.ACTION_DOWN -> if (event.repeatCount == 0) press(event.keyCode, point)
            KeyEvent.ACTION_UP -> release(event.keyCode)
        }
        return true
    }

    private fun press(key: Int, p: TapPoint) {
        if (active.containsKey(key)) return
        val dm = resources.displayMetrics
        val x = (p.x * dm.widthPixels).coerceIn(1f, (dm.widthPixels - 1).toFloat())
        val y = (p.y * dm.heightPixels).coerceIn(1f, (dm.heightPixels - 1).toFloat())
        val path = Path()
        path.moveTo(x, y)
        active[key] = Hold(path)
        pump()
    }

    private fun release(key: Int) {
        val h = active[key] ?: return
        h.release = true
        pump()
    }

    private fun releaseAll() {
        for (h in active.values) h.release = true
        pump()
    }

    /**
     * Envía un paso del gesto con todos los dedos activos. Los dedos que siguen presionados
     * continúan (willContinue = true); los que ya se soltaron terminan con un último segmento.
     * Cuando el sistema termina el paso, se envía el siguiente.
     */
    private fun pump() {
        if (inFlight || active.isEmpty()) return
        val builder = GestureDescription.Builder()
        val finished = ArrayList<Int>()
        for ((key, h) in active) {
            val prev = h.stroke
            val s: GestureDescription.StrokeDescription = if (prev == null) {
                if (h.release) {
                    finished.add(key)
                    GestureDescription.StrokeDescription(h.path, 0, TAP_MS, false)
                } else {
                    GestureDescription.StrokeDescription(h.path, 0, SEGMENT_MS, true)
                }
            } else if (h.release) {
                finished.add(key)
                prev.continueStroke(h.path, 0, 1, false)
            } else {
                prev.continueStroke(h.path, 0, SEGMENT_MS, true)
            }
            h.stroke = s
            builder.addStroke(s)
        }
        for (k in finished) active.remove(k)

        inFlight = true
        val ok = dispatchGesture(builder.build(), object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                inFlight = false
                pump()
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                inFlight = false
                active.clear()
            }
        }, handler)
        if (!ok) {
            inFlight = false
            active.clear()
        }
    }

    companion object {
        private const val SEGMENT_MS = 40L
        private const val TAP_MS = 30L
        private val IGNORED_PACKAGES = setOf("com.android.systemui", "android")
    }
}

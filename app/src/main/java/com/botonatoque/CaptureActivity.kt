package com.botonatoque

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import kotlin.math.roundToInt

/**
 * Paso 1: presionas el botón del control que quieres usar.
 * Paso 2: mueves una cruz con las flechas hasta el punto de la pantalla donde debe ir el toque
 * y confirmas con OK / Enter / A.
 */
class CaptureActivity : Activity() {

    private lateinit var pickerView: PickerView
    private var keyCode = -1
    private var px = 0.5f
    private var py = 0.5f
    private var stageStart = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        pickerView = PickerView(this)
        setContentView(pickerView)
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (e.action != KeyEvent.ACTION_DOWN) return true
        if (e.keyCode == KeyEvent.KEYCODE_BACK) {
            finish()
            return true
        }
        if (keyCode < 0) {
            if (e.repeatCount == 0) {
                keyCode = e.keyCode
                stageStart = SystemClock.uptimeMillis()
                pickerView.invalidate()
            }
            return true
        }
        val step = 0.005f * (1 + minOf(e.repeatCount, 15))
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> px = (px - step).coerceIn(0.01f, 0.99f)
            KeyEvent.KEYCODE_DPAD_RIGHT -> px = (px + step).coerceIn(0.01f, 0.99f)
            KeyEvent.KEYCODE_DPAD_UP -> py = (py - step).coerceIn(0.01f, 0.99f)
            KeyEvent.KEYCODE_DPAD_DOWN -> py = (py + step).coerceIn(0.01f, 0.99f)
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_BUTTON_A -> {
                // Se ignora la confirmación justo después de capturar el botón (evita doble disparo).
                if (e.repeatCount == 0 && SystemClock.uptimeMillis() - stageStart > 500) save()
            }
        }
        pickerView.invalidate()
        return true
    }

    private fun save() {
        val m = Store.loadMappings(this)
        m[keyCode] = TapPoint(px, py)
        Store.saveMappings(this, m)
        Toast.makeText(this, "Listo: ${Store.keyName(keyCode)} → toque", Toast.LENGTH_SHORT).show()
        finish()
    }

    private inner class PickerView(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val d = resources.displayMetrics.density

        override fun onDraw(canvas: Canvas) {
            canvas.drawColor(0xFF10151B.toInt())
            val w = width.toFloat()
            val h = height.toFloat()
            paint.textAlign = Paint.Align.CENTER
            paint.style = Paint.Style.FILL

            if (keyCode < 0) {
                paint.color = Color.WHITE
                paint.textSize = 28 * d
                canvas.drawText("Presiona el botón del control que quieres usar", w / 2, h / 2 - 10 * d, paint)
                paint.color = 0xFFAAB4BE.toInt()
                paint.textSize = 18 * d
                canvas.drawText("(Atrás para cancelar)", w / 2, h / 2 + 30 * d, paint)
                return
            }

            val x = px * w
            val y = py * h
            paint.color = 0x66FFFFFF
            paint.strokeWidth = 2 * d
            canvas.drawLine(0f, y, w, y, paint)
            canvas.drawLine(x, 0f, x, h, paint)

            paint.style = Paint.Style.STROKE
            paint.color = 0xFFFFD54F.toInt()
            paint.strokeWidth = 4 * d
            canvas.drawCircle(x, y, 26 * d, paint)

            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.textSize = 20 * d
            canvas.drawText(
                "Botón: ${Store.keyName(keyCode)}  —  flechas para mover, OK para guardar, Atrás para cancelar",
                w / 2, 48 * d, paint)
            canvas.drawText(
                "X ${(px * 100).roundToInt()}%    Y ${(py * 100).roundToInt()}%",
                w / 2, h - 32 * d, paint)
        }
    }
}

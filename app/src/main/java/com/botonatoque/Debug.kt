package com.botonatoque

import android.app.Application
import android.content.Context
import android.util.Log
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Registro simple guardado en el dispositivo para ver qué le pasa al servicio. */
object DebugLog {
    private const val FILE = "boton_a_toque_log"
    private const val KEY = "log"
    private const val MAX_CHARS = 6000

    @Synchronized
    fun add(c: Context, msg: String) {
        Log.d("BotonAToque", msg)
        try {
            val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
            val p = c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            var text = (p.getString(KEY, "") ?: "") + time + " " + msg + "\n"
            if (text.length > MAX_CHARS) text = text.substring(text.length - MAX_CHARS)
            p.edit().putString(KEY, text).commit()
        } catch (e: Exception) {
            // Sin registro, no pasa nada.
        }
    }

    fun read(c: Context): String =
        c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""

    fun clear(c: Context) {
        c.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().remove(KEY).commit()
    }
}

/** Guarda en el registro cualquier cierre inesperado de la app o del servicio. */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            DebugLog.add(this, "CIERRE INESPERADO en ${t.name}: " + Log.getStackTraceString(e).take(1500))
            previous?.uncaughtException(t, e)
        }
        DebugLog.add(this, "Proceso iniciado")
    }
}

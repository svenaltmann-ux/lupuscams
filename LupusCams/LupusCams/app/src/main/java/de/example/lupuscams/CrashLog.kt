package de.example.lupuscams

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Schreibt bei einem Absturz den Fehlertext in eine Datei. Die App zeigt ihn beim nächsten Start an,
 * damit man ihn weitergeben kann. Zugangsdaten in rtsp-Adressen werden unkenntlich gemacht.
 * (Absturzursachen im Systemcode außerhalb von Java/Kotlin lassen sich so nicht erfassen.)
 */
object CrashLog {
    private const val FILE = "last_crash.txt"

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val sw = StringWriter()
                error.printStackTrace(PrintWriter(sw))
                val text = "Thread: ${thread.name}\n$sw"
                    .replace(Regex("rtsp://[^@\\s/]+@"), "rtsp://***@")
                    .replace(Regex("pwd=[^&\\s]+"), "pwd=***")
                File(app.filesDir, FILE).writeText(text)
            } catch (e: Throwable) {
                // Absturzprotokoll darf nie selbst zum Problem werden
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun read(context: Context): String? {
        return try {
            val f = File(context.filesDir, FILE)
            if (f.exists()) f.readText() else null
        } catch (e: Exception) {
            null
        }
    }

    fun clear(context: Context) {
        try {
            File(context.filesDir, FILE).delete()
        } catch (e: Exception) {
            // ignorieren
        }
    }
}

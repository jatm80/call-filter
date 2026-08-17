package com.jatm.callfilter.diagnostics

import android.content.Context
import android.util.Log
import java.io.File
import java.text.DateFormat
import java.util.Date

/** Local-only diagnostics for user-visible debugging. No network or external storage. */
class LocalDiagnostics(context: Context) {
    private val file = File(context.filesDir, "diagnostics.log")

    @Synchronized
    fun record(message: String, throwable: Throwable? = null) {
        val time = DateFormat.getDateTimeInstance().format(Date())
        val throwableText = throwable?.let { "\n${it.stackTraceToString()}" }.orEmpty()
        val line = "$time - $message$throwableText\n"
        try {
            file.appendText(line)
            trimIfNeeded()
        } catch (io: Exception) {
            Log.w("CallFilterDiagnostics", "Unable to write local diagnostics", io)
        }
    }

    @Synchronized
    fun readText(maxChars: Int = 12000): String = try {
        if (!file.exists()) {
            "No local diagnostics recorded yet."
        } else {
            val text = file.readText()
            if (text.length <= maxChars) text else text.takeLast(maxChars)
        }
    } catch (io: Exception) {
        Log.w("CallFilterDiagnostics", "Unable to read local diagnostics", io)
        "Unable to read local diagnostics: ${io.message ?: "unknown error"}"
    }

    @Synchronized
    fun clear() {
        try {
            if (file.exists()) file.writeText("")
        } catch (io: Exception) {
            Log.w("CallFilterDiagnostics", "Unable to clear local diagnostics", io)
        }
    }

    @Synchronized
    private fun trimIfNeeded(maxChars: Int = 50000) {
        if (!file.exists() || file.length() <= maxChars) return
        val text = file.readText().takeLast(maxChars)
        file.writeText(text)
    }
}

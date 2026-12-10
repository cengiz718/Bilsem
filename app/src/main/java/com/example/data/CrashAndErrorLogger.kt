package com.example.data

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashAndErrorLogger {

    private const val LOG_FILE_NAME = "bilsem_error_log.txt"
    private const val MAX_LOG_BYTES = 48_000L

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appContext = context.applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    logError(
                        context = appContext,
                        tag = "UncaughtException[${thread.name}]",
                        message = throwable.message ?: "Beklenmeyen uygulama hatası",
                        throwable = throwable
                    )
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    @Synchronized
    fun logError(
        context: Context,
        tag: String,
        message: String,
        throwable: Throwable? = null
    ) {
        Log.e(tag, message, throwable)
        runCatching {
            val file = File(context.filesDir, LOG_FILE_NAME)
            if (file.exists() && file.length() > MAX_LOG_BYTES) {
                val tail = file.readText().takeLast(24_000)
                file.writeText(tail)
            }
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale("tr", "TR")).format(Date())
            val stack = throwable?.stackTraceToString()?.take(1200).orEmpty()
            val entry = buildString {
                appendLine("[$stamp] $tag: $message")
                if (stack.isNotBlank()) appendLine(stack)
                appendLine("---")
            }
            file.appendText(entry)
        }
    }

    @Synchronized
    fun readLogs(context: Context): String {
        val file = File(context.filesDir, LOG_FILE_NAME)
        return if (file.exists()) file.readText().ifBlank { "Henüz hata kaydı yok." }
        else "Henüz hata kaydı yok."
    }

    @Synchronized
    fun clearLogs(context: Context) {
        val file = File(context.filesDir, LOG_FILE_NAME)
        if (file.exists()) file.delete()
    }
}

package com.tmteclas.app

import android.content.Context
import android.os.Environment
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppCrashHandler {
    private const val TAG = "TMTECLAS_FATAL"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appCtx = context.applicationContext ?: context
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            writeCrashReport(appCtx, "Thread=${thread.name}", throwable)
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun writeCrashReport(context: Context?, origin: String, throwable: Throwable) {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val report = buildString {
            appendLine("=== TM TECLAS DIAGNOSTICO ($stamp) ===")
            appendLine("Origem: $origin")
            appendLine("Erro: ${throwable.javaClass.name}: ${throwable.message}")
            appendLine("--- StackTrace ---")
            appendLine(
                try {
                    throwable.stackTraceToString()
                } catch (_: Throwable) {
                    throwable.toString()
                }
            )
        }
        Log.e(TAG, report)
        if (context != null) {
            try {
                File(context.filesDir, "tmteclas_crash.txt").writeText(report)
            } catch (_: Throwable) {
            }
            try {
                val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (dl != null) {
                    File(dl, "TMTECLAS_ULTIMO_ERRO.txt").writeText(report)
                }
            } catch (_: Throwable) {
            }
        }
    }
}

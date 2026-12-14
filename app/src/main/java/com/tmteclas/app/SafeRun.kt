package com.tmteclas.app

import android.content.Context
import android.os.Environment
import android.util.Log
import java.io.File

object SafeRun {
    private const val TAG = "TMTECLAS_SAFE"

    fun recordError(context: Context?, tag: String, throwable: Throwable) {
        Log.e(TAG, "[$tag] ${throwable.javaClass.simpleName}: ${throwable.message}", throwable)
        val trace = try {
            throwable.stackTraceToString()
        } catch (_: Throwable) {
            throwable.toString()
        }
        if (context != null) {
            try {
                File(context.filesDir, "tmteclas_crash.txt").writeText(trace)
            } catch (_: Throwable) {}
            try {
                val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (dl != null) {
                    File(dl, "tmteclas_crash.txt").writeText(trace)
                }
            } catch (_: Throwable) {}
        }
    }

    inline fun <T> run(
        context: Context? = null,
        tag: String = "SafeRun",
        fallback: T,
        block: () -> T
    ): T {
        return try {
            block()
        } catch (t: Throwable) {
            recordError(context, tag, t)
            fallback
        }
    }

    inline fun void(
        context: Context? = null,
        tag: String = "SafeVoid",
        block: () -> Unit
    ) {
        try {
            block()
        } catch (t: Throwable) {
            recordError(context, tag, t)
        }
    }
}

package com.tmteclas.app

import android.util.Log

object AudioBridgeGuard {
    @Volatile var isNativeReady: Boolean = false
    @Volatile var lastError: String? = null

    fun ensureLoaded(libName: String = "tmteclas_audio"): Boolean {
        if (isNativeReady) return true
        return try {
            System.loadLibrary(libName)
            isNativeReady = true
            lastError = null
            true
        } catch (t: Throwable) {
            isNativeReady = false
            val msg = "${t::class.simpleName}: ${t.message ?: "erro desconhecido"}"
            lastError = msg
            Log.e("TMTECLAS_PRE_MAIN", "Falha ao carregar lib nativa ($libName): $msg", t)
            false
        }
    }
}

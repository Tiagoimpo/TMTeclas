package com.tmteclas.app

object AudioBridgeGuard {
    @Volatile var isNativeReady: Boolean = false
    @Volatile var lastError: String? = null

    fun ensureLoaded(libName: String = "tmteclas_audio"): Boolean {
        if (isNativeReady) return true
        return try {
            try { System.loadLibrary(libName) } catch (t: Throwable) { android.util.Log.e("TMTECLAS_PRE_MAIN", "Falha ao carregar lib nativa", t) }
            isNativeReady = true
            lastError = null
            true
        } catch (t: Throwable) {
            isNativeReady = false
            lastError = "${t::class.simpleName}: ${t.message}"
            false
        }
    }
}

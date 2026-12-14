package com.tmteclas.app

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
            lastError = "${t::class.simpleName}: ${t.message}"
            false
        }
    }
}

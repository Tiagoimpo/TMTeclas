package com.tmtimbres.app

import android.util.Log

object NativeEngineBridge {
    private const val TAG = "TmTimbresBridge"
    private var libraryLoaded = false

    init {
        libraryLoaded = try {
            System.loadLibrary("tmtimbres")
            true
        } catch (e: UnsatisfiedLinkError) {
            Log.e(TAG, "Falha ao carregar biblioteca nativa tmtimbres", e)
            false
        }
    }

    fun isLibraryLoaded(): Boolean = libraryLoaded

    external fun nativeInit(): Boolean
    external fun nativeRelease()
    external fun nativeSetMasterVolume(volume: Float)
    external fun nativeGetMasterVolume(): Float
    external fun nativeIsRunning(): Boolean
}

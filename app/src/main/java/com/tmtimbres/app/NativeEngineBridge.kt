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
    external fun nativeNoteOn(midiNote: Int, velocity: Float, layer: Int = 0)
    external fun nativeNoteOff(midiNote: Int)
    external fun nativeSetPitchBend(semitones: Float)
    external fun nativeSetSustain(down: Boolean)
    external fun nativeSetReverbMix(mix: Float)
    external fun nativeSetEq(bassDb: Float, midDb: Float, trebleDb: Float)
    external fun nativeGetActiveVoiceCount(): Int
    external fun nativeLoadSoundFont(slotIndex: Int, path: String): Boolean
    external fun nativeSetPreset(bank: Int, preset: Int)
    external fun nativeIsSoundFontLoaded(): Boolean
}

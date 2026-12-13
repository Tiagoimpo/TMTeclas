package com.tmteclas.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

object AudioBridge {
    init {
        System.loadLibrary("tmteclas_audio")
    }

    external fun nativeStart(bufferFrames: Int): Boolean
    external fun nativeStop()
    external fun nativeNoteOn(channel: Int, note: Int, velocity: Int)
    external fun nativeNoteOff(channel: Int, note: Int)
    external fun nativeSetSustain(down: Boolean)
    external fun nativeAllNotesOff()
    external fun nativeSetLayerVolume(slot: Int, volume: Float)
    external fun nativeSetLayerMute(slot: Int, muted: Boolean)
    external fun nativeSetLayerRange(slot: Int, keyMin: Int, keyMax: Int)
    external fun nativeSetLayerTranspose(slot: Int, semitones: Int)
    external fun nativeSetLayerSoundPath(slot: Int, path: String)
    external fun nativeSetMasterVolume(volume: Float)
}

class MainActivity : ComponentActivity() {
    private var midiManager: MidiControllerManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val started = AudioBridge.nativeStart(128)

        var statusCallback: ((String) -> Unit)? = null
        var ccCallback: ((Int, Int) -> Unit)? = null

        midiManager = MidiControllerManager(
            context = this,
            onControllerStatusChange = { msg -> statusCallback?.invoke(msg) },
            onCcEvent = { cc, valInt -> ccCallback?.invoke(cc, valInt) }
        ).also { it.startScanning() }

        setContent {
            var midiStatus by remember { mutableStateOf("A aguardar Launchkey 61 MK4...") }
            var lastCcText by remember { mutableStateOf("CC: --") }
            var masterVolume by remember { mutableFloatStateOf(0.85f) }
            var selectedSlot by remember { mutableIntStateOf(0) }

            val layers = remember {
                mutableStateListOf<LayerUiState>().apply {
                    for (i in 0 until 8) {
                        add(
                            LayerUiState(
                                index = i,
                                label = "SLOT ${i + 1}",
                                volume = if (i == 0) 0.85f else 0.0f,
                                muted = false,
                                transpose = 0
                            )
                        )
                    }
                }
            }

            fun applyFaderOrKnobCc(cc: Int, value: Int) {
                val norm = (value.coerceIn(0, 127)) / 127f
                // Faders CC 41..48 controlam Slots 1..8; CC 49 controla Master
                if (cc in 41..48) {
                    val slotIdx = cc - 41
                    layers[slotIdx] = layers[slotIdx].copy(volume = norm, muted = false)
                    AudioBridge.nativeSetLayerVolume(slotIdx, norm)
                    AudioBridge.nativeSetLayerMute(slotIdx, false)
                } else if (cc == 49) {
                    masterVolume = norm
                    AudioBridge.nativeSetMasterVolume(norm)
                }
            }

            statusCallback = { midiStatus = it }
            ccCallback = { cc, valInt ->
                lastCcText = "CC $cc: $valInt"
                applyFaderOrKnobCc(cc, valInt)
            }

            TMTeclasStageScreen(
                engineStarted = started,
                midiStatus = midiStatus,
                lastCcText = lastCcText,
                masterVolume = masterVolume,
                selectedSlot = selectedSlot,
                layers = layers,
                onSelectSlot = { selectedSlot = it },
                onToggleMute = { idx ->
                    val nextMute = !layers[idx].muted
                    layers[idx] = layers[idx].copy(muted = nextMute)
                    AudioBridge.nativeSetLayerMute(idx, nextMute)
                },
                onChangeLayerVolume = { idx, vol ->
                    layers[idx] = layers[idx].copy(volume = vol, muted = false)
                    AudioBridge.nativeSetLayerVolume(idx, vol)
                    AudioBridge.nativeSetLayerMute(idx, false)
                },
                onChangeTranspose = { idx, semi ->
                    val clamped = semi.coerceIn(-24, 24)
                    layers[idx] = layers[idx].copy(transpose = clamped)
                    AudioBridge.nativeSetLayerTranspose(idx, clamped)
                },
                onChangeMasterVolume = { vol ->
                    masterVolume = vol
                    AudioBridge.nativeSetMasterVolume(vol)
                },
                onTriggerQuickPad = { note, vel ->
                    AudioBridge.nativeNoteOn(0, note, vel)
                },
                onReleaseQuickPad = { note ->
                    AudioBridge.nativeNoteOff(0, note)
                },
                onPanicAllNotesOff = {
                    AudioBridge.nativeAllNotesOff()
                }
            )
        }
    }

    override fun onDestroy() {
        midiManager?.stop()
        AudioBridge.nativeStop()
        super.onDestroy()
    }
}

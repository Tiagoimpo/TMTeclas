package com.tmteclas.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun GospelStageRackHost(
    onBackToStage: () -> Unit,
    onPanicMidi: () -> Unit = {}
) {
    var state by remember { mutableStateOf(StageRackUiState()) }

    GospelStageRack(
        state = state,
        onTapBpm = {
            val nextBpm = if (state.bpm >= 140) 100 else state.bpm + 4
            state = state.copy(bpm = nextBpm)
        },
        onPanic = {
            state = state.copy(
                pads = state.pads.map { it.copy(active = false) }
            )
            onPanicMidi()
        },
        onSelectSnapshot = { id ->
            val snap = state.snapshots.firstOrNull { it.id == id } ?: return@GospelStageRack
            state = state.copy(
                activeSnapshotId = id,
                bpm = snap.bpm,
                keyTranspose = snap.keyTranspose,
                pianoSoft = snap.pianoLevel
            )
        },
        onSaveSnapshot = {
            val updated = state.snapshots.map { snap ->
                if (snap.id == state.activeSnapshotId) {
                    snap.copy(
                        bpm = state.bpm,
                        keyTranspose = state.keyTranspose,
                        pianoLevel = state.pianoSoft
                    )
                } else {
                    snap
                }
            }
            state = state.copy(snapshots = updated)
        },
        onToggleRotary = {
            state = state.copy(rotaryFast = !state.rotaryFast)
        },
        onDrawbarChange = { idx, value ->
            val next = state.organDrawbars.toMutableList().apply {
                if (idx in indices) this[idx] = value.coerceIn(0f, 1f)
            }
            state = state.copy(organDrawbars = next)
        },
        onPianoEqChange = { value ->
            state = state.copy(pianoEq = value.coerceIn(0f, 1f))
        },
        onSynthLayerChange = { idx, value ->
            val next = state.synthLayers.toMutableList().apply {
                if (idx in indices) this[idx] = value.coerceIn(0f, 1f)
            }
            state = state.copy(synthLayers = next)
        },
        onTogglePad = { noteLabel ->
            val nextPads = state.pads.map { pad ->
                if (pad.noteLabel == noteLabel) pad.copy(active = !pad.active) else pad
            }
            state = state.copy(pads = nextPads)
        },
        onToggleArp = {
            state = state.copy(arpEnabled = !state.arpEnabled)
        }
    )
}

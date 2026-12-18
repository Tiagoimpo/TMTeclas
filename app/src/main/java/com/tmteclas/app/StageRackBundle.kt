package com.tmteclas.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// --- StageRackModels.kt ---
data class RackSnapshot(
    val id: String,
    val label: String,
    val programName: String,
    val bpm: Int = 120,
    val keyTranspose: Int = 0,
    val organLevel: Float = 0.7f,
    val pianoLevel: Float = 0.85f,
    val synthLevel: Float = 0.5f,
    val loopsLevel: Float = 0.4f
)

data class ContinuousPadItem(
    val noteLabel: String,
    val active: Boolean = false,
    val level: Float = 0.65f
)

data class StageRackUiState(
    val bpm: Int = 120,
    val keyTranspose: Int = 0,
    val midiConnected: Boolean = false,
    val cpuLoadPercent: Int = 18,
    val ramMb: Int = 220,
    val activeSnapshotId: String = "A",
    val snapshots: List<RackSnapshot> = listOf(
        RackSnapshot("A", "A", "Worship Atmosphere", 120, 0, 0.6f, 0.9f, 0.45f, 0.3f),
        RackSnapshot("B", "B", "Pad & Piano", 116, 0, 0.3f, 0.95f, 0.6f, 0.2f),
        RackSnapshot("C", "C", "Full Synth Lead", 128, 2, 0.8f, 0.75f, 0.9f, 0.5f),
        RackSnapshot("D", "D", "Intro Loops", 112, -1, 0.4f, 0.6f, 0.4f, 0.85f)
    ),
    val organDrawbars: List<Float> = listOf(0.8f, 0.7f, 0.9f, 0.5f, 0.4f, 0.6f),
    val rotaryFast: Boolean = false,
    val pianoEq: Float = 0.5f,
    val pianoSoft: Float = 0.3f,
    val pianoBoost: Float = 0.2f,
    val synthLayers: List<Float> = listOf(0.7f, 0.55f, 0.4f, 0.25f),
    val loopLevels: List<Float> = listOf(0.75f, 0.5f, 0.35f, 0.6f),
    val pads: List<ContinuousPadItem> = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")
        .map { ContinuousPadItem(it) },
    val arpEnabled: Boolean = false,
    val arpPattern: String = "UP 1/8"
)

// --- StageRackController.kt ---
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

// --- GospelStageRackUi.kt ---
private val RackBg = Color(0xFF0B0E14)
private val ModuleBg = Color(0xFF141923)
private val ModuleBorder = Color(0xFF273042)
private val AccentAmber = Color(0xFFF59E0B)
private val AccentCyan = Color(0xFF38BDF8)
private val AccentGreen = Color(0xFF22C55E)
private val TextMuted = Color(0xFF94A3B8)

@Composable
fun GospelStageRack(
    state: StageRackUiState,
    onTapBpm: () -> Unit,
    onPanic: () -> Unit,
    onSelectSnapshot: (String) -> Unit,
    onSaveSnapshot: () -> Unit,
    onToggleRotary: () -> Unit,
    onDrawbarChange: (Int, Float) -> Unit,
    onPianoEqChange: (Float) -> Unit,
    onSynthLayerChange: (Int, Float) -> Unit,
    onTogglePad: (String) -> Unit,
    onToggleArp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RackBg)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TopTransportBar(
            state = state,
            onTapBpm = onTapBpm,
            onPanic = onPanic
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RackModuleColumn(
                title = "ORGAN",
                accent = AccentAmber,
                badge = if (state.rotaryFast) "ROTARY FAST" else "ROTARY SLOW",
                onBadgeClick = onToggleRotary,
                modifier = Modifier.width(170.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    state.organDrawbars.forEachIndexed { idx, value ->
                        VerticalFaderBar(
                            value = value,
                            accent = AccentAmber,
                            onValueChange = { onDrawbarChange(idx, it) }
                        )
                    }
                }
            }

            RackModuleColumn(
                title = "PIANO",
                accent = AccentCyan,
                badge = "EQ ${(state.pianoEq * 100).toInt()}%",
                onBadgeClick = { onPianoEqChange(((state.pianoEq + 0.15f) % 1f).coerceIn(0.1f, 1f)) },
                modifier = Modifier.width(135.dp)
            ) {
                VerticalFaderBar(
                    value = state.pianoSoft,
                    accent = AccentCyan,
                    onValueChange = { onPianoEqChange(it) }
                )
            }

            ProgramSnapshotsColumn(
                state = state,
                onSelectSnapshot = onSelectSnapshot,
                onSaveSnapshot = onSaveSnapshot,
                modifier = Modifier.width(195.dp)
            )

            RackModuleColumn(
                title = "SYNTH",
                accent = AccentGreen,
                badge = "4 LAYERS",
                onBadgeClick = {},
                modifier = Modifier.width(175.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    state.synthLayers.forEachIndexed { idx, value ->
                        VerticalFaderBar(
                            value = value,
                            accent = AccentGreen,
                            onValueChange = { onSynthLayerChange(idx, it) }
                        )
                    }
                }
            }

            RackModuleColumn(
                title = "LOOPS",
                accent = Color(0xFFA855F7),
                badge = "STAGE",
                onBadgeClick = {},
                modifier = Modifier.width(155.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.loopLevels.forEachIndexed { idx, lvl ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF1E2636))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "LOOP ${idx + 1} · ${(lvl * 100).toInt()}%",
                                color = Color.White,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        ContinuousPadsStrip(
            pads = state.pads,
            arpEnabled = state.arpEnabled,
            arpPattern = state.arpPattern,
            onTogglePad = onTogglePad,
            onToggleArp = onToggleArp
        )
    }
}

@Composable
private fun TopTransportBar(
    state: StageRackUiState,
    onTapBpm: () -> Unit,
    onPanic: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ModuleBg)
            .border(1.dp, ModuleBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("TM TECLAS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        ChipButton("TAP ${state.bpm} BPM", AccentAmber, onTapBpm)
        ChipButton("KEY ${if (state.keyTranspose >= 0) "+${state.keyTranspose}" else state.keyTranspose}", AccentCyan) {}
        Spacer(Modifier.weight(1f))
        Text(
            text = "CPU ${state.cpuLoadPercent}% · RAM ${state.ramMb}MB · ${if (state.midiConnected) "MIDI OK" else "MIDI --"}",
            color = TextMuted,
            fontSize = 11.sp,
            maxLines = 1
        )
        ChipButton("PANIC", Color(0xFFEF4444), onPanic)
    }
}

@Composable
private fun ProgramSnapshotsColumn(
    state: StageRackUiState,
    onSelectSnapshot: (String) -> Unit,
    onSaveSnapshot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.snapshots.firstOrNull { it.id == state.activeSnapshotId } ?: state.snapshots.first()
    RackModuleColumn(
        title = "PROGRAM",
        accent = AccentAmber,
        badge = "SAVE",
        onBadgeClick = onSaveSnapshot,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0F172A))
                    .padding(8.dp)
            ) {
                Text(
                    text = active.programName,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.snapshots.forEach { snap ->
                    val selected = snap.id == state.activeSnapshotId
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) AccentAmber else Color(0xFF1E2636))
                            .clickable { onSelectSnapshot(snap.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = snap.label,
                            color = if (selected) Color.Black else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinuousPadsStrip(
    pads: List<ContinuousPadItem>,
    arpEnabled: Boolean,
    arpPattern: String,
    onTogglePad: (String) -> Unit,
    onToggleArp: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ModuleBg)
            .border(1.dp, ModuleBorder, RoundedCornerShape(8.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("CONTINUOUS PADS", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            ChipButton(
                label = if (arpEnabled) "ARP ON ($arpPattern)" else "ARP OFF",
                accent = if (arpEnabled) AccentGreen else TextMuted,
                onClick = onToggleArp
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            pads.forEach { pad ->
                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (pad.active) AccentCyan else Color(0xFF1E2636))
                        .clickable { onTogglePad(pad.noteLabel) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pad.noteLabel,
                        color = if (pad.active) Color.Black else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RackModuleColumn(
    title: String,
    accent: Color,
    badge: String,
    onBadgeClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(ModuleBg)
            .border(1.dp, ModuleBorder, RoundedCornerShape(8.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .clickable(onClick = onBadgeClick)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(badge, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun VerticalFaderBar(
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    val clamped = value.coerceIn(0f, 1f)
    Column(
        modifier = Modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(18.dp)
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0A0D12)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(clamped)
                    .background(accent)
            )
        }
        Slider(
            value = clamped,
            onValueChange = onValueChange,
            modifier = Modifier.size(width = 36.dp, height = 24.dp)
        )
    }
}

@Composable
private fun ChipButton(
    label: String,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(label, color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

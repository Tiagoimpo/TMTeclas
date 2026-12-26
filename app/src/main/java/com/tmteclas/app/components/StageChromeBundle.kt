package com.tmteclas.app

import kotlin.math.roundToInt
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext

// --- ChannelFaderStrip.kt ---
data class MixerChannelUiState(
    val index: Int,
    val label: String,
    val toneName: String,
    val volume: Float, // 0f..1f
    val enabled: Boolean = true,
    val isMaster: Boolean = false
)

@Composable
fun ChannelFaderStrip(
    channels: List<MixerChannelUiState>,
    activeChannelIndex: Int,
    accentColor: Color = Color(0xFF22D3EE),
    onSelectChannel: (Int) -> Unit,
    onVolumeChange: (index: Int, newVolume: Float) -> Unit,
    onToggleEnabled: (index: Int) -> Unit,
    onOpenToneGallery: (index: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(channels, key = { _, ch -> "${if (ch.isMaster) "M" else "C"}_${ch.index}" }) { _, ch ->
            AlignedChannelFaderCard(
                state = ch,
                isSelected = ch.index == activeChannelIndex && !ch.isMaster,
                accentColor = accentColor,
                onSelect = { onSelectChannel(ch.index) },
                onVolumeChange = { v -> onVolumeChange(ch.index, v) },
                onToggleEnabled = { onToggleEnabled(ch.index) },
                onOpenToneGallery = { onOpenToneGallery(ch.index) },
                modifier = Modifier.width(if (ch.isMaster) 92.dp else 88.dp)
            )
        }
    }
}

@Composable
private fun AlignedChannelFaderCard(
    state: MixerChannelUiState,
    isSelected: Boolean,
    accentColor: Color,
    onSelect: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleEnabled: () -> Unit,
    onOpenToneGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    var trackHeightPx by remember { mutableIntStateOf(1) }
    var lastVolume by remember(state.index, state.isMaster) { mutableFloatStateOf(state.volume) }
    var moveDirection by remember { mutableIntStateOf(0) } // 1 = subindo, -1 = descendo, 0 = parado
    var deltaPercent by remember { mutableIntStateOf(0) }
    var movePulse by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.volume) {
        val diff = state.volume - lastVolume
        if (kotlin.math.abs(diff) >= 0.008f) {
            moveDirection = if (diff > 0f) 1 else -1
            deltaPercent = roundToIntSafe(diff * 100f)
            movePulse++
            lastVolume = state.volume
        }
    }

    LaunchedEffect(movePulse) {
        if (movePulse > 0L) {
            delay(750L)
            moveDirection = 0
        }
    }

    val animatedFill by animateFloatAsState(
        targetValue = state.volume.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 90),
        label = "faderFill"
    )

    val cardBorderColor by animateColorAsState(
        targetValue = when {
            moveDirection == 1 -> Color(0xFF22C55E)
            moveDirection == -1 -> Color(0xFFF59E0B)
            state.isMaster -> accentColor
            isSelected -> accentColor.copy(alpha = 0.85f)
            else -> Color(0xFF1E293B)
        },
        label = "cardBorder"
    )

    val activeBarColor = when {
        state.isMaster -> accentColor
        moveDirection == -1 -> Color(0xFFF59E0B)
        else -> Color(0xFF22C55E)
    }

    val shape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .background(Color(0xFF0A1018))
            .border(if (isSelected || state.isMaster || moveDirection != 0) 1.5.dp else 1.dp, cardBorderColor, shape)
            .clickable(onClick = onSelect)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (state.isMaster) "MASTER" else "CH ${state.index + 1}",
            color = if (state.isMaster) accentColor else Color(0xFFE2E8F0),
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )

        Spacer(Modifier.height(4.dp))

        // Nome do timbre logo acima do fader -> abre a galeria de timbres ao tocar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF131D2B))
                .border(0.5.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                .clickable(onClick = onOpenToneGallery)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (state.isMaster) "SAÍDA" else state.toneName,
                color = Color(0xFFF8FAFC),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(4.dp))

        // Indicador ao vivo de subindo / descendo / percentual
        val statusText = when (moveDirection) {
            1 -> "▲ +${deltaPercent.coerceAtLeast(1)}%"
            -1 -> "▼ ${deltaPercent.coerceAtMost(-1)}%"
            else -> "${(state.volume * 100f).toInt()}%"
        }
        val statusColor = when (moveDirection) {
            1 -> Color(0xFF4ADE80)
            -1 -> Color(0xFFFBBF24)
            else -> Color(0xFF94A3B8)
        }
        Text(
            text = statusText,
            color = statusColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )

        Spacer(Modifier.height(6.dp))

        if (state.isMaster) {
            ConsoleKnob(
                label = "MASTER",
                value = state.volume,
                onValueChange = onVolumeChange,
                accentColor = accentColor,
                size = 54.dp,
                valueText = "${(state.volume * 100f).toInt()}%"
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onSizeChanged { trackHeightPx = it.height.coerceAtLeast(1) }
                    .pointerInput(state.index, state.isMaster) {
                        detectVerticalDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaNorm = -dragAmount / trackHeightPx.toFloat()
                            onVolumeChange((state.volume + deltaNorm).coerceIn(0f, 1f))
                        }
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF172232))
                )
    
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .fillMaxHeight(animatedFill)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(activeBarColor.copy(alpha = 0.55f), activeBarColor)
                            )
                        )
                )
    
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .height(10.dp)
                        .align(Alignment.BottomCenter)
                        .offset(y = -((trackHeightPx * animatedFill).toInt() / 2).dp.coerceAtLeast(0.dp))
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, activeBarColor, RoundedCornerShape(5.dp))
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        if (state.isMaster) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (state.volume > 0.02f) Color(0xFF22C55E) else Color(0xFFEF4444))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (state.enabled) Color(0xFF14532D) else Color(0xFF1E293B))
                    .clickable(onClick = onToggleEnabled)
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (state.enabled) "ON" else "OFF",
                    color = if (state.enabled) Color(0xFF86EFAC) else Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun roundToIntSafe(v: Float): Int = (v + if (v >= 0f) 0.5f else -0.5f).toInt()

// --- KeyboardPadUi.kt ---
private data class PianoKeySpec(
    val midiNote: Int,
    val label: String,
    val isBlack: Boolean,
    val whiteIndexBefore: Int
)

private fun buildOctaveSpecs(startMidi: Int): List<PianoKeySpec> {
    val noteNames = listOf(
        "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"
    )
    val specs = mutableListOf<PianoKeySpec>()
    var whiteCount = 0
    for (i in 0 until 12) {
        val midi = (startMidi + i).coerceIn(0, 127)
        val name = noteNames[midi % 12]
        val octave = (midi / 12) - 1
        val isBlack = name.contains("#")
        if (!isBlack) {
            specs.add(
                PianoKeySpec(
                    midiNote = midi,
                    label = "$name$octave",
                    isBlack = false,
                    whiteIndexBefore = whiteCount
                )
            )
            whiteCount++
        } else {
            specs.add(
                PianoKeySpec(
                    midiNote = midi,
                    label = "$name$octave",
                    isBlack = true,
                    whiteIndexBefore = whiteCount
                )
            )
        }
    }
    return specs
}

@Composable
fun KeyboardPadUi(
    modifier: Modifier = Modifier,
    defaultOctaveStart: Int = 60,
    defaultVelocity: Int = 100,
    onNoteOn: (note: Int, velocity: Int) -> Unit,
    onNoteOff: (note: Int) -> Unit
) {
    var baseNote by remember { mutableIntStateOf(defaultOctaveStart.coerceIn(12, 96)) }
    var activeNote by remember { mutableStateOf<Int?>(null) }

    val keys = remember(baseNote) { buildOctaveSpecs(baseNote) }
    val whiteKeys = remember(keys) { keys.filter { !it.isBlack } }
    val blackKeys = remember(keys) { keys.filter { it.isBlack } }

    val whiteKeyWidth = 54.dp
    val blackKeyWidth = 34.dp
    val keyboardHeight = 175.dp

    fun releaseCurrentNote() {
        val current = activeNote ?: return
        activeNote = null
        onNoteOff(current)
    }

    fun pressNote(midiNote: Int) {
        if (activeNote != null && activeNote != midiNote) {
            onNoteOff(activeNote!!)
        }
        activeNote = midiNote
        onNoteOn(midiNote, defaultVelocity)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF101216), RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFF262B34), RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TECLADO • MIDI ${baseNote}..${(baseNote + 11).coerceAtMost(127)}",
                color = Color(0xFFE6EAF0),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = Color(0xFF1C212B),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            releaseCurrentNote()
                            baseNote = (baseNote - 12).coerceAtLeast(12)
                        }
                ) {
                    Text(
                        text = "-1 OIT",
                        color = Color(0xFFCFD6E2),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    color = Color(0xFF1C212B),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            releaseCurrentNote()
                            baseNote = (baseNote + 12).coerceAtMost(96)
                        }
                ) {
                    Text(
                        text = "+1 OIT",
                        color = Color(0xFFCFD6E2),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyboardHeight)
                .horizontalScroll(rememberScrollState())
        ) {
            Row(modifier = Modifier.fillMaxHeight()) {
                whiteKeys.forEach { key ->
                    val isPressed = activeNote == key.midiNote
                    Box(
                        modifier = Modifier
                            .width(whiteKeyWidth)
                            .fillMaxHeight()
                            .padding(horizontal = 1.dp)
                            .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                            .background(if (isPressed) Color(0xFF7CC4FA) else Color(0xFFF4F6F9))
                            .border(
                                width = 1.dp,
                                color = Color(0xFF1A1D24),
                                shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
                            )
                            .clickable {
                                if (isPressed) {
                                    releaseCurrentNote()
                                } else {
                                    pressNote(key.midiNote)
                                }
                            },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = key.label,
                            color = Color(0xFF15181E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
            }

            blackKeys.forEach { key ->
                val isPressed = activeNote == key.midiNote
                val leftOffset = (whiteKeyWidth * key.whiteIndexBefore) - (blackKeyWidth / 2)
                Box(
                    modifier = Modifier
                        .offset(x = leftOffset)
                        .width(blackKeyWidth)
                        .height(keyboardHeight * 0.62f)
                        .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                        .background(if (isPressed) Color(0xFF3B82F6) else Color(0xFF1B1F27))
                        .border(
                            width = 1.dp,
                            color = Color(0xFF0A0C0F),
                            shape = RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
                        )
                        .clickable {
                            if (isPressed) {
                                releaseCurrentNote()
                            } else {
                                pressNote(key.midiNote)
                            }
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = key.label,
                        color = Color(0xFFE5E7EB),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }
        }
    }
}

// --- StageViewportFrame.kt ---
/**
 * Moldura mestra do TM Teclas: centraliza e encaixa todas as zonas do palco
 * dentro da área útil real do celular (retrato ou paisagem), respeitando notch
 * e barras do sistema sem estourar para cima nem para baixo.
 */
@Composable
fun StageViewportFrame(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = 960.dp,
    topBar: @Composable () -> Unit,
    channelsStrip: @Composable (Modifier) -> Unit,
    modeToolbar: @Composable () -> Unit,
    performanceArea: @Composable (Modifier) -> Unit,
    overlays: @Composable BoxScope.() -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF05080D))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val isLandscape = maxWidth > maxHeight
            val stripHeight = if (isLandscape) 128.dp else (maxHeight * 0.27f).coerceIn(148.dp, 230.dp)
            val sectionGap = if (isLandscape) 6.dp else 8.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF080D14))
                    .border(1.dp, Color(0xFF162030), RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(sectionGap),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    topBar()
                }

                channelsStrip(
                    Modifier
                        .fillMaxWidth()
                        .height(stripHeight)
                )

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    modeToolbar()
                }

                performanceArea(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                )
            }
        }

        overlays()
    }
}

// --- StageSuitePanel.kt ---
@Composable
fun StageSuitePanel(
    state: StageSuiteState,
    onStateChange: (StageSuiteState) -> Unit,
    onPanicTrigger: (fadeMs: Int) -> Unit,
    onApplyTranspose: (semitones: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context: Context = LocalContext.current
    var tapHistory by remember { mutableStateOf<List<Long>>(emptyList()) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        tonalElevation = 2.dp,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Linha 1: Acorde/Tom em destaque + Transposicao + Panico
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ACORDE / TOM: ${state.chordDisplay} (${state.songKey})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Transp: ${if (state.transposeSemitones >= 0) "+${state.transposeSemitones}" else "${state.transposeSemitones}"} st | ${state.audioDiagnostics.estimatedLatencyMs} ms",
                        fontSize = 12.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            val next = (state.transposeSemitones - 1).coerceIn(-12, 12)
                            onApplyTranspose(next)
                            val updated = state.copy(transposeSemitones = next)
                            StageFeaturesStore.saveState(context, updated)
                            onStateChange(updated)
                        }
                    ) { Text("-1") }

                    OutlinedButton(
                        onClick = {
                            val next = (state.transposeSemitones + 1).coerceIn(-12, 12)
                            onApplyTranspose(next)
                            val updated = state.copy(transposeSemitones = next)
                            StageFeaturesStore.saveState(context, updated)
                            onStateChange(updated)
                        }
                    ) { Text("+1") }

                    Button(modifier = Modifier.expandOnPress(), onClick = { onPanicTrigger(state.panicFadeMs) }
                    ) { Text("PANICO") }
                }
            }

            // Linha 2: Cenas / Setlist com 1 toque
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.scenes, key = { it.id }) { scene ->
                    val selected = scene.id == state.activeSceneId
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onApplyTranspose(scene.transposeSemitones)
                            val updated = state.copy(
                                activeSceneId = scene.id,
                                songKey = scene.songKey,
                                transposeSemitones = scene.transposeSemitones,
                                bpm = scene.bpm
                            )
                            StageFeaturesStore.saveState(context, updated)
                            onStateChange(updated)
                        },
                        label = { Text("${scene.name} (${scene.bpm})") }
                    )
                }
            }

            // Linha 3: BPM + Tap Tempo + Metronomo + Iluminacao
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val (newBpm, taps) = StageFeaturesStore.computeTapBpm(
                            previousTaps = tapHistory,
                            nowMs = System.currentTimeMillis(),
                            currentBpm = state.bpm
                        )
                        tapHistory = taps
                        val updated = state.copy(bpm = newBpm)
                        StageFeaturesStore.saveState(context, updated)
                        onStateChange(updated)
                    }
                ) { Text("TAP ${state.bpm}") }

                FilterChip(
                    selected = state.metronomeEnabled,
                    onClick = {
                        val updated = state.copy(metronomeEnabled = !state.metronomeEnabled)
                        StageFeaturesStore.saveState(context, updated)
                        onStateChange(updated)
                    },
                    label = { Text("CLICK") }
                )

                OutlinedButton(
                    onClick = {
                        val profiles = LightingProfile.entries
                        val nextIdx = (profiles.indexOf(state.lightingProfile) + 1) % profiles.size
                        val updated = state.copy(lightingProfile = profiles[nextIdx])
                        StageFeaturesStore.saveState(context, updated)
                        onStateChange(updated)
                    }
                ) { Text(state.lightingProfile.label) }
            }

            // Linha 4: Gravacao rapida WAV + Backup JSON
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (!state.isRecordingIdea) {
                            val targetFile = StageFeaturesStore.createRecordingTargetFile(context)
                            val updated = state.copy(
                                isRecordingIdea = true,
                                lastRecordingPath = targetFile.absolutePath
                            )
                            StageFeaturesStore.saveState(context, updated)
                            onStateChange(updated)
                            Toast.makeText(context, "REC iniciado: ${targetFile.name}", Toast.LENGTH_SHORT).show()
                        } else {
                            val updated = state.copy(isRecordingIdea = false)
                            StageFeaturesStore.saveState(context, updated)
                            onStateChange(updated)
                            Toast.makeText(context, "REC salvo", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) { Text(if (state.isRecordingIdea) "PARAR REC" else "REC IDEIA") }

                OutlinedButton(
                    onClick = {
                        val backup = StageFeaturesStore.exportBackupFile(context, state)
                        Toast.makeText(context, "Backup: ${backup.name}", Toast.LENGTH_SHORT).show()
                    }
                ) { Text("BACKUP") }
            }
        }
    }
}

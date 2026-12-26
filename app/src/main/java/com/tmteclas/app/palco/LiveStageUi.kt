package com.tmteclas.app

import android.content.Context
import android.content.res.Configuration
import android.media.AudioManager
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.os.Build
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tmteclas.app.stage.StageThemeType
import com.tmteclas.app.stage.StageThemes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object OledPalette {
    val Background = Color(0xFF06090D)
    val SurfaceCard = Color(0xFF0F151E)
    val SurfaceActive = Color(0xFF162334)
    val AccentCyan = Color(0xFF22D3EE)
    val AccentGreen = Color(0xFF22C55E)
    val AccentRed = Color(0xFFEF4444)
    val AccentAmber = Color(0xFFF59E0B)
    val AccentPurple = Color(0xFFA855F7)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val BorderSubtle = Color(0xFF1E293B)
}

data class LayerUiState(
    val index: Int,
    val title: String,
    val soundName: String,
    val soundPath: String,
    val isEnabled: Boolean,
    val volume: Float,
    val pan: Float,
    val transposeSemitones: Int,
    val presetIndex: Int = 0,
    val midiChannel: Int = index + 1,
    val soundError: Boolean = false
)

private enum class ConfigSection(val label: String) {
    TIMBRES("PASTA TIMBRES"),
    MIDI_AUDIO("PASTA MIDI & ÁUDIO")
}

private enum class MenuBarPosition(val label: String) {
    TOP("Em cima"),
    BOTTOM("Embaixo"),
    LEFT("Esquerda"),
    RIGHT("Direita")
}

private enum class KeyFormat(val label: String) {
    CLASSIC("CLÁSSICO"),
    ROUNDED("ARREDONDADO"),
    STAGE_LED("LED PALCO")
}

data class ChannelFxState(
    val pan: Float = 0.5f,
    val cutoff: Float = 0.85f,
    val reverb: Float = 0.25f,
    val delay: Float = 0.10f,
    val chorus: Float = 0.15f,
    val eqLow: Float = 0.5f,
    val eqMid: Float = 0.5f,
    val eqHigh: Float = 0.55f
)

@Composable
fun ConsoleKnob(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color = OledPalette.AccentCyan,
    size: Dp = 44.dp,
    valueText: String? = null
) {
    val channelCustomTimbres = remember { androidx.compose.runtime.mutableStateMapOf<Int, String>() }
    val hiddenChannelIndices = remember { androidx.compose.runtime.mutableStateListOf<Int>() }
    var showRestoreBar by remember { androidx.compose.runtime.mutableStateOf(false) }

    val hiddenStripChannels = remember { androidx.compose.runtime.mutableStateListOf<Int>() }
    var extraStripChannels by remember { androidx.compose.runtime.mutableStateOf(0) }
    var activeTimbreChannel by remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }

    val clamped = value.coerceIn(0f, 1f)
    val latestValue by androidx.compose.runtime.rememberUpdatedState(clamped)
    val latestOnValueChange by androidx.compose.runtime.rememberUpdatedState(onValueChange)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dragAmount ->
                        val delta = -dragAmount / 180f
                        latestOnValueChange((latestValue + delta).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = size.toPx() * 0.11f
                val pad = strokeWidth * 0.9f
                val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
                val topLeft = Offset(pad, pad)

                drawArc(
                    color = Color(0xFF1F2937),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                drawArc(
                    color = accentColor,
                    startAngle = 135f,
                    sweepAngle = 270f * clamped,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                val radius = (this.size.minDimension / 2f) - strokeWidth * 1.45f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF334155), Color(0xFF0F172A)),
                        center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                        radius = radius * 1.4f
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = Color(0xFF475569),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.2f)
                )

                val angleDeg = 135f + 270f * clamped
                val angleRad = angleDeg * (PI / 180.0)
                val innerR = radius * 0.25f
                val outerR = radius * 0.85f
                val start = Offset(
                    center.x + (cos(angleRad) * innerR).toFloat(),
                    center.y + (sin(angleRad) * innerR).toFloat()
                )
                val end = Offset(
                    center.x + (cos(angleRad) * outerR).toFloat(),
                    center.y + (sin(angleRad) * outerR).toFloat()
                )
                drawLine(
                    color = accentColor,
                    start = start,
                    end = end,
                    strokeWidth = (strokeWidth * 0.72f).coerceAtLeast(2.2f),
                    cap = StrokeCap.Round
                )
            }
        }
        Text(
            text = label,
            color = OledPalette.TextSecondary,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        if (valueText != null) {
            Text(
                text = valueText,
                color = accentColor,
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VerticalConsoleFader(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = value.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .width(34.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    val h = size.height.coerceAtLeast(1).toFloat()
                    val delta = -dragAmount / h
                    onValueChange((clamped + delta).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val trackW = 6.dp.toPx()
            val trackX = (w - trackW) / 2f
            val padY = 8.dp.toPx()
            val usableH = (h - padY * 2f).coerceAtLeast(1f)

            for (i in 0..4) {
                val y = padY + (usableH * i / 4f)
                drawLine(
                    color = Color(0xFF334155),
                    start = Offset(2.dp.toPx(), y),
                    end = Offset(trackX - 4.dp.toPx(), y),
                    strokeWidth = 1.2f
                )
                drawLine(
                    color = Color(0xFF334155),
                    start = Offset(trackX + trackW + 4.dp.toPx(), y),
                    end = Offset(w - 2.dp.toPx(), y),
                    strokeWidth = 1.2f
                )
            }

            drawRoundRect(
                color = Color(0xFF090D14),
                topLeft = Offset(trackX, padY),
                size = Size(trackW, usableH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )

            val fillH = usableH * clamped
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(trackX, padY + (usableH - fillH)),
                size = Size(trackW, fillH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )

            val knobH = 14.dp.toPx()
            val knobW = 28.dp.toPx()
            val knobY = (padY + (usableH - fillH) - knobH / 2f).coerceIn(0f, h - knobH)
            val knobX = (w - knobW) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFE2E8F0), Color(0xFF64748B), Color(0xFFCBD5E1))
                ),
                topLeft = Offset(knobX, knobY),
                size = Size(knobW, knobH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawLine(
                color = accentColor,
                start = Offset(knobX + 3.dp.toPx(), knobY + knobH / 2f),
                end = Offset(knobX + knobW - 3.dp.toPx(), knobY + knobH / 2f),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}

@Composable
private fun CustomizablePianoKeyboard(
    onNoteOn: (Int, Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    height: Dp,
    startNote: Int,
    whiteKeyCount: Int,
    keyFormat: KeyFormat,
    accentColor: Color = OledPalette.AccentCyan,
    showLabels: Boolean = true,
    modifier: Modifier = Modifier
) {
    val whiteOffsets = listOf(0, 2, 4, 5, 7, 9, 11)
    val blackAfter = setOf(0, 1, 3, 4, 5)
    val noteLabels = listOf("C", "D", "E", "F", "G", "A", "B")

    val whiteShape = when (keyFormat) {
        KeyFormat.CLASSIC -> RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)
        KeyFormat.ROUNDED -> RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp)
        KeyFormat.STAGE_LED -> RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
    }
    val blackShape = when (keyFormat) {
        KeyFormat.CLASSIC -> RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp)
        KeyFormat.ROUNDED -> RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
        KeyFormat.STAGE_LED -> RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF040609))
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(3.dp)
    ) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (i in 0 until whiteKeyCount) {
                val octave = i / 7
                val degree = i % 7
                val midiNote = startNote + octave * 12 + whiteOffsets[degree]
                var pressed by remember { mutableStateOf(false) }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(whiteShape)
                        .background(
                            if (pressed) accentColor.copy(alpha = 0.55f)
                            else Color(0xFFF1F5F9)
                        )
                        .pointerInput(midiNote) {
                            awaitPointerEventScope {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    when (ev.type) {
                                        PointerEventType.Press -> {
                                            pressed = true
                                            onNoteOn(midiNote, 112)
                                        }
                                        PointerEventType.Release,
                                        PointerEventType.Exit -> {
                                            if (pressed) {
                                                pressed = false
                                                onNoteOff(midiNote)
                                            }
                                        }
                                        else -> if (ev.changes.none { it.pressed } && pressed) {
                                            pressed = false
                                            onNoteOff(midiNote)
                                        }
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        if (keyFormat == KeyFormat.STAGE_LED && pressed) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(accentColor)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        if (showLabels && (degree == 0 || whiteKeyCount <= 10)) {
                            Text(
                                text = "${noteLabels[degree]}${octave + 3}",
                                color = Color(0xFF334155),
                                fontSize = if (whiteKeyCount <= 10) 10.sp else 8.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.58f)) {
            for (i in 0 until whiteKeyCount) {
                val octave = i / 7
                val degree = i % 7
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopEnd) {
                    if (degree in blackAfter && i < whiteKeyCount - 1) {
                        val midiNote = startNote + octave * 12 + whiteOffsets[degree] + 1
                        var pressed by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.58f)
                                .fillMaxHeight()
                                .clip(blackShape)
                                .background(
                                    if (pressed) accentColor
                                    else Color(0xFF0F172A)
                                )
                                .border(
                                    1.dp,
                                    if (keyFormat == KeyFormat.STAGE_LED) accentColor.copy(alpha = 0.65f) else Color(0xFF334155),
                                    blackShape
                                )
                                .pointerInput(midiNote) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            when (ev.type) {
                                                PointerEventType.Press -> {
                                                    pressed = true
                                                    onNoteOn(midiNote, 114)
                                                }
                                                PointerEventType.Release,
                                                PointerEventType.Exit -> {
                                                    if (pressed) {
                                                        pressed = false
                                                        onNoteOff(midiNote)
                                                    }
                                                }
                                                else -> if (ev.changes.none { it.pressed } && pressed) {
                                                    pressed = false
                                                    onNoteOff(midiNote)
                                                }
                                            }
                                        }
                                    }
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondIndependentKeyboardModal(
    toneLibrary: List<ImportedToneItem>,
    independentToneName: String,
    independentTonePath: String,
    independentVolume: Float,
    independentOctave: Int,
    onSelectIndependentTone: (ImportedToneItem) -> Unit,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOctaveChange: (Int) -> Unit,
    onTriggerIndependentNote: (Int, Int, String) -> Unit,
    onReleaseIndependentNote: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedToneName by remember(independentToneName) { mutableStateOf(independentToneName) }
    var selectedTonePath by remember(independentTonePath) { mutableStateOf(independentTonePath) }
    var selectedToneFormat by remember {
        mutableStateOf(toneLibrary.firstOrNull()?.format ?: "INT")
    }
    var showTonePicker by remember { mutableStateOf(false) }

    var vol by remember(independentVolume) { mutableFloatStateOf(independentVolume) }
    var pan by remember { mutableFloatStateOf(0.50f) }
    var cutoff by remember { mutableFloatStateOf(0.80f) }
    var reverb by remember { mutableFloatStateOf(0.35f) }
    var delay by remember { mutableFloatStateOf(0.20f) }
    var chorus by remember { mutableFloatStateOf(0.18f) }

    var whiteKeyCount by remember { mutableIntStateOf(14) }
    var octaveShift by remember(independentOctave) { mutableIntStateOf(independentOctave) }
    val keyboardConfiguration = LocalConfiguration.current
    val isPortrait = keyboardConfiguration.orientation == Configuration.ORIENTATION_PORTRAIT
    val portraitKeyboardHeightDp = (keyboardConfiguration.screenHeightDp * 0.38f)
        .roundToInt().coerceIn(240, 360)
    var keyHeightDp by remember { mutableIntStateOf(148) }
    var keyFormat by remember { mutableStateOf(KeyFormat.STAGE_LED) }

    val startNote = (48 + octaveShift * 12).coerceIn(24, 84)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF070B14),
                            Color(0xFF141029),
                            Color(0xFF061622),
                            Color(0xFF05070C)
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFA855F7).copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.25f),
                        radius = size.minDimension * 0.65f
                    ),
                    radius = size.minDimension * 0.65f,
                    center = Offset(size.width * 0.22f, size.height * 0.25f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF22D3EE).copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.80f, size.height * 0.30f),
                        radius = size.minDimension * 0.60f
                    ),
                    radius = size.minDimension * 0.60f,
                    center = Offset(size.width * 0.80f, size.height * 0.30f)
                )
                val baseLineY = size.height * 0.42f
                val stepX = size.width / 28f
                for (i in 0..28) {
                    val amp = (20f + ((i * 19) % 45)).dp.toPx()
                    drawLine(
                        color = Color(0xFF22D3EE).copy(alpha = 0.14f),
                        start = Offset(i * stepX, baseLineY - amp),
                        end = Offset(i * stepX, baseLineY + amp),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0E1522).copy(alpha = 0.90f))
                        .border(1.dp, OledPalette.AccentPurple.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(OledPalette.AccentGreen.copy(alpha = 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "INDEPENDENTE (SEM MIDI)",
                                    maxLines = 1,
                                    softWrap = false,
                                    color = OledPalette.AccentGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp
                                )
                            }
                        }
                        Text(
                            text = "Timbre ativo: $selectedToneName [$selectedToneFormat]",
                            color = OledPalette.TextPrimary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(modifier = Modifier.expandOnPress(), onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar Segundo Teclado",
                            tint = OledPalette.TextPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(OledPalette.SurfaceActive)
                            .border(1.dp, OledPalette.AccentPurple, RoundedCornerShape(8.dp))
                            .clickable { showTonePicker = !showTonePicker }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (showTonePicker) "Fechar Timbres" else "Escolher Timbre (${toneLibrary.size})",
                            color = OledPalette.AccentPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(OledPalette.AccentCyan)
                            .clickable { onImportSingleFile() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Importar Arquivo", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(OledPalette.AccentGreen)
                            .clickable { onImportFolder() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("Importar Pasta", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }

                    KeyFormat.entries.forEach { fmt ->
                        val active = keyFormat == fmt
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) OledPalette.AccentPurple else OledPalette.SurfaceCard)
                                .border(1.dp, if (active) OledPalette.AccentPurple else OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
                                .clickable { keyFormat = fmt }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = fmt.label,
                                color = if (active) Color.White else OledPalette.TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                    }
                }

                if (showTonePicker) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1420).copy(alpha = 0.95f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(128.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(OledPalette.SurfaceActive)
                                        .clickable {
                                            selectedToneName = "Synth Lead Independente"
                                            selectedToneFormat = "INT"
                                            showTonePicker = false
                                        }
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Synth Lead Independente", color = OledPalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("USAR", color = OledPalette.AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            items(toneLibrary, key = { it.internalPath }) { tone ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(OledPalette.Background.copy(alpha = 0.75f))
                                        .clickable {
                                            selectedToneName = tone.displayName
                                            selectedToneFormat = tone.format
                                            showTonePicker = false
                                        }
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${tone.displayName} [${tone.format}]",
                                        color = OledPalette.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("USAR", color = OledPalette.AccentGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1420).copy(alpha = 0.88f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ConsoleKnob(
                            label = "VOL",
                            value = vol,
                            accentColor = OledPalette.AccentPurple,
                            size = 46.dp,
                            valueText = "${(vol * 100).roundToInt()}%",
                            onValueChange = { vol = it; onVolumeChange(it) }
                        )

                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(OledPalette.SurfaceCard)
                            .clickable { whiteKeyCount = (whiteKeyCount - 2).coerceAtLeast(7) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text("Menos Teclas", color = OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "$whiteKeyCount teclas",
                        color = OledPalette.AccentCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(OledPalette.SurfaceCard)
                            .clickable { whiteKeyCount = (whiteKeyCount + 2).coerceAtMost(28) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text("Mais Teclas", color = OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(OledPalette.SurfaceCard)
                            .clickable { keyHeightDp = (keyHeightDp - 16).coerceAtLeast(90) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text("Altura -", color = OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(OledPalette.SurfaceCard)
                            .clickable { keyHeightDp = (keyHeightDp + 16).coerceAtMost(240) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text("Altura +", color = OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(OledPalette.SurfaceCard)
                            .clickable { octaveShift = (octaveShift - 1).coerceIn(-2, 2); onOctaveChange(octaveShift) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text("-1 OIT", color = OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(OledPalette.SurfaceCard)
                            .clickable { octaveShift = (octaveShift + 1).coerceIn(-2, 2); onOctaveChange(octaveShift) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text("+1 OIT", color = OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                CustomizablePianoKeyboard(
                    onNoteOn = { note, vel ->
                        val scaledVel = (vel * vol).roundToInt().coerceIn(1, 127)
                        onTriggerIndependentNote(note, scaledVel, selectedToneName)
                    },
                    onNoteOff = { note -> onReleaseIndependentNote(note) },
                    height = (if (isPortrait) portraitKeyboardHeightDp else keyHeightDp).dp,
                    startNote = startNote,
                    whiteKeyCount = whiteKeyCount,
                    keyFormat = keyFormat,
                    accentColor = OledPalette.AccentPurple
                )
            }
        }
    }
}

@Composable
private fun TmTimbresConfigSheet(
    activeSection: ConfigSection,
    onSelectSection: (ConfigSection) -> Unit,
    activeSlot: LayerUiState,
    toneLibrary: List<ImportedToneItem>,
    midiStatus: String,
    lastMidiSummary: String,
    midiLearnArmed: Boolean,
    learnTargetAction: String,
    learnTargetSlot: Int,
    midiRules: List<MidiMappingRule>,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    independentToneName: String,
    independentTonePath: String,
    independentVolume: Float,
    independentOctave: Int,
    onSelectIndependentTone: (ImportedToneItem) -> Unit,
    onImportIndependentSingleFile: () -> Unit,
    onImportIndependentFolder: () -> Unit,
    onIndependentVolumeChange: (Float) -> Unit,
    onIndependentOctaveChange: (Int) -> Unit,
    onTriggerIndependentNote: (Int, Int) -> Unit,
    onReleaseIndependentNote: (Int) -> Unit,
    onSelectToneForSlot: (Int, ImportedToneItem?) -> Unit,
    onArmMidiLearn: (String, Int) -> Unit,
    onCancelMidiLearn: () -> Unit,
    onDeleteMidiRule: (String) -> Unit,
    onRescanMidi: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var selectedAction by remember(learnTargetAction) { mutableStateOf(learnTargetAction) }
    var selectedTargetSlot by remember(learnTargetSlot) { mutableIntStateOf(learnTargetSlot) }

    val midiControllers = remember(context, midiStatus) {
        val list = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val mm = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
            val infos = mm?.devices ?: emptyArray()
            infos.forEach { info ->
                val name = info.properties.getString(MidiDeviceInfo.PROPERTY_NAME)
                    ?: info.properties.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
                    ?: "Controlador MIDI #${info.id}"
                list.add("$name (ID ${info.id})")
            }
        }
        if (list.isEmpty()) list.add("Auto / Qualquer Controlador USB & BLE")
        list
    }
    var selectedController by remember(midiControllers) { mutableStateOf(midiControllers.first()) }

    val audioDevices = remember(context) {
        val list = mutableListOf<String>()
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && am != null) {
            val outs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            outs.forEach { dev ->
                val label = dev.productName?.toString()?.takeIf { it.isNotBlank() }
                    ?: when (dev.type) {
                        android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Alto-falante do Aparelho"
                        android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Fone com Fio"
                        android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Headset com Fio"
                        android.media.AudioDeviceInfo.TYPE_USB_HEADSET,
                        android.media.AudioDeviceInfo.TYPE_USB_DEVICE -> "Placa / Interface USB Áudio"
                        android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Áudio Bluetooth"
                        else -> "Saída de Áudio #${dev.id}"
                    }
                list.add("$label (ID ${dev.id})")
            }
        }
        if (list.isEmpty()) list.add("Saída Padrão do Sistema")
        list.distinct()
    }
    val usbPriorityDevice = audioDevices.firstOrNull { it.contains("Placa / Interface USB Áudio", ignoreCase = true) }
            val hasUsbAudioDevice = usbPriorityDevice != null
            val defaultAudioBanner = if (hasUsbAudioDevice) {
                "Placa de áudio conectada e priorizada para o palco."
            } else {
                "Conecte sua placa de áudio USB para priorizar o som no palco (ou use a saída selecionada abaixo)."
            }
            var selectedAudioDevice by remember(audioDevices) {
                mutableStateOf(usbPriorityDevice ?: audioDevices.first())
            }

    val latencyOptions = listOf("Ultra Baixa (2.5ms)", "Baixa (5ms)", "Estável (10ms)", "Segura (20ms)")
    var selectedLatency by remember { mutableStateOf(latencyOptions[1]) }

    val qualityOptions = listOf(
        "Máxima 48kHz / 24-bit / 128 Vozes",
        "Alta 48kHz / 16-bit / 64 Vozes",
        "Padrão 44.1kHz / 16-bit / 32 Vozes"
    )
    var selectedQuality by remember { mutableStateOf(qualityOptions.first()) }
    var expandMidiSection by remember { mutableStateOf(true) }
    var expandAudioSection by remember { mutableStateOf(true) }

    val actions = listOf("SLOT_VOL", "SLOT_TOGGLE", "SLOT_SEMITONE", "MASTER_VOL", "SUSTAIN", "PANIC")

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B111A)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, OledPalette.AccentAmber, RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "TM TIMBRES",
                        color = OledPalette.AccentAmber,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    ConfigSection.entries.forEach { sec ->
                        val active = activeSection == sec
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) OledPalette.AccentAmber else OledPalette.SurfaceActive)
                                .clickable { onSelectSection(sec) }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = sec.label,
                                color = if (active) Color.Black else OledPalette.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                    }
                }

                IconButton(onClick = onClose, modifier = Modifier.size(28.dp).expandOnPress()) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar TM Timbres", tint = OledPalette.TextPrimary)
                }
            }

            when (activeSection) {
                ConfigSection.TIMBRES -> {
                    Text(
                        text = "Pasta de Timbres • ${activeSlot.title} (${activeSlot.soundName})",
                        color = OledPalette.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onImportSingleFile,
                            modifier = Modifier.weight(1f).expandOnPress(),
                            colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentCyan),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = Color.Black, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Arquivo", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Button(
                            onClick = onImportFolder,
                            modifier = Modifier.weight(1f).expandOnPress(),
                            colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentGreen),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color.Black, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pasta", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (activeSlot.soundPath.isEmpty()) OledPalette.SurfaceActive else OledPalette.Background)
                            .clickable { onSelectToneForSlot(activeSlot.index, null) }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sinus / Base (Interno)", color = OledPalette.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text("USAR", color = OledPalette.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(toneLibrary, key = { it.internalPath }) { item ->
                            val selected = activeSlot.soundPath == item.internalPath
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) OledPalette.SurfaceActive else OledPalette.Background)
                                    .border(1.dp, if (selected) OledPalette.AccentCyan else OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
                                    .clickable { onSelectToneForSlot(activeSlot.index, item) }
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = OledPalette.AccentCyan, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "${item.displayName} [${item.format}]",
                                            color = OledPalette.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.folderPath,
                                            color = OledPalette.TextSecondary,
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(item.status, color = OledPalette.AccentGreen, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                        }
                    }
                }

                ConfigSection.MIDI_AUDIO -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(OledPalette.SurfaceCard)
                            .clickable { expandMidiSection = !expandMidiSection }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "MIDI • $midiStatus",
                                color = OledPalette.AccentCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                if (expandMidiSection) "▼ Fechar" else "▶ Abrir",
                                color = OledPalette.TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                    if (expandMidiSection) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            midiControllers.forEach { ctrl ->
                                val active = selectedController == ctrl
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (active) OledPalette.AccentCyan else OledPalette.SurfaceActive)
                                        .clickable { selectedController = ctrl }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = ctrl,
                                        color = if (active) Color.Black else OledPalette.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                            IconButton(onClick = onRescanMidi, modifier = Modifier.size(28.dp).expandOnPress()) {
                                Icon(Icons.Default.Refresh, contentDescription = "Rescanear MIDI", tint = OledPalette.AccentCyan)
                            }
                        }

                        } // fecha if (expandMidiSection)
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(OledPalette.SurfaceCard)
                            .clickable { expandAudioSection = !expandAudioSection }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "ÁUDIO • ${if (hasUsbAudioDevice) "Placa Priorizada" else "Padrão"}",
                                color = OledPalette.AccentGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                if (expandAudioSection) "▼ Fechar" else "▶ Abrir",
                                color = OledPalette.TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Text(
                        defaultAudioBanner,
                        color = if (hasUsbAudioDevice) OledPalette.AccentGreen else OledPalette.AccentAmber,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp
                    )
                    if (expandAudioSection) {
                        Text("PLACA / SAÍDA DE ÁUDIO", color = OledPalette.AccentGreen, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            audioDevices.forEach { dev ->
                                val active = selectedAudioDevice == dev
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (active) OledPalette.AccentGreen else OledPalette.SurfaceActive)
                                        .clickable { selectedAudioDevice = dev }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = dev,
                                        color = if (active) Color.Black else OledPalette.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }

                        Text("LATÊNCIA DO MOTOR DE ÁUDIO", color = OledPalette.AccentAmber, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            latencyOptions.forEach { lat ->
                                val active = selectedLatency == lat
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (active) OledPalette.AccentAmber else OledPalette.SurfaceActive)
                                        .clickable { selectedLatency = lat }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = lat,
                                        color = if (active) Color.Black else OledPalette.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }

                        Text("QUALIDADE MÁXIMA (SAMPLE RATE & POLIFONIA)", color = OledPalette.AccentPurple, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            qualityOptions.forEach { qual ->
                                val active = selectedQuality == qual
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (active) OledPalette.AccentPurple else OledPalette.SurfaceActive)
                                        .clickable { selectedQuality = qual }
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = qual,
                                        color = if (active) Color.White else OledPalette.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }

                        } // fecha if (expandAudioSection)
                    HorizontalDivider(color = OledPalette.BorderSubtle)

                        Text("MIDI LEARN ($lastMidiSummary)", color = OledPalette.TextSecondary, fontSize = 9.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            actions.forEach { act ->
                                val active = selectedAction == act
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) OledPalette.AccentCyan else OledPalette.SurfaceActive)
                                        .clickable { selectedAction = act }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(act, color = if (active) Color.Black else OledPalette.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            for (s in 0..7) {
                                val active = selectedTargetSlot == s
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) OledPalette.AccentGreen else OledPalette.SurfaceActive)
                                        .clickable { selectedTargetSlot = s }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Slot ${s + 1}", color = if (active) Color.Black else OledPalette.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (midiLearnArmed) onCancelMidiLearn()
                                else onArmMidiLearn(selectedAction, selectedTargetSlot)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (midiLearnArmed) OledPalette.AccentAmber else OledPalette.AccentGreen
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 5.dp)
                        ) {
                            Text(
                                text = if (midiLearnArmed) "OUVINDO CONTROLE... (CANCELAR)" else "ATIVAR MIDI LEARN",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }

                        midiRules.forEach { rule ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(OledPalette.Background)
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${rule.controlType} ${rule.controlNumber} -> ${rule.targetAction} [S${rule.slotIndex + 1}]",
                                    color = OledPalette.TextPrimary,
                                    fontSize = 10.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Remover",
                                    color = OledPalette.AccentRed,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { onDeleteMidiRule(rule.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacMenuButton(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 4.dp else 9.dp, vertical = if (compact) 5.dp else 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = accent,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 8.sp else 9.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MacStyleMenuBar(
    position: MenuBarPosition,
    accent: Color,
    onMenu: (String) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vertical = position == MenuBarPosition.LEFT || position == MenuBarPosition.RIGHT
    val shell = modifier
        .clip(RoundedCornerShape(12.dp))
        .background(Color(0xF21A222D))
        .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
        .padding(5.dp)

    if (vertical) {
        Column(
            modifier = shell.width(56.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(
                "MOD" to "MÓDULOS",
                "PALCO" to "PALCO",
                "TIMB" to "TIMBRES",
                "MIDI" to "MIDI",
                "FAD" to "FADERS",
                "2º TEC" to "2º TECLADO",
                "VS" to "VS",
                "CIF" to "CIFRAS",
                "PANIC" to "PANIC"
            ).forEach { (label, action) ->
                MacMenuButton(label, accent, Modifier.fillMaxWidth(), compact = true) { onMenu(action) }
            }
            HorizontalDivider(color = accent.copy(alpha = 0.25f))
            MacMenuButton("AJUST", OledPalette.AccentAmber, Modifier.fillMaxWidth(), compact = true, onClick = onSettings)
        }
    } else {
        Row(
            modifier = shell.fillMaxWidth().height(48.dp).horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf("MÓDULOS", "PALCO", "TIMBRES", "MIDI", "FADERS", "2º TECLADO", "VS", "CIFRAS", "PANIC").forEach { item ->
                MacMenuButton(item, accent) { onMenu(item) }
            }
            Spacer(Modifier.width(3.dp))
            HorizontalDivider(
                modifier = Modifier.width(1.dp).height(24.dp),
                color = accent.copy(alpha = 0.25f)
            )
            MacMenuButton("AJUSTES", OledPalette.AccentAmber, onClick = onSettings)
        }
    }
}

@Composable
private fun ChannelOledMiniDisplay(
    slotLabel: String,
    midiChannelLabel: String,
    toneName: String,
    volume: Float,
    selected: Boolean,
    empty: Boolean,
    activity: Boolean = false,
    onOpenLibrary: (() -> Unit)? = null
) {
    val accent = if (selected) OledPalette.AccentCyan else OledPalette.TextSecondary
    val textPrimary = if (empty) OledPalette.TextSecondary.copy(alpha = 0.62f) else OledPalette.TextPrimary
    val clampedVolume = volume.coerceIn(0f, 1f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF050B12))
            .border(
                width = if (selected) 1.dp else 0.7.dp,
                color = if (selected) OledPalette.AccentCyan.copy(alpha = 0.72f) else OledPalette.BorderSubtle,
                shape = RoundedCornerShape(6.dp)
            )
            .then(if (onOpenLibrary != null) Modifier.clickable(onClick = onOpenLibrary) else Modifier)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(slotLabel, color = accent, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
            Text(midiChannelLabel, color = OledPalette.TextSecondary, fontSize = 6.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (activity) OledPalette.AccentGreen else Color(0xFF263341))
                    .border(0.5.dp, if (activity) OledPalette.AccentGreen else Color(0xFF465363), CircleShape)
            )
        }
        Text(
            text = toneName.ifBlank { "---" },
            color = textPrimary,
            fontSize = 7.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "${(clampedVolume * 100).roundToInt()}%",
            color = textPrimary,
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF1A2733))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clampedVolume)
                    .fillMaxHeight()
                    .background(if (selected) OledPalette.AccentCyan else OledPalette.AccentGreen)
            )
        }
    }
}

private data class LibraryVisualTheme(
    val id: Int, val name: String, val subtitle: String,
    val background: Color, val panel: Color, val card: Color,
    val accent: Color, val secondary: Color, val text: Color,
    val columnsMinWidth: Dp, val compact: Boolean, val mono: Boolean, val radius: Dp
)

private val libraryVisualThemes = listOf(
    LibraryVisualTheme(0,"Motif XF / Montage Dark","WORKSTATION • CYAN / ÂMBAR",Color(0xFF080D13),Color(0xFF111C27),Color(0xFF142333),Color(0xFF22D3EE),Color(0xFFF59E0B),Color(0xFFF1F5F9),132.dp,false,true,7.dp),
    LibraryVisualTheme(1,"Nord Stage Crimson","LIVE PANEL • CRIMSON",Color(0xFF10090B),Color(0xFF241216),Color(0xFF32171D),Color(0xFFFF304F),Color(0xFFFF8A9B),Color(0xFFFFF1F2),150.dp,false,false,10.dp),
    LibraryVisualTheme(2,"Korg Kronos / Nautilus OLED","OLED RACK • FINE LINE",Color(0xFF05080D),Color(0xFF0B111A),Color(0xFF101A27),Color(0xFF48D7FF),Color(0xFF8DA6BC),Color(0xFFEAF6FF),124.dp,true,true,5.dp),
    LibraryVisualTheme(3,"Roland Fantom Matrix","MODULAR • ELECTRIC BLUE",Color(0xFF070B16),Color(0xFF101A31),Color(0xFF172747),Color(0xFF3985FF),Color(0xFF7CB4FF),Color(0xFFF2F6FF),142.dp,false,false,4.dp),
    LibraryVisualTheme(4,"Yamaha MODX+ Neon","STAGE NEON • PURPLE / CYAN",Color(0xFF0B0715),Color(0xFF1B1230),Color(0xFF21183A),Color(0xFFB66CFF),Color(0xFF39E6E6),Color(0xFFF8F1FF),126.dp,true,false,12.dp),
    LibraryVisualTheme(5,"DX7 Retro FM","DIGITAL FM • LCD",Color(0xFF07110F),Color(0xFF10211D),Color(0xFF142B25),Color(0xFF69E6C1),Color(0xFF9BC7B9),Color(0xFFD8FFF1),132.dp,true,true,3.dp),
    LibraryVisualTheme(6,"Juno / Prophet Analog","ANALOG • WARM AMBER",Color(0xFF120D08),Color(0xFF24190F),Color(0xFF302114),Color(0xFFFFB34D),Color(0xFFE8A879),Color(0xFFFFF4E6),146.dp,false,false,9.dp),
    LibraryVisualTheme(7,"Steinway / Concert Ivory","CONCERT • STUDIO LIGHT",Color(0xFFE8E7E1),Color(0xFFF5F4EF),Color(0xFFFFFFFF),Color(0xFF8B6A38),Color(0xFF6D747B),Color(0xFF20252B),150.dp,false,false,12.dp),
    LibraryVisualTheme(8,"MPC / Pad Studio","PAD GRID • FAST ACCESS",Color(0xFF0B0D10),Color(0xFF171B20),Color(0xFF20262D),Color(0xFFFF6B35),Color(0xFFFFB36B),Color(0xFFF8FAFC),112.dp,true,true,2.dp),
    LibraryVisualTheme(9,"Stealth Stage AMOLED","PURE BLACK • MINIMAL",Color(0xFF000000),Color(0xFF050505),Color(0xFF080808),Color(0xFFB5F7FF),Color(0xFF69747A),Color(0xFFEAF0F2),138.dp,true,false,4.dp)
)

@Composable
private fun ModulesAndFadersScreen(
    layers: List<LayerUiState>, selectedSlotIndex: Int, masterVolume: Float,
    toneLibrary: List<ImportedToneItem>, onSelectSlot: (Int) -> Unit,
    onToggleSlot: (Int) -> Unit, onChangeSlotVolume: (Int, Float) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onSelectToneForSlot: (Int, ImportedToneItem?) -> Unit, onDismiss: () -> Unit
) {
    var pickerSlot by remember { mutableStateOf<Int?>(null) }
    val palette = OledPalette
    val deviceConfiguration = LocalConfiguration.current
    val isLandscape = deviceConfiguration.orientation == Configuration.ORIENTATION_LANDSCAPE
    // Cards compactos e uniformes: a lista continua horizontalmente rolável nos dois formatos.
    val moduleCardWidth = if (isLandscape) 78.dp else 94.dp

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.Background)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.Background),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.SurfaceActive)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("VOLTAR", color = palette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    "MÓDULOS DE SOM / FADERS",
                    color = palette.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.Background)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                layers.sortedBy { it.index }.forEach { layer ->
                    val selected = layer.index == selectedSlotIndex
                    val activeColor = if (layer.isEnabled) palette.AccentGreen else palette.TextSecondary
                    Column(
                        modifier = Modifier
                            .width(moduleCardWidth)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) palette.SurfaceActive else palette.SurfaceCard)
                            .border(
                                1.dp,
                                if (selected) palette.AccentCyan else palette.BorderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 5.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val cleanToneName = layer.soundName.replace("(SF2)", "").replace("(Pronto)", "").trim()
                        val isEmptyTone = cleanToneName.isBlank() || cleanToneName.equals("Sem timbre", true)
                        ChannelOledMiniDisplay(
                            slotLabel = String.format("%02d", layer.index + 1),
                            midiChannelLabel = "CH${layer.midiChannel}",
                            toneName = if (isEmptyTone) "---" else cleanToneName,
                            volume = layer.volume,
                            selected = selected,
                            empty = isEmptyTone,
                            onOpenLibrary = {
                                onSelectSlot(layer.index)
                                pickerSlot = layer.index
                            }
                        )
                        VerticalConsoleFader(
                            value = layer.volume,
                            onValueChange = { onChangeSlotVolume(layer.index, it) },
                            accentColor = activeColor,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (layer.isEnabled) palette.AccentGreen.copy(alpha = 0.18f)
                                    else palette.AccentRed.copy(alpha = 0.16f)
                                )
                                .border(
                                    1.dp,
                                    if (layer.isEnabled) palette.AccentGreen else palette.AccentRed,
                                    RoundedCornerShape(7.dp)
                                )
                                .clickable { onToggleSlot(layer.index) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (layer.isEnabled) "ON" else "OFF",
                                color = if (layer.isEnabled) palette.AccentGreen else palette.AccentRed,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .width(moduleCardWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0C1520))
                        .border(1.5.dp, palette.AccentCyan, RoundedCornerShape(12.dp))
                        .padding(horizontal = 5.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("MASTER", color = palette.AccentCyan, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                    ConsoleKnob(
                        label = "SAÍDA",
                        value = masterVolume,
                        onValueChange = onChangeMasterVolume,
                        accentColor = palette.AccentCyan,
                        size = 50.dp,
                        valueText = "${(masterVolume * 100).roundToInt()}%"
                    )
                    Box(
                        modifier = Modifier.size(7.dp).clip(CircleShape)
                            .background(if (masterVolume > 0.02f) palette.AccentGreen else palette.AccentRed)
                    )
                }
            }
        }
    }

    if (pickerSlot != null) {
        val slot = pickerSlot!!
        val context = LocalContext.current
        val prefs = remember(context) { context.getSharedPreferences("tm_teclas_library_ui", Context.MODE_PRIVATE) }
        var themeId by remember { mutableIntStateOf(prefs.getInt("library_theme_id", 0).coerceIn(0, 9)) }
        val theme = libraryVisualThemes[themeId]
        var currentFolder by remember { mutableStateOf<String?>(null) }
        var showThemePicker by remember { mutableStateOf(false) }
        val sourceLayer = layers.firstOrNull { it.index == slot }
        var selectedTonePath by remember(slot, toneLibrary) { mutableStateOf(toneLibrary.firstOrNull { it.internalPath == sourceLayer?.soundPath }?.internalPath) }
        var lastTapPath by remember { mutableStateOf<String?>(null) }
        var lastTapAt by remember { mutableStateOf(0L) }

        val folders = toneLibrary.mapNotNull { item ->
            val folder = item.folderPath.replace('\\', '/').trim('/')
            when {
                folder.isBlank() || folder.equals("Raiz", true) -> null
                currentFolder == null -> folder.substringBefore('/')
                folder.startsWith("$currentFolder/") -> folder.removePrefix("$currentFolder/").substringBefore('/')
                else -> null
            }
        }.distinct().sorted()
        val visibleTones = toneLibrary.filter { item ->
            val folder = item.folderPath.replace('\\', '/').trim('/').ifBlank { "Raiz" }
            if (currentFolder == null) folder.equals("Raiz", true) else folder.equals(currentFolder, true)
        }.sortedBy { it.displayName.lowercase() }

        Dialog(onDismissRequest = { pickerSlot = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Card(Modifier.fillMaxWidth(0.96f).fillMaxHeight(0.92f), colors = CardDefaults.cardColors(containerColor = theme.background), shape = RoundedCornerShape(theme.radius)) {
                Column(Modifier.fillMaxSize().padding(if (theme.compact) 9.dp else 13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("BIBLIOTECA DE TIMBRES", color = theme.accent, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1)
                            Text("MÓDULO ${String.format("%02d", slot + 1)}  •  SOM ${String.format("%02d", slot + 1)}  •  SLOT ${slot + 1}", color = theme.secondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { pickerSlot = null }) { Icon(Icons.Default.Close, contentDescription = "Fechar biblioteca", tint = theme.text) }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (currentFolder != null) Button(onClick = { currentFolder = currentFolder?.let { path -> path.substringBeforeLast('/', "").takeIf { it.isNotBlank() } } }, colors = ButtonDefaults.buttonColors(containerColor = theme.panel), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)) {
                            Text("‹ VOLTAR", color = theme.text, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(currentFolder?.substringAfterLast('/') ?: "BANCOS E TIMBRES", color = theme.text, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(if (currentFolder == null) "${folders.size} bancos  •  ${visibleTones.size} avulsos" else "${visibleTones.size} timbres neste banco", color = theme.secondary, fontSize = 8.sp)
                        }
                        Button(onClick = { showThemePicker = true }, colors = ButtonDefaults.buttonColors(containerColor = theme.panel), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)) {
                            Text("TEMAS", color = theme.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    if (toneLibrary.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("Nenhum timbre disponível. Importe arquivos pela aba TIMBRES.", color = theme.secondary, fontSize = 11.sp, textAlign = TextAlign.Center) }
                    } else {
                        LazyVerticalGrid(columns = GridCells.Adaptive(minSize = theme.columnsMinWidth), modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(folders, key = { "folder:$it" }) { folder ->
                                val folderPath = if (currentFolder == null) folder else "$currentFolder/$folder"
                                val folderCount = toneLibrary.count { it.folderPath.replace('\\', '/').trim('/').let { it == folderPath || it.startsWith("$folderPath/") } }
                                Column(Modifier.fillMaxWidth().height(if (theme.compact) 76.dp else 88.dp).clip(RoundedCornerShape(theme.radius)).background(theme.panel).border(1.dp, theme.secondary.copy(alpha = 0.5f), RoundedCornerShape(theme.radius)).clickable { currentFolder = folderPath }.padding(9.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = theme.secondary, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("BANCO", color = theme.secondary, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                    }
                                    Text(folder, color = theme.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$folderCount PRESETS  ›", color = theme.accent, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            items(visibleTones, key = { it.internalPath }) { tone ->
                                val selected = selectedTonePath == tone.internalPath
                                val shape = RoundedCornerShape(theme.radius)
                                Column(Modifier.fillMaxWidth().height(if (theme.compact) 68.dp else 82.dp).clip(shape).background(if (selected) theme.accent.copy(alpha = 0.16f) else theme.card).border(if (selected) 1.6.dp else 0.8.dp, if (selected) theme.accent else theme.secondary.copy(alpha = 0.36f), shape).clickable {
                                    val now = SystemClock.elapsedRealtime()
                                    if (selectedTonePath != tone.internalPath) {
                                        selectedTonePath = tone.internalPath
                                        onSelectToneForSlot(slot, tone)
                                    }
                                    val doubleTap = lastTapPath == tone.internalPath && now - lastTapAt in 1..330
                                    lastTapPath = tone.internalPath
                                    lastTapAt = now
                                    if (doubleTap) pickerSlot = null
                                }.padding(8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (selected) "ATIVO" else tone.format, color = if (selected) theme.accent else theme.secondary, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                        if (selected) Box(Modifier.size(6.dp).clip(CircleShape).background(theme.accent))
                                    }
                                    Text(tone.displayName, color = theme.text, fontSize = if (theme.compact) 10.sp else 11.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, fontFamily = if (theme.mono) FontFamily.Monospace else FontFamily.Default)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (selectedTonePath != null) "Selecionado • toque duplo ou USAR para confirmar" else "Selecione um timbre para ativar no slot", color = theme.secondary, fontSize = 8.sp, modifier = Modifier.weight(1f), maxLines = 2)
                        Button(onClick = { if (selectedTonePath != null) pickerSlot = null }, enabled = selectedTonePath != null, colors = ButtonDefaults.buttonColors(containerColor = theme.accent, disabledContainerColor = theme.panel), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
                            Text("USAR", color = if (theme.id == 7) Color.White else Color.Black, fontWeight = FontWeight.Black, fontSize = 10.sp)
                        }
                        Button(onClick = { pickerSlot = null }, colors = ButtonDefaults.buttonColors(containerColor = theme.panel), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("FECHAR", color = theme.text, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        if (showThemePicker) Dialog(onDismissRequest = { showThemePicker = false }) {
            Card(Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.88f), colors = CardDefaults.cardColors(containerColor = theme.background), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("10 TEMAS DE WORKSTATION", color = theme.accent, fontSize = 13.sp, fontWeight = FontWeight.Black)
                        IconButton(onClick = { showThemePicker = false }) { Icon(Icons.Default.Close, contentDescription = "Fechar temas", tint = theme.text) }
                    }
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(libraryVisualThemes, key = { it.id }) { option ->
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(option.radius)).background(option.panel).border(if (themeId == option.id) 1.5.dp else 0.7.dp, if (themeId == option.id) option.accent else option.secondary.copy(alpha = 0.4f), RoundedCornerShape(option.radius)).clickable {
                                themeId = option.id
                                prefs.edit().putInt("library_theme_id", option.id).apply()
                                showThemePicker = false
                            }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(34.dp).clip(RoundedCornerShape(6.dp)).background(option.background).border(1.dp, option.accent, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                                    Text("Aa", color = option.accent, fontWeight = FontWeight.Black, fontSize = 11.sp, fontFamily = if (option.mono) FontFamily.Monospace else FontFamily.Default)
                                }
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(option.name, color = option.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(option.subtitle, color = option.secondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                                if (themeId == option.id) Text("ATIVO", color = option.accent, fontSize = 8.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    Button(onClick = { showThemePicker = false }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = theme.accent)) {
                        Text("VOLTAR À BIBLIOTECA", color = if (theme.id == 7) Color.White else Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


@Composable
fun TMTeclasStageScreen(
    midiStatus: String,
    lastMidiSummary: String,
    masterVolume: Float,
    layers: List<LayerUiState>,
    selectedSlotIndex: Int,
    toneLibrary: List<ImportedToneItem>,
    importProgress: ImportProgressState,
    midiLearnArmed: Boolean,
    learnTargetAction: String,
    learnTargetSlot: Int,
    midiRules: List<MidiMappingRule>,
    initialScreen: String = "MODULES",
    onScreenChanged: (String) -> Unit = {},
    onSelectSlot: (Int) -> Unit,
    onToggleSlot: (Int) -> Unit,
    onChangeSlotVolume: (Int, Float) -> Unit,
    onChangeSlotTranspose: (Int, Int) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onPanic: () -> Unit,
    onTriggerQuickPad: (Int, Int) -> Unit,
    onReleaseQuickPad: (Int) -> Unit,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    independentToneName: String,
    independentTonePath: String,
    independentVolume: Float,
    independentOctave: Int,
    onSelectIndependentTone: (ImportedToneItem?) -> Unit,
    onImportIndependentSingleFile: () -> Unit,
    onImportIndependentFolder: () -> Unit,
    onIndependentVolumeChange: (Float) -> Unit,
    onIndependentOctaveChange: (Int) -> Unit,
    onTriggerIndependentNote: (Int, Int) -> Unit,
    onReleaseIndependentNote: (Int) -> Unit,
    onSelectToneForSlot: (Int, ImportedToneItem?) -> Unit,
    onArmMidiLearn: (String, Int) -> Unit,
    onCancelMidiLearn: () -> Unit,
    onDeleteMidiRule: (String) -> Unit,
    onRescanMidi: () -> Unit
) {
    var activeScreen by remember(initialScreen) { mutableStateOf(initialScreen) }
    var showChordSheet by remember(initialScreen) { mutableStateOf(initialScreen == "CIFRAS") }
    var showModulesAndFaders by remember(initialScreen) { mutableStateOf(initialScreen == "MODULES") }
    var tmTimbresExpanded by remember(initialScreen) { mutableStateOf(initialScreen == "TIMBRES" || initialScreen == "MIDI") }
    var activeConfigSection by remember(initialScreen) {
        mutableStateOf(if (initialScreen == "MIDI") ConfigSection.MIDI_AUDIO else ConfigSection.TIMBRES)
    }

    val fxBySlot = remember { mutableStateMapOf<Int, ChannelFxState>() }
    var masterReverb by remember { mutableFloatStateOf(0.28f) }
    var masterDelay by remember { mutableFloatStateOf(0.15f) }
    var masterChorus by remember { mutableFloatStateOf(0.12f) }
    var masterComp by remember { mutableFloatStateOf(0.40f) }

    // Controles completos do teclado dentro do PALCO
    var keyboardWhiteKeys by remember { mutableIntStateOf(14) }
    var keyboardOctaveShift by remember { mutableIntStateOf(0) }
    var keyboardHeightDp by remember { mutableIntStateOf(96) }
    var keyboardFormat by remember { mutableStateOf(KeyFormat.STAGE_LED) }
    var showSecondKeyboard by remember(initialScreen) { mutableStateOf(initialScreen == "SECOND_KEYBOARD") }
    var showFadersFullScreen by remember(initialScreen) { mutableStateOf(initialScreen == "FADERS") }
    var showVsExclusive by remember(initialScreen) { mutableStateOf(initialScreen == "VS") }

    fun switchActiveScreen(screen: String) {
        activeScreen = screen
        showModulesAndFaders = screen == "MODULES"
        showSecondKeyboard = screen == "SECOND_KEYBOARD"
        showFadersFullScreen = screen == "FADERS"
        showVsExclusive = screen == "VS"
        showChordSheet = screen == "CIFRAS"
        tmTimbresExpanded = screen == "TIMBRES" || screen == "MIDI"
        if (screen == "TIMBRES") activeConfigSection = ConfigSection.TIMBRES
        if (screen == "MIDI") activeConfigSection = ConfigSection.MIDI_AUDIO
        onScreenChanged(screen)
    }

    val context = LocalContext.current
    val menuPrefs = remember(context) {
        context.getSharedPreferences("tmteclas_menu_bar", Context.MODE_PRIVATE)
    }
    var menuBarPosition by remember {
        mutableStateOf(
            runCatching {
                MenuBarPosition.valueOf(
                    menuPrefs.getString("position", MenuBarPosition.TOP.name) ?: MenuBarPosition.TOP.name
                )
            }.getOrDefault(MenuBarPosition.TOP)
        )
    }
    var showMenuSettings by remember { mutableStateOf(false) }
    var showKeyboardSettings by remember { mutableStateOf(false) }
    var showMenuBar by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val prefs = remember(context) { context.getSharedPreferences("tmteclas_stage_theme", Context.MODE_PRIVATE) }
    var selectedTheme by remember {
        mutableStateOf(
            runCatching {
                StageThemeType.valueOf(
                    prefs.getString("theme_type", StageThemeType.CONSOLE_DARK.name)
                        ?: StageThemeType.CONSOLE_DARK.name
                )
            }.getOrDefault(StageThemeType.CONSOLE_DARK)
        )
    }
    val palette = remember(selectedTheme) { StageThemes.byType(selectedTheme) }
    val activeSlot = layers.getOrElse(selectedSlotIndex) { layers.first() }
    val activeFx = fxBySlot[activeSlot.index] ?: ChannelFxState(pan = (activeSlot.pan + 1f) / 2f)
    val effectiveStartNote = (48 + keyboardOctaveShift * 12).coerceIn(24, 84)

    if (showSecondKeyboard) {
        SecondIndependentKeyboardModal(
            toneLibrary = toneLibrary,
            independentToneName = independentToneName,
            independentTonePath = independentTonePath,
            independentVolume = independentVolume,
            independentOctave = independentOctave,
            onSelectIndependentTone = onSelectIndependentTone,
            onImportSingleFile = onImportIndependentSingleFile,
            onImportFolder = onImportIndependentFolder,
            onVolumeChange = onIndependentVolumeChange,
            onOctaveChange = onIndependentOctaveChange,
            onTriggerIndependentNote = { note, vel, _ -> onTriggerIndependentNote(note, vel) },
            onReleaseIndependentNote = { note -> onReleaseIndependentNote(note) },
            onDismiss = {
                runCatching { AudioBridge.nativeIndependentAllNotesOff() }
                switchActiveScreen("PALCO")
            }
        )
    }

    if (showFadersFullScreen) {
        MirroredFadersFullScreenModal(
            layers = layers,
            selectedSlotIndex = selectedSlotIndex,
            masterVolume = masterVolume,
            fxBySlot = fxBySlot,
            onSelectSlot = onSelectSlot,
            onToggleSlot = onToggleSlot,
            onChangeSlotVolume = onChangeSlotVolume,
            onChangeMasterVolume = onChangeMasterVolume,
            onUpdateChannelFx = { slotIdx, updatedFx -> fxBySlot[slotIdx] = updatedFx },
            onPanic = onPanic,
            onDismiss = { switchActiveScreen("PALCO") }
        )
    }

    if (showVsExclusive) {
        ExclusiveVsFullScreenModal(
            onDismiss = { switchActiveScreen("PALCO") }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize().background(palette.background)
    ) {
    val menuStart = if (menuBarPosition == MenuBarPosition.LEFT) 62.dp else 8.dp
    val menuEnd = if (menuBarPosition == MenuBarPosition.RIGHT) 62.dp else 8.dp
    val menuTop = if (menuBarPosition == MenuBarPosition.TOP) 54.dp else 6.dp
    val menuBottom = if (menuBarPosition == MenuBarPosition.BOTTOM) 54.dp else 6.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = menuStart, end = menuEnd, top = menuTop, bottom = menuBottom)
            .background(palette.background)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Cabeçalho do palco: marca, seção atual, tema e status MIDI
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(OledPalette.SurfaceCard)
                .border(1.dp, OledPalette.BorderSubtle, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth(0.44f).horizontalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(OledPalette.SurfaceActive)
                            .clickable {
                                val next = when (selectedTheme) {
                                    StageThemeType.CONSOLE_DARK -> StageThemeType.ANALOG_PRECISION
                                    StageThemeType.ANALOG_PRECISION -> StageThemeType.STUDIO_PRO
                                    StageThemeType.STUDIO_PRO -> StageThemeType.CONSOLE_DARK
                                }
                                selectedTheme = next
                                prefs.edit().putString("theme_type", next.name).apply()
                            }
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = when (selectedTheme) {
                                StageThemeType.CONSOLE_DARK -> "DARK"
                                StageThemeType.ANALOG_PRECISION -> "ANALOG"
                                StageThemeType.STUDIO_PRO -> "STUDIO"
                            },
                            color = palette.accentPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp
                        )
                    }
                }
                Text(
                    text = "$midiStatus • $lastMidiSummary",
                    color = palette.textSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

        }

        if (importProgress.isImporting) {
            LinearProgressIndicator(
                progress = {
                    if (importProgress.totalFound > 0) {
                        (importProgress.processedCount.toFloat() / importProgress.totalFound.toFloat()).coerceIn(0f, 1f)
                    } else 0.35f
                },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = OledPalette.AccentGreen,
                trackColor = OledPalette.BorderSubtle
            )
        }

        if (tmTimbresExpanded) {
            TmTimbresConfigSheet(
                activeSection = activeConfigSection,
                onSelectSection = {
                    activeConfigSection = it
                    activeScreen = if (it == ConfigSection.MIDI_AUDIO) "MIDI" else "TIMBRES"
                    onScreenChanged(activeScreen)
                },
                activeSlot = activeSlot,
                toneLibrary = toneLibrary,
                midiStatus = midiStatus,
                lastMidiSummary = lastMidiSummary,
                midiLearnArmed = midiLearnArmed,
                learnTargetAction = learnTargetAction,
                learnTargetSlot = learnTargetSlot,
                midiRules = midiRules,
                onImportSingleFile = onImportSingleFile,
                onImportFolder = onImportFolder,
                onSelectToneForSlot = { idx, tone ->
                    onSelectToneForSlot(idx, tone)
                    tmTimbresExpanded = false
                    activeScreen = if (showModulesAndFaders) "MODULES" else "PALCO"
                    onScreenChanged(activeScreen)
                },
                onArmMidiLearn = onArmMidiLearn,
                onCancelMidiLearn = onCancelMidiLearn,
                onDeleteMidiRule = onDeleteMidiRule,
                onRescanMidi = onRescanMidi,
                onClose = {
                    tmTimbresExpanded = false
                    activeScreen = if (showModulesAndFaders) "MODULES" else "PALCO"
                    onScreenChanged(activeScreen)
                }
            )
        }

        // Conteúdo único do PALCO com mesa, efeitos, controles de teclado, pads e segundo teclado
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Canais + MASTER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isLandscape) 146.dp else 300.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LazyRow(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(layers, key = { it.index }) { layer ->
                        val isSelected = layer.index == selectedSlotIndex
                        val channelColor = if (layer.isEnabled) OledPalette.AccentGreen else OledPalette.TextSecondary
                        val borderColor = if (isSelected) OledPalette.AccentCyan else OledPalette.BorderSubtle
                        val shortName = layer.soundName
                            .replace("(SF2)", "")
                            .replace("(Pronto)", "")
                            .trim()

                        Column(
                            modifier = Modifier
                                .width(if (isLandscape) 88.dp else 82.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) OledPalette.SurfaceActive else OledPalette.SurfaceCard)
                                .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelectSlot(layer.index)
                                    activeConfigSection = ConfigSection.TIMBRES
                                    tmTimbresExpanded = true
                                    activeScreen = "TIMBRES"
                                    onScreenChanged(activeScreen)
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "SOM ${String.format("%02d", layer.index + 1)}",
                                    color = if (isSelected) OledPalette.AccentCyan else palette.textSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = shortName.ifBlank { "Vazio" },
                                    color = palette.textPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }

                            VerticalConsoleFader(
                                value = layer.volume,
                                onValueChange = { onChangeSlotVolume(layer.index, it) },
                                accentColor = channelColor,
                                modifier = Modifier.weight(1f).padding(vertical = 2.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (layer.isEnabled) OledPalette.AccentGreen.copy(alpha = 0.22f)
                                        else OledPalette.AccentRed.copy(alpha = 0.18f)
                                    )
                                    .border(
                                        1.dp,
                                        if (layer.isEnabled) OledPalette.AccentGreen else OledPalette.AccentRed,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable { onToggleSlot(layer.index) }
                                    .padding(vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (layer.isEnabled) "ON" else "MUTE",
                                    color = if (layer.isEnabled) OledPalette.AccentGreen else OledPalette.AccentRed,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .width(if (isLandscape) 78.dp else 72.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0C1520))
                        .border(1.5.dp, OledPalette.AccentCyan, RoundedCornerShape(10.dp))
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "MASTER",
                            color = OledPalette.AccentCyan,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${(masterVolume * 100).roundToInt()}%",
                            color = palette.textPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    ConsoleKnob(
                        label = "MASTER",
                        value = masterVolume,
                        onValueChange = onChangeMasterVolume,
                        accentColor = OledPalette.AccentCyan,
                        size = if (isLandscape) 48.dp else 54.dp,
                        valueText = "${(masterVolume * 100).roundToInt()}%"
                    )

                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (masterVolume > 0.02f) OledPalette.AccentGreen else OledPalette.AccentRed)
                    )
                }
            }

            // Ajustes ficam fora da área de toque do piano.
            Row(
                modifier = Modifier.fillMaxWidth().height(28.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(OledPalette.SurfaceCard)
                        .border(1.dp, OledPalette.BorderSubtle, RoundedCornerShape(7.dp))
                        .clickable { showKeyboardSettings = true }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("AJUSTES DO TECLADO  ⚙", color = OledPalette.AccentCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Piano / Teclado integrado no PALCO
            CustomizablePianoKeyboard(
                onNoteOn = onTriggerQuickPad,
                onNoteOff = onReleaseQuickPad,
                height = if (isLandscape) 112.dp else keyboardHeightDp.dp,
                startNote = effectiveStartNote,
                whiteKeyCount = keyboardWhiteKeys,
                keyFormat = keyboardFormat,
                accentColor = OledPalette.AccentCyan
            )

            if (!isLandscape) {
                // Pads rápidos dentro do PALCO
            val pads = listOf("C3" to 48, "E3" to 52, "G3" to 55, "C4" to 60)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                pads.forEach { (label, note) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(OledPalette.SurfaceActive)
                            .border(1.dp, OledPalette.AccentCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .pointerInput(note) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        when (ev.type) {
                                            PointerEventType.Press -> onTriggerQuickPad(note, 110)
                                            PointerEventType.Release,
                                            PointerEventType.Exit -> onReleaseQuickPad(note)
                                            else -> if (ev.changes.none { it.pressed }) {
                                                onReleaseQuickPad(note)
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            }
        }
    }

    val menuAlignment = when (menuBarPosition) {
        MenuBarPosition.TOP -> Alignment.TopCenter
        MenuBarPosition.BOTTOM -> Alignment.BottomCenter
        MenuBarPosition.LEFT -> Alignment.CenterStart
        MenuBarPosition.RIGHT -> Alignment.CenterEnd
    }
    if (showModulesAndFaders) {
        ModulesAndFadersScreen(
            layers = layers,
            selectedSlotIndex = selectedSlotIndex,
            masterVolume = masterVolume,
            toneLibrary = toneLibrary,
            onSelectSlot = onSelectSlot,
            onToggleSlot = onToggleSlot,
            onChangeSlotVolume = onChangeSlotVolume,
            onChangeMasterVolume = onChangeMasterVolume,
            onSelectToneForSlot = onSelectToneForSlot,
            onDismiss = { switchActiveScreen("PALCO") }
        )
    }

    // HOME discreto: abre o Menu Bar a partir de qualquer área/tela principal.
    IconButton(
        onClick = {
            if (showMenuBar || showMenuSettings) {
                showMenuBar = false
                showMenuSettings = false
                switchActiveScreen("PALCO")
            } else {
                showMenuBar = true
            }
        },
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = if (menuBarPosition == MenuBarPosition.TOP) 60.dp else 8.dp)
            .size(34.dp)
            .clip(CircleShape)
            .background(OledPalette.SurfaceCard.copy(alpha = 0.92f))
            .border(1.dp, OledPalette.AccentCyan.copy(alpha = 0.55f), CircleShape)
    ) {
        Icon(
            imageVector = Icons.Default.Home,
            contentDescription = if (showMenuBar || showMenuSettings) "Fechar menu e voltar ao palco" else "Abrir Menu Bar",
            tint = OledPalette.AccentCyan,
            modifier = Modifier.size(18.dp)
        )
    }

    if (showMenuBar) MacStyleMenuBar(
        position = menuBarPosition,
        accent = palette.accentPrimary,
        modifier = Modifier.align(menuAlignment),
        onMenu = { item ->
            showMenuBar = false
            when (item) {
                "MÓDULOS" -> switchActiveScreen("MODULES")
                "PALCO" -> switchActiveScreen("PALCO")
                "TIMBRES" -> switchActiveScreen("TIMBRES")
                "MIDI" -> switchActiveScreen("MIDI")
                "FADERS" -> switchActiveScreen("FADERS")
                "2º TECLADO" -> switchActiveScreen("SECOND_KEYBOARD")
                "VS" -> switchActiveScreen("VS")
                "CIFRAS" -> switchActiveScreen("CIFRAS")
                "PANIC" -> onPanic()
            }
        },
        onSettings = {
            showMenuBar = false
            showMenuSettings = true
        }
    )

    if (showKeyboardSettings) {
        Dialog(onDismissRequest = { showKeyboardSettings = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101923)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.border(1.dp, OledPalette.AccentCyan, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("AJUSTES DO TECLADO", color = OledPalette.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text("Estilo das teclas", color = OledPalette.TextSecondary, fontSize = 10.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KeyFormat.entries.forEach { fmt ->
                            val selected = keyboardFormat == fmt
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(7.dp))
                                    .background(if (selected) OledPalette.AccentCyan else OledPalette.SurfaceActive)
                                    .clickable { keyboardFormat = fmt }
                                    .padding(horizontal = 9.dp, vertical = 7.dp)
                            ) {
                                Text(fmt.label, color = if (selected) Color.Black else OledPalette.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Teclas: $keyboardWhiteKeys", color = OledPalette.TextPrimary, modifier = Modifier.weight(1f), fontSize = 11.sp)
                        Button(onClick = { keyboardWhiteKeys = (keyboardWhiteKeys - 2).coerceAtLeast(7) }) { Text("−") }
                        Button(onClick = { keyboardWhiteKeys = (keyboardWhiteKeys + 2).coerceAtMost(28) }) { Text("+") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Altura: ${keyboardHeightDp} dp", color = OledPalette.TextPrimary, modifier = Modifier.weight(1f), fontSize = 11.sp)
                        Button(onClick = { keyboardHeightDp = (keyboardHeightDp - 16).coerceAtLeast(68) }) { Text("−") }
                        Button(onClick = { keyboardHeightDp = (keyboardHeightDp + 16).coerceAtMost(210) }) { Text("+") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Oitava: ${keyboardOctaveShift}", color = OledPalette.TextPrimary, modifier = Modifier.weight(1f), fontSize = 11.sp)
                        Button(onClick = { keyboardOctaveShift = (keyboardOctaveShift - 1).coerceIn(-2, 2) }) { Text("−1") }
                        Button(onClick = { keyboardOctaveShift = (keyboardOctaveShift + 1).coerceIn(-2, 2) }) { Text("+1") }
                    }
                    Button(onClick = { showKeyboardSettings = false }, modifier = Modifier.fillMaxWidth()) {
                        Text("FECHAR")
                    }
                }
            }
        }
    }

    if (showMenuSettings) {
        Dialog(onDismissRequest = { showMenuSettings = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101923)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.border(1.dp, palette.accentPrimary, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("POSIÇÃO DA MENU BAR", color = palette.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text("Escolha onde a barra de menus deve aparecer.", color = palette.textSecondary, fontSize = 11.sp)
                    MenuBarPosition.entries.forEach { option ->
                        val selected = menuBarPosition == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) palette.accentPrimary.copy(alpha = 0.18f) else OledPalette.SurfaceCard)
                                .border(1.dp, if (selected) palette.accentPrimary else OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
                                .clickable {
                                    menuBarPosition = option
                                    menuPrefs.edit().putString("position", option.name).apply()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(option.label, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(
                                when (option) {
                                    MenuBarPosition.TOP -> "↑"
                                    MenuBarPosition.BOTTOM -> "↓"
                                    MenuBarPosition.LEFT -> "←"
                                    MenuBarPosition.RIGHT -> "→"
                                },
                                color = if (selected) palette.accentPrimary else palette.textSecondary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        }
                    }
                    AppUpdateSettingsItem()
                    Button(
                        onClick = { showMenuSettings = false },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary)
                    ) {
                        Text("FECHAR", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showChordSheet) {
        ChordSheetOverlay(onClose = { switchActiveScreen("PALCO") })
    }
    }
}

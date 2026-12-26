package com.tmteclas.app

import android.content.Context
import android.content.res.Configuration
import android.media.AudioManager
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.os.Build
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.clipToBounds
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
import kotlinx.coroutines.delay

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
    val transposeSemitones: Int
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
private fun ConsoleKnob(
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
                        onValueChange((clamped + delta).coerceIn(0f, 1f))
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
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    onTriggerIndependentNote: (Int, Int, String) -> Unit,
    onReleaseIndependentNote: (Int) -> Unit,
    onSelectIndependentTone: (ImportedToneItem?) -> Unit,
    onChangeIndependentVolume: (Float) -> Unit,
    onChangeIndependentSustain: (Boolean) -> Unit,
    onChangeIndependentPitchBend: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val secondKeyboardPrefs = remember(context) {
        context.getSharedPreferences("tmteclas_second_keyboard", Context.MODE_PRIVATE)
    }
    var selectedToneName by remember {
        mutableStateOf(toneLibrary.firstOrNull()?.displayName ?: "Synth Lead Independente")
    }
    var selectedToneFormat by remember {
        mutableStateOf(toneLibrary.firstOrNull()?.format ?: "INT")
    }
    var showTonePicker by remember { mutableStateOf(false) }

    var vol by remember(secondKeyboardPrefs) { mutableFloatStateOf(secondKeyboardPrefs.getFloat("volume", 0.85f).coerceIn(0f, 1f)) }
    var sustainDown by remember { mutableStateOf(false) }
    var pitchBend by remember { mutableFloatStateOf(0f) }
    var pan by remember { mutableFloatStateOf(0.50f) }
    var cutoff by remember { mutableFloatStateOf(0.80f) }
    var reverb by remember { mutableFloatStateOf(0.35f) }
    var delay by remember { mutableFloatStateOf(0.20f) }
    var chorus by remember { mutableFloatStateOf(0.18f) }

    var whiteKeyCount by remember(secondKeyboardPrefs) { mutableIntStateOf(secondKeyboardPrefs.getInt("white_key_count", 14).coerceIn(7, 28)) }
    var octaveShift by remember(secondKeyboardPrefs) { mutableIntStateOf(secondKeyboardPrefs.getInt("octave_shift", 0).coerceIn(-2, 2)) }
    var keyHeightDp by remember(secondKeyboardPrefs) { mutableIntStateOf(secondKeyboardPrefs.getInt("key_height_dp", 148).coerceIn(80, 240)) }
    var keyFormat by remember(secondKeyboardPrefs) {
        mutableStateOf(runCatching {
            KeyFormat.valueOf(secondKeyboardPrefs.getString("key_format", KeyFormat.STAGE_LED.name) ?: KeyFormat.STAGE_LED.name)
        }.getOrDefault(KeyFormat.STAGE_LED))
    }

    val startNote = (48 + octaveShift * 12).coerceIn(24, 84)

    LaunchedEffect(vol, whiteKeyCount, octaveShift, keyHeightDp, keyFormat) {
        secondKeyboardPrefs.edit()
            .putFloat("volume", vol)
            .putInt("white_key_count", whiteKeyCount)
            .putInt("octave_shift", octaveShift)
            .putInt("key_height_dp", keyHeightDp)
            .putString("key_format", keyFormat.name)
            .apply()
    }
    LaunchedEffect(toneLibrary.firstOrNull()?.internalPath) {
        onSelectIndependentTone(toneLibrary.firstOrNull())
    }
    LaunchedEffect(vol) { onChangeIndependentVolume(vol) }
    LaunchedEffect(sustainDown) { onChangeIndependentSustain(sustainDown) }
    LaunchedEffect(pitchBend) { onChangeIndependentPitchBend(pitchBend) }
    DisposableEffect(Unit) {
        onDispose {
            onChangeIndependentSustain(false)
            onChangeIndependentPitchBend(0f)
        }
    }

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
                    .verticalScroll(rememberScrollState())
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
                                            onSelectIndependentTone(null)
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
                                            onSelectIndependentTone(tone)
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
                            size = 38.dp,
                            valueText = "${(vol * 100).roundToInt()}%",
                            onValueChange = { vol = it }
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sustainDown) OledPalette.AccentGreen else OledPalette.SurfaceCard)
                                .clickable { sustainDown = !sustainDown }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(if (sustainDown) "SUSTAIN ON" else "SUSTAIN OFF", color = if (sustainDown) Color.Black else OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        listOf(-2f, 0f, 2f).forEach { bend ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (pitchBend == bend) OledPalette.AccentPurple else OledPalette.SurfaceCard)
                                    .clickable { pitchBend = bend }
                                    .padding(horizontal = 9.dp, vertical = 8.dp)
                            ) {
                                Text(when (bend) { -2f -> "BEND -"; 0f -> "BEND 0"; else -> "BEND +" }, color = OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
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
                            .clickable { octaveShift = (octaveShift - 1).coerceIn(-2, 2) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text("-1 OIT", color = OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(OledPalette.SurfaceCard)
                            .clickable { octaveShift = (octaveShift + 1).coerceIn(-2, 2) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text("+1 OIT", color = OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 4.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    CustomizablePianoKeyboard(
                        onNoteOn = { note, vel ->
                            val scaledVel = (vel * vol).roundToInt().coerceIn(1, 127)
                            onTriggerIndependentNote(note, scaledVel, selectedToneName)
                        },
                        onNoteOff = { note -> onReleaseIndependentNote(note) },
                        height = keyHeightDp.dp,
                        startNote = startNote,
                        whiteKeyCount = whiteKeyCount,
                        keyFormat = keyFormat,
                        accentColor = OledPalette.AccentPurple
                    )
                }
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
    availableMidiDevices: List<MidiDeviceOption>,
    lastMidiSummary: String,
    midiLearnArmed: Boolean,
    learnTargetAction: String,
    learnTargetSlot: Int,
    midiRules: List<MidiMappingRule>,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    onSelectToneForSlot: (Int, ImportedToneItem?) -> Unit,
    onArmMidiLearn: (String, Int) -> Unit,
    onCancelMidiLearn: () -> Unit,
    onDeleteMidiRule: (String) -> Unit,
    onRescanMidi: () -> Unit,
    onSelectMidiDevice: (Int?) -> Unit,
    onSendMidiBankProgram: (Int, Int, Int) -> Unit,
    onSendMidiPitchBend: (Int, Int) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var selectedAction by remember(learnTargetAction) { mutableStateOf(learnTargetAction) }
    var selectedTargetSlot by remember(learnTargetSlot) { mutableIntStateOf(learnTargetSlot) }
    var currentToneFolder by remember { mutableStateOf("") }
    var pendingTonePath by remember { mutableStateOf<String?>(null) }
    var previewToken by remember { mutableIntStateOf(0) }

    // Garante o Note Off mesmo se a biblioteca for fechada antes dos 650 ms.
    DisposableEffect(Unit) {
        onDispose {
            runCatching { AudioBridge.nativeNoteOff(9, 60) }
            runCatching { AudioBridge.nativeSetLayerEnabled(9, false) }
        }
    }

    LaunchedEffect(previewToken) {
        if (previewToken > 0) {
            delay(650)
            runCatching { AudioBridge.nativeNoteOff(9, 60) }
        }
    }

    val midiControllers = remember(availableMidiDevices) {
        buildList {
            add("Auto / Primeiro controlador disponível")
            availableMidiDevices.forEach { device ->
                add("${device.name} (ID ${device.id})")
            }
        }
    }
    var selectedController by remember { mutableStateOf("Auto / Primeiro controlador disponível") }
    var midiOutChannel by remember { mutableIntStateOf(0) }
    var midiOutBank by remember { mutableIntStateOf(0) }
    var midiOutProgram by remember { mutableIntStateOf(0) }
    var midiOutPitch by remember { mutableIntStateOf(8192) }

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

                    val normalizedCurrentFolder = currentToneFolder.trim('/')
                    val folderPrefix = if (normalizedCurrentFolder.isBlank()) "" else "$normalizedCurrentFolder/"
                    fun normalizedToneFolder(item: ImportedToneItem): String =
                        item.folderPath.takeUnless { it == "Raiz" }.orEmpty().trim('/')
                    val folderOptions = toneLibrary.mapNotNull { item ->
                        val path = normalizedToneFolder(item)
                        if (!path.startsWith(folderPrefix) || path == normalizedCurrentFolder) null
                        else path.removePrefix(folderPrefix).substringBefore('/').takeIf { it.isNotBlank() }
                    }.distinct().sortedBy { it.lowercase() }
                    val visibleTones = toneLibrary.filter { normalizedToneFolder(it) == normalizedCurrentFolder }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (normalizedCurrentFolder.isBlank()) "BIBLIOTECA / RAIZ" else "BIBLIOTECA / $normalizedCurrentFolder",
                            color = OledPalette.AccentCyan,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (normalizedCurrentFolder.isNotBlank()) {
                            Text(
                                "VOLTAR",
                                color = OledPalette.TextPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(OledPalette.SurfaceActive)
                                    .clickable { currentToneFolder = normalizedCurrentFolder.substringBeforeLast('/', "") }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items(folderOptions, key = { "folder:$it" }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(OledPalette.SurfaceActive)
                                    .border(1.dp, OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
                                    .clickable {
                                        currentToneFolder = listOf(normalizedCurrentFolder, folder).filter { it.isNotBlank() }.joinToString("/")
                                        pendingTonePath = null
                                    }
                                    .padding(9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = OledPalette.AccentAmber, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(folder, color = OledPalette.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Spacer(modifier = Modifier.weight(1f))
                                Text("ABRIR", color = OledPalette.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                            }
                        }

                        item(key = "internal-tone") {
                            val path = ""
                            val waiting = pendingTonePath == path
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (activeSlot.soundPath.isEmpty()) OledPalette.SurfaceActive else OledPalette.Background)
                                    .border(1.dp, if (waiting) OledPalette.AccentAmber else OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (waiting) {
                                            onSelectToneForSlot(activeSlot.index, null)
                                            pendingTonePath = null
                                            onClose()
                                        } else {
                                            pendingTonePath = path
                                            runCatching {
                                                AudioBridge.nativeNoteOff(9, 60)
                                                AudioBridge.nativeSetLayerEnabled(9, true)
                                                AudioBridge.nativeSetLayerVolume(9, 0.72f)
                                                AudioBridge.nativeSetLayerSoundPath(9, "")
                                                AudioBridge.nativeNoteOn(9, 60, 96)
                                            }
                                            previewToken++
                                        }
                                    }
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Sinus / Base (Interno)", color = OledPalette.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Text(if (waiting) "CONFIRMAR" else "OUVIR", color = if (waiting) OledPalette.AccentAmber else OledPalette.AccentCyan, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                        }

                        items(visibleTones, key = { it.internalPath }) { item ->
                            val selected = activeSlot.soundPath == item.internalPath
                            val waiting = pendingTonePath == item.internalPath
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) OledPalette.SurfaceActive else OledPalette.Background)
                                    .border(1.dp, if (waiting) OledPalette.AccentAmber else if (selected) OledPalette.AccentCyan else OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (waiting) {
                                            onSelectToneForSlot(activeSlot.index, item)
                                            pendingTonePath = null
                                            onClose()
                                        } else {
                                            pendingTonePath = item.internalPath
                                            runCatching {
                                                AudioBridge.nativeNoteOff(9, 60)
                                                AudioBridge.nativeSetLayerEnabled(9, true)
                                                AudioBridge.nativeSetLayerVolume(9, 0.72f)
                                                AudioBridge.nativeSetLayerSoundPath(9, item.internalPath)
                                                AudioBridge.nativeNoteOn(9, 60, 96)
                                            }
                                            previewToken++
                                        }
                                    }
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
                                Text(
                                    if (waiting) "CONFIRMAR" else "OUVIR",
                                    color = if (waiting) OledPalette.AccentAmber else OledPalette.AccentGreen,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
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
                                        .clickable {
                                            selectedController = ctrl
                                            val selectedId = Regex("""\(ID (\d+)\)$""")
                                                .find(ctrl)?.groupValues?.get(1)?.toIntOrNull()
                                            onSelectMidiDevice(selectedId)
                                        }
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

                        }

                        Text("MIDI OUT • ENVIO PARA EQUIPAMENTO EXTERNO", color = OledPalette.AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Text("CANAL MIDI ${midiOutChannel + 1}", color = OledPalette.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (ch in 0..15) {
                                val active = midiOutChannel == ch
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(5.dp))
                                        .background(if (active) OledPalette.AccentCyan else OledPalette.SurfaceActive)
                                        .clickable { midiOutChannel = ch }
                                        .padding(horizontal = 7.dp, vertical = 5.dp)
                                ) {
                                    Text("${ch + 1}", color = if (active) Color.Black else OledPalette.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("BANK $midiOutBank", color = OledPalette.TextPrimary, fontSize = 9.sp)
                            Box(Modifier.clip(RoundedCornerShape(5.dp)).background(OledPalette.SurfaceActive).clickable { midiOutBank = (midiOutBank - 1).coerceAtLeast(0) }.padding(7.dp)) { Text("−", color = OledPalette.TextPrimary) }
                            Box(Modifier.clip(RoundedCornerShape(5.dp)).background(OledPalette.SurfaceActive).clickable { midiOutBank = (midiOutBank + 1).coerceAtMost(16383) }.padding(7.dp)) { Text("+", color = OledPalette.TextPrimary) }
                            Spacer(Modifier.width(8.dp))
                            Text("PROGRAM ${midiOutProgram + 1}", color = OledPalette.TextPrimary, fontSize = 9.sp)
                            Box(Modifier.clip(RoundedCornerShape(5.dp)).background(OledPalette.SurfaceActive).clickable { midiOutProgram = (midiOutProgram - 1).coerceAtLeast(0) }.padding(7.dp)) { Text("−", color = OledPalette.TextPrimary) }
                            Box(Modifier.clip(RoundedCornerShape(5.dp)).background(OledPalette.SurfaceActive).clickable { midiOutProgram = (midiOutProgram + 1).coerceAtMost(127) }.padding(7.dp)) { Text("+", color = OledPalette.TextPrimary) }
                        }
                        Button(
                            onClick = { onSendMidiBankProgram(midiOutBank, midiOutProgram, midiOutChannel) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentCyan),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) { Text("ENVIAR BANK SELECT + PROGRAM CHANGE", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                        Text("PITCH BEND • ${midiOutPitch - 8192}", color = OledPalette.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { midiOutPitch = 0; onSendMidiPitchBend(midiOutPitch, midiOutChannel) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 5.dp)) { Text("− MÁX", fontSize = 9.sp) }
                            Button(onClick = { midiOutPitch = 8192; onSendMidiPitchBend(midiOutPitch, midiOutChannel) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 5.dp)) { Text("CENTRO", fontSize = 9.sp) }
                            Button(onClick = { midiOutPitch = 16383; onSendMidiPitchBend(midiOutPitch, midiOutChannel) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 5.dp)) { Text("+ MÁX", fontSize = 9.sp) }
                        }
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
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = accent,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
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
        .background(Color(0xD91A222D))
        .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
        .padding(5.dp)

    if (vertical) {
        Column(
            modifier = shell.width(70.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            listOf("MÓDULOS", "PALCO", "TIMBRES", "MIDI", "FADERS", "2º TECLADO", "VS", "CIFRAS", "PANIC").forEach { item ->
                MacMenuButton(item, accent, Modifier.fillMaxWidth()) { onMenu(item) }
            }
            HorizontalDivider(color = accent.copy(alpha = 0.25f))
            MacMenuButton("AJUSTES", OledPalette.AccentAmber, Modifier.fillMaxWidth(), onSettings)
        }
    } else {
        Row(
            modifier = shell.fillMaxWidth().height(40.dp).horizontalScroll(rememberScrollState()),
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
private fun ModulesAndFadersScreen(
    layers: List<LayerUiState>,
    selectedSlotIndex: Int,
    masterVolume: Float,
    toneLibrary: List<ImportedToneItem>,
    onSelectSlot: (Int) -> Unit,
    onToggleSlot: (Int) -> Unit,
    onChangeSlotVolume: (Int, Float) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onSelectToneForSlot: (Int, ImportedToneItem?) -> Unit,
    onDismiss: () -> Unit
) {
    var pickerSlot by remember { mutableStateOf<Int?>(null) }
    val palette = OledPalette
    val deviceConfiguration = LocalConfiguration.current
    val isLandscape = deviceConfiguration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val moduleCardWidth = if (isLandscape) {
        ((deviceConfiguration.screenWidthDp.dp - 48.dp) / 5).coerceIn(76.dp, 112.dp)
    } else {
        ((deviceConfiguration.screenWidthDp.dp - 44.dp) / 3).coerceIn(92.dp, 112.dp)
    }
    val screenPadding = if (isLandscape) 6.dp else 10.dp
    val sectionSpacing = if (isLandscape) 6.dp else 10.dp
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(modifier = Modifier.fillMaxSize().background(palette.Background).padding(screenPadding), verticalArrangement = Arrangement.spacedBy(sectionSpacing)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(palette.SurfaceActive).clickable(onClick = onDismiss).padding(horizontal = 14.dp, vertical = 9.dp)) {
                    Text("VOLTAR", color = palette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text("MÓDULOS / FADERS", color = palette.AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
            }
            Row(modifier = Modifier.fillMaxWidth().weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                layers.sortedBy { it.index }.forEach { layer ->
                    val selected = layer.index == selectedSlotIndex
                    val activeColor = if (layer.isEnabled) palette.AccentGreen else palette.TextSecondary
                    Column(modifier = Modifier.width(moduleCardWidth).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(if (selected) palette.SurfaceActive else palette.SurfaceCard).border(1.dp, if (selected) palette.AccentCyan else palette.BorderSubtle, RoundedCornerShape(12.dp)).padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF071018))
                                .border(1.dp, activeColor.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
                                .clickable { onSelectSlot(layer.index); pickerSlot = layer.index }
                                .padding(horizontal = 5.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(if (layer.isEnabled) palette.AccentGreen else palette.AccentRed))
                                Spacer(Modifier.width(4.dp))
                                Text("CH ${String.format("%02d", layer.index + 1)}", color = palette.AccentCyan, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(
                                layer.soundName.replace("(SF2)", "").replace("(Pronto)", "").trim().ifBlank { "SEM TIMBRE" },
                                color = palette.TextPrimary, fontSize = 8.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                            )
                            Text("MIDI ${layer.index + 1}", color = palette.TextSecondary, fontSize = 7.sp)
                            LinearProgressIndicator(
                                progress = { layer.volume.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(3.dp),
                                color = activeColor,
                                trackColor = palette.BorderSubtle
                            )
                            Text("${(layer.volume * 100).roundToInt()}%", color = activeColor, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            Text("ABRIR TIMBRE", color = palette.AccentCyan, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        }
                        VerticalConsoleFader(value = layer.volume, onValueChange = { onChangeSlotVolume(layer.index, it) }, accentColor = activeColor, modifier = Modifier.weight(1f).fillMaxWidth())
                        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(if (layer.isEnabled) palette.AccentGreen.copy(alpha = 0.18f) else palette.AccentRed.copy(alpha = 0.16f)).border(1.dp, if (layer.isEnabled) palette.AccentGreen else palette.AccentRed, RoundedCornerShape(7.dp)).clickable { onToggleSlot(layer.index) }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(if (layer.isEnabled) "ON" else "OFF", color = if (layer.isEnabled) palette.AccentGreen else palette.AccentRed, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                Column(modifier = Modifier.width(moduleCardWidth).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(Color(0xFF0C1520)).border(1.5.dp, palette.AccentCyan, RoundedCornerShape(12.dp)).padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("MASTER", color = palette.AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    ConsoleKnob(
                        label = "GERAL",
                        value = masterVolume,
                        onValueChange = onChangeMasterVolume,
                        accentColor = palette.AccentCyan,
                        size = 54.dp,
                        valueText = "${(masterVolume * 100).roundToInt()}%"
                    )
                    Text("VOLUME GERAL", color = palette.TextSecondary, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (pickerSlot != null) {
        val slot = pickerSlot!!
        Dialog(onDismissRequest = { pickerSlot = null }) {
            Card(modifier = Modifier.fillMaxWidth().height(520.dp), colors = CardDefaults.cardColors(containerColor = palette.SurfaceCard), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("BIBLIOTECA • MÓDULO ${String.format("%02d", slot + 1)}", color = palette.AccentCyan, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    if (toneLibrary.isEmpty()) {
                        Text("Nenhum timbre disponível. Importe arquivos pela aba TIMBRES.", color = palette.TextSecondary, fontSize = 11.sp)
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            items(toneLibrary, key = { it.internalPath }) { tone ->
                                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(palette.SurfaceActive).clickable { onSelectToneForSlot(slot, tone); pickerSlot = null }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tone.displayName, color = palette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text(tone.format, color = palette.TextSecondary, fontSize = 9.sp)
                                    }
                                    Text("USAR", color = palette.AccentGreen, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                    Button(onClick = { pickerSlot = null }, modifier = Modifier.fillMaxWidth()) { Text("FECHAR") }
                }
            }
        }
    }
}

@Composable
fun TMTeclasStageScreen(
    midiStatus: String,
    availableMidiDevices: List<MidiDeviceOption>,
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
    onSelectToneForSlot: (Int, ImportedToneItem?) -> Unit,
    onArmMidiLearn: (String, Int) -> Unit,
    onCancelMidiLearn: () -> Unit,
    onDeleteMidiRule: (String) -> Unit,
    onRescanMidi: () -> Unit,
    onSelectMidiDevice: (Int?) -> Unit,
    onSendMidiBankProgram: (Int, Int, Int) -> Unit,
    onSendMidiPitchBend: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    val uiSessionPrefs = remember(context) { context.getSharedPreferences("tmteclas_ui_session", Context.MODE_PRIVATE) }
    var showChordSheet by remember { mutableStateOf(false) }
    var showModulesAndFaders by remember(uiSessionPrefs) { mutableStateOf(uiSessionPrefs.getBoolean("show_modules_and_faders", true)) }
    LaunchedEffect(showModulesAndFaders) { uiSessionPrefs.edit().putBoolean("show_modules_and_faders", showModulesAndFaders).apply() }
    var tmTimbresExpanded by remember { mutableStateOf(false) }
    var activeConfigSection by remember { mutableStateOf(ConfigSection.TIMBRES) }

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
    var showSecondKeyboard by remember { mutableStateOf(false) }
    var showFadersFullScreen by remember { mutableStateOf(false) }
    var showVsExclusive by remember { mutableStateOf(false) }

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
            onImportSingleFile = onImportSingleFile,
            onImportFolder = onImportFolder,
            onTriggerIndependentNote = { note, vel, _ -> runCatching { AudioBridge.nativeNoteOn(8, note, vel) } },
            onReleaseIndependentNote = { note -> runCatching { AudioBridge.nativeNoteOff(8, note) } },
            onSelectIndependentTone = { tone -> runCatching { AudioBridge.nativeSetLayerSoundPath(8, tone?.internalPath ?: "") } },
            onChangeIndependentVolume = { volume -> runCatching { AudioBridge.nativeSetLayerEnabled(8, true); AudioBridge.nativeSetLayerVolume(8, volume) } },
            onChangeIndependentSustain = { down -> runCatching { AudioBridge.nativeSetLayerSustain(8, down) } },
            onChangeIndependentPitchBend = { semitones -> runCatching { AudioBridge.nativeSetLayerPitchBend(8, semitones) } },
            onDismiss = { showSecondKeyboard = false }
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
            onDismiss = { showFadersFullScreen = false }
        )
    }

    if (showVsExclusive) {
        ExclusiveVsFullScreenModal(
            onDismiss = { showVsExclusive = false }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize().background(palette.background)
    ) {
    val menuStart = if (menuBarPosition == MenuBarPosition.LEFT) 76.dp else 8.dp
    val menuEnd = if (menuBarPosition == MenuBarPosition.RIGHT) 76.dp else 8.dp
    val menuTop = if (menuBarPosition == MenuBarPosition.TOP) { if (showMenuBar) 96.dp else 54.dp } else 6.dp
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
            Column(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(palette.surfaceElevated)
                            .clickable {
                                val themes = StageThemeType.entries
                                val next = themes[(themes.indexOf(selectedTheme) + 1) % themes.size]
                                selectedTheme = next
                                prefs.edit().putString("theme_type", next.name).apply()
                            }
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "TEMAS • ${StageThemeType.entries.indexOf(selectedTheme) + 1}/10",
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
                onSelectSection = { activeConfigSection = it },
                activeSlot = activeSlot,
                toneLibrary = toneLibrary,
                midiStatus = midiStatus,
                availableMidiDevices = availableMidiDevices,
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
                },
                onArmMidiLearn = onArmMidiLearn,
                onCancelMidiLearn = onCancelMidiLearn,
                onDeleteMidiRule = onDeleteMidiRule,
                onRescanMidi = onRescanMidi,
                onSelectMidiDevice = onSelectMidiDevice,
                onSendMidiBankProgram = onSendMidiBankProgram,
                onSendMidiPitchBend = onSendMidiPitchBend,
                onClose = { tmTimbresExpanded = false }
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
            // Controles individuais de SLOT ficam nos próprios módulos.
            // Canais + MASTER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isLandscape) 190.dp else 270.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LazyRow(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clipToBounds(),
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
                    ConsoleKnob(
                        label = "MASTER",
                        value = masterVolume,
                        onValueChange = onChangeMasterVolume,
                        accentColor = OledPalette.AccentCyan,
                        size = 42.dp,
                        valueText = "${(masterVolume * 100).roundToInt()}%"
                    )

                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (masterVolume > 0.02f) OledPalette.AccentGreen else OledPalette.AccentRed)
                    )
                }
            }

            // Controles de configuração do teclado dentro do PALCO
            Card(
                colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KeyFormat.entries.forEach { fmt ->
                            val isFmtSelected = keyboardFormat == fmt
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isFmtSelected) OledPalette.AccentCyan else OledPalette.SurfaceActive)
                                    .clickable { keyboardFormat = fmt }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = fmt.label,
                                    color = if (isFmtSelected) Color.Black else OledPalette.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(OledPalette.SurfaceActive)
                                .clickable { keyboardWhiteKeys = (keyboardWhiteKeys - 2).coerceAtLeast(7) }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text("Teclas -", color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(OledPalette.SurfaceActive)
                                .clickable { keyboardWhiteKeys = (keyboardWhiteKeys + 2).coerceAtMost(28) }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text("Teclas +", color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(OledPalette.SurfaceActive)
                                .clickable { keyboardHeightDp = (keyboardHeightDp - 16).coerceAtLeast(68) }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text("Altura -", color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(OledPalette.SurfaceActive)
                                .clickable { keyboardHeightDp = (keyboardHeightDp + 16).coerceAtMost(210) }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text("Altura +", color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(OledPalette.SurfaceActive)
                                .clickable { keyboardOctaveShift = (keyboardOctaveShift - 1).coerceIn(-2, 2) }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text("-1 OIT", color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(OledPalette.SurfaceActive)
                                .clickable { keyboardOctaveShift = (keyboardOctaveShift + 1).coerceIn(-2, 2) }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text("+1 OIT", color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Piano / Teclado integrado no PALCO
            CustomizablePianoKeyboard(
                onNoteOn = onTriggerQuickPad,
                onNoteOff = onReleaseQuickPad,
                height = keyboardHeightDp.dp,
                startNote = effectiveStartNote,
                whiteKeyCount = keyboardWhiteKeys,
                keyFormat = keyboardFormat,
                accentColor = palette.accentPrimary
            )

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
            onDismiss = { showModulesAndFaders = false }
        )
    }

    // HOME discreto: abre o Menu Bar a partir de qualquer área/tela principal.
    IconButton(
        onClick = { showMenuBar = !showMenuBar },
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 10.dp)
            .size(34.dp)
            .clip(CircleShape)
            .background(OledPalette.SurfaceCard.copy(alpha = 0.88f))
            .border(1.dp, OledPalette.BorderSubtle, CircleShape)
    ) {
        Icon(
            imageVector = Icons.Default.Home,
            contentDescription = if (showMenuBar) "Fechar Menu Bar" else "Abrir Menu Bar",
            tint = OledPalette.TextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }

    if (showMenuBar) MacStyleMenuBar(
        position = menuBarPosition,
        accent = palette.accentPrimary,
        modifier = Modifier
            .align(menuAlignment)
            .then(if (menuBarPosition == MenuBarPosition.TOP) Modifier.padding(top = 46.dp) else Modifier),
        onMenu = { item ->
            showMenuBar = false
            when (item) {
                "MÓDULOS" -> showModulesAndFaders = true
                "PALCO" -> {
                    showModulesAndFaders = false
                    tmTimbresExpanded = false
                    showSecondKeyboard = false
                    showFadersFullScreen = false
                    showVsExclusive = false
                }
                "TIMBRES" -> {
                    activeConfigSection = ConfigSection.TIMBRES
                    tmTimbresExpanded = true
                }
                "MIDI" -> {
                    activeConfigSection = ConfigSection.MIDI_AUDIO
                    tmTimbresExpanded = true
                }
                "FADERS" -> showFadersFullScreen = true
                "2º TECLADO" -> showSecondKeyboard = true
                "VS" -> showVsExclusive = true
                "CIFRAS" -> showChordSheet = true
                "PANIC" -> onPanic()
            }
        },
        onSettings = { showMenuSettings = true }
    )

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
        ChordSheetOverlay(onClose = { showChordSheet = false })
    }
    }
}

package com.tmteclas.app

import android.content.Context
import android.content.res.Configuration
import android.media.AudioManager
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tmteclas.app.stage.StageThemePalette
import com.tmteclas.app.stage.StageThemeType
import com.tmteclas.app.arranger.ArrangerTrack
import com.tmteclas.app.arranger.ArrangerTrackSettings
import com.tmteclas.app.arranger.ArrangerUiState
import com.tmteclas.app.arranger.ArrangementSection
import com.tmteclas.app.arranger.ArrangerSectionSettings
import com.tmteclas.app.arranger.GospelStyle
import com.tmteclas.app.stage.StageThemes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val presetBank: Int = -1,
    val presetProgram: Int = -1
)

data class AudioOutputOption(val id: Int, val stableKey: String, val label: String, val deviceType: Int)

private enum class ConfigSection(val label: String) {
    TIMBRES("TIMBRES"),
    AUDIO("ÁUDIO"),
    MIDI("MIDI"),
    GERAL("GERAL"),
    ABAS("ABAS")
}


private fun toneArtworkGlyph(name: String): String {
    val value = name.lowercase()
    return when {
        listOf("piano", "grand", "keys", "keyboard", "rhodes", "electric piano").any(value::contains) -> "🎹"
        listOf("guitar", "viol", "harp", "pluck").any(value::contains) -> "🎸"
        listOf("organ", "church", "hammond").any(value::contains) -> "🎹"
        listOf("drum", "percussion", "kit").any(value::contains) -> "🥁"
        listOf("string", "violin", "cello", "orchestra").any(value::contains) -> "🎻"
        listOf("brass", "trumpet", "sax", "trombone").any(value::contains) -> "🎺"
        listOf("flute", "woodwind", "clarinet").any(value::contains) -> "🪈"
        listOf("bass").any(value::contains) -> "🎸"
        listOf("pad", "ambient", "atmosphere").any(value::contains) -> "🌌"
        listOf("synth", "lead", "wave").any(value::contains) -> "🎛️"
        else -> "🎼"
    }
}

@Composable
private fun ChannelToneOledPicker(
    slot: Int,
    currentTone: LayerUiState?,
    toneLibrary: List<ImportedToneItem>,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    onDismiss: () -> Unit,
    onSelectTone: (ImportedToneItem) -> Unit
) {
    OledToneGallery(
        slot = slot,
        toneLibrary = toneLibrary,
        currentTone = currentTone,
        onImportSingleFile = onImportSingleFile,
        onImportFolder = onImportFolder,
        onDismiss = onDismiss,
        onAssign = onSelectTone
    )
}

private enum class SoundModuleFocus { NORMAL, KEYBOARD, CHANNELS }

@Composable
private fun OledModeCycleButton(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF102A35), Color(0xFF07131B), Color(0xFF101827))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.88f), RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                Modifier.size(5.dp).clip(CircleShape).background(accent)
            )
            Text(
                label,
                color = accent,
                fontSize = 7.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false
            )
            Text("↻", color = Color.White.copy(alpha = 0.82f), fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
    }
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
private fun ChannelLoadingIndicator(
    loadingState: androidx.compose.runtime.State<Boolean>?,
    palette: StageThemePalette
) {
    // O State é lido neste nó filho, não no composable da grade.
    if (loadingState?.value == true) {
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = palette.accentPrimary,
            trackColor = palette.border
        )
    }
}

@Composable
private fun ConsoleKnob(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    palette: StageThemePalette,
    size: Dp = 44.dp,
    valueText: String? = null,
    onLongPress: () -> Unit = {}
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
                }
                .pointerInput(onLongPress) {
                    detectTapGestures(onLongPress = { onLongPress() })
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = size.toPx() * 0.11f
                val pad = strokeWidth * 0.9f
                val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
                val topLeft = Offset(pad, pad)

                drawArc(
                    color = palette.border,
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

                // O Canvas pode ser medido temporariamente com dimensões muito pequenas
                // durante recomposição/alteração de layout. O raio do shader Android
                // precisa ser estritamente positivo, assim como o raio do círculo.
                val radius = ((this.size.minDimension / 2f) - strokeWidth * 1.45f)
                    .coerceAtLeast(0.5f)
                val gradientRadius = (radius * 1.4f).coerceAtLeast(0.5f)
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.surfaceElevated, palette.background),
                        center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                        radius = gradientRadius
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = palette.border,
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
            color = palette.textSecondary,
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
private fun WorkstationChannelKnob(
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    dialSize: Dp = 42.dp,
    onLongPress: () -> Unit = {},
    onTap: () -> Unit = {}
) {
    val clamped = value.coerceIn(0f, 1f)
    var displayedValue by remember { mutableFloatStateOf(clamped) }
    var pendingValue by remember { mutableFloatStateOf(clamped) }
    var dragging by remember { mutableStateOf(false) }
    val latestOnValueChange by androidx.compose.runtime.rememberUpdatedState(onValueChange)

    LaunchedEffect(clamped, dragging) {
        if (!dragging) {
            displayedValue = clamped
            pendingValue = clamped
        }
    }
    LaunchedEffect(dragging) {
        while (dragging) {
            delay(16)
            latestOnValueChange(pendingValue.coerceIn(0f, 1f))
        }
    }

    Box(
        modifier = modifier
            .size(dialSize)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        dragging = true
                        pendingValue = displayedValue
                    },
                    onDragEnd = {
                        dragging = false
                        latestOnValueChange(pendingValue.coerceIn(0f, 1f))
                    },
                    onDragCancel = {
                        dragging = false
                        latestOnValueChange(pendingValue.coerceIn(0f, 1f))
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val delta = -dragAmount.y / 190f
                    pendingValue = (pendingValue + delta).coerceIn(0f, 1f)
                    displayedValue = pendingValue
                }
            }
            .pointerInput(onLongPress, onTap) {
                detectTapGestures(onTap = { onTap() }, onLongPress = { onLongPress() })
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val stroke = size.minDimension * 0.105f
            val inset = stroke * 0.9f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val arcTopLeft = Offset(inset, inset)
            val led = if (enabled) Color(0xFF19C37D) else Color(0xFF46515A).copy(alpha = 0.48f)

            // Anel LED discreto; somente canais ligados recebem arco verde luminoso.
            drawArc(
                color = Color(0xFF46515A).copy(alpha = if (enabled) 0.62f else 0.30f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (enabled && displayedValue > 0.001f) {
                drawArc(
                    color = led.copy(alpha = 0.18f),
                    startAngle = 135f,
                    sweepAngle = 270f * displayedValue,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = stroke * 2.1f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = led,
                    startAngle = 135f,
                    sweepAngle = 270f * displayedValue,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }

            val radius = (size.minDimension / 2f) - stroke * 1.55f
            // Topo mate grafite, sem gradiente ou acabamento metálico.
            drawCircle(color = Color(0xFF101519), radius = radius, center = center)
            drawCircle(
                color = Color(0xFF303A42),
                radius = radius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            val angle = (135f + 270f * displayedValue) * (PI / 180.0)
            val inner = radius * 0.20f
            val outer = radius * 0.78f
            drawLine(
                color = if (enabled) Color(0xFF25B8E6) else Color(0xFF66717A),
                start = Offset(
                    center.x + (cos(angle) * inner).toFloat(),
                    center.y + (sin(angle) * inner).toFloat()
                ),
                end = Offset(
                    center.x + (cos(angle) * outer).toFloat(),
                    center.y + (sin(angle) * outer).toFloat()
                ),
                strokeWidth = (stroke * 0.62f).coerceAtLeast(2.dp.toPx()),
                cap = StrokeCap.Round
            )
        }
    }
}





@Composable
private fun VerticalConsoleFader(
    value: Float,
    onValueChange: (Float) -> Unit,
    accentColor: Color,
    palette: StageThemePalette,
    modifier: Modifier = Modifier,
    trackWidth: Dp = 34.dp
) {
    val clamped = value.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .width(trackWidth)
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
                    color = palette.border,
                    start = Offset(2.dp.toPx(), y),
                    end = Offset(trackX - 4.dp.toPx(), y),
                    strokeWidth = 1.2f
                )
                drawLine(
                    color = palette.textSecondary,
                    start = Offset(trackX + trackW + 4.dp.toPx(), y),
                    end = Offset(w - 2.dp.toPx(), y),
                    strokeWidth = 1.2f
                )
            }

            drawRoundRect(
                color = palette.background,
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
            val knobW = minOf(28.dp, trackWidth - 2.dp).toPx()
            val knobY = (padY + (usableH - fillH) - knobH / 2f).coerceIn(0f, h - knobH)
            val knobX = (w - knobW) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.textPrimary, palette.textSecondary, palette.surfaceElevated)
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
    accentColor: Color,
    palette: StageThemePalette,
    activeMidiNotes: Set<Int> = emptySet(),
    showLabels: Boolean = true,
    modifier: Modifier = Modifier,
    glideEnabled: Boolean = false
) {
    var glidePressedNote by remember { mutableIntStateOf(-1) }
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
            .background(palette.background)
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .then(
                if (glideEnabled) {
                    Modifier.pointerInput(startNote, whiteKeyCount, glideEnabled, onNoteOn, onNoteOff) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var pointerPosition = down.position
                            var activeNote: Int? = null
                            try {
                                do {
                                    val position = pointerPosition
                                    val keyWidth = size.width.toFloat() / whiteKeyCount.coerceAtLeast(1)
                                    val x = position.x.coerceIn(0f, size.width.toFloat() - 1f)
                                    val y = position.y.coerceIn(0f, size.height.toFloat() - 1f)
                                    val whiteIndex = (x / keyWidth).toInt().coerceIn(0, whiteKeyCount - 1)
                                    val degree = whiteIndex % 7
                                    val octave = whiteIndex / 7
                                    val blackStart = whiteIndex * keyWidth + keyWidth * 0.42f
                                    val hitBlack = y <= size.height * 0.58f &&
                                        degree in blackAfter &&
                                        whiteIndex < whiteKeyCount - 1 &&
                                        x >= blackStart
                                    val nextNote = if (hitBlack) {
                                        startNote + octave * 12 + whiteOffsets[degree] + 1
                                    } else {
                                        startNote + octave * 12 + whiteOffsets[degree]
                                    }
                                    if (nextNote != activeNote) {
                                        activeNote?.let(onNoteOff)
                                        activeNote = nextNote
                                        glidePressedNote = nextNote
                                        onNoteOn(nextNote, if (hitBlack) 114 else 112)
                                    }
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    change.consume()
                                    if (!change.pressed) break
                                    pointerPosition = change.position
                                } while (true)
                            } finally {
                                activeNote?.let(onNoteOff)
                                glidePressedNote = -1
                            }
                        }
                    }
                } else Modifier
            )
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
                            if (pressed || glidePressedNote == midiNote || midiNote in activeMidiNotes) accentColor.copy(alpha = 0.55f)
                            else Color(0xFFF1F5F9)
                        )
                        .then(
                            if (!glideEnabled) Modifier.pointerInput(midiNote) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    pressed = true
                                    onNoteOn(midiNote, 112)
                                    try {
                                        waitForUpOrCancellation()
                                    } finally {
                                        if (pressed) {
                                            pressed = false
                                            onNoteOff(midiNote)
                                        }
                                    }
                                }
                            } else Modifier
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        if (keyFormat == KeyFormat.STAGE_LED && (pressed || midiNote in activeMidiNotes)) {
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
                                    if (pressed || glidePressedNote == midiNote || midiNote in activeMidiNotes) accentColor
                                    else palette.surfaceElevated
                                )
                                .border(
                                    1.dp,
                                    if (keyFormat == KeyFormat.STAGE_LED) accentColor.copy(alpha = 0.65f) else palette.border,
                                    blackShape
                                )
                                .then(
                                    if (!glideEnabled) Modifier.pointerInput(midiNote) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            pressed = true
                                            onNoteOn(midiNote, 114)
                                            try {
                                                waitForUpOrCancellation()
                                            } finally {
                                                if (pressed) {
                                                    pressed = false
                                                    onNoteOff(midiNote)
                                                }
                                            }
                                        }
                                    } else Modifier
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondIndependentKeyboardModal(
    palette: StageThemePalette,
    toneLibrary: List<ImportedToneItem>,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    onTriggerIndependentNote: (Int, Int, String) -> Unit,
    onReleaseIndependentNote: (Int) -> Unit,
    onSelectIndependentTone: (ImportedToneItem?) -> Unit,
    onChangeIndependentVolume: (Float) -> Unit,
    onRequestMidiLearn: (String, Int) -> Unit,
    onChangeIndependentSustain: (Boolean) -> Unit,
    onChangeIndependentPitchBend: (Float) -> Unit,
    onChangeIndependentRelease: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val secondKeyboardPrefs = remember(context) {
        context.getSharedPreferences("tmteclas_second_keyboard", Context.MODE_PRIVATE)
    }
    var selectedToneName by remember(secondKeyboardPrefs) {
        mutableStateOf(secondKeyboardPrefs.getString("tone_name", "Synth Lead Independente") ?: "Synth Lead Independente")
    }
    var selectedToneFormat by remember(secondKeyboardPrefs) {
        mutableStateOf(secondKeyboardPrefs.getString("tone_format", "INT") ?: "INT")
    }
    val savedIndependentTonePath = remember(secondKeyboardPrefs) {
        secondKeyboardPrefs.getString("tone_path", "") ?: ""
    }
    val savedIndependentToneBank = remember(secondKeyboardPrefs) {
        secondKeyboardPrefs.getInt("tone_bank", -1)
    }
    val savedIndependentToneProgram = remember(secondKeyboardPrefs) {
        secondKeyboardPrefs.getInt("tone_program", -1)
    }
    var showTonePicker by remember { mutableStateOf(false) }
    var showImportThemeMenu by remember { mutableStateOf(false) }
    var fixedNote by remember(secondKeyboardPrefs) { mutableStateOf(secondKeyboardPrefs.getBoolean("fixed_note", false)) }
    var latchedNote by remember { mutableIntStateOf(-1) }
    var transposeSemitones by remember(secondKeyboardPrefs) { mutableIntStateOf(secondKeyboardPrefs.getInt("transpose_semitones", 0).coerceIn(-12, 12)) }

    var vol by remember(secondKeyboardPrefs) { mutableFloatStateOf(secondKeyboardPrefs.getFloat("volume", 0.85f).coerceIn(0f, 1f)) }
    var sustainDown by remember { mutableStateOf(false) }
    var pitchBend by remember { mutableFloatStateOf(0f) }
    var releaseSeconds by remember(secondKeyboardPrefs) { mutableFloatStateOf(secondKeyboardPrefs.getFloat("release_seconds", 0f).coerceIn(0f, 5f)) }
    var pan by remember { mutableFloatStateOf(0.50f) }
    var cutoff by remember { mutableFloatStateOf(0.80f) }
    var reverb by remember { mutableFloatStateOf(0.35f) }
    var delay by remember { mutableFloatStateOf(0.20f) }
    var chorus by remember { mutableFloatStateOf(0.18f) }

    var octaveShift by remember(secondKeyboardPrefs) { mutableIntStateOf(secondKeyboardPrefs.getInt("octave_shift", 0).coerceIn(-2, 2)) }
    var keyHeightDp by remember(secondKeyboardPrefs) { mutableIntStateOf(secondKeyboardPrefs.getInt("key_height_dp", 148).coerceIn(80, 240)) }
    var whiteKeyCount by remember(secondKeyboardPrefs) { mutableIntStateOf(secondKeyboardPrefs.getInt("white_key_count", 7).coerceIn(7, 49).let { saved -> if (saved in setOf(7, 14, 21, 28, 35, 42, 49)) saved else 7 }) }
    var keyboardOffsetX by remember(secondKeyboardPrefs) {
        mutableFloatStateOf(secondKeyboardPrefs.getFloat("position_x_dp", 0f))
    }
    var keyboardOffsetY by remember(secondKeyboardPrefs) {
        mutableFloatStateOf(secondKeyboardPrefs.getFloat("position_y_dp", 0f))
    }
    var keyboardMoveMode by remember { mutableStateOf(false) }
    val screenConfiguration = LocalConfiguration.current
    val isLandscape = screenConfiguration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val density = LocalDensity.current.density
    val maxKeyboardOffsetX = (screenConfiguration.screenWidthDp * 0.35f).coerceAtLeast(48f)
    val maxKeyboardOffsetY = (screenConfiguration.screenHeightDp * 0.30f).coerceAtLeast(80f)
    LaunchedEffect(screenConfiguration.screenWidthDp, screenConfiguration.screenHeightDp) {
        keyboardOffsetX = keyboardOffsetX.coerceIn(-maxKeyboardOffsetX, maxKeyboardOffsetX)
        keyboardOffsetY = keyboardOffsetY.coerceIn(-maxKeyboardOffsetY, maxKeyboardOffsetY)
    }
    var keyFormat by remember(secondKeyboardPrefs) {
        mutableStateOf(runCatching {
            KeyFormat.valueOf(secondKeyboardPrefs.getString("key_format", KeyFormat.STAGE_LED.name) ?: KeyFormat.STAGE_LED.name)
        }.getOrDefault(KeyFormat.STAGE_LED))
    }

    // Com 49 teclas brancas, iniciar em C2 mantém toda a extensão dentro do MIDI 0–127.
    val startNote = if (whiteKeyCount >= 49) (36 + octaveShift * 12).coerceIn(12, 36) else (48 + octaveShift * 12).coerceIn(24, 84)
    fun adjustedNote(note: Int) = (note + transposeSemitones).coerceIn(0, 127)

    LaunchedEffect(vol, releaseSeconds, octaveShift, keyHeightDp, whiteKeyCount, keyFormat, keyboardOffsetX, keyboardOffsetY, transposeSemitones, fixedNote) {
        secondKeyboardPrefs.edit()
            .putFloat("volume", vol)
            .putFloat("release_seconds", releaseSeconds)
            .putInt("transpose_semitones", transposeSemitones)
            .putBoolean("fixed_note", fixedNote)
            .putInt("octave_shift", octaveShift)
            .putInt("key_height_dp", keyHeightDp)
            .putInt("white_key_count", whiteKeyCount)
            .putFloat("position_x_dp", keyboardOffsetX)
            .putFloat("position_y_dp", keyboardOffsetY)
            .putString("key_format", keyFormat.name)
            .apply()
    }
    val sf2ToneOptions = remember(toneLibrary) { toneLibrary.filter { it.format.startsWith("SF2", ignoreCase = true) } }
    LaunchedEffect(toneLibrary) {
        if (toneLibrary.isEmpty()) return@LaunchedEffect
        val restoredTone = savedIndependentTonePath
            .takeIf { it.isNotBlank() }
            ?.let { path ->
                toneLibrary.firstOrNull {
                    it.internalPath == path &&
                        (savedIndependentToneBank < 0 ||
                            (it.bank == savedIndependentToneBank && it.program == savedIndependentToneProgram))
                } ?: toneLibrary.firstOrNull { it.internalPath == path }
            }
        if (restoredTone != null) {
            selectedToneName = restoredTone.displayName
            selectedToneFormat = restoredTone.format
            secondKeyboardPrefs.edit()
                .putString("tone_name", restoredTone.displayName)
                .putString("tone_format", restoredTone.format)
                .putInt("tone_bank", restoredTone.bank)
                .putInt("tone_program", restoredTone.program)
                .apply()
            onSelectIndependentTone(restoredTone)
        } else {
            // Sem caminho salvo (ou arquivo removido): usar o timbre interno,
            // nunca selecionar automaticamente o primeiro item da biblioteca.
            if (savedIndependentTonePath.isNotBlank()) {
                secondKeyboardPrefs.edit()
                    .putString("tone_path", "")
                    .putString("tone_name", "Synth Lead Independente")
                    .putString("tone_format", "INT")
                    .putInt("tone_bank", -1)
                    .putInt("tone_program", -1)
                    .apply()
                selectedToneName = "Synth Lead Independente"
                selectedToneFormat = "INT"
            }
            onSelectIndependentTone(null)
        }
    }
    LaunchedEffect(vol) { onChangeIndependentVolume(vol) }
    LaunchedEffect(sustainDown) { onChangeIndependentSustain(sustainDown) }
    LaunchedEffect(pitchBend) { onChangeIndependentPitchBend(pitchBend) }
    LaunchedEffect(releaseSeconds) { onChangeIndependentRelease(releaseSeconds) }
    DisposableEffect(Unit) {
        onDispose {
            onChangeIndependentSustain(false)
            onChangeIndependentPitchBend(0f)
            if (latchedNote >= 0) onReleaseIndependentNote(latchedNote)
        }
    }

    // Ao abrir a biblioteca, removemos temporariamente a janela do teclado.
    // Assim nunca existem dois Dialogs competindo pela janela/foco do Android.
    if (!showTonePicker) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.84f))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accentPrimary.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.25f),
                        radius = size.minDimension * 0.65f
                    ),
                    radius = size.minDimension * 0.65f,
                    center = Offset(size.width * 0.22f, size.height * 0.25f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accentPrimary.copy(alpha = 0.16f), Color.Transparent),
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
                        color = palette.accentPrimary.copy(alpha = 0.12f),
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
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.background, palette.surface, palette.surfaceElevated, palette.background
                            )
                        )
                    )
                    .border(1.dp, palette.accentPrimary.copy(alpha = 0.55f), RoundedCornerShape(0.dp))
                    .then(if (isLandscape) Modifier else Modifier.verticalScroll(rememberScrollState()))
                    .padding(horizontal = 6.dp, vertical = if (isLandscape) 4.dp else 6.dp),
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 3.dp else 7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface.copy(alpha = 0.96f))
                        .border(1.dp, palette.accentPrimary.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(start = 11.dp, end = 5.dp, top = if (isLandscape) 3.dp else 7.dp, bottom = if (isLandscape) 3.dp else 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Mini display OLED do timbre atualmente carregado.
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF07131C), Color(0xFF03070B))))
                            .clickable { showTonePicker = true }
                            .border(1.dp, Color(0xFF22D3EE).copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(toneArtworkGlyph(selectedToneName), fontSize = 21.sp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF22C55E)))
                                Text("SEGUNDO TECLADO • SEM MIDI", color = Color(0xFF67E8F9),
                                    fontWeight = FontWeight.Black, fontSize = 7.sp, maxLines = 1, softWrap = false)
                            }
                            Text(selectedToneName, color = Color.White, fontSize = 11.sp,
                                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (selectedToneFormat == "INT") "TIMBRE INTERNO" else selectedToneFormat,
                                color = Color(0xFF94A3B8), fontSize = 7.sp, maxLines = 1)
                        }
                    }
                    IconButton(modifier = Modifier.size(34.dp).expandOnPress(), onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar Segundo Teclado", tint = palette.textPrimary)
                    }
                }



                Card(
                    colors = CardDefaults.cardColors(containerColor = palette.surface.copy(alpha = 0.94f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().then(if (isLandscape) Modifier.height(76.dp) else Modifier)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = if (isLandscape) 8.dp else 5.dp, vertical = if (isLandscape) 2.dp else 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 5.dp else 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(0.82f), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            ConsoleKnob(label = "VOL", value = vol, accentColor = palette.accentPrimary,
                                palette = palette, size = if (isLandscape) 34.dp else 42.dp, valueText = "${(vol * 100).roundToInt()}%",
                                onValueChange = { vol = it },
                                onLongPress = { onRequestMidiLearn("SECOND_KEYBOARD_VOL", 8) })
                        }
                        Column(Modifier.weight(0.82f), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            ConsoleKnob(label = "REL", value = (releaseSeconds / 5f).coerceIn(0f, 1f),
                                accentColor = palette.accentPrimary, palette = palette, size = if (isLandscape) 28.dp else 34.dp,
                                valueText = if (releaseSeconds <= 0.001f) "AUTO" else String.format(java.util.Locale.US, "%.2fs", releaseSeconds),
                                onValueChange = { releaseSeconds = if (it <= 0.01f) 0f else (it * 5f).coerceIn(0.05f, 5f) })
                        }
                        Box(Modifier.weight(1.05f).clip(RoundedCornerShape(8.dp))
                            .background(if (sustainDown) palette.accentActive else palette.surfaceElevated)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .clickable { sustainDown = !sustainDown }
                            .padding(horizontal = 2.dp, vertical = if (isLandscape) 5.dp else 12.dp), contentAlignment = Alignment.Center) {
                            Text(if (sustainDown) "SUSTAIN ON" else "SUSTAIN", color = if (sustainDown) Color.Black else palette.textPrimary,
                                fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                        Column(Modifier.weight(1.25f), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("BEND", color = palette.textSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                listOf(-2f, 0f, 2f).forEach { bend ->
                                    Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp))
                                        .background(if (pitchBend == bend) palette.accentPrimary else palette.surfaceElevated)
                                        .clickable { pitchBend = bend }.padding(vertical = if (isLandscape) 4.dp else 10.dp),
                                        contentAlignment = Alignment.Center) {
                                        Text(when (bend) { -2f -> "−"; 0f -> "0"; else -> "+" },
                                            color = if (pitchBend == bend) Color.White else palette.textPrimary,
                                            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                        Box(Modifier.weight(1.55f)) {
                            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .background(palette.surfaceElevated)
                                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                                .clickable { showImportThemeMenu = true }
                                .padding(horizontal = 4.dp, vertical = if (isLandscape) 7.dp else 12.dp),
                                contentAlignment = Alignment.Center) {
                                Text("Importar / Temas", color = palette.textSecondary, fontWeight = FontWeight.Bold,
                                    fontSize = if (isLandscape) 8.sp else 9.sp, maxLines = 1, softWrap = false)
                            }
                            DropdownMenu(expanded = showImportThemeMenu, onDismissRequest = { showImportThemeMenu = false }) {
                                DropdownMenuItem(text = { Text("Importar Arquivo") }, onClick = { showImportThemeMenu = false; onImportSingleFile() })
                                DropdownMenuItem(text = { Text("Importar Pasta") }, onClick = { showImportThemeMenu = false; onImportFolder() })
                                DropdownMenuItem(text = { Text("Formato visual do teclado") }, onClick = { showImportThemeMenu = false })
                                KeyFormat.entries.forEach { fmt ->
                                    DropdownMenuItem(text = { Text("${if (keyFormat == fmt) "✓ " else ""}${fmt.label}") },
                                        onClick = { keyFormat = fmt; showImportThemeMenu = false })
                                }
                                DropdownMenuItem(text = { Text(if (keyboardMoveMode) "Concluir movimento" else "Mover teclado") },
                                    onClick = { keyboardMoveMode = !keyboardMoveMode; showImportThemeMenu = false })
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().then(if (isLandscape) Modifier.weight(1f) else Modifier).padding(top = if (isLandscape) 0.dp else 2.dp, bottom = if (isLandscape) 0.dp else 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 1.dp else 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("TECLAS", color = palette.textSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        listOf(7, 14, 21, 28, 35, 42, 49).forEach { count ->
                            Box(
                                modifier = Modifier.weight(1f)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (whiteKeyCount == count) palette.accentPrimary else palette.surfaceElevated)
                                    .border(1.dp, if (whiteKeyCount == count) palette.accentPrimary else palette.border, RoundedCornerShape(5.dp))
                                    .clickable { whiteKeyCount = count }
                                    .padding(vertical = if (isLandscape) 3.dp else 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(count.toString(), color = if (whiteKeyCount == count) Color.White else palette.textPrimary,
                                    fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                    if (keyboardMoveMode) {
                        Text(
                            text = "TOQUE E ARRASTE O TECLADO PARA POSICIONAR",
                            color = palette.accentPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().then(if (isLandscape) Modifier.weight(1f) else Modifier.height((keyHeightDp - 10).coerceAtLeast(70).dp + 12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        CustomizablePianoKeyboard(
                            onNoteOn = { note, vel ->
                                val outputNote = adjustedNote(note)
                                val scaledVel = (vel * vol).roundToInt().coerceIn(1, 127)
                                if (fixedNote) {
                                    if (latchedNote >= 0 && latchedNote != outputNote) onReleaseIndependentNote(latchedNote)
                                    latchedNote = outputNote
                                }
                                onTriggerIndependentNote(outputNote, scaledVel, selectedToneName)
                            },
                            onNoteOff = { note ->
                                val outputNote = adjustedNote(note)
                                if (!fixedNote) onReleaseIndependentNote(outputNote)
                            },
                            height = if (isLandscape) (screenConfiguration.screenHeightDp - 175).coerceIn(100, 220).dp else (keyHeightDp - 10).coerceAtLeast(70).dp,
                            startNote = startNote,
                            whiteKeyCount = whiteKeyCount,
                            keyFormat = keyFormat,
                            accentColor = palette.accentPrimary,
                            palette = palette,
                            glideEnabled = true,
                            modifier = Modifier
                                .pointerInput(keyboardMoveMode, maxKeyboardOffsetX, maxKeyboardOffsetY) {
                                    if (keyboardMoveMode) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            keyboardOffsetX = (keyboardOffsetX + dragAmount.x / density)
                                                .coerceIn(-maxKeyboardOffsetX, maxKeyboardOffsetX)
                                            keyboardOffsetY = (keyboardOffsetY + dragAmount.y / density)
                                                .coerceIn(-maxKeyboardOffsetY, maxKeyboardOffsetY)
                                        }
                                    }
                                }
                                .fillMaxWidth()
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().then(if (isLandscape) Modifier.height(38.dp) else Modifier)
                        .clip(RoundedCornerShape(9.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                        .padding(horizontal = 5.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(palette.surfaceElevated)
                        .clickable { octaveShift = (octaveShift - 1).coerceIn(-2, 2) }.padding(vertical = if (isLandscape) 3.dp else 8.dp),
                        contentAlignment = Alignment.Center) {
                        Text("−1 OIT", color = palette.textPrimary, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(palette.surfaceElevated)
                        .clickable { octaveShift = (octaveShift + 1).coerceIn(-2, 2) }.padding(vertical = if (isLandscape) 3.dp else 8.dp),
                        contentAlignment = Alignment.Center) {
                        Text("+1 OIT", color = palette.textPrimary, fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Column(Modifier.weight(1.55f), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("TRANSPOSE", color = palette.textSecondary, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("−", Modifier.clickable { transposeSemitones = (transposeSemitones - 1).coerceIn(-12, 12) },
                                color = palette.accentPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(transposeSemitones.toString(), color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text("+", Modifier.clickable { transposeSemitones = (transposeSemitones + 1).coerceIn(-12, 12) },
                                color = palette.accentPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(Modifier.weight(1.35f).clip(RoundedCornerShape(6.dp))
                        .background(if (fixedNote) palette.accentActive else palette.surfaceElevated)
                        .clickable {
                            fixedNote = !fixedNote
                            if (!fixedNote && latchedNote >= 0) {
                                onReleaseIndependentNote(latchedNote)
                                latchedNote = -1
                            }
                        }.padding(vertical = if (isLandscape) 3.dp else 8.dp), contentAlignment = Alignment.Center) {
                        Text(if (fixedNote) "NOTA FIXA ON" else "FIXAR NOTA",
                            color = if (fixedNote) Color.Black else palette.textPrimary,
                            fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
   
 }
    }

    // A biblioteca ocupa a janela enquanto o teclado fica temporariamente oculto.
    // Fechar ou selecionar um preset encerra a galeria e restaura o Segundo Teclado.
    // A galeria é o mesmo componente oficial usado nos demais módulos.
    // Evita empilhar Dialogs e conflitos de janela/medidas ao abrir a biblioteca.
    if (showTonePicker) {
        OledToneGallery(
            slot = 8,
            toneLibrary = toneLibrary,
            currentTone = null,
            onImportSingleFile = onImportSingleFile,
            onImportFolder = onImportFolder,
            onDismiss = { showTonePicker = false },
            onAssign = { tone ->
                selectedToneName = tone.displayName
                selectedToneFormat = tone.format
                secondKeyboardPrefs.edit()
                    .putString("tone_path", tone.internalPath)
                    .putString("tone_name", tone.displayName)
                    .putString("tone_format", tone.format)
                    .putInt("tone_bank", tone.bank)
                    .putInt("tone_program", tone.program)
                    .apply()
                onSelectIndependentTone(tone)
                showTonePicker = false
            },
            preferredTonePath = savedIndependentTonePath,
            preferredToneBank = savedIndependentToneBank,
            preferredToneProgram = savedIndependentToneProgram
        )
    }
}

@Composable
private fun TmTimbresConfigSheet(
    palette: StageThemePalette,
    activeSection: ConfigSection,
    onSelectSection: (ConfigSection) -> Unit,
    activeSlot: LayerUiState,
    toneLibrary: List<ImportedToneItem>,
    importProgress: ImportProgressState,
    selectedTheme: StageThemeType,
    onCycleTheme: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onPanic: () -> Unit,
    keyboardFormat: KeyFormat,
    keyboardWhiteKeys: Int,
    keyboardHeightDp: Int,
    keyboardOctaveShift: Int,
    onKeyboardFormat: (KeyFormat) -> Unit,
    onKeyboardWhiteKeys: (Int) -> Unit,
    onKeyboardHeight: (Int) -> Unit,
    onKeyboardOctaveShift: (Int) -> Unit,
    midiStatus: String,
    availableMidiDevices: List<MidiDeviceOption>,
    lastMidiEvent: LastMidiEvent?,
    midiPortDiagnostics: String,
    masterVolume: Float,
    layers: List<LayerUiState>,
    soloedSlot: Int,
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
    audioOutputs: List<AudioOutputOption>,
    selectedAudioOutputKey: String,
    audioRouteStatus: String,
    onSelectAudioOutput: (AudioOutputOption) -> Unit,
    audioBufferBursts: Int,
    audioMaxVoices: Int,
    onAudioBufferBursts: (Int) -> Unit,
    onAudioMaxVoices: (Int) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var selectedAction by remember(learnTargetAction) { mutableStateOf(learnTargetAction) }
    var selectedTargetSlot by remember(learnTargetSlot) { mutableIntStateOf(learnTargetSlot) }
    var lastTappedToneId by remember { mutableStateOf<String?>(null) }
    var lastToneTapAt by remember { mutableStateOf(0L) }
    var expandMidiSection by remember { mutableStateOf(true) }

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

    var audioSampleRate by remember { mutableIntStateOf(0) }
    var audioBufferFrames by remember { mutableIntStateOf(0) }
    var audioSharingMode by remember { mutableIntStateOf(-1) }
    var audioEngineRunning by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            if (AudioBridge.nativeLoaded) {
                audioSampleRate = runCatching { AudioBridge.nativeGetSampleRate() }.getOrDefault(0)
                audioBufferFrames = runCatching { AudioBridge.nativeGetBufferSizeInFrames() }.getOrDefault(0)
                audioSharingMode = runCatching { AudioBridge.nativeGetSharingMode() }.getOrDefault(-1)
                audioEngineRunning = runCatching { AudioBridge.nativeIsRunning() }.getOrDefault(false)
            }
            kotlinx.coroutines.delay(1000)
        }
    }

    val actions = listOf("SLOT_VOL", "SLOT_TOGGLE", "SLOT_SEMITONE", "MASTER_VOL", "SUSTAIN", "PANIC")

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val landscapeGridColumns = if (LocalConfiguration.current.screenWidthDp >= 700) 3 else 2
    // Apenas SoundFonts com presets podem ser atribuídos ao motor atual.
    // WAV continua armazenado, mas não aparece como opção de instrumento até existir reprodução WAV.
    val allLibraryTones = remember(toneLibrary) {
        toneLibrary.filter {
            it.format.startsWith("SF2", ignoreCase = true) || it.format.startsWith("WAV", ignoreCase = true)
        }.sortedWith(
            compareBy<ImportedToneItem> { it.displayName.lowercase() }
                .thenBy { it.sourceName.lowercase() }
                .thenBy { it.bank }
                .thenBy { it.program }
        )
    }
    var expandedSoundFontPath by remember { mutableStateOf<String?>(null) }
    val soundFontItems = remember(allLibraryTones) { allLibraryTones.filter { it.format.startsWith("SF2", ignoreCase = true) } }
    val wavItems = remember(allLibraryTones) { allLibraryTones.filter { it.format.startsWith("WAV", ignoreCase = true) } }
    val soundFontGroups = remember(soundFontItems) { soundFontItems.groupBy { it.internalPath } }
    val visibleLibraryTones = remember(soundFontGroups, soundFontItems, wavItems, expandedSoundFontPath) { if (expandedSoundFontPath != null) {
        val selectedGroup = expandedSoundFontPath?.let { soundFontGroups[it] }.orEmpty()
        val first = selectedGroup.firstOrNull()
        if (first == null) soundFontItems else listOf(
            first.copy(
                id = "group:" + first.internalPath,
                displayName = "← " + first.sourceName.ifBlank { first.displayName },
                format = "VOLTAR • " + selectedGroup.size + " instrumentos",
                bank = -2,
                program = -2
            )
        ) + selectedGroup
    } else {
        (soundFontGroups.values.map { group ->
            val first = group.first()
            if (group.size > 1) first.copy(
                id = "group:" + first.internalPath,
                displayName = first.sourceName.ifBlank { first.displayName },
                format = "SF2 • " + group.size + " instrumentos",
                bank = -2,
                program = -2
            ) else first
        } + wavItems).sortedBy { it.displayName.lowercase() }
    } }
    fun handleLibraryToneTap(tone: ImportedToneItem) {
        val now = android.os.SystemClock.uptimeMillis()
        if (lastTappedToneId == tone.id && now - lastToneTapAt <= 360L) {
            lastTappedToneId = null
            lastToneTapAt = 0L
            onClose()
        } else {
            onSelectToneForSlot(activeSlot.index, tone)
            lastTappedToneId = tone.id
            lastToneTapAt = now
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF03070C)),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxSize()
            .safeDrawingPadding()
            .border(
                1.5.dp,
                Brush.linearGradient(listOf(Color(0xFF43E8FF), Color(0xFF176B8C), Color(0xFF8B5CF6), Color(0xFF43E8FF))),
                RoundedCornerShape(22.dp)
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF08121C), Color(0xFF03070C), Color(0xFF0B1420))))
                .animateContentSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(Modifier.widthIn(min = 70.dp)) {
                    Text("TM CONFIG", color = Color(0xFF67E8F9), fontWeight = FontWeight.Black,
                        fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("SOUND CONTROL • OLED", color = Color(0xFF71899A), fontWeight = FontWeight.Bold,
                        fontSize = 5.sp, maxLines = 1, softWrap = false)
                }
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    ConfigSection.entries.forEach { sec ->
                        val active = activeSection == sec
                        Box(Modifier.clip(RoundedCornerShape(8.dp))
                            .background(Brush.linearGradient(
                                if (active) listOf(Color(0xFF176477), Color(0xFF082B38))
                                else listOf(Color(0xFF1A2634), Color(0xFF0A111A))
                            ))
                            .border(1.dp, if (active) Color(0xFF42E8FF) else Color(0xFF26394A), RoundedCornerShape(8.dp))
                            .clickable { onSelectSection(sec) }.padding(horizontal = 7.dp, vertical = 7.dp)) {
                            Text(sec.label, color = if (active) Color.White else Color(0xFF9FB2C1),
                                fontWeight = FontWeight.Black, fontSize = 8.sp, maxLines = 1, softWrap = false)
                        }
                    }
                }
                Row(
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF263647), Color(0xFF101923))))
                        .border(1.dp, Color(0xFF36556A), RoundedCornerShape(8.dp))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 7.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar Biblioteca de Timbres",
                        tint = palette.textPrimary, modifier = Modifier.size(15.dp))
                    Text("FECHAR", color = palette.textPrimary, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (activeSection == ConfigSection.TIMBRES) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).background(palette.accentPrimary)
                        .clickable(onClick = onImportSingleFile).padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = palette.background, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("IMPORTAR SF2 / WAV", color = palette.background, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Row(Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).background(palette.accentActive)
                        .clickable(onClick = onImportFolder).padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = palette.background, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("IMPORTAR PASTA", color = palette.background, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
                        .background(palette.background).padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("TESTE: ${if (ToneSelectionBenchmark.enabled) "ON" else "OFF"}",
                        color = if (ToneSelectionBenchmark.enabled) palette.accentActive else palette.textSecondary,
                        fontSize = 8.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.clickable { ToneSelectionBenchmark.enabled = !ToneSelectionBenchmark.enabled })
                    Text("CLiques: ${ToneSelectionBenchmark.count()}",
                        color = palette.textPrimary, fontSize = 8.sp, modifier = Modifier.weight(1f))
                    Text("COPIAR RELATÓRIO", color = palette.accentActive, fontSize = 7.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.clickable {
                            val manager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
                            val memory = android.app.ActivityManager.MemoryInfo()
                            manager?.getMemoryInfo(memory)
                            val report = ToneSelectionBenchmark.report(
                                android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL,
                                android.os.Build.VERSION.RELEASE,
                                memory.availMem / (1024L * 1024L)
                            )
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Benchmark de timbres", report))
                            android.widget.Toast.makeText(context, "Relatório copiado", android.widget.Toast.LENGTH_SHORT).show()
                        })
                    Text("LIMPAR", color = palette.textSecondary, fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { ToneSelectionBenchmark.clear() })
                }
                if (importProgress.isImporting || importProgress.statusSummary.isNotBlank()) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(palette.background).padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(if (importProgress.isImporting) "IMPORTANDO TIMBRES" else "BIBLIOTECA LOCAL",
                            color = palette.accentActive, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                        Text(importProgress.currentLabel.ifBlank { importProgress.statusSummary },
                            color = palette.textPrimary, fontSize = 8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (importProgress.isImporting) LinearProgressIndicator(
                            progress = {
                                if (importProgress.totalFound > 0)
                                    (importProgress.processedCount.toFloat() / importProgress.totalFound.toFloat()).coerceIn(0f, 1f)
                                else 0.35f
                            },
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            color = palette.accentActive,
                            trackColor = palette.surfaceElevated
                        )
                        if (importProgress.totalFound > 0) Text(
                            "${importProgress.processedCount.coerceAtMost(importProgress.totalFound)}/${importProgress.totalFound} • ${importProgress.statusSummary}",
                            color = palette.textSecondary, fontSize = 7.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            when (activeSection) {
                ConfigSection.TIMBRES -> {
                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        // Grade adaptável: mini cartões lado a lado em retrato e paisagem.
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(minSize = 108.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(start = 1.dp, end = 1.dp, top = 2.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (allLibraryTones.isEmpty()) {
                            item(key = "library-empty") {
                                Text("Importe arquivos SF2 ou WAV. SF2 pode ser atribuído aos slots; WAV fica armazenado na biblioteca.",
                                    color = palette.textSecondary, fontSize = 9.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp))
                            }
                        }
                        gridItems(visibleLibraryTones, key = { it.id }) { item ->
                            val isSoundFontGroup = item.bank == -2 && item.program == -2
                            val selected = !isSoundFontGroup && activeSlot.soundPath == item.internalPath &&
                                activeSlot.soundName == "${item.displayName} (${item.format})"
                            Column(
                                modifier = Modifier.fillMaxWidth()
                                    .height(94.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) Color(0xFF102B35)
                                        else if (isSoundFontGroup) Color(0xFF172337)
                                        else Color(0xFF0A151E)
                                    )
                                    .border(
                                        if (selected) 1.5.dp else 1.dp,
                                        when {
                                            selected -> Color(0xFF22D3EE)
                                            isSoundFontGroup -> Color(0xFFB78BFA).copy(alpha = 0.75f)
                                            else -> Color(0xFF254653)
                                        },
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        if (isSoundFontGroup) {
                                            expandedSoundFontPath = if (expandedSoundFontPath == item.internalPath) null else item.internalPath
                                            lastTappedToneId = null
                                        } else if (item.format.startsWith("SF2", ignoreCase = true)) {
                                            handleLibraryToneTap(item)
                                        }
                                    }
                                    .padding(horizontal = 5.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        if (isSoundFontGroup) "PASTA SF2" else if (item.format.startsWith("WAV", ignoreCase = true)) "WAV" else "SF2",
                                        color = if (isSoundFontGroup) Color(0xFFD8B4FE) else Color(0xFF67E8F9),
                                        fontSize = 6.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                    Box(Modifier.size(5.dp).clip(CircleShape)
                                        .background(if (selected) Color(0xFF22C55E) else if (isSoundFontGroup) Color(0xFFA78BFA) else Color(0xFF22D3EE))
                                    )
                                }
                                if (isSoundFontGroup) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = "Pasta de timbres",
                                        tint = Color(0xFFD8B4FE), modifier = Modifier.size(23.dp))
                                } else {
                                    Text(toneArtworkGlyph(item.displayName), fontSize = 19.sp, maxLines = 1)
                                }
                                Text(
                                    item.displayName,
                                    color = Color(0xFFF1F8FC),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 8.sp,
                                    lineHeight = 9.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    when {
                                        isSoundFontGroup -> "${soundFontGroups[item.internalPath]?.size ?: 0} TIMBRES • ABRIR"
                                        item.format.startsWith("WAV", ignoreCase = true) -> "ARQUIVADO"
                                        selected -> "ATIVO • B${item.bank} P${item.program}"
                                        else -> "B${item.bank} • P${item.program}"
                                    },
                                    color = if (selected) Color(0xFF4ADE80) else Color(0xFF82A6B2),
                                    fontSize = 5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                ConfigSection.MIDI -> {
                    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surface)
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
                                color = palette.accentPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                if (expandMidiSection) "▼ Fechar" else "▶ Abrir",
                                color = palette.textSecondary,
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
                                        .background(if (active) palette.accentPrimary else palette.surfaceElevated)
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
                                        color = if (active) palette.background else palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 220.dp)
                                    )
                                }
                            }
                            IconButton(onClick = onRescanMidi, modifier = Modifier.size(28.dp).expandOnPress()) {
                                Icon(Icons.Default.Refresh, contentDescription = "Rescanear MIDI", tint = palette.accentPrimary)
                            }
                        }

                        }

                        Text("MIDI OUT • ENVIO PARA EQUIPAMENTO EXTERNO", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Text("CANAL MIDI ${midiOutChannel + 1}", color = palette.textSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (ch in 0..15) {
                                val active = midiOutChannel == ch
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(5.dp))
                                        .background(if (active) palette.accentPrimary else palette.surfaceElevated)
                                        .clickable { midiOutChannel = ch }
                                        .padding(horizontal = 7.dp, vertical = 5.dp)
                                ) {
                                    Text("${ch + 1}", color = if (active) palette.background else palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("BANK $midiOutBank", color = palette.textPrimary, fontSize = 9.sp)
                            Box(Modifier.clip(RoundedCornerShape(5.dp)).background(palette.surfaceElevated).clickable { midiOutBank = (midiOutBank - 1).coerceAtLeast(0) }.padding(7.dp)) { Text("−", color = palette.textPrimary) }
                            Box(Modifier.clip(RoundedCornerShape(5.dp)).background(palette.surfaceElevated).clickable { midiOutBank = (midiOutBank + 1).coerceAtMost(16383) }.padding(7.dp)) { Text("+", color = palette.textPrimary) }
                            Spacer(Modifier.width(8.dp))
                            Text("PROGRAM ${midiOutProgram + 1}", color = palette.textPrimary, fontSize = 9.sp)
                            Box(Modifier.clip(RoundedCornerShape(5.dp)).background(palette.surfaceElevated).clickable { midiOutProgram = (midiOutProgram - 1).coerceAtLeast(0) }.padding(7.dp)) { Text("−", color = palette.textPrimary) }
                            Box(Modifier.clip(RoundedCornerShape(5.dp)).background(palette.surfaceElevated).clickable { midiOutProgram = (midiOutProgram + 1).coerceAtMost(127) }.padding(7.dp)) { Text("+", color = palette.textPrimary) }
                        }
                        Button(
                            onClick = { onSendMidiBankProgram(midiOutBank, midiOutProgram, midiOutChannel) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) { Text("ENVIAR BANK SELECT + PROGRAM CHANGE", color = palette.background, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                        Text("PITCH BEND • ${midiOutPitch - 8192}", color = palette.textSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = { midiOutPitch = 0; onSendMidiPitchBend(midiOutPitch, midiOutChannel) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 5.dp)) { Text("− MÁX", fontSize = 9.sp) }
                            Button(onClick = { midiOutPitch = 8192; onSendMidiPitchBend(midiOutPitch, midiOutChannel) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 5.dp)) { Text("CENTRO", fontSize = 9.sp) }
                            Button(onClick = { midiOutPitch = 16383; onSendMidiPitchBend(midiOutPitch, midiOutChannel) }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 5.dp)) { Text("+ MÁX", fontSize = 9.sp) }
                        }
                        Text("MAPEAMENTO DOS KNOBS / PADS • 8 CONTROLES", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Use MIDI Learn para associar cada controle físico a uma ação e a um SLOT.", color = palette.textSecondary, fontSize = 8.sp)
                        Text("MIDI LEARN • $lastMidiSummary", color = palette.textSecondary, fontSize = 9.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            actions.forEach { act ->
                                val active = selectedAction == act
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) palette.accentPrimary else palette.surfaceElevated)
                                        .clickable { selectedAction = act }
                                        .padding(horizontal = if (isLandscape) 5.dp else 8.dp, vertical = 3.dp)
                                ) {
                                    Text(act, color = if (active) palette.background else palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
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
                                        .background(if (active) palette.accentActive else palette.surfaceElevated)
                                        .clickable { selectedTargetSlot = s }
                                        .padding(horizontal = if (isLandscape) 5.dp else 8.dp, vertical = 3.dp)
                                ) {
                                    Text("Slot ${s + 1}", color = if (active) palette.background else palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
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
                                containerColor = if (midiLearnArmed) palette.accentPrimary else palette.accentActive
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(vertical = 5.dp)
                        ) {
                            Text(
                                text = if (midiLearnArmed) "OUVINDO CONTROLE... (CANCELAR)" else "ATIVAR MIDI LEARN",
                                color = palette.background,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }

                        midiRules.forEach { rule ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(palette.background)
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${rule.controlType} ${rule.controlNumber} -> ${rule.targetAction} [S${rule.slotIndex + 1}]",
                                    color = palette.textPrimary,
                                    fontSize = 10.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Remover",
                                    color = palette.danger,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { onDeleteMidiRule(rule.id) }
                                )
                            }
                        }
                    }
                }

                ConfigSection.AUDIO -> {
                    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("ENGINE_V2 / OBOE • ${if (audioEngineRunning) "ATIVO" else "INATIVO"}",
                            color = if (audioEngineRunning) palette.accentActive else palette.danger,
                            fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Text("OBoe • LowLatency • Exclusive com fallback para Shared",
                            color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("SAÍDA: ${audioRouteStatus} • MODO REAL: ${when (audioSharingMode) { 1 -> "EXCLUSIVE"; 0 -> "SHARED"; else -> "AGUARDANDO" }}",
                            color = palette.textSecondary, fontSize = 8.sp)
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(palette.background).padding(9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("TAXA DE AMOSTRAGEM", color = palette.textSecondary, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                Text(if (audioSampleRate > 0) "${audioSampleRate} Hz" else "Aguardando stream",
                                    color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.End) {
                                Text("BUFFER OBOE", color = palette.textSecondary, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                Text(if (audioBufferFrames > 0) "${audioBufferFrames} frames" else "Aguardando stream",
                                    color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Text("BUFFER / LATÊNCIA", color = palette.accentActive, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        Text("Menos bursts = resposta mais rápida; mais bursts = maior tolerância a falhas de áudio.",
                            color = palette.textSecondary, fontSize = 8.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(1, 2, 3, 4, 6, 8).forEach { bursts ->
                                val active = audioBufferBursts == bursts
                                Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp))
                                    .background(if (active) palette.accentActive else palette.surfaceElevated)
                                    .clickable { onAudioBufferBursts(bursts) }.padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center) {
                                    Text("${bursts}x", color = if (active) palette.background else palette.textPrimary,
                                        fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text("VOZES DO MOTOR AUXILIAR (SEM SF2)", color = palette.accentActive, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(64, 128, 256, 384, 512).forEach { voices ->
                                val active = audioMaxVoices == voices
                                Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp))
                                    .background(if (active) palette.accentActive else palette.surfaceElevated)
                                    .clickable { onAudioMaxVoices(voices) }.padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center) {
                                    Text(voices.toString(), color = if (active) palette.background else palette.textPrimary,
                                        fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text("Este controle vale para o gerador auxiliar quando não há SF2 carregado. Cada SoundFont usa pool próprio de até 1024 vozes, conforme memória disponível.",
                            color = palette.textSecondary, fontSize = 8.sp)
                        Text("SAÍDA DE ÁUDIO", color = palette.accentActive, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            audioOutputs.forEach { dev ->
                                val active = selectedAudioOutputKey == dev.stableKey
                                Box(Modifier.clip(RoundedCornerShape(7.dp))
                                    .background(if (active) palette.accentActive else palette.surfaceElevated)
                                    .clickable { onSelectAudioOutput(dev) }.padding(horizontal = 9.dp, vertical = 6.dp)) {
                                    Text(dev.label, color = if (active) palette.background else palette.textPrimary,
                                        fontWeight = FontWeight.Bold, fontSize = 9.sp, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(palette.background).padding(9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("MASTER • LIMITER / ANTI-CLIPPING", color = palette.accentActive,
                                    fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Proteção de pico aplicada continuamente na saída estéreo.",
                                    color = palette.textSecondary, fontSize = 8.sp)
                            }
                            Text("ATIVO", color = palette.accentActive, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text("O Oboe solicita baixa latência. O stream tenta Exclusive e usa Shared quando Exclusive não está disponível.",
                            color = palette.textSecondary, fontSize = 8.sp)
                    }
                }

                ConfigSection.GERAL -> {
                    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("APARÊNCIA E TEMA", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(palette.background)
                            .clickable(onClick = onCycleTheme).padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Tema atual: ${selectedTheme.name.replace('_', ' ')}", color = palette.textPrimary, fontSize = 9.sp)
                            Text("ALTERAR", color = palette.accentActive, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text("SISTEMA • TECLADO", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            KeyFormat.entries.forEach { format ->
                                val active = keyboardFormat == format
                                Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp))
                                    .background(if (active) palette.accentPrimary else palette.surfaceElevated)
                                    .clickable { onKeyboardFormat(format) }.padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center) {
                                    Text(format.label, color = if (active) palette.background else palette.textPrimary,
                                        fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                        Text("TECLAS: $keyboardWhiteKeys • ALTURA: ${keyboardHeightDp}dp • OITAVA: $keyboardOctaveShift",
                            color = palette.textSecondary, fontSize = 8.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf("TECLAS −" to { onKeyboardWhiteKeys((keyboardWhiteKeys - 2).coerceAtLeast(7)) },
                                "TECLAS +" to { onKeyboardWhiteKeys((keyboardWhiteKeys + 2).coerceAtMost(28)) },
                                "ALTURA −" to { onKeyboardHeight((keyboardHeightDp - 16).coerceAtLeast(90)) },
                                "ALTURA +" to { onKeyboardHeight((keyboardHeightDp + 16).coerceAtMost(240)) }).forEach { (label, action) ->
                                Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(palette.surfaceElevated)
                                    .clickable(onClick = action).padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                    Text(label, color = palette.textPrimary, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(palette.surfaceElevated)
                                .clickable { onKeyboardOctaveShift((keyboardOctaveShift - 1).coerceIn(-2, 2)) }.padding(8.dp),
                                contentAlignment = Alignment.Center) {
                                Text("− OITAVA", color = palette.textPrimary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(palette.surfaceElevated)
                                .clickable { onKeyboardOctaveShift((keyboardOctaveShift + 1).coerceIn(-2, 2)) }.padding(8.dp),
                                contentAlignment = Alignment.Center) {
                                Text("+ OITAVA", color = palette.textPrimary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text("ATUALIZAÇÃO DO APLICATIVO", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Button(onClick = onCheckForUpdates, modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary),
                            contentPadding = PaddingValues(vertical = 8.dp)) {
                            Text("PROCURAR ATUALIZAÇÃO", color = palette.background, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }

                        var auditReport by remember { mutableStateOf("") }
                        var auditBusy by remember { mutableStateOf(false) }
                        val auditScope = androidx.compose.runtime.rememberCoroutineScope()
                        Text("DIAGNÓSTICO • AUDITORIA TÉCNICA", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Button(onClick = {
                                if (!auditBusy) auditScope.launch {
                                    auditBusy = true
                                    auditReport = withContext(Dispatchers.IO) {
                                        runCatching {
                                            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
                                            val mi = android.app.ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }
                                            val lib = java.io.File(context.filesDir, "soundfont_library.json")
                                            val pkg = context.packageManager.getPackageInfo(context.packageName, 0)
                                            val rate = AudioBridge.nativeGetSampleRate()
                                            val frames = AudioBridge.nativeGetBufferSizeInFrames()
                                            val mode = AudioBridge.nativeGetSharingMode()
                                            val running = AudioBridge.nativeIsRunning()
                                            val voices = AudioBridge.nativeGetMainPartsSoundFontActiveVoiceCount()
                                            val voiceStatsByPart = (0..7).map { slot ->
                                                runCatching {
                                                    AudioBridge.nativeGetLayerSoundFontVoiceStats(slot).split('|')
                                                        .map { it.toLongOrNull() ?: 0L }
                                                }.getOrDefault(listOf(0L, 0L, 0L, 0L))
                                            }
                                            val totalVoicePool = voiceStatsByPart.sumOf { it.getOrElse(0) { 0L } }
                                            val totalSteals = voiceStatsByPart.sumOf { it.getOrElse(2) { 0L } }
                                            val totalDrops = voiceStatsByPart.sumOf { it.getOrElse(3) { 0L } }
                                            val latency = if (rate > 0 && frames > 0) frames * 1000.0 / rate else Double.NaN
                                            buildString {
                                                appendLine("TM TECLAS AO SENHOR — AUDITORIA TÉCNICA")
                                                appendLine("Gerado: " + java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date()))
                                                appendLine()
                                                appendLine("[DISPOSITIVO / APP]")
                                                appendLine("Modelo: " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL)
                                                appendLine("Android/API: " + android.os.Build.VERSION.RELEASE + " / " + android.os.Build.VERSION.SDK_INT)
                                                appendLine("App: " + pkg.versionName + " (" + pkg.longVersionCode + ")")
                                                appendLine("RAM total/livre: " + mi.totalMem / 1048576L + " / " + mi.availMem / 1048576L + " MB")
                                                appendLine("filesDir: " + context.filesDir.absolutePath)
                                                appendLine("Espaço livre em filesDir: " + context.filesDir.usableSpace / 1048576L + " MB")
                                                appendLine()
                                                appendLine("[ÁUDIO]")
                                                appendLine("Stream: " + if (running) "ATIVO" else "PARADO")
                                                appendLine("Modo: " + when (mode) { 0 -> "Exclusive"; 1 -> "Shared"; else -> "N/D" })
                                                appendLine("Sample rate: " + rate + " Hz")
                                                appendLine("Buffer Oboe: " + frames + " frames")
                                                appendLine("Latência estimada do buffer: " + if (latency.isNaN()) "N/D" else String.format(java.util.Locale.US, "%.2f ms", latency))
                                                appendLine("Burst e xruns: ainda não publicados pelo motor")
                                                appendLine("Vozes TSF ativas nas PARTS principais: " + voices)
                                                appendLine("Pool SF2 pré-alocado somado (não é teto global): " + totalVoicePool)
                                                appendLine("Vozes roubadas em release: " + totalSteals)
                                                appendLine("Regiões de voz descartadas por pool cheio: " + totalDrops)
                                                voiceStatsByPart.forEachIndexed { slot, stats ->
                                                    appendLine("   PART " + (slot + 1) +
                                                        ": pool=" + stats.getOrElse(0) { 0L } +
                                                        " • ativas=" + stats.getOrElse(1) { 0L } +
                                                        " • roubadas=" + stats.getOrElse(2) { 0L } +
                                                        " • descartadas=" + stats.getOrElse(3) { 0L })
                                                }
                                                appendLine("Cache LRU global (bancos/tamanho/hits/misses): ainda não publicado pelo motor")
                                                appendLine("Backend SoundFont: TinySoundFont; FluidLiteBridge não localizado nesta branch")
                                                appendLine()
                                                appendLine("[MIDI]")
                                                appendLine("Status: " + midiStatus)
                                                appendLine("Dispositivos: " + availableMidiDevices.joinToString { it.name }.ifBlank { "nenhum detectado" })
                                                appendLine("Portas abertas: " + midiPortDiagnostics)
                                                appendLine("Último evento recebido: " + (lastMidiEvent?.summary ?: "nenhum evento recebido nesta sessão"))
                                                appendLine()
                                                appendLine("[BIBLIOTECA]")
                                                appendLine("Arquivo: " + lib.absolutePath)
                                                appendLine("Existe: " + lib.isFile + " • Tamanho: " + (if (lib.isFile) lib.length() else 0L) + " bytes")
                                                appendLine("Timbres indexados nesta tela: " + toneLibrary.size)
                                                appendLine("Falhas ao abrir: contador global não disponível")
                                                appendLine()
                                                appendLine("[MONTAGE M]")
                                                val montagePrefs = context.getSharedPreferences("tmteclas_montage_scenes", Context.MODE_PRIVATE)
                                                appendLine("Scene ativa: " + (montagePrefs.getInt("active_scene", 0).coerceIn(0, 7) + 1) + " / 8")
                                                val superValue = montagePrefs.getFloat("super_knob", masterVolume).coerceIn(0f, 1f)
                                                appendLine("SUPER KNOB: " + String.format(java.util.Locale.US, "%.1f%%", superValue * 100f) + " • curva: linear • destino: MASTER MIX")
                                                layers.sortedBy { it.index }.forEach { layer ->
                                                    val state = when {
                                                        soloedSlot == layer.index -> "SOLO"
                                                        layer.isEnabled -> "ON"
                                                        else -> "MUTE"
                                                    }
                                                    appendLine("CH " + (layer.index + 1) + ": " + state +
                                                        " • Volume=" + String.format(java.util.Locale.US, "%.3f", layer.volume) +
                                                        " • Pan=" + String.format(java.util.Locale.US, "%.3f", layer.pan) +
                                                        " • FX=N/D (send por canal não publicado)" +
                                                        " • Timbre=" + layer.soundName.ifBlank { "Sem timbre SF2 atribuído" })
                                                    val presetState = runCatching { AudioBridge.nativeGetLayerPresetDiagnostics(layer.index).split('|') }.getOrDefault(emptyList())
                                                    val requested = "B" + (presetState.getOrNull(0) ?: "N/D") + " P" + (presetState.getOrNull(1) ?: "N/D")
                                                    val applied = "B" + (presetState.getOrNull(2) ?: "N/D") + " P" + (presetState.getOrNull(3) ?: "N/D")
                                                    val presetStatus = when {
                                                        presetState.getOrNull(0)?.toIntOrNull() == -1 -> "SEM PRESET SOLICITADO"
                                                        presetState.getOrNull(4) == "1" -> "APLICADO"
                                                        else -> "FALHA/NÃO CONFIRMADO"
                                                    }
                                                    appendLine("   TSF motor: solicitado $requested • efetivo $applied • $presetStatus")
                                                }
                                                appendLine()
                                                appendLine("[BENCHMARK]")
                                                appendLine("Registros mantidos no singleton durante a sessão; fechar/reabrir este modal não limpa as medições.")
                                                val recent = ToneSelectionBenchmark.snapshot().takeLast(10)
                                                if (recent.isEmpty()) appendLine("Nenhum benchmark registrado nesta sessão.")
                                                recent.forEach { appendLine("CH " + it.channel + " • " + it.name + " • " + it.totalMs + " ms • " + it.cache + " • " + if (it.success) "OK" else "FALHA/CANCELADO") }
                                                appendLine()
                                                appendLine("N/D indica métrica não publicada pelo subsistema; nenhum valor ausente foi simulado.")
                                            }
                                        }.getOrElse { "Erro ao coletar auditoria: " + it.message }
                                    }
                                    auditBusy = false
                                }
                            }, enabled = !auditBusy, modifier = Modifier.weight(1f)) { Text(if (auditBusy) "GERANDO..." else "GERAR RELATÓRIO") }
                            Button(onClick = {
                                if (auditReport.isNotBlank()) {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    cb.setPrimaryClip(android.content.ClipData.newPlainText("Auditoria TM Teclas", auditReport))
                                    android.widget.Toast.makeText(context, "Relatório copiado.", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }, enabled = auditReport.isNotBlank(), modifier = Modifier.weight(1f)) { Text("COPIAR RELATÓRIO") }
                            Button(onClick = { auditReport = "" }, modifier = Modifier.weight(0.55f)) { Text("LIMPAR") }
                        }
                        androidx.compose.material3.OutlinedTextField(
                            value = auditReport, onValueChange = { auditReport = it },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 240.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, fontSize = 9.sp),
                            placeholder = { Text("Gere o relatório para visualizar os dados reais.") }
                        )
                        Text("AÇÕES DO SISTEMA", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        Button(onClick = onPanic, modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.danger),
                            contentPadding = PaddingValues(vertical = 8.dp)) {
                            Text("PANIC • SOLTAR TODAS AS NOTAS", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                ConfigSection.ABAS -> {
                    TabsManagerPanel(palette = palette)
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
private fun HomeMenuDialog(
    palette: StageThemePalette, midiStatus: String, lastMidiSummary: String,
    importProgress: ImportProgressState, selectedTheme: StageThemeType, keyboardFormat: KeyFormat,
    keyboardWhiteKeys: Int, keyboardHeightDp: Int, keyboardOctaveShift: Int,
    onCycleTheme: () -> Unit, onKeyboardFormat: (KeyFormat) -> Unit,
    onKeyboardWhiteKeys: (Int) -> Unit, onKeyboardHeight: (Int) -> Unit,
    onKeyboardOctaveShift: (Int) -> Unit, onCheckForUpdates: () -> Unit,
    onPause: () -> Unit, screenOrientation: String, onScreenOrientation: (String) -> Unit,
    visibleChannels: List<Int>, autoChannelZoom: Boolean, zoomStyle: String,
    layerModeEnabled: Boolean, focusMode: String,
    onAddChannel: () -> Unit, onRemoveChannel: () -> Unit,
    onToggleAutoZoom: () -> Unit, onToggleZoomStyle: () -> Unit,
    onToggleLayerMode: () -> Unit, onCycleFocusMode: () -> Unit,
    onExportScene: () -> Unit, onImportScene: () -> Unit,
    onMenu: (String) -> Unit, onDismiss: () -> Unit
) {
    var showThemeOptions by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val context = LocalContext.current
    val hiddenTabIds = AppTabRegistry.loadHidden(context)
    // HOME mantém somente ações que não têm atalho direto na tela inicial.
    // PALCO, FADERS, TIMBRES, 2º TECLADO e ARRANJADOR já estão acessíveis na tela principal.
    // MIDI permanece dentro de TM CONFIG.
    val menuItems = listOf(
        "MÓDULOS", "TM CONFIG", "ATUALIZAR APP"
    ).filter { label -> AppTabRegistry.menuEntryId(label)?.let { it !in hiddenTabIds } ?: true }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(if (isLandscape) 0.97f else 0.94f)
                .widthIn(max = if (isLandscape) 900.dp else 460.dp)
                .heightIn(max = if (isLandscape) (configuration.screenHeightDp - 20).coerceAtLeast(260).dp else 680.dp)
                .safeDrawingPadding()
                .padding(horizontal = 7.dp, vertical = 7.dp)
                .border(1.5.dp, Brush.linearGradient(listOf(Color(0xFF43E8FF), Color(0xFF176B8C), Color(0xFF8B5CF6))), RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF03070C)),
            elevation = CardDefaults.cardElevation(defaultElevation = 24.dp)
        ) {
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xFF081522), Color(0xFF03070C), Color(0xFF0A1420))))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 9.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("CENTRAL DE CONTROLE", color = Color(0xFF67E8F9),
                            fontWeight = FontWeight.Black, fontSize = if (isLandscape) 11.sp else 13.sp)
                        Text("HOME • SOUND SYSTEM / STAGE", color = Color(0xFF71899A),
                            fontWeight = FontWeight.Bold, fontSize = 6.sp)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar Home", tint = palette.textPrimary)
                    }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        Modifier.weight(1.12f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("STATUS MIDI", color = palette.accentPrimary, fontWeight = FontWeight.Bold, fontSize = 8.sp)
                        Text(
                            midiStatus, color = palette.textPrimary, fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            lastMidiSummary, color = palette.textSecondary, fontSize = 7.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        Modifier.weight(0.88f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                            .padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(Modifier.weight(1f)) {
                            MacMenuButton(
                                "TEMAS • ${StageThemeType.entries.indexOf(selectedTheme) + 1}/${StageThemeType.entries.size}",
                                palette.accentPrimary,
                                Modifier.fillMaxWidth().height(38.dp)
                            ) { onCycleTheme() }
                        }
                        Box {
                            Text(
                                "▾", color = palette.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { showThemeOptions = true }
                                    .padding(horizontal = 7.dp, vertical = 7.dp)
                            )
                            DropdownMenu(expanded = showThemeOptions, onDismissRequest = { showThemeOptions = false }) {
                                DropdownMenuItem(text = { Text("Próximo tema") }, onClick = { onCycleTheme(); showThemeOptions = false })
                                KeyFormat.entries.forEach { format ->
                                    DropdownMenuItem(
                                        text = { Text("Teclado: ${format.label}${if (keyboardFormat == format) " ✓" else ""}") },
                                        onClick = { onKeyboardFormat(format); showThemeOptions = false }
                                    )
                                }
                                DropdownMenuItem(text = { Text("Teclas − • atual: $keyboardWhiteKeys") },
                                    onClick = { onKeyboardWhiteKeys((keyboardWhiteKeys - 2).coerceAtLeast(7)); showThemeOptions = false })
                                DropdownMenuItem(text = { Text("Teclas + • atual: $keyboardWhiteKeys") },
                                    onClick = { onKeyboardWhiteKeys((keyboardWhiteKeys + 2).coerceAtMost(28)); showThemeOptions = false })
                                DropdownMenuItem(text = { Text("Altura − • atual: $keyboardHeightDp dp") },
                                    onClick = { onKeyboardHeight((keyboardHeightDp - 16).coerceAtLeast(90)); showThemeOptions = false })
                                DropdownMenuItem(text = { Text("Altura + • atual: $keyboardHeightDp dp") },
                                    onClick = { onKeyboardHeight((keyboardHeightDp + 16).coerceAtMost(240)); showThemeOptions = false })
                                DropdownMenuItem(text = { Text("−1 oitava • atual: $keyboardOctaveShift") },
                                    onClick = { onKeyboardOctaveShift((keyboardOctaveShift - 1).coerceIn(-2, 2)); showThemeOptions = false })
                                DropdownMenuItem(text = { Text("+1 oitava • atual: $keyboardOctaveShift") },
                                    onClick = { onKeyboardOctaveShift((keyboardOctaveShift + 1).coerceIn(-2, 2)); showThemeOptions = false })
                            }
                        }
                    }
                }

                if (importProgress.isImporting) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .background(palette.surface).padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("IMPORTANDO TIMBRES", color = palette.accentActive, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text(
                            importProgress.currentLabel.ifBlank { importProgress.statusSummary },
                            color = palette.textPrimary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            if (importProgress.totalFound > 0)
                                "${importProgress.processedCount.coerceAtMost(importProgress.totalFound)}/${importProgress.totalFound} • ${importProgress.statusSummary}"
                            else importProgress.statusSummary,
                            color = palette.textSecondary, fontSize = 8.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = {
                                if (importProgress.totalFound > 0)
                                    (importProgress.processedCount.toFloat() / importProgress.totalFound.toFloat()).coerceIn(0f, 1f)
                                else 0.35f
                            },
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            color = palette.accentActive, trackColor = palette.border
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF26394A))
                Text("CONTROLE DO PALCO", color = Color(0xFF67E8F9), fontSize = 9.sp, fontWeight = FontWeight.Black)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MacMenuButton("− CANAL", Color(0xFFFF9A9A), Modifier.weight(1f).height(36.dp)
                        .background(Color(0xFF24151B), RoundedCornerShape(8.dp))) { onRemoveChannel() }
                    Box(Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF102A35)).border(1.dp, Color(0xFF22D3EE), RoundedCornerShape(8.dp))
                        .clickable { onAddChannel() }, contentAlignment = Alignment.Center) {
                        Text("+ CANAL", color = Color(0xFF67E8F9), fontSize = 8.sp, fontWeight = FontWeight.Black)
                    }
                    Box(Modifier.weight(1.2f).height(36.dp).clip(RoundedCornerShape(8.dp))
                        .background(if (autoChannelZoom) Color(0xFF123528) else Color(0xFF1A2634))
                        .border(1.dp, if (autoChannelZoom) Color(0xFF22C55E) else Color(0xFF34495A), RoundedCornerShape(8.dp))
                        .clickable { onToggleAutoZoom() }, contentAlignment = Alignment.Center) {
                        Text(if (autoChannelZoom) "ZOOM ON" else "ZOOM OFF",
                            color = if (autoChannelZoom) Color(0xFF86EFAC) else Color(0xFF9FB2C1),
                            fontSize = 8.sp, fontWeight = FontWeight.Black)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        (if (zoomStyle == "CENTER") "ZOOM CENTRAL" else "FOCO NO CANAL") to onToggleZoomStyle,
                        (if (layerModeEnabled) "CAMADAS ON" else "CAMADAS OFF") to onToggleLayerMode,
                        ("FOCO • $focusMode") to onCycleFocusMode
                    ).forEach { (label, action) ->
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF101A27)).border(1.dp, Color(0xFF2B4658), RoundedCornerShape(8.dp))
                            .clickable(onClick = action).padding(vertical = 9.dp, horizontal = 3.dp),
                            contentAlignment = Alignment.Center) {
                            Text(label, color = Color(0xFFB8D4E0), fontSize = 7.sp, fontWeight = FontWeight.Black,
                                maxLines = 1, softWrap = false)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MacMenuButton("EXPORTAR CENA", Color(0xFF67E8F9), Modifier.weight(1f).height(34.dp)
                        .background(Color(0xFF10212D), RoundedCornerShape(8.dp))) { onExportScene() }
                    MacMenuButton("IMPORTAR CENA", Color(0xFFC4B5FD), Modifier.weight(1f).height(34.dp)
                        .background(Color(0xFF1C1730), RoundedCornerShape(8.dp))) { onImportScene() }
                }
                Text("CANAIS VISÍVEIS: ${visibleChannels.size}/8", color = Color(0xFF8298A8),
                    fontSize = 7.sp, fontWeight = FontWeight.Bold)

                HorizontalDivider(color = Color(0xFF26394A))
                Text("NAVEGAÇÃO E SISTEMA", color = Color(0xFF67E8F9), fontSize = 9.sp, fontWeight = FontWeight.Black)
                val orientationCycle = listOf("PORTRAIT", "LANDSCAPE_RIGHT", "LANDSCAPE_LEFT")
                val orientationLabel = when (screenOrientation) {
                    "PORTRAIT" -> "VERTICAL"
                    "LANDSCAPE_RIGHT" -> "HORIZONTAL →"
                    "LANDSCAPE_LEFT" -> "HORIZONTAL ←"
                    else -> "VERTICAL"
                }
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.accentPrimary, RoundedCornerShape(8.dp))
                        .clickable {
                            val currentIndex = orientationCycle.indexOf(screenOrientation)
                            val next = orientationCycle[(currentIndex + 1).mod(orientationCycle.size)]
                            onScreenOrientation(next)
                        }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("↻", color = palette.accentPrimary, fontSize = 16.sp, fontWeight = FontWeight.Black)
                        Text("GIRAR TELA • $orientationLabel", color = palette.accentPrimary,
                            fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }

                menuItems.chunked(3).forEach { rowItems ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowItems.forEach { item ->
                            val isPanic = item == "PANIC"
                            MacMenuButton(
                                item,
                                if (isPanic) palette.danger else palette.textSecondary,
                                Modifier.weight(1f).height(if (isLandscape) 40.dp else 42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isPanic) palette.danger.copy(alpha = 0.16f) else palette.surface)
                                    .border(
                                        if (isPanic) 1.5.dp else 1.dp,
                                        if (isPanic) palette.danger else palette.border,
                                        RoundedCornerShape(8.dp)
                                    )
                            ) {
                                if (item == "ATUALIZAR APP") {
                                    onDismiss()
                                    onCheckForUpdates()
                                } else {
                                    onMenu(item)
                                }
                            }
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MacMenuButton(
                        "PAUSA", palette.accentPrimary,
                        Modifier.weight(0.72f).height(36.dp).background(palette.surface, RoundedCornerShape(7.dp))
                    ) { onDismiss(); onPause() }
                    Text(
                        lastMidiSummary.ifBlank { "CC64: 0 (Ch 16)" },
                        Modifier.weight(1.28f),
                        color = palette.textSecondary, fontSize = 8.sp, maxLines = 2,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}

@Composable
private fun ModulesAndFadersScreen(
    palette: StageThemePalette,
    midiStatus: String,
    layers: List<LayerUiState>,
    selectedSlotIndex: Int,
    activeNoteSlot: Int,
    soloedSlot: Int,
    masterVolume: Float,
    toneLibrary: List<ImportedToneItem>,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    bpm: Int,
    onTapTempo: () -> Unit,
    onTriggerQuickPad: (Int, Int) -> Unit,
    onReleaseQuickPad: (Int) -> Unit,
    onSelectSlot: (Int) -> Unit,
    onToggleSlot: (Int) -> Unit,
    onSoloSlot: (Int) -> Unit,
    onChangeSlotVolume: (Int, Float) -> Unit,
    onChangeSlotPan: (Int, Float) -> Unit,
    onChangeSlotTranspose: (Int, Int) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onRequestMidiLearn: (String, Int) -> Unit,
    onOpenFx: () -> Unit,
    onSelectToneForSlot: (Int, ImportedToneItem?) -> Unit,
    onReleaseChannel: (Int) -> Unit,
    onPanic: () -> Unit,
    onDismiss: () -> Unit
) {
    var pickerSlot by remember { mutableStateOf<Int?>(null) }
    var pendingRemoveSlot by remember { mutableStateOf<LayerUiState?>(null) }
    var confirmClearAllSlots by remember { mutableStateOf(false) }
    var showMasterConfig by remember { mutableStateOf(false) }
    var focusMode by remember { mutableStateOf(SoundModuleFocus.NORMAL) }
    val context = LocalContext.current
    val scenePrefs = remember(context) { context.getSharedPreferences("tmteclas_montage_scenes", Context.MODE_PRIVATE) }
    var autoChannelZoom by remember(scenePrefs) { mutableStateOf(scenePrefs.getBoolean("auto_channel_zoom", true)) }
    var focusedVolumeSlot by remember { mutableIntStateOf(-1) }
    var selectedScene by remember(scenePrefs) { mutableIntStateOf(scenePrefs.getInt("active_scene", 0).coerceIn(0, 7)) }
    val visibleChannelIndices = remember(scenePrefs) {
        androidx.compose.runtime.mutableStateListOf<Int>().apply {
            val active = scenePrefs.getInt("active_scene", 0).coerceIn(0, 7)
            val saved = scenePrefs.getString("scene_${active}_visible_slots", null)
            if (saved == null) addAll(0..7) else {
                val parsed = saved.split(",").mapNotNull { it.toIntOrNull() }.filter { it in 0..7 }.distinct().sorted()
                addAll(parsed)
            }
            if (isEmpty()) add(0)
        }
    }
    var superKnob by remember(scenePrefs) { mutableFloatStateOf(scenePrefs.getFloat("super_knob", masterVolume).coerceIn(0f, 1f)) }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val orderedLayers = layers.sortedBy { it.index }
    val visibleLayers = orderedLayers.filter { it.index in visibleChannelIndices }
    var previousVolumeSnapshot by remember { mutableStateOf(layers.associate { it.index to it.volume }) }
    val currentVolumeSnapshot = layers.map { it.index to it.volume }
    LaunchedEffect(currentVolumeSnapshot, autoChannelZoom) {
        if (autoChannelZoom) {
            val changedSlot = currentVolumeSnapshot.firstOrNull { (slot, volume) ->
                previousVolumeSnapshot[slot]?.let { kotlin.math.abs(volume - it) > 0.0001f } == true
            }?.first
            if (changedSlot != null) {
                focusedVolumeSlot = changedSlot
                previousVolumeSnapshot = currentVolumeSnapshot.toMap()
                delay(2000)
                if (focusedVolumeSlot == changedSlot) focusedVolumeSlot = -1
            } else {
                previousVolumeSnapshot = currentVolumeSnapshot.toMap()
            }
        } else {
            focusedVolumeSlot = -1
            previousVolumeSnapshot = currentVolumeSnapshot.toMap()
        }
    }
    fun persistVisibleChannels(scene: Int = selectedScene) {
        scenePrefs.edit()
            .putString("scene_${scene}_visible_slots", visibleChannelIndices.sorted().joinToString(","))
            .putInt("scene_${scene}_visible_count", visibleChannelIndices.size)
            .apply()
    }
    fun hideChannel(index: Int) {
        if (visibleChannelIndices.size > 1 && visibleChannelIndices.remove(index)) {
            onReleaseChannel(index)
            persistVisibleChannels()
        }
    }
    fun addChannel() {
        val next = (0..7).firstOrNull { it !in visibleChannelIndices } ?: return
        visibleChannelIndices.add(next)
        visibleChannelIndices.sort()
        persistVisibleChannels()
    }
    val accent = Color(0xFF38BDF8)
    val panel = Color(0xFF101820)
    val raised = Color(0xFF1B2935)
    val muted = Color(0xFF82909D)

    fun saveScene(scene: Int) {
        val data = org.json.JSONArray()
        orderedLayers.forEach { layer ->
            data.put(org.json.JSONObject().apply {
                put("i", layer.index); put("n", layer.soundName); put("p", layer.soundPath)
                put("b", layer.presetBank); put("g", layer.presetProgram); put("e", layer.isEnabled)
                put("v", layer.volume.toDouble()); put("a", layer.pan.toDouble()); put("t", layer.transposeSemitones)
            })
        }
        scenePrefs.edit()
            .putString("scene_" + scene, data.toString())
            .putString("scene_${scene}_visible_slots", visibleChannelIndices.sorted().joinToString(","))
            .putInt("scene_${scene}_visible_count", visibleChannelIndices.size)
            .putInt("active_scene", scene)
            .apply()
        selectedScene = scene
    }
    fun loadScene(scene: Int) {
        val savedVisible = scenePrefs.getString("scene_${scene}_visible_slots", null)
        val nextVisible = if (savedVisible == null) (0..7).toList() else
            savedVisible.split(",").mapNotNull { it.toIntOrNull() }.filter { it in 0..7 }.distinct().sorted()
        (visibleChannelIndices.toList() - nextVisible.toSet()).forEach(onReleaseChannel)
        visibleChannelIndices.clear()
        visibleChannelIndices.addAll(nextVisible)
        persistVisibleChannels(scene)
        val raw = scenePrefs.getString("scene_" + scene, null)
        if (raw != null) runCatching {
            val data = org.json.JSONArray(raw)
            for (i in 0 until data.length()) {
                val item = data.getJSONObject(i)
                val index = item.optInt("i", -1)
                val current = orderedLayers.firstOrNull { it.index == index } ?: continue
                val path = item.optString("p", "")
                val tone = toneLibrary.firstOrNull { it.internalPath == path && it.bank == item.optInt("b", -1) && it.program == item.optInt("g", -1) }
                if (tone != null) onSelectToneForSlot(index, tone)
                val enabled = item.optBoolean("e", current.isEnabled)
                if (enabled != current.isEnabled) onToggleSlot(index)
                onChangeSlotVolume(index, item.optDouble("v", current.volume.toDouble()).toFloat().coerceIn(0f, 1f))
                onChangeSlotPan(index, item.optDouble("a", current.pan.toDouble()).toFloat().coerceIn(-1f, 1f))
                onChangeSlotTranspose(index, item.optInt("t", current.transposeSemitones).coerceIn(-24, 24))
            }
        }
        scenePrefs.edit().putInt("active_scene", scene).apply()
        selectedScene = scene
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF080D12))) {
        Column(
            Modifier.fillMaxSize().background(Color(0xFF080D12)).safeDrawingPadding().padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(panel).padding(horizontal = 7.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text("TM TECLAS  •  TECLAS AO SENHOR", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                    Text("PERFORMANCE  /  BANK", color = accent, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(if (midiStatus.contains("desconect", true) || midiStatus.contains("aguard", true)) muted else Color(0xFF22C55E)))
                        Text("LAUNCHKEY MK4 49 • " + if (midiStatus.contains("desconect", true)) "OFFLINE" else "MIDI", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
                Text("BPM  " + bpm, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Box(Modifier.clip(RoundedCornerShape(5.dp)).background(raised).clickable(onClick = onTapTempo).padding(horizontal = 7.dp, vertical = 7.dp)) { Text("TAP", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold) }
                Box(Modifier.clip(RoundedCornerShape(5.dp)).background(raised).clickable(onClick = onDismiss).padding(horizontal = 7.dp, vertical = 7.dp)) { Text("HOME", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold) }
                Box(Modifier.clip(RoundedCornerShape(5.dp)).background(raised).clickable(onClick = onOpenFx).padding(horizontal = 7.dp, vertical = 7.dp)) { Text("CONFIG", color = accent, fontSize = 8.sp, fontWeight = FontWeight.Bold) }
                val focusLabel = when (focusMode) {
                    SoundModuleFocus.NORMAL -> "NORMAL"
                    SoundModuleFocus.KEYBOARD -> "PIANO"
                    SoundModuleFocus.CHANNELS -> "CANAIS"
                }
                OledModeCycleButton(
                    label = "MODO • $focusLabel",
                    accent = accent,
                    onClick = {
                        focusMode = when (focusMode) {
                            SoundModuleFocus.NORMAL -> SoundModuleFocus.KEYBOARD
                            SoundModuleFocus.KEYBOARD -> SoundModuleFocus.CHANNELS
                            SoundModuleFocus.CHANNELS -> SoundModuleFocus.NORMAL
                        }
                    }
                )
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).background(panel).padding(5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("SCENE", color = muted, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                (0..7).forEach { scene ->
                    Box(
                        Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(5.dp))
                            .background(if (selectedScene == scene) accent else raised)
                            .clickable { loadScene(scene) }
                            .pointerInput(scene, orderedLayers) { detectTapGestures(onLongPress = { saveScene(scene) }) },
                        contentAlignment = Alignment.Center
                    ) { Text((scene + 1).toString(), color = if (selectedScene == scene) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold) }
                }
                Text("SEGURE P/ SALVAR", color = muted, fontSize = 6.sp, maxLines = 1, softWrap = false)
                Box(Modifier.clip(RoundedCornerShape(5.dp)).background(raised)
                    .clickable(enabled = visibleLayers.size > 1) { pendingRemoveSlot = visibleLayers.lastOrNull() }
                    .padding(horizontal = 7.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                    Text("−", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text("${visibleChannelIndices.size}/8", color = accent, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                Box(Modifier.clip(RoundedCornerShape(5.dp)).background(if (autoChannelZoom) Color(0xFF123B35) else raised)
                    .border(1.dp, if (autoChannelZoom) Color(0xFF22C55E) else Color.Transparent, RoundedCornerShape(5.dp))
                    .clickable {
                        autoChannelZoom = !autoChannelZoom
                        if (!autoChannelZoom) focusedVolumeSlot = -1
                        scenePrefs.edit().putBoolean("auto_channel_zoom", autoChannelZoom).apply()
                    }
                    .padding(horizontal = 6.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                    Text(if (autoChannelZoom) "ZOOM ON" else "ZOOM OFF", color = if (autoChannelZoom) Color(0xFF86EFAC) else muted, fontSize = 6.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
                Box(Modifier.clip(RoundedCornerShape(5.dp)).background(raised)
                    .clickable(enabled = visibleChannelIndices.size < 8) { addChannel() }
                    .padding(horizontal = 7.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                    Text("+", color = Color(0xFF86EFAC), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
                Box(
                    Modifier.clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF51212A))
                        .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(5.dp))
                        .clickable { confirmClearAllSlots = true }
                        .padding(horizontal = 7.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) { Text("ZERAR", color = Color(0xFFFFB4B4), fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1) }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val compact = maxWidth < 720.dp
                val focusKeyboard = focusMode == SoundModuleFocus.KEYBOARD
                val focusColumns = focusMode == SoundModuleFocus.CHANNELS
                val targetKeyboardHeight = when { focusKeyboard -> (maxHeight * 0.62f).coerceAtLeast(120.dp); focusColumns -> 34.dp; else -> if (isLandscape) 92.dp else 112.dp }
                val keyboardHeight by animateDpAsState(targetValue = targetKeyboardHeight, label = "sound-module-focus-keyboard")
                Row(Modifier.fillMaxSize().animateContentSize(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Column(Modifier.width(if (focusKeyboard) 42.dp else if (focusColumns) 52.dp else if (compact) 62.dp else 78.dp).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(panel).padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        if (!focusKeyboard) Text("SUPER KNOB", color = accent, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                        ConsoleKnob("MIX", superKnob, { superKnob = it; scenePrefs.edit().putFloat("super_knob", it).apply(); onChangeMasterVolume(it) }, accent, palette, size = if (focusKeyboard) 30.dp else if (focusColumns) 38.dp else if (compact) 48.dp else 58.dp, valueText = (superKnob * 100).roundToInt().toString() + "%", onLongPress = { onRequestMidiLearn("MASTER_VOL", selectedSlotIndex) })
                        if (!focusKeyboard) {
                            Text("MASTER MIX", color = muted, fontSize = 6.sp, maxLines = 1, softWrap = false)
                            Box(
                                Modifier.clip(RoundedCornerShape(5.dp))
                                    .background(raised)
                                    .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                                    .clickable { showMasterConfig = true }
                                    .padding(horizontal = 5.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("＋ CONFIG", color = accent, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            }
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CustomizablePianoKeyboard(
                            onNoteOn = onTriggerQuickPad, onNoteOff = onReleaseQuickPad,
                            height = keyboardHeight, startNote = 48, whiteKeyCount = 14,
                            keyFormat = KeyFormat.STAGE_LED, accentColor = accent, palette = palette
                        )
                        BoxWithConstraints(Modifier.fillMaxWidth().then(if (focusKeyboard) Modifier.height(76.dp) else Modifier.weight(1f))) {
                            val channelAreaWidth = maxWidth
                            val minChannelWidth = if (focusColumns) 92.dp else 64.dp
                            val channelWidth = if (visibleLayers.isEmpty()) channelAreaWidth else maxOf(minChannelWidth, channelAreaWidth / visibleLayers.size)
                            Row(Modifier.fillMaxSize().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (visibleLayers.isEmpty()) {
                                Box(Modifier.width(channelAreaWidth).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                    Text("GRADE LIMPA  •  USE + PARA ADICIONAR CANAIS", color = muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                }
                            }
                            visibleLayers.forEach { layer ->
                                val isVolumeFocused = autoChannelZoom && focusedVolumeSlot == layer.index
                                val focusScale by androidx.compose.animation.core.animateFloatAsState(
                                    targetValue = if (isVolumeFocused) 1.07f else 1f,
                                    label = "channel-volume-focus-scale"
                                )
                                val selected = layer.index == selectedSlotIndex
                                val enabled = layer.isEnabled && layer.volume > 0.001f
                                Column(
                                    Modifier.width(channelWidth).fillMaxHeight()
                                        .graphicsLayer {
                                            scaleX = focusScale
                                            scaleY = focusScale
                                            translationY = if (isVolumeFocused) -4.dp.toPx() else 0f
                                        }
                                        .zIndex(if (isVolumeFocused) 2f else 0f)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (isVolumeFocused) Color(0xFF203D4C) else if (selected) Color(0xFF1C3040) else panel)
                                        .border(if (isVolumeFocused) 2.dp else 1.dp, if (isVolumeFocused) Color(0xFF22D3EE) else if (selected) accent else Color(0xFF2B3A46), RoundedCornerShape(5.dp))
                                        .clickable { onSelectSlot(layer.index) }.padding(horizontal = 2.dp, vertical = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("CH ${layer.index + 1}", color = if (selected) accent else Color.White, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                        Text(
                                            "×", color = Color(0xFFFF7777), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { pendingRemoveSlot = layer }
                                                .padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                    val bankProgramLabel = if (layer.presetBank >= 0 && layer.presetProgram >= 0) "B${layer.presetBank}  P${layer.presetProgram}" else "BANCO --  •  PROG --"
                                    // Mini OLED integrado ao próprio canal: mostra o timbre efetivamente atribuído ao CH.
                                    Column(
                                        Modifier.fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF06151B))
                                            .border(1.dp, if (selected) Color(0xFF22D3EE) else Color(0xFF24505A), RoundedCornerShape(6.dp))
                                            .clickable { onSelectSlot(layer.index); pickerSlot = layer.index }
                                            .padding(horizontal = 5.dp, vertical = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("TM OLED  •  CH ${layer.index + 1}", color = Color(0xFF22D3EE), fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                            Box(Modifier.size(5.dp).clip(CircleShape).background(if (enabled) Color(0xFF22C55E) else Color(0xFF64748B)))
                                        }
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(toneArtworkGlyph(layer.soundName), fontSize = 20.sp)
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                                                Text(layer.soundName.substringBefore(" (").ifBlank { "SEM TIMBRE" }, color = if (enabled) Color(0xFFE6FBFF) else Color(0xFF82909D), fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 9.sp)
                                                Text(bankProgramLabel, color = Color(0xFF7FA8B2), fontSize = 5.sp, maxLines = 1, softWrap = false)
                                            }
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                            repeat(8) { n ->
                                                Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (enabled && n < (layer.volume * 8f).toInt().coerceAtLeast(1)) Color(0xFF22D3EE) else Color(0xFF19313A)))
                                            }
                                            Text(if (enabled) "ON" else "MUTE", color = if (enabled) Color(0xFF22C55E) else Color(0xFFF59E0B), fontSize = 5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    if (!focusKeyboard) {
                                    Text("VOLUME", color = muted, fontSize = 6.sp)
                                    ConsoleKnob("VOL", layer.volume, {
                                        if (autoChannelZoom) focusedVolumeSlot = layer.index
                                        onChangeSlotVolume(layer.index, it)
                                    }, if (enabled) Color(0xFF22C55E) else muted, palette, size = if (focusColumns || isVolumeFocused) 48.dp else if (compact) 34.dp else 40.dp, valueText = (layer.volume * 100).roundToInt().toString() + "%")
                                    Box(
                                        Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF18313A))
                                            .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                            .clickable {
                                                // Ciclo fixo de três posições: CENTRO → ESQUERDA → DIREITA → CENTRO.
                                                val nextPan = when {
                                                    layer.pan <= -0.5f -> 1f
                                                    layer.pan >= 0.5f -> 0f
                                                    else -> -1f
                                                }
                                                onChangeSlotPan(layer.index, nextPan)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            when { layer.pan < -0.5f -> "PAN  ◀ ESQ"; layer.pan > 0.5f -> "PAN  DIR ▶"; else -> "PAN  • CENTRO" },
                                            color = if (enabled) Color(0xFF7DE3F2) else muted,
                                            fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1
                                        )
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                        listOf("MUTE", "SOLO", "FX").forEach { action ->
                                            val active = when (action) { "MUTE" -> !layer.isEnabled; "SOLO" -> soloedSlot == layer.index; else -> false }
                                            Box(Modifier.weight(1f).clip(RoundedCornerShape(3.dp)).background(if (active) Color(0xFF73551D) else raised).clickable {
                                                when (action) { "MUTE" -> onToggleSlot(layer.index); "SOLO" -> onSoloSlot(layer.index); else -> { onSelectSlot(layer.index); onOpenFx() } }
                                            }.padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                                                Text(action, color = if (active) Color(0xFFFFD166) else Color.White, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                        }
                                    }
                                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(if (enabled) Color(0xFF155A42) else Color(0xFF26313A)).clickable { if (!layer.isEnabled) onToggleSlot(layer.index) }.padding(vertical = 6.dp), contentAlignment = Alignment.Center) { Text(if (layer.isEnabled) "ON" else "OFF", color = if (enabled) Color.White else muted, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold) }
                                    }
                                }
                            }
                            }
                        }
                    }
                    Column(Modifier.width(if (compact) 52.dp else 64.dp).fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(panel).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("LEVEL", color = accent, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        repeat(8) { n -> Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(3.dp)).background(if (activeNoteSlot >= 0 && n < 6) Color(0xFF22C55E) else Color(0xFF293744))); Spacer(Modifier.height(2.dp)) }
                        Text("OCT", color = muted, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("−", Modifier.clickable { val v = orderedLayers.firstOrNull { it.index == selectedSlotIndex }?.transposeSemitones ?: 0; onChangeSlotTranspose(selectedSlotIndex, (v - 12).coerceAtLeast(-24)) }, color = Color.White, fontSize = 16.sp)
                            Text("+", Modifier.clickable { val v = orderedLayers.firstOrNull { it.index == selectedSlotIndex }?.transposeSemitones ?: 0; onChangeSlotTranspose(selectedSlotIndex, (v + 12).coerceAtMost(24)) }, color = Color.White, fontSize = 16.sp)
                        }
                        Text("TRANS", color = muted, fontSize = 6.sp)
                        Text((orderedLayers.firstOrNull { it.index == selectedSlotIndex }?.transposeSemitones ?: 0).toString(), color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        Text("HOME", Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(raised).clickable(onClick = onDismiss).padding(vertical = 6.dp), color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }

    if (showMasterConfig) {
        Dialog(onDismissRequest = { showMasterConfig = false }) {
            Card(
                modifier = Modifier.fillMaxWidth().border(1.dp, accent, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF080D12))
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("CONFIGURAÇÕES MASTER", color = accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        Text("FECHAR", Modifier.clip(RoundedCornerShape(5.dp)).background(raised).clickable { showMasterConfig = false }.padding(horizontal = 8.dp, vertical = 6.dp), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("VOLUME GERAL", color = muted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    ConsoleKnob(
                        "MASTER",
                        masterVolume,
                        onChangeMasterVolume,
                        accent,
                        palette,
                        size = 64.dp,
                        valueText = (masterVolume * 100).roundToInt().toString() + "%",
                        onLongPress = { onRequestMidiLearn("MASTER_VOL", selectedSlotIndex) }
                    )
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
                            .background(raised).clickable {
                                showMasterConfig = false
                                onRequestMidiLearn("MASTER_VOL", selectedSlotIndex)
                            }.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("APRENDER MASTER VIA MIDI", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFF7F2525)).clickable {
                                showMasterConfig = false
                                onPanic()
                            }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("PANIC • ALL NOTES OFF", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }

    pendingRemoveSlot?.let { layer ->
        val toneName = layer.soundName.substringBefore(" (").ifBlank { "sem timbre" }
        Dialog(onDismissRequest = { pendingRemoveSlot = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF080D12)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.5.dp, Color(0xFF22D3EE), RoundedCornerShape(12.dp))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("CONFIRMAR REMOÇÃO", color = Color(0xFF22D3EE), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Apagar CH ${layer.index + 1} ($toneName) da grade? O timbre, volume e PAN serão preservados.", color = Color.White, fontSize = 14.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { pendingRemoveSlot = null },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26313A), contentColor = Color.White)
                        ) { Text("CANCELAR", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                        Button(
                            enabled = visibleChannelIndices.size > 1,
                            onClick = {
                                hideChannel(layer.index)
                                pendingRemoveSlot = null
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B252D), contentColor = Color.White)
                        ) { Text("APAGAR", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
    if (confirmClearAllSlots) {
        Dialog(onDismissRequest = { confirmClearAllSlots = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF080D12)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.5.dp, Color(0xFF22D3EE), RoundedCornerShape(12.dp))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ZERAR GRADE DE CANAIS", color = Color(0xFF22D3EE), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Manter CH ${visibleLayers.firstOrNull()?.index?.plus(1) ?: 1} e ocultar os demais canais visíveis?", color = Color.White, fontSize = 14.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { confirmClearAllSlots = false },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26313A), contentColor = Color.White)
                        ) { Text("CANCELAR", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = {
                                visibleLayers.drop(1).forEach { onReleaseChannel(it.index) }
                                visibleChannelIndices.clear()
                                visibleLayers.firstOrNull()?.let { visibleChannelIndices.add(it.index) } ?: visibleChannelIndices.add(0)
                                persistVisibleChannels()
                                confirmClearAllSlots = false
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B252D), contentColor = Color.White)
                        ) { Text("MANTER 1", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    if (pickerSlot != null) {
        val slot = pickerSlot!!
        ChannelToneOledPicker(
            slot = slot,
            currentTone = orderedLayers.firstOrNull { it.index == slot },
            toneLibrary = toneLibrary,
            onImportSingleFile = onImportSingleFile,
            onImportFolder = onImportFolder,
            onDismiss = { pickerSlot = null },
            onSelectTone = { tone -> onSelectToneForSlot(slot, tone); pickerSlot = null }
        )
    }
}

@Composable
fun TMTeclasStageScreen(
    midiStatus: String,
    availableMidiDevices: List<MidiDeviceOption>,
    lastMidiEvent: LastMidiEvent?,
    midiPortDiagnostics: String,
    activeNoteSlot: Int,
    activeMidiNotes: Set<Int>,
    midiFocusNote: Int,
    soloedSlot: Int,
    lastMidiSummary: String,
    masterVolume: Float,
    layers: List<LayerUiState>,
    toneLoadingStates: List<androidx.compose.runtime.State<Boolean>>,
    selectedSlotIndex: Int,
    layerModeEnabled: Boolean,
    onToggleLayerMode: () -> Unit,
    toneLibrary: List<ImportedToneItem>,
    importProgress: ImportProgressState,
    midiLearnArmed: Boolean,
    learnTargetAction: String,
    learnTargetSlot: Int,
    midiRules: List<MidiMappingRule>,
    onSelectSlot: (Int) -> Unit,
    onToggleSlot: (Int) -> Unit,
    onSoloSlot: (Int) -> Unit,
    onChangeSlotVolume: (Int, Float) -> Unit,
    onChangeSlotPan: (Int, Float) -> Unit,
    onChangeSlotTranspose: (Int, Int) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onRequestMidiLearn: (String, Int) -> Unit,
    onCheckForUpdates: () -> Unit,
    onPanic: () -> Unit,
    onTriggerQuickPad: (Int, Int) -> Unit,
    onReleaseQuickPad: (Int) -> Unit,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    onSelectToneForSlot: (Int, ImportedToneItem?) -> Unit,
    onReleaseChannel: (Int) -> Unit,
    onArmMidiLearn: (String, Int) -> Unit,
    onCancelMidiLearn: () -> Unit,
    onDeleteMidiRule: (String) -> Unit,
    onRescanMidi: () -> Unit,
    onSelectMidiDevice: (Int?) -> Unit,
    onSendMidiBankProgram: (Int, Int, Int) -> Unit,
    onSendMidiPitchBend: (Int, Int) -> Unit,
    audioOutputs: List<AudioOutputOption>,
    selectedAudioOutputKey: String,
    audioRouteStatus: String,
    onSelectAudioOutput: (AudioOutputOption) -> Unit,
    audioBufferBursts: Int,
    audioMaxVoices: Int,
    onAudioBufferBursts: (Int) -> Unit,
    onAudioMaxVoices: (Int) -> Unit,
    arrangerUi: ArrangerUiState,
    arrangerTracks: Map<ArrangerTrack, ArrangerTrackSettings>,
    arrangerSectionSettings: Map<ArrangementSection, ArrangerSectionSettings>,
    onArrangerPlay: () -> Unit,
    onArrangerStyle: (GospelStyle) -> Unit,
    onArrangerSection: (ArrangementSection) -> Unit,
    onArrangerTempo: (Int) -> Unit,
    onArrangerBassLock: (Boolean) -> Unit,
    onArrangerTrackChange: (ArrangerTrack, ArrangerTrackSettings) -> Unit,
    onArrangerAssignTone: (ArrangerTrack, ImportedToneItem?) -> Unit,
    onArrangerSectionSettings: (ArrangementSection, ArrangerSectionSettings) -> Unit,
    onArrangerTapTempo: () -> Unit,
    onArrangerSaveStyle: () -> Unit,
    onArrangerDuplicateStyle: () -> Unit,
    onArrangerRenameStyle: () -> Unit,
    onArrangerExportStyle: () -> Unit,
    onArrangerImportStyle: () -> Unit,
    onExportScene: () -> Unit,
    onImportScene: () -> Unit
) {
    val context = LocalContext.current
    val uiSessionPrefs = remember(context) { context.getSharedPreferences("tmteclas_ui_session", Context.MODE_PRIVATE) }

    val orientationPrefs = remember(context) { context.getSharedPreferences("tmteclas_display", Context.MODE_PRIVATE) }
    var screenOrientation by remember(orientationPrefs) {
        mutableStateOf(orientationPrefs.getString("screen_orientation", "AUTO") ?: "AUTO")
    }
    fun setScreenOrientation(value: String) {
        screenOrientation = value
        orientationPrefs.edit().putString("screen_orientation", value).apply()
        val requested = when (value) {
            "PORTRAIT" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            "LANDSCAPE_LEFT" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            "LANDSCAPE_RIGHT" -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            else -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        }
        (context as? android.app.Activity)?.requestedOrientation = requested
    }
    var showChordSheet by remember { mutableStateOf(false) }
    var showArrangerStudio by remember { mutableStateOf(false) }
    var showModulesAndFaders by remember(uiSessionPrefs) { mutableStateOf(uiSessionPrefs.getBoolean("show_modules_and_faders", true)) }
    LaunchedEffect(showModulesAndFaders) { uiSessionPrefs.edit().putBoolean("show_modules_and_faders", showModulesAndFaders).apply() }
    var tmTimbresExpanded by remember { mutableStateOf(false) }
    var oledTonePickerSlot by remember { mutableStateOf<Int?>(null) }
    var arrangerGalleryTrack by remember { mutableStateOf<ArrangerTrack?>(null) }
    var wasMidiLearnArmed by remember { mutableStateOf(false) }
    var activeConfigSection by remember { mutableStateOf(ConfigSection.TIMBRES) }

    val fxBySlot = remember { mutableStateMapOf<Int, ChannelFxState>() }
    var masterReverb by remember { mutableFloatStateOf(0.28f) }
    var masterDelay by remember { mutableFloatStateOf(0.15f) }
    var masterChorus by remember { mutableFloatStateOf(0.12f) }
    var masterComp by remember { mutableFloatStateOf(0.40f) }

    // Controles completos do teclado dentro do PALCO
    var keyboardWhiteKeys by remember { mutableIntStateOf(14) }
    var keyboardOctaveShift by remember { mutableIntStateOf(0) }
    var keyboardHeightDp by remember { mutableIntStateOf(168) }
    var keyboardFormat by remember { mutableStateOf(KeyFormat.STAGE_LED) }
    var showSecondKeyboard by remember { mutableStateOf(false) }
    var showFadersFullScreen by remember { mutableStateOf(false) }
    LaunchedEffect(midiLearnArmed) {
        if (wasMidiLearnArmed && !midiLearnArmed) {
            tmTimbresExpanded = false
            showSecondKeyboard = false
            showFadersFullScreen = false
            showModulesAndFaders = false
        }
        wasMidiLearnArmed = midiLearnArmed
    }
    var showVsExclusive by remember { mutableStateOf(false) }

    var showMenuBar by remember { mutableStateOf(false) }
    var showCompactStageMenu by remember { mutableStateOf(false) }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var stageFocusMode by remember(uiSessionPrefs) {
        mutableStateOf(uiSessionPrefs.getString("stage_focus_mode", "NORMAL") ?: "NORMAL")
    }
    LaunchedEffect(stageFocusMode) {
        uiSessionPrefs.edit().putString("stage_focus_mode", stageFocusMode).apply()
    }
    var stageAutoChannelZoom by remember(uiSessionPrefs) { mutableStateOf(uiSessionPrefs.getBoolean("stage_auto_channel_zoom", true)) }
    var stageZoomStyle by remember(uiSessionPrefs) { mutableStateOf(uiSessionPrefs.getString("stage_zoom_style", "FOCUS") ?: "FOCUS") }
    var stageFocusedVolumeSlot by remember { mutableIntStateOf(-1) }
    var stageZoomSlot by remember { mutableIntStateOf(-1) }
    var stageZoomTrigger by remember { mutableIntStateOf(0) }
    var pendingStageRemove by remember { mutableStateOf<LayerUiState?>(null) }
    val stageVisibleChannels = remember(uiSessionPrefs) {
        androidx.compose.runtime.mutableStateListOf<Int>().apply {
            val saved = uiSessionPrefs.getString("stage_visible_channels", null)
            if (saved == null) addAll(0..7) else addAll(saved.split(",").mapNotNull { it.toIntOrNull() }.filter { it in 0..7 }.distinct().sorted())
            if (isEmpty()) add(0)
        }
    }
    var previousStageVolumes by remember { mutableStateOf(layers.associate { it.index to it.volume }) }
    val currentStageVolumes = layers.map { it.index to it.volume }
    LaunchedEffect(currentStageVolumes, stageAutoChannelZoom) {
        if (stageAutoChannelZoom) {
            val changed = currentStageVolumes.firstOrNull { (slot, value) ->
                previousStageVolumes[slot]?.let { kotlin.math.abs(value - it) > 0.0001f } == true
            }?.first
            previousStageVolumes = currentStageVolumes.toMap()
            if (changed != null) {
                if (stageZoomStyle == "CENTER") {
                    stageZoomSlot = changed
                    stageZoomTrigger++
                } else {
                    stageFocusedVolumeSlot = changed
                    delay(2000)
                    if (stageFocusedVolumeSlot == changed) stageFocusedVolumeSlot = -1
                }
            }
        } else {
            stageFocusedVolumeSlot = -1
            stageZoomSlot = -1
            previousStageVolumes = currentStageVolumes.toMap()
        }
    }
    LaunchedEffect(stageFocusedVolumeSlot, stageZoomStyle, stageAutoChannelZoom) {
        val focused = stageFocusedVolumeSlot
        if (stageAutoChannelZoom && stageZoomStyle == "FOCUS" && focused >= 0) {
            delay(2000)
            if (stageFocusedVolumeSlot == focused) stageFocusedVolumeSlot = -1
        }
    }
    LaunchedEffect(stageZoomTrigger, stageZoomStyle, stageZoomSlot, stageAutoChannelZoom) {
        if (stageAutoChannelZoom && stageZoomStyle == "CENTER" && stageZoomSlot >= 0) {
            val trigger = stageZoomTrigger
            delay(2000)
            if (stageZoomTrigger == trigger) stageZoomSlot = -1
        }
    }
    fun persistStageChannels() {
        uiSessionPrefs.edit().putString("stage_visible_channels", stageVisibleChannels.sorted().joinToString(",")).apply()
    }
    val keyboardFocusHeight by animateDpAsState(
        targetValue = when (stageFocusMode) {
            "PIANO" -> maxOf(keyboardHeightDp, 224).dp
            "CANAIS" -> 76.dp
            else -> maxOf(keyboardHeightDp, if (isLandscape) 184 else 200).dp
        },
        label = "stage-keyboard-focus"
    )
    val channelsFocusHeight by animateDpAsState(
        targetValue = when (stageFocusMode) {
            "PIANO" -> 128.dp
            "CANAIS" -> 340.dp
            else -> if (isLandscape) 190.dp else 224.dp
        },
        label = "stage-channels-focus"
    )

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
    val manualStartNote = (48 + keyboardOctaveShift * 12).coerceIn(24, 84)
    // Acompanha a oitava do controlador enquanto houver nota pressionada fora da região visível.
    val effectiveStartNote = if (midiFocusNote >= 0 && midiFocusNote !in manualStartNote..(manualStartNote + 23)) {
        ((midiFocusNote / 12) * 12).coerceIn(24, 108)
    } else manualStartNote

    if (showSecondKeyboard) {
        SecondIndependentKeyboardModal(
            palette = palette,
            toneLibrary = toneLibrary,
            onImportSingleFile = onImportSingleFile,
            onImportFolder = onImportFolder,
            onTriggerIndependentNote = { note, vel, _ -> runCatching { AudioBridge.nativeNoteOn(8, note, vel) } },
            onReleaseIndependentNote = { note -> runCatching { AudioBridge.nativeNoteOff(8, note) } },
            onSelectIndependentTone = { tone -> runCatching {
                AudioBridge.nativeSetLayerSoundPath(8, tone?.internalPath ?: "")
                if (tone != null && tone.bank >= 0 && tone.program >= 0) {
                    AudioBridge.nativeSetLayerBankPreset(8, tone.bank, tone.program)
                }
            } },
            onChangeIndependentVolume = { volume -> runCatching { AudioBridge.nativeSetLayerEnabled(8, true); AudioBridge.nativeSetLayerVolume(8, volume) } },
            onRequestMidiLearn = onRequestMidiLearn,
            onChangeIndependentSustain = { down -> runCatching { AudioBridge.nativeSetLayerSustain(8, down) } },
            onChangeIndependentPitchBend = { semitones -> runCatching { AudioBridge.nativeSetLayerPitchBend(8, semitones) } },
            onChangeIndependentRelease = { seconds -> runCatching { AudioBridge.nativeSetSecondKeyboardRelease(seconds) } },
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isLandscape) 4.dp else 8.dp, vertical = if (isLandscape) 3.dp else 6.dp)
            .background(palette.background),
        verticalArrangement = Arrangement.spacedBy(if (isLandscape) 4.dp else 6.dp)
    ) {
        if (tmTimbresExpanded && activeConfigSection == ConfigSection.TIMBRES) {
            OledToneGallery(
                slot = selectedSlotIndex,
                toneLibrary = toneLibrary,
                currentTone = activeSlot,
                onImportSingleFile = onImportSingleFile,
                onImportFolder = onImportFolder,
                onDismiss = { tmTimbresExpanded = false },
                onAssign = { tone -> onSelectToneForSlot(selectedSlotIndex, tone) }
            )
        } else if (tmTimbresExpanded) {
            TmTimbresConfigSheet(
                palette = palette,
                activeSection = activeConfigSection,
                onSelectSection = { activeConfigSection = it },
                activeSlot = activeSlot,
                toneLibrary = toneLibrary,
                importProgress = importProgress,
                selectedTheme = selectedTheme,
                onCycleTheme = {
                    val themes = StageThemeType.entries
                    val next = themes[(themes.indexOf(selectedTheme) + 1) % themes.size]
                    selectedTheme = next
                    prefs.edit().putString("theme_type", next.name).apply()
                },
                onCheckForUpdates = onCheckForUpdates,
                onPanic = onPanic,
                keyboardFormat = keyboardFormat,
                keyboardWhiteKeys = keyboardWhiteKeys,
                keyboardHeightDp = keyboardHeightDp,
                keyboardOctaveShift = keyboardOctaveShift,
                onKeyboardFormat = { keyboardFormat = it },
                onKeyboardWhiteKeys = { keyboardWhiteKeys = it },
                onKeyboardHeight = { keyboardHeightDp = it },
                onKeyboardOctaveShift = { keyboardOctaveShift = it },
                midiStatus = midiStatus,
                availableMidiDevices = availableMidiDevices,
                lastMidiEvent = lastMidiEvent,
                midiPortDiagnostics = midiPortDiagnostics,
                masterVolume = masterVolume,
                layers = layers,
                soloedSlot = soloedSlot,
                lastMidiSummary = lastMidiSummary,
                midiLearnArmed = midiLearnArmed,
                learnTargetAction = learnTargetAction,
                learnTargetSlot = learnTargetSlot,
                midiRules = midiRules,
                onImportSingleFile = onImportSingleFile,
                onImportFolder = onImportFolder,
                onSelectToneForSlot = { idx, tone ->
                    onSelectToneForSlot(idx, tone)
                },
                onArmMidiLearn = onArmMidiLearn,
                onCancelMidiLearn = onCancelMidiLearn,
                onDeleteMidiRule = onDeleteMidiRule,
                onRescanMidi = onRescanMidi,
                onSelectMidiDevice = onSelectMidiDevice,
                onSendMidiBankProgram = onSendMidiBankProgram,
                onSendMidiPitchBend = onSendMidiPitchBend,
                audioOutputs = audioOutputs,
                selectedAudioOutputKey = selectedAudioOutputKey,
                audioRouteStatus = audioRouteStatus,
                onSelectAudioOutput = onSelectAudioOutput,
                audioBufferBursts = audioBufferBursts,
                audioMaxVoices = audioMaxVoices,
                onAudioBufferBursts = onAudioBufferBursts,
                onAudioMaxVoices = onAudioMaxVoices,
                onClose = { tmTimbresExpanded = false }
            )
        }

        // A biblioteca ocupa a tela sozinha; o palco não é composto enquanto ela estiver aberta.
        if (!tmTimbresExpanded) {
        // Conteúdo do PALCO: teclado, controles, Segundo Teclado e mixer.
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 4.dp else 6.dp)
        ) {
            // Foco e modo de camadas ficam no painel MASTER; a faixa superior permanece livre.
            // Controles individuais de SLOT ficam nos próprios módulos.
            // Piano permanece montado nos três modos; somente altura e destaque mudam.
            Column(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (stageFocusMode == "PIANO") Brush.linearGradient(
                            listOf(Color(0xFF102B3D), Color(0xFF142033), Color(0xFF080D16))
                        ) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .border(
                        if (stageFocusMode == "PIANO") 2.dp else 0.dp,
                        if (stageFocusMode == "PIANO") palette.accentPrimary else Color.Transparent,
                        RoundedCornerShape(16.dp)
                    )
                    .padding(if (stageFocusMode == "PIANO") 3.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                CustomizablePianoKeyboard(
                    onNoteOn = onTriggerQuickPad,
                    onNoteOff = onReleaseQuickPad,
                    activeMidiNotes = activeMidiNotes,
                    height = keyboardFocusHeight,
                    startNote = effectiveStartNote,
                    whiteKeyCount = keyboardWhiteKeys,
                    keyFormat = keyboardFormat,
                    accentColor = palette.accentPrimary,
                    palette = palette
                )
            }

            // Faixas intermediárias removidas: controles concentrados no menu TEMAS.

            // CH 1–CH 8 e MASTER permanecem na composição; o foco muda apenas o espaço.
            Column(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (stageFocusMode == "CANAIS") Brush.linearGradient(
                            listOf(Color(0xFF132C2D), Color(0xFF14212B), Color(0xFF090F17))
                        ) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .border(
                        if (stageFocusMode == "CANAIS") 2.dp else 0.dp,
                        if (stageFocusMode == "CANAIS") Color(0xFF24C7A2) else Color.Transparent,
                        RoundedCornerShape(16.dp)
                    )
                    .padding(if (stageFocusMode == "CANAIS") 3.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(channelsFocusHeight),
                horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 3.dp else 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                        
                    horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 3.dp else 1.dp)
                ) {
                    layers.filter { it.index in stageVisibleChannels }.forEach { layer ->
                        val isStageVolumeFocused = stageAutoChannelZoom && stageFocusedVolumeSlot == layer.index
                        val stageFocusScale by androidx.compose.animation.core.animateFloatAsState(
                            targetValue = if (isStageVolumeFocused) 1.10f else 1f,
                            label = "stage-channel-volume-zoom"
                        )
                        val isSelected = layer.index == selectedSlotIndex
                        val channelColor = if (layer.isEnabled) palette.accentActive else palette.textSecondary
                        val borderColor = if (isSelected) palette.accentPrimary else palette.border
                        val shortName = layer.soundName
                            .replace("(SF2)", "")
                            .replace("(Pronto)", "")
                            .trim()

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleX = stageFocusScale
                                    scaleY = stageFocusScale
                                    translationY = if (isStageVolumeFocused) -5.dp.toPx() else 0f
                                }
                                .zIndex(if (isStageVolumeFocused) 2f else 0f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) palette.surfaceElevated else palette.surface)
                                .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
                                .padding(vertical = 3.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 3.dp else 4.dp)
                        ) {
                            val bankProgramLabel = if (layer.presetBank >= 0 && layer.presetProgram >= 0) "B${layer.presetBank} • P${layer.presetProgram}" else "BANCO -- • PROG --"
                            // OLED compacto na tela inicial do PALCO: mostra o timbre ativo e abre o seletor deste canal.
                            Column(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF06151B))
                                    .border(1.dp, if (isSelected) Color(0xFF22D3EE) else Color(0xFF24505A), RoundedCornerShape(6.dp))
                                    .clickable {
                                        onSelectSlot(layer.index)
                                        oledTonePickerSlot = layer.index
                                    }
                                    .padding(horizontal = 2.dp, vertical = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text("OLED • CH ${layer.index + 1}", color = Color(0xFF22D3EE), fontSize = 5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                                    Spacer(Modifier.width(2.dp))
                                    Box(Modifier.size(4.dp).clip(CircleShape).background(if (layer.isEnabled) Color(0xFF22C55E) else Color(0xFF64748B)))
                                    Text("×", Modifier.clickable { pendingStageRemove = layer }.padding(start = 3.dp), color = Color(0xFFFF7777), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                                Text(toneArtworkGlyph(layer.soundName), fontSize = 17.sp, maxLines = 1)
                                Text(
                                    shortName.ifBlank { "SEM TIMBRE" },
                                    color = if (layer.isEnabled) Color(0xFFE6FBFF) else Color(0xFF82909D),
                                    fontSize = 6.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 7.sp
                                )
                                Text(bankProgramLabel, color = Color(0xFF7FA8B2), fontSize = 4.sp, maxLines = 1, softWrap = false)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(1.dp), verticalAlignment = Alignment.CenterVertically) {
                                    repeat(5) { n ->
                                        Box(
                                            Modifier.weight(1f).height(2.dp).clip(RoundedCornerShape(2.dp))
                                                .background(if (layer.isEnabled && n < (layer.volume * 5f).toInt().coerceAtLeast(1)) Color(0xFF22D3EE) else Color(0xFF19313A))
                                        )
                                    }
                                    Text(if (layer.isEnabled) "ON" else "M", color = if (layer.isEnabled) Color(0xFF22C55E) else Color(0xFFF59E0B), fontSize = 4.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            ChannelLoadingIndicator(toneLoadingStates.getOrNull(layer.index), palette)

                            Column(
                                modifier = Modifier.fillMaxWidth().pointerInput(layer.index, stageAutoChannelZoom, stageZoomStyle) {
                                    detectTapGestures(onTap = {
                                        if (stageAutoChannelZoom) {
                                            if (stageZoomStyle == "CENTER") { stageZoomSlot = layer.index; stageZoomTrigger++ }
                                            else stageFocusedVolumeSlot = layer.index
                                        }
                                    })
                                },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("VOL", color = palette.textSecondary, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                    if (layer.index == (stageVisibleChannels.firstOrNull() ?: -1)) {
                                        Box {
                                            Box(
                                                modifier = Modifier.size(width = 20.dp, height = 14.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(palette.surfaceElevated)
                                                    .border(1.dp, palette.border, RoundedCornerShape(4.dp))
                                                    .clickable { showCompactStageMenu = true },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("⋯", color = palette.accentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black, lineHeight = 12.sp)
                                            }
                                            DropdownMenu(
                                                expanded = showCompactStageMenu,
                                                onDismissRequest = { showCompactStageMenu = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = {
                                                        Column {
                                                            Text("CONFIGURAÇÕES", fontWeight = FontWeight.Black)
                                                            Text("Central única • palco, canais, zoom e sistema", fontSize = 10.sp)
                                                        }
                                                    },
                                                    onClick = { showCompactStageMenu = false; showMenuBar = true }
                                                )
                                            } {
                                                DropdownMenuItem(
                                                    text = { Text("CANAIS ${stageVisibleChannels.size}/8") },
                                                    onClick = { showCompactStageMenu = false }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("− Remover último canal") },
                                                    enabled = stageVisibleChannels.size > 1,
                                                    onClick = {
                                                        pendingStageRemove = layers.firstOrNull { it.index == stageVisibleChannels.last() }
                                                        showCompactStageMenu = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("+ Adicionar canal") },
                                                    enabled = stageVisibleChannels.size < 8,
                                                    onClick = {
                                                        val next = (0..7).firstOrNull { it !in stageVisibleChannels }
                                                        if (next != null) { stageVisibleChannels.add(next); stageVisibleChannels.sort(); persistStageChannels() }
                                                        showCompactStageMenu = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(if (stageAutoChannelZoom) "Zoom automático: ligado" else "Zoom automático: desligado") },
                                                    onClick = {
                                                        stageAutoChannelZoom = !stageAutoChannelZoom
                                                        uiSessionPrefs.edit().putBoolean("stage_auto_channel_zoom", stageAutoChannelZoom).apply()
                                                        if (!stageAutoChannelZoom) { stageFocusedVolumeSlot = -1; stageZoomSlot = -1 }
                                                        showCompactStageMenu = false
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Tipo de zoom: " + if (stageZoomStyle == "CENTER") "CENTRAL • 60%" else "FOCO NO CANAL") },
                                                    onClick = {
                                                        stageZoomStyle = if (stageZoomStyle == "CENTER") "FOCUS" else "CENTER"
                                                        uiSessionPrefs.edit().putString("stage_zoom_style", stageZoomStyle).apply()
                                                        stageFocusedVolumeSlot = -1
                                                        stageZoomSlot = -1
                                                        showCompactStageMenu = false
                                                    }
                                                )
                                                HorizontalDivider()
                                                DropdownMenuItem(
                                                    text = { Text("Abrir HOME") },
                                                    onClick = { showCompactStageMenu = false; showMenuBar = true }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text(if (layerModeEnabled) "Desativar CAMADAS" else "Ativar CAMADAS") },
                                                    onClick = { showCompactStageMenu = false; onToggleLayerMode() }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Modo do palco: $stageFocusMode") },
                                                    onClick = {
                                                        stageFocusMode = when (stageFocusMode) {
                                                            "NORMAL" -> "PIANO"
                                                            "PIANO" -> "CANAIS"
                                                            else -> "NORMAL"
                                                        }
                                                        showCompactStageMenu = false
                                                    }
                                                )
                                                HorizontalDivider()
                                                DropdownMenuItem(
                                                    text = { Text("Exportar cena") },
                                                    onClick = { showCompactStageMenu = false; onExportScene() }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Importar cena") },
                                                    onClick = { showCompactStageMenu = false; onImportScene() }
                                                )
                                            }
                                        }
                                    }
                                }
                                BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    WorkstationChannelKnob(
                                        value = layer.volume,
                                        enabled = layer.isEnabled && layer.volume > 0.001f,
                                        onValueChange = {
                                            if (stageAutoChannelZoom && stageZoomStyle == "FOCUS") stageFocusedVolumeSlot = layer.index
                                            if (stageAutoChannelZoom && stageZoomStyle == "CENTER") { stageZoomSlot = layer.index; stageZoomTrigger++ }
                                            onChangeSlotVolume(layer.index, it)
                                        },
                                        dialSize = maxWidth.coerceAtMost(if (isLandscape) 58.dp else 42.dp).coerceAtLeast(34.dp),
                                        onLongPress = { onRequestMidiLearn("SLOT_VOL", layer.index) },
                                        onTap = {
                                            if (stageAutoChannelZoom) {
                                                if (stageZoomStyle == "CENTER") { stageZoomSlot = layer.index; stageZoomTrigger++ }
                                                else stageFocusedVolumeSlot = layer.index
                                            }
                                        }
                                    )
                                }
                                Text("${(layer.volume * 100).roundToInt()}%", color = palette.accentActive, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                if (layer.index == (stageVisibleChannels.firstOrNull() ?: -1)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                            ConsoleKnob(
                                                label = "MASTER",
                                                value = masterVolume,
                                                onValueChange = onChangeMasterVolume,
                                                accentColor = palette.accentPrimary,
                                                palette = palette,
                                                size = 27.dp,
                                                valueText = "${(masterVolume * 100).roundToInt()}%",
                                                onLongPress = { onRequestMidiLearn("MASTER_VOL", selectedSlotIndex) }
                                            )
                                        }
                                        Box(
                                            modifier = Modifier.width(34.dp).height(22.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(palette.danger.copy(alpha = 0.14f))
                                                .border(1.dp, palette.danger.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
                                                .clickable(onClick = onPanic),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("PANIC", color = palette.danger, fontSize = 6.sp, fontWeight = FontWeight.Black, maxLines = 1)
                                        }
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text("PAN", color = palette.textSecondary, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                Box(
                                    modifier = Modifier.fillMaxWidth()
                                        .height(if (isLandscape) 28.dp else 24.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (!layer.isEnabled) palette.surfaceElevated else Color(0xFF142B34))
                                        .border(1.dp, if (layer.isEnabled) palette.accentPrimary else palette.border, RoundedCornerShape(5.dp))
                                        .pointerInput(layer.index, layer.pan) {
                                            detectTapGestures(
                                                onTap = {
                                                    // Ciclo fixo: CENTRO → ESQUERDA → DIREITA → CENTRO.
                                                    val nextPan = when {
                                                        layer.pan <= -0.5f -> 1f
                                                        layer.pan >= 0.5f -> 0f
                                                        else -> -1f
                                                    }
                                                    onChangeSlotPan(layer.index, nextPan)
                                                },
                                                onLongPress = { onRequestMidiLearn("SLOT_PAN", layer.index) }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        when { layer.pan < -0.5f -> "◀ ESQ"; layer.pan > 0.5f -> "DIR ▶"; else -> "● CENTRO" },
                                        color = if (layer.isEnabled) palette.accentPrimary else palette.textSecondary,
                                        fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(5.dp))
                                        .background(if (layer.isEnabled) palette.accentActive.copy(alpha = 0.22f) else palette.surfaceElevated)
                                        .border(1.dp, if (layer.isEnabled) palette.accentActive else palette.border, RoundedCornerShape(5.dp))
                                        .clickable { onToggleSlot(layer.index) }.padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (layer.isEnabled) "ON" else "MUTE", color = if (layer.isEnabled) palette.accentActive else palette.textSecondary, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                }
                                Box(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(5.dp))
                                        .background(if (soloedSlot == layer.index) Color(0xFFFFB547).copy(alpha = 0.20f) else palette.surfaceElevated)
                                        .border(1.dp, if (soloedSlot == layer.index) Color(0xFFFFB547) else palette.border, RoundedCornerShape(5.dp))
                                        .clickable { onSoloSlot(layer.index) }.padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("SOLO", color = if (soloedSlot == layer.index) Color(0xFFFFB547) else palette.textSecondary, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.width(2.dp))
            }
            }

        }
        }
    }

    if (stageAutoChannelZoom && stageZoomStyle == "CENTER" && stageZoomSlot >= 0) {
        val zoomLayer = layers.firstOrNull { it.index == stageZoomSlot }
        if (zoomLayer != null) {
            val zoomShortName = zoomLayer.soundName.replace("(SF2)", "").replace("(Pronto)", "").trim()
            val zoomBankProgram = if (zoomLayer.presetBank >= 0 && zoomLayer.presetProgram >= 0) "B${zoomLayer.presetBank}  •  P${zoomLayer.presetProgram}" else "BANCO --  •  PROG --"
            val oledCyan = Color(0xFF36E8FF)
            val oledBlue = Color(0xFF397BFF)
            val oledGreen = Color(0xFF4DFFB5)
            val oledGlow by rememberInfiniteTransition(label = "channel-oled-glow").animateFloat(
                initialValue = 0.58f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(animation = tween(1450), repeatMode = RepeatMode.Reverse),
                label = "channel-oled-glow-alpha"
            )
            var panelEntered by remember(zoomLayer.index) { mutableStateOf(false) }
            LaunchedEffect(zoomLayer.index) { panelEntered = true }
            val panelScale by animateFloatAsState(
                targetValue = if (panelEntered) 1f else 0.94f,
                animationSpec = tween(280),
                label = "channel-oled-entry"
            )
            Dialog(
                onDismissRequest = { stageZoomSlot = -1 },
                properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = true)
            ) {
                Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.80f).widthIn(max = 430.dp).fillMaxHeight(0.80f)
                            .graphicsLayer { scaleX = panelScale; scaleY = panelScale }
                            .border(1.5.dp, Brush.linearGradient(listOf(oledCyan.copy(alpha = oledGlow), oledBlue, Color(0xFF172C48))), RoundedCornerShape(26.dp)),
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF05090F)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 28.dp)
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF111E30), Color(0xFF070C14), Color(0xFF030609)))))
                            Column(
                                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        // Painel OLED premium com proporção compacta, acabamento 3D e brilho animado.
                                        Text("TM  •  PERFORMANCE", color = oledCyan, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                                        Text("CHANNEL 0${zoomLayer.index + 1}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Box(Modifier.clip(CircleShape).background(if (zoomLayer.isEnabled) oledGreen.copy(alpha = 0.14f) else Color(0xFF3A2730))
                                            .border(1.dp, if (zoomLayer.isEnabled) oledGreen.copy(alpha = 0.7f) else Color(0xFFFF7185), CircleShape).padding(horizontal = 10.dp, vertical = 5.dp)) {
                                            Text(if (zoomLayer.isEnabled) "● LIVE" else "● MUTED", color = if (zoomLayer.isEnabled) oledGreen else Color(0xFFFF8798), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                        }
                                        IconButton(onClick = { stageZoomSlot = -1 }) { Icon(Icons.Default.Close, contentDescription = "Fechar zoom", tint = Color(0xFFB9D8E8)) }
                                    }
                                }

                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF092536), Color(0xFF07131F), Color(0xFF050B12))))
                                        .border(1.dp, oledCyan.copy(alpha = 0.45f + 0.35f * oledGlow), RoundedCornerShape(18.dp))
                                        .clickable { oledTonePickerSlot = zoomLayer.index; stageZoomSlot = -1 }
                                        .padding(13.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("OLED SOUND ENGINE", color = oledCyan, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.3.sp)
                                        Text(zoomBankProgram, color = Color(0xFF7DAFC4), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Box(Modifier.size(76.dp).clip(RoundedCornerShape(15.dp))
                                            .background(Brush.radialGradient(listOf(Color(0xFF1C7191), Color(0xFF102B43), Color(0xFF08131E))))
                                            .border(1.dp, oledCyan.copy(alpha = 0.55f), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                                            Text(toneArtworkGlyph(zoomLayer.soundName), fontSize = 38.sp, maxLines = 1)
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text(zoomShortName.ifBlank { "SEM TIMBRE" }, color = Color(0xFFF0FBFF), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text("PRESET  •  CH ${zoomLayer.index + 1}", color = Color(0xFF84B6C8), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                                repeat(12) { n ->
                                                    val active = zoomLayer.isEnabled && n < (zoomLayer.volume * 12f).toInt().coerceAtLeast(1)
                                                    Box(Modifier.weight(1f).height(if (n % 3 == 0) 8.dp else 5.dp).clip(RoundedCornerShape(3.dp))
                                                        .background(if (active) oledCyan.copy(alpha = oledGlow) else Color(0xFF193342)))
                                                }
                                            }
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                        Text("TOQUE PARA ABRIR A GALERIA DE TIMBRES  ›", color = oledCyan, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
                                    }
                                }
                                ChannelLoadingIndicator(toneLoadingStates.getOrNull(zoomLayer.index), palette)

                                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF172638), Color(0xFF0A111B))))
                                    .border(1.dp, Color(0xFF35516A), RoundedCornerShape(18.dp)).padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text("CHANNEL LEVEL", color = Color(0xFF8CAFC2), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                                        Text("${(zoomLayer.volume * 100).roundToInt()}%", color = oledCyan, fontSize = 27.sp, fontWeight = FontWeight.Black)
                                        Text(if (zoomLayer.volume <= 0.001f) "OUTPUT OFF" else "SIGNAL ACTIVE", color = if (zoomLayer.volume <= 0.001f) Color(0xFFFFB36B) else oledGreen, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                    WorkstationChannelKnob(
                                        value = zoomLayer.volume,
                                        enabled = zoomLayer.isEnabled && zoomLayer.volume > 0.001f,
                                        onValueChange = { stageZoomSlot = zoomLayer.index; stageZoomTrigger++; onChangeSlotVolume(zoomLayer.index, it) },
                                        dialSize = 104.dp,
                                        onLongPress = { onRequestMidiLearn("SLOT_VOL", zoomLayer.index) },
                                        onTap = { stageZoomTrigger++ }
                                    )
                                }

                                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF0D1520))
                                    .border(1.dp, Color(0xFF263C52), RoundedCornerShape(18.dp)).padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Text("CHANNEL CONTROL", color = Color(0xFF9CB9CC), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                                    Text("PAN POSITION", color = Color(0xFF7896AA), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(-1f, 0f, 1f).forEach { panValue ->
                                            val selected = if (panValue < 0f) zoomLayer.pan < -0.5f else if (panValue > 0f) zoomLayer.pan > 0.5f else kotlin.math.abs(zoomLayer.pan) <= 0.5f
                                            Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (selected) Color(0xFF123B50) else Color(0xFF111D2A))
                                                .border(1.dp, if (selected) oledCyan.copy(alpha = 0.9f) else Color(0xFF2A3B4C), RoundedCornerShape(9.dp))
                                                .clickable { onChangeSlotPan(zoomLayer.index, panValue); stageZoomTrigger++ }.padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center) {
                                                Text(when (panValue) { -1f -> "◀ LEFT"; 1f -> "RIGHT ▶"; else -> "● CENTER" },
                                                    color = if (selected) oledCyan else Color(0xFF8FA5B7), fontSize = 8.sp, fontWeight = FontWeight.Black)
                                            }
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onToggleSlot(zoomLayer.index); stageZoomTrigger++ }, modifier = Modifier.weight(1f).height(42.dp),
                                            shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.buttonColors(
                                                containerColor = if (zoomLayer.isEnabled) Color(0xFF0D4739) else Color(0xFF202A35),
                                                contentColor = if (zoomLayer.isEnabled) oledGreen else Color(0xFF9AA9B8)
                                            )) { Text(if (zoomLayer.isEnabled) "POWER  ON" else "POWER  OFF", fontSize = 9.sp, fontWeight = FontWeight.Black) }
                                        Button(onClick = { onSoloSlot(zoomLayer.index); stageZoomTrigger++ }, modifier = Modifier.weight(1f).height(42.dp),
                                            shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.buttonColors(
                                                containerColor = if (soloedSlot == zoomLayer.index) Color(0xFF59401A) else Color(0xFF202A35),
                                                contentColor = if (soloedSlot == zoomLayer.index) Color(0xFFFFC66D) else Color(0xFF9AA9B8)
                                            )) { Text(if (soloedSlot == zoomLayer.index) "SOLO  ACTIVE" else "SOLO", fontSize = 9.sp, fontWeight = FontWeight.Black) }
                                    }
                                    if (zoomLayer.index == (stageVisibleChannels.firstOrNull() ?: -1)) {
                                        HorizontalDivider(color = Color(0xFF263C52))
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text("MASTER OUTPUT", color = Color(0xFF8CAFC2), fontSize = 8.sp, fontWeight = FontWeight.Black)
                                                Text("${(masterVolume * 100).roundToInt()}%", color = Color(0xFFD8F4FF), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                            ConsoleKnob(label = "MASTER", value = masterVolume,
                                                onValueChange = { onChangeMasterVolume(it); stageZoomTrigger++ },
                                                accentColor = oledBlue, palette = palette, size = 46.dp,
                                                valueText = "${(masterVolume * 100).roundToInt()}%",
                                                onLongPress = { onRequestMidiLearn("MASTER_VOL", selectedSlotIndex) })
                                            Button(onClick = { onPanic(); stageZoomTrigger++ }, shape = RoundedCornerShape(9.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4B1E2A), contentColor = Color(0xFFFF8FA3))) {
                                                Text("PANIC", fontSize = 9.sp, fontWeight = FontWeight.Black)
                                            }
                                        }
                                    }
                                }
                                Text("TOQUE E AJUSTE  •  FECHA APÓS 2 SEGUNDOS", color = Color(0xFF587286), fontSize = 7.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, letterSpacing = 0.5.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (oledTonePickerSlot != null) {
        val slot = oledTonePickerSlot!!
        ChannelToneOledPicker(
            slot = slot,
            currentTone = layers.firstOrNull { it.index == slot },
            toneLibrary = toneLibrary,
            onImportSingleFile = onImportSingleFile,
            onImportFolder = onImportFolder,
            onDismiss = { oledTonePickerSlot = null },
            onSelectTone = { tone ->
                val arrangerTarget = arrangerGalleryTrack
                if (arrangerTarget != null) {
                    onArrangerAssignTone(arrangerTarget, tone)
                    arrangerGalleryTrack = null
                } else {
                    onSelectToneForSlot(slot, tone)
                }
                oledTonePickerSlot = null
            }
        )
    }

    if (showModulesAndFaders && !tmTimbresExpanded && "menu_modules" !in AppTabRegistry.loadHidden(context)) {
        ModulesAndFadersScreen(
            palette = palette,
            midiStatus = midiStatus,
            layers = layers,
            selectedSlotIndex = selectedSlotIndex,
            activeNoteSlot = activeNoteSlot,
            soloedSlot = soloedSlot,
            masterVolume = masterVolume,
            toneLibrary = toneLibrary,
            onImportSingleFile = onImportSingleFile,
            onImportFolder = onImportFolder,
            bpm = arrangerUi.bpm,
            onTapTempo = onArrangerTapTempo,
            onTriggerQuickPad = onTriggerQuickPad,
            onReleaseQuickPad = onReleaseQuickPad,
            onSelectSlot = onSelectSlot,
            onToggleSlot = onToggleSlot,
            onSoloSlot = onSoloSlot,
            onChangeSlotVolume = onChangeSlotVolume,
            onChangeSlotPan = onChangeSlotPan,
            onChangeSlotTranspose = onChangeSlotTranspose,
            onChangeMasterVolume = onChangeMasterVolume,
            onRequestMidiLearn = onRequestMidiLearn,
            onOpenFx = { showFadersFullScreen = true },
            onSelectToneForSlot = onSelectToneForSlot,
            onReleaseChannel = onReleaseChannel,
            onPanic = onPanic,
            onDismiss = { showModulesAndFaders = false }
        )
    }

    pendingStageRemove?.let { layer ->
        Dialog(onDismissRequest = { pendingStageRemove = null }) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF080D12)), shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.5.dp, Color(0xFF22D3EE), RoundedCornerShape(12.dp))) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("CONFIRMAR REMOÇÃO", color = Color(0xFF22D3EE), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Remover CH ${layer.index + 1} • ${layer.soundName.substringBefore(" (").ifBlank { "sem timbre" }} da tela do mixer? Timbre, volume e PAN serão preservados.", color = Color.White, fontSize = 14.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { pendingStageRemove = null }, modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26313A), contentColor = Color.White)) { Text("CANCELAR") }
                        Button(enabled = stageVisibleChannels.size > 1, onClick = {
                            stageVisibleChannels.remove(layer.index)
                            onReleaseChannel(layer.index)
                            persistStageChannels()
                            pendingStageRemove = null
                        }, modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B252D), contentColor = Color.White)) { Text("EXCLUIR") }
                    }
                }
            }
        }
    }

    if (showMenuBar) {
        HomeMenuDialog(
            palette = palette, midiStatus = midiStatus, lastMidiSummary = lastMidiSummary,
            importProgress = importProgress, selectedTheme = selectedTheme, keyboardFormat = keyboardFormat,
            keyboardWhiteKeys = keyboardWhiteKeys, keyboardHeightDp = keyboardHeightDp, keyboardOctaveShift = keyboardOctaveShift,
            onCycleTheme = {
                val themes = StageThemeType.entries
                val next = themes[(themes.indexOf(selectedTheme) + 1) % themes.size]
                selectedTheme = next
                prefs.edit().putString("theme_type", next.name).apply()
            },
            onKeyboardFormat = { keyboardFormat = it }, onKeyboardWhiteKeys = { keyboardWhiteKeys = it },
            onKeyboardHeight = { keyboardHeightDp = it }, onKeyboardOctaveShift = { keyboardOctaveShift = it },
            onCheckForUpdates = onCheckForUpdates, onPause = onPanic,
            screenOrientation = screenOrientation, onScreenOrientation = ::setScreenOrientation,
            visibleChannels = stageVisibleChannels.toList(),
            autoChannelZoom = stageAutoChannelZoom, zoomStyle = stageZoomStyle,
            layerModeEnabled = layerModeEnabled, focusMode = stageFocusMode,
            onAddChannel = {
                val next = (0..7).firstOrNull { it !in stageVisibleChannels }
                if (next != null) { stageVisibleChannels.add(next); stageVisibleChannels.sort(); persistStageChannels() }
            },
            onRemoveChannel = {
                if (stageVisibleChannels.size > 1) {
                    pendingStageRemove = layers.firstOrNull { it.index == stageVisibleChannels.last() }
                }
            },
            onToggleAutoZoom = {
                stageAutoChannelZoom = !stageAutoChannelZoom
                uiSessionPrefs.edit().putBoolean("stage_auto_channel_zoom", stageAutoChannelZoom).apply()
                if (!stageAutoChannelZoom) { stageFocusedVolumeSlot = -1; stageZoomSlot = -1 }
            },
            onToggleZoomStyle = {
                stageZoomStyle = if (stageZoomStyle == "CENTER") "FOCUS" else "CENTER"
                uiSessionPrefs.edit().putString("stage_zoom_style", stageZoomStyle).apply()
                stageFocusedVolumeSlot = -1; stageZoomSlot = -1
            },
            onToggleLayerMode = onToggleLayerMode,
            onCycleFocusMode = {
                stageFocusMode = when (stageFocusMode) { "NORMAL" -> "PIANO"; "PIANO" -> "CANAIS"; else -> "NORMAL" }
            },
            onExportScene = onExportScene, onImportScene = onImportScene,
            onDismiss = { showMenuBar = false },
            onMenu = { item ->
                showMenuBar = false
                when (item) {
                    "MÓDULOS" -> showModulesAndFaders = true
                    "PALCO" -> {
                        showModulesAndFaders = false; tmTimbresExpanded = false
                        showSecondKeyboard = false; showFadersFullScreen = false; showVsExclusive = false
                    }
                    "TIMBRES" -> {
                        showModulesAndFaders = false
                        showSecondKeyboard = false
                        showFadersFullScreen = false
                        showVsExclusive = false
                        activeConfigSection = ConfigSection.TIMBRES
                        tmTimbresExpanded = true
                    }
                    "MIDI" -> {
                        showModulesAndFaders = false
                        showSecondKeyboard = false
                        showFadersFullScreen = false
                        showVsExclusive = false
                        activeConfigSection = ConfigSection.MIDI
                        tmTimbresExpanded = true
                    }
                    "FADERS" -> showFadersFullScreen = true
                    "ARRANJADOR" -> showArrangerStudio = true
                    "VS" -> showVsExclusive = true
                    "CIFRAS" -> showChordSheet = true
                    "PANIC" -> onPanic()
                    "TM CONFIG" -> {
                        showModulesAndFaders = false
                        showSecondKeyboard = false
                        showFadersFullScreen = false
                        showVsExclusive = false
                        activeConfigSection = ConfigSection.MIDI
                        tmTimbresExpanded = true
                    }
                }
            },
        )
    }

    if (showArrangerStudio) {
        ArrangerStudioDialog(
            palette = palette,
            state = arrangerUi,
            tracks = arrangerTracks,
            sectionSettings = arrangerSectionSettings,
            toneLibrary = toneLibrary,
            onDismiss = { showArrangerStudio = false },
            onPlay = onArrangerPlay,
            onStyle = onArrangerStyle,
            onSection = onArrangerSection,
            onTempo = onArrangerTempo,
            onBassLock = onArrangerBassLock,
            onTrackChange = onArrangerTrackChange,
            onAssignTone = onArrangerAssignTone,
            onSectionSettings = onArrangerSectionSettings,
            onTapTempo = onArrangerTapTempo,
            onSave = onArrangerSaveStyle,
            onDuplicate = onArrangerDuplicateStyle,
            onRename = onArrangerRenameStyle,
            onExport = onArrangerExportStyle,
            onImport = onArrangerImportStyle,
            onOpenToneGallery = { track ->
                arrangerGalleryTrack = track
                oledTonePickerSlot = track.layer
            }
        )
    }

    if (showChordSheet) {
        ChordSheetOverlay(onClose = { showChordSheet = false })
    }
    }
}
 
@Composable
private fun ArrangerStudioDialog(
    palette: StageThemePalette,
    state: ArrangerUiState,
    tracks: Map<ArrangerTrack, ArrangerTrackSettings>,
    sectionSettings: Map<ArrangementSection, ArrangerSectionSettings>,
    toneLibrary: List<ImportedToneItem>,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onStyle: (GospelStyle) -> Unit,
    onSection: (ArrangementSection) -> Unit,
    onTempo: (Int) -> Unit,
    onBassLock: (Boolean) -> Unit,
    onTrackChange: (ArrangerTrack, ArrangerTrackSettings) -> Unit,
    onAssignTone: (ArrangerTrack, ImportedToneItem?) -> Unit,
    onSectionSettings: (ArrangementSection, ArrangerSectionSettings) -> Unit,
    onTapTempo: () -> Unit,
    onSave: () -> Unit,
    onDuplicate: () -> Unit,
    onRename: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onOpenToneGallery: (ArrangerTrack) -> Unit
) {
    var toneMenu by remember { mutableStateOf<ArrangerTrack?>(null) }
    var editorSection by remember(state.section) { mutableStateOf(state.section) }
    val editor = sectionSettings[editorSection] ?: ArrangerSectionSettings()
    val inactiveButtonColors = ButtonDefaults.buttonColors(
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    )
    val activeButtonColors = ButtonDefaults.buttonColors(
        containerColor = palette.accentPrimary,
        contentColor = Color.White
    )
    val compactShape = RoundedCornerShape(9.dp)
    val compactPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)

    @Composable
    fun CompactButton(
        label: String,
        modifier: Modifier = Modifier,
        active: Boolean = false,
        onClick: () -> Unit
    ) {
        Button(
            onClick = onClick,
            modifier = modifier.height(36.dp),
            shape = compactShape,
            contentPadding = compactPadding,
            border = if (active) null else androidx.compose.foundation.BorderStroke(1.dp, palette.border),
            colors = if (active) activeButtonColors else inactiveButtonColors
        ) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, color = if (active) Color.White else palette.textPrimary)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Card(
            modifier = Modifier.fillMaxSize().padding(6.dp).border(1.dp, palette.accentPrimary, RoundedCornerShape(12.dp)),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = palette.background)
        ) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 9.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("ARRANJADOR INTELIGENTE", color = palette.accentPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(if (state.playing) palette.accentActive else palette.textSecondary))
                            Text("BAR ${state.bar} • ${state.section.name} • ${state.chord}", color = palette.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                    }
                    CompactButton("FECHAR", active = false, onClick = onDismiss)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    CompactButton(if (state.playing) "PARAR" else "PLAY", Modifier.weight(1.15f), active = true, onClick = onPlay)
                    CompactButton("−", Modifier.weight(0.55f), onClick = { onTempo(state.bpm - 1) })
                    Box(Modifier.weight(0.85f), contentAlignment = Alignment.Center) {
                        Text("${state.bpm} BPM", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                    CompactButton("+", Modifier.weight(0.55f), onClick = { onTempo(state.bpm + 1) })
                    CompactButton("TAP", Modifier.weight(0.75f), onClick = onTapTempo)
                    CompactButton(if (state.bassLock) "BASS LOCK ON" else "BASS LOCK OFF", Modifier.weight(1.25f), active = state.bassLock, onClick = { onBassLock(!state.bassLock) })
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GospelStyle.entries.forEach { style ->
                        CompactButton(
                            when (style) {
                                GospelStyle.WORSHIP_44 -> "Worship 4/4"
                                GospelStyle.WORSHIP_68 -> "Worship 6/8"
                                GospelStyle.POP_WORSHIP -> "Pop Worship"
                                GospelStyle.BLACK_GOSPEL -> "Groove / Black Gospel"
                                GospelStyle.PENTECOSTAL -> "Pentecostal Moderno"
                            },
                            modifier = Modifier.weight(1f),
                            active = state.style == style,
                            onClick = { onStyle(style) }
                        )
                    }
                }

                val sections = listOf(
                    ArrangementSection.INTRO, ArrangementSection.VERSE,
                    ArrangementSection.CHORUS, ArrangementSection.BRIDGE,
                    ArrangementSection.FILL, ArrangementSection.FILL_IN,
                    ArrangementSection.BREAK, ArrangementSection.ENDING
                )
                sections.chunked(4).forEach { group ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        group.forEach { section ->
                            CompactButton(
                                section.name.replace('_', ' '),
                                modifier = Modifier.weight(1f),
                                active = state.section == section,
                                onClick = { onSection(section); editorSection = section }
                            )
                        }
                    }
                }

                Text("PISTAS INDEPENDENTES • SF2", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)

                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(ArrangerTrack.DRUMS, ArrangerTrack.BASS, ArrangerTrack.PAD, ArrangerTrack.GUITAR_ARP, ArrangerTrack.KEYS, ArrangerTrack.PERCUSSION).forEach { track ->
                        val setting = tracks[track] ?: ArrangerTrackSettings()
                        var expanded by remember(track) { mutableStateOf(false) }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = palette.surface),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(track.title, color = palette.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.widthIn(min = 62.dp, max = 88.dp), maxLines = 1)
                                Text("VOL", color = palette.textSecondary, fontSize = 8.sp)
                                Slider(
                                    value = setting.volume,
                                    onValueChange = {
                                        val volume = it.coerceIn(0f, 1f)
                                        onTrackChange(track, setting.copy(volume = volume, enabled = volume > 0.001f))
                                    },
                                    modifier = Modifier.weight(1f).height(30.dp)
                                )
                                Text("${(setting.volume * 100).toInt()}%", color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                CompactButton(if (setting.enabled) "ON" else "MUTE", active = setting.enabled, onClick = { onTrackChange(track, setting.copy(enabled = !setting.enabled)) })
                                CompactButton(
                                    if (setting.soundFontPath.isBlank()) "SF2 +" else "SF2",
                                    onClick = { onOpenToneGallery(track) }
                                )
                            }
                        }
                    }

                    Text("EDITOR DE SEÇÃO • ${editorSection.name.replace('_', ' ')}", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        CompactButton("− COMP", onClick = { onSectionSettings(editorSection, editor.copy(bars = (editor.bars - 1).coerceAtLeast(1))) })
                        Text("${editor.bars} compassos", color = palette.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        CompactButton("+ COMP", onClick = { onSectionSettings(editorSection, editor.copy(bars = (editor.bars + 1).coerceAtMost(32))) })
                        Text("DENSIDADE", color = palette.textSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Slider(value = editor.density, onValueChange = { onSectionSettings(editorSection, editor.copy(density = it)) }, modifier = Modifier.weight(1.1f).height(30.dp))
                        Text("${(editor.density * 100).toInt()}%", color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("SWING", color = palette.textSecondary, fontSize = 9.sp)
                        Slider(value = editor.swing + 0.5f, onValueChange = { onSectionSettings(editorSection, editor.copy(swing = it - 0.5f)) }, modifier = Modifier.weight(1f).height(30.dp))
                        Text("${(editor.swing * 100).toInt()}%", color = palette.textPrimary, fontSize = 9.sp)
                        CompactButton("KIT −", onClick = { onSectionSettings(editorSection, editor.copy(drumKit = (editor.drumKit - 1).coerceAtLeast(0))) })
                        Text("KIT ${editor.drumKit}", color = palette.textPrimary, fontSize = 9.sp)
                        CompactButton("KIT +", onClick = { onSectionSettings(editorSection, editor.copy(drumKit = (editor.drumKit + 1).coerceAtMost(127))) })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompactButton("BAIXO −", onClick = { onSectionSettings(editorSection, editor.copy(bassPreset = (editor.bassPreset - 1).coerceAtLeast(0))) })
                        Text("SF2 ${editor.bassPreset}", color = palette.textPrimary, fontSize = 9.sp)
                        CompactButton("BAIXO +", onClick = { onSectionSettings(editorSection, editor.copy(bassPreset = (editor.bassPreset + 1).coerceAtMost(127))) })
                        Spacer(Modifier.weight(1f))
                        CompactButton("SALVAR", onClick = onSave)
                        CompactButton("DUPLICAR", onClick = onDuplicate)
                        CompactButton("RENOMEAR", onClick = onRename)
                        CompactButton("EXPORTAR", onClick = onExport)
                        CompactButton("IMPORTAR", onClick = onImport)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

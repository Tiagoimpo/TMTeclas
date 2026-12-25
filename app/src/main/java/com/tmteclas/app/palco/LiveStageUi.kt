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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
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
    val midiChannel: Int = 0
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

private enum class MenuBarStyle(val label: String, val description: String) {
    SLIM_DARK("Slim Dark", "Grafite discreto e compacto"),
    GLASS("Glass", "Translúcido com acabamento fosco"),
    STUDIO("Studio", "Painel de equipamento musical"),
    MINIMAL("Minimal", "Somente os nomes, sem moldura")
}

private enum class ScreenBorderStyle(val label: String) {
    SLIM_DARK("Slim Dark"),
    NONE("Sem borda")
}

enum class KeyFormat(val label: String) {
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
    label: String, value: Float, onValueChange: (Float) -> Unit,
    accentColor: Color = OledPalette.AccentCyan, size: Dp = 56.dp, valueText: String? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(size).pointerInput(value) {
            detectVerticalDragGestures { _, drag -> onValueChange((value - drag / 210f).coerceIn(0f, 1f)) }
        }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val outer = this.size.minDimension * 0.47f
                val ring = this.size.minDimension * 0.105f
                val arcTop = Offset(c.x - outer + ring, c.y - outer + ring)
                val arcSize = Size((outer - ring) * 2f, (outer - ring) * 2f)
                drawCircle(Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFF0B1220), Color(0xFF94A3B8))), outer, c)
                drawCircle(Color(0xFF020617), outer - ring * 0.35f, c)
                drawArc(Color(0xFF263445), 135f, 270f, false, arcTop, arcSize, style = Stroke(ring, cap = StrokeCap.Round))
                drawArc(Brush.sweepGradient(listOf(accentColor.copy(alpha = 0.55f), accentColor, Color(0xFFE2E8F0), accentColor), c),
                    135f, 270f * value.coerceIn(0f, 1f), false, arcTop, arcSize, style = Stroke(ring, cap = StrokeCap.Round))
                for (tick in 0..10) {
                    val a = (135.0 + tick * 27.0) * PI / 180.0
                    val inner = outer - ring * 1.65f; val end = outer - ring * 1.05f
                    drawLine(if (tick / 10f <= value) accentColor else Color(0xFF64748B),
                        Offset(c.x + (cos(a) * inner).toFloat(), c.y + (sin(a) * inner).toFloat()),
                        Offset(c.x + (cos(a) * end).toFloat(), c.y + (sin(a) * end).toFloat()),
                        if (tick % 5 == 0) 2.dp.toPx() else 1.dp.toPx(), cap = StrokeCap.Round)
                }
                val face = outer - ring * 1.85f
                drawCircle(Brush.radialGradient(listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF080D16)),
                    Offset(c.x - face * 0.28f, c.y - face * 0.34f), face * 1.65f), face, c)
                drawCircle(Color(0xFF94A3B8).copy(alpha = 0.35f), face, c, style = Stroke(1.dp.toPx()))
                val a = (135.0 + 270.0 * value.coerceIn(0f, 1f)) * PI / 180.0
                val p1 = face * 0.18f; val p2 = face * 0.78f
                drawLine(Color(0xFF020617), Offset(c.x + (cos(a) * p1).toFloat() + 1.dp.toPx(), c.y + (sin(a) * p1).toFloat() + 1.dp.toPx()),
                    Offset(c.x + (cos(a) * p2).toFloat() + 1.dp.toPx(), c.y + (sin(a) * p2).toFloat() + 1.dp.toPx()), 4.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFF8FAFC), Offset(c.x + (cos(a) * p1).toFloat(), c.y + (sin(a) * p1).toFloat()),
                    Offset(c.x + (cos(a) * p2).toFloat(), c.y + (sin(a) * p2).toFloat()), 2.5.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color(0xFFCBD5E1), 2.dp.toPx(), c)
            }
        }
        Text(label, color = OledPalette.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (valueText != null) Text(valueText, color = accentColor, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun VerticalConsoleFader(value: Float, onValueChange: (Float) -> Unit, accentColor: Color, modifier: Modifier = Modifier) {
    Box(modifier.width(50.dp).pointerInput(onValueChange) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val height = size.height.coerceAtLeast(1)
            fun updateFromTouch(y: Float) {
                onValueChange(1f - (y / height).coerceIn(0f, 1f))
            }
            // O toque já posiciona o fader; manter pressionado e arrastar altera
            // o volume continuamente, sem exigir que o usuário acerte o cursor.
            updateFromTouch(down.position.y)
            down.consume()
            do {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull() ?: break
                if (change.pressed) {
                    updateFromTouch(change.position.y)
                    change.consume()
                }
            } while (event.changes.any { it.pressed })
        }
    }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val trackW = 8.dp.toPx()
            val x = (w - trackW) / 2f; val pad = 12.dp.toPx(); val usable = (h - pad * 2f).coerceAtLeast(1f)
            val v = value.coerceIn(0f, 1f)
            for (i in 0..10) {
                val y = pad + usable * i / 10f; val major = i % 5 == 0
                val color = Color(0xFF64748B).copy(alpha = if (major) 0.9f else 0.45f)
                drawLine(color, Offset(2.dp.toPx(), y), Offset(x - 5.dp.toPx(), y), if (major) 1.6.dp.toPx() else 1.dp.toPx())
                drawLine(color, Offset(x + trackW + 5.dp.toPx(), y), Offset(w - 2.dp.toPx(), y), if (major) 1.6.dp.toPx() else 1.dp.toPx())
            }
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF020617), Color(0xFF334155), Color(0xFF020617))),
                Offset(x, pad), Size(trackW, usable), CornerRadius(trackW / 2f, trackW / 2f))
            val fill = usable * v
            drawRoundRect(Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.65f), accentColor, accentColor.copy(alpha = 0.7f))),
                Offset(x, pad + usable - fill), Size(trackW, fill), CornerRadius(trackW / 2f, trackW / 2f))
            val kh = 21.dp.toPx(); val kw = 38.dp.toPx()
            val ky = (pad + usable * (1f - v) - kh / 2f).coerceIn(0f, h - kh); val kx = (w - kw) / 2f
            drawRoundRect(Color(0xFF020617).copy(alpha = 0.75f), Offset(kx + 1.dp.toPx(), ky + 2.dp.toPx()), Size(kw, kh), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF475569), Color(0xFFCBD5E1))),
                Offset(kx, ky), Size(kw, kh), CornerRadius(5.dp.toPx(), 5.dp.toPx()))
            drawRoundRect(Color(0xFF334155), Offset(kx + 3.dp.toPx(), ky + 3.dp.toPx()), Size(kw - 6.dp.toPx(), kh - 6.dp.toPx()),
                CornerRadius(3.dp.toPx(), 3.dp.toPx()), style = Stroke(1.dp.toPx()))
            drawLine(accentColor, Offset(kx + 6.dp.toPx(), ky + kh / 2f), Offset(kx + kw - 6.dp.toPx(), ky + kh / 2f), 2.5.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
fun CustomizablePianoKeyboard(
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
                        .pointerInput(midiNote, onNoteOn, onNoteOff) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                pressed = true
                                onNoteOn(midiNote, 112)
                                try {
                                    waitForUpOrCancellation()
                                } finally {
                                    // Sempre envia Note Off, inclusive se o toque for cancelado
                                    // por multitouch, gesto interrompido ou recomposição.
                                    if (pressed) {
                                        pressed = false
                                        onNoteOff(midiNote)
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
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFDCE6F0).copy(alpha = 0.94f))
                                    .padding(horizontal = 3.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${noteLabels[degree]}${octave + 3}",
                                    color = Color(0xFF152536),
                                    fontSize = if (whiteKeyCount <= 10) 10.sp else 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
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
                                .pointerInput(midiNote, onNoteOn, onNoteOff) {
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
    onDismiss: () -> Unit
) {
    var selectedToneName by remember {
        mutableStateOf(toneLibrary.firstOrNull()?.displayName ?: "Synth Lead Independente")
    }
    var selectedToneFormat by remember {
        mutableStateOf(toneLibrary.firstOrNull()?.format ?: "INT")
    }
    var showTonePicker by remember { mutableStateOf(false) }

    var vol by remember { mutableFloatStateOf(0.85f) }
    var pan by remember { mutableFloatStateOf(0.50f) }
    var cutoff by remember { mutableFloatStateOf(0.80f) }
    var reverb by remember { mutableFloatStateOf(0.35f) }
    var delay by remember { mutableFloatStateOf(0.20f) }
    var chorus by remember { mutableFloatStateOf(0.18f) }

    var whiteKeyCount by remember { mutableIntStateOf(14) }
    var octaveShift by remember { mutableIntStateOf(0) }
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    var keyHeightDp by remember { mutableIntStateOf((screenHeightDp * 0.40f).roundToInt().coerceIn(180, 320)) }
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
                            Color(0xFF0B1822),
                            Color(0xFF061622),
                            Color(0xFF05070C)
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(OledPalette.AccentCyan.copy(alpha = 0.18f), Color.Transparent),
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
                        .border(1.dp, OledPalette.AccentCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "SEGUNDO TECLADO",
                                color = OledPalette.AccentCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(OledPalette.AccentCyan.copy(alpha = 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "INDEPENDENTE (SEM MIDI)",
                                    maxLines = 1,
                                    softWrap = false,
                                    color = OledPalette.AccentCyan,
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
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(OledPalette.SurfaceActive)
                            .border(1.dp, OledPalette.AccentCyan, RoundedCornerShape(8.dp))
                            .clickable { showTonePicker = !showTonePicker }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (showTonePicker) "Fechar Timbres" else "Escolher Timbre (${toneLibrary.size})",
                            color = OledPalette.AccentCyan,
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
                            .background(OledPalette.AccentCyan)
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
                                .background(if (active) OledPalette.AccentCyan else OledPalette.SurfaceCard)
                                .border(1.dp, if (active) OledPalette.AccentCyan else OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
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
                                    Text("USAR", color = OledPalette.AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                            accentColor = OledPalette.AccentCyan,
                            size = 38.dp,
                            valueText = "${(vol * 100).roundToInt()}%",
                            onValueChange = { vol = it }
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
                            .clickable { keyHeightDp = (keyHeightDp - 16).coerceAtLeast(160) }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text("Altura -", color = OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(OledPalette.SurfaceCard)
                            .clickable { keyHeightDp = (keyHeightDp + 16).coerceAtMost(360) }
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

                Spacer(modifier = Modifier.weight(1f))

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
                    accentColor = OledPalette.AccentCyan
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
    onDownloadFreePack: () -> Unit,
    freePackStatus: String,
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

                    Button(
                        onClick = onDownloadFreePack,
                        modifier = Modifier.fillMaxWidth().expandOnPress(),
                        colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentPurple),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(vertical = 7.dp)
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("BAIXAR BANCO GRATUITO • GENERALUSER GS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                    Text(
                        text = freePackStatus,
                        color = if (freePackStatus.startsWith("Falha")) OledPalette.AccentRed else OledPalette.TextSecondary,
                        fontSize = 9.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "GeneralUser GS • S. Christian Collins • licença própria v2.0 • uso musical livre, inclusive comercial.",
                        color = OledPalette.TextSecondary.copy(alpha = 0.78f),
                        fontSize = 8.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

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
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 8.dp),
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
    style: MenuBarStyle,
    accent: Color,
    onMenu: (String) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vertical = position == MenuBarPosition.LEFT || position == MenuBarPosition.RIGHT
    val shell = modifier
        .clip(RoundedCornerShape(if (style == MenuBarStyle.MINIMAL) 6.dp else 12.dp))
        .background(
            if (vertical) {
                Color(0xFF0D1117)
            } else {
                when (style) {
                    MenuBarStyle.SLIM_DARK -> Color(0xFF0D1117)
                    MenuBarStyle.GLASS -> Color(0xFF202A36)
                    MenuBarStyle.STUDIO -> Color(0xFF171C23)
                    MenuBarStyle.MINIMAL -> Color(0xFF0D1117)
                }
            }
        )
        .then(
            if (style == MenuBarStyle.MINIMAL) Modifier
            else Modifier.border(
                if (style == MenuBarStyle.STUDIO) 1.5.dp else 1.dp,
                when (style) {
                    MenuBarStyle.SLIM_DARK -> Color(0xFF303844)
                    MenuBarStyle.GLASS -> Color(0x88FFFFFF)
                    MenuBarStyle.STUDIO -> accent.copy(alpha = 0.48f)
                    MenuBarStyle.MINIMAL -> Color.Transparent
                },
                RoundedCornerShape(if (style == MenuBarStyle.MINIMAL) 6.dp else 12.dp)
            )
        )
        .padding(if (style == MenuBarStyle.MINIMAL) 2.dp else 5.dp)

    if (vertical) {
        Column(
            modifier = shell.width(56.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            listOf(
                "MÓDULOS" to "MOD",
                "PALCO" to "PALCO",
                "BAIXO" to "BAIXO",
                "TIMBRES" to "SOM",
                "MIDI" to "MIDI",
                "FADERS" to "FAD",
                "2º TECLADO" to "2º",
                "VS" to "VS",
                "CIFRAS" to "CIF",
                "PANIC" to "PANIC"
            ).forEach { (item, shortLabel) ->
                MacMenuButton(shortLabel, if (item == "PANIC") OledPalette.TextSecondary else accent, Modifier.fillMaxWidth()) { onMenu(item) }
            }
            HorizontalDivider(color = accent.copy(alpha = 0.25f))
            MacMenuButton("AJUST.", OledPalette.TextSecondary, Modifier.fillMaxWidth(), onSettings)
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
private fun ModulesAndFadersScreen(
    layers: List<LayerUiState>,
    selectedSlotIndex: Int,
    masterVolume: Float,
    midiLearnArmed: Boolean,
    learnTargetSlot: Int,
    onArmMidiLearn: (String, Int) -> Unit,
    onCancelMidiLearn: () -> Unit,
    toneLibrary: List<ImportedToneItem>,
    onSelectSlot: (Int) -> Unit,
    onToggleSlot: (Int) -> Unit,
    onChangeSlotVolume: (Int, Float) -> Unit,
    onChangeMidiChannel: (Int, Int) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onSelectToneForSlot: (Int, ImportedToneItem?) -> Unit,
    onDismiss: () -> Unit
) {
    var pickerSlot by remember { mutableStateOf<Int?>(null) }
    val palette = OledPalette
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)) {
        Column(modifier = Modifier.fillMaxSize().background(palette.Background).statusBarsPadding().navigationBarsPadding().padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("MÓDULOS E FADER", color = palette.AccentCyan, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text("8 módulos independentes • volume individual • master", color = palette.TextSecondary, fontSize = 10.sp)
                }
                Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(palette.SurfaceActive).clickable(onClick = onDismiss).padding(horizontal = 14.dp, vertical = 9.dp)) {
                    Text("VOLTAR", color = palette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(modifier = Modifier.fillMaxWidth().weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                layers.sortedBy { it.index }.forEach { layer ->
                    val selected = layer.index == selectedSlotIndex
                    val activeColor = palette.AccentCyan
                    Column(modifier = Modifier.width(116.dp).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(if (selected) palette.SurfaceActive else palette.SurfaceCard).border(1.dp, if (selected) palette.AccentCyan else palette.BorderSubtle, RoundedCornerShape(12.dp)).padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp)).clickable { onSelectSlot(layer.index); pickerSlot = layer.index }.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("MÓDULO ${String.format("%02d", layer.index + 1)}", color = palette.AccentCyan, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                            Text(layer.soundName.replace("(SF2)", "").replace("(Pronto)", "").trim().ifBlank { "Selecionar timbre" }, color = palette.TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                            Text("ABRIR BIBLIOTECA", color = palette.AccentCyan, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(Modifier.clip(RoundedCornerShape(4.dp)).background(palette.SurfaceActive).clickable { onChangeMidiChannel(layer.index, (layer.midiChannel + 15) % 16) }.padding(horizontal = 5.dp, vertical = 3.dp)) {
                                Text("−", color = palette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("CH ${layer.midiChannel + 1}", color = palette.AccentCyan, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                            Box(Modifier.clip(RoundedCornerShape(4.dp)).background(palette.SurfaceActive).clickable { onChangeMidiChannel(layer.index, (layer.midiChannel + 1) % 16) }.padding(horizontal = 5.dp, vertical = 3.dp)) {
                                Text("+", color = palette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text("VOLUME ${(layer.volume * 100).roundToInt()}%", color = palette.TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        VerticalConsoleFader(value = layer.volume, onValueChange = { onChangeSlotVolume(layer.index, it) }, accentColor = activeColor, modifier = Modifier.weight(1f))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).background(if (layer.isEnabled) palette.AccentCyan.copy(alpha = 0.14f) else palette.SurfaceActive).border(1.dp, if (layer.isEnabled) palette.AccentCyan else palette.BorderSubtle, RoundedCornerShape(7.dp)).clickable { onToggleSlot(layer.index) }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(if (layer.isEnabled) "ON" else "OFF", color = if (layer.isEnabled) palette.AccentCyan else palette.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).background(if (midiLearnArmed && learnTargetSlot == layer.index) palette.AccentAmber.copy(alpha = 0.2f) else palette.SurfaceActive).border(1.dp, if (midiLearnArmed && learnTargetSlot == layer.index) palette.AccentAmber else palette.BorderSubtle, RoundedCornerShape(7.dp)).clickable {
                                if (midiLearnArmed && learnTargetSlot == layer.index) onCancelMidiLearn() else onArmMidiLearn("SLOT_VOL", layer.index)
                            }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(if (midiLearnArmed && learnTargetSlot == layer.index) "OUVINDO" else "MIDI", color = if (midiLearnArmed && learnTargetSlot == layer.index) palette.AccentAmber else palette.AccentCyan, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
                Column(modifier = Modifier.width(104.dp).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(Color(0xFF0C1520)).border(1.5.dp, palette.AccentCyan, RoundedCornerShape(12.dp)).padding(7.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("MASTER", color = palette.AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${(masterVolume * 100).roundToInt()}%", color = palette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    VerticalConsoleFader(value = masterVolume, onValueChange = onChangeMasterVolume, accentColor = palette.AccentCyan, modifier = Modifier.weight(1f).fillMaxWidth())
                    Text("GERAL", color = palette.TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (pickerSlot != null) {
        val slot = pickerSlot!!
        val screenHeight = LocalConfiguration.current.screenHeightDp.dp
        Dialog(onDismissRequest = { pickerSlot = null }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Card(Modifier.fillMaxSize().padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = palette.SurfaceCard), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(palette.AccentCyan.copy(alpha = 0.28f), palette.SurfaceActive))),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.MusicNote, null, tint = palette.AccentCyan, modifier = Modifier.size(25.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("BIBLIOTECA DE TIMBRES", color = palette.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            Text("MÓDULO ${String.format("%02d", slot + 1)} • ${toneLibrary.size} sons disponíveis", color = palette.TextSecondary, fontSize = 10.sp)
                        }
                        IconButton(onClick = { pickerSlot = null }) { Icon(Icons.Default.Close, "Fechar biblioteca", tint = palette.TextSecondary) }
                    }
                    HorizontalDivider(color = palette.BorderSubtle)
                    if (toneLibrary.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.FolderOpen, null, tint = palette.AccentCyan, modifier = Modifier.size(42.dp))
                                Text("Sua biblioteca está vazia", color = palette.TextPrimary, fontWeight = FontWeight.Bold)
                                Text("Importe arquivos SF2 ou WAV pela aba TIMBRES.", color = palette.TextSecondary, fontSize = 11.sp, textAlign = TextAlign.Center)
                            }
                        }
                    } else {
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            items(toneLibrary, key = { it.internalPath }) { tone ->
                                val selected = layers.getOrNull(slot)?.soundPath == tone.internalPath
                                Card(Modifier.fillMaxWidth().clickable { onSelectToneForSlot(slot, tone); pickerSlot = null },
                                    colors = CardDefaults.cardColors(containerColor = if (selected) palette.SurfaceActive else Color(0xFF111B29)),
                                    shape = RoundedCornerShape(15.dp)) {
                                    Row(Modifier.fillMaxWidth().border(1.dp,
                                        if (selected) palette.AccentCyan.copy(alpha = 0.8f) else palette.BorderSubtle,
                                        RoundedCornerShape(15.dp)).padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Box(Modifier.size(54.dp).clip(RoundedCornerShape(13.dp))
                                            .background(Brush.linearGradient(listOf(palette.AccentCyan.copy(alpha = 0.24f), Color(0xFF17263A)))),
                                            contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.MusicNote, null, tint = palette.AccentCyan, modifier = Modifier.size(28.dp))
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(tone.displayName, color = palette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Box(Modifier.clip(RoundedCornerShape(5.dp)).background(palette.AccentCyan.copy(alpha = 0.14f)).padding(horizontal = 7.dp, vertical = 3.dp)) {
                                                    Text(tone.format.uppercase(), color = palette.AccentCyan, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                                Text(if (selected) "EM USO NESTE MÓDULO" else "TOQUE PARA SELECIONAR", color = palette.TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Text(if (selected) "ATIVO" else "USAR", color = if (selected) palette.AccentGreen else palette.AccentCyan, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }
                    }
                    Button(onClick = { pickerSlot = null }, Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.SurfaceActive)) {
                        Text("FECHAR BIBLIOTECA", color = palette.TextPrimary, fontWeight = FontWeight.Bold)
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
    onSelectSlot: (Int) -> Unit,
    onToggleSlot: (Int) -> Unit,
    onChangeSlotVolume: (Int, Float) -> Unit,
    onChangeMidiChannel: (Int, Int) -> Unit,
    onChangeSlotTranspose: (Int, Int) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onPanic: () -> Unit,
    onTriggerQuickPad: (Int, Int) -> Unit,
    onReleaseQuickPad: (Int) -> Unit,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    onDownloadFreePack: () -> Unit,
    freePackStatus: String,
    onSelectToneForSlot: (Int, ImportedToneItem?) -> Unit,
    onArmMidiLearn: (String, Int) -> Unit,
    onCancelMidiLearn: () -> Unit,
    onDeleteMidiRule: (String) -> Unit,
    onRescanMidi: () -> Unit,
    onSetBassGlide: (Int, Boolean, Float) -> Unit,
    onSetBassPreset: (Int, Int) -> Unit,
    onDownloadBassPack: (String) -> Unit
) {
    var showChordSheet by remember { mutableStateOf(false) }
    var showModulesAndFaders by remember { mutableStateOf(true) }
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
    var screenBorderStyle by remember {
        mutableStateOf(
            runCatching {
                ScreenBorderStyle.valueOf(
                    menuPrefs.getString("screen_border", ScreenBorderStyle.SLIM_DARK.name)
                        ?: ScreenBorderStyle.SLIM_DARK.name
                )
            }.getOrDefault(ScreenBorderStyle.SLIM_DARK)
        )
    }
    var menuBarStyle by remember {
        mutableStateOf(
            runCatching {
                MenuBarStyle.valueOf(
                    menuPrefs.getString("bar_style", MenuBarStyle.SLIM_DARK.name)
                        ?: MenuBarStyle.SLIM_DARK.name
                )
            }.getOrDefault(MenuBarStyle.SLIM_DARK)
        )
    }
    var showMenuSettings by remember { mutableStateOf(false) }
    var showMenuBar by remember { mutableStateOf(false) }
    var showBassTab by remember { mutableStateOf(false) }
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
            onTriggerIndependentNote = { note, vel, _ -> onTriggerQuickPad(note, vel) },
            onReleaseIndependentNote = { note -> onReleaseQuickPad(note) },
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
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .background(palette.background)
            .then(
                if (screenBorderStyle == ScreenBorderStyle.SLIM_DARK) {
                    Modifier.border(1.dp, Color(0xFF252B33), RoundedCornerShape(10.dp))
                } else Modifier
            )
    ) {
    // Navegação responsiva: rail compacto em paisagem e barra inferior em retrato.
    // A posição escolhida manualmente nas configurações continua sendo respeitada.
    val responsiveMenuPosition = if (menuPrefs.contains("position")) {
        menuBarPosition
    } else if (isLandscape) {
        MenuBarPosition.LEFT
    } else {
        MenuBarPosition.BOTTOM
    }
    // Reserva o tamanho externo completo da barra, incluindo borda e padding.
    val menuStart = if (responsiveMenuPosition == MenuBarPosition.LEFT) 68.dp else 6.dp
    val menuEnd = if (responsiveMenuPosition == MenuBarPosition.RIGHT) 68.dp else 6.dp
    val menuTop = if (responsiveMenuPosition == MenuBarPosition.TOP) 60.dp else 4.dp
    val menuBottom = if (responsiveMenuPosition == MenuBarPosition.BOTTOM) 60.dp else 4.dp
    val screenPadding = if (isLandscape) 3.dp else 8.dp
    val sectionSpacing = if (isLandscape) 3.dp else 6.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = menuStart, end = menuEnd, top = menuTop, bottom = menuBottom)
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = screenPadding, vertical = if (isLandscape) 3.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(sectionSpacing)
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
                    Text(
                        text = "TM TECLAS",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(OledPalette.AccentCyan)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "PALCO",
                                    maxLines = 1,
                                    softWrap = false,
                            color = Color.Black,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 8.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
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
                val midiDisconnected = midiStatus.contains("desconect", ignoreCase = true)
                val midiConnected = midiStatus.contains("conect", ignoreCase = true) && !midiDisconnected
                val midiBadgeColor = when {
                    midiDisconnected -> OledPalette.AccentAmber
                    midiConnected -> OledPalette.AccentCyan
                    else -> palette.textSecondary
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(midiBadgeColor.copy(alpha = 0.16f))
                            .border(1.dp, midiBadgeColor.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = when {
                                midiDisconnected -> "MIDI OFF"
                                midiConnected -> "MIDI ON"
                                else -> "MIDI"
                            },
                            color = midiBadgeColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = lastMidiSummary.ifBlank { midiStatus },
                        color = palette.textPrimary,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            IconButton(
                onClick = { showMenuBar = !showMenuBar },
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(OledPalette.SurfaceActive)
                    .border(1.dp, OledPalette.BorderSubtle, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Abrir Menu Bar",
                    tint = OledPalette.TextPrimary,
                    modifier = Modifier.size(17.dp)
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
                lastMidiSummary = lastMidiSummary,
                midiLearnArmed = midiLearnArmed,
                learnTargetAction = learnTargetAction,
                learnTargetSlot = learnTargetSlot,
                midiRules = midiRules,
                onImportSingleFile = onImportSingleFile,
                onImportFolder = onImportFolder,
                onDownloadFreePack = onDownloadFreePack,
                freePackStatus = freePackStatus,
                onSelectToneForSlot = { idx, tone ->
                    onSelectToneForSlot(idx, tone)
                    tmTimbresExpanded = false
                },
                onArmMidiLearn = onArmMidiLearn,
                onCancelMidiLearn = onCancelMidiLearn,
                onDeleteMidiRule = onDeleteMidiRule,
                onRescanMidi = onRescanMidi,
                onClose = { tmTimbresExpanded = false }
            )
        }

        // Conteúdo único do PALCO com mesa, efeitos, controles de teclado, pads e segundo teclado
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(sectionSpacing)
        ) {
            // Knobs de Canal + Master FX
            Card(
                colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.width(126.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = activeSlot.title,
                            color = OledPalette.AccentCyan,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = activeSlot.soundName,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(OledPalette.SurfaceActive)
                                    .clickable {
                                        activeConfigSection = ConfigSection.TIMBRES
                                        tmTimbresExpanded = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("TIMBRE", color = OledPalette.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(OledPalette.SurfaceActive)
                                    .clickable { onChangeSlotTranspose(activeSlot.index, activeSlot.transposeSemitones - 1) }
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text("-1", color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "${activeSlot.transposeSemitones}",
                                color = OledPalette.AccentAmber,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(OledPalette.SurfaceActive)
                                    .clickable { onChangeSlotTranspose(activeSlot.index, activeSlot.transposeSemitones + 1) }
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text("+1", color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }


                }
            }

            // Canais + MASTER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isLandscape) 156.dp else 190.dp),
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
                        val channelColor = OledPalette.AccentCyan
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
                                Text(
                                    text = "${(layer.volume * 100f).roundToInt()}%",
                                    color = OledPalette.TextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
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
                                        if (layer.isEnabled) OledPalette.AccentCyan.copy(alpha = 0.14f)
                                        else OledPalette.SurfaceActive
                                    )
                                    .border(
                                        1.dp,
                                        if (layer.isEnabled) OledPalette.AccentCyan.copy(alpha = 0.7f) else OledPalette.BorderSubtle,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable { onToggleSlot(layer.index) }
                                    .padding(vertical = 3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (layer.isEnabled) "ON" else "OFF",
                                    color = if (layer.isEnabled) OledPalette.AccentCyan else OledPalette.TextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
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

                    VerticalConsoleFader(
                        value = masterVolume,
                        onValueChange = onChangeMasterVolume,
                        accentColor = OledPalette.AccentCyan,
                        modifier = Modifier.weight(1f).padding(vertical = 2.dp)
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
                        Text(
                            text = "TECLADO • $keyboardWhiteKeys teclas • Oitava ${if (keyboardOctaveShift >= 0) "+$keyboardOctaveShift" else "$keyboardOctaveShift"}",
                            color = OledPalette.AccentCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 2.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                height = if (isLandscape) keyboardHeightDp.coerceAtMost(82).dp else keyboardHeightDp.dp,
                startNote = effectiveStartNote,
                whiteKeyCount = keyboardWhiteKeys,
                keyFormat = keyboardFormat,
                accentColor = OledPalette.AccentCyan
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
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF111C29))
                            .border(1.dp, OledPalette.AccentCyan.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                            .pointerInput(note, onTriggerQuickPad, onReleaseQuickPad) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    onTriggerQuickPad(note, 110)
                                    try {
                                        waitForUpOrCancellation()
                                    } finally {
                                        // Evita nota presa quando o toque é cancelado.
                                        onReleaseQuickPad(note)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = OledPalette.TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }

    val menuAlignment = when (responsiveMenuPosition) {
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
            midiLearnArmed = midiLearnArmed,
            learnTargetSlot = learnTargetSlot,
            onArmMidiLearn = onArmMidiLearn,
            onCancelMidiLearn = onCancelMidiLearn,
            onSelectSlot = onSelectSlot,
            onToggleSlot = onToggleSlot,
            onChangeSlotVolume = onChangeSlotVolume,
            onChangeMidiChannel = onChangeMidiChannel,
            onChangeMasterVolume = onChangeMasterVolume,
            onSelectToneForSlot = onSelectToneForSlot,
            onDismiss = { showModulesAndFaders = false }
        )
    }

    if (showMenuBar) MacStyleMenuBar(
        position = responsiveMenuPosition,
        style = menuBarStyle,
        accent = palette.accentPrimary,
        modifier = Modifier.align(menuAlignment),
        onMenu = { item ->
            if (item != "BAIXO") {
                showBassTab = false
                onSetBassGlide(selectedSlotIndex, false, 0f)
            }
            when (item) {
                "MÓDULOS" -> { showBassTab = false; showModulesAndFaders = true }
                "PALCO" -> {
                    showBassTab = false
                    showModulesAndFaders = false
                    tmTimbresExpanded = false
                    showSecondKeyboard = false
                    showFadersFullScreen = false
                    showVsExclusive = false
                }
                "BAIXO" -> {
                    showModulesAndFaders = false
                    showBassTab = true
                    onSetBassGlide(selectedSlotIndex, true, 350f)
                    onSetBassPreset(selectedSlotIndex, 33)
                    showSecondKeyboard = false
                    showFadersFullScreen = false
                    showVsExclusive = false
                    tmTimbresExpanded = false
                }
                "TIMBRES" -> {
                    showBassTab = false
                    activeConfigSection = ConfigSection.TIMBRES
                    tmTimbresExpanded = true
                }
                "MIDI" -> {
                    showBassTab = false
                    activeConfigSection = ConfigSection.MIDI_AUDIO
                    tmTimbresExpanded = true
                }
                "FADERS" -> { showBassTab = false; showFadersFullScreen = true }
                "2º TECLADO" -> { showBassTab = false; showSecondKeyboard = true }
                "VS" -> { showBassTab = false; showVsExclusive = true }
                "CIFRAS" -> { showBassTab = false; showChordSheet = true }
                "PANIC" -> onPanic()
            }
        },
        onSettings = { showMenuSettings = true }
    )

    if (showBassTab) {
        BassStageTab(
            toneLibrary = toneLibrary,
            selectedSlot = selectedSlotIndex,
            onApplyTone = { tone -> onSelectToneForSlot(selectedSlotIndex, tone) },
            onImportSingleFile = onImportSingleFile,
            onImportFolder = onImportFolder,
            onNoteOn = onTriggerQuickPad,
            onNoteOff = onReleaseQuickPad,
            onGlideChange = { onSetBassGlide(selectedSlotIndex, true, it) },
            onPresetChange = { onSetBassPreset(selectedSlotIndex, it) },
            onDownloadBassPack = onDownloadBassPack,
            downloadStatus = freePackStatus,
            onClose = {
                showBassTab = false
                onSetBassGlide(selectedSlotIndex, false, 0f)
            }
        )
    }

    if (showMenuSettings) {
        Dialog(onDismissRequest = { showMenuSettings = false }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Card(
                modifier = Modifier.fillMaxSize().padding(8.dp).border(1.dp, palette.accentPrimary, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101923)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("POSIÇÃO DA MENU BAR", color = palette.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text("Escolha onde a barra de menus deve aparecer.", color = palette.textSecondary, fontSize = 11.sp)

                    HorizontalDivider(color = OledPalette.BorderSubtle)
                    Text("BORDA DAS TELAS", color = palette.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text("Escolha o acabamento visual aplicado às telas do aplicativo.", color = palette.textSecondary, fontSize = 11.sp)
                    ScreenBorderStyle.entries.forEach { option ->
                        val selected = screenBorderStyle == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) palette.accentPrimary.copy(alpha = 0.14f) else OledPalette.SurfaceCard)
                                .border(1.dp, if (selected) palette.accentPrimary else OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
                                .clickable {
                                    screenBorderStyle = option
                                    menuPrefs.edit().putString("screen_border", option.name).apply()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(option.label, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            if (selected) Text("✓", color = palette.accentPrimary, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    HorizontalDivider(color = OledPalette.BorderSubtle)
                    Text("ESTILO DA MENU BAR", color = palette.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Text("Personalize a aparência da barra de navegação.", color = palette.textSecondary, fontSize = 11.sp)
                    MenuBarStyle.entries.forEach { option ->
                        val selected = menuBarStyle == option
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) palette.accentPrimary.copy(alpha = 0.14f) else OledPalette.SurfaceCard)
                                .border(1.dp, if (selected) palette.accentPrimary else OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
                                .clickable {
                                    menuBarStyle = option
                                    menuPrefs.edit().putString("bar_style", option.name).apply()
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(option.label, color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (selected) Text("✓", color = palette.accentPrimary, fontWeight = FontWeight.ExtraBold)
                            }
                            Text(option.description, color = palette.textSecondary, fontSize = 10.sp)
                        }
                    }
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
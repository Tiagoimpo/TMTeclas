package com.tmteclas.app

import android.content.Context
import android.content.res.Configuration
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
import androidx.compose.material.icons.filled.FolderOpen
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
import androidx.compose.material3.OutlinedButton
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
    val transposeSemitones: Int
)

private enum class StageTab(val label: String) {
    PALCO("PALCO"),
    TIMBRES("TIMBRES"),
    MIDI("MIDI"),
    TECLADO("TECLADO")
}

private data class ChannelFxState(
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

                // Arco de fundo
                drawArc(
                    color = Color(0xFF1F2937),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Arco LED ativo
                drawArc(
                    color = accentColor,
                    startAngle = 135f,
                    sweepAngle = 270f * clamped,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Corpo metálico do knob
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

                // Ponteiro indicador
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

            // Marcações de dB laterais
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

            // Trilho do fader
            drawRoundRect(
                color = Color(0xFF090D14),
                topLeft = Offset(trackX, padY),
                size = Size(trackW, usableH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )

            // Preenchimento LED ativo
            val fillH = usableH * clamped
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(trackX, padY + (usableH - fillH)),
                size = Size(trackW, fillH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )

            // Cap metálico deslizável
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
            // Linha central iluminada do cap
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
private fun CompactStagePiano(
    onNoteOn: (Int, Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    height: Dp = 76.dp,
    startNote: Int = 48,
    whiteKeyCount: Int = 14
) {
    val whiteOffsets = listOf(0, 2, 4, 5, 7, 9, 11)
    val blackAfter = setOf(0, 1, 3, 4, 5)
    val noteLabels = listOf("C", "D", "E", "F", "G", "A", "B")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF05070A))
            .border(1.dp, OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
            .padding(2.dp)
    ) {
        // Teclas brancas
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
                        .clip(RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
                        .background(
                            if (pressed) Color(0xFFBAE6FD)
                            else Color(0xFFF1F5F9)
                        )
                        .pointerInput(midiNote) {
                            awaitPointerEventScope {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    when (ev.type) {
                                        PointerEventType.Press -> {
                                            pressed = true
                                            onNoteOn(midiNote, 110)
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
                    if (degree == 0) {
                        Text(
                            text = "${noteLabels[degree]}${octave + 3}",
                            color = Color(0xFF334155),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
            }
        }

        // Teclas pretas sobrepostas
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
                                .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(
                                    if (pressed) OledPalette.AccentCyan
                                    else Color(0xFF0F172A)
                                )
                                .border(1.dp, Color(0xFF334155), RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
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
                                }
                        )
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
    onRescanMidi: () -> Unit
) {
    var currentTab by remember { mutableStateOf(StageTab.PALCO) }
    var selectedAction by remember(learnTargetAction) { mutableStateOf(learnTargetAction) }
    var selectedTargetSlot by remember(learnTargetSlot) { mutableIntStateOf(learnTargetSlot) }
    val fxBySlot = remember { mutableStateMapOf<Int, ChannelFxState>() }
    var masterReverb by remember { mutableFloatStateOf(0.28f) }
    var masterDelay by remember { mutableFloatStateOf(0.15f) }
    var masterChorus by remember { mutableFloatStateOf(0.12f) }
    var masterComp by remember { mutableFloatStateOf(0.40f) }

    val context = LocalContext.current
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Barra superior compacta com abas fixas + PANIC
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(OledPalette.SurfaceCard)
                .border(1.dp, OledPalette.BorderSubtle, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(if (isLandscape) 0.9f else 1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "TM TECLAS",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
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
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = when (selectedTheme) {
                                StageThemeType.CONSOLE_DARK -> "DARK"
                                StageThemeType.ANALOG_PRECISION -> "ANALOG"
                                StageThemeType.STUDIO_PRO -> "STUDIO"
                            },
                            color = palette.accentPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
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

            if (isLandscape) {
                Row(modifier = Modifier.weight(1.6f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    StageTab.entries.forEach { tab ->
                        val active = currentTab == tab
                        val title = if (tab == StageTab.TIMBRES) "TIMBRES (${toneLibrary.size})" else tab.label
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) OledPalette.AccentCyan else OledPalette.SurfaceActive)
                                .clickable { currentTab = tab }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                color = if (active) Color.Black else OledPalette.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onPanic,
                colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentRed),
                shape = RoundedCornerShape(7.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("PANIC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
            }
        }

        if (!isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                StageTab.entries.forEach { tab ->
                    val active = currentTab == tab
                    val title = if (tab == StageTab.TIMBRES) "TIMBRES (${toneLibrary.size})" else tab.label
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (active) OledPalette.AccentCyan else OledPalette.SurfaceActive)
                            .clickable { currentTab = tab }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (active) Color.Black else OledPalette.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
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

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (currentTab) {
                StageTab.PALCO -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Painel Superior da Mesa: Knobs de FX/EQ do canal selecionado + Master FX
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
                                // Info do canal ativo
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
                                                .clickable { currentTab = StageTab.TIMBRES }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("Timbre", color = OledPalette.AccentCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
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

                                // Knobs do Canal (Pan, EQ, Filtro e Efeitos)
                                ConsoleKnob(
                                    label = "PAN",
                                    value = activeFx.pan,
                                    accentColor = OledPalette.AccentCyan,
                                    size = 38.dp,
                                    onValueChange = { fxBySlot[activeSlot.index] = activeFx.copy(pan = it) }
                                )
                                ConsoleKnob(
                                    label = "LOW",
                                    value = activeFx.eqLow,
                                    accentColor = OledPalette.AccentAmber,
                                    size = 38.dp,
                                    onValueChange = { fxBySlot[activeSlot.index] = activeFx.copy(eqLow = it) }
                                )
                                ConsoleKnob(
                                    label = "MID",
                                    value = activeFx.eqMid,
                                    accentColor = OledPalette.AccentAmber,
                                    size = 38.dp,
                                    onValueChange = { fxBySlot[activeSlot.index] = activeFx.copy(eqMid = it) }
                                )
                                ConsoleKnob(
                                    label = "HIGH",
                                    value = activeFx.eqHigh,
                                    accentColor = OledPalette.AccentAmber,
                                    size = 38.dp,
                                    onValueChange = { fxBySlot[activeSlot.index] = activeFx.copy(eqHigh = it) }
                                )
                                ConsoleKnob(
                                    label = "CUTOFF",
                                    value = activeFx.cutoff,
                                    accentColor = OledPalette.AccentGreen,
                                    size = 38.dp,
                                    onValueChange = { fxBySlot[activeSlot.index] = activeFx.copy(cutoff = it) }
                                )
                                ConsoleKnob(
                                    label = "REVERB",
                                    value = activeFx.reverb,
                                    accentColor = OledPalette.AccentPurple,
                                    size = 38.dp,
                                    onValueChange = { fxBySlot[activeSlot.index] = activeFx.copy(reverb = it) }
                                )
                                ConsoleKnob(
                                    label = "DELAY",
                                    value = activeFx.delay,
                                    accentColor = OledPalette.AccentCyan,
                                    size = 38.dp,
                                    onValueChange = { fxBySlot[activeSlot.index] = activeFx.copy(delay = it) }
                                )
                                ConsoleKnob(
                                    label = "CHORUS",
                                    value = activeFx.chorus,
                                    accentColor = OledPalette.AccentGreen,
                                    size = 38.dp,
                                    onValueChange = { fxBySlot[activeSlot.index] = activeFx.copy(chorus = it) }
                                )

                                // Divisória Master FX
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(42.dp)
                                        .background(OledPalette.BorderSubtle)
                                )

                                ConsoleKnob(
                                    label = "M.REV",
                                    value = masterReverb,
                                    accentColor = OledPalette.AccentPurple,
                                    size = 38.dp,
                                    onValueChange = { masterReverb = it }
                                )
                                ConsoleKnob(
                                    label = "M.DLY",
                                    value = masterDelay,
                                    accentColor = OledPalette.AccentCyan,
                                    size = 38.dp,
                                    onValueChange = { masterDelay = it }
                                )
                                ConsoleKnob(
                                    label = "M.CHO",
                                    value = masterChorus,
                                    accentColor = OledPalette.AccentGreen,
                                    size = 38.dp,
                                    onValueChange = { masterChorus = it }
                                )
                                ConsoleKnob(
                                    label = "COMP",
                                    value = masterComp,
                                    accentColor = OledPalette.AccentAmber,
                                    size = 38.dp,
                                    onValueChange = { masterComp = it }
                                )
                            }
                        }

                        // Mesa de Canais (8 Instrumentos com Knob + Fader Vertical) + MASTER
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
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
                                            .clickable { onSelectSlot(layer.index) }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        // Nome do slot + instrumento
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "CH ${layer.index + 1}",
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

                                        // Knob de ganho rápido do instrumento
                                        ConsoleKnob(
                                            label = "${(layer.volume * 100).roundToInt()}%",
                                            value = layer.volume,
                                            accentColor = if (layer.isEnabled) OledPalette.AccentCyan else OledPalette.TextSecondary,
                                            size = if (isLandscape) 34.dp else 40.dp,
                                            onValueChange = { onChangeSlotVolume(layer.index, it) }
                                        )

                                        // Fader vertical de volume
                                        VerticalConsoleFader(
                                            value = layer.volume,
                                            onValueChange = { onChangeSlotVolume(layer.index, it) },
                                            accentColor = channelColor,
                                            modifier = Modifier.weight(1f).padding(vertical = 2.dp)
                                        )

                                        // Botão ON / MUTE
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

                            // Canal MASTER fixo à direita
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
                                    label = "OUT",
                                    value = masterVolume,
                                    accentColor = OledPalette.AccentCyan,
                                    size = if (isLandscape) 34.dp else 40.dp,
                                    onValueChange = onChangeMasterVolume
                                )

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

                        // Piano / Teclado integrado na base do PALCO
                        CompactStagePiano(
                            onNoteOn = onTriggerQuickPad,
                            onNoteOff = onReleaseQuickPad,
                            height = if (isLandscape) 62.dp else 88.dp,
                            startNote = 48,
                            whiteKeyCount = if (isLandscape) 21 else 14
                        )
                    }
                }

                StageTab.TIMBRES -> {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "TIMBRES PARA ${activeSlot.title}",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onImportSingleFile,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentCyan),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Arquivo", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = onImportFolder,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentGreen),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Pasta", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (activeSlot.soundPath.isEmpty()) OledPalette.SurfaceActive else OledPalette.Background.copy(alpha = 0.5f))
                                    .clickable {
                                        onSelectToneForSlot(activeSlot.index, null)
                                        currentTab = StageTab.PALCO
                                    }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Sinus / Base (Interno)", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("Sintético instantâneo", color = palette.textSecondary, fontSize = 10.sp)
                                }
                                Text("USAR", color = palette.accentActive, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }

                            HorizontalDivider(color = OledPalette.BorderSubtle)

                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(toneLibrary, key = { it.internalPath }) { item ->
                                    val selected = activeSlot.soundPath == item.internalPath
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) OledPalette.SurfaceActive else OledPalette.Background.copy(alpha = 0.5f))
                                            .border(1.dp, if (selected) OledPalette.AccentCyan else OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
                                            .clickable {
                                                onSelectToneForSlot(activeSlot.index, item)
                                                currentTab = StageTab.PALCO
                                            }
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = OledPalette.AccentCyan, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = "${item.displayName} [${item.format}]",
                                                    color = palette.textPrimary,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.folderPath,
                                                    color = palette.textSecondary,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Text(
                                            text = item.status,
                                            color = palette.accentActive,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                StageTab.MIDI -> {
                    val actions = listOf("SLOT_VOL", "SLOT_TOGGLE", "SLOT_SEMITONE", "MASTER_VOL", "SUSTAIN", "PANIC")
                    Card(
                        colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("MIDI LEARN & REGRAS", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("$midiStatus • $lastMidiSummary", color = palette.textSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = onRescanMidi) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Rescanear MIDI", tint = OledPalette.AccentCyan)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                actions.forEach { act ->
                                    val active = selectedAction == act
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (active) OledPalette.AccentCyan else OledPalette.SurfaceActive)
                                            .clickable { selectedAction = act }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = act,
                                            color = if (active) Color.Black else OledPalette.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (s in 0..7) {
                                    val active = selectedTargetSlot == s
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (active) OledPalette.AccentGreen else OledPalette.SurfaceActive)
                                            .clickable { selectedTargetSlot = s }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "Slot ${s + 1}",
                                            color = if (active) Color.Black else OledPalette.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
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
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (midiLearnArmed) "OUVINDO CONTROLE... (CANCELAR)" else "ATIVAR MIDI LEARN",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }

                            HorizontalDivider(color = OledPalette.BorderSubtle)

                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(midiRules, key = { it.id }) { rule ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(OledPalette.Background.copy(alpha = 0.6f))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${rule.controlType} ${rule.controlNumber} -> ${rule.targetAction} [S${rule.slotIndex + 1}]",
                                            color = palette.textPrimary,
                                            fontSize = 11.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Remover",
                                            color = OledPalette.AccentRed,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable { onDeleteMidiRule(rule.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                StageTab.TECLADO -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "PADS RÁPIDOS (${activeSlot.title})",
                                    color = palette.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                                val pads = listOf("C3" to 48, "E3" to 52, "G3" to 55, "C4" to 60)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    pads.forEach { (label, note) ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(OledPalette.SurfaceActive)
                                                .border(1.dp, OledPalette.AccentCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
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
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        KeyboardPadUi(
                            defaultOctaveStart = 60,
                            defaultVelocity = 110,
                            onNoteOn = { note, vel -> onTriggerQuickPad(note, vel) },
                            onNoteOff = { note -> onReleaseQuickPad(note) }
                        )
                    }
                }
            }
        }
    }
}

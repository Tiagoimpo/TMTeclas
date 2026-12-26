package com.tmteclas.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tmteclas.app.stage.StageThemePalette
import kotlin.math.roundToInt

private fun instrumentGlyph(name: String): String {
    val value = name.lowercase()
    return when {
        listOf("piano", "grand", "keys", "keyboard", "rhodes", "electric piano").any(value::contains) -> "🎹"
        listOf("guitar", "viol", "harp", "plucked").any(value::contains) -> "🎸"
        listOf("organ", "church", "hammond").any(value::contains) -> "🎹"
        listOf("drum", "percussion", "kit").any(value::contains) -> "🥁"
        listOf("string", "violin", "cello", "orchestra").any(value::contains) -> "🎻"
        listOf("pad", "ambient", "atmosphere").any(value::contains) -> "🌌"
        listOf("synth", "lead", "bass", "wave").any(value::contains) -> "🎛️"
        else -> "🎵"
    }
}

@Composable
fun ChannelOledMini(
    slot: Int,
    toneName: String,
    volume: Float,
    enabled: Boolean,
    selected: Boolean,
    noteActive: Boolean,
    palette: StageThemePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val accent = if (selected) palette.accentPrimary else palette.border
    Column(
        modifier = modifier.clip(RoundedCornerShape(7.dp))
            .background(palette.surfaceElevated)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) palette.accentPrimary else palette.border, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick).padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(if (noteActive) palette.accentPrimary else if (enabled) palette.accentActive else palette.textSecondary))
            Spacer(Modifier.width(3.dp))
            Text("CH ${slot + 1}", color = palette.accentPrimary, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        Text(instrumentGlyph(toneName), fontSize = 13.sp, maxLines = 1)
        Text(toneName.substringBefore(" (").ifBlank { "SEM TIMBRE" }, color = palette.textPrimary, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${(volume * 100).roundToInt()}%  ${if (enabled) "ON" else "MUTE"}", color = if (enabled) palette.accentActive else palette.textSecondary, fontSize = 7.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun ChannelPanBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    accent: Color
) {
    val clamped = value.coerceIn(0f, 1f)
    Canvas(
        Modifier.fillMaxWidth().height(22.dp)
            .pointerInput(Unit) {
                detectTapGestures { p -> onValueChange((p.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    onValueChange((change.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val cy = size.height / 2f
        val start = 6.dp.toPx()
        val end = size.width - 6.dp.toPx()
        val center = (start + end) / 2f
        val x = start + (end - start) * clamped
        drawLine(Color(0xFF263444), androidx.compose.ui.geometry.Offset(start, cy), androidx.compose.ui.geometry.Offset(end, cy), 4.dp.toPx(), cap = StrokeCap.Round)
        drawLine(accent.copy(alpha = 0.8f), androidx.compose.ui.geometry.Offset(center, cy), androidx.compose.ui.geometry.Offset(x, cy), 4.dp.toPx(), cap = StrokeCap.Round)
        drawLine(Color(0xFFB7C5D3), androidx.compose.ui.geometry.Offset(center, cy - 5.dp.toPx()), androidx.compose.ui.geometry.Offset(center, cy + 5.dp.toPx()), 1.dp.toPx())
        drawCircle(Color(0xFF080F18), 6.dp.toPx(), androidx.compose.ui.geometry.Offset(x, cy))
        drawCircle(Color(0xFFE2E8F0), 4.dp.toPx(), androidx.compose.ui.geometry.Offset(x, cy))
        drawCircle(accent, 2.dp.toPx(), androidx.compose.ui.geometry.Offset(x, cy))
    }
}

@Composable
private fun ChannelMixerFader(
    value: Float,
    onValueChange: (Float) -> Unit,
    accent: Color
) {
    val clamped = value.coerceIn(0f, 1f)
    Canvas(
        Modifier.width(34.dp).height(104.dp)
            .pointerInput(Unit) {
                detectTapGestures { p -> onValueChange((1f - p.y / size.height).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    onValueChange((1f - change.position.y / size.height).coerceIn(0f, 1f))
                }
            }
    ) {
        val x = size.width / 2f
        val top = 5.dp.toPx()
        val bottom = size.height - 5.dp.toPx()
        val y = bottom - (bottom - top) * clamped
        drawLine(Color(0xFF253447), androidx.compose.ui.geometry.Offset(x, top), androidx.compose.ui.geometry.Offset(x, bottom), 5.dp.toPx(), cap = StrokeCap.Round)
        drawLine(accent.copy(alpha = 0.72f), androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Offset(x, bottom), 2.dp.toPx(), cap = StrokeCap.Round)
        drawRoundRect(Color(0xFF050B12), androidx.compose.ui.geometry.Offset(x - 10.dp.toPx(), y - 5.dp.toPx()), androidx.compose.ui.geometry.Size(20.dp.toPx(), 10.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
        drawRoundRect(Color(0xFFCBD5E1), androidx.compose.ui.geometry.Offset(x - 8.dp.toPx(), y - 3.dp.toPx()), androidx.compose.ui.geometry.Size(16.dp.toPx(), 6.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
        drawLine(accent, androidx.compose.ui.geometry.Offset(x - 3.dp.toPx(), y), androidx.compose.ui.geometry.Offset(x + 3.dp.toPx(), y), 1.dp.toPx())
    }
}

@Composable
private fun ChannelInstrumentDial(
    toneName: String,
    slot: Int,
    volume: Float,
    enabled: Boolean,
    noteActive: Boolean,
    accent: Color,
    dialSize: androidx.compose.ui.unit.Dp = 124.dp
) {
    Box(
        Modifier.size(dialSize).clip(CircleShape)
            .background(Color(0xFF070D15))
            .border(1.dp, Color(0xFF64748B), CircleShape)
            .padding(5.dp)
            .border(1.dp, Color(0xFF263747), CircleShape)
            .padding(5.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(dialSize - 20.dp)) {
            val stroke = 5.dp.toPx()
            val inset = stroke / 2f
            drawArc(Color(0xFF263341), -225f, 270f, false,
                androidx.compose.ui.geometry.Offset(inset, inset),
                androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(if (enabled) accent else Color(0xFF64748B), -225f, 270f * volume.coerceIn(0f, 1f), false,
                androidx.compose.ui.geometry.Offset(inset, inset),
                androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                style = Stroke(stroke, cap = StrokeCap.Round))
            if (noteActive) drawArc(Color(0xFF4ADE80), -40f, 35f, false,
                androidx.compose.ui.geometry.Offset(1.dp.toPx(), 1.dp.toPx()),
                androidx.compose.ui.geometry.Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(instrumentGlyph(toneName), fontSize = 27.sp)
            Text("CH ${slot + 1} • F${slot + 1}", color = accent, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(toneName.substringBefore(" (").ifBlank { "SEM TIMBRE" }, color = Color(0xFFE2E8F0), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (enabled) "● ON" else "● MUTE", color = if (enabled) Color(0xFF86EFAC) else Color(0xFF94A3B8), fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ChannelActionChip(
    label: String,
    active: Boolean = false,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier.clip(RoundedCornerShape(8.dp))
            .background(if (active) Color(0xFF123A3C) else Color(0xFF172333))
            .border(1.dp, if (active) accent else Color(0xFF334155), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) accent else Color(0xFFE2E8F0), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun ChannelOledExpandedDialog(
    slot: Int,
    toneName: String,
    volume: Float,
    pan: Float,
    enabled: Boolean,
    palette: StageThemePalette,
    noteActive: Boolean,
    soloActive: Boolean,
    onDismiss: () -> Unit,
    onSwapTone: () -> Unit,
    onMute: () -> Unit,
    onSolo: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPanChange: (Float) -> Unit,
    onFx: () -> Unit
) {
    val accent = Color(0xFF19C37D)
    val panPercent = ((pan.coerceIn(0f, 1f) - 0.5f) * 200f).roundToInt()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxWidth().background(Color(0xE6000000)).padding(horizontal = 10.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(0.72f).widthIn(min = 260.dp, max = 390.dp).heightIn(max = 218.dp),
                shape = RoundedCornerShape(17.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B121B)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF465362))
            ) {
                Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("MIXER • CANAL ${slot + 1}", color = Color(0xFF8294A8), fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onDismiss, modifier = Modifier.size(25.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color(0xFF9AA9B8), modifier = Modifier.size(16.dp))
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelInstrumentDial(toneName, slot, volume, enabled, noteActive, accent, dialSize = 82.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("VOLUME", color = Color(0xFFCBD5E1), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.weight(1f))
                                Text("${(volume * 100).roundToInt()}%", color = accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text("0", color = Color(0xFF64748B), fontSize = 7.sp)
                                Spacer(Modifier.weight(1f))
                                ChannelMixerFader(volume, onVolumeChange, accent)
                                Spacer(Modifier.weight(1f))
                                Text("100", color = Color(0xFF64748B), fontSize = 7.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("PAN", color = Color(0xFFCBD5E1), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.weight(1f))
                                Text(if (panPercent > 0) "R ${panPercent}%" else if (panPercent < 0) "L ${-panPercent}%" else "0", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            ChannelPanBar(pan, onPanChange, accent)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        ChannelActionChip("TROCAR TIMBRE", accent = accent, modifier = Modifier.weight(1.6f), onClick = onSwapTone)
                        ChannelActionChip(if (enabled) "MUTE" else "LIGAR", active = !enabled, accent = accent, modifier = Modifier.weight(0.9f), onClick = onMute)
                        ChannelActionChip("SOLO", active = soloActive, accent = accent, modifier = Modifier.weight(0.8f), onClick = onSolo)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        ChannelActionChip("FX", accent = accent, modifier = Modifier.weight(1f), onClick = onFx)
                        ChannelActionChip("FECHAR", accent = accent, modifier = Modifier.weight(1f), onClick = onDismiss)
                    }
                }
            }
        }
    }
}

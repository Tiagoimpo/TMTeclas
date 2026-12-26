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
            .background(Color(0xFF07111B))
            .border(if (selected) 1.5.dp else 1.dp, accent.copy(alpha = if (selected) 0.95f else 0.7f), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick).padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(if (noteActive) Color(0xFF4ADE80) else if (enabled) Color(0xFF22C55E) else Color(0xFF64748B)))
            Spacer(Modifier.width(3.dp))
            Text("CH ${slot + 1}", color = Color(0xFF67E8F9), fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
        Text(instrumentGlyph(toneName), fontSize = 13.sp, maxLines = 1)
        Text(toneName.substringBefore(" (").ifBlank { "SEM TIMBRE" }, color = Color(0xFFE2E8F0), fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(if (enabled) "${(volume * 100).toInt()}% • ON" else "MUTE", color = if (enabled) Color(0xFF86EFAC) else Color(0xFF94A3B8), fontSize = 7.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun ChannelFineBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    accent: Color,
    centerOrigin: Boolean = false
) {
    val clamped = value.coerceIn(0f, 1f)
    Canvas(
        Modifier.fillMaxWidth().height(26.dp)
            .pointerInput(centerOrigin) {
                detectTapGestures { p -> onValueChange((p.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(centerOrigin) {
                detectDragGestures { change, _ ->
                    onValueChange((change.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val cy = size.height / 2f
        val start = 5.dp.toPx()
        val end = size.width - 5.dp.toPx()
        val center = (start + end) / 2f
        val x = start + (end - start) * clamped
        drawLine(Color(0xFF334155), androidx.compose.ui.geometry.Offset(start, cy), androidx.compose.ui.geometry.Offset(end, cy), 7.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        if (centerOrigin) {
            drawLine(accent, androidx.compose.ui.geometry.Offset(center, cy), androidx.compose.ui.geometry.Offset(x, cy), 7.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(Color(0xFFCBD5E1), androidx.compose.ui.geometry.Offset(center, cy - 7.dp.toPx()), androidx.compose.ui.geometry.Offset(center, cy + 7.dp.toPx()), 1.dp.toPx())
        } else {
            drawLine(accent, androidx.compose.ui.geometry.Offset(start, cy), androidx.compose.ui.geometry.Offset(x, cy), 7.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        drawCircle(Color.White, 7.dp.toPx(), androidx.compose.ui.geometry.Offset(x, cy))
        drawCircle(accent, 5.dp.toPx(), androidx.compose.ui.geometry.Offset(x, cy))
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
    onDismiss: () -> Unit,
    onSwapTone: () -> Unit,
    onMute: () -> Unit,
    onSolo: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPanChange: (Float) -> Unit,
    onFx: () -> Unit
) {
    val accent = Color(0xFF22D3EE)
    val panPercent = ((pan.coerceIn(0f, 1f) - 0.5f) * 200f).roundToInt()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().background(Color(0xD9000000)), contentAlignment = Alignment.Center) {
            Card(
                modifier = Modifier.fillMaxWidth(0.64f).widthIn(max = 360.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1420)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(instrumentGlyph(toneName), fontSize = 27.sp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("F${slot + 1} • CH ${slot + 1}", color = accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            Text(toneName.ifBlank { "Sem timbre carregado" }, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (noteActive) "● NOTA ATIVA" else if (enabled) "● ON" else "○ MUTE", color = if (noteActive) Color(0xFF4ADE80) else if (enabled) Color(0xFF86EFAC) else Color(0xFF94A3B8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color(0xFF94A3B8), modifier = Modifier.size(17.dp))
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("VOLUME", color = Color(0xFFCBD5E1), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text("${(volume * 100).roundToInt()}%", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        ChannelFineBar(volume, onVolumeChange, accent)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("PAN", color = Color(0xFFCBD5E1), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(if (panPercent > 0) "R ${panPercent}%" else if (panPercent < 0) "L ${-panPercent}%" else "0", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        ChannelFineBar(pan, onPanChange, accent, centerOrigin = true)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChannelActionChip("Trocar timbre", accent = accent, modifier = Modifier.weight(1.5f), onClick = onSwapTone)
                        ChannelActionChip(if (enabled) "Mute" else "Ligar", active = !enabled, accent = accent, modifier = Modifier.weight(1f), onClick = onMute)
                        ChannelActionChip("Solo", accent = accent, modifier = Modifier.weight(1f), onClick = onSolo)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChannelActionChip("FX", accent = accent, modifier = Modifier.weight(1f), onClick = onFx)
                        ChannelActionChip("Fechar", accent = accent, modifier = Modifier.weight(1f), onClick = onDismiss)
                    }
                }
            }
        }
    }
}

package com.tmteclas.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.tmteclas.app.stage.StageThemePalette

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
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF07111B))
            .border(if (selected) 1.5.dp else 1.dp, accent.copy(alpha = if (selected) 0.95f else 0.7f), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(if (noteActive) Color(0xFF4ADE80) else if (enabled) Color(0xFF22C55E) else Color(0xFF64748B)))
            Spacer(Modifier.width(3.dp))
            Text("CH ${slot + 1}", color = Color(0xFF67E8F9), fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
        Text(instrumentGlyph(toneName), fontSize = 13.sp, maxLines = 1)
        Text(
            toneName.substringBefore(" (").ifBlank { "SEM TIMBRE" },
            color = Color(0xFFE2E8F0), fontSize = 7.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text(
            if (enabled) "${(volume * 100).toInt()}% • ON" else "MUTE",
            color = if (enabled) Color(0xFF86EFAC) else Color(0xFF94A3B8),
            fontSize = 7.sp, fontWeight = FontWeight.SemiBold, maxLines = 1
        )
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
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1420)),
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.accentPrimary.copy(alpha = 0.8f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(instrumentGlyph(toneName), fontSize = 34.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("F${slot + 1} • CH ${slot + 1}", color = Color(0xFF67E8F9), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        Text(toneName.ifBlank { "Sem timbre carregado" }, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(if (noteActive) "● NOTA ATIVA" else if (enabled) "● ON" else "○ MUTE", color = if (noteActive) Color(0xFF4ADE80) else if (enabled) Color(0xFF86EFAC) else Color(0xFF94A3B8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text("VOLUME  ${(volume * 100).toInt()}%", color = Color(0xFFE2E8F0), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Slider(value = volume.coerceIn(0f, 1f), onValueChange = onVolumeChange, colors = SliderDefaults.colors(thumbColor = palette.accentPrimary, activeTrackColor = palette.accentPrimary))
                Text("PAN  ${((pan * 200f) - 100f).toInt()}%", color = Color(0xFFE2E8F0), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Slider(value = pan.coerceIn(0f, 1f), onValueChange = onPanChange, colors = SliderDefaults.colors(thumbColor = palette.accentPrimary, activeTrackColor = palette.accentPrimary))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onSwapTone, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = palette.accentPrimary, contentColor = Color.Black)) { Text("TROCAR TIMBRE", fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                    Button(onClick = onMute, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155))) { Text(if (enabled) "MUTE" else "LIGAR", fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onSolo, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF854D0E))) { Text("SOLO", fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                    Button(onClick = onFx, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155))) { Text("FX", fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                    Button(onClick = onDismiss, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF475569))) { Text("FECHAR", fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

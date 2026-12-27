package com.tmteclas.app

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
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
    val smoothPan by animateFloatAsState(clamped, animationSpec = tween(150), label = "channel-pan")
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
        val x = start + (end - start) * smoothPan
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
    val smoothVolume by animateFloatAsState(clamped, animationSpec = tween(110), label = "channel-fader")
    Canvas(
        Modifier.width(46.dp).height(150.dp)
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
        val y = bottom - (bottom - top) * smoothVolume
        drawLine(accent.copy(alpha = 0.12f + smoothVolume * 0.28f), androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Offset(x, bottom), 12.dp.toPx(), cap = StrokeCap.Round)
        drawLine(Color(0xFF253447), androidx.compose.ui.geometry.Offset(x, top), androidx.compose.ui.geometry.Offset(x, bottom), 5.dp.toPx(), cap = StrokeCap.Round)
        drawLine(accent.copy(alpha = 0.78f), androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Offset(x, bottom), 2.dp.toPx(), cap = StrokeCap.Round)
        drawRoundRect(Color(0xFF050B12), androidx.compose.ui.geometry.Offset(x - 11.dp.toPx(), y - 6.dp.toPx()), androidx.compose.ui.geometry.Size(22.dp.toPx(), 12.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFF1F5F9), Color(0xFF9AA8B5), Color(0xFFE2E8F0))), androidx.compose.ui.geometry.Offset(x - 9.dp.toPx(), y - 4.dp.toPx()), androidx.compose.ui.geometry.Size(18.dp.toPx(), 8.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
        drawLine(accent, androidx.compose.ui.geometry.Offset(x - 4.dp.toPx(), y), androidx.compose.ui.geometry.Offset(x + 4.dp.toPx(), y), 1.2.dp.toPx())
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
    dialSize: androidx.compose.ui.unit.Dp = 124.dp,
    onClick: (() -> Unit)? = null
) {
    val smoothVolume by animateFloatAsState(volume.coerceIn(0f, 1f), animationSpec = tween(120), label = "oled-level")
    val pulseTransition = rememberInfiniteTransition(label = "oled-pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "oled-pulse-alpha"
    )
    Box(
        Modifier.size(dialSize).clip(CircleShape).clickable(enabled = onClick != null) { onClick?.invoke() }
            .background(Color(0xFF1E242B))
            .border(1.dp, Color(0xFF3A4651), CircleShape)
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
            if (noteActive) drawArc(accent.copy(alpha = pulse), -225f, 270f, false,
                androidx.compose.ui.geometry.Offset(0f, 0f),
                androidx.compose.ui.geometry.Size(size.width, size.height),
                style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
            drawArc(if (enabled) accent else Color(0xFF64748B), -225f, 270f * smoothVolume, false,
                androidx.compose.ui.geometry.Offset(inset, inset),
                androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                style = Stroke(stroke, cap = StrokeCap.Round))
            if (noteActive) drawArc(Color(0xFF25B8E6).copy(alpha = pulse), -40f, 35f, false,
                androidx.compose.ui.geometry.Offset(1.dp.toPx(), 1.dp.toPx()),
                androidx.compose.ui.geometry.Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(horizontal = 9.dp)) {
            Text(instrumentGlyph(toneName), fontSize = 28.sp, maxLines = 1)
            Text(toneName.substringBefore(" (").ifBlank { "SEM TIMBRE" }, color = Color(0xFFF1F5F9), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("CH ${slot + 1} • F${slot + 1} • ${if (enabled) "ON" else "MUTE"}", color = if (enabled) Color(0xFF86EFAC) else Color(0xFF94A3B8), fontSize = 6.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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
            .background(if (active) accent.copy(alpha = 0.16f) else Color(0xFF14191E))
            .border(1.dp, if (active) accent else Color(0xFF3A4651), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (active) accent else Color(0xFFE2E8F0), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun ChannelMontageKnob(
    value: Float, title: String, readout: String, accent: Color,
    onValueChange: (Float) -> Unit, modifier: Modifier = Modifier, knobSize: Dp = 88.dp
) {
    val latestValue by rememberUpdatedState(value)
    val smooth by animateFloatAsState(value.coerceIn(0f, 1f), animationSpec = tween(120), label = "montage-knob")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Canvas(Modifier.size(knobSize)
            .pointerInput(Unit) { detectTapGestures { p -> onValueChange((1f - p.y / size.height).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectDragGestures { change, drag -> change.consume(); onValueChange((latestValue - drag.y / size.height * 1.7f).coerceIn(0f, 1f)) } }
        ) {
            val c = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.39f
            val st = 5.dp.toPx()
            val bounds = androidx.compose.ui.geometry.Offset(c.x-r, c.y-r)
            val arcSize = androidx.compose.ui.geometry.Size(r*2f, r*2f)
            drawCircle(Color(0xFF071019), r + 8.dp.toPx(), c)
            drawCircle(Color(0xFF253442), r + 8.dp.toPx(), c, style = Stroke(1.dp.toPx()))
            drawArc(Color(0xFF344454), 135f, 270f, false, bounds, arcSize, style = Stroke(st, cap = StrokeCap.Round))
            drawArc(accent.copy(alpha = 0.22f), 135f, 270f * smooth, false, bounds, arcSize, style = Stroke(9.dp.toPx(), cap = StrokeCap.Round))
            drawArc(accent, 135f, 270f * smooth, false, bounds, arcSize, style = Stroke(st, cap = StrokeCap.Round))
            val a = Math.toRadians(135.0 + 270.0 * smooth)
            val end = androidx.compose.ui.geometry.Offset(c.x + kotlin.math.cos(a).toFloat() * (r-8.dp.toPx()), c.y + kotlin.math.sin(a).toFloat() * (r-8.dp.toPx()))
            drawLine(Color(0xFFEAF4FA), c, end, 2.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(accent, 3.dp.toPx(), c)
            drawCircle(Color(0xFF101923), r - 9.dp.toPx(), c)
        }
        Text(title, color = Color(0xFFB9CBD8), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
        Text(readout, color = accent, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

@Composable
fun ChannelOledExpandedDialog(
    slot: Int, toneName: String, volume: Float, pan: Float, enabled: Boolean,
    palette: StageThemePalette, noteActive: Boolean, soloActive: Boolean,
    onDismiss: () -> Unit, onSwapTone: () -> Unit, onMute: () -> Unit, onSolo: () -> Unit,
    onVolumeChange: (Float) -> Unit, onPanChange: (Float) -> Unit, onFx: () -> Unit
) {
    val accent = Color(0xFF19C37D)
    val cyan = Color(0xFF25B8E6)
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val panPercent = ((pan.coerceIn(0f, 1f) - 0.5f) * 200f).roundToInt()
    val db = if (volume <= 0.001f) "−∞" else String.format(java.util.Locale("pt", "BR"), "%.1f", 20f * kotlin.math.log10(volume))
    val panText = when {
        panPercent > 0 -> "R $panPercent%"
        panPercent < 0 -> "L ${-panPercent}%"
        else -> "C"
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)) {
        Box(Modifier.fillMaxSize().background(Color(0xB8000000)).clickable(onClick = onDismiss)
            .padding(horizontal = if (isLandscape) 8.dp else 12.dp, vertical = if (isLandscape) 5.dp else 16.dp),
            contentAlignment = Alignment.Center) {
            Card(
                Modifier.fillMaxWidth(if (isLandscape) 0.98f else 0.96f)
                    .widthIn(min = 300.dp, max = if (isLandscape) 760.dp else 440.dp)
                    .heightIn(max = if (isLandscape) (configuration.screenHeightDp - 8).coerceAtLeast(220).dp else 600.dp)
                    .clickable { },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF101923)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF344B5D))
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .then(if (isLandscape) Modifier else Modifier.verticalScroll(rememberScrollState()))
                        .padding(horizontal = if (isLandscape) 9.dp else 12.dp, vertical = if (isLandscape) 5.dp else 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 3.dp else 9.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("PALCO OLED • CANAL ${slot + 1}", color = cyan,
                            fontSize = if (isLandscape) 9.sp else 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.7.sp)
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onDismiss, modifier = Modifier.size(if (isLandscape) 24.dp else 28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(17.dp))
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(if (isLandscape) 138.dp else 202.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxWidth().height(2.dp)) {
                            drawLine(cyan.copy(alpha = 0.25f), androidx.compose.ui.geometry.Offset(0f, size.height / 2f),
                                androidx.compose.ui.geometry.Offset(size.width, size.height / 2f), 1.dp.toPx())
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            ChannelMontageKnob(volume, "VOLUME", "${(volume * 100).roundToInt()}% • ${db} dB", accent, onVolumeChange,
                                Modifier.weight(1f), knobSize = if (isLandscape) 64.dp else 88.dp)
                            Box(Modifier.weight(1.42f), contentAlignment = Alignment.Center) {
                                ChannelInstrumentDial(toneName, slot, volume, enabled, noteActive, cyan,
                                    if (isLandscape) 104.dp else 132.dp, onSwapTone)
                            }
                            ChannelMontageKnob(pan, "PAN", panText, cyan, onPanChange,
                                Modifier.weight(1f), knobSize = if (isLandscape) 64.dp else 88.dp)
                        }
                    }
                    if (!isLandscape) {
                        Text("Toque no núcleo para abrir a biblioteca de timbres", color = Color(0xFF8FA4B5), fontSize = 8.sp,
                            fontWeight = FontWeight.Medium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 5.dp else 6.dp)) {
                        ChannelActionChip("TIMBRE / BIBLIOTECA", accent = cyan,
                            modifier = Modifier.weight(1.45f).height(if (isLandscape) 32.dp else 38.dp), onClick = onSwapTone)
                        ChannelActionChip("MUTE", active = !enabled, accent = accent,
                            modifier = Modifier.weight(0.8f).height(if (isLandscape) 32.dp else 38.dp), onClick = onMute)
                        ChannelActionChip("SOLO", active = soloActive, accent = cyan,
                            modifier = Modifier.weight(0.8f).height(if (isLandscape) 32.dp else 38.dp), onClick = onSolo)
                        ChannelActionChip("FX", accent = cyan,
                            modifier = Modifier.weight(0.65f).height(if (isLandscape) 32.dp else 38.dp), onClick = onFx)
                    }
                }
            }
        }
    }
}

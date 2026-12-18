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

        // Trilho vertical do fader com arrasto suave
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

        Spacer(Modifier.height(6.dp))

        if (state.isMaster) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF22C55E))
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

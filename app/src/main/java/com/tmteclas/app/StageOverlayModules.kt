package com.tmteclas.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private data class VsStemTrack(
    val id: String,
    val name: String,
    val accent: Color,
    val volume: Float = 0.85f,
    val muted: Boolean = false,
    val solo: Boolean = false
)

@Composable
fun MirroredFadersFullScreenModal(
    layers: List<LayerUiState>,
    selectedSlotIndex: Int,
    masterVolume: Float,
    fxBySlot: Map<Int, ChannelFxState>,
    onSelectSlot: (Int) -> Unit,
    onToggleSlot: (Int) -> Unit,
    onChangeSlotVolume: (Int, Float) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onUpdateChannelFx: (Int, ChannelFxState) -> Unit,
    onPanic: () -> Unit,
    onDismiss: () -> Unit
) {
    val neutralBorder = Color(0xFF23303A)
    val activeLayer = layers.getOrElse(selectedSlotIndex) { layers.first() }
    val activeFx = fxBySlot[activeLayer.index] ?: ChannelFxState(pan = (activeLayer.pan + 1f) / 2f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OledPalette.Background)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MIXER / FADERS (ESPELHADO)",
                        color = OledPalette.AccentCyan,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Sincronizado em tempo real com os canais do palco",
                        color = OledPalette.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onPanic,
                    colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentRed),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("PANIC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(OledPalette.SurfaceCard)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar Faders",
                        tint = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                layers.forEachIndexed { idx, layer ->
                    val isSelected = idx == selectedSlotIndex
                    val isActive = layer.volume > 0.01f
                    val borderColor = if (isSelected) OledPalette.AccentCyan else neutralBorder
                    val accent = if (isActive) OledPalette.AccentGreen else OledPalette.TextSecondary

                    Card(
                        colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(96.dp)
                            .fillMaxHeight()
                            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable { onSelectSlot(idx) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "CH ${idx + 1}",
                                    color = accent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "Slot ${layer.index + 1}",
                                    color = OledPalette.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(layer.volume * 100f).toInt()}%",
                                    color = OledPalette.AccentCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }

                            Slider(
                                value = layer.volume.coerceIn(0f, 1f),
                                onValueChange = { newVol ->
                                    onSelectSlot(idx)
                                    onChangeSlotVolume(idx, newVol)
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent,
                                    inactiveTrackColor = neutralBorder
                                )
                            )

                            Button(
                                onClick = { onToggleSlot(idx) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isActive) OledPalette.AccentGreen else neutralBorder
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isActive) "ATIVO" else "MUTE",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1C20)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(104.dp)
                        .fillMaxHeight()
                        .border(1.5.dp, OledPalette.AccentCyan, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "MASTER",
                                color = OledPalette.AccentCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "SAÍDA",
                                color = OledPalette.TextSecondary,
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${(masterVolume * 100f).toInt()}%",
                                color = OledPalette.AccentCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        Slider(
                            value = masterVolume.coerceIn(0f, 1f),
                            onValueChange = onChangeMasterVolume,
                            colors = SliderDefaults.colors(
                                thumbColor = OledPalette.AccentCyan,
                                activeTrackColor = OledPalette.AccentCyan,
                                inactiveTrackColor = neutralBorder
                            )
                        )

                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (masterVolume > 0.02f) OledPalette.AccentGreen else OledPalette.AccentRed)
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "PAN DO CANAL ATIVO: CH ${activeLayer.index + 1}",
                        color = OledPalette.AccentPurple,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "PAN ${((activeFx.pan * 2f - 1f) * 100f).toInt()}%",
                            color = OledPalette.TextSecondary,
                            fontSize = 10.sp
                        )
                        Slider(
                            value = activeFx.pan.coerceIn(0f, 1f),
                            onValueChange = {
                                onUpdateChannelFx(activeLayer.index, activeFx.copy(pan = it))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExclusiveVsFullScreenModal(
    onDismiss: () -> Unit
) {
    val neutralBorder = Color(0xFF23303A)
    val vsList = remember {
        listOf(
            "VS 01 • Worship / Base Completa (124 BPM)",
            "VS 02 • Arrocha / Teclado + Guia (102 BPM)",
            "VS 03 • Pop / Synth + Bateria (118 BPM)",
            "VS 04 • Balada / Strings + Piano (76 BPM)"
        )
    }
    var selectedVsIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0.18f) }

    val stems = remember {
        mutableStateListOf(
            VsStemTrack("voz", "Voz / Guia", OledPalette.AccentCyan, 0.90f),
            VsStemTrack("piano", "Piano / Teclado", OledPalette.AccentGreen, 0.85f),
            VsStemTrack("pad", "Pad / Synth", OledPalette.AccentPurple, 0.80f),
            VsStemTrack("drums", "Bateria / Percussão", Color(0xFFFF9800), 0.92f),
            VsStemTrack("bass_str", "Baixo / Strings", Color(0xFFE91E63), 0.85f)
        )
    }

    val hasAnySolo = stems.any { it.solo }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OledPalette.Background)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VS EXCLUSIVO • MULTITRACK",
                        color = OledPalette.AccentPurple,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = vsList[selectedVsIndex],
                        color = OledPalette.TextPrimary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(OledPalette.SurfaceCard)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar VS",
                        tint = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                vsList.forEachIndexed { index, title ->
                    val active = index == selectedVsIndex
                    Button(
                        onClick = {
                            selectedVsIndex = index
                            progress = 0f
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) OledPalette.AccentPurple else OledPalette.SurfaceCard
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = title.substringBefore(" •"),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { isPlaying = !isPlaying },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlaying) OledPalette.AccentGreen else OledPalette.AccentCyan
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Play",
                                tint = Color.Black
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPlaying) "PAUSAR" else "PLAY",
                                color = Color.Black,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = {
                                isPlaying = false
                                progress = 0f
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = neutralBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Parar",
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("STOP", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "${(progress * 100f).toInt()}%",
                            color = OledPalette.AccentCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = OledPalette.AccentCyan,
                        trackColor = neutralBorder
                    )
                    Slider(
                        value = progress.coerceIn(0f, 1f),
                        onValueChange = { progress = it }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(stems, key = { _, item -> item.id }) { idx, track ->
                    val effectiveAudible = !track.muted && (!hasAnySolo || track.solo)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (effectiveAudible) track.accent.copy(alpha = 0.75f) else neutralBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = track.name,
                                    color = if (effectiveAudible) OledPalette.TextPrimary else OledPalette.TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            stems[idx] = track.copy(solo = !track.solo)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (track.solo) Color(0xFFFFC107) else neutralBorder
                                        ),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "SOLO",
                                            color = if (track.solo) Color.Black else Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            stems[idx] = track.copy(muted = !track.muted)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (track.muted) OledPalette.AccentRed else neutralBorder
                                        ),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "MUTE",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Slider(
                                    value = track.volume.coerceIn(0f, 1f),
                                    onValueChange = { newVol ->
                                        stems[idx] = track.copy(volume = newVol)
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = track.accent,
                                        activeTrackColor = track.accent,
                                        inactiveTrackColor = neutralBorder
                                    )
                                )
                                Text(
                                    text = "${(track.volume * 100f).toInt()}%",
                                    color = track.accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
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
fun Modifier.expandOnPress(
    pressedScale: Float = 1.14f
): Modifier {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by androidx.compose.foundation.interaction.collectIsPressedAsState(interactionSource)
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessHigh
        ),
        label = "buttonExpandOnPress"
    )
    return this.graphicsLayer(scaleX = scale, scaleY = scale)
}


@Composable
fun Modifier.growWithValue(
    value: Float,
    maxExtraScale: Float = 0.22f
): Modifier {
    val clamped = value.coerceIn(0f, 1f)
    val animatedScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = 1f + (clamped * maxExtraScale),
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
        ),
        label = "growWithValueScale"
    )
    return this.graphicsLayer(scaleX = animatedScale, scaleY = animatedScale)
}

@Composable
fun MidiTargetButton(
    targetLabel: String,
    isArmed: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.expandOnPress(1.12f),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isArmed) OledPalette.AccentRed else OledPalette.SurfaceCard
        ),
        shape = RoundedCornerShape(6.dp),
        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = if (isArmed) "MIDI..." else "MIDI • $targetLabel",
            color = if (isArmed) Color.White else OledPalette.AccentCyan,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

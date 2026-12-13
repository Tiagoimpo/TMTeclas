package com.tmteclas.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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

object OledPalette {
    val Background = Color(0xFF05070A)
    val SurfaceCard = Color(0xFF0E131A)
    val SurfaceActive = Color(0xFF152232)
    val AccentCyan = Color(0xFF00E5FF)
    val AccentGreen = Color(0xFF39E58C)
    val AccentAmber = Color(0xFFFFB020)
    val DangerRed = Color(0xFFFF4D6D)
    val TextPrimary = Color(0xFFF3F6FA)
    val TextSecondary = Color(0xFF8E9BAE)
    val BorderSubtle = Color(0xFF1F2A38)
}

data class LayerUiState(
    val index: Int,
    val label: String,
    val volume: Float = 0.8f,
    val muted: Boolean = false,
    val transpose: Int = 0,
    val keyMin: Int = 0,
    val keyMax: Int = 127,
    val presetName: String = "Sinus / Base"
)

@Composable
fun TMTeclasStageScreen(
    engineStarted: Boolean,
    midiStatus: String,
    lastCcText: String,
    masterVolume: Float,
    selectedSlot: Int,
    layers: List<LayerUiState>,
    onSelectSlot: (Int) -> Unit,
    onToggleMute: (Int) -> Unit,
    onChangeLayerVolume: (Int, Float) -> Unit,
    onChangeTranspose: (Int, Int) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onTriggerQuickPad: (note: Int, velocity: Int) -> Unit,
    onReleaseQuickPad: (note: Int) -> Unit,
    onPanicAllNotesOff: () -> Unit
) {
    val activeLayer = layers.getOrElse(selectedSlot) { layers.first() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = OledPalette.Background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Barra superior de status e Master
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(OledPalette.SurfaceCard)
                    .border(1.dp, OledPalette.BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "TM TECLAS",
                            color = OledPalette.AccentCyan,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (engineStarted) "OBOE LIVE" else "OBOE OFF",
                            color = if (engineStarted) OledPalette.AccentGreen else OledPalette.DangerRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "$midiStatus  •  $lastCcText",
                        color = OledPalette.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.width(130.dp)) {
                        Text(
                            text = "MASTER ${(masterVolume * 100).toInt()}%",
                            color = OledPalette.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Slider(
                            value = masterVolume,
                            onValueChange = onChangeMasterVolume,
                            colors = SliderDefaults.colors(
                                thumbColor = OledPalette.AccentCyan,
                                activeTrackColor = OledPalette.AccentCyan
                            )
                        )
                    }

                    Button(
                        onClick = onPanicAllNotesOff,
                        colors = ButtonDefaults.buttonColors(containerColor = OledPalette.DangerRed),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("PANIC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Faixa de 8 Camadas (Slots 1 a 8)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "CAMADAS (8 SLOTS)",
                    color = OledPalette.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(layers) { idx, layer ->
                        val isSelected = idx == selectedSlot
                        Column(
                            modifier = Modifier
                                .width(116.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) OledPalette.SurfaceActive else OledPalette.SurfaceCard
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) OledPalette.AccentCyan else OledPalette.BorderSubtle,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectSlot(idx) }
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = layer.label,
                                    color = if (layer.muted) OledPalette.TextSecondary else OledPalette.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (layer.muted) OledPalette.DangerRed.copy(alpha = 0.25f)
                                            else OledPalette.AccentGreen.copy(alpha = 0.2f)
                                        )
                                        .clickable { onToggleMute(idx) }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (layer.muted) "MUTE" else "ON",
                                        color = if (layer.muted) OledPalette.DangerRed else OledPalette.AccentGreen,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = layer.presetName,
                                color = OledPalette.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Text(
                                text = "Vol ${(layer.volume * 100).toInt()}% • ${if (layer.transpose >= 0) "+${layer.transpose}" else "${layer.transpose}"}st",
                                color = OledPalette.AccentCyan,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            // Painel da camada selecionada + Pads de toque rápido
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OledPalette.SurfaceCard)
                        .border(1.dp, OledPalette.BorderSubtle, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${activeLayer.label}: ${activeLayer.presetName}",
                        color = OledPalette.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Slider(
                        value = activeLayer.volume,
                        onValueChange = { onChangeLayerVolume(activeLayer.index, it) },
                        colors = SliderDefaults.colors(
                            thumbColor = OledPalette.AccentGreen,
                            activeTrackColor = OledPalette.AccentGreen
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Oitava / Semitons: ${activeLayer.transpose}",
                            color = OledPalette.TextSecondary,
                            fontSize = 12.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onChangeTranspose(activeLayer.index, activeLayer.transpose - 1) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OledPalette.SurfaceActive)
                            ) {
                                Text("-1", color = OledPalette.TextPrimary, fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onChangeTranspose(activeLayer.index, activeLayer.transpose + 1) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = OledPalette.SurfaceActive)
                            ) {
                                Text("+1", color = OledPalette.TextPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // 4 Pads de teste rápido (C3, E3, G3, C4)
                val quickNotes = listOf(
                    48 to "C3",
                    52 to "E3",
                    55 to "G3",
                    60 to "C4"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OledPalette.SurfaceCard)
                        .border(1.dp, OledPalette.BorderSubtle, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "PADS DE TOQUE RÁPIDO",
                        color = OledPalette.AccentAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickNotes.forEach { (midiNote, noteName) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(74.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OledPalette.SurfaceActive)
                                    .border(1.dp, OledPalette.AccentCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        onTriggerQuickPad(midiNote, 105)
                                        onReleaseQuickPad(midiNote)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = noteName,
                                    color = OledPalette.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.tmteclas.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsInputComponent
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt

object OledPalette {
    val Background = Color(0xFF070A0E)
    val SurfaceCard = Color(0xFF10161F)
    val SurfaceActive = Color(0xFF152436)
    val AccentCyan = Color(0xFF28D7F5)
    val AccentGreen = Color(0xFF22C55E)
    val AccentRed = Color(0xFFEF4444)
    val AccentAmber = Color(0xFFF59E0B)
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
    var showGalleryModal by remember { mutableStateOf(false) }
    var showMidiModal by remember { mutableStateOf(false) }

    val activeSlot = layers.getOrElse(selectedSlotIndex) { layers.first() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledPalette.Background)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Barra superior: status MIDI, Master, Ações e PANIC
        Card(
            colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "TM TECLAS",
                                color = OledPalette.TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "OBOE LIVE • OFFLINE",
                                color = OledPalette.AccentGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = "$midiStatus • $lastMidiSummary",
                            color = OledPalette.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { showGalleryModal = true },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = OledPalette.AccentCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("TIMBRES (${toneLibrary.size})", color = OledPalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showMidiModal = true },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.SettingsInputComponent, contentDescription = null, tint = OledPalette.AccentAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("MIDI", color = OledPalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "MASTER ${(masterVolume * 100).roundToInt()}%",
                        color = OledPalette.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.width(105.dp)
                    )
                    Slider(
                        value = masterVolume,
                        onValueChange = onChangeMasterVolume,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = OledPalette.AccentCyan,
                            activeTrackColor = OledPalette.AccentCyan
                        )
                    )
                    Button(
                        onClick = onPanic,
                        colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentRed),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("PANIC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                // Barra de progresso em segundo plano para importação de arquivos/pastas
                if (importProgress.isImporting || importProgress.processedCount > 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(OledPalette.SurfaceActive)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = importProgress.statusSummary,
                                color = OledPalette.AccentCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "${importProgress.processedCount}/${importProgress.totalFound}",
                                color = OledPalette.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        if (importProgress.currentLabel.isNotBlank()) {
                            Text(
                                text = "Arquivo: ${importProgress.currentLabel}",
                                color = OledPalette.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val fraction = if (importProgress.totalFound > 0) {
                            (importProgress.processedCount.toFloat() / importProgress.totalFound.toFloat()).coerceIn(0f, 1f)
                        } else if (importProgress.isImporting) {
                            0.25f
                        } else {
                            1f
                        }
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth(),
                            color = OledPalette.AccentGreen,
                            trackColor = OledPalette.BorderSubtle
                        )
                    }
                }
            }
        }

        // Camadas (8 Slots)
        Text(
            text = "CAMADAS (8 SLOTS)",
            color = OledPalette.TextSecondary,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            layers.forEach { layer ->
                val isSelected = layer.index == selectedSlotIndex
                val borderColor = if (isSelected) OledPalette.AccentCyan else OledPalette.BorderSubtle
                val bgColor = if (isSelected) OledPalette.SurfaceActive else OledPalette.SurfaceCard

                Column(
                    modifier = Modifier
                        .width(136.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor)
                        .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
                        .clickable { onSelectSlot(layer.index) }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = layer.title,
                            color = OledPalette.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (layer.isEnabled) OledPalette.AccentGreen.copy(alpha = 0.2f) else OledPalette.BorderSubtle)
                                .clickable { onToggleSlot(layer.index) }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (layer.isEnabled) "ON" else "OFF",
                                color = if (layer.isEnabled) OledPalette.AccentGreen else OledPalette.TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Text(
                        text = layer.soundName,
                        color = OledPalette.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val semiLabel = if (layer.transposeSemitones >= 0) "+${layer.transposeSemitones}st" else "${layer.transposeSemitones}st"
                    Text(
                        text = "Vol ${(layer.volume * 100).roundToInt()}\% •$semiLabel",
                        color = OledPalette.AccentCyan,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Painel inferior: Controles do Slot + Pads de Toque Rápido
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.15f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${activeSlot.title}:${activeSlot.soundName}",
                            color = OledPalette.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        OutlinedButton(
                            onClick = { showGalleryModal = true },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Trocar", color = OledPalette.AccentCyan, fontSize = 11.sp)
                        }
                    }

                    Slider(
                        value = activeSlot.volume,
                        onValueChange = { onChangeSlotVolume(activeSlot.index, it) },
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
                            text = "

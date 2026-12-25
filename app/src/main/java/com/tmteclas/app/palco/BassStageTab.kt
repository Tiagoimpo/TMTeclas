package com.tmteclas.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun BassStageTab(
    toneLibrary: List<ImportedToneItem>,
    selectedSlot: Int,
    onApplyTone: (ImportedToneItem) -> Unit,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    onNoteOn: (Int, Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    onGlideChange: (Float) -> Unit,
    onPresetChange: (Int) -> Unit,
    onDownloadBassPack: (String) -> Unit,
    downloadStatus: String,
    onClose: () -> Unit
) {
    var instrument by remember { mutableStateOf("ELÉTRICO • FINGER") }
    var glideTime by remember { mutableFloatStateOf(0.35f) }
    var favorites by remember { mutableStateOf(setOf<String>()) }
    var showFavorites by remember { mutableStateOf(false) }
    val bassTypes = listOf("ELÉTRICO • FINGER", "ELÉTRICO • SLAP", "ACÚSTICO / UPRIGHT", "SYNTH BASS")

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(
            Modifier.fillMaxSize().background(OledPalette.Background).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("BAIXO", color = OledPalette.AccentCyan, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Instrumentos graves • Slot ${selectedSlot + 1}", color = OledPalette.TextSecondary, fontSize = 11.sp)
                }
                Button(onClick = onClose, colors = ButtonDefaults.buttonColors(containerColor = OledPalette.SurfaceActive)) {
                    Text("VOLTAR", color = OledPalette.TextPrimary)
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TIPO DE BAIXO • PRESETS GM", color = OledPalette.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    bassTypes.forEach { type ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                                .background(if (instrument == type) OledPalette.SurfaceActive else Color.Transparent)
                                .border(1.dp, if (instrument == type) OledPalette.AccentCyan else OledPalette.BorderSubtle, RoundedCornerShape(8.dp))
                                .clickable {
                                    instrument = type
                                    onPresetChange(when (type) {
                                        "ELÉTRICO • FINGER" -> 33
                                        "ELÉTRICO • SLAP" -> 36
                                        "ACÚSTICO / UPRIGHT" -> 32
                                        else -> 38
                                    })
                                }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(type, color = if (instrument == type) OledPalette.AccentCyan else OledPalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            if (instrument == type) Text("SELECIONADO", color = OledPalette.AccentGreen, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("GLIDE / PORTAMENTO", color = OledPalette.AccentCyan, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    Text("Tempo configurado: ${(glideTime * 2000).toInt()} ms", color = OledPalette.TextPrimary, fontSize = 11.sp)
                    Slider(value = glideTime, onValueChange = { glideTime = it; onGlideChange(it * 2000f) }, valueRange = 0f..1f)
                    Text("Segure uma nota e pressione outra para deslizar a afinação.", color = OledPalette.TextSecondary, fontSize = 10.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (showFavorites) "TIMBRES FAVORITOS" else "BIBLIOTECA DE TIMBRES", color = OledPalette.TextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                Button(onClick = { showFavorites = !showFavorites }, colors = ButtonDefaults.buttonColors(containerColor = OledPalette.SurfaceActive)) {
                    Text(if (showFavorites) "TODOS" else "FAVORITOS", color = OledPalette.TextPrimary, fontSize = 9.sp)
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("TECLADO DE BAIXO • TOQUE E SEGURE", color = OledPalette.AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    CustomizablePianoKeyboard(
                        onNoteOn = onNoteOn,
                        onNoteOff = onNoteOff,
                        height = 112.dp,
                        startNote = 36,
                        whiteKeyCount = 14,
                        keyFormat = KeyFormat.STAGE_LED,
                        accentColor = OledPalette.AccentCyan
                    )
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("BAIXAR TIMBRES GRATUITOS • CC0", color = OledPalette.AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    FreeBassSoundfontStore.packs.forEach { pack ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(pack.name, color = OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(pack.description, color = OledPalette.TextSecondary, fontSize = 9.sp)
                            }
                            Button(onClick = { onDownloadBassPack(pack.id) }, colors = ButtonDefaults.buttonColors(containerColor = OledPalette.SurfaceActive)) {
                                Text("BAIXAR", color = OledPalette.AccentCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(downloadStatus, color = OledPalette.TextSecondary, fontSize = 9.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onImportSingleFile, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = OledPalette.SurfaceActive)) {
                    Text("IMPORTAR WAV / SF2", fontSize = 9.sp, color = OledPalette.TextPrimary)
                }
                Button(onClick = onImportFolder, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = OledPalette.SurfaceActive)) {
                    Text("IMPORTAR PASTA", fontSize = 9.sp, color = OledPalette.TextPrimary)
                }
            }
            if (toneLibrary.isEmpty()) {
                Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("Nenhum timbre instalado", color = OledPalette.TextPrimary, fontWeight = FontWeight.Bold)
                    Text("Importe bancos WAV ou SF2. A biblioteca gratuita será ampliada.", color = OledPalette.TextSecondary, fontSize = 10.sp)
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(toneLibrary.filter { !showFavorites || it.id in favorites }, key = { it.id }) { tone ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(OledPalette.SurfaceCard).border(1.dp, OledPalette.BorderSubtle, RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(tone.displayName, color = OledPalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("${tone.format} • ${tone.status}", color = OledPalette.TextSecondary, fontSize = 9.sp)
                            }
                            Text(if (tone.id in favorites) "★" else "☆", color = OledPalette.AccentAmber, modifier = Modifier.clickable {
                                favorites = if (tone.id in favorites) favorites - tone.id else favorites + tone.id
                            }.padding(8.dp))
                            Button(onClick = { onApplyTone(tone); onClose() }, colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentCyan)) {
                                Text("USAR", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

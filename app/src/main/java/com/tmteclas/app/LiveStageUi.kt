package com.tmteclas.app

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import com.tmteclas.app.stage.StageThemeType
import com.tmteclas.app.stage.StageThemes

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

    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("tmteclas_stage_theme", Context.MODE_PRIVATE) }
    var selectedTheme by remember {
        mutableStateOf(
            runCatching {
                StageThemeType.valueOf(prefs.getString("theme_type", StageThemeType.CONSOLE_DARK.name) ?: StageThemeType.CONSOLE_DARK.name)
            }.getOrDefault(StageThemeType.CONSOLE_DARK)
        )
    }
    val palette = remember(selectedTheme) { StageThemes.byType(selectedTheme) }
    val activeSlot = layers.getOrElse(selectedSlotIndex) { layers.first() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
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
                                color = palette.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "OBOE LIVE • OFFLINE",
                                color = palette.accentActive,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.surfaceElevated)
                                    .clickable {
                                        val next = when (selectedTheme) {
                                            StageThemeType.CONSOLE_DARK -> StageThemeType.ANALOG_PRECISION
                                            StageThemeType.ANALOG_PRECISION -> StageThemeType.STUDIO_PRO
                                            StageThemeType.STUDIO_PRO -> StageThemeType.CONSOLE_DARK
                                        }
                                        selectedTheme = next
                                        prefs.edit().putString("theme_type", next.name).apply()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (selectedTheme) {
                                        StageThemeType.CONSOLE_DARK -> "TEMA: DARK"
                                        StageThemeType.ANALOG_PRECISION -> "TEMA: ANALOG"
                                        StageThemeType.STUDIO_PRO -> "TEMA: STUDIO"
                                    },
                                    color = palette.accentPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        Text(
                            text = "$midiStatus • $lastMidiSummary",
                            color = palette.textSecondary,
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
                            Text("TIMBRES (${toneLibrary.size})", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showMidiModal = true },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.SettingsInputComponent, contentDescription = null, tint = OledPalette.AccentAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("MIDI", color = palette.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
                        color = palette.textPrimary,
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
                                color = palette.accentPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "${importProgress.processedCount}/${importProgress.totalFound}",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        if (importProgress.currentLabel.isNotBlank()) {
                            Text(
                                text = "Arquivo: ${importProgress.currentLabel}",
                                color = palette.textSecondary,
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
                            color = palette.accentActive,
                            trackColor = OledPalette.BorderSubtle
                        )
                    }
                }
            }
        }

        // Camadas (8 Slots)
        Text(
            text = "CAMADAS (8 SLOTS)",
            color = palette.textSecondary,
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
                            color = palette.textPrimary,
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
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val semiLabel = if (layer.transposeSemitones >= 0) "+${layer.transposeSemitones}st" else "${layer.transposeSemitones}st"
                    Text(
                        text = "Vol ${(layer.volume * 100).roundToInt()}% • $semiLabel",
                        color = palette.accentPrimary,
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
                            text = "${activeSlot.title}: ${activeSlot.soundName}",
                            color = palette.textPrimary,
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
                            Text("Trocar", color = palette.accentPrimary, fontSize = 11.sp)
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
                            text = "Semitons: ${activeSlot.transposeSemitones}",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onChangeSlotTranspose(activeSlot.index, activeSlot.transposeSemitones - 1) },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("-1", color = palette.textPrimary)
                            }
                            OutlinedButton(
                                onClick = { onChangeSlotTranspose(activeSlot.index, activeSlot.transposeSemitones + 1) },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("+1", color = palette.textPrimary)
                            }
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "PADS DE TOQUE RÁPIDO",
                        color = palette.textSecondary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    val pads = listOf(
                        "C3" to 48,
                        "E3" to 52,
                        "G3" to 55,
                        "C4" to 60
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pads.forEach { (label, note) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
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
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Teclado virtual integrado
        KeyboardPadUi(
            defaultOctaveStart = 60,
            defaultVelocity = 110,
            onNoteOn = { note, vel -> onTriggerQuickPad(note, vel) },
            onNoteOff = { note -> onReleaseQuickPad(note) }
        )
    }

    // Modal da Galeria Offline + Importação de Arquivo e Pasta
    if (showGalleryModal) {
        Dialog(
            onDismissRequest = { showGalleryModal = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "GALERIA OFFLINE • ${activeSlot.title}",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Arquivos salvos internamente no app (.SF2 / .WAV)",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        IconButton(onClick = { showGalleryModal = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar", tint = OledPalette.TextPrimary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onImportSingleFile,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentCyan),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Importar Arquivo", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Button(
                            onClick = onImportFolder,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentGreen),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Importar Pasta", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    if (importProgress.isImporting || importProgress.processedCount > 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(OledPalette.SurfaceActive)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${importProgress.statusSummary} (${importProgress.processedCount}/${importProgress.totalFound})",
                                color = palette.accentPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = importProgress.currentLabel,
                                color = palette.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(color = OledPalette.BorderSubtle)

                    // Opção padrão sintético
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (activeSlot.soundPath.isEmpty()) OledPalette.SurfaceActive else Color.Transparent)
                            .clickable {
                                onSelectToneForSlot(activeSlot.index, null)
                                showGalleryModal = false
                            }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Sinus / Base (Timbre Interno)", color = palette.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Raiz • Sintético Instantâneo", color = palette.textSecondary, fontSize = 11.sp)
                        }
                        Text("OK", color = palette.accentActive, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    LazyColumn(
                        modifier = Modifier.height(260.dp),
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
                                        showGalleryModal = false
                                    }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = OledPalette.AccentCyan, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "${item.displayName} [${item.format}]",
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Pasta: ${item.folderPath}",
                                            color = palette.textSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    text = item.status,
                                    color = palette.accentActive,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal de MIDI Automático e MIDI Learn
    if (showMidiModal) {
        var selectedAction by remember { mutableStateOf(learnTargetAction) }
        var selectedTargetSlot by remember { mutableStateOf(learnTargetSlot) }
        val actions = listOf("SLOT_VOL", "SLOT_TOGGLE", "SLOT_SEMITONE", "MASTER_VOL", "SUSTAIN", "PANIC")

        Dialog(
            onDismissRequest = {
                onCancelMidiLearn()
                showMidiModal = false
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MIDI AUTO + MIDI LEARN",
                                color = palette.textPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "$midiStatus • $lastMidiSummary",
                                color = palette.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        IconButton(onClick = onRescanMidi) {
                            Icon(Icons.Default.Refresh, contentDescription = "Rescanear MIDI", tint = OledPalette.AccentCyan)
                        }
                        IconButton(onClick = {
                            onCancelMidiLearn()
                            showMidiModal = false
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Fechar", tint = OledPalette.TextPrimary)
                        }
                    }

                    Text("1. Escolha a função:", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Text("2. Escolha o Slot (1 a 8):", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Slot ${s + 1}",
                                    color = if (active) Color.Black else OledPalette.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (midiLearnArmed) {
                                onCancelMidiLearn()
                            } else {
                                onArmMidiLearn(selectedAction, selectedTargetSlot)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (midiLearnArmed) OledPalette.AccentAmber else OledPalette.AccentGreen
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (midiLearnArmed) "OUVINDO CONTROLE... (TOQUE PARA CANCELAR)" else "ATIVAR MIDI LEARN E MOVER CONTROLE NO TECLADO",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }

                    HorizontalDivider(color = OledPalette.BorderSubtle)
                    Text("Vínculos Salvos (${midiRules.size}):", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                    LazyColumn(
                        modifier = Modifier.height(150.dp),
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
                                    text = "${rule.controlType} ${rule.controlNumber} (Ch ${rule.channel + 1}) -> ${rule.targetAction} [Slot ${rule.slotIndex + 1}]",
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
    }
}

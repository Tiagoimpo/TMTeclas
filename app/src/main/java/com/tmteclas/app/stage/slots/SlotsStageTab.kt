package com.tmteclas.app.stage
import com.tmteclas.app.expandOnPress

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

data class StageSlotItem(
    val id: Int,
    val name: String,
    val category: String = "TIMBRE",
    val isActive: Boolean = true,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val octave: Int = 0,
    val volume: Float = 0.85f
)

@Composable
fun SlotsStageTab(
    modifier: Modifier = Modifier,
    availableTimbres: List<String> = listOf(
        "Stage Grand",
        "Warm Pad",
        "Bright Synth",
        "Retro Lead",
        "Electric Piano"
    ),
    onImportSoundFontForSlot: (Int) -> Unit = {},
    onSlotChanged: (StageSlotItem) -> Unit = {}
) {
    var slots by remember {
        mutableStateOf(
            listOf(
                StageSlotItem(id = 1, name = "Camada 1 — Piano", category = "PIANO", isActive = true, volume = 0.85f),
                StageSlotItem(id = 2, name = "Camada 2 — Pad", category = "PAD", isActive = true, volume = 0.75f),
                StageSlotItem(id = 3, name = "Camada 3 — Lead", category = "SYNTH", isActive = true, volume = 0.70f)
            )
        )
    }
    var pickerForSlotId by remember { mutableStateOf<Int?>(null) }

    val cyanGlow = Color(0xFF00E5FF)
    val amberGlow = Color(0xFFFFB020)
    val panelBg = Color(0xFF0B1220)
    val cardBg = Color(0xFF10192B)

    fun updateSlot(slotId: Int, transform: (StageSlotItem) -> StageSlotItem) {
        slots = slots.map { current ->
            if (current.id == slotId) {
                val updated = transform(current)
                onSlotChanged(updated)
                updated
            } else {
                current
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF060B14), Color(0xFF0A1220))
                )
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(panelBg)
                .border(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(cyanGlow.copy(alpha = 0.65f), Color(0xFF1E293B), amberGlow.copy(alpha = 0.5f))
                    ),
                    RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(cyanGlow)
                )
                Text(
                    text = "CANAIS & SLOTS DE PALCO (${slots.count { it.isActive }} ATIVOS)",
                    color = cyanGlow,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(cyanGlow.copy(alpha = 0.14f))
                        .border(1.dp, cyanGlow.copy(alpha = 0.55f), RoundedCornerShape(7.dp))
                        .clickable {
                            val targetId = pickerForSlotId ?: slots.firstOrNull()?.id ?: 1
                            onImportSoundFontForSlot(targetId)
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AudioFile,
                            contentDescription = "Importar SF2",
                            tint = cyanGlow,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "IMPORTAR .SF2",
                            color = cyanGlow,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(cyanGlow)
                        .clickable {
                            val nextId = (slots.maxOfOrNull { it.id } ?: 0) + 1
                            val newSlot = StageSlotItem(
                                id = nextId,
                                name = "Camada $nextId — Timbre",
                                category = "SF2 / TIMBRE",
                                isActive = true,
                                volume = 0.80f
                            )
                            slots = slots + newSlot
                            onSlotChanged(newSlot)
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Adicionar Slot",
                            tint = Color.Black,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "SLOT",
                            color = Color.Black,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(slots, key = { it.id }) { slot ->
                val borderBrush = if (slot.isActive && !slot.isMuted) {
                    Brush.horizontalGradient(listOf(cyanGlow.copy(alpha = 0.65f), Color(0xFF25344D)))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF1E293B)))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBg)
                        .border(1.dp, borderBrush, RoundedCornerShape(12.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SLOT ${slot.id} • ${slot.category.uppercase()}",
                            color = amberGlow,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = slot.isActive,
                            onCheckedChange = { checked ->
                                updateSlot(slot.id) { it.copy(isActive = checked) }
                            },
                            modifier = Modifier.height(24.dp),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.Black,
                                checkedTrackColor = cyanGlow
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1E293B))
                            .border(1.dp, cyanGlow.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .clickable { pickerForSlotId = slot.id }
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = slot.name,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StageToggleChip(
                            label = "M",
                            active = slot.isMuted,
                            activeColor = Color(0xFFFF4444),
                            onClick = {
                                updateSlot(slot.id) { it.copy(isMuted = !it.isMuted) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StageToggleChip(
                            label = "S",
                            active = slot.isSolo,
                            activeColor = amberGlow,
                            onClick = {
                                updateSlot(slot.id) { it.copy(isSolo = !it.isSolo) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StageStepChip(
                            label = "OCT ${if (slot.octave >= 0) "+${slot.octave}" else slot.octave}",
                            onClick = {
                                val nextOct = if (slot.octave >= 2) -2 else slot.octave + 1
                                updateSlot(slot.id) { it.copy(octave = nextOct) }
                            },
                            modifier = Modifier.weight(1.4f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "VOL ${(slot.volume * 100).toInt()}%",
                            color = Color(0xFFCBD5E1),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(58.dp)
                        )
                        Slider(
                            value = slot.volume,
                            onValueChange = { newVol ->
                                updateSlot(slot.id) { it.copy(volume = newVol) }
                            },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = cyanGlow,
                                activeTrackColor = cyanGlow,
                                inactiveTrackColor = Color(0xFF1E293B)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    pickerForSlotId?.let { targetSlotId ->
        val currentSlot = slots.firstOrNull { it.id == targetSlotId }
        Dialog(onDismissRequest = { pickerForSlotId = null }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Card(
                modifier = Modifier.fillMaxSize().padding(8.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1220)),
                border = BorderStroke(1.dp, cyanGlow.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TIMBRE • SLOT $targetSlotId",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        IconButton(
                            onClick = { pickerForSlotId = null },
                            modifier = Modifier.size(28.dp).expandOnPress()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Fechar",
                                tint = Color.White
                            )
                        }
                    }

                    Button(
                        onClick = {
                            pickerForSlotId = null
                            onImportSoundFontForSlot(targetSlotId)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = cyanGlow),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.AudioFile,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "IMPORTAR SOUND FONT (.SF2) / TIMBRE",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }

                    availableTimbres.forEach { timbreName ->
                        val selected = currentSlot?.name == timbreName
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color(0xFF132A42) else Color(0xFF10192B))
                                .border(
                                    1.dp,
                                    if (selected) cyanGlow else Color(0xFF23324A),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    updateSlot(targetSlotId) {
                                        it.copy(name = timbreName, category = "TIMBRE", isActive = true)
                                    }
                                    pickerForSlotId = null
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = timbreName,
                                color = if (selected) cyanGlow else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageToggleChip(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) activeColor.copy(alpha = 0.24f) else Color(0xFF0B1220))
            .border(
                1.dp,
                if (active) activeColor else Color(0xFF283548),
                RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) activeColor else Color(0xFF94A3B8),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun StageStepChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(26.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFF0B1220))
            .border(1.dp, Color(0xFF283548), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color(0xFFE2E8F0),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

package com.tmtimbres.app.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tmtimbres.app.model.LayerUiState
import com.tmtimbres.app.ui.instrument.TimbrePresetOption

@Composable
fun PianoLibraryTab(
    timbreOptions: List<TimbrePresetOption>,
    layers: List<LayerUiState>,
    localSfPathByLabel: Map<String, String>,
    sfUriByLabel: Map<String, Uri>,
    onBackToFaders: () -> Unit,
    onLoadLayer: (LayerUiState, Uri?) -> Unit
) {
    var timbreSearch by remember { mutableStateOf("") }
    val filteredTimbres = remember(timbreOptions.size, timbreSearch) {
        val q = timbreSearch.trim().lowercase()
        if (q.isEmpty()) timbreOptions.toList()
        else timbreOptions.filter {
            it.presetName.lowercase().contains(q) ||
                it.sfLabel.lowercase().contains(q) ||
                it.presetIndex.toString().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Timbres baixados (${filteredTimbres.size}/${timbreOptions.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = AppAmber
            )
            Button(onClick = onBackToFaders) {
                Text("Voltar ao Piano / Faders", fontSize = 12.sp)
            }
        }
        OutlinedTextField(
            value = timbreSearch,
            onValueChange = { timbreSearch = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            singleLine = true,
            placeholder = { Text("Filtrar por nome, pasta/SF2 ou índice...") }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(
                items = filteredTimbres,
                key = { idx, opt -> "${opt.stableKey}#$idx" }
            ) { idx, opt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppTopBar)
                        .clickable {
                            val targetSlot = layers.indexOfFirst { it.enabled }.takeIf { it >= 0 } ?: 0
                            val current = layers[targetSlot]
                            val updated = current.copy(
                                enabled = true,
                                sfLabel = opt.sfLabel,
                                sfPath = localSfPathByLabel[opt.sfLabel] ?: current.sfPath,
                                presetIndex = opt.presetIndex,
                                presetName = opt.presetName
                            )
                            onLoadLayer(updated, sfUriByLabel[opt.sfLabel])
                            onBackToFaders()
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${idx + 1}. ${opt.presetName}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = AppCyan
                        )
                        Text(
                            text = "${opt.sfLabel} · #${opt.presetIndex}",
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )
                    }
                    Text(
                        text = "USAR",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = AppAmber
                    )
                }
            }
        }
    }
}

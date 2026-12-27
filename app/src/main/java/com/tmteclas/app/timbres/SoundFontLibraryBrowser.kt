package com.tmteclas.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

@Composable
fun SoundFontLibraryBrowser(toneLibrary: List<ImportedToneItem>, activeSlot: LayerUiState, slotIndex: Int,
    onSelectToneForSlot: (Int, ImportedToneItem?) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("tmteclas_sf2_library", android.content.Context.MODE_PRIVATE) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Todos") }
    var favoritesOnly by remember { mutableStateOf(false) }
    val catalogs = remember { mutableStateMapOf<String, List<SoundFontPreset>>() }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    val favorites = remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toMutableSet() ?: mutableSetOf()) }
    LaunchedEffect(toneLibrary) {
        toneLibrary.filter { it.format.equals("SF2", true) }.forEach { item ->
            if (catalogs[item.internalPath] == null) catalogs[item.internalPath] = SoundFontPresetCatalog.load(context, item.internalPath)
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        TextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text("Buscar arquivo ou timbre…", fontSize = 11.sp) },
            colors = TextFieldDefaults.colors(focusedContainerColor = Color(0xFF171F2B), unfocusedContainerColor = Color(0xFF171F2B),
                focusedTextColor = Color(0xFFF1F5F9), unfocusedTextColor = Color(0xFFF1F5F9),
                focusedIndicatorColor = OledPalette.AccentCyan, unfocusedIndicatorColor = OledPalette.BorderSubtle))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            items(listOf("Todos", "Piano", "Órgão", "Cordas", "Metais", "Sopros", "Synth", "Percussão", "Outros", "★ Favoritos")) { value ->
                val selected = if (value == "★ Favoritos") favoritesOnly else category == value && !favoritesOnly
                Box(Modifier.clip(RoundedCornerShape(7.dp)).background(if (selected) OledPalette.AccentCyan.copy(alpha = .18f) else Color(0xFF171F2B))
                    .border(1.dp, if (selected) OledPalette.AccentCyan else OledPalette.BorderSubtle, RoundedCornerShape(7.dp))
                    .clickable { if (value == "★ Favoritos") favoritesOnly = !favoritesOnly else { favoritesOnly = false; category = value } }
                    .padding(horizontal = 9.dp, vertical = 6.dp)) {
                    Text(value, color = if (selected) OledPalette.AccentCyan else OledPalette.TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(toneLibrary, key = { it.internalPath }) { tone ->
                val presets = catalogs[tone.internalPath].orEmpty()
                val matching = presets.filter { p ->
                    val textMatch = query.isBlank() || tone.displayName.contains(query, true) || tone.internalPath.contains(query, true) || p.name.contains(query, true)
                    val categoryMatch = category == "Todos" || p.category == category
                    val favKey = "${tone.internalPath}|${p.bank}|${p.program}"
                    textMatch && categoryMatch && (!favoritesOnly || favKey in favorites.value)
                }
                val fileMatch = query.isBlank() || tone.displayName.contains(query, true) || tone.internalPath.contains(query, true)
                val visible = if (tone.format.equals("SF2", true)) matching.isNotEmpty() || (fileMatch && presets.isEmpty()) else fileMatch && category == "Todos" && !favoritesOnly
                if (visible) {
                    val isExpanded = expanded[tone.internalPath] == true || query.isNotBlank()
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF252D38))
                        .border(1.dp, OledPalette.BorderSubtle, RoundedCornerShape(10.dp))) {
                        Row(Modifier.fillMaxWidth().clickable { expanded[tone.internalPath] = !isExpanded }.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tone.displayName, color = OledPalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${tone.format} • ${if (tone.format.equals("SF2", true)) "${presets.size} timbres" else "arquivo de áudio"} • ${tone.folderPath}",
                                    color = OledPalette.TextSecondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(if (isExpanded) "⌃" else "⌄", color = OledPalette.AccentCyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                        if (isExpanded) {
                            if (tone.format.equals("SF2", true) && presets.isNotEmpty()) {
                                matching.forEach { p ->
                                    val favKey = "${tone.internalPath}|${p.bank}|${p.program}"
                                    val selected = activeSlot.soundPath == tone.internalPath && activeSlot.presetBank == p.bank && activeSlot.presetNumber == p.program && activeSlot.presetIndex == p.index
                                    Row(Modifier.fillMaxWidth().background(if (selected) Color(0xFF18333A) else Color(0xFF1B232E))
                                        .clickable { onSelectToneForSlot(slotIndex, tone.copy(presetBank = p.bank, presetNumber = p.program, presetName = p.name, presetIndex = p.index)) }
                                        .padding(start = 14.dp, end = 10.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(p.name, color = if (selected) OledPalette.AccentCyan else OledPalette.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("BANK ${p.bank} • PROGRAM ${p.program} • ÍNDICE ${p.index}", color = OledPalette.TextSecondary, fontSize = 8.sp)
                                        }
                                        Text(if (selected) "EM USO" else "APLICAR", color = if (selected) OledPalette.AccentGreen else OledPalette.AccentCyan, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold)
                                        Spacer(Modifier.width(7.dp))
                                        Text(if (favKey in favorites.value) "★" else "☆", Modifier.clickable {
                                            val next = favorites.value.toMutableSet()
                                            if (!next.add(favKey)) next.remove(favKey)
                                            favorites.value = next
                                            prefs.edit().putStringSet("favorites", next).apply()
                                        }, color = OledPalette.AccentAmber, fontSize = 15.sp)
                                    }
                                }
                            } else {
                                Row(Modifier.fillMaxWidth().clickable { onSelectToneForSlot(slotIndex, tone.copy(presetBank = 0, presetNumber = 0, presetName = "")) }.padding(12.dp)) {
                                    Text("Aplicar arquivo ao módulo", color = OledPalette.AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.tmteclas.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val galleryCategories = listOf("Pianos", "EP", "Pads", "Strings", "Synth", "Órgãos", "Guitarra", "Baixo", "FX", "Favoritos", "Recentes")

private fun galleryPresetKey(item: ImportedToneItem): String =
    "${item.internalPath}#${item.bank}#${item.program}"

private fun autoToneCategory(item: ImportedToneItem): String {
    val name = (item.displayName + " " + item.sourceName).lowercase()
    if ((item.bank == 0 && item.program == 4) || item.bank == 128 || listOf("fx", "effect", "sfx", "noise", "sweep", "whoosh").any(name::contains)) return "FX"
    if (listOf("electric piano", "ep ", "rhodes", "wurli", "clav").any(name::contains) || (item.bank == 0 && item.program in 4..5)) return "EP"
    if (listOf("pad", "ambient", "atmosphere", "warmth", "soft layer").any(name::contains) || (item.bank == 0 && item.program == 6)) return "Pads"
    if (listOf("string", "violin", "cello", "orchestra", "ensemble").any(name::contains) || item.program in 40..51) return "Strings"
    if (listOf("organ", "hammond", "church", "drawbar").any(name::contains) || item.program in 16..23) return "Órgãos"
    if (listOf("guitar", "nylon", "steel", "acoustic", "electric guitar").any(name::contains) || item.program in 24..31) return "Guitarra"
    if (listOf("bass", "finger", "slap", "synth bass").any(name::contains) || item.program in 32..39) return "Baixo"
    if (listOf("synth", "lead", "wave", "analog", "sequence").any(name::contains) || item.program in 80..103) return "Synth"
    if (listOf("piano", "grand", "upright", "concert", "keys").any(name::contains) || item.program in 0..3) return "Pianos"
    return "Synth"
}

private fun galleryGlyph(category: String): String = when (category) {
    "Pianos" -> "🎹"
    "EP" -> "🎹"
    "Pads" -> "〰️"
    "Strings" -> "🎻"
    "Synth" -> "〰️"
    "Órgãos" -> "🎹"
    "Guitarra" -> "🎸"
    "Baixo" -> "🎸"
    "FX" -> "〰️"
    else -> "🎼"
}

@Composable
fun OledToneGallery(
    slot: Int,
    toneLibrary: List<ImportedToneItem>,
    currentTone: LayerUiState?,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    onDismiss: () -> Unit,
    onAssign: (ImportedToneItem) -> Unit
) {
    val context = LocalContext.current
    val metadata = remember(context) { SoundBankLoader.loadGalleryMetadata(context) }
    val favorites = remember(metadata) {
        mutableStateListOf<String>().apply {
            val a = metadata.optJSONArray("favorites") ?: JSONArray()
            for (i in 0 until a.length()) add(a.optString(i))
        }
    }
    val recentIds = remember(metadata) {
        mutableStateListOf<String>().apply {
            val a = metadata.optJSONArray("recent") ?: JSONArray()
            for (i in 0 until a.length()) add(a.optString(i))
        }
    }
    val categoryOverrides = remember(metadata) {
        mutableStateMapOf<String, String>().apply {
            val o = metadata.optJSONObject("categories") ?: JSONObject()
            o.keys().forEach { key -> put(key, o.optString(key)) }
        }
    }
    var tab by remember { mutableStateOf("TODOS") }
    var category by remember { mutableStateOf("Todos") }
    var query by remember { mutableStateOf("") }
    val isLandscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val tones = remember(toneLibrary) {
        toneLibrary.filter { it.format.startsWith("SF2", true) || it.format.startsWith("WAV", true) }
            .sortedWith(compareBy<ImportedToneItem> { it.displayName.lowercase() }.thenBy { it.bank }.thenBy { it.program })
    }
    fun categoryOf(item: ImportedToneItem): String =
        categoryOverrides[galleryPresetKey(item)] ?: autoToneCategory(item)
    fun persist() {
        val obj = JSONObject().apply {
            put("favorites", JSONArray(favorites.distinct()))
            put("recent", JSONArray(recentIds.distinct().take(40)))
            put("categories", JSONObject().apply { categoryOverrides.forEach { (k, v) -> put(k, v) } })
        }
        runCatching { SoundBankLoader.saveGalleryMetadata(context, obj) }
    }
    val visible = remember(tones, tab, category, query, favorites.toList(), recentIds.toList(), categoryOverrides.toMap()) {
        val q = query.trim().lowercase()
        val ordered = when (category) {
            "Favoritos" -> tones.filter { galleryPresetKey(it) in favorites }
            "Recentes" -> recentIds.mapNotNull { id -> tones.firstOrNull { galleryPresetKey(it) == id } }
            "Todos" -> tones
            else -> tones.filter { categoryOf(it) == category }
        }
        ordered.filter { item ->
            (q.isBlank() || listOf(item.displayName, item.sourceName, item.folderPath, item.format, item.bank.toString(), item.program.toString()).any { it.lowercase().contains(q) }) &&
                (tab != "CATEGORIAS" || category != "Todos" || categoryOf(item).isNotBlank())
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Card(
            modifier = Modifier.fillMaxSize().padding(3.dp).border(1.dp, Color(0xFF235568), RoundedCornerShape(12.dp)),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF050B12))
        ) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 7.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("GALERIA DE TIMBRES", color = Color(0xFF67E8F9), fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, modifier = Modifier.weight(1.1f))
                    listOf("TODOS", "CATEGORIAS").forEach { label ->
                        val active = tab == label
                        Box(Modifier.clip(RoundedCornerShape(5.dp)).background(if (active) Color(0xFF16485A) else Color(0xFF111D29))
                            .border(1.dp, if (active) Color(0xFF22D3EE) else Color(0xFF263746), RoundedCornerShape(5.dp))
                            .clickable { tab = label; if (label == "TODOS") category = "Todos" }
                            .padding(horizontal = 6.dp, vertical = 6.dp)) {
                            Text(label, color = if (active) Color.White else Color(0xFF9FB2C1), fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                    }
                    Box(Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFF15546A)).clickable(onClick = onImportSingleFile).padding(horizontal = 7.dp, vertical = 6.dp)) {
                        Text("+SF2/WAV", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                    Box(Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFF3B2862)).clickable(onClick = onImportFolder).padding(horizontal = 7.dp, vertical = 6.dp)) {
                        Text("+PASTA", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                    Row(Modifier.weight(1.15f).clip(RoundedCornerShape(5.dp)).background(Color(0xFF101A25)).padding(horizontal = 5.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("⌕", color = Color(0xFF67E8F9), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(3.dp))
                        BasicTextField(value = query, onValueChange = { query = it }, singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 8.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(Color(0xFF67E8F9)),
                            decorationBox = { inner -> Box { if (query.isBlank()) Text("BUSCAR", color = Color(0xFF64798A), fontSize = 8.sp); inner() } },
                            modifier = Modifier.weight(1f))
                        if (query.isNotBlank()) Text("×", Modifier.clickable { query = "" }, color = Color(0xFF9FB2C1), fontSize = 13.sp)
                    }
                    Box(Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFF263442)).clickable(onClick = onDismiss).padding(horizontal = 7.dp, vertical = 6.dp)) {
                        Text("FECHAR", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (listOf("Todos") + galleryCategories).forEach { label ->
                        val active = category == label
                        Box(Modifier.clip(CircleShape).background(if (active) Color(0xFF0E596D) else Color(0xFF111D29))
                            .border(1.dp, if (active) Color(0xFF35CDE8) else Color(0xFF263746), CircleShape)
                            .clickable { category = label; tab = if (label == "Todos") "TODOS" else "CATEGORIAS" }
                            .padding(horizontal = 9.dp, vertical = 5.dp)) {
                            Text(label, color = if (active) Color.White else Color(0xFF9FB2C1), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (isLandscape) 142.dp else 116.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(visible, key = { it.id }) { item ->
                        val key = galleryPresetKey(item)
                        val cat = categoryOf(item)
                        val isFavorite = key in favorites
                        val active = currentTone?.soundPath == item.internalPath &&
                            currentTone.presetBank == item.bank && currentTone.presetProgram == item.program
                        val supported = item.format.startsWith("SF2", true) && item.bank >= 0 && item.program >= 0
                        Column(
                            Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(9.dp))
                                .background(if (active) Color(0xFF102B35) else Color(0xFF0B141E))
                                .border(if (active) 1.5.dp else 1.dp, if (active) Color(0xFF22D3EE) else Color(0xFF263E4D), RoundedCornerShape(9.dp))
                                .clickable(enabled = supported && !active) {
                                    onAssign(item)
                                    recentIds.remove(key)
                                    recentIds.add(0, key)
                                    while (recentIds.size > 40) recentIds.removeAt(recentIds.lastIndex)
                                    persist()
                                }
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (item.format.startsWith("WAV", true)) "WAV" else "SF2", color = Color(0xFF67E8F9), fontSize = 7.sp, fontWeight = FontWeight.Black)
                                Spacer(Modifier.weight(1f))
                                Text(if (isFavorite) "★" else "☆", Modifier.clickable {
                                    if (isFavorite) favorites.remove(key) else favorites.add(key)
                                    persist()
                                }, color = if (isFavorite) Color(0xFFFBBF24) else Color(0xFF8395A4), fontSize = 14.sp)
                            }
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                Text(galleryGlyph(cat), fontSize = 24.sp)
                            }
                            Text(item.displayName, color = Color(0xFFF1F8FC), fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 10.sp)
                            Text("BANK ${item.bank} • PRESET ${item.program}", color = Color(0xFF7DD3E8), fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(
                                cat.uppercase(),
                                Modifier.clickable {
                                    val categories = galleryCategories.take(9)
                                    val next = (categories.indexOf(cat).coerceAtLeast(-1) + 1) % categories.size
                                    categoryOverrides[key] = categories[next]
                                    persist()
                                },
                                color = Color(0xFFB9A2F4), fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1
                            )
                            Text(item.sourceName.ifBlank { File(item.internalPath).name }, color = Color(0xFF8395A4), fontSize = 6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp))
                                .background(if (active) Color(0xFF14523C) else if (supported) Color(0xFF12465B) else Color(0xFF3B2A20))
                                .clickable(enabled = supported && !active) {
                                    onAssign(item)
                                    recentIds.remove(key)
                                    recentIds.add(0, key)
                                    while (recentIds.size > 40) recentIds.removeAt(recentIds.lastIndex)
                                    persist()
                                }.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                Text(when { active -> "ATIVO • CANAL ${slot + 1}"; supported -> "ATRIBUIR"; else -> "WAV • NÃO SUPORTADO" },
                                    color = if (active) Color(0xFF86EFAC) else Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

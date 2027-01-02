package com.tmteclas.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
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
    // A classificação é por preset: não usa o nome do arquivo SF2, que pode
    // conter centenas de programas de famílias completamente diferentes.
    val name = item.displayName.lowercase()
    val bank = item.bank
    val program = item.program
    return when {
        listOf("electric piano", "rhodes", "wurlitzer", "wurli", "clavinet", "dx piano", "fm piano", "ep1", "ep2", "ep ", "dx7", "fm electric").any(name::contains) -> "EP"
        listOf("pad", "shimmer", "reverse", "ambient", "atmosphere", "warm layer", "soft layer", "soundscape").any(name::contains) -> "Pads"
        listOf("violin", "viola", "cello", "contrabass", "string", "orchestra", "ensemble", "bowed").any(name::contains) -> "Strings"
        listOf("hammond", "drawbar", "tonewheel", "church organ", "pipe organ", "organ").any(name::contains) -> "Órgãos"
        listOf("guitar", "violao", "violão", "nylon", "steel string", "acoustic guitar", "electric guitar").any(name::contains) -> "Guitarra"
        listOf("bass", "finger bass", "slap bass", "synth bass", "upright bass").any(name::contains) -> "Baixo"
        listOf("fx", "effect", "sfx", "noise", "sweep", "whoosh", "impact", "bell", "chime", "reverse cymbal").any(name::contains) -> "FX"
        listOf("synth", "lead", "analog", "sequence", "arp", "wave", "supersaw").any(name::contains) -> "Synth"
        listOf("piano", "grand", "upright", "concert", "acoustic", "felt piano").any(name::contains) -> "Pianos"
        bank == 128 -> "FX"
        bank == 0 && program in 0..3 -> "Pianos"
        bank == 0 && program in 4..7 -> "EP"
        bank == 0 && program in 16..23 -> "Órgãos"
        bank == 0 && program in 24..31 -> "Guitarra"
        bank == 0 && program in 32..39 -> "Baixo"
        bank == 0 && program in 40..51 -> "Strings"
        bank == 0 && program in 88..95 -> "Pads"
        bank == 0 && program in 80..87 -> "Synth"
        bank == 0 && program in 96..103 -> "FX"
        else -> "Synth"
    }
}

private fun galleryGlyph(category: String, presetName: String): String {
    val name = presetName.lowercase()
    return when (category) {
        "Pianos" -> if (name.contains("upright") || name.contains("vertical")) "🎹" else "🎹"
        "EP" -> "🎛️"
        "Pads" -> "🌫️"
        "Strings" -> "🎻"
        "Órgãos" -> "🎹"
        "Guitarra" -> "🎸"
        "Baixo" -> "🎸"
        "FX" -> if (name.contains("bell") || name.contains("chime")) "🔔" else "✨"
        "Synth" -> if (name.contains("bell") || name.contains("mallet")) "🔔" else "〰️"
        else -> "🎼"
    }
}
private data class OfficialLibraryEntry(
    val key: String,
    val item: ImportedToneItem,
    val folder: Boolean = false,
    val back: Boolean = false,
    val count: Int = 0,
    val sectionTitle: String? = null
)

@Composable
fun OledToneGallery(
    slot: Int,
    toneLibrary: List<ImportedToneItem>,
    currentTone: LayerUiState?,
    onImportSingleFile: () -> Unit,
    onImportFolder: () -> Unit,
    onDismiss: () -> Unit,
    onAssign: (ImportedToneItem) -> Unit,
    preferredTonePath: String? = currentTone?.soundPath,
    preferredToneBank: Int = currentTone?.presetBank ?: -1,
    preferredToneProgram: Int = currentTone?.presetProgram ?: -1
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
    val displayNames = remember(metadata) {
        mutableStateMapOf<String, String>().apply {
            val o = metadata.optJSONObject("names") ?: JSONObject()
            o.keys().forEach { key -> put(key, o.optString(key)) }
        }
    }
    val hiddenEntries = remember(metadata) {
        mutableStateListOf<String>().apply {
            val a = metadata.optJSONArray("hidden") ?: JSONArray()
            for (i in 0 until a.length()) add(a.optString(i))
        }
    }
    var optionsKey by remember { mutableStateOf<String?>(null) }
    var renameKey by remember { mutableStateOf<String?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Todos") }
    var query by remember { mutableStateOf("") }
    val initialSoundFontPath = remember(toneLibrary, preferredTonePath) {
        preferredTonePath?.takeIf { path -> toneLibrary.any { it.internalPath == path && it.format.startsWith("SF2", true) } }
    }
    var expandedSoundFontPath by remember(toneLibrary, preferredTonePath) { mutableStateOf(initialSoundFontPath) }
        val tones = remember(toneLibrary) {
        toneLibrary.filter { it.format.startsWith("SF2", true) || it.format.startsWith("WAV", true) }
            .sortedWith(compareBy<ImportedToneItem> { it.displayName.lowercase() }.thenBy { it.sourceName.lowercase() }.thenBy { it.bank }.thenBy { it.program })
    }
    val soundFontGroups = remember(tones) { tones.filter { it.format.startsWith("SF2", true) }.groupBy { it.internalPath } }
    fun categoryOf(item: ImportedToneItem): String =
        categoryOverrides[galleryPresetKey(item)] ?: autoToneCategory(item)
    fun persist() {
        val obj = JSONObject().apply {
            put("favorites", JSONArray(favorites.distinct()))
            put("recent", JSONArray(recentIds.distinct().take(40)))
            put("categories", JSONObject().apply { categoryOverrides.forEach { (k, v) -> put(k, v) } })
            put("names", JSONObject().apply { displayNames.forEach { (k, v) -> put(k, v) } })
            put("hidden", JSONArray(hiddenEntries.distinct()))
        }
        runCatching { SoundBankLoader.saveGalleryMetadata(context, obj) }
    }
    fun assign(item: ImportedToneItem) {
        if (!item.format.startsWith("SF2", true) || item.bank < 0 || item.program < 0) return
        onAssign(item)
        val key = galleryPresetKey(item)
        recentIds.remove(key)
        recentIds.add(0, key)
        while (recentIds.size > 40) recentIds.removeAt(recentIds.lastIndex)
        persist()
    }

    val filteredTones = remember(tones, category, query, favorites.toList(), recentIds.toList(), categoryOverrides.toMap(), displayNames.toMap(), hiddenEntries.toList()) {
        val q = query.trim().lowercase()
        val visibleTones = tones.filter { galleryPresetKey(it) !in hiddenEntries }
        val ordered = when (category) {
            "Favoritos" -> visibleTones.filter { galleryPresetKey(it) in favorites }
            "Recentes" -> recentIds.mapNotNull { id -> visibleTones.firstOrNull { galleryPresetKey(it) == id } }
            "Todos" -> visibleTones
            else -> visibleTones.filter { categoryOf(it) == category }
        }
        ordered.filter { item ->
            q.isBlank() || listOf(item.displayName, displayNames[galleryPresetKey(item)].orEmpty(), item.sourceName, item.folderPath, item.format, item.bank.toString(), item.program.toString())
                .any { it.lowercase().contains(q) }
        }
    }
    val baseEntries = remember(filteredTones, expandedSoundFontPath, soundFontGroups, tones) {
        if (expandedSoundFontPath != null) {
            val selectedGroup = filteredTones.filter { it.internalPath == expandedSoundFontPath && it.format.startsWith("SF2", true) }
            val allGroup = soundFontGroups[expandedSoundFontPath].orEmpty()
            val folderItem = allGroup.firstOrNull() ?: tones.firstOrNull { it.internalPath == expandedSoundFontPath }
            buildList {
                selectedGroup.forEach { add(OfficialLibraryEntry(galleryPresetKey(it), it)) }
            }
        } else {
            val sf2 = filteredTones.filter { it.format.startsWith("SF2", true) }
            val wav = filteredTones.filter { it.format.startsWith("WAV", true) }
            val groups = sf2.groupBy { it.internalPath }
            buildList {
                groups.forEach { (path, group) ->
                    val first = group.first()
                    if (group.size > 1) add(OfficialLibraryEntry("folder:$path", first, folder = true, count = soundFontGroups[path]?.size ?: group.size))
                    else add(OfficialLibraryEntry(galleryPresetKey(first), first))
                }
                wav.forEach { add(OfficialLibraryEntry(galleryPresetKey(it), it)) }
            }.sortedWith(compareByDescending<OfficialLibraryEntry> { it.folder }.thenBy { it.item.displayName.lowercase() })
        }
    }

    val entries = remember(baseEntries) {
        buildList {
            val folders = baseEntries.filter { it.folder }
            val presets = baseEntries.filterNot { it.folder }
            if (folders.isNotEmpty()) {
                add(OfficialLibraryEntry("section:folders", folders.first().item, sectionTitle = "PASTAS / PACOTES SF2"))
                addAll(folders)
            }
            if (presets.isNotEmpty()) {
                addAll(presets)
            }
        }
    }

    val preferredEntryIndex = remember(entries, preferredTonePath, preferredToneBank, preferredToneProgram) {
        if (preferredTonePath.isNullOrBlank()) 0 else {
            val exact = entries.indexOfFirst { entry ->
                !entry.folder && !entry.back && entry.item.internalPath == preferredTonePath &&
                    (preferredToneBank < 0 || entry.item.bank == preferredToneBank) &&
                    (preferredToneProgram < 0 || entry.item.program == preferredToneProgram)
            }
            if (exact >= 0) exact else entries.indexOfFirst { it.item.internalPath == preferredTonePath }.coerceAtLeast(0)
        }
    }
    val galleryGridState = rememberLazyGridState(initialFirstVisibleItemIndex = preferredEntryIndex.coerceAtLeast(0))

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        // Camada externa cobre a janela inteira, inclusive as laterais em landscape.
        // A safe area é aplicada somente ao conteúdo; o fundo OLED nunca é recortado
        // pelos insets horizontais do displayCutout ou pelas barras do sistema.
        Box(
            Modifier.fillMaxSize()
                .background(Color(0xFF03070C))
        ) {
            Box(
                Modifier.fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .background(Color(0xFF03070C))
            ) {
                Card(
            modifier = Modifier.fillMaxSize()
                .padding(6.dp)
                .clip(RoundedCornerShape(20.dp))
                .shadow(28.dp, RoundedCornerShape(18.dp))
                .border(1.5.dp, Brush.linearGradient(listOf(Color(0xFF43E8FF), Color(0xFF176B8C), Color(0xFF8B5CF6), Color(0xFF43E8FF))), RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF03070C))
        ) {
            Column(
                Modifier.fillMaxSize()
                    .background(Color(0xFF03070C))
                    .clipToBounds()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF142B3B), Color(0xFF07111B), Color(0xFF15152A))))
                        .border(1.dp, Color(0xFF2D6478), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier.size(34.dp).clip(RoundedCornerShape(9.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF183849), Color(0xFF0B1722))))
                            .clickable { if (expandedSoundFontPath != null) expandedSoundFontPath = null else onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (expandedSoundFontPath != null) "‹" else "⌂", color = Color(0xFF67E8F9), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("GALERIA OLED", color = Color(0xFF67E8F9), fontSize = 12.sp, fontWeight = FontWeight.Black, maxLines = 1)
                            Text("• TIMBRES / PRESETS", color = Color(0xFF8298A8), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(8.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF263647), Color(0xFF101923))))
                            .border(1.dp, Color(0xFF36556A), RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .widthIn(min = 64.dp)
                            .heightIn(min = 38.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("FECHAR", color = Color(0xFFE7F4FA), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        Modifier.clip(RoundedCornerShape(7.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF176B82), Color(0xFF0B3546))))
                            .border(1.dp, Color(0xFF35CDE8), RoundedCornerShape(7.dp))
                            .clickable(onClick = onImportSingleFile)
                            .padding(horizontal = 11.dp, vertical = 8.dp)
                    ) { Text("+ SF2", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1) }
                    Box(
                        Modifier.clip(RoundedCornerShape(7.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF60409A), Color(0xFF291B48))))
                            .border(1.dp, Color(0xFF9B78D1), RoundedCornerShape(7.dp))
                            .clickable(onClick = onImportFolder)
                            .padding(horizontal = 9.dp, vertical = 7.dp)
                    ) { Text("+ PASTA", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1) }
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(7.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF152536), Color(0xFF08111A))))
                            .border(1.dp, Color(0xFF315266), RoundedCornerShape(7.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("⌕", color = Color(0xFF67E8F9), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(5.dp))
                        BasicTextField(
                            value = query, onValueChange = { query = it }, singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 10.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(Color(0xFF67E8F9)),
                            decorationBox = { inner -> Box { if (query.isBlank()) Text("Buscar timbre...", color = Color(0xFF64798A), fontSize = 9.sp); inner() } },
                            modifier = Modifier.weight(1f)
                        )
                        if (query.isNotBlank()) Text("×", Modifier.clickable { query = "" }, color = Color(0xFF9FB2C1), fontSize = 15.sp)
                    }
                }
                Row(Modifier.fillMaxWidth().clipToBounds().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    (listOf("Todos") + galleryCategories).forEach { label ->
                        val active = category == label
                        Box(Modifier.clip(CircleShape).background(if (active) Brush.linearGradient(listOf(Color(0xFF1C8BA2), Color(0xFF0B3C4B))) else Brush.linearGradient(listOf(Color(0xFF1A2938), Color(0xFF0B141E))))
                            .border(1.dp, if (active) Color(0xFF35CDE8) else Color(0xFF30475A), CircleShape)
                            .clickable { category = label }
                            .padding(horizontal = 8.dp, vertical = 5.dp)) {
                            Text(label, color = if (active) Color.White else Color(0xFF9FB2C1), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    val columnCount = ((maxWidth + 6.dp) / (108.dp + 6.dp)).toInt().coerceIn(2, 4)
                    // Cartões um pouco mais altos para nomes longos e leitura rápida no palco.
                    val cardHeight = if (maxHeight < 420.dp) 104.dp else 122.dp
                    LazyVerticalGrid(
                        state = galleryGridState,
                        columns = GridCells.Fixed(columnCount),
                        modifier = Modifier.fillMaxSize().clipToBounds(),
                        contentPadding = PaddingValues(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                    items(entries, key = { it.key }, span = { entry -> if (entry.sectionTitle != null) GridItemSpan(maxLineSpan) else GridItemSpan(1) }) { entry ->
                        val item = entry.item
                        val key = galleryPresetKey(item)
                        val cat = categoryOf(item)
                        val isFavorite = key in favorites
                        val active = !entry.folder && !entry.back && currentTone?.soundPath == item.internalPath &&
                            currentTone.presetBank == item.bank && currentTone.presetProgram == item.program
                        val supported = item.format.startsWith("SF2", true) && item.bank >= 0 && item.program >= 0
                        if (entry.sectionTitle != null) {
                            Box(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 1.dp), contentAlignment = Alignment.CenterStart) {
                                Text(entry.sectionTitle, color = Color(0xFF67E8F9), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                            }
                        } else Column(
                            Modifier.fillMaxWidth().height(cardHeight)
                                .shadow(if (active) 13.dp else 6.dp, RoundedCornerShape(11.dp))
                                .clip(RoundedCornerShape(11.dp))
                                .background(Brush.linearGradient(
                                    if (active) listOf(Color(0xFF174657), Color(0xFF0A1C28), Color(0xFF102B35))
                                    else if (entry.folder || entry.back) listOf(Color(0xFF2B2444), Color(0xFF111827))
                                    else listOf(Color(0xFF172635), Color(0xFF080F18), Color(0xFF101923))
                                ))
                                .border(if (active) 1.6.dp else 1.dp,
                                    if (active) Color(0xFF42E8FF) else if (entry.folder || entry.back) Color(0xFF9B78D1) else Color(0xFF30495A),
                                    RoundedCornerShape(11.dp))
                                .pointerInput(entry.key, active) {
                                    detectTapGestures(
                                        onTap = {
                                            when {
                                                entry.folder -> expandedSoundFontPath = item.internalPath
                                                supported && !active -> assign(item)
                                            }
                                        },
                                        onDoubleTap = {
                                            if (entry.folder) {
                                                expandedSoundFontPath = item.internalPath
                                            } else {
                                                if (supported) assign(item)
                                                onDismiss()
                                            }
                                        },
                                        onLongPress = { if (!entry.folder) optionsKey = entry.key }
                                    )
                                }
                                .padding(horizontal = 7.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (entry.folder) "PASTA SF2" else if (item.format.startsWith("WAV", true)) "WAV" else "SF2",
                                    color = if (entry.folder) Color(0xFFD8B4FE) else Color(0xFF67E8F9), fontSize = 7.sp, fontWeight = FontWeight.Black, maxLines = 1)
                                Spacer(Modifier.weight(1f))
                                if (!entry.folder) Text(if (isFavorite) "★" else "☆", Modifier.clickable {
                                    if (isFavorite) favorites.remove(key) else favorites.add(key)
                                    persist()
                                }, color = if (isFavorite) Color(0xFFFBBF24) else Color(0xFF8395A4), fontSize = 12.sp)
                            }
                            DropdownMenu(expanded = optionsKey == entry.key, onDismissRequest = { optionsKey = null }) {
                                DropdownMenuItem(text = { Text(if (isFavorite) "Remover favorito" else "Favoritar") }, onClick = {
                                    if (isFavorite) favorites.remove(key) else favorites.add(key)
                                    persist(); optionsKey = null
                                })
                                DropdownMenuItem(text = { Text("Renomear") }, onClick = {
                                    renameKey = key
                                    renameValue = displayNames[key] ?: item.displayName
                                    optionsKey = null
                                })
                                galleryCategories.filter { it !in listOf("Favoritos", "Recentes") }.forEach { target ->
                                    DropdownMenuItem(text = { Text("Mover para $target") }, onClick = {
                                        categoryOverrides[key] = target
                                        persist(); optionsKey = null
                                    })
                                }
                                DropdownMenuItem(text = { Text("Remover da biblioteca") }, onClick = {
                                    if (key !in hiddenEntries) hiddenEntries.add(key)
                                    persist(); optionsKey = null
                                })
                            }
                            Box(Modifier.fillMaxWidth().height(30.dp), contentAlignment = Alignment.Center) {
                                if (entry.folder) Icon(Icons.Default.FolderOpen, contentDescription = "Pasta de timbres", tint = Color(0xFFD8B4FE), modifier = Modifier.size(26.dp))
                                else Text(if (entry.back) "↩" else galleryGlyph(cat, item.displayName), fontSize = 25.sp)
                            }
                            Text(
                                if (entry.folder) item.sourceName.ifBlank { item.displayName } else displayNames[key] ?: item.displayName,
                                color = Color(0xFFF1F8FC), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                                maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 11.sp, textAlign = TextAlign.Center
                            )
                            Text(
                                when {
                                    entry.folder -> "${entry.count} PRESETS • ABRIR"
                                    item.format.startsWith("WAV", true) -> "WAV • ARQUIVO"
                                    else -> "BANK ${item.bank} • PRESET ${item.program}"
                                },
                                color = if (active) Color(0xFF4ADE80) else Color(0xFF82A6B2),
                                fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
                                overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                            )

                
                        }
                    }
                    }
                }
            }
            }
        }
        }
    }
    if (renameKey != null) {
        AlertDialog(
            onDismissRequest = { renameKey = null },
            title = { Text("Renomear timbre") },
            text = {
                BasicTextField(
                    value = renameValue,
                    onValueChange = { renameValue = it },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(Color(0xFF67E8F9)),
                    modifier = Modifier.fillMaxWidth().background(Color(0xFF101A25), RoundedCornerShape(6.dp)).padding(10.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    renameKey?.let { key -> displayNames[key] = renameValue.trim().ifBlank { displayNames[key] ?: "Timbre" } }
                    persist(); renameKey = null
                }) { Text("SALVAR") }
            },
            dismissButton = { TextButton(onClick = { renameKey = null }) { Text("CANCELAR") } },
            containerColor = Color(0xFF0B141E),
            titleContentColor = Color(0xFF67E8F9),
            textContentColor = Color.White
        )
    }
}

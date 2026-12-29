package com.tmteclas.app

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.security.MessageDigest

data class ImportedToneItem(
    val id: String,
    val displayName: String,
    val folderPath: String,
    val internalPath: String,
    val format: String,
    val status: String = "OK",
    val sizeBytes: Long = 0L,
    val bank: Int = -1,
    val program: Int = -1,
    val sourceName: String = "",
    val contentSha256: String = "",
    val cachedPresets: List<String> = emptyList(),
    val presetsCached: Boolean = false
)

data class ImportProgressState(
    val isImporting: Boolean = false,
    val totalFound: Int = 0,
    val processedCount: Int = 0,
    val currentLabel: String = "",
    val statusSummary: String = "Pronto (Offline)"
)

data class MidiMappingRule(
    val id: String,
    val controlType: String, // "CC" ou "NOTE"
    val controlNumber: Int,
    val channel: Int,
    val targetAction: String, // "SLOT_VOL", "SLOT_TOGGLE", "SLOT_SEMITONE", "MASTER_VOL", "SUSTAIN", "PANIC", "TRIGGER_NOTE"
    val slotIndex: Int = 0
)

object SoundBankLoader {
    private const val ROOT_DIR_NAME = "tmteclas_library"
    private const val INDEX_FILE_NAME = "soundfont_library.json"
    private const val LEGACY_INDEX_FILE_NAME = "library_index.json"
    private const val MIDI_FILE_NAME = "midi_mappings.json"

    fun getLibraryRoot(context: Context): File {
        return File(context.filesDir, ROOT_DIR_NAME).apply { mkdirs() }
    }

    fun isSupportedToneFile(name: String): Boolean {
        val lower = name.lowercase(Locale.ROOT)
        return lower.endsWith(".sf2") || lower.endsWith(".wav")
    }

    // Remove somente o registro sintético legado; arquivos reais importados permanecem intactos.
    private fun isLegacyInternalBaseEntry(obj: JSONObject): Boolean {
        val id = obj.optString("id", "").trim().lowercase(Locale.ROOT)
        val name = obj.optString("displayName", "").trim().lowercase(Locale.ROOT)
        val source = obj.optString("sourceName", "").trim().lowercase(Locale.ROOT)
        val folder = obj.optString("folderPath", "").trim().lowercase(Locale.ROOT)
        val path = obj.optString("internalPath", "").trim()
        val format = obj.optString("format", "").trim().uppercase(Locale.ROOT)
        return id == "internal:sinus-base" ||
            ((name == "sinus / base" || name == "sinus / base (interno)" ||
                source == "sinus / base" || source == "sinus / base (interno)") &&
                (path.isBlank() || format == "INT" || folder == "internos"))
    }

    fun sanitizeSegment(raw: String): String {
        val cleaned = raw.replace(Regex("[\\/:*?\"<>|]"), "_").trim()
        return if (cleaned.isEmpty()) "Geral" else cleaned
    }

    private fun uniqueDestination(directory: File, requestedName: String): File {
        val requested = File(requestedName)
        val extension = requested.extension
        val baseName = requested.nameWithoutExtension
        var candidate = File(directory, requestedName)
        var suffix = 2
        while (candidate.exists()) {
            val nextName = if (extension.isBlank()) {
                "$baseName ($suffix)"
            } else {
                "$baseName ($suffix).$extension"
            }
            candidate = File(directory, nextName)
            suffix++
        }
        return candidate
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(128 * 1024)
            while (true) { val count = input.read(buffer); if (count < 0) break; if (count > 0) digest.update(buffer, 0, count) }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun loadSavedToneFiles(context: Context): List<ImportedToneItem> {
        val primaryIndex = File(context.filesDir, INDEX_FILE_NAME)
        val legacyIndex = File(getLibraryRoot(context), LEGACY_INDEX_FILE_NAME)
        val indexFile = if (primaryIndex.exists()) primaryIndex else legacyIndex
        val result = mutableListOf<ImportedToneItem>()
        var removedLegacyEntry = false
        if (indexFile.exists()) {
            try {
                val arr = JSONArray(indexFile.readText(Charsets.UTF_8))
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optString("id", "") == "__gallery_metadata__") continue
                    if (isLegacyInternalBaseEntry(obj)) {
                        removedLegacyEntry = true
                        continue
                    }
                    val path = obj.optString("internalPath", "")
                    val file = File(path)
                    if (file.exists() && file.length() > 0L && isSupportedToneFile(file.name)) {
                        result.add(
                            ImportedToneItem(
                                id = obj.optString("id", path),
                                displayName = obj.optString("displayName", file.name),
                                folderPath = obj.optString("folderPath", "Raiz"),
                                internalPath = path,
                                format = obj.optString("format", file.extension.uppercase(Locale.ROOT)),
                                status = "OK",
                                sizeBytes = file.length(),
                                contentSha256 = obj.optString("contentSha256", ""),
                                cachedPresets = obj.optJSONArray("cachedPresets")?.let { a -> (0 until a.length()).mapNotNull { n -> a.optString(n).takeIf { it.isNotBlank() } } } ?: emptyList(),
                                presetsCached = obj.optBoolean("presetsCached", false)
                            )
                        )
                    }
                }
            } catch (_: Exception) {
            }
        }
        // Reconcilia somente na migração/primeira execução; a leitura normal usa o cache.
        val root = getLibraryRoot(context)
        val needsReconcile = !primaryIndex.exists()
        val scanRoots = if (needsReconcile) listOf(root) else emptyList()
        val knownPaths = result.map { runCatching { File(it.internalPath).canonicalPath }.getOrDefault(it.internalPath) }.toMutableSet()
        scanRoots.forEach { scanRoot ->
            scanRoot.walkTopDown().filter { it.isFile && isSupportedToneFile(it.name) && it.length() > 0L }.forEach { file ->
                val canonical = runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)
                if (knownPaths.add(canonical)) {
                    val relParent = runCatching { file.parentFile?.relativeTo(root)?.path }.getOrNull()
                        ?.takeIf { it.isNotBlank() } ?: "Importados/Recuperados"
                    result.add(
                        ImportedToneItem(
                            id = file.absolutePath,
                            displayName = file.nameWithoutExtension,
                            folderPath = relParent,
                            internalPath = file.absolutePath,
                            format = file.extension.uppercase(Locale.ROOT),
                            status = "OK",
                            sizeBytes = file.length()
                        )
                    )
                }
            }
        }
        if (needsReconcile || removedLegacyEntry) runCatching { saveTonesIndex(context, result) }
        return result.sortedBy { "${it.folderPath}/${it.displayName}".lowercase(Locale.ROOT) }
    }

    suspend fun loadSavedTones(context: Context): List<ImportedToneItem> = withContext(Dispatchers.IO) {
        val sources = loadSavedToneFiles(context).toMutableList()
        var changed = false
        val expanded = sources.flatMapIndexed { index, source ->
            if (!source.internalPath.endsWith(".sf2", ignoreCase = true)) listOf(source)
            else {
                val presets = if (source.presetsCached || source.cachedPresets.isNotEmpty()) source.cachedPresets else {
                    runCatching { AudioBridge.nativeListSoundFontPresets(source.internalPath).toList() }.getOrDefault(emptyList()).also {
                        sources[index] = source.copy(cachedPresets = it, presetsCached = true)
                        changed = true
                    }
                }
                presets.mapNotNull { entry ->
                    val fields = entry.split('\t', limit = 3)
                    if (fields.size < 3) return@mapNotNull null
                    val bank = fields[0].toIntOrNull() ?: return@mapNotNull null
                    val program = fields[1].toIntOrNull() ?: return@mapNotNull null
                    ImportedToneItem(
                        id = "${source.id}#bank:${bank}:program:${program}",
                        displayName = fields[2].trim().ifBlank { "Preset ${program + 1}" },
                        folderPath = source.folderPath, internalPath = source.internalPath,
                        format = "SF2 • B${bank} P${program}", status = source.status,
                        sizeBytes = source.sizeBytes, bank = bank, program = program,
                        sourceName = source.displayName, contentSha256 = source.contentSha256,
                        cachedPresets = presets
                    )
                }
            }
        }
        if (changed) saveTonesIndex(context, sources)
        expanded.sortedBy { "${it.displayName}/${it.sourceName}".lowercase(Locale.ROOT) }
    }

    fun saveTonesIndex(context: Context, items: List<ImportedToneItem>) {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("displayName", item.displayName)
                    put("folderPath", item.folderPath)
                    put("internalPath", item.internalPath)
                    put("format", item.format)
                    put("status", item.status)
                    put("sizeBytes", item.sizeBytes)
                    put("bank", item.bank)
                    put("program", item.program)
                    put("sourceName", item.sourceName)
                    put("contentSha256", item.contentSha256)
                    put("cachedPresets", JSONArray(item.cachedPresets))
                    put("presetsCached", item.presetsCached || item.cachedPresets.isNotEmpty())
                }
            )
        }
        // Preserva os metadados da galeria sem misturá-los aos arquivos SF2/WAV.
        runCatching {
            val existing = File(context.filesDir, INDEX_FILE_NAME)
            if (existing.exists()) {
                val oldArray = JSONArray(existing.readText(Charsets.UTF_8))
                for (i in 0 until oldArray.length()) {
                    val entry = oldArray.optJSONObject(i) ?: continue
                    if (entry.optString("id", "") == "__gallery_metadata__") {
                        arr.put(entry)
                        break
                    }
                }
            }
        }
        val destination = File(context.filesDir, INDEX_FILE_NAME)
        val atomic = AtomicFile(destination)
        var stream: java.io.FileOutputStream? = null
        try {
            stream = atomic.startWrite()
            stream.write(arr.toString(2).toByteArray(Charsets.UTF_8))
            stream.fd.sync()
            atomic.finishWrite(stream)
        } catch (error: Exception) {
            if (stream != null) atomic.failWrite(stream)
            throw error
        }
    }


    /** Metadados por preset (categoria manual, favoritos e recentes), sem duplicar arquivos de áudio. */
    fun loadGalleryMetadata(context: Context): JSONObject {
        val file = File(context.filesDir, INDEX_FILE_NAME)
        if (!file.exists()) return JSONObject()
        return runCatching {
            val array = JSONArray(file.readText(Charsets.UTF_8))
            (0 until array.length()).asSequence()
                .mapNotNull { array.optJSONObject(it) }
                .firstOrNull { it.optString("id", "") == "__gallery_metadata__" }
                ?: JSONObject()
        }.getOrDefault(JSONObject())
    }

    fun saveGalleryMetadata(context: Context, metadata: JSONObject) {
        val file = File(context.filesDir, INDEX_FILE_NAME)
        val entries = JSONArray()
        if (file.exists()) runCatching {
            val old = JSONArray(file.readText(Charsets.UTF_8))
            for (i in 0 until old.length()) {
                val item = old.optJSONObject(i) ?: continue
                if (item.optString("id", "") != "__gallery_metadata__") entries.put(item)
            }
        }
        entries.put(JSONObject(metadata.toString()).apply {
            put("id", "__gallery_metadata__")
            put("recordType", "gallery_metadata")
        })
        val atomic = AtomicFile(file)
        var stream: FileOutputStream? = null
        try {
            stream = atomic.startWrite()
            stream.write(entries.toString(2).toByteArray(Charsets.UTF_8))
            stream.fd.sync()
            atomic.finishWrite(stream)
        } catch (error: Exception) {
            if (stream != null) atomic.failWrite(stream)
            throw error
        }
    }

    suspend fun importSingleFile(
        context: Context,
        uri: Uri,
        onProgress: (ImportProgressState) -> Unit
    ): List<ImportedToneItem> = withContext(Dispatchers.IO) {
        val current = loadSavedToneFiles(context).toMutableList()
        var displayName = "Timbre"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                displayName = cursor.getString(idx) ?: displayName
            }
        }
        if (!isSupportedToneFile(displayName)) {
            throw IllegalArgumentException("Formato não suportado: selecione um arquivo .SF2 ou .WAV.")
        }

        onProgress(
            ImportProgressState(
                isImporting = true,
                totalFound = 1,
                processedCount = 0,
                currentLabel = displayName,
                statusSummary = "Lendo arquivo em segundo plano..."
            )
        )

        val destDir = File(getLibraryRoot(context), "Importados").apply { mkdirs() }
        val safeName = sanitizeSegment(displayName)
        // Nunca sobrescreve outro timbre importado com o mesmo nome.
        val destFile = uniqueDestination(destDir, safeName)

        val sourceStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("O Android não conseguiu abrir o arquivo selecionado.")
        sourceStream.use { input ->
            FileOutputStream(destFile, false).use { output ->
                val buf = ByteArray(65536)
                while (true) {
                    val read = input.read(buf)
                    if (read < 0) break
                    if (read > 0) output.write(buf, 0, read)
                }
                output.flush()
            }
        }
        if (!destFile.exists() || destFile.length() <= 0L) {
            destFile.delete()
            throw IllegalStateException("O arquivo selecionado está vazio ou não pôde ser copiado.")
        }
        if (destFile.extension.equals("sf2", ignoreCase = true)) {
            val presets = runCatching {
                AudioBridge.nativeListSoundFontPresets(destFile.absolutePath).toList()
            }.getOrElse { emptyList() }
            if (presets.isEmpty()) {
                destFile.delete()
                throw IllegalStateException("O SF2 foi copiado, mas o TinySoundFont não encontrou presets válidos. Verifique se o arquivo não está corrompido ou protegido.")
            }
        }

        val digest = sha256(destFile)
        val existingHashes = current.mapNotNull { saved ->
            val file = File(saved.internalPath)
            if (!file.exists() || file.length() <= 0L) null else saved.contentSha256.ifBlank { runCatching { sha256(file) }.getOrDefault("") }.takeIf { it.isNotBlank() }
        }.toSet()
        if (digest in existingHashes) {
            destFile.delete()
            onProgress(ImportProgressState(isImporting = false, totalFound = 1, processedCount = 1, currentLabel = displayName, statusSummary = "Arquivo já existe na biblioteca • nenhuma cópia criada."))
            return@withContext loadSavedTones(context)
        }
        val presets = if (destFile.extension.equals("sf2", true)) AudioBridge.nativeListSoundFontPresets(destFile.absolutePath).toList() else emptyList()
        val item = ImportedToneItem(
            id = destFile.absolutePath, displayName = destFile.nameWithoutExtension,
            folderPath = "Importados", internalPath = destFile.absolutePath,
            format = destFile.extension.uppercase(Locale.ROOT), status = "OK", sizeBytes = destFile.length(),
            contentSha256 = digest, cachedPresets = presets, presetsCached = true
        )
        current.removeAll { it.internalPath == item.internalPath }
        current.add(item)
        saveTonesIndex(context, current)

        val expandedLibrary = loadSavedTones(context)
        val importedPresets = expandedLibrary.filter { it.internalPath == item.internalPath }
        val updated = expandedLibrary.filterNot { it.internalPath == item.internalPath } + importedPresets
        onProgress(
            ImportProgressState(
                isImporting = false,
                totalFound = 1,
                processedCount = 1,
                currentLabel = item.displayName,
                statusSummary = if (item.format == "SF2") "SF2 validado • Presets encontrados • Salvo offline" else "Arquivo WAV salvo offline (reprodução WAV ainda não disponível)"
            )
        )
        updated
    }

    suspend fun importFolderTree(
        context: Context,
        treeUri: Uri,
        onProgress: (ImportProgressState) -> Unit
    ): List<ImportedToneItem> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }
            .getOrElse { throw IllegalStateException("O Android não reconheceu a pasta selecionada.", it) }
        val rootFolderName = sanitizeSegment(
            rootDocId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Pasta_Timbres" }
        )

        data class DiscoveredEntry(
            val docUri: Uri,
            val name: String,
            val relativeFolder: String
        )

        val toneEntries = mutableListOf<DiscoveredEntry>()
        onProgress(
            ImportProgressState(
                isImporting = true,
                totalFound = 0,
                processedCount = 0,
                currentLabel = rootFolderName,
                statusSummary = "Lendo a pasta e procurando SF2/WAV..."
            )
        )

        // Fecha o cursor de cada pasta antes de consultar as subpastas.
        // Alguns provedores SAF (Arquivos/Drive/USB) não suportam consultas
        // recursivas enquanto o cursor pai continua aberto.
        fun scanDir(parentDocId: String, currentRelFolder: String) {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val children = mutableListOf<Triple<String, String, String>>()
            val cursor = resolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE
                ),
                null,
                null,
                null
            ) ?: throw IllegalStateException("Não foi possível ler a pasta selecionada. Tente escolher a pasta novamente.")

            cursor.use {
                val idCol = it.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = it.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = it.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                if (idCol < 0 || nameCol < 0 || mimeCol < 0) {
                    throw IllegalStateException("O gerenciador de arquivos não informou os dados necessários da pasta.")
                }
                while (it.moveToNext()) {
                    val childId = it.getString(idCol) ?: continue
                    val childName = it.getString(nameCol) ?: "Item"
                    val mime = it.getString(mimeCol) ?: ""
                    children.add(Triple(childId, childName, mime))
                }
            }

            children.forEach { (childId, childName, mime) ->
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    scanDir(childId, "$currentRelFolder/${sanitizeSegment(childName)}")
                } else if (isSupportedToneFile(childName)) {
                    toneEntries.add(
                        DiscoveredEntry(
                            docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId),
                            name = childName,
                            relativeFolder = currentRelFolder
                        )
                    )
                }
            }
        }

        scanDir(rootDocId, rootFolderName)
        if (toneEntries.isEmpty()) {
            onProgress(
                ImportProgressState(
                    isImporting = false,
                    totalFound = 0,
                    processedCount = 0,
                    currentLabel = rootFolderName,
                    statusSummary = "Nenhum arquivo .SF2 ou .WAV encontrado nessa pasta."
                )
            )
            return@withContext loadSavedTones(context)
        }

        val existing = loadSavedToneFiles(context).toMutableList()
        val existingHashes = existing.mapNotNull { saved ->
            val file = File(saved.internalPath)
            if (!file.exists() || file.length() <= 0L) null else saved.contentSha256.ifBlank { runCatching { sha256(file) }.getOrDefault("") }.takeIf { it.isNotBlank() }
        }.toMutableSet()
        var imported = 0
        var skipped = 0
        val importedPaths = mutableSetOf<String>()
        val failures = mutableListOf<String>()
        val total = toneEntries.size

        toneEntries.forEachIndexed { index, entry ->
            onProgress(
                ImportProgressState(
                    isImporting = true,
                    totalFound = total,
                    processedCount = index,
                    currentLabel = entry.name,
                    statusSummary = "Importando ${index + 1}/$total..."
                )
            )
            val destFolder = File(getLibraryRoot(context), entry.relativeFolder).apply { mkdirs() }
            // Mantém arquivos homônimos de pastas diferentes sem apagar importações anteriores.
            val destFile = uniqueDestination(destFolder, sanitizeSegment(entry.name))
            try {
                val input = resolver.openInputStream(entry.docUri)
                    ?: throw IllegalStateException("O Android não abriu o arquivo.")
                input.use { source ->
                    FileOutputStream(destFile, false).use { output ->
                        val buffer = ByteArray(65536)
                        while (true) {
                            val bytesRead = source.read(buffer)
                            if (bytesRead < 0) break
                            if (bytesRead > 0) output.write(buffer, 0, bytesRead)
                        }
                        output.flush()
                    }
                }
                if (!destFile.exists() || destFile.length() <= 0L) {
                    throw IllegalStateException("O arquivo veio vazio.")
                }
                val digest = sha256(destFile)
                if (digest in existingHashes) { destFile.delete(); skipped++; return@forEachIndexed }
                val presets = if (destFile.extension.equals("sf2", true)) AudioBridge.nativeListSoundFontPresets(destFile.absolutePath).toList().also {
                    if (it.isEmpty()) throw IllegalStateException("SF2 sem presets válidos ou não reconhecido pelo TinySoundFont.")
                } else emptyList()
                val item = ImportedToneItem(
                    id = destFile.absolutePath,
                    displayName = destFile.nameWithoutExtension,
                    folderPath = entry.relativeFolder,
                    internalPath = destFile.absolutePath,
                    format = destFile.extension.uppercase(Locale.ROOT),
                    status = "OK",
                    sizeBytes = destFile.length(),
                    contentSha256 = digest,
                    cachedPresets = presets
                )
                existing.removeAll { it.internalPath == item.internalPath }
                existing.add(item)
                existingHashes.add(digest)
                importedPaths.add(item.internalPath)
                imported++
            } catch (error: Exception) {
                destFile.delete()
                failures.add("${entry.name}: ${error.localizedMessage ?: "falha ao copiar"}")
            }
        }

        saveTonesIndex(context, existing)
        val finalList = loadSavedTones(context)
        val failed = failures.size
        val summary = when {
            imported == 0 && skipped == total -> "Biblioteca já atualizada: $skipped arquivo(s) repetido(s) ignorado(s)."
            failed == 0 -> "Concluído: $imported novo(s) importado(s), $skipped repetido(s) ignorado(s)."
            imported > 0 -> "Importados $imported novo(s), $skipped repetido(s); $failed falha(s): ${failures.take(2).joinToString("; ")}"
            else -> "Nenhum arquivo novo importado. $skipped repetido(s), $failed falha(s): ${failures.take(3).joinToString("; ")}"
        }
        onProgress(
            ImportProgressState(
                isImporting = false,
                totalFound = total,
                processedCount = total,
                currentLabel = rootFolderName,
                statusSummary = summary
            )
        )
        // Mantém os arquivos desta importação no final da lista. O chamador
        // pode selecionar o último item sem acabar carregando um timbre antigo
        // que já estava na biblioteca.
        val justImported = finalList.filter { it.internalPath in importedPaths }
        finalList.filterNot { it.internalPath in importedPaths } + justImported
    }

    fun loadMidiMappings(context: Context): List<MidiMappingRule> {
        val file = File(getLibraryRoot(context), MIDI_FILE_NAME)
        val defaults = listOf(
            MidiMappingRule("vol_1", "CC", 7, 0, "SLOT_VOL", 0),
            MidiMappingRule("vol_2", "CC", 74, 0, "SLOT_VOL", 1),
            MidiMappingRule("vol_3", "CC", 71, 0, "SLOT_VOL", 2),
            MidiMappingRule("vol_4", "CC", 76, 0, "SLOT_VOL", 3),
            MidiMappingRule("vol_5", "CC", 77, 0, "SLOT_VOL", 4),
            MidiMappingRule("vol_6", "CC", 93, 0, "SLOT_VOL", 5),
            MidiMappingRule("vol_7", "CC", 73, 0, "SLOT_VOL", 6),
            MidiMappingRule("vol_8", "CC", 75, 0, "SLOT_VOL", 7),
            MidiMappingRule("sus_1", "CC", 64, 0, "SUSTAIN", 0)
        )
        if (!file.exists()) {
            saveMidiMappings(context, defaults)
            return defaults
        }
        return try {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            val out = mutableListOf<MidiMappingRule>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    MidiMappingRule(
                        id = o.optString("id", "rule_$i"),
                        controlType = o.optString("controlType", "CC"),
                        controlNumber = o.optInt("controlNumber", 0),
                        channel = o.optInt("channel", 0),
                        targetAction = o.optString("targetAction", "SLOT_VOL"),
                        slotIndex = o.optInt("slotIndex", 0)
                    )
                )
            }
            if (out.isEmpty()) defaults else out
        } catch (_: Exception) {
            defaults
        }
    }

    fun saveMidiMappings(context: Context, rules: List<MidiMappingRule>) {
        val arr = JSONArray()
        for (r in rules) {
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("controlType", r.controlType)
                    put("controlNumber", r.controlNumber)
                    put("channel", r.channel)
                    put("targetAction", r.targetAction)
                    put("slotIndex", r.slotIndex)
                }
            )
        }
        File(getLibraryRoot(context), MIDI_FILE_NAME).writeText(arr.toString(2), Charsets.UTF_8)
    }
}

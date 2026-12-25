package com.tmteclas.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * FreePats CC0 bass banks distributed as SF2 by simpleSoundbank.
 * Each downloaded file is checked for the RIFF/SoundFont header before installation.
 */
object FreeBassSoundfontStore {
    data class Pack(val id: String, val name: String, val url: String, val description: String)

    val packs = listOf(
        Pack(
            id = "free-bass-finger-yr",
            name = "Yamaha RBX Finger Bass YR",
            url = "https://simplesoundbank.com/downloads/soundfonts/FingerBassYR-20190930.sf2",
            description = "Baixo elétrico finger • CC0 • 4,2 MB"
        ),
        Pack(
            id = "free-bass-lately",
            name = "Lately Bass TX81Z",
            url = "https://simplesoundbank.com/downloads/soundfonts/LatelyBass-20240409.sf2",
            description = "Synth bass • CC0 • 4,0 MB"
        )
    )

    suspend fun download(
        context: Context,
        packId: String,
        onProgress: (String) -> Unit
    ): ImportedToneItem = withContext(Dispatchers.IO) {
        val pack = packs.firstOrNull { it.id == packId } ?: error("Banco de baixo não encontrado")
        val root = File(SoundBankLoader.getLibraryRoot(context), "Biblioteca Gratuita").apply { mkdirs() }
        val safeName = pack.id + ".sf2"
        val finalFile = File(root, safeName)
        val partial = File(root, safeName + ".part")
        try {
            if (finalFile.exists() && isSoundFont(finalFile)) {
                return@withContext register(context, pack, finalFile)
            }
            onProgress("Conectando para baixar ${pack.name}…")
            val connection = (URL(pack.url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20000
                readTimeout = 45000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "TMTeclas/1.0")
            }
            try {
                connection.connect()
                check(connection.responseCode in 200..299) { "Servidor respondeu HTTP ${connection.responseCode}" }
                val length = connection.contentLengthLong
                check(length <= 16L * 1024L * 1024L || length < 0L) { "Arquivo acima do limite de 16 MB" }
                var received = 0L
                BufferedInputStream(connection.inputStream).use { input ->
                    FileOutputStream(partial).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            received += count
                            check(received <= 16L * 1024L * 1024L) { "Download excedeu 16 MB" }
                            output.write(buffer, 0, count)
                            if (length > 0L) onProgress("Baixando ${pack.name}… ${(received * 100 / length).coerceIn(0, 100)}%")
                            else onProgress("Baixando ${pack.name}… ${received / (1024 * 1024)} MB")
                        }
                        output.fd.sync()
                    }
                }
            } finally {
                connection.disconnect()
            }
            check(isSoundFont(partial)) { "O arquivo recebido não é um SoundFont SF2 válido." }
            if (finalFile.exists()) finalFile.delete()
            check(partial.renameTo(finalFile)) { "Não foi possível instalar o banco baixado." }
            register(context, pack, finalFile)
        } catch (error: Exception) {
            partial.delete()
            throw error
        }
    }

    private fun isSoundFont(file: File): Boolean {
        if (!file.isFile || file.length() < 1024L) return false
        val header = ByteArray(12)
        return runCatching {
            file.inputStream().use { input -> input.read(header) == header.size } &&
                String(header, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                String(header, 8, 4, Charsets.US_ASCII) == "sfbk"
        }.getOrDefault(false)
    }

    private fun register(context: Context, pack: Pack, file: File): ImportedToneItem {
        val item = ImportedToneItem(
            id = pack.id,
            displayName = pack.name,
            folderPath = "Biblioteca Gratuita",
            internalPath = file.absolutePath,
            format = "SF2",
            status = "CC0 1.0 • USO LIVRE",
            sizeBytes = file.length()
        )
        val current = SoundBankLoader.loadSavedTones(context)
            .filterNot { it.id == item.id || it.internalPath == item.internalPath } + item
        SoundBankLoader.saveTonesIndex(context, current)
        return item
    }
}

package com.tmteclas.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Catálogo inicial de bancos SoundFont gratuitos com licença documentada.
 * O banco é baixado sob demanda; não aumenta o tamanho do APK.
 */
object FreeSoundfontStore {
    const val PACK_NAME = "GeneralUser GS 1.471"
    private const val DOWNLOAD_URL =
        "https://www.dropbox.com/s/4x27l49kxcwamp5/GeneralUser_GS_1.471.zip?dl=1"
    private const val EXPECTED_SHA256 =
        "4203835164766f428c4926c097c9ea58dae431c7fb8f9dbe277b92d80da45ec2"
    private const val MAX_ARCHIVE_BYTES = 80L * 1024L * 1024L

    suspend fun downloadGeneralUser(
        context: Context,
        onProgress: (String) -> Unit
    ): ImportedToneItem = withContext(Dispatchers.IO) {
        val root = File(SoundBankLoader.getLibraryRoot(context), "Biblioteca Gratuita").apply { mkdirs() }
        val archive = File(root, "generaluser_gs_1471.zip.part")
        val finalFile = File(root, "GeneralUser_GS_1.471.sf2")
        val licenseFile = File(root, "GeneralUser_GS_LICENSE.txt")
        try {
            onProgress("Conectando ao servidor oficial do banco…")
            val connection = (URL(DOWNLOAD_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 45_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "TMTeclas/1.0")
            }
            try {
                connection.connect()
                check(connection.responseCode in 200..299) {
                    "Servidor respondeu HTTP ${connection.responseCode}"
                }
                val length = connection.contentLengthLong
                check(length <= MAX_ARCHIVE_BYTES || length < 0L) {
                    "Arquivo maior que o limite de segurança de 80 MB"
                }
                val digest = MessageDigest.getInstance("SHA-256")
                var received = 0L
                BufferedInputStream(connection.inputStream).use { input ->
                    FileOutputStream(archive).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            received += count
                            check(received <= MAX_ARCHIVE_BYTES) { "Download excedeu 80 MB" }
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                            if (length > 0L) {
                                onProgress("Baixando banco… ${(received * 100 / length).coerceIn(0, 100)}%")
                            } else {
                                onProgress("Baixando banco… ${received / (1024 * 1024)} MB")
                            }
                        }
                        output.fd.sync()
                    }
                }
                val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                check(actualHash.equals(EXPECTED_SHA256, ignoreCase = true)) {
                    "A verificação de integridade falhou. O arquivo foi descartado."
                }
            } finally {
                connection.disconnect()
            }

            onProgress("Verificando e instalando o SoundFont…")
            var foundSoundFont = false
            var foundLicense = false
            ZipInputStream(archive.inputStream().buffered()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val normalized = entry.name.replace('\\', '/')
                        val leaf = normalized.substringAfterLast('/')
                        when {
                            leaf.equals("GeneralUser GS v1.471.sf2", ignoreCase = true) ||
                                (leaf.endsWith(".sf2", ignoreCase = true) && !foundSoundFont) -> {
                                FileOutputStream(finalFile).use { output ->
                                    zip.copyTo(output)
                                    output.fd.sync()
                                }
                                foundSoundFont = finalFile.length() > 1_000_000L
                            }
                            leaf.equals("LICENSE.txt", ignoreCase = true) ||
                                leaf.equals("license", ignoreCase = true) -> {
                                FileOutputStream(licenseFile).use { output -> zip.copyTo(output) }
                                foundLicense = licenseFile.length() > 0L
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            check(foundSoundFont) { "O arquivo SF2 não foi encontrado dentro do pacote." }
            val header = finalFile.inputStream().use { input ->
                ByteArray(12).also { input.read(it) }
            }
            check(String(header, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                String(header, 8, 4, Charsets.US_ASCII) == "sfbk") {
                "O arquivo baixado não é um SoundFont SF2 válido."
            }
            archive.delete()

            val item = ImportedToneItem(
                id = "free-generaluser-gs-1471",
                displayName = PACK_NAME,
                folderPath = "Biblioteca Gratuita",
                internalPath = finalFile.absolutePath,
                format = "SF2",
                status = if (foundLicense) "GRATUITO • LICENÇA INCLUÍDA" else "GRATUITO • LICENÇA ONLINE",
                sizeBytes = finalFile.length()
            )
            val current = SoundBankLoader.loadSavedTones(context)
                .filterNot { it.internalPath == item.internalPath } + item
            SoundBankLoader.saveTonesIndex(context, current)
            onProgress("Instalado • ${finalFile.length() / (1024 * 1024)} MB • disponível offline")
            item
        } catch (error: Exception) {
            archive.delete()
            if (finalFile.exists() && finalFile.length() == 0L) finalFile.delete()
            throw error
        }
    }
}

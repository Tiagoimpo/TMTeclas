package com.tmteclas.app

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.MessageDigest

object ApkUpdater {
    data class LatestVersion(
        val versionCode: Int,
        val tagName: String,
        val apkUrl: String,
        val expectedSha256: String?,
        val expectedSize: Long
    )

    data class DownloadProgress(val downloadedBytes: Long, val totalBytes: Long) {
        val fraction: Float
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
        val percent: Int get() = (fraction * 100f).toInt()
    }

    suspend fun checkLatestVersion(): LatestVersion? = withContext(Dispatchers.IO) {
        val connection = (java.net.URL("https://api.github.com/repos/Tiagoimpo/TMTeclas/releases/latest")
            .openConnection() as java.net.HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "TeclasAoSenhor-Android-Updater")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }
        try {
            val responseCode = connection.responseCode
            if (responseCode != java.net.HttpURLConnection.HTTP_OK) {
                throw IOException("GitHub respondeu HTTP $responseCode")
            }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name")
            val versionCode = Regex("tmteclas-build-(\\d+)", RegexOption.IGNORE_CASE)
                .matchEntire(tag)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: throw IOException("A versão publicada não possui uma tag reconhecida.")
            val assets = json.optJSONArray("assets") ?: throw IOException("A release não possui APK.")
            var apkUrl: String? = null
            var digest: String? = null
            var size = 0L
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                if (asset.optString("name") == "TMTeclas.apk" && asset.optString("state") == "uploaded") {
                    apkUrl = asset.optString("browser_download_url").takeIf { it.startsWith("https://") }
                    digest = asset.optString("digest").takeIf { it.startsWith("sha256:") }
                        ?.removePrefix("sha256:")
                    size = asset.optLong("size", 0L)
                    break
                }
            }
            val url = apkUrl ?: throw IOException("O APK da última versão ainda não está publicado.")
            if (versionCode > BuildConfig.VERSION_CODE) {
                LatestVersion(versionCode, tag, url, digest, size)
            } else null
        } finally {
            connection.disconnect()
        }
    }

    fun hasInstallPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun unknownSourcesSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )

    suspend fun downloadApk(
        context: Context,
        version: LatestVersion,
        onProgress: (DownloadProgress) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: context.externalCacheDir
            ?: throw IOException("O armazenamento externo do app está indisponível.")
        if (!directory.exists() && !directory.mkdirs()) throw IOException("Não foi possível criar a pasta de atualização.")
        val output = File(directory, "TeclasAoSenhor-build-${version.versionCode}.apk")
        val partial = File(directory, output.name + ".part")
        output.delete()
        partial.delete()

        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        var downloadId = -1L
        var completed = false
        try {
            val request = DownloadManager.Request(Uri.parse(version.apkUrl))
                .setTitle("Teclas ao Senhor — build ${version.versionCode}")
                .setDescription("Baixando atualização do Teclas ao Senhor")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationUri(Uri.fromFile(partial))
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
            downloadId = manager.enqueue(request)

            val startedAt = android.os.SystemClock.elapsedRealtime()
            while (true) {
                currentCoroutineContext().ensureActive()
                val cursor = manager.query(DownloadManager.Query().setFilterById(downloadId))
                    ?: throw IOException("Não foi possível consultar o download.")
                var status = -1
                var reason = 0
                var downloaded = 0L
                var total = version.expectedSize
                cursor.use {
                    if (it.moveToFirst()) {
                        status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        reason = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                        downloaded = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                        val reportedTotal = it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                        if (reportedTotal > 0L) total = reportedTotal
                    }
                }
                withContext(Dispatchers.Main.immediate) { onProgress(DownloadProgress(downloaded, total)) }

                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        if (!partial.exists() || partial.length() < 100_000L) {
                            throw IOException("O APK baixado está vazio ou incompleto.")
                        }
                        if (version.expectedSize > 0L && partial.length() != version.expectedSize) {
                            throw IOException("Tamanho do APK não confere. Baixe novamente.")
                        }
                        val actualDigest = sha256(partial)
                        if (version.expectedSha256 != null &&
                            !actualDigest.equals(version.expectedSha256, ignoreCase = true)
                        ) {
                            throw IOException("Falha na verificação SHA-256. O arquivo foi descartado.")
                        }
                        validateApk(context, partial, version.versionCode)
                        if (output.exists()) output.delete()
                        if (!partial.renameTo(output)) throw IOException("Não foi possível finalizar o arquivo APK.")
                        completed = true
                        return@withContext output
                    }
                    DownloadManager.STATUS_FAILED -> throw IOException("Falha de download (código $reason).")
                }

                if (android.os.SystemClock.elapsedRealtime() - startedAt > 15 * 60 * 1000L) {
                    throw IOException("O download excedeu o tempo limite. Verifique a conexão e tente novamente.")
                }
                delay(300L)
            }
            @Suppress("UNREACHABLE_CODE")
            throw IOException("Download interrompido.")
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            if (downloadId >= 0L) manager.remove(downloadId)
            partial.delete()
            output.delete()
            throw cancelled
        } catch (error: Throwable) {
            if (downloadId >= 0L) manager.remove(downloadId)
            partial.delete()
            output.delete()
            throw error
        } finally {
            if (!completed && partial.exists()) partial.delete()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count <= 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    @Suppress("DEPRECATION")
    private fun validateApk(context: Context, file: File, expectedVersion: Int) {
        val archive = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
            ?: throw IOException("O arquivo baixado não é um APK válido.")
        if (archive.packageName != context.packageName) {
            throw IOException("O APK pertence a outro aplicativo e foi descartado.")
        }
        val archiveVersion = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.longVersionCode
        } else archive.versionCode.toLong()
        if (archiveVersion != expectedVersion.toLong()) {
            throw IOException("A versão interna do APK não corresponde à build anunciada.")
        }
    }

    fun installApkFile(context: Context, apkFile: File) {
        if (!hasInstallPermission(context)) throw SecurityException("Permissão para instalar apps desconhecidos não concedida.")
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }
}

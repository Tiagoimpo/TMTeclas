package com.tmteclas.app

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object ApkUpdater {
    data class LatestVersion(val versionCode: Int, val tagName: String)

    suspend fun checkLatestVersion(): LatestVersion? = withContext(Dispatchers.IO) {
        val connection = (URL("https://api.github.com/repos/Tiagoimpo/TMTeclas/releases/latest")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "TMTeclas-Android-Updater")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }
        try {
            val responseCode = connection.responseCode
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("GitHub respondeu HTTP $responseCode")
            }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name")
            val versionCode = Regex("tmteclas-build-(\\d+)", RegexOption.IGNORE_CASE)
                .matchEntire(tag)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: throw IOException("A versão publicada não possui uma tag reconhecida.")
            val assets = json.optJSONArray("assets") ?: throw IOException("A release não possui APK.")
            val hasApk = (0 until assets.length()).any { index ->
                val asset = assets.optJSONObject(index)
                asset?.optString("name") == "TMTeclas.apk" &&
                    asset.optString("state") == "uploaded"
            }
            if (!hasApk) throw IOException("O APK da última versão ainda não está publicado.")
            if (versionCode > BuildConfig.VERSION_CODE) LatestVersion(versionCode, tag) else null
        } finally {
            connection.disconnect()
        }
    }

    fun hasInstallPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else true
    }

    fun openUnknownSourcesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun downloadAndInstall(
        context: Context,
        apkUrl: String,
        fileName: String = "TMTeclas-update.apk",
        onStatus: (String) -> Unit = {}
    ) {
        var receiver: BroadcastReceiver? = null
        try {
            if (!hasInstallPermission(context)) {
                onStatus("Ative 'Instalar apps desconhecidos' para atualizar.")
                openUnknownSourcesSettings(context)
                return
            }

            val downloadDirectory = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: context.filesDir
            val outFile = File(downloadDirectory, fileName)
            if (outFile.exists()) outFile.delete()

            onStatus("Baixando atualização...")
            val request = DownloadManager.Request(Uri.parse(apkUrl))
                .setTitle("TM TECLAS")
                .setDescription("Baixando nova versão do aplicativo...")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationUri(Uri.fromFile(outFile))
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            var downloadId = -1L
            receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    val finishedId = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                    if (finishedId != downloadId || downloadId < 0L) return
                    try {
                        ctx?.unregisterReceiver(this)
                    } catch (_: Throwable) {}

                    val query = DownloadManager.Query().setFilterById(downloadId)
                    val cursor = dm.query(query)
                    var status = -1
                    var reason = 0
                    cursor?.use {
                        if (it.moveToFirst()) {
                            status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                            reason = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                        }
                    }
                    if (status == DownloadManager.STATUS_SUCCESSFUL &&
                        outFile.exists() && outFile.length() > 100_000L
                    ) {
                        onStatus("Download concluído. Abrindo instalador...")
                        installApkFile(context, outFile)
                    } else {
                        val detail = when (status) {
                            DownloadManager.STATUS_FAILED -> "falha (código $reason)"
                            DownloadManager.STATUS_PAUSED -> "pausado (código $reason)"
                            DownloadManager.STATUS_PENDING,
                            DownloadManager.STATUS_RUNNING -> "não concluído"
                            else -> "arquivo inválido ou incompleto (código $reason)"
                        }
                        onStatus("Não foi possível baixar a atualização: $detail.")
                    }
                }
            }

            val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                ContextCompat.registerReceiver(
                    context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
                )
            }
            try {
                downloadId = dm.enqueue(request)
            } catch (t: Throwable) {
                try { context.unregisterReceiver(receiver) } catch (_: Throwable) {}
                throw t
            }
        } catch (t: Throwable) {
            try { receiver?.let { context.unregisterReceiver(it) } } catch (_: Throwable) {}
            onStatus("Erro na atualização: ${t.message ?: "desconhecido"}")
        }
    }

    fun installApkFile(context: Context, apkFile: File) {
        val authority = "${context.packageName}.fileprovider"
        val apkUri: Uri = FileProvider.getUriForFile(context, authority, apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }
}

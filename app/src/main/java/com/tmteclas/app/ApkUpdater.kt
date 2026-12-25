package com.tmteclas.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String = ""
)

object ApkUpdater {
    private const val UPDATE_MANIFEST_URL =
        "https://github.com/Tiagoimpo/TMTeclas/releases/latest/download/update.json"

    suspend fun checkForUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val connection = (URL(UPDATE_MANIFEST_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Não foi possível consultar as atualizações (HTTP $status).")
            val json = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val manifest = JSONObject(json)
            val remoteCode = manifest.getInt("versionCode")
            val remoteName = manifest.getString("versionName")
            val apkUrl = manifest.getString("apkUrl")
            val releaseNotes = manifest.optString("notes", manifest.optString("releaseNotes", ""))
            require(remoteCode > 0) { "Código de versão inválido no servidor." }
            require(apkUrl.startsWith("https://")) { "Endereço do APK não é seguro." }

            if (remoteCode <= BuildConfig.VERSION_CODE) null
            else AppUpdateInfo(remoteCode, remoteName, apkUrl, releaseNotes)
        } finally {
            connection.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        update: AppUpdateInfo,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val connection = (URL(update.apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            requestMethod = "GET"
            instanceFollowRedirects = true
        }
        val destination = File(context.cacheDir, "TMTeclas-update.apk")
        val temporary = File(context.cacheDir, "TMTeclas-update.apk.part")
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Falha no download (HTTP $status).")
            val total = connection.contentLengthLong
            var downloaded = 0L
            connection.inputStream.buffered().use { input ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        coroutineContext.ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloaded += count
                        withContext(Dispatchers.Main) { onProgress(downloaded, total) }
                    }
                    output.flush()
                }
            }
            require(temporary.length() > 0L) { "O arquivo APK recebido está vazio." }
            if (destination.exists()) destination.delete()
            check(temporary.renameTo(destination)) { "Não foi possível salvar o APK baixado." }
            destination
        } catch (t: Throwable) {
            temporary.delete()
            throw t
        } finally {
            connection.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    // Compatibilidade com o botão legado ainda presente em CoreGuardsBundle.kt.
    // O fluxo novo de Configurações continua usando manifesto + confirmação.
    fun downloadAndInstall(
        context: Context,
        apkUrl: String,
        fileName: String = "TMTeclas-update.apk",
        onStatus: (String) -> Unit = {}
    ): Job = CoroutineScope(Dispatchers.Main).launch {
        try {
            require(apkUrl.startsWith("https://")) { "O endereço do APK precisa usar HTTPS." }
            onStatus("Baixando atualização...")
            val legacyInfo = AppUpdateInfo(
                versionCode = BuildConfig.VERSION_CODE + 1,
                versionName = "atualização manual",
                apkUrl = apkUrl
            )
            val apk = downloadApk(context, legacyInfo) { downloaded, total ->
                onStatus(
                    if (total > 0L) "Baixando: ${(downloaded * 100 / total).toInt()}%"
                    else "Baixando atualização..."
                )
            }
            if (canInstallPackages(context)) {
                onStatus("Abrindo instalador...")
                installApk(context, apk)
            } else {
                onStatus("Permita a instalação de apps desconhecidos e toque novamente em instalar.")
                openInstallPermissionSettings(context)
            }
        } catch (t: Throwable) {
            onStatus("Erro na atualização: ${t.message ?: "erro desconhecido"}")
        }
    }

    // Aliases mantidos para compatibilidade com chamadas antigas.
    fun hasInstallPermission(context: Context): Boolean = canInstallPackages(context)
    fun openUnknownSourcesSettings(context: Context) = openInstallPermissionSettings(context)
    fun installApkFile(context: Context, apkFile: File) = installApk(context, apkFile)

    fun installApk(context: Context, apkFile: File) {
        require(apkFile.exists() && apkFile.length() > 0L) { "O APK baixado não está disponível." }
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

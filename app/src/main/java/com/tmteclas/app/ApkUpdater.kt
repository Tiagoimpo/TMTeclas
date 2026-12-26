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

class UpdateHttpException(
    val statusCode: Int,
    val endpoint: String
) : Exception(
    if (statusCode == 404) {
        "HTTP 404: não existe uma release publicada com update.json. Publique uma versão pelo workflow Build TMTeclas APK."
    } else {
        "O servidor respondeu HTTP $statusCode."
    }
)

class UpdateManifestException(message: String) : Exception(message)

object ApkUpdater {
    // Configuráveis por -PupdateManifestUrl=... e -PupdateReleaseApiUrl=...
    private val manifestUrl get() = BuildConfig.UPDATE_MANIFEST_URL
    private val releaseApiUrl get() = BuildConfig.UPDATE_RELEASE_API_URL

    private data class HttpText(val status: Int, val body: String)

    private fun requestText(endpoint: String, accept: String = "application/json"): HttpText {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("Accept", accept)
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", "TMTeclas-Android-Updater")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            return HttpText(status, body)
        } finally {
            connection.disconnect()
        }
    }

    private fun resolveManifestUrl(): String {
        val primary = requestText(manifestUrl)
        if (primary.status in 200..299) return manifestUrl
        if (primary.status != HttpURLConnection.HTTP_NOT_FOUND) {
            throw UpdateHttpException(primary.status, manifestUrl)
        }

        // Fallback: encontra o asset update.json da release mais recente pela API do GitHub.
        val release = requestText(releaseApiUrl)
        if (release.status !in 200..299) {
            throw UpdateHttpException(release.status, releaseApiUrl)
        }
        val releaseJson = try {
            JSONObject(release.body)
        } catch (t: Throwable) {
            throw UpdateManifestException("A API do GitHub retornou dados de release inválidos.")
        }
        val assets = releaseJson.optJSONArray("assets")
        val manifestAsset = (0 until (assets?.length() ?: 0))
            .mapNotNull { assets?.optJSONObject(it) }
            .firstOrNull { it.optString("name") == "update.json" }
            ?: throw UpdateManifestException("A última release existe, mas não contém o arquivo update.json.")
        val assetUrl = manifestAsset.optString("browser_download_url")
        if (!assetUrl.startsWith("https://")) {
            throw UpdateManifestException("A release não informou um endereço HTTPS válido para update.json.")
        }
        return assetUrl
    }

    suspend fun checkForUpdate(): AppUpdateInfo? = withContext(Dispatchers.IO) {
        val endpoint = resolveManifestUrl()
        val response = requestText(endpoint)
        if (response.status !in 200..299) throw UpdateHttpException(response.status, endpoint)
        val manifest = try {
            JSONObject(response.body)
        } catch (t: Throwable) {
            throw UpdateManifestException("O arquivo update.json da release está vazio ou inválido.")
        }
        val remoteCode = manifest.optInt("versionCode", -1)
        val remoteName = manifest.optString("versionName")
        val apkUrl = manifest.optString("apkUrl")
        val releaseNotes = manifest.optString("notes", manifest.optString("releaseNotes", ""))
        if (remoteCode <= 0 || remoteName.isBlank()) {
            throw UpdateManifestException("O manifesto não contém versionCode/versionName válidos.")
        }
        if (!apkUrl.startsWith("https://")) {
            throw UpdateManifestException("O manifesto não contém um endereço HTTPS válido para o APK.")
        }
        if (remoteCode <= BuildConfig.VERSION_CODE) null
        else AppUpdateInfo(remoteCode, remoteName, apkUrl, releaseNotes)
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

package com.tmteclas.app

import android.content.Context
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

// --- AppCrashHandler.kt ---
object AppCrashHandler {
    private const val TAG = "TMTECLAS_FATAL"

    @Volatile private var installed = false
    @Volatile private var appContext: Context? = null
    @Volatile private var watchdogStarted = false

    fun install(context: Context) {
        appContext = context.applicationContext ?: context
        if (installed) return
        installed = true
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            writeCrashReport(appContext, "Exceção não tratada • thread=${thread.name}", throwable)
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun installMainThreadWatchdog(context: Context) {
        appContext = context.applicationContext ?: context
        if (watchdogStarted) return
        synchronized(this) {
            if (watchdogStarted) return
            watchdogStarted = true
        }
        val mainHandler = Handler(Looper.getMainLooper())
        val lastHeartbeat = AtomicLong(SystemClock.elapsedRealtime())
        val alreadyReported = AtomicBoolean(false)
        val heartbeat = object : Runnable {
            override fun run() {
                lastHeartbeat.set(SystemClock.elapsedRealtime())
                mainHandler.postDelayed(this, 1000L)
            }
        }
        mainHandler.post(heartbeat)
        Executors.newSingleThreadScheduledExecutor { task ->
            Thread(task, "TMTeclas-ANR-Watchdog").apply { isDaemon = true }
        }.scheduleAtFixedRate({
            val now = SystemClock.elapsedRealtime()
            val stalledFor = now - lastHeartbeat.get()
            if (stalledFor >= 8000L && alreadyReported.compareAndSet(false, true)) {
                val mainThread = Looper.getMainLooper().thread
                val mainStack = try {
                    mainThread.stackTrace.joinToString("\\n") { "    at $it" }
                } catch (_: Throwable) { "Stack da thread principal indisponível." }
                recordDiagnostic(
                    appContext,
                    "Possível travamento/ANR da interface",
                    "A thread principal ficou sem responder por pelo menos ${stalledFor}ms.\\nThread: ${mainThread.name}\\n--- STACK DA THREAD PRINCIPAL ---\\n$mainStack"
                )
            } else if (stalledFor < 3000L) {
                alreadyReported.set(false)
            }
        }, 2L, 2L, TimeUnit.SECONDS)
    }

    fun capturePreviousProcessExit(context: Context) {
        if (android.os.Build.VERSION.SDK_INT < 30) return
        try {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager ?: return
            val exit = manager.getHistoricalProcessExitReasons(context.packageName, 0, 5)
                .firstOrNull { it.processName == context.packageName } ?: return
            val prefs = context.getSharedPreferences("tmteclas_crash_reports", Context.MODE_PRIVATE)
            val lastSeen = prefs.getLong("last_exit_timestamp", 0L)
            if (exit.timestamp <= lastSeen) return
            prefs.edit().putLong("last_exit_timestamp", exit.timestamp).apply()
            val reason = when (exit.reason) {
                android.app.ApplicationExitInfo.REASON_CRASH -> "Falha fatal Java/Kotlin"
                android.app.ApplicationExitInfo.REASON_CRASH_NATIVE -> "Falha fatal no motor nativo C/C++"
                android.app.ApplicationExitInfo.REASON_ANR -> "Android encerrou o processo após falta de resposta (ANR)"
                android.app.ApplicationExitInfo.REASON_LOW_MEMORY -> "Processo encerrado pelo Android por falta de memória"
                android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "Processo encerrado por uso excessivo de recursos"
                else -> return
            }
            val trace = try {
                exit.traceInputStream?.bufferedReader()?.use { it.readText().take(32000) }.orEmpty()
            } catch (_: Throwable) { "" }
            val details = buildString {
                appendLine("Motivo informado pelo Android: $reason")
                appendLine("Código do motivo: ${exit.reason}")
                appendLine("Processo: ${exit.processName}")
                appendLine("Horário do encerramento: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(exit.timestamp))}")
                appendLine("Status: ${exit.status} • PSS: ${exit.pss} KB • RSS: ${exit.rss} KB")
                if (!exit.description.isNullOrBlank()) appendLine("Descrição do Android: ${exit.description}")
                if (trace.isNotBlank()) {
                    appendLine()
                    appendLine("--- RASTRO DE SAÍDA DO ANDROID ---")
                    appendLine(trace)
                }
            }
            recordDiagnostic(context, "Encerramento anterior detectado pelo Android", details)
        } catch (t: Throwable) {
            Log.w(TAG, "Não foi possível consultar o motivo do encerramento anterior", t)
        }
    }

    fun recordDiagnostic(context: Context?, origin: String, message: String, throwable: Throwable? = null) {
        val report = buildReport(context ?: appContext, origin, message, throwable)
        persistReport(context ?: appContext, report)
        Log.e(TAG, report, throwable)
    }

    fun writeCrashReport(context: Context?, origin: String, throwable: Throwable) {
        val report = buildReport(context ?: appContext, origin,
            "${throwable.javaClass.name}: ${throwable.message ?: "sem mensagem"}", throwable)
        persistReport(context ?: appContext, report)
        Log.e(TAG, report, throwable)
    }

    private fun buildReport(context: Context?, origin: String, message: String, throwable: Throwable?): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val packageInfo = try {
            context?.packageManager?.getPackageInfo(context.packageName, 0)
        } catch (_: Throwable) { null }
        val versionName = packageInfo?.versionName ?: "desconhecida"
        @Suppress("DEPRECATION")
        val legacyVersionCode = packageInfo?.versionCode
        val versionCode = if (android.os.Build.VERSION.SDK_INT >= 28) packageInfo?.longVersionCode?.toString()
            else legacyVersionCode?.toString()
        return buildString {
            appendLine("=== TECLAS AO SENHOR • RELATÓRIO DE DIAGNÓSTICO ===")
            appendLine("Data/hora: $stamp")
            appendLine("Origem: $origin")
            appendLine("Aplicativo: versão $versionName (build ${versionCode ?: "desconhecida"})")
            appendLine("Dispositivo: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
            appendLine("Android: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
            appendLine("Processo: ${android.os.Process.myPid()}")
            appendLine("Erro: $message")
            if (throwable != null) {
                appendLine()
                appendLine("--- STACK TRACE ---")
                appendLine(try { throwable.stackTraceToString() } catch (_: Throwable) { throwable.toString() })
                var cause = throwable.cause
                var depth = 0
                while (cause != null && depth < 4) {
                    appendLine("--- CAUSA ${depth + 1}: ${cause.javaClass.name}: ${cause.message} ---")
                    appendLine(try { cause.stackTraceToString() } catch (_: Throwable) { cause.toString() })
                    cause = cause.cause
                    depth++
                }
            }
            appendLine()
            appendLine("Relatório gerado localmente. Nenhum dado foi enviado automaticamente.")
        }
    }

    private fun persistReport(context: Context?, report: String) {
        if (context == null) return
        try {
            val target = File(context.filesDir, "tmteclas_crash.txt")
            val temp = File(context.filesDir, "tmteclas_crash.tmp")
            temp.writeText(report)
            if (!temp.renameTo(target)) {
                target.writeText(report)
                temp.delete()
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Não foi possível salvar o relatório local", t)
        }
    }
}

// --- AudioBridgeGuard.kt ---
object AudioBridgeGuard {
    @Volatile var isNativeReady: Boolean = false
    @Volatile var lastError: String? = null
        set(value) {
            field = value
            if (!value.isNullOrBlank()) {
                AppCrashHandler.recordDiagnostic(null, "Falha registrada pelo AudioBridgeGuard", value)
            }
        }

    fun ensureLoaded(libName: String = "tmteclas_audio"): Boolean {
        if (isNativeReady) return true
        return try {
            System.loadLibrary(libName)
            isNativeReady = true
            lastError = null
            true
        } catch (t: Throwable) {
            isNativeReady = false
            val msg = "${t::class.simpleName}: ${t.message ?: "erro desconhecido"}"
            lastError = msg
            Log.e("TMTECLAS_PRE_MAIN", "Falha ao carregar lib nativa ($libName): $msg", t)
            false
        }
    }
}

// --- SafeRun.kt ---
object SafeRun {
    private const val TAG = "TMTECLAS_SAFE"

    fun recordError(context: Context?, tag: String, throwable: Throwable) {
        Log.e(TAG, "[$tag] ${throwable.javaClass.simpleName}: ${throwable.message}", throwable)
        val trace = try {
            throwable.stackTraceToString()
        } catch (_: Throwable) {
            throwable.toString()
        }
        if (context != null) {
            try {
                File(context.filesDir, "tmteclas_crash.txt").writeText(trace)
            } catch (_: Throwable) {}
            try {
                val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (dl != null) {
                    File(dl, "tmteclas_crash.txt").writeText(trace)
                }
            } catch (_: Throwable) {}
        }
    }

    inline fun <T> run(
        context: Context? = null,
        tag: String = "SafeRun",
        fallback: T,
        block: () -> T
    ): T {
        return try {
            block()
        } catch (t: Throwable) {
            recordError(context, tag, t)
            fallback
        }
    }

    inline fun void(
        context: Context? = null,
        tag: String = "SafeVoid",
        block: () -> Unit
    ) {
        try {
            block()
        } catch (t: Throwable) {
            recordError(context, tag, t)
        }
    }
}

// --- In-app APK update controller ---

const val TMTECLAS_DIRECT_APK_URL = "https://github.com/Tiagoimpo/TMTeclas/releases/latest/download/TMTeclas.apk"

@Composable
fun DirectApkUpdateButton(
    apkUrl: String = TMTECLAS_DIRECT_APK_URL
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var latestVersion by remember { mutableStateOf<ApkUpdater.LatestVersion?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("") }
    var isChecking by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var waitingForPermission by remember { mutableStateOf(false) }

    fun installDownloadedApk() {
        val file = downloadedApk ?: return
        if (!ApkUpdater.hasInstallPermission(context)) {
            waitingForPermission = true
            updateStatus = "Download concluído. Permita a instalação para continuar."
            return
        }
        try {
            ApkUpdater.installApkFile(context, file)
            waitingForPermission = false
            showUpdateDialog = false
            updateStatus = "Instalador do Android aberto."
        } catch (t: Throwable) {
            if (!ApkUpdater.hasInstallPermission(context)) {
                waitingForPermission = true
                updateStatus = "O Android bloqueou a instalação. Toque em Permitir instalação."
            } else {
                updateStatus = "Não foi possível abrir o instalador: ${t.message ?: "erro desconhecido"}"
            }
        }
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (ApkUpdater.hasInstallPermission(context)) {
            installDownloadedApk()
        } else {
            updateStatus = "A permissão não foi ativada. Você pode tentar novamente."
            waitingForPermission = true
        }
    }

    fun checkUpdates(manual: Boolean) {
        if (isChecking) return
        isChecking = true
        if (manual) {
            showUpdateDialog = true
            updateStatus = "Verificando atualização..."
        }
        scope.launch {
            try {
                val latest = ApkUpdater.checkLatestVersion()
                latestVersion = latest
                if (latest != null) {
                    updateStatus = "Nova versão disponível: build ${latest.versionCode} (atual: build ${BuildConfig.VERSION_CODE})."
                    showUpdateDialog = true
                } else if (manual) {
                    updateStatus = "Já está na versão mais recente (build ${BuildConfig.VERSION_CODE})."
                    showUpdateDialog = true
                }
            } catch (t: Throwable) {
                Log.w("TMTECLAS_UPDATER", "Falha ao consultar atualização", t)
                if (manual) {
                    updateStatus = "Não foi possível verificar: ${t.message ?: "falha de rede"}"
                    showUpdateDialog = true
                }
            } finally {
                isChecking = false
            }
        }
    }

    fun startDownload() {
        val version = latestVersion ?: run {
            checkUpdates(true)
            return
        }
        downloadJob?.cancel()
        isDownloading = true
        progress = 0f
        downloadedApk = null
        waitingForPermission = false
        updateStatus = "Preparando download..."
        downloadJob = scope.launch {
            try {
                val file = ApkUpdater.downloadApk(context, version) { state ->
                    progress = state.fraction
                    updateStatus = if (state.totalBytes > 0L) {
                        "Baixando atualização... ${state.percent}%"
                    } else {
                        "Baixando atualização..."
                    }
                }
                downloadedApk = file
                progress = 1f
                isDownloading = false
                updateStatus = "Download concluído."
                if (ApkUpdater.hasInstallPermission(context)) {
                    installDownloadedApk()
                } else {
                    waitingForPermission = true
                    updateStatus = "Download concluído. O Android precisa permitir a instalação deste app."
                }
            } catch (cancelled: CancellationException) {
                isDownloading = false
                updateStatus = "Download cancelado."
            } catch (t: Throwable) {
                Log.e("TMTECLAS_UPDATER", "Falha no download/validação do APK", t)
                isDownloading = false
                downloadedApk = null
                updateStatus = "Falha no download: ${t.message ?: "erro desconhecido"}. Você pode tentar novamente."
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        isDownloading = false
        updateStatus = "Download cancelado."
    }

    LaunchedEffect(apkUrl) {
        checkUpdates(manual = false)
    }

    if (showUpdateDialog) {
        val currentBuild = BuildConfig.VERSION_CODE
        AlertDialog(
            onDismissRequest = {
                if (isDownloading) cancelDownload()
                showUpdateDialog = false
            },
            title = { Text(if (latestVersion != null) "Atualização disponível" else "Atualização do Teclas ao Senhor") },
            text = {
                Column {
                    if (latestVersion != null) {
                        Text("Build atual: $currentBuild  →  nova build: ${latestVersion!!.versionCode}")
                    } else {
                        Text("Build instalada: $currentBuild")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(updateStatus)
                    if (isDownloading) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (waitingForPermission) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("O arquivo já está baixado. Ao voltar das configurações, o instalador será aberto automaticamente se a permissão estiver ativa.")
                    }
                }
            },
            confirmButton = {
                when {
                    isChecking -> TextButton(onClick = {}, enabled = false) { Text("Verificando...") }
                    isDownloading -> TextButton(onClick = { cancelDownload() }) { Text("Cancelar") }
                    waitingForPermission -> TextButton(
                        onClick = {
                            if (ApkUpdater.hasInstallPermission(context)) installDownloadedApk()
                            else settingsLauncher.launch(ApkUpdater.unknownSourcesSettingsIntent(context))
                        }
                    ) { Text("Permitir instalação") }
                    downloadedApk != null -> TextButton(onClick = { installDownloadedApk() }) {
                        Text("Abrir instalador")
                    }
                    latestVersion != null -> TextButton(onClick = { startDownload() }) {
                        Text(if (updateStatus.startsWith("Falha no download")) "Tentar novamente" else "Baixar")
                    }
                    else -> TextButton(onClick = { checkUpdates(manual = true) }) { Text("Tentar novamente") }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (isDownloading) cancelDownload()
                    showUpdateDialog = false
                }) {
                    Text(if (isDownloading) "Cancelar download" else "Fechar")
                }
            }
        )
    }

    return { checkUpdates(manual = true) }
}

package com.tmteclas.app

import android.content.Context
import android.os.Environment
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appCtx = context.applicationContext ?: context
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            writeCrashReport(appCtx, "Thread=${thread.name}", throwable)
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun writeCrashReport(context: Context?, origin: String, throwable: Throwable) {
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val report = buildString {
            appendLine("=== TM TECLAS DIAGNOSTICO ($stamp) ===")
            appendLine("Origem: $origin")
            appendLine("Erro: ${throwable.javaClass.name}: ${throwable.message}")
            appendLine("--- StackTrace ---")
            appendLine(
                try {
                    throwable.stackTraceToString()
                } catch (_: Throwable) {
                    throwable.toString()
                }
            )
        }
        Log.e(TAG, report)
        if (context != null) {
            try {
                File(context.filesDir, "tmteclas_crash.txt").writeText(report)
            } catch (_: Throwable) {
            }
            try {
                val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (dl != null) {
                    File(dl, "TMTECLAS_ULTIMO_ERRO.txt").writeText(report)
                }
            } catch (_: Throwable) {
            }
        }
    }
}

// --- AudioBridgeGuard.kt ---
object AudioBridgeGuard {
    @Volatile var isNativeReady: Boolean = false
    @Volatile var lastError: String? = null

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

// --- DirectApkUpdateButton.kt ---
const val TMTECLAS_DIRECT_APK_URL = "https://github.com/Tiagoimpo/TMTeclas/releases/latest/download/TMTeclas.apk"

@Composable
fun DirectApkUpdateButton(
    apkUrl: String = TMTECLAS_DIRECT_APK_URL,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var latestVersion by remember { mutableStateOf<ApkUpdater.LatestVersion?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("") }
    var isDownloading by remember { mutableStateOf(false) }

    // Consulta uma vez a cada abertura do app. Se estiver atualizado, não exibe nada.
    LaunchedEffect(apkUrl) {
        try {
            val latest = ApkUpdater.checkLatestVersion()
            latestVersion = latest
            if (latest != null) {
                updateStatus = "Nova versão disponível: build ${latest.versionCode}."
                showUpdateDialog = true
            }
        } catch (t: Throwable) {
            Log.w("TMTECLAS_UPDATER", "Não foi possível consultar atualizações", t)
        }
    }

    if (showUpdateDialog) {
        val version = latestVersion
        AlertDialog(
            onDismissRequest = { if (!isDownloading) showUpdateDialog = false },
            title = { Text("Atualização disponível") },
            text = {
                Column {
                    Text(
                        if (version != null) {
                            "Foi encontrada a versão build ${version.versionCode}. A versão atual é build ${BuildConfig.VERSION_CODE}. Deseja baixar e instalar agora?"
                        } else {
                            "Deseja continuar a atualização do TMTeclas?"
                        }
                    )
                    if (updateStatus.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(updateStatus)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isDownloading,
                    onClick = {
                        isDownloading = true
                        updateStatus = "Preparando download..."
                        ApkUpdater.downloadAndInstall(
                            context = context,
                            apkUrl = apkUrl,
                            onStatus = { msg ->
                                updateStatus = msg
                                if (msg.contains("Abrindo instalador", ignoreCase = true)) {
                                    showUpdateDialog = false
                                    isDownloading = false
                                } else if (
                                    msg.startsWith("Erro", ignoreCase = true) ||
                                    msg.startsWith("Não foi possível", ignoreCase = true) ||
                                    msg.contains("Ative 'Instalar apps desconhecidos'", ignoreCase = true)
                                ) {
                                    isDownloading = false
                                }
                            }
                        )
                    }
                ) {
                    Text(if (isDownloading) "Baixando..." else "Instalar agora")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDownloading,
                    onClick = { showUpdateDialog = false }
                ) {
                    Text("Depois")
                }
            }
        )
    }
}

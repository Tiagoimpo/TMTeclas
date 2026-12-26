package com.tmteclas.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AppUpdateSettingsItem() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var showConfirmation by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var progressKnown by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var permissionRequired by remember { mutableStateOf(false) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    Button(
        onClick = {
            val existing = downloadedApk
            if (existing != null && existing.exists()) {
                try {
                    if (ApkUpdater.canInstallPackages(context)) ApkUpdater.installApk(context, existing)
                    else permissionRequired = true
                } catch (t: Throwable) {
                    status = "Não foi possível abrir o instalador: ${t.message ?: "erro desconhecido"}"
                }
            } else if (!checking && !downloading) {
                checking = true
                status = null
                scope.launch {
                    try {
                        update = ApkUpdater.checkForUpdate()
                        if (update == null) status = "Você já está na versão mais recente."
                        else showConfirmation = true
                    } catch (t: Throwable) {
                        status = when (t) {
                            is UpdateHttpException -> t.message ?: "Erro HTTP ao consultar atualizações."
                            is java.io.IOException -> "Sem conexão com o servidor de atualizações. Verifique a internet e tente novamente."
                            is UpdateManifestException -> "Erro no manifesto de atualização: ${t.message}"
                            else -> "Falha ao verificar atualização: ${t.message ?: "erro desconhecido"}"
                        }
                    } finally {
                        checking = false
                    }
                }
            }
        },
        enabled = !checking && !downloading,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            when {
                checking -> "Verificando atualização..."
                downloadedApk?.exists() == true -> "Instalar atualização"
                else -> "Atualizar app"
            }
        )
    }

    status?.let { message ->
        Text(message, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
    }

    if (showConfirmation && update != null) {
        AlertDialog(
            onDismissRequest = { showConfirmation = false },
            title = { Text("Atualização disponível") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Atual: ${BuildConfig.VERSION_NAME} (cód. ${BuildConfig.VERSION_CODE}) → Nova: ${update!!.versionName} (cód. ${update!!.versionCode})")
                    if (update!!.releaseNotes.isNotBlank()) Text(update!!.releaseNotes)
                    Text("O APK só será baixado após sua confirmação.")
                }
            },
            confirmButton = {
                Button(onClick = {
                    val selected = update ?: return@Button
                    showConfirmation = false
                    downloading = true
                    progress = 0f
                    progressKnown = false
                    downloadJob = scope.launch {
                        try {
                            downloadedApk = ApkUpdater.downloadApk(context, selected) { done, total ->
                                progressKnown = total > 0L
                                progress = if (total > 0L) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
                            }
                            status = "Download concluído. Pronto para instalar."
                            if (ApkUpdater.canInstallPackages(context)) {
                                ApkUpdater.installApk(context, downloadedApk!!)
                            } else {
                                permissionRequired = true
                            }
                        } catch (_: CancellationException) {
                            status = "Download cancelado."
                        } catch (t: Throwable) {
                            status = "Falha na atualização: ${t.message ?: "erro desconhecido"}"
                        } finally {
                            downloading = false
                            downloadJob = null
                        }
                    }
                }) { Text("ATUALIZAR AGORA") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showConfirmation = false }) { Text("CANCELAR") }
            }
        )
    }

    if (downloading) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Baixando atualização") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (progressKnown) "${(progress * 100).toInt()}% concluído" else "Recebendo APK...")
                    if (progressKnown) LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                    else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { downloadJob?.cancel() }) { Text("CANCELAR DOWNLOAD") }
            }
        )
    }

    if (permissionRequired) {
        AlertDialog(
            onDismissRequest = { permissionRequired = false },
            title = { Text("Permissão necessária") },
            text = { Text("Permita que o TM TECLAS instale aplicativos desconhecidos nas configurações do Android. Depois, volte ao app e toque em Instalar atualização.") },
            confirmButton = {
                Button(onClick = {
                    permissionRequired = false
                    ApkUpdater.openInstallPermissionSettings(context)
                }) { Text("ABRIR PERMISSÃO") }
            },
            dismissButton = {
                OutlinedButton(onClick = { permissionRequired = false }) { Text("AGORA NÃO") }
            }
        )
    }
}


/**
 * Consulta silenciosamente o manifesto ao iniciar a tela principal.
 * O diálogo só aparece quando há uma versão superior e não foi ignorada/adiada.
 */
@Composable
fun AppAutoUpdateChecker() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember(context) {
        context.getSharedPreferences("tm_teclas_updates", android.content.Context.MODE_PRIVATE)
    }
    var update by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var progressKnown by remember { mutableStateOf(false) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var showPermission by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        val nextAllowed = preferences.getLong("next_auto_check_at", 0L)
        if (now < nextAllowed) return@LaunchedEffect
        checking = true
        try {
            val latest = ApkUpdater.checkForUpdate()
            if (latest != null) {
                val ignoredCode = preferences.getInt("ignored_version_code", -1)
                if (ignoredCode != latest.versionCode) update = latest
            }
        } catch (_: Throwable) {
            // Falha de rede é silenciosa na abertura; o botão manual continua disponível.
        } finally {
            checking = false
        }
    }

    if (update != null && !downloading) {
        val latest = update!!
        AlertDialog(
            onDismissRequest = {
                preferences.edit().putLong("next_auto_check_at", System.currentTimeMillis() + 6L * 60L * 60L * 1000L).apply()
                update = null
            },
            title = { Text("Atualização disponível") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Atual: ${BuildConfig.VERSION_NAME} (cód. ${BuildConfig.VERSION_CODE}) → Nova: ${latest.versionName} (cód. ${latest.versionCode})")
                    if (latest.releaseNotes.isNotBlank()) Text(latest.releaseNotes)
                    Text("O APK só será baixado após tocar em Atualizar agora.")
                }
            },
            confirmButton = {
                Button(onClick = {
                    downloading = true
                    progress = 0f
                    progressKnown = false
                    downloadJob = scope.launch {
                        try {
                            val file = ApkUpdater.downloadApk(context, latest) { done, total ->
                                progressKnown = total > 0L
                                progress = if (total > 0L) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
                            }
                            downloadedApk = file
                            update = null
                            if (ApkUpdater.canInstallPackages(context)) {
                                ApkUpdater.installApk(context, file)
                            } else showPermission = true
                        } catch (_: CancellationException) {
                            status = "Download cancelado."
                        } catch (t: Throwable) {
                            status = "Falha no download: ${t.message ?: "erro desconhecido"}"
                        } finally {
                            downloading = false
                            downloadJob = null
                        }
                    }
                }) { Text("ATUALIZAR AGORA") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = {
                        preferences.edit().putLong("next_auto_check_at", System.currentTimeMillis() + 6L * 60L * 60L * 1000L).apply()
                        update = null
                    }) { Text("LEMBRAR DEPOIS") }
                    OutlinedButton(onClick = {
                        preferences.edit().putInt("ignored_version_code", latest.versionCode).apply()
                        update = null
                    }) { Text("IGNORAR") }
                }
            }
        )
    }

    if (downloading) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Baixando atualização") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (progressKnown) "${(progress * 100).toInt()}% concluído" else "Recebendo APK...")
                    if (progressKnown) LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
                    else LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {},
            dismissButton = { OutlinedButton(onClick = { downloadJob?.cancel() }) { Text("CANCELAR DOWNLOAD") } }
        )
    }

    if (showPermission) {
        AlertDialog(
            onDismissRequest = { showPermission = false },
            title = { Text("Permissão necessária") },
            text = { Text("Permita a instalação de apps desconhecidos para o TM TECLAS. Depois volte ao app e toque em instalar atualização.") },
            confirmButton = {
                Button(onClick = {
                    val apk = downloadedApk
                    if (apk != null && apk.exists() && ApkUpdater.canInstallPackages(context)) {
                        showPermission = false
                        ApkUpdater.installApk(context, apk)
                    } else {
                        showPermission = false
                        ApkUpdater.openInstallPermissionSettings(context)
                    }
                }) {
                    Text(if (ApkUpdater.canInstallPackages(context)) "INSTALAR AGORA" else "ABRIR PERMISSÃO")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showPermission = false }) { Text("AGORA NÃO") }
            }
        )
    }

    status?.let { Text(it) }
}

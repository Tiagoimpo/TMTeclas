package com.tmteclas.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

const val TMTECLAS_DIRECT_APK_URL = "https://SEU-LINK-DIRETO-AQUI/TMTeclas.apk"

@Composable
fun DirectApkUpdateButton(
    apkUrl: String = TMTECLAS_DIRECT_APK_URL,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf("") }

    Column(modifier = modifier) {
        Button(modifier = Modifier.expandOnPress(), onClick = {
                ApkUpdater.downloadAndInstall(
                    context = context,
                    apkUrl = apkUrl,
                    onStatus = { msg -> status = msg }
                )
            }
        ) {
            Text("Atualizar APK")
        }
        if (status.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = status)
        }
    }
}

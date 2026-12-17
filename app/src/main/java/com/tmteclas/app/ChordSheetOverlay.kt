package com.tmteclas.app

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ChordSheetOverlay(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentUrl by remember { mutableStateOf("https://www.cifraclub.com.br/") }
    var zoomPercent by remember { mutableStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0F14))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CIFRAS",
                color = Color(0xFF38BDF8),
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            )
            Spacer(Modifier.weight(1f))
            ActionChip("A-") {
                zoomPercent = (zoomPercent - 15).coerceAtLeast(70)
                webViewRef?.settings?.textZoom = zoomPercent
            }
            ActionChip("A+") {
                zoomPercent = (zoomPercent + 15).coerceAtLeast(70).coerceAtMost(200)
                webViewRef?.settings?.textZoom = zoomPercent
            }
            ActionChip("VOLTAR") {
                if (webViewRef?.canGoBack() == true) webViewRef?.goBack()
            }
            ActionChip("FECHAR") { onClose() }
        }

        Spacer(Modifier.height(8.dp))

        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(10.dp)),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.textZoom = zoomPercent
                    webViewClient = WebViewClient()
                    webChromeClient = WebChromeClient()
                    loadUrl(currentUrl)
                    webViewRef = this
                }
            },
            update = { view ->
                view.settings.textZoom = zoomPercent
            }
        )
    }
}

@Composable
private fun ActionChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1E293B))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

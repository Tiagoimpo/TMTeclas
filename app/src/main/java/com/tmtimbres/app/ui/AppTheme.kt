package com.tmtimbres.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.ui.graphics.Color

internal val AppBg = Color(0xFF050811)
internal val AppTopBar = Color(0xFF0B1120)
internal val AppScanBanner = Color(0xFF142238)
internal val AppWell = Color(0xFF070B14)
internal val AppBorder = Color(0xFF1E2B42)
internal val AppCyan = Color(0xFF00E5FF)
internal val AppAmber = Color(0xFFFFB300)
internal val AppGreen = Color(0xFF00E676)
internal val AppRedSoft = Color(0xFFFF6B6B)
internal val AppText = Color(0xFFF1F5F9)
internal val AppMuted = Color(0xFF64748B)
internal val AppInk = Color(0xFF050811)

internal fun Context.findActivity(): Activity? {
    var curr: Context? = this
    while (curr is ContextWrapper) {
        if (curr is Activity) return curr
        curr = curr.baseContext
    }
    return null
}

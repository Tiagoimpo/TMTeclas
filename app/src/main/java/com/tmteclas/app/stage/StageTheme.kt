package com.tmteclas.app.stage

import androidx.compose.ui.graphics.Color

enum class StageThemeType(val label: String) {
    CONSOLE_DARK("Console Digital Dark"),
    ANALOG_PRECISION("Mesa Analógica"),
    STUDIO_PRO("Estúdio Técnico Pro")
}

data class StageThemePalette(
    val type: StageThemeType,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val accentPrimary: Color,
    val accentActive: Color,
    val danger: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

object StageThemes {
    val consoleDark = StageThemePalette(
        type = StageThemeType.CONSOLE_DARK,
        background = Color(0xFF05070A),
        surface = Color(0xFF0D1117),
        surfaceElevated = Color(0xFF161B22),
        border = Color(0xFF26303D),
        accentPrimary = Color(0xFF00E5FF),   // Ciano elétrico
        accentActive = Color(0xFF00E676),    // Verde sinal
        danger = Color(0xFFFF3D57),          // Vermelho Panic
        textPrimary = Color(0xFFF0F6FC),
        textSecondary = Color(0xFF8B949E)
    )

    val analogPrecision = StageThemePalette(
        type = StageThemeType.ANALOG_PRECISION,
        background = Color(0xFF0E0D0C),
        surface = Color(0xFF1A1715),
        surfaceElevated = Color(0xFF26211D),
        border = Color(0xFF3E352D),
        accentPrimary = Color(0xFFFFA000),   // Âmbar quente
        accentActive = Color(0xFF8BC34A),    // Verde LED clássico
        danger = Color(0xFFE53935),          // Vermelho fosco
        textPrimary = Color(0xFFF5EFE6),
        textSecondary = Color(0xFFA89F91)
    )

    val studioPro = StageThemePalette(
        type = StageThemeType.STUDIO_PRO,
        background = Color(0xFF090E17),
        surface = Color(0xFF121A28),
        surfaceElevated = Color(0xFF1C273A),
        border = Color(0xFF2D3C54),
        accentPrimary = Color(0xFF38BDF8),   // Azul aço
        accentActive = Color(0xFF22C55E),    // Verde áudio pro
        danger = Color(0xFFEF4444),          // Vermelho corte
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF94A3B8)
    )

    fun byType(type: StageThemeType): StageThemePalette = when (type) {
        StageThemeType.CONSOLE_DARK -> consoleDark
        StageThemeType.ANALOG_PRECISION -> analogPrecision
        StageThemeType.STUDIO_PRO -> studioPro
    }
}

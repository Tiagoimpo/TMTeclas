package com.tmteclas.app.stage

import androidx.compose.ui.graphics.Color

enum class StageThemeType(val label: String) {
    CONSOLE_DARK("Console Digital Dark"),
    ANALOG_PRECISION("Mesa Analógica"),
    STUDIO_PRO("Estúdio Técnico Pro"),
    NEON_CYAN("Neon Ciano"),
    AMBER_STAGE("Palco Âmbar"),
    PURPLE_NIGHT("Noite Roxa"),
    OCEAN_BLUE("Oceano Azul"),
    MATRIX_GREEN("Matrix Verde"),
    CRIMSON_RED("Vermelho Crimson"),
    ICE_WHITE("Gelo Claro")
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
        background = Color(0xFF14191E),
        surface = Color(0xFF1E242B),
        surfaceElevated = Color(0xFF252D35),
        border = Color(0xFF3A4651),
        accentPrimary = Color(0xFF25B8E6),   // Indicadores ciano
        accentActive = Color(0xFF19C37D),    // Faders e estados ativos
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
        StageThemeType.NEON_CYAN -> consoleDark.copy(
            type = type, background = Color(0xFF020B12), surface = Color(0xFF071B27),
            surfaceElevated = Color(0xFF0D2A3A), border = Color(0xFF15536A),
            accentPrimary = Color(0xFF00F5FF), accentActive = Color(0xFF00E676)
        )
        StageThemeType.AMBER_STAGE -> analogPrecision.copy(
            type = type, background = Color(0xFF120B03), surface = Color(0xFF211407),
            surfaceElevated = Color(0xFF33200A), border = Color(0xFF66420F),
            accentPrimary = Color(0xFFFFB300), accentActive = Color(0xFFA3E635)
        )
        StageThemeType.PURPLE_NIGHT -> studioPro.copy(
            type = type, background = Color(0xFF0D0718), surface = Color(0xFF1A102B),
            surfaceElevated = Color(0xFF28183F), border = Color(0xFF51316F),
            accentPrimary = Color(0xFFC084FC), accentActive = Color(0xFF4ADE80)
        )
        StageThemeType.OCEAN_BLUE -> studioPro.copy(
            type = type, background = Color(0xFF04111D), surface = Color(0xFF0A2033),
            surfaceElevated = Color(0xFF12334D), border = Color(0xFF1D5274),
            accentPrimary = Color(0xFF38BDF8), accentActive = Color(0xFF2DD4BF)
        )
        StageThemeType.MATRIX_GREEN -> consoleDark.copy(
            type = type, background = Color(0xFF030B05), surface = Color(0xFF08170B),
            surfaceElevated = Color(0xFF102515), border = Color(0xFF245A30),
            accentPrimary = Color(0xFF4ADE80), accentActive = Color(0xFFA3E635)
        )
        StageThemeType.CRIMSON_RED -> consoleDark.copy(
            type = type, background = Color(0xFF120609), surface = Color(0xFF230C12),
            surfaceElevated = Color(0xFF35121C), border = Color(0xFF6B2638),
            accentPrimary = Color(0xFFFB7185), accentActive = Color(0xFFFBBF24)
        )
        StageThemeType.ICE_WHITE -> studioPro.copy(
            type = type, background = Color(0xFFEAF2F8), surface = Color(0xFFD8E5EF),
            surfaceElevated = Color(0xFFC5D7E5), border = Color(0xFF91AFC4),
            accentPrimary = Color(0xFF0369A1), accentActive = Color(0xFF15803D),
            textPrimary = Color(0xFF102334), textSecondary = Color(0xFF405B70),
            danger = Color(0xFFB91C1C)
        )
    }
}

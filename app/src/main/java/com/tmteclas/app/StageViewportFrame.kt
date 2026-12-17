package com.tmteclas.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Moldura mestra do TM Teclas: centraliza e encaixa todas as zonas do palco
 * dentro da área útil real do celular (retrato ou paisagem), respeitando notch
 * e barras do sistema sem estourar para cima nem para baixo.
 */
@Composable
fun StageViewportFrame(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = 960.dp,
    topBar: @Composable () -> Unit,
    channelsStrip: @Composable (Modifier) -> Unit,
    modeToolbar: @Composable () -> Unit,
    performanceArea: @Composable (Modifier) -> Unit,
    overlays: @Composable BoxScope.() -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF05080D))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            val isLandscape = maxWidth > maxHeight
            val stripHeight = if (isLandscape) 128.dp else (maxHeight * 0.27f).coerceIn(148.dp, 230.dp)
            val sectionGap = if (isLandscape) 6.dp else 8.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF080D14))
                    .border(1.dp, Color(0xFF162030), RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(sectionGap),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    topBar()
                }

                channelsStrip(
                    Modifier
                        .fillMaxWidth()
                        .height(stripHeight)
                )

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    modeToolbar()
                }

                performanceArea(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                )
            }
        }

        overlays()
    }
}

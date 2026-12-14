package com.tmtimbres.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun QuickMenuOverlay(
    activeTab: Int,
    freeAllSidesMode: Boolean,
    audioMidiConfirmed: Boolean,
    visibleFaders: Int,
    totalLayers: Int,
    onSelectTab: (Int) -> Unit,
    onToggleOrientation: () -> Unit,
    onOpenAudioMidi: () -> Unit,
    onUpdateFaderCount: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC050811))
            .clickable { onDismiss() }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AppTopBar)
                .border(1.2.dp, AppCyan, RoundedCornerShape(12.dp))
                .clickable(enabled = false) {}
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MENUS DO APP",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = AppCyan
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AppWell)
                        .border(1.dp, AppRedSoft, RoundedCornerShape(6.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "FECHAR",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = AppRedSoft
                    )
                }
            }

            Text(
                text = "TELAS",
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = AppMuted
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to "FADERS",
                    2 to "PIANO",
                    1 to "SETUPS",
                    3 to "Apenas YouTube"
                ).forEach { (tabIdx, tabTitle) ->
                    val selected = activeTab == tabIdx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) AppCyan else AppWell)
                            .border(1.dp, if (selected) AppCyan else AppBorder, RoundedCornerShape(8.dp))
                            .clickable {
                                onSelectTab(tabIdx)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = tabTitle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = if (selected) AppInk else AppText
                        )
                    }
                }
            }

            Text(
                text = "CONTROLES RÁPIDOS",
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = AppMuted
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (freeAllSidesMode) AppAmber else AppWell)
                        .border(1.dp, if (freeAllSidesMode) AppAmber else AppCyan, RoundedCornerShape(8.dp))
                        .clickable {
                            onToggleOrientation()
                            onDismiss()
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (freeAllSidesMode) "GIRAR: 4 LADOS" else "GIRAR: EM PÉ",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = if (freeAllSidesMode) AppInk else AppCyan
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppWell)
                        .border(1.dp, if (audioMidiConfirmed) AppGreen else AppCyan, RoundedCornerShape(8.dp))
                        .clickable {
                            onDismiss()
                            onOpenAudioMidi()
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (audioMidiConfirmed) "ÁUDIO & MIDI OK" else "ÁUDIO & MIDI",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = if (audioMidiConfirmed) AppGreen else AppCyan
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppWell)
                        .border(1.dp, AppBorder, RoundedCornerShape(8.dp))
                        .clickable { onUpdateFaderCount(visibleFaders - 1) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text("x", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace, color = AppRedSoft)
                }

                Text(
                    text = "$visibleFaders/$totalLayers",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = AppText
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppWell)
                        .border(1.dp, AppGreen, RoundedCornerShape(8.dp))
                        .clickable { onUpdateFaderCount(visibleFaders + 1) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text("+", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace, color = AppGreen)
                }
            }
        }
    }
}

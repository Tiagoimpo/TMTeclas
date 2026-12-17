package com.tmteclas.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class KeyboardVisualStyle(
    val roundedKeys: Boolean = true,
    val showSecondKeyboard: Boolean = false,
    val accentColor: Color = Color(0xFF22D3EE)
)

@Composable
fun AlignedKeyboardPair(
    startNote: Int,
    whiteKeyCount: Int,
    secondStartNote: Int,
    activeNotes: Set<Int>,
    style: KeyboardVisualStyle,
    onNoteOn: (Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val gapDp = if (style.roundedKeys) 2.dp else 1.dp
    val outerShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(Color(0xFF070B11))
            .border(1.dp, Color(0xFF1E293B), outerShape)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(if (style.showSecondKeyboard) 8.dp else 0.dp)
    ) {
        AlignedSingleKeyboard(
            startNote = startNote,
            whiteKeyCount = whiteKeyCount,
            activeNotes = activeNotes,
            roundedKeys = style.roundedKeys,
            accentColor = style.accentColor,
            keyGap = gapDp,
            onNoteOn = onNoteOn,
            onNoteOff = onNoteOff,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        if (style.showSecondKeyboard) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(style.accentColor.copy(alpha = 0.55f))
            )

            AlignedSingleKeyboard(
                startNote = secondStartNote,
                whiteKeyCount = whiteKeyCount,
                activeNotes = activeNotes,
                roundedKeys = style.roundedKeys,
                accentColor = style.accentColor.copy(alpha = 0.85f),
                keyGap = gapDp,
                onNoteOn = onNoteOn,
                onNoteOff = onNoteOff,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

@Composable
private fun AlignedSingleKeyboard(
    startNote: Int,
    whiteKeyCount: Int,
    activeNotes: Set<Int>,
    roundedKeys: Boolean,
    accentColor: Color,
    keyGap: Dp,
    onNoteOn: (Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val whiteNotes = remember(startNote, whiteKeyCount) {
        buildWhiteNotes(startNote, whiteKeyCount.coerceIn(7, 28))
    }

    val whiteShape = if (roundedKeys) {
        RoundedCornerShape(bottomStart = 9.dp, bottomEnd = 9.dp, topStart = 3.dp, topEnd = 3.dp)
    } else {
        RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)
    }

    val blackShape = if (roundedKeys) {
        RoundedCornerShape(bottomStart = 7.dp, bottomEnd = 7.dp)
    } else {
        RoundedCornerShape(bottomStart = 2.dp, bottomEnd = 2.dp)
    }

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0C121B))
    ) {
        val count = whiteNotes.size.coerceAtLeast(1)
        val totalGap = keyGap * (count - 1)
        val whiteWidth = ((maxWidth - totalGap) / count).coerceAtLeast(18.dp)
        val blackWidth = (whiteWidth * 0.62f).coerceAtLeast(12.dp)

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(keyGap)
        ) {
            whiteNotes.forEach { midi ->
                val isPressed = midi in activeNotes
                val noteLabel = formatOctaveLabel(midi)
                Box(
                    modifier = Modifier
                        .width(whiteWidth)
                        .fillMaxHeight()
                        .clip(whiteShape)
                        .background(
                            if (isPressed) {
                                Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.35f), accentColor))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0)))
                            }
                        )
                        .border(
                            width = if (isPressed) 1.5.dp else 0.5.dp,
                            color = if (isPressed) accentColor else Color(0xFF94A3B8),
                            shape = whiteShape
                        )
                        .pointerInput(midi) {
                            detectTapGestures(
                                onPress = {
                                    onNoteOn(midi)
                                    try {
                                        tryAwaitRelease()
                                    } finally {
                                        onNoteOff(midi)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (noteLabel != null && whiteWidth >= 24.dp) {
                        Text(
                            text = noteLabel,
                            color = if (isPressed) Color(0xFF05080D) else Color(0xFF475569),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }
            }
        }

        // Teclas pretas alinhadas exatamente entre as brancas adjacentes
        for (i in 0 until count - 1) {
            val leftMidi = whiteNotes[i]
            val rightMidi = whiteNotes[i + 1]
            if (rightMidi - leftMidi == 2) {
                val blackMidi = leftMidi + 1
                val isPressed = blackMidi in activeNotes
                val boundaryX = (whiteWidth + keyGap) * (i + 1) - (keyGap / 2f)
                val blackOffsetX = (boundaryX - (blackWidth / 2f)).coerceAtLeast(0.dp)

                Box(
                    modifier = Modifier
                        .offset(x = blackOffsetX)
                        .width(blackWidth)
                        .fillMaxHeight(0.60f)
                        .clip(blackShape)
                        .background(
                            if (isPressed) {
                                Brush.verticalGradient(listOf(accentColor, accentColor.copy(alpha = 0.7f)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF06090F)))
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isPressed) Color.White else Color(0xFF334155),
                            shape = blackShape
                        )
                        .pointerInput(blackMidi) {
                            detectTapGestures(
                                onPress = {
                                    onNoteOn(blackMidi)
                                    try {
                                        tryAwaitRelease()
                                    } finally {
                                        onNoteOff(blackMidi)
                                    }
                                }
                            )
                        }
                )
            }
        }
    }
}

private fun buildWhiteNotes(startNote: Int, whiteKeyCount: Int): List<Int> {
    val result = ArrayList<Int>(whiteKeyCount)
    var current = startNote.coerceIn(12, 108)
    while (!isWhiteMidi(current)) current++
    while (result.size < whiteKeyCount && current <= 120) {
        if (isWhiteMidi(current)) result.add(current)
        current++
    }
    return result
}

private fun isWhiteMidi(midi: Int): Boolean = when (midi % 12) {
    0, 2, 4, 5, 7, 9, 11 -> true
    else -> false
}

private fun formatOctaveLabel(midi: Int): String? {
    if (midi % 12 != 0) return null
    val octave = (midi / 12) - 1
    return "C$octave"
}

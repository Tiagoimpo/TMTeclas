package com.tmteclas.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class PianoKeySpec(
    val midiNote: Int,
    val label: String,
    val isBlack: Boolean,
    val whiteIndexBefore: Int
)

private fun buildOctaveSpecs(startMidi: Int): List<PianoKeySpec> {
    val noteNames = listOf(
        "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"
    )
    val specs = mutableListOf<PianoKeySpec>()
    var whiteCount = 0
    for (i in 0 until 12) {
        val midi = (startMidi + i).coerceIn(0, 127)
        val name = noteNames[midi % 12]
        val octave = (midi / 12) - 1
        val isBlack = name.contains("#")
        if (!isBlack) {
            specs.add(
                PianoKeySpec(
                    midiNote = midi,
                    label = "$name$octave",
                    isBlack = false,
                    whiteIndexBefore = whiteCount
                )
            )
            whiteCount++
        } else {
            specs.add(
                PianoKeySpec(
                    midiNote = midi,
                    label = "$name$octave",
                    isBlack = true,
                    whiteIndexBefore = whiteCount
                )
            )
        }
    }
    return specs
}

@Composable
fun KeyboardPadUi(
    modifier: Modifier = Modifier,
    defaultOctaveStart: Int = 60,
    defaultVelocity: Int = 100,
    onNoteOn: (note: Int, velocity: Int) -> Unit,
    onNoteOff: (note: Int) -> Unit
) {
    var baseNote by remember { mutableIntStateOf(defaultOctaveStart.coerceIn(12, 96)) }
    var activeNote by remember { mutableStateOf<Int?>(null) }

    val keys = remember(baseNote) { buildOctaveSpecs(baseNote) }
    val whiteKeys = remember(keys) { keys.filter { !it.isBlack } }
    val blackKeys = remember(keys) { keys.filter { it.isBlack } }

    val whiteKeyWidth = 54.dp
    val blackKeyWidth = 34.dp
    val keyboardHeight = 175.dp

    fun releaseCurrentNote() {
        val current = activeNote ?: return
        activeNote = null
        onNoteOff(current)
    }

    fun pressNote(midiNote: Int) {
        if (activeNote != null && activeNote != midiNote) {
            onNoteOff(activeNote!!)
        }
        activeNote = midiNote
        onNoteOn(midiNote, defaultVelocity)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF101216), RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFF262B34), RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TECLADO • MIDI ${baseNote}..${(baseNote + 11).coerceAtMost(127)}",
                color = Color(0xFFE6EAF0),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = Color(0xFF1C212B),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            releaseCurrentNote()
                            baseNote = (baseNote - 12).coerceAtLeast(12)
                        }
                ) {
                    Text(
                        text = "-1 OIT",
                        color = Color(0xFFCFD6E2),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    color = Color(0xFF1C212B),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            releaseCurrentNote()
                            baseNote = (baseNote + 12).coerceAtMost(96)
                        }
                ) {
                    Text(
                        text = "+1 OIT",
                        color = Color(0xFFCFD6E2),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(keyboardHeight)
                .horizontalScroll(rememberScrollState())
        ) {
            Row(modifier = Modifier.fillMaxHeight()) {
                whiteKeys.forEach { key ->
                    val isPressed = activeNote == key.midiNote
                    Box(
                        modifier = Modifier
                            .width(whiteKeyWidth)
                            .fillMaxHeight()
                            .padding(horizontal = 1.dp)
                            .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
                            .background(if (isPressed) Color(0xFF7CC4FA) else Color(0xFFF4F6F9))
                            .border(
                                width = 1.dp,
                                color = Color(0xFF1A1D24),
                                shape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)
                            )
                            .clickable {
                                if (isPressed) {
                                    releaseCurrentNote()
                                } else {
                                    pressNote(key.midiNote)
                                }
                            },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = key.label,
                            color = Color(0xFF15181E),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
            }

            blackKeys.forEach { key ->
                val isPressed = activeNote == key.midiNote
                val leftOffset = (whiteKeyWidth * key.whiteIndexBefore) - (blackKeyWidth / 2)
                Box(
                    modifier = Modifier
                        .offset(x = leftOffset)
                        .width(blackKeyWidth)
                        .height(keyboardHeight * 0.62f)
                        .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                        .background(if (isPressed) Color(0xFF3B82F6) else Color(0xFF1B1F27))
                        .border(
                            width = 1.dp,
                            color = Color(0xFF0A0C0F),
                            shape = RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
                        )
                        .clickable {
                            if (isPressed) {
                                releaseCurrentNote()
                            } else {
                                pressNote(key.midiNote)
                            }
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = key.label,
                        color = Color(0xFFE5E7EB),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }
        }
    }
}

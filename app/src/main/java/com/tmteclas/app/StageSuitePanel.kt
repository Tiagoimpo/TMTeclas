package com.tmteclas.app

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StageSuitePanel(
    state: StageSuiteState,
    onStateChange: (StageSuiteState) -> Unit,
    onPanicTrigger: (fadeMs: Int) -> Unit,
    onApplyTranspose: (semitones: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context: Context = LocalContext.current
    var tapHistory by remember { mutableStateOf<List<Long>>(emptyList()) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        tonalElevation = 2.dp,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Linha 1: Acorde/Tom em destaque + Transposicao + Panico
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ACORDE / TOM: ${state.chordDisplay} (${state.songKey})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Transp: ${if (state.transposeSemitones >= 0) "+${state.transposeSemitones}" else "${state.transposeSemitones}"} st | ${state.audioDiagnostics.estimatedLatencyMs} ms",
                        fontSize = 12.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            val next = (state.transposeSemitones - 1).coerceIn(-12, 12)
                            onApplyTranspose(next)
                            val updated = state.copy(transposeSemitones = next)
                            StageFeaturesStore.saveState(context, updated)
                            onStateChange(updated)
                        }
                    ) { Text("-1") }

                    OutlinedButton(
                        onClick = {
                            val next = (state.transposeSemitones + 1).coerceIn(-12, 12)
                            onApplyTranspose(next)
                            val updated = state.copy(transposeSemitones = next)
                            StageFeaturesStore.saveState(context, updated)
                            onStateChange(updated)
                        }
                    ) { Text("+1") }

                    Button(modifier = Modifier.expandOnPress(), onClick = { onPanicTrigger(state.panicFadeMs) }
                    ) { Text("PANICO") }
                }
            }

            // Linha 2: Cenas / Setlist com 1 toque
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.scenes, key = { it.id }) { scene ->
                    val selected = scene.id == state.activeSceneId
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onApplyTranspose(scene.transposeSemitones)
                            val updated = state.copy(
                                activeSceneId = scene.id,
                                songKey = scene.songKey,
                                transposeSemitones = scene.transposeSemitones,
                                bpm = scene.bpm
                            )
                            StageFeaturesStore.saveState(context, updated)
                            onStateChange(updated)
                        },
                        label = { Text("${scene.name} (${scene.bpm})") }
                    )
                }
            }

            // Linha 3: BPM + Tap Tempo + Metronomo + Iluminacao
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val (newBpm, taps) = StageFeaturesStore.computeTapBpm(
                            previousTaps = tapHistory,
                            nowMs = System.currentTimeMillis(),
                            currentBpm = state.bpm
                        )
                        tapHistory = taps
                        val updated = state.copy(bpm = newBpm)
                        StageFeaturesStore.saveState(context, updated)
                        onStateChange(updated)
                    }
                ) { Text("TAP ${state.bpm}") }

                FilterChip(
                    selected = state.metronomeEnabled,
                    onClick = {
                        val updated = state.copy(metronomeEnabled = !state.metronomeEnabled)
                        StageFeaturesStore.saveState(context, updated)
                        onStateChange(updated)
                    },
                    label = { Text("CLICK") }
                )

                OutlinedButton(
                    onClick = {
                        val profiles = LightingProfile.entries
                        val nextIdx = (profiles.indexOf(state.lightingProfile) + 1) % profiles.size
                        val updated = state.copy(lightingProfile = profiles[nextIdx])
                        StageFeaturesStore.saveState(context, updated)
                        onStateChange(updated)
                    }
                ) { Text(state.lightingProfile.label) }
            }

            // Linha 4: Gravacao rapida WAV + Backup JSON
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (!state.isRecordingIdea) {
                            val targetFile = StageFeaturesStore.createRecordingTargetFile(context)
                            val updated = state.copy(
                                isRecordingIdea = true,
                                lastRecordingPath = targetFile.absolutePath
                            )
                            StageFeaturesStore.saveState(context, updated)
                            onStateChange(updated)
                            Toast.makeText(context, "REC iniciado: ${targetFile.name}", Toast.LENGTH_SHORT).show()
                        } else {
                            val updated = state.copy(isRecordingIdea = false)
                            StageFeaturesStore.saveState(context, updated)
                            onStateChange(updated)
                            Toast.makeText(context, "REC salvo", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) { Text(if (state.isRecordingIdea) "PARAR REC" else "REC IDEIA") }

                OutlinedButton(
                    onClick = {
                        val backup = StageFeaturesStore.exportBackupFile(context, state)
                        Toast.makeText(context, "Backup: ${backup.name}", Toast.LENGTH_SHORT).show()
                    }
                ) { Text("BACKUP") }
            }
        }
    }
}

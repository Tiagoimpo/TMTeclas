package com.tmtimbres.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var statusText by remember { mutableStateOf("Iniciando...") }
                    var volume by remember { mutableFloatStateOf(0.85f) }
                    var reverbMix by remember { mutableFloatStateOf(0.25f) }
                    var activeVoices by remember { mutableIntStateOf(0) }

                    LaunchedEffect(Unit) {
                        if (NativeEngineBridge.isLibraryLoaded()) {
                            val ok = NativeEngineBridge.nativeInit()
                            if (ok) {
                                NativeEngineBridge.nativeSetMasterVolume(volume)
                                NativeEngineBridge.nativeSetReverbMix(reverbMix)
                                NativeEngineBridge.nativeSetEq(2.0f, 1.0f, 2.5f)
                                statusText = "Motor modular ativo (64 vozes + EQ + Reverb)"
                            } else {
                                statusText = "Falha ao iniciar stream Oboe"
                            }
                        } else {
                            statusText = "Falha ao carregar biblioteca nativa"
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "TM Teclas",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Vol: ${(volume * 100).toInt()}% | Rev: ${(reverbMix * 100).toInt()}% | Vozes: $activeVoices",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row {
                            Button(
                                onClick = {
                                    NativeEngineBridge.nativeNoteOn(60, 0.85f, 0)
                                    activeVoices = NativeEngineBridge.nativeGetActiveVoiceCount()
                                }
                            ) {
                                Text("Nota C4 On")
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = {
                                    NativeEngineBridge.nativeNoteOff(60)
                                    activeVoices = NativeEngineBridge.nativeGetActiveVoiceCount()
                                }
                            ) {
                                Text("Nota C4 Off")
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row {
                            Button(
                                onClick = {
                                    volume = (volume - 0.1f).coerceIn(0f, 1f)
                                    NativeEngineBridge.nativeSetMasterVolume(volume)
                                }
                            ) {
                                Text("Vol -")
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = {
                                    volume = (volume + 0.1f).coerceIn(0f, 1f)
                                    NativeEngineBridge.nativeSetMasterVolume(volume)
                                }
                            ) {
                                Text("Vol +")
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row {
                            Button(
                                onClick = {
                                    reverbMix = (reverbMix - 0.1f).coerceIn(0f, 1f)
                                    NativeEngineBridge.nativeSetReverbMix(reverbMix)
                                }
                            ) {
                                Text("Reverb -")
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = {
                                    reverbMix = (reverbMix + 0.1f).coerceIn(0f, 1f)
                                    NativeEngineBridge.nativeSetReverbMix(reverbMix)
                                }
                            ) {
                                Text("Reverb +")
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (NativeEngineBridge.isLibraryLoaded()) {
            NativeEngineBridge.nativeRelease()
        }
        super.onDestroy()
    }
}

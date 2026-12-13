package com.tmteclas.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object AudioBridge {
    init {
        System.loadLibrary("tmteclas_audio")
    }

    external fun nativeStart(bufferFrames: Int): Boolean
    external fun nativeStop()
    external fun nativeNoteOn(channel: Int, note: Int, velocity: Int)
    external fun nativeNoteOff(channel: Int, note: Int)
    external fun nativeSetSustain(down: Boolean)
    external fun nativeAllNotesOff()
    external fun nativeSetLayerVolume(slot: Int, volume: Float)
    external fun nativeSetLayerMute(slot: Int, muted: Boolean)
    external fun nativeSetLayerRange(slot: Int, keyMin: Int, keyMax: Int)
    external fun nativeSetLayerTranspose(slot: Int, semitones: Int)
    external fun nativeSetLayerSoundPath(slot: Int, path: String)
    external fun nativeSetMasterVolume(volume: Float)
}

class MainActivity : ComponentActivity() {
    private var midiManager: MidiControllerManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val started = AudioBridge.nativeStart(128)

        var statusCallback: ((String) -> Unit)? = null
        var ccCallback: ((Int, Int) -> Unit)? = null

        midiManager = MidiControllerManager(
            context = this,
            onControllerStatusChange = { msg -> statusCallback?.invoke(msg) },
            onCcEvent = { cc, valInt -> ccCallback?.invoke(cc, valInt) }
        ).also { it.startScanning() }

        setContent {
            var midiStatus by remember { mutableStateOf("A aguardar controlador MIDI...") }
            var lastCcText by remember { mutableStateOf("CC: --") }

            statusCallback = { midiStatus = it }
            ccCallback = { cc, valInt -> lastCcText = "CC $cc: $valInt" }

            TMTeclasCoreScreen(
                engineStarted = started,
                midiStatus = midiStatus,
                lastCcText = lastCcText
            )
        }
    }

    override fun onDestroy() {
        midiManager?.stop()
        AudioBridge.nativeStop()
        super.onDestroy()
    }
}

@Composable
fun TMTeclasCoreScreen(
    engineStarted: Boolean,
    midiStatus: String,
    lastCcText: String
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D12)),
        color = Color(0xFF0A0D12)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "TM TECLAS",
                color = Color(0xFF00E5FF),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineLarge
            )
            Text(
                text = if (engineStarted) {
                    "Motor de Áudio Oboe Ativo • 8 Camadas Prontas"
                } else {
                    "A aguardar inicialização do motor de áudio"
                },
                color = Color(0xFFE0E6ED),
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = midiStatus,
                color = Color(0xFF7AE582),
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                text = lastCcText,
                color = Color(0xFF9AA5B1),
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

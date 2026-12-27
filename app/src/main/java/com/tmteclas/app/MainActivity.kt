package com.tmteclas.app

import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Volatile var cleanToneImportEnabled: Boolean = true

fun clearResidualTailBeforeToneChange() {
    if (!cleanToneImportEnabled) return
    safeAudio {
        AudioBridge.nativeSetSustain(false)
        AudioBridge.nativeAllNotesOff()
    }
}

object AudioBridge {
    val nativeLoaded: Boolean
        get() = AudioBridgeGuard.ensureLoaded("tmteclas_audio")

    init {
        AudioBridgeGuard.ensureLoaded("tmteclas_audio")
    }

    external fun nativeStartEngine()
    external fun nativeStopEngine()
    external fun nativeNoteOn(slot: Int, note: Int, velocity: Int)
    external fun nativeNoteOff(slot: Int, note: Int)
    external fun nativeAllNotesOff()
    external fun nativeSetSustain(down: Boolean)
    external fun nativeSetLayerSustain(slot: Int, down: Boolean)
    external fun nativeSetLayerPitchBend(slot: Int, semitones: Float)
    external fun nativeSetLayerControlChange(slot: Int, controller: Int, value: Int)
    external fun nativeAllNotesOffLayer(slot: Int)
    external fun nativeSetPitchBend(semitones: Float)
    external fun nativeMidiControlChange(controller: Int, value: Int)
    external fun nativeSetLayerEnabled(slot: Int, enabled: Boolean)
    external fun nativeSetLayerVolume(slot: Int, volume: Float)
    external fun nativeSetLayerPan(slot: Int, pan: Float)
    external fun nativeSetLayerTranspose(slot: Int, semitones: Int)
    external fun nativeSetLayerGlide(slot: Int, enabled: Boolean, glideTimeMs: Float)
    external fun nativeSetLayerPreset(slot: Int, presetIndex: Int)
    external fun nativeSetLayerPresetWithBank(slot: Int, bank: Int, presetIndex: Int)
    external fun nativeSetLayerPresetIndex(slot: Int, presetIndex: Int)
    external fun nativeInspectSoundFontPresets(path: String): String
    external fun nativeSetLayerSoundPath(slot: Int, path: String)
    external fun nativeSetMasterVolume(volume: Float)
}

private inline fun safeAudio(block: () -> Unit) {
    if (!AudioBridgeGuard.ensureLoaded("tmteclas_audio")) return
    try {
        block()
    } catch (t: Throwable) {
        val msg = "${t::class.simpleName}: ${t.message ?: "erro nativo"}"
        AudioBridgeGuard.lastError = msg
        android.util.Log.e("TMTECLAS_AUDIO_ERR", msg, t)
    }
}

class MainActivity : ComponentActivity() {
    private var focusRequest: AudioFocusRequest? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // TMTECLAS_GLOBAL_CRASH_HOOK
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            recordAndShowCrash(throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }

        AppCrashHandler.install(this)
        super.onCreate(savedInstanceState)
        try {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } catch (_: Throwable) {
        }

        requestPlaybackFocus()
        safeAudio { AudioBridge.nativeStartEngine() }

        // TMTECLAS_SETCONTENT_GUARD
        try {
            setContent {
                // TMTECLAS_DIRECT_UPDATE_BTN
                DirectApkUpdateButton()
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val midiChannelPrefs = remember(context) { context.getSharedPreferences("tmteclas_midi_channels", android.content.Context.MODE_PRIVATE) }

                val layers = remember {
                    mutableStateListOf<LayerUiState>().apply {
                        for (i in 0 until 8) {
                            add(
                                LayerUiState(
                                    index = i,
                                    title = "SLOT ${i + 1}",
                                    soundName = "Sem timbre",
                                    soundPath = "",
                                    isEnabled = false,
                                    volume = if (i == 0) 1.0f else 0.85f,
                                    pan = 0.0f,
                                    transposeSemitones = 0,
                                    midiChannel = midiChannelPrefs.getInt("part_$i", i).coerceIn(0, 15)
                                )
                            )
                        }
                    }
                }

                var selectedSlot by remember { mutableIntStateOf(0) }
                // Guarda o PART de origem para o Note Off não depender do slot atualmente selecionado.
                val activeQuickPadSlots = remember { mutableMapOf<Int, MutableList<Int>>() }
                val activeQuickPadChannels = remember { mutableMapOf<Int, MutableList<Int>>() }
                val activeMidiInputSlots = remember { mutableMapOf<Pair<Int, Int>, MutableList<List<Int>>>() }
                // Tracks held MIDI-note sustain mappings independently from CC sustain.
                val activeMidiMappedSustainSlots = remember { mutableMapOf<Pair<Int, Int>, MutableList<Int>>() }
                val activeMidiMappedSustainCounts = remember { IntArray(8) }
                val activeMidiCcSustainSlots = remember { BooleanArray(8) }
                var masterVolume by remember { mutableFloatStateOf(0.95f) }
                var midiStatus by remember { mutableStateOf("Controlador MIDI desconectado") }
                var lastMidiSummary by remember { mutableStateOf("Aguardando tecla/fader/pedal...") }
                var lastMidiEvent by remember { mutableStateOf<LastMidiEvent?>(null) }
                val midiBankMsb = remember { IntArray(8) }
                val midiBankLsb = remember { IntArray(8) }

                var midiLearnArmed by remember { mutableStateOf(false) }
                var learnTargetAction by remember { mutableStateOf("SLOT_VOL") }
                var learnTargetSlot by remember { mutableIntStateOf(0) }

                val toneLibrary = remember { mutableStateListOf<ImportedToneItem>() }
                val midiRules = remember { mutableStateListOf<MidiMappingRule>() }
                var importProgress by remember { mutableStateOf(ImportProgressState()) }
                var freePackStatus by remember { mutableStateOf("Pronto para baixar • pacote gratuito") }

                LaunchedEffect(Unit) {
                    toneLibrary.clear()
                    toneLibrary.addAll(SoundBankLoader.loadSavedTones(context))
                    midiRules.clear()
                    midiRules.addAll(SoundBankLoader.loadMidiMappings(context))

                    safeAudio { AudioBridge.nativeStartEngine() }
                    safeAudio { AudioBridge.nativeSetMasterVolume(masterVolume) }
                    for (layer in layers) {
                        safeAudio { AudioBridge.nativeSetLayerEnabled(layer.index, layer.isEnabled) }
                        safeAudio { AudioBridge.nativeSetLayerVolume(layer.index, layer.volume) }
                        safeAudio { AudioBridge.nativeSetLayerPan(layer.index, layer.pan) }
                        safeAudio { AudioBridge.nativeSetLayerTranspose(layer.index, layer.transposeSemitones) }
                        safeAudio { AudioBridge.nativeSetLayerSoundPath(layer.index, layer.soundPath) }
                    }
                }

                fun applyToneToSlot(slotIndex: Int, tone: ImportedToneItem?) {
                    if (slotIndex !in 0..7) return
                    if (tone == null) {
                        layers[slotIndex] = layers[slotIndex].copy(
                            soundName = "Sem timbre",
                            soundPath = "",
                            isEnabled = false
                        )
                        safeAudio { AudioBridge.nativeSetLayerEnabled(slotIndex, false) }
                        scope.launch(kotlinx.coroutines.Dispatchers.IO) { safeAudio { AudioBridge.nativeSetLayerSoundPath(slotIndex, "") } }
                        return
                    }
                    layers[slotIndex] = layers[slotIndex].copy(
                        soundName = "${tone.displayName} • ${tone.presetName.ifBlank { "Preset ${tone.presetNumber + 1}" }}",
                        soundPath = tone.internalPath,
                        presetBank = tone.presetBank,
                        presetNumber = tone.presetNumber,
                        presetIndex = tone.presetIndex,
                        isEnabled = true
                    )
                    safeAudio { AudioBridge.nativeSetLayerEnabled(slotIndex, true) }
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        safeAudio { AudioBridge.nativeSetLayerSoundPath(slotIndex, tone.internalPath) }
                        if (tone.format.equals("SF2", ignoreCase = true)) safeAudio { AudioBridge.nativeSetLayerPresetIndex(slotIndex, tone.presetIndex) }
                    }
                }

                fun clearMidiSustainTrackingForSlot(slot: Int) {
                    if (slot !in 0..7) return
                    activeMidiCcSustainSlots[slot] = false
                    activeMidiMappedSustainCounts[slot] = 0
                    activeMidiMappedSustainSlots.entries.toList().forEach { entry ->
                        entry.value.removeAll { it == slot }
                        if (entry.value.isEmpty()) activeMidiMappedSustainSlots.remove(entry.key)
                    }
                }

                fun clearMidiPerformanceState() {
                    activeMidiInputSlots.clear()
                    activeMidiMappedSustainSlots.clear()
                    activeMidiMappedSustainCounts.fill(0)
                    activeMidiCcSustainSlots.fill(false)
                }

                fun executeMappedRule(rule: MidiMappingRule, isNoteOn: Boolean, value0To127: Int) {
                    val norm = (value0To127 / 127f).coerceIn(0f, 1f)
                    val sIdx = rule.slotIndex.coerceIn(0, 7)
                    when (rule.targetAction) {
                        "SLOT_VOL" -> {
                            layers[sIdx] = layers[sIdx].copy(volume = norm)
                            safeAudio { AudioBridge.nativeSetLayerVolume(sIdx, norm) }
                        }
                        "SLOT_TOGGLE" -> {
                            if ((isNoteOn || value0To127 >= 64) && layers[sIdx].soundPath.isNotBlank()) {
                                val nextEnabled = !layers[sIdx].isEnabled
                                layers[sIdx] = layers[sIdx].copy(isEnabled = nextEnabled)
                                safeAudio { AudioBridge.nativeSetLayerEnabled(sIdx, nextEnabled) }
                            }
                        }
                        "SLOT_SEMITONE" -> {
                            if (isNoteOn || value0To127 >= 64) {
                                val nextSemi = if (layers[sIdx].transposeSemitones >= 12) -12 else layers[sIdx].transposeSemitones + 1
                                layers[sIdx] = layers[sIdx].copy(transposeSemitones = nextSemi)
                                safeAudio { AudioBridge.nativeSetLayerTranspose(sIdx, nextSemi) }
                            }
                        }
                        "MASTER_VOL" -> {
                            masterVolume = norm
                            safeAudio { AudioBridge.nativeSetMasterVolume(norm) }
                        }
                        "SUSTAIN" -> {
                            if (rule.controlType == "CC") {
                                activeMidiCcSustainSlots[sIdx] = value0To127 >= 64
                            }
                            val down = if (rule.controlType == "CC") {
                                activeMidiCcSustainSlots[sIdx] || activeMidiMappedSustainCounts[sIdx] > 0
                            } else {
                                isNoteOn || activeMidiCcSustainSlots[sIdx] || activeMidiMappedSustainCounts[sIdx] > 0
                            }
                            safeAudio { AudioBridge.nativeSetLayerSustain(sIdx, down) }
                        }
                        "PANIC" -> {
                            if (isNoteOn || value0To127 >= 64) {
                                clearMidiPerformanceState()
                                safeAudio { AudioBridge.nativeAllNotesOff() }
                            }
                        }
                    }
                }

                fun handleMidiLearnCapture(type: String, number: Int, channel: Int) {
                    if (!midiLearnArmed) return
                    val newRule = MidiMappingRule(
                        id = "${type}_${channel}_${number}",
                        controlType = type,
                        controlNumber = number,
                        channel = channel,
                        targetAction = learnTargetAction,
                        slotIndex = learnTargetSlot
                    )
                    midiRules.removeAll { it.controlType == type && it.controlNumber == number && it.channel == channel }
                    midiRules.add(newRule)
                    SoundBankLoader.saveMidiMappings(context, midiRules.toList())
                    midiLearnArmed = false
                    lastMidiSummary = "Aprendido: $type $number -> ${learnTargetAction} (Slot ${learnTargetSlot + 1})"
                }

                val singleFilePicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        try {
                            context.contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        } catch (_: Exception) {
                        }
                        scope.launch {
                            val updated = SoundBankLoader.importSingleFile(context, uri) { prog ->
                                importProgress = prog
                            }
                            toneLibrary.clear()
                            toneLibrary.addAll(updated)
                            updated.lastOrNull()?.let { latest ->
                                applyToneToSlot(selectedSlot, latest)
                            }
                        }
                    }
                }

                val folderTreePicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { treeUri ->
                    if (treeUri != null) {
                        try {
                            context.contentResolver.takePersistableUriPermission(
                                treeUri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                        } catch (_: Exception) {
                        }
                        scope.launch {
                            val updated = SoundBankLoader.importFolderTree(context, treeUri) { prog ->
                                importProgress = prog
                            }
                            toneLibrary.clear()
                            toneLibrary.addAll(updated)
                            if (layers[selectedSlot].soundPath.isEmpty() && updated.isNotEmpty()) {
                                applyToneToSlot(selectedSlot, updated.first())
                            }
                        }
                    }
                }

                val midiManager = remember {
                    MidiControllerManager(
                        context = context,
                        onControllerStatusChange = { status -> midiStatus = status },
                        onMidiControlChange = { cc, channel, value ->
                            val targetSlots = layers.filter { it.midiChannel == channel }.map { it.index }
                            targetSlots.forEach { slot ->
                                if (cc == 0) midiBankMsb[slot] = value
                                if (cc == 32) midiBankLsb[slot] = value
                                if (cc != 64 && cc != 120 && cc != 121 && cc != 123) {
                                    safeAudio { AudioBridge.nativeSetLayerControlChange(slot, cc, value) }
                                }
                            }
                            lastMidiSummary = "CC $cc: $value (Ch ${channel + 1})"
                            if (midiLearnArmed && value > 10) {
                                handleMidiLearnCapture("CC", cc, channel)
                                return@MidiControllerManager
                            }
                            when (cc) {
                                64 -> targetSlots.forEach { slot ->
                                    activeMidiCcSustainSlots[slot] = value >= 64
                                    val down = activeMidiCcSustainSlots[slot] || activeMidiMappedSustainCounts[slot] > 0
                                    safeAudio { AudioBridge.nativeSetLayerSustain(slot, down) }
                                }
                                120, 123 -> targetSlots.forEach { slot ->
                                    clearMidiSustainTrackingForSlot(slot)
                                    safeAudio { AudioBridge.nativeSetLayerSustain(slot, false) }
                                    safeAudio { AudioBridge.nativeAllNotesOffLayer(slot) }
                                }
                                121 -> targetSlots.forEach { slot ->
                                    clearMidiSustainTrackingForSlot(slot)
                                    safeAudio { AudioBridge.nativeSetLayerSustain(slot, false) }
                                    safeAudio { AudioBridge.nativeSetLayerControlChange(slot, 1, 0) }
                                    safeAudio { AudioBridge.nativeSetLayerPitchBend(slot, 0.0f) }
                                }
                            }
                            midiRules.filter { it.controlType == "CC" && it.controlNumber == cc && it.channel == channel }.forEach { rule ->
                                executeMappedRule(rule, isNoteOn = value >= 64, value0To127 = value)
                            }
                        },
                        onMidiNoteOn = { note, channel, velocity ->
                            lastMidiSummary = "Nota $note • Vel $velocity (Ch ${channel + 1})"
                            if (midiLearnArmed && velocity > 0) {
                                handleMidiLearnCapture("NOTE", note, channel)
                                return@MidiControllerManager
                            }
                            val noteRules = midiRules.filter { it.controlType == "NOTE" && it.controlNumber == note && it.channel == channel }
                            if (noteRules.isNotEmpty()) {
                                noteRules.forEach { rule ->
                                    executeMappedRule(rule, isNoteOn = true, value0To127 = velocity)
                                    if (rule.targetAction == "SUSTAIN") {
                                        val sustainSlot = rule.slotIndex.coerceIn(0, 7)
                                        activeMidiMappedSustainSlots.getOrPut(channel to note) { mutableListOf() }
                                            .add(sustainSlot)
                                        activeMidiMappedSustainCounts[sustainSlot] =
                                            (activeMidiMappedSustainCounts[sustainSlot] + 1).coerceAtMost(127)
                                    }
                                }
                            } else {
                                val targetSlots = layers.filter { it.midiChannel == channel && it.isEnabled && it.volume > 0.005f && it.soundPath.isNotBlank() }.map { it.index }
                                if (targetSlots.isNotEmpty()) {
                                    activeMidiInputSlots.getOrPut(channel to note) { mutableListOf() }.add(targetSlots)
                                    targetSlots.forEach { slot -> safeAudio { AudioBridge.nativeNoteOn(slot, note, velocity) } }
                                }
                            }
                        },
                        onMidiPitchBend = { channel, value14Bit ->
                            // Faixa MIDI padrão de pitch bend: -2 a +2 semitons.
                            val normalized = (value14Bit - 8192) / 8192.0f
                            layers.filter { it.midiChannel == channel }.forEach { layer -> safeAudio { AudioBridge.nativeSetLayerPitchBend(layer.index, normalized * 2.0f) } }
                            lastMidiSummary = "Pitch Bend: ${"%.2f".format(normalized * 2.0f)} st (Ch ${channel + 1})"
                        },
                        onMidiProgramChange = { channel, program ->
                            layers.filter { it.midiChannel == channel && it.soundPath.isNotBlank() }.forEach { layer ->
                                val slot = layer.index
                                val bank = (midiBankMsb[slot] shl 7) or midiBankLsb[slot]
                                layers[slot] = layers[slot].copy(presetBank = bank, presetNumber = program, presetIndex = -1)
                                safeAudio { AudioBridge.nativeSetLayerPresetWithBank(slot, bank, program) }
                            }
                            lastMidiSummary = "Program Change: ${program + 1} (Ch ${channel + 1})"
                        },
                        onMidiDisconnected = {
                            activeMidiInputSlots.clear()
                            activeMidiMappedSustainSlots.clear()
                            activeMidiMappedSustainCounts.fill(0)
                            activeMidiCcSustainSlots.fill(false)
                            midiBankMsb.fill(0)
                            midiBankLsb.fill(0)
                            // Evita notas presas, sustain ou vibrato ativo após retirar o controlador.
                            for (slot in 0..7) {
                                safeAudio { AudioBridge.nativeSetLayerSustain(slot, false) }
                                safeAudio { AudioBridge.nativeSetLayerControlChange(slot, 1, 0) }
                                safeAudio { AudioBridge.nativeSetLayerPitchBend(slot, 0.0f) }
                                safeAudio { AudioBridge.nativeAllNotesOffLayer(slot) }
                            }
                        },
                        onMidiSystemReset = {
                            activeMidiInputSlots.clear()
                            activeMidiMappedSustainSlots.clear()
                            activeMidiMappedSustainCounts.fill(0)
                            activeMidiCcSustainSlots.fill(false)
                            midiBankMsb.fill(0)
                            midiBankLsb.fill(0)
                            lastMidiSummary = "MIDI System Reset"
                            // MIDI System Reset must release all notes and controller state,
                            // but does not mean the physical controller disconnected.
                            for (slot in 0..7) {
                                safeAudio { AudioBridge.nativeSetLayerSustain(slot, false) }
                                safeAudio { AudioBridge.nativeSetLayerControlChange(slot, 1, 0) }
                                safeAudio { AudioBridge.nativeSetLayerPitchBend(slot, 0.0f) }
                                safeAudio { AudioBridge.nativeAllNotesOffLayer(slot) }
                            }
                        },
                        onMidiNoteOff = { note, channel ->
                            val key = channel to note
                            // Release the exact mapped sustain press captured on Note On,
                            // even if the mapping was edited while the key was held.
                            val mappedSustainPresses = activeMidiMappedSustainSlots[key]
                            if (!mappedSustainPresses.isNullOrEmpty()) {
                                val sustainSlot = mappedSustainPresses.removeAt(0)
                                activeMidiMappedSustainCounts[sustainSlot] =
                                    (activeMidiMappedSustainCounts[sustainSlot] - 1).coerceAtLeast(0)
                                val sustainStillDown = activeMidiCcSustainSlots[sustainSlot] ||
                                    activeMidiMappedSustainCounts[sustainSlot] > 0
                                safeAudio { AudioBridge.nativeSetLayerSustain(sustainSlot, sustainStillDown) }
                                if (mappedSustainPresses.isEmpty()) activeMidiMappedSustainSlots.remove(key)
                            }
                            val noteRules = midiRules.filter { it.controlType == "NOTE" && it.controlNumber == note && it.channel == channel }
                            if (noteRules.isEmpty()) {
                                val presses = activeMidiInputSlots[key]
                                if (!presses.isNullOrEmpty()) {
                                    val slots = presses.removeAt(0)
                                    slots.forEach { slot -> safeAudio { AudioBridge.nativeNoteOff(slot, note) } }
                                    if (presses.isEmpty()) activeMidiInputSlots.remove(key)
                                }
                            }
                        },
                        onLastMidiEvent = { ev -> lastMidiEvent = ev }
                    )
                }

                DisposableEffect(Unit) {
                    safeAudio { AudioBridge.nativeStartEngine() }
                    midiManager.start()
                    onDispose {
                        midiManager.stop()
                        safeAudio { AudioBridge.nativeAllNotesOff() }
                    }
                }

                val crashFile = java.io.File(filesDir, "tmteclas_crash.txt")
                var diagText by remember {
                    mutableStateOf(
                        listOfNotNull(
                            try {
                                val err = AudioBridgeGuard.lastError
                                if (!err.isNullOrBlank()) "AudioBridgeGuard: $err" else null
                            } catch (_: Throwable) {
                                null
                            },
                            try {
                                if (crashFile.exists()) crashFile.readText().takeIf { it.isNotBlank() } else null
                            } catch (_: Throwable) {
                                null
                            }
                        ).joinToString("\n\n").ifBlank { null }
                    )
                }

                diagText?.let { errMsg ->
                    AlertDialog(
                        onDismissRequest = { diagText = null },
                        title = { Text("Diagnóstico TMTeclas") },
                        text = {
                            Box(
                                modifier = Modifier.verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = errMsg,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                modifier = Modifier.expandOnPress(),
                                onClick = {
                                    try {
                                        crashFile.delete()
                                    } catch (_: Throwable) {
                                    }
                                    try {
                                        AudioBridgeGuard.lastError = null
                                    } catch (_: Throwable) {
                                    }
                                    diagText = null
                                }
                            ) {
                                Text("Limpar e continuar")
                            }
                        }
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = OledPalette.Background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        TMTeclasStageScreen(
                                midiStatus = midiStatus,
                                lastMidiSummary = lastMidiSummary,
                                masterVolume = masterVolume,
                                layers = layers.toList(),
                                selectedSlotIndex = selectedSlot,
                                toneLibrary = toneLibrary.toList(),
                                importProgress = importProgress,
                                midiLearnArmed = midiLearnArmed,
                                learnTargetAction = learnTargetAction,
                                learnTargetSlot = learnTargetSlot,
                                midiRules = midiRules.toList(),
                                onSelectSlot = { idx -> selectedSlot = idx.coerceIn(0, 7) },
                                onToggleSlot = { idx ->
                                    val s = idx.coerceIn(0, 7)
                                    val next = !layers[s].isEnabled
                                    if (!next || layers[s].soundPath.isNotBlank()) {
                                        layers[s] = layers[s].copy(isEnabled = next)
                                        safeAudio { AudioBridge.nativeSetLayerEnabled(s, next) }
                                        if (next && layers[s].soundPath.isNotBlank()) midiManager.sendControlChange(layers[s].midiChannel, 7, (layers[s].volume * 127f).toInt().coerceIn(0, 127))
                                        if (!next) {
                                            activeQuickPadSlots.toList().forEach { (note, pressedSlots) ->
                                                val channelQueue = activeQuickPadChannels[note]
                                                for (pressIndex in pressedSlots.indices.reversed()) {
                                                    if (pressedSlots[pressIndex] == s) {
                                                        val releaseChannel = channelQueue?.getOrNull(pressIndex) ?: layers[s].midiChannel
                                                        midiManager.sendNoteOff(releaseChannel, note)
                                                        pressedSlots.removeAt(pressIndex)
                                                        if (channelQueue != null && pressIndex < channelQueue.size) channelQueue.removeAt(pressIndex)
                                                    }
                                                }
                                                if (pressedSlots.isEmpty()) activeQuickPadSlots.remove(note)
                                                if (channelQueue?.isEmpty() == true) activeQuickPadChannels.remove(note)
                                            }
                                        }
                                    }
                                },
                                onChangeMidiChannel = { idx, channel ->
                                    val slot = idx.coerceIn(0, 7)
                                    val midiChannel = channel.coerceIn(0, 15)
                                    layers[slot] = layers[slot].copy(midiChannel = midiChannel)
                                    midiChannelPrefs.edit().putInt("part_$slot", midiChannel).apply()
                                    if (layers[slot].isEnabled && layers[slot].soundPath.isNotBlank()) midiManager.sendControlChange(midiChannel, 7, (layers[slot].volume * 127f).toInt().coerceIn(0, 127))
                                },
                                onChangeSlotVolume = { idx, vol ->
                                    val s = idx.coerceIn(0, 7)
                                    val v = vol.coerceIn(0f, 1f)
                                    layers[s] = layers[s].copy(volume = v)
                                    safeAudio { AudioBridge.nativeSetLayerVolume(s, v) }
                                    if (layers[s].isEnabled && layers[s].soundPath.isNotBlank()) midiManager.sendControlChange(layers[s].midiChannel, 7, (v * 127f).toInt().coerceIn(0, 127))
                                },
                                onChangeSlotTranspose = { idx, semitones ->
                                    val s = idx.coerceIn(0, 7)
                                    val t = semitones.coerceIn(-24, 24)
                                    layers[s] = layers[s].copy(transposeSemitones = t)
                                    safeAudio { AudioBridge.nativeSetLayerTranspose(s, t) }
                                },
                                onChangeMasterVolume = { vol ->
                                    val v = vol.coerceIn(0f, 1f)
                                    masterVolume = v
                                    safeAudio { AudioBridge.nativeSetMasterVolume(v) }
                                },
                                onPanic = {
                                    clearMidiPerformanceState()
                                    for (slot in 0..7) clearMidiSustainTrackingForSlot(slot)
                                    safeAudio { AudioBridge.nativeAllNotesOff() }
                                },
                                onSetBassGlide = { slotIdx, enabled, glideMs ->
                                    safeAudio { AudioBridge.nativeSetLayerGlide(slotIdx, enabled, glideMs) }
                                },
                                onSetBassPreset = { slotIdx, preset ->
                                    val slot = slotIdx.coerceIn(0, 7)
                                    val program = preset.coerceIn(0, 127)
                                    safeAudio { AudioBridge.nativeSetLayerPreset(slot, program) }
                                    if (layers[slot].isEnabled && layers[slot].soundPath.isNotBlank()) {
                                        val channel = layers[slot].midiChannel
                                        midiManager.sendControlChange(channel, 0, 0)
                                        midiManager.sendControlChange(channel, 32, 0)
                                        midiManager.sendProgramChange(channel, program)
                                    }
                                },
                                onDownloadBassPack = { packId ->
                                    scope.launch {
                                        try {
                                            freePackStatus = "Preparando download do banco de baixo…"
                                            val item = FreeBassSoundfontStore.download(context, packId) { message ->
                                                freePackStatus = message
                                            }
                                            toneLibrary.removeAll { it.id == item.id || it.internalPath == item.internalPath }
                                            toneLibrary.add(item)
                                            applyToneToSlot(selectedSlot, item)
                                            freePackStatus = "${item.displayName} instalado e aplicado na PART ${selectedSlot + 1}"
                                        } catch (error: Exception) {
                                            freePackStatus = "Falha no banco de baixo: ${error.message ?: "erro desconhecido"}"
                                        }
                                    }
                                },
                                onTriggerQuickPad = { note, vel ->
                                    safeAudio { AudioBridge.nativeStartEngine() }
                                    val targetLayer = layers[selectedSlot]
                                    if (targetLayer.soundPath.isNotBlank()) {
                                        if (!targetLayer.isEnabled) {
                                            layers[selectedSlot] = targetLayer.copy(isEnabled = true)
                                            safeAudio { AudioBridge.nativeSetLayerEnabled(selectedSlot, true) }
                                        }
                                        if (targetLayer.volume < 0.1f) {
                                            layers[selectedSlot] = layers[selectedSlot].copy(volume = 0.9f)
                                            safeAudio { AudioBridge.nativeSetLayerVolume(selectedSlot, 0.9f) }
                                        }
                                        midiManager.sendControlChange(layers[selectedSlot].midiChannel, 7, (layers[selectedSlot].volume * 127f).toInt().coerceIn(0, 127))
                                        activeQuickPadSlots.getOrPut(note) { mutableListOf() }.add(selectedSlot)
                                        activeQuickPadChannels.getOrPut(note) { mutableListOf() }.add(targetLayer.midiChannel)
                                        safeAudio { AudioBridge.nativeNoteOn(selectedSlot, note, vel) }
                                        midiManager.sendNoteOn(targetLayer.midiChannel, note, vel.coerceIn(1, 127))
                                    }
                                },
                                onReleaseQuickPad = { note ->
                                    val pressedSlots = activeQuickPadSlots[note]
                                    if (!pressedSlots.isNullOrEmpty()) {
                                        val releaseSlot = pressedSlots.removeAt(pressedSlots.lastIndex)
                                        if (pressedSlots.isEmpty()) activeQuickPadSlots.remove(note)
                                        val channelQueue = activeQuickPadChannels[note]
                                        val releaseChannel = if (!channelQueue.isNullOrEmpty()) {
                                            channelQueue.removeAt(channelQueue.lastIndex).also {
                                                if (channelQueue.isEmpty()) activeQuickPadChannels.remove(note)
                                            }
                                        } else layers[releaseSlot.coerceIn(0, 7)].midiChannel
                                        safeAudio { AudioBridge.nativeNoteOff(releaseSlot, note) }
                                        midiManager.sendNoteOff(releaseChannel, note)
                                    }
                                },
                                onImportSingleFile = {
                                    singleFilePicker.launch(arrayOf("*/*"))
                                },
                                onImportFolder = {
                                    folderTreePicker.launch(null)
                                },
                                onDownloadFreePack = {
                                    val installed = toneLibrary.firstOrNull { it.id == "free-generaluser-gs-1471" }
                                    if (installed != null && java.io.File(installed.internalPath).exists()) {
                                        applyToneToSlot(selectedSlot, installed)
                                        freePackStatus = "Banco já instalado • aplicado na PART ${selectedSlot + 1}"
                                    } else {
                                        scope.launch {
                                            try {
                                                val item = FreeSoundfontStore.downloadGeneralUser(context) { message ->
                                                    freePackStatus = message
                                                }
                                                toneLibrary.removeAll { it.id == item.id || it.internalPath == item.internalPath }
                                                toneLibrary.add(item)
                                                applyToneToSlot(selectedSlot, item)
                                            } catch (error: Exception) {
                                                freePackStatus = "Falha no download: ${error.message ?: "erro desconhecido"}"
                                            }
                                        }
                                    }
                                },
                                freePackStatus = freePackStatus,
                                onSelectToneForSlot = { slotIdx, tone ->
                                    applyToneToSlot(slotIdx, tone)
                                },
                                onArmMidiLearn = { action, slotIdx ->
                                    learnTargetAction = action
                                    learnTargetSlot = slotIdx.coerceIn(0, 7)
                                    midiLearnArmed = true
                                    lastMidiSummary = "MIDI Learn ativo: toque/mova um controle..."
                                },
                                onCancelMidiLearn = {
                                    midiLearnArmed = false
                                },
                                onDeleteMidiRule = { ruleId ->
                                    midiRules.removeAll { it.id == ruleId }
                                    SoundBankLoader.saveMidiMappings(context, midiRules.toList())
                                },
                                onRescanMidi = {
                                    midiManager.scanAndConnect()
                                },
                        )
                    }
                }
            }
        } catch (t: Throwable) {
            android.util.Log.e("TMTECLAS_CRASH", "Erro no setContent", t)
            try {
                java.io.File(filesDir, "tmteclas_crash.txt").writeText(t.stackTraceToString())
            } catch (_: Throwable) {
            }
            try {
                val tv = android.widget.TextView(this).apply {
                    setPadding(48, 96, 48, 48)
                    textSize = 14f
                    text = "Erro ao iniciar TM TECLAS:\n\n" + t.stackTraceToString()
                }
                super.setContentView(tv)
            } catch (_: Throwable) {
            }
        }
    }

    private fun requestPlaybackFocus() {
        val am = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            val listener = AudioManager.OnAudioFocusChangeListener { focusChange ->
                when (focusChange) {
                    AudioManager.AUDIOFOCUS_LOSS,
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                        safeAudio { AudioBridge.nativeAllNotesOff() }
                    }
                    AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                        // Mantém o áudio estável ao vivo sem derrubar o motor
                    }
                }
            }
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(listener)
                .build()
            focusRequest = req
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { req ->
                (getSystemService(AUDIO_SERVICE) as? AudioManager)?.abandonAudioFocusRequest(req)
            }
        }
        safeAudio { AudioBridge.nativeAllNotesOff() }
        safeAudio { AudioBridge.nativeStopEngine() }
    }

    private fun recordAndShowCrash(throwable: Throwable) {
        android.util.Log.e("TMTECLAS_CRASH", "Uncaught exception", throwable)
        val trace = try {
            android.util.Log.getStackTraceString(throwable)
        } catch (_: Throwable) {
            throwable.stackTraceToString()
        }
        try {
            java.io.File(filesDir, "tmteclas_crash.txt").writeText(trace)
        } catch (_: Throwable) {
        }
        try {
            val dl = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            java.io.File(dl, "tmteclas_crash.txt").writeText(trace)
        } catch (_: Throwable) {
        }
    }
}

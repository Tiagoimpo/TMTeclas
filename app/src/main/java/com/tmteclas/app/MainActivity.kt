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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    external fun nativeSetLayerEnabled(slot: Int, enabled: Boolean)
    external fun nativeSetLayerVolume(slot: Int, volume: Float)
    external fun nativeSetLayerPan(slot: Int, pan: Float)
    external fun nativeSetLayerTranspose(slot: Int, semitones: Int)
    external fun nativeSetLayerPreset(slot: Int, presetIndex: Int)
    external fun nativeSetLayerSoundPath(slot: Int, path: String)
    external fun nativeIsLayerSoundLoaded(slot: Int): Boolean
    external fun nativeSetIndependentSoundPath(path: String)
    external fun nativeIsIndependentSoundLoaded(): Boolean
    external fun nativeSetIndependentPreset(presetIndex: Int)
    external fun nativeSetIndependentVolume(volume: Float)
    external fun nativeSetIndependentTranspose(semitones: Int)
    external fun nativeIndependentNoteOn(note: Int, velocity: Int)
    external fun nativeIndependentNoteOff(note: Int)
    external fun nativeIndependentAllNotesOff()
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
                val context = LocalContext.current
                val scope = rememberCoroutineScope()

                // A última sessão é lida antes de configurar os slots do motor.
                val restoredSession = remember { AppSessionPersistence.load(context) }
                val layers = remember {
                    mutableStateListOf<LayerUiState>().apply {
                        addAll(restoredSession.layers)
                    }
                }

                var selectedSlot by remember { mutableIntStateOf(restoredSession.selectedSlot) }
                var masterVolume by remember { mutableFloatStateOf(restoredSession.masterVolume) }
                var activeScreen by remember { mutableStateOf(restoredSession.activeScreen) }
                var midiStatus by remember { mutableStateOf("Controlador MIDI desconectado") }
                var lastMidiSummary by remember { mutableStateOf("Aguardando tecla/fader/pedal...") }
                var lastMidiEvent by remember { mutableStateOf<LastMidiEvent?>(null) }

                var midiLearnArmed by remember { mutableStateOf(false) }
                var learnTargetAction by remember { mutableStateOf("SLOT_VOL") }
                var learnTargetSlot by remember { mutableIntStateOf(0) }

                val toneLibrary = remember { mutableStateListOf<ImportedToneItem>() }
                val independentPrefs = remember(context) {
                    context.getSharedPreferences("tmteclas_second_keyboard", android.content.Context.MODE_PRIVATE)
                }
                var independentToneName by remember { mutableStateOf(independentPrefs.getString("tone_name", "Sem timbre") ?: "Sem timbre") }
                var independentTonePath by remember { mutableStateOf(independentPrefs.getString("tone_path", "") ?: "") }
                var independentVolume by remember { mutableFloatStateOf(independentPrefs.getFloat("volume", 0.85f)) }
                var independentOctave by remember { mutableIntStateOf(independentPrefs.getInt("octave", 0)) }

                fun applyIndependentTone(tone: ImportedToneItem?) {
                    val path = tone?.internalPath.orEmpty()
                    independentToneName = tone?.displayName ?: "Sem timbre"
                    independentTonePath = path
                    independentPrefs.edit().putString("tone_name", independentToneName).putString("tone_path", path).apply()
                    scope.launch(Dispatchers.IO) {
                        safeAudio {
                            AudioBridge.nativeSetIndependentSoundPath(path)
                            AudioBridge.nativeSetIndependentPreset(0)
                            AudioBridge.nativeSetIndependentVolume(independentVolume)
                            AudioBridge.nativeSetIndependentTranspose(independentOctave * 12)
                        }
                        val loaded = path.isBlank() || runCatching {
                            AudioBridge.nativeIsIndependentSoundLoaded()
                        }.getOrDefault(false)
                        if (path.isNotBlank() && !loaded) {
                            withContext(Dispatchers.Main) {
                                independentToneName = "Falha ao carregar SF2"
                                independentTonePath = ""
                                independentPrefs.edit().remove("tone_path").apply()
                            }
                        }
                    }
                }
                val midiRules = remember { mutableStateListOf<MidiMappingRule>() }
                var importProgress by remember { mutableStateOf(ImportProgressState()) }

                LaunchedEffect(Unit) {
                    val libraryAndRules = withContext(Dispatchers.IO) {
                        SoundBankLoader.loadSavedTones(context) to SoundBankLoader.loadMidiMappings(context)
                    }
                    toneLibrary.clear()
                    toneLibrary.addAll(libraryAndRules.first)
                    val savedIndependentPath = independentTonePath
                    if (savedIndependentPath.isNotBlank() && java.io.File(savedIndependentPath).isFile) {
                        safeAudio {
                            AudioBridge.nativeSetIndependentSoundPath(savedIndependentPath)
                            AudioBridge.nativeSetIndependentPreset(0)
                            AudioBridge.nativeSetIndependentVolume(independentVolume)
                            AudioBridge.nativeSetIndependentTranspose(independentOctave * 12)
                        }
                    } else if (savedIndependentPath.isNotBlank()) {
                        independentToneName = "SF2 do Segundo Teclado não encontrado"
                        independentTonePath = ""
                        independentPrefs.edit().remove("tone_path").apply()
                    }
                    midiRules.clear()
                    midiRules.addAll(libraryAndRules.second)

                    val failedSlots = mutableSetOf<Int>()
                    val loadedSlots = mutableSetOf<Int>()
                    withContext(Dispatchers.IO) {
                        safeAudio { AudioBridge.nativeStartEngine() }
                        safeAudio { AudioBridge.nativeSetMasterVolume(masterVolume) }
                        layers.toList().forEach { layer ->
                            // Primeiro silencia o slot; só habilita depois de confirmar o SF2.
                            safeAudio { AudioBridge.nativeSetLayerEnabled(layer.index, false) }
                            safeAudio { AudioBridge.nativeSetLayerVolume(layer.index, layer.volume) }
                            safeAudio { AudioBridge.nativeSetLayerPan(layer.index, layer.pan) }
                            safeAudio { AudioBridge.nativeSetLayerTranspose(layer.index, layer.transposeSemitones) }
                            if (layer.soundPath.isNotBlank() && java.io.File(layer.soundPath).isFile) {
                                safeAudio { AudioBridge.nativeSetLayerSoundPath(layer.index, layer.soundPath) }
                                val loaded = runCatching { AudioBridge.nativeIsLayerSoundLoaded(layer.index) }.getOrDefault(false)
                                if (loaded) {
                                    safeAudio { AudioBridge.nativeSetLayerPreset(layer.index, layer.presetIndex) }
                                    safeAudio { AudioBridge.nativeSetLayerEnabled(layer.index, layer.isEnabled) }
                                    loadedSlots.add(layer.index)
                                } else {
                                    safeAudio { AudioBridge.nativeSetLayerSoundPath(layer.index, "") }
                                    failedSlots.add(layer.index)
                                }
                            } else {
                                safeAudio { AudioBridge.nativeSetLayerSoundPath(layer.index, "") }
                                safeAudio { AudioBridge.nativeSetLayerEnabled(layer.index, false) }
                                if (layer.soundError) failedSlots.add(layer.index)
                            }
                        }
                    }
                    loadedSlots.forEach { slot ->
                        layers[slot] = layers[slot].copy(soundError = false)
                    }
                    failedSlots.forEach { slot ->
                        val current = layers[slot]
                        safeAudio { AudioBridge.nativeSetLayerSoundPath(slot, "") }
                        layers[slot] = current.copy(
                            soundName = "SF2 não encontrado",
                            soundPath = "",
                            isEnabled = false,
                            soundError = true
                        )
                    }
                }

                // Persistência com debounce: grava o snapshot fora da thread de UI.
                LaunchedEffect(layers.toList(), selectedSlot, masterVolume, activeScreen) {
                    delay(450)
                    val snapshot = AppSessionSnapshot(
                        layers = layers.toList(),
                        selectedSlot = selectedSlot,
                        masterVolume = masterVolume,
                        activeScreen = activeScreen
                    )
                    withContext(Dispatchers.IO) {
                        AppSessionPersistence.save(context, snapshot)
                    }
                }

                fun applyToneToSlot(slotIndex: Int, tone: ImportedToneItem?) {
                    if (slotIndex !in 0..7) return
                    if (tone == null) {
                        layers[slotIndex] = layers[slotIndex].copy(
                            soundName = "Sem timbre",
                            soundPath = "",
                            isEnabled = false,
                            soundError = false
                        )
                        safeAudio { AudioBridge.nativeSetLayerEnabled(slotIndex, false) }
                        scope.launch(Dispatchers.IO) {
                            safeAudio { AudioBridge.nativeSetLayerSoundPath(slotIndex, "") }
                        }
                        return
                    }
                    val assignedName = "${tone.displayName} (${tone.format})"
                    layers[slotIndex] = layers[slotIndex].copy(
                        soundName = assignedName,
                        soundPath = tone.internalPath,
                        isEnabled = true,
                        presetIndex = 0,
                        soundError = false
                    )
                    safeAudio { AudioBridge.nativeSetLayerEnabled(slotIndex, false) }
                    scope.launch(Dispatchers.IO) {
                        safeAudio { AudioBridge.nativeSetLayerSoundPath(slotIndex, tone.internalPath) }
                        val loaded = runCatching { AudioBridge.nativeIsLayerSoundLoaded(slotIndex) }.getOrDefault(false)
                        if (loaded) safeAudio { AudioBridge.nativeSetLayerPreset(slotIndex, 0) }
                        withContext(Dispatchers.Main) {
                            val enabledAfterLoad = loaded && layers[slotIndex].isEnabled
                            if (!loaded) {
                                safeAudio { AudioBridge.nativeSetLayerSoundPath(slotIndex, "") }
                            }
                            layers[slotIndex] = layers[slotIndex].copy(
                                soundName = if (loaded) assignedName else "Falha ao carregar SF2",
                                soundPath = if (loaded) tone.internalPath else "",
                                isEnabled = enabledAfterLoad,
                                soundError = !loaded
                            )
                            safeAudio { AudioBridge.nativeSetLayerEnabled(slotIndex, enabledAfterLoad) }
                        }
                    }
                }

                fun toggleSlotIfReady(slotIndex: Int) {
                    if (slotIndex !in 0..7) return
                    val current = layers[slotIndex]
                    val nextEnabled = !current.isEnabled
                    if (nextEnabled) {
                        val hasLoadedSound = current.soundPath.isNotBlank() &&
                            !current.soundError &&
                            runCatching { AudioBridge.nativeIsLayerSoundLoaded(slotIndex) }.getOrDefault(false)
                        if (!hasLoadedSound) return
                    }
                    layers[slotIndex] = current.copy(isEnabled = nextEnabled)
                    safeAudio { AudioBridge.nativeSetLayerEnabled(slotIndex, nextEnabled) }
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
                            if (isNoteOn || value0To127 >= 64) {
                                toggleSlotIfReady(sIdx)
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
                            val down = if (rule.controlType == "CC") value0To127 >= 64 else isNoteOn
                            safeAudio { AudioBridge.nativeSetSustain(down) }
                        }
                        "PANIC" -> {
                            if (isNoteOn || value0To127 >= 64) {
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

                val independentSingleFilePicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
                        scope.launch {
                            val previousPaths = toneLibrary.map { it.internalPath }.toSet()
                            val updated = SoundBankLoader.importSingleFile(context, uri) { prog -> importProgress = prog }
                            toneLibrary.clear()
                            toneLibrary.addAll(updated)
                            val importedSf2 = updated.firstOrNull {
                                it.internalPath !in previousPaths && it.format.equals("SF2", ignoreCase = true)
                            } ?: updated.lastOrNull { it.format.equals("SF2", ignoreCase = true) }
                            importedSf2?.let { applyIndependentTone(it) }
                        }
                    }
                }

                val independentFolderPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { treeUri ->
                    if (treeUri != null) {
                        try {
                            context.contentResolver.takePersistableUriPermission(
                                treeUri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                        } catch (_: Exception) {}
                        scope.launch {
                            val updated = SoundBankLoader.importFolderTree(context, treeUri) { prog -> importProgress = prog }
                            toneLibrary.clear()
                            toneLibrary.addAll(updated)
                            updated.lastOrNull()?.let { applyIndependentTone(it) }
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
                            lastMidiSummary = "CC $cc: $value (Ch ${channel + 1})"
                            if (midiLearnArmed && value > 10) {
                                handleMidiLearnCapture("CC", cc, channel)
                                return@MidiControllerManager
                            }
                            if (cc == 64) {
                                safeAudio { AudioBridge.nativeSetSustain(value >= 64) }
                            }
                            midiRules.filter { it.controlType == "CC" && it.controlNumber == cc }.forEach { rule ->
                                executeMappedRule(rule, isNoteOn = value >= 64, value0To127 = value)
                            }
                        },
                        // Entrada externa permanece restrita aos 8 módulos principais.
                        // Não encaminhar Note On/Off, CC ou Program Change ao canal independente.
                        onMidiNoteOn = { note, channel, velocity ->
                            lastMidiSummary = "Nota $note • Vel $velocity (Ch ${channel + 1})"
                            if (midiLearnArmed && velocity > 0) {
                                handleMidiLearnCapture("NOTE", note, channel)
                                return@MidiControllerManager
                            }
                            val noteRules = midiRules.filter { it.controlType == "NOTE" && it.controlNumber == note }
                            if (noteRules.isNotEmpty()) {
                                noteRules.forEach { rule ->
                                    executeMappedRule(rule, isNoteOn = true, value0To127 = velocity)
                                }
                            } else {
                                for (layer in layers) {
                                    if (layer.isEnabled && layer.volume > 0.005f && layer.soundPath.isNotBlank() && !layer.soundError) {
                                        safeAudio { AudioBridge.nativeNoteOn(layer.index, note, velocity) }
                                    }
                                }
                            }
                        },
                        onMidiNoteOff = { note, _ ->
                            val noteRules = midiRules.filter { it.controlType == "NOTE" && it.controlNumber == note }
                            if (noteRules.isEmpty()) {
                                for (layer in layers) {
                                    safeAudio { AudioBridge.nativeNoteOff(layer.index, note) }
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
                        AppAutoUpdateChecker()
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
                                initialScreen = activeScreen,
                                onScreenChanged = { activeScreen = it },
                                onSelectSlot = { idx -> selectedSlot = idx.coerceIn(0, 7) },
                                onToggleSlot = { idx ->
                                    toggleSlotIfReady(idx.coerceIn(0, 7))
                                },
                                onChangeSlotVolume = { idx, vol ->
                                    val s = idx.coerceIn(0, 7)
                                    val v = vol.coerceIn(0f, 1f)
                                    layers[s] = layers[s].copy(volume = v)
                                    safeAudio { AudioBridge.nativeSetLayerVolume(s, v) }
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
                                    safeAudio { AudioBridge.nativeAllNotesOff() }
                                },
                                onTriggerQuickPad = { note, vel ->
                                    safeAudio { AudioBridge.nativeStartEngine() }
                                    val targetLayer = layers[selectedSlot]
                                    // Teclas/pads não atribuem timbre nem reativam slots vazios/desligados.
                                    if (targetLayer.isEnabled && targetLayer.soundPath.isNotBlank() && !targetLayer.soundError) {
                                        safeAudio { AudioBridge.nativeNoteOn(selectedSlot, note, vel) }
                                    }
                                },
                                onReleaseQuickPad = { note ->
                                    safeAudio { AudioBridge.nativeNoteOff(selectedSlot, note) }
                                },
                                onTriggerIndependentNote = { note, vel ->
                                    safeAudio { AudioBridge.nativeIndependentNoteOn(note, vel) }
                                },
                                onReleaseIndependentNote = { note ->
                                    safeAudio { AudioBridge.nativeIndependentNoteOff(note) }
                                },
                                onImportSingleFile = {
                                    singleFilePicker.launch(arrayOf("*/*"))
                                },
                                onImportFolder = {
                                    folderTreePicker.launch(null)
                                },
                                independentToneName = independentToneName,
                                independentTonePath = independentTonePath,
                                independentVolume = independentVolume,
                                independentOctave = independentOctave,
                                onSelectIndependentTone = { tone -> applyIndependentTone(tone) },
                                onImportIndependentSingleFile = { independentSingleFilePicker.launch(arrayOf("*/*")) },
                                onImportIndependentFolder = { independentFolderPicker.launch(null) },
                                onIndependentVolumeChange = { value ->
                                    independentVolume = value.coerceIn(0f, 1f)
                                    independentPrefs.edit().putFloat("volume", independentVolume).apply()
                                    safeAudio { AudioBridge.nativeSetIndependentVolume(independentVolume) }
                                },
                                onIndependentOctaveChange = { value ->
                                    independentOctave = value.coerceIn(-2, 2)
                                    independentPrefs.edit().putInt("octave", independentOctave).apply()
                                    safeAudio { AudioBridge.nativeSetIndependentTranspose(independentOctave * 12) }
                                },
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

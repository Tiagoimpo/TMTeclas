package com.tmteclas.app

import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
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
import androidx.compose.material3.OutlinedTextField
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.tmteclas.app.arranger.ArrangerTrack
import com.tmteclas.app.arranger.ArrangerTrackSettings
import com.tmteclas.app.arranger.ArrangerUiState
import com.tmteclas.app.arranger.GospelStyle
import com.tmteclas.app.arranger.ArrangementSection
import com.tmteclas.app.arranger.GospelArrangerEngine
import com.tmteclas.app.arranger.IntelligentChordDetector
import com.tmteclas.app.arranger.ArrangerStylePackage
import com.tmteclas.app.arranger.ArrangerSectionSettings
import com.tmteclas.app.arranger.track
import kotlin.math.roundToInt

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
    external fun nativeSetSecondKeyboardRelease(seconds: Float)
    external fun nativeSetLayerPitchBend(slot: Int, semitones: Float)
    external fun nativeSetLayerEnabled(slot: Int, enabled: Boolean)
    external fun nativeSetLayerVolume(slot: Int, volume: Float)
    external fun nativeSetLayerPan(slot: Int, pan: Float)
    external fun nativeSetLayerFxSend(slot: Int, send: Float)
    external fun nativeSetLayerTranspose(slot: Int, semitones: Int)
    external fun nativeSetLayerPreset(slot: Int, presetIndex: Int)
    external fun nativeSetLayerBankPreset(slot: Int, bank: Int, program: Int): Boolean
    external fun nativeGetLayerPresetDiagnostics(slot: Int): String
    external fun nativeListSoundFontPresets(path: String): Array<String>
    external fun nativeSetPitchBend(semitones: Float)
    external fun nativeSetLayerSoundPath(slot: Int, path: String): Boolean
    external fun nativeIsLayerSoundFontLoaded(slot: Int): Boolean
    external fun nativeGetLayerSoundFontDiagnostics(slot: Int): String
    external fun nativeGetLayerSoundFontActiveVoiceCount(slot: Int): Int
    external fun nativeGetLayerSoundFontVoiceStats(slot: Int): String
    external fun nativeGetMainPartsSoundFontActiveVoiceCount(): Int
    external fun nativeSetMasterVolume(volume: Float)
    external fun nativeSetOutputDevice(deviceId: Int): Boolean
    external fun nativeSetBufferBursts(bursts: Int)
    external fun nativeGetBufferBursts(): Int
    external fun nativeSetMaxVoices(voices: Int)
    external fun nativeGetMaxVoices(): Int
    external fun nativeGetSampleRate(): Int
    external fun nativeGetBufferSizeInFrames(): Int
    external fun nativeGetSharingMode(): Int
    external fun nativeIsRunning(): Boolean
}

private inline fun safeAudio(block: () -> Unit) {
    if (!AudioBridgeGuard.ensureLoaded("tmteclas_audio")) return
    try {
        block()
    } catch (t: Throwable) {
        val msg = "${t::class.simpleName}: ${t.message ?: "erro nativo"}"
        AudioBridgeGuard.lastError = msg
        AppCrashHandler.writeCrashReport(null, "Falha ao executar comando de áudio", t)
        android.util.Log.e("TMTECLAS_AUDIO_ERR", msg, t)
    }
}

class MainActivity : ComponentActivity() {
    private var focusRequest: AudioFocusRequest? = null

    private fun applyImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(android.view.WindowInsets.Type.statusBars() or android.view.WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior =
                    android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                    or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveMode()
    }

    override fun onResume() {
        super.onResume()
        applyImmersiveMode()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCrashHandler.install(this)
        super.onCreate(savedInstanceState)
        AppCrashHandler.capturePreviousProcessExit(this)
        AppCrashHandler.installMainThreadWatchdog(this)
        // Restaura a orientação escolhida pelo usuário no HOME.
        val orientationPrefs = getSharedPreferences("tmteclas_display", MODE_PRIVATE)
        requestedOrientation = when (orientationPrefs.getString("screen_orientation", "AUTO")) {
            "PORTRAIT" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            "LANDSCAPE_LEFT" -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            "LANDSCAPE_RIGHT" -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        }
        try {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } catch (_: Throwable) {
        }

        requestPlaybackFocus()
        safeAudio { AudioBridge.nativeStartEngine() }

        // TMTECLAS_SETCONTENT_GUARD
        try {
            setContent {
                // Consulta automática ao abrir e callback da busca manual na barra superior.
                val checkForUpdates = DirectApkUpdateButton()
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val audioOutputPrefs = remember(context) {
                    context.getSharedPreferences("tmteclas_audio_output", android.content.Context.MODE_PRIVATE)
                }
                var audioOutputs by remember { mutableStateOf<List<AudioOutputOption>>(emptyList()) }
                var selectedAudioOutputKey by remember(audioOutputPrefs) {
                    mutableStateOf(audioOutputPrefs.getString("selected_output_key", "system-default") ?: "system-default")
                }
                var audioRouteStatus by remember { mutableStateOf("Preparando saída de áudio...") }
                var audioRouteApplying by remember { mutableStateOf(false) }
                var audioBufferBursts by remember(audioOutputPrefs) {
                    mutableIntStateOf(audioOutputPrefs.getInt("buffer_bursts", 2).coerceIn(1, 8))
                }
                var audioMaxVoices by remember(audioOutputPrefs) {
                    val savedVoiceLimit = audioOutputPrefs.getInt("max_voices", 512)
                    // Migra o antigo teto de 64 para a capacidade máxima do motor auxiliar.
                    mutableIntStateOf(if (savedVoiceLimit <= 64) 512 else savedVoiceLimit.coerceIn(64, 512))
                }

                fun applyAudioOutput(option: AudioOutputOption) {
                    if (audioRouteApplying) return
                    audioRouteApplying = true
                    audioRouteStatus = "Conectando: ${option.label}..."
                    scope.launch {
                        val applied = withContext(Dispatchers.IO) {
                            runCatching { AudioBridge.nativeSetOutputDevice(option.id) }.getOrDefault(false)
                        }
                        if (applied) {
                            selectedAudioOutputKey = option.stableKey
                            audioOutputPrefs.edit().putString("selected_output_key", option.stableKey).apply()
                            audioRouteStatus = "Saída ativa: ${option.label}"
                        } else {
                            val fallback = AudioOutputOption(-1, "system-default", "Padrão do Android", 0)
                            val fallbackApplied = withContext(Dispatchers.IO) {
                                runCatching { AudioBridge.nativeSetOutputDevice(-1) }.getOrDefault(false)
                            }
                            selectedAudioOutputKey = if (fallbackApplied) fallback.stableKey else ""
                            if (fallbackApplied) audioOutputPrefs.edit().putString("selected_output_key", fallback.stableKey).apply()
                            audioRouteStatus = if (fallbackApplied)
                                "Não foi possível abrir ${option.label}; usando a saída padrão."
                            else "Falha ao abrir a saída de áudio. Verifique a conexão."
                        }
                        audioRouteApplying = false
                    }
                }

                fun updateAudioBufferBursts(value: Int) {
                    val safe = value.coerceIn(1, 8)
                    audioBufferBursts = safe
                    audioOutputPrefs.edit().putInt("buffer_bursts", safe).apply()
                    scope.launch(Dispatchers.IO) { runCatching { AudioBridge.nativeSetBufferBursts(safe) } }
                }

                fun updateAudioMaxVoices(value: Int) {
                    val safe = value.coerceIn(64, 512)
                    audioMaxVoices = safe
                    audioOutputPrefs.edit().putInt("max_voices", safe).apply()
                    scope.launch(Dispatchers.IO) { runCatching { AudioBridge.nativeSetMaxVoices(safe) } }
                }

                LaunchedEffect(Unit) {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            AudioBridge.nativeSetBufferBursts(audioBufferBursts)
                            AudioBridge.nativeSetMaxVoices(audioMaxVoices)
                        }
                    }
                }

                fun refreshAudioOutputs() {
                    val manager = context.getSystemService(android.content.Context.AUDIO_SERVICE) as? AudioManager
                    val discovered = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && manager != null) {
                        manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { device ->
                            val rawName = device.productName?.toString()?.trim().orEmpty()
                            val fallbackName = when (device.type) {
                                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Alto-falante do aparelho"
                                AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Auricular do aparelho"
                                AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Fone com fio"
                                AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Headset com fio"
                                AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> "Interface de áudio USB"
                                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER -> "Áudio Bluetooth"
                                AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC, AudioDeviceInfo.TYPE_HDMI_EARC -> "Áudio HDMI"
                                else -> "Saída de áudio"
                            }
                            val label = rawName.takeIf { it.isNotBlank() } ?: fallbackName
                            val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) device.address.orEmpty() else ""
                            val identity = listOf(device.type.toString(), label.lowercase(), address.lowercase()).joinToString("|")
                            AudioOutputOption(device.id, identity, label, device.type)
                        }.distinctBy { it.stableKey }
                    } else emptyList()
                    val systemDefault = AudioOutputOption(-1, "system-default", "Padrão do Android", 0)
                    val options = listOf(systemDefault) + discovered
                    audioOutputs = options
                    val savedKey = audioOutputPrefs.getString("selected_output_key", null)
                    val chosen = options.firstOrNull { it.stableKey == savedKey }
                        ?: if (savedKey.isNullOrBlank()) {
                            options.firstOrNull { it.deviceType == AudioDeviceInfo.TYPE_USB_DEVICE || it.deviceType == AudioDeviceInfo.TYPE_USB_HEADSET }
                                ?: systemDefault
                        } else systemDefault
                    if (chosen.stableKey != selectedAudioOutputKey || audioRouteStatus.startsWith("Preparando")) {
                        applyAudioOutput(chosen)
                    } else if (options.none { it.stableKey == selectedAudioOutputKey }) {
                        applyAudioOutput(systemDefault)
                    }
                }

                LaunchedEffect(Unit) { refreshAudioOutputs() }
                DisposableEffect(context) {
                    val manager = context.getSystemService(android.content.Context.AUDIO_SERVICE) as? AudioManager
                    val callback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) object : AudioDeviceCallback() {
                        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                            refreshAudioOutputs()
                        }
                        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                            refreshAudioOutputs()
                        }
                    } else null
                    if (callback != null && manager != null) {
                        manager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
                    }
                    onDispose {
                        if (callback != null && manager != null) manager.unregisterAudioDeviceCallback(callback)
                    }
                }

                val sessionPrefs = remember(context) {
                    context.getSharedPreferences("tmteclas_audio_session", android.content.Context.MODE_PRIVATE)
                }
                // A cena Montage ativa é a fonte de verdade para os timbres no início.
                // Copia seu snapshot para a sessão antes de criar os estados dos canais,
                // permitindo que o carregamento nativo abaixo abra diretamente os SF2 da cena.
                remember(sessionPrefs) {
                    runCatching {
                        val scenePrefs = context.getSharedPreferences("tmteclas_montage_scenes", android.content.Context.MODE_PRIVATE)
                        val activeScene = scenePrefs.getInt("active_scene", 0).coerceIn(0, 7)
                        val rawScene = scenePrefs.getString("scene_$activeScene", null)
                        if (!rawScene.isNullOrBlank()) {
                            val sceneData = org.json.JSONArray(rawScene)
                            val editor = sessionPrefs.edit()
                            for (entryIndex in 0 until sceneData.length()) {
                                val item = sceneData.optJSONObject(entryIndex) ?: continue
                                val slot = item.optInt("i", -1)
                                if (slot !in 0..7) continue
                                editor.putString("slot_${slot}_name", item.optString("n", ""))
                                    .putString("slot_${slot}_path", item.optString("p", ""))
                                    .putInt("slot_${slot}_preset_bank", item.optInt("b", -1))
                                    .putInt("slot_${slot}_preset_program", item.optInt("g", -1))
                                    .putBoolean("slot_${slot}_enabled", item.optBoolean("e", true))
                                    .putFloat("slot_${slot}_volume", item.optDouble("v", if (slot == 0) 1.0 else 0.85).toFloat().coerceIn(0f, 1f))
                                    .putFloat("slot_${slot}_pan", item.optDouble("a", 0.0).toFloat().coerceIn(-1f, 1f))
                                    .putInt("slot_${slot}_transpose", item.optInt("t", 0).coerceIn(-24, 24))
                            }
                            check(editor.commit()) { "Não foi possível restaurar os timbres da cena Montage ativa." }
                            android.util.Log.i("TMTECLAS_SCENE", "Cena Montage ${activeScene + 1} preparada para restauração dos timbres.")
                        }
                    }.onFailure {
                        android.util.Log.e("TMTECLAS_SCENE", "Falha ao preparar a cena Montage no início do app.", it)
                    }
                    Unit
                }
                val layers = remember(sessionPrefs) {
                    mutableStateListOf<LayerUiState>().apply {
                        for (i in 0 until 8) {
                            add(
                                LayerUiState(
                                    index = i,
                                    title = "SLOT ${i + 1}",
                                    soundName = sessionPrefs.getString("slot_${i}_name", "") ?: "",
                                    soundPath = sessionPrefs.getString("slot_${i}_path", "") ?: "",
                                    presetBank = sessionPrefs.getInt("slot_${i}_preset_bank", -1),
                                    presetProgram = sessionPrefs.getInt("slot_${i}_preset_program", -1),
                                    isEnabled = sessionPrefs.getBoolean("slot_${i}_enabled", true),
                                    volume = sessionPrefs.getFloat("slot_${i}_volume", if (i == 0) 1.0f else 0.85f),
                                    pan = sessionPrefs.getFloat("slot_${i}_pan", 0.0f),
                                    transposeSemitones = sessionPrefs.getInt("slot_${i}_transpose", 0)
                                )
                            )
                        }
                    }
                }

                var selectedSlot by remember(sessionPrefs) { mutableIntStateOf(sessionPrefs.getInt("selected_slot", 0).coerceIn(0, 7)) }
                var activeNoteSlot by remember { mutableIntStateOf(-1) }
                var soloedSlot by remember { mutableIntStateOf(-1) }
                val soloRestoreStates = remember { mutableMapOf<Int, Boolean>() }
                // Guarda o SLOT usado no Note On para que o Note Off não dependa
                // do SLOT selecionado no momento em que a tecla for solta.
                val activeKeyboardNoteSlots = remember { mutableMapOf<Int, List<Int>>() }
                // Cada Note On da mesma tecla mantém seu próprio roteamento até o Note Off correspondente.
                val activeMidiNoteSlots = remember { mutableMapOf<Pair<Int, Int>, MutableList<List<Int>>>() }
                val activeMidiDisplayKeyCounts = remember { mutableMapOf<Pair<Int, Int>, Int>() }
                var activeMidiDisplayKeys by remember { mutableStateOf<Set<Pair<Int, Int>>>(emptySet()) }
                var midiKeyboardFocusNote by remember { mutableIntStateOf(-1) }
                var layerModeEnabled by remember(sessionPrefs) { mutableStateOf(sessionPrefs.getBoolean("layer_mode_enabled", false)) }
                var masterVolume by remember(sessionPrefs) { mutableFloatStateOf(sessionPrefs.getFloat("master_volume", 0.95f).coerceIn(0f, 1f)) }

                LaunchedEffect(layers.toList(), selectedSlot, masterVolume, layerModeEnabled) {
                    val editor = sessionPrefs.edit()
                        .putInt("selected_slot", selectedSlot)
                        .putFloat("master_volume", masterVolume)
                        .putBoolean("layer_mode_enabled", layerModeEnabled)
                    layers.forEach { layer ->
                        editor.putString("slot_${layer.index}_name", layer.soundName)
                            .putString("slot_${layer.index}_path", layer.soundPath)
                            .putInt("slot_${layer.index}_preset_bank", layer.presetBank)
                            .putInt("slot_${layer.index}_preset_program", layer.presetProgram)
                            .putBoolean("slot_${layer.index}_enabled", layer.isEnabled)
                            .putFloat("slot_${layer.index}_volume", layer.volume)
                            .putFloat("slot_${layer.index}_pan", layer.pan)
                            .putInt("slot_${layer.index}_transpose", layer.transposeSemitones)
                    }
                    editor.apply()
                }
                var midiStatus by remember { mutableStateOf("Controlador MIDI desconectado") }
                var availableMidiDevices by remember { mutableStateOf<List<MidiDeviceOption>>(emptyList()) }
                var lastMidiSummary by remember { mutableStateOf("Aguardando tecla/fader/pedal...") }
                var lastMidiEvent by remember { mutableStateOf<LastMidiEvent?>(null) }
                var midiConnectedAtMs by remember { mutableStateOf(android.os.SystemClock.elapsedRealtime()) }
                val lastLibraryPresetChangeAtMs = remember { LongArray(8) { android.os.SystemClock.elapsedRealtime() } }

                var midiLearnArmed by remember { mutableStateOf(false) }
                var showMidiLearnConfirm by remember { mutableStateOf(false) }
                var pendingLearnAction by remember { mutableStateOf("SLOT_VOL") }
                var pendingLearnSlot by remember { mutableIntStateOf(0) }
                var learnTargetAction by remember { mutableStateOf("SLOT_VOL") }
                var learnTargetSlot by remember { mutableIntStateOf(0) }

                val toneLibrary = remember { mutableStateListOf<ImportedToneItem>() }
                val toneLibrarySnapshot by remember { androidx.compose.runtime.derivedStateOf { toneLibrary.toList() } }
                val midiRules = remember { mutableStateListOf<MidiMappingRule>() }
                var importProgress by remember { mutableStateOf(ImportProgressState()) }
                val toneLoadJobs = remember { mutableMapOf<Int, Job>() }
                val toneLoadMutexes = remember { List(8) { Mutex() } }
                val toneLoadGenerations = remember { IntArray(8) }
                val toneLoadingStates = remember { List(8) { androidx.compose.runtime.mutableStateOf(false) } }

                val arrangerPrefs = remember(context) { context.getSharedPreferences("tmteclas_arranger", android.content.Context.MODE_PRIVATE) }
                val chordDetector = remember { IntelligentChordDetector() }
                val arrangerEngine = remember { GospelArrangerEngine() }
                var arrangerPlaying by remember { mutableStateOf(false) }
                var arrangerStyle by remember {
                    mutableStateOf(runCatching { GospelStyle.valueOf(arrangerPrefs.getString("style", GospelStyle.WORSHIP_44.name) ?: GospelStyle.WORSHIP_44.name) }.getOrDefault(GospelStyle.WORSHIP_44))
                }
                var arrangerSection by remember {
                    mutableStateOf(runCatching { ArrangementSection.valueOf(arrangerPrefs.getString("section", ArrangementSection.VERSE.name) ?: ArrangementSection.VERSE.name) }.getOrDefault(ArrangementSection.VERSE))
                }
                var arrangerBpm by remember { mutableIntStateOf(arrangerPrefs.getInt("bpm", arrangerStyle.defaultBpm).coerceIn(40, 220)) }
                var arrangerBar by remember { mutableStateOf(1L) }
                var arrangerChord by remember { mutableStateOf("—") }
                var bassLockEnabled by remember { mutableStateOf(arrangerPrefs.getBoolean("bass_lock", true)) }
                LaunchedEffect(bassLockEnabled) { chordDetector.bassLock = bassLockEnabled }
                // Cache SF2 por pista: mudanças de volume/ON não devem recarregar bancos.
                val loadedArrangerSoundFonts = remember { mutableMapOf<ArrangerTrack, String>() }
                val arrangerTracks = remember(arrangerPrefs) {
                    androidx.compose.runtime.mutableStateMapOf<ArrangerTrack, ArrangerTrackSettings>().apply {
                        ArrangerTrack.entries.forEach { track ->
                            put(track, ArrangerTrackSettings(
                                enabled = arrangerPrefs.getBoolean("${track.name}_enabled", track == ArrangerTrack.DRUMS),
                                volume = arrangerPrefs.getFloat("${track.name}_volume", 0.8f).coerceIn(0f, 1f),
                                soundFontPath = arrangerPrefs.getString("${track.name}_path", "") ?: "",
                                bank = arrangerPrefs.getInt("${track.name}_bank", 0),
                                preset = arrangerPrefs.getInt("${track.name}_preset", 0)
                            ))
                        }
                    }
                }
                val tapTempoTimes = remember { mutableListOf<Long>() }
                var arrangerStyleName by remember { mutableStateOf(arrangerPrefs.getString("style_name", "Meu Arranjo") ?: "Meu Arranjo") }
                var showArrangerRename by remember { mutableStateOf(false) }
                var arrangerRenameText by remember { mutableStateOf(arrangerStyleName) }
                val arrangerSectionSettings = remember(arrangerPrefs) {
                    androidx.compose.runtime.mutableStateMapOf<ArrangementSection, ArrangerSectionSettings>().apply {
                        ArrangementSection.entries.forEach { put(it, ArrangerSectionSettings()) }
                    }
                }
                val arrangerExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                    if (uri != null) runCatching {
                        val json = ArrangerStylePackage(arrangerStyleName, arrangerStyle, arrangerBpm, arrangerSectionSettings.toMap()).toJson()
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                    }
                }
                val arrangerImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) runCatching {
                        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: error("Arquivo vazio")
                        val imported = ArrangerStylePackage.fromJson(raw)
                        arrangerStyleName = imported.name
                        arrangerStyle = imported.style
                        arrangerBpm = imported.bpm
                        imported.sections.forEach { (section, settings) -> arrangerSectionSettings[section] = settings }
                    }.onFailure { android.util.Log.e("TMTECLAS_ARRANGER", "Falha ao importar estilo", it) }
                }

                LaunchedEffect(Unit) {
                    arrangerPrefs.getString("saved_style", null)?.let { raw ->
                        runCatching {
                            val saved = ArrangerStylePackage.fromJson(raw)
                            arrangerStyleName = saved.name
                            arrangerStyle = saved.style
                            arrangerBpm = saved.bpm
                            saved.sections.forEach { (section, settings) -> arrangerSectionSettings[section] = settings }
                        }
                    }
                    toneLibrary.clear()
                    toneLibrary.addAll(SoundBankLoader.loadSavedTones(context))
                    midiRules.clear()
                    midiRules.addAll(SoundBankLoader.loadMidiMappings(context))
                    val failedRestorePresets = mutableListOf<Int>()
                    val failedRestoreSlots = withContext(Dispatchers.IO) {
                        AudioBridge.nativeStartEngine()
                        AudioBridge.nativeSetMasterVolume(masterVolume)
                        buildList {
                            for (layer in layers.toList()) {
                                AudioBridge.nativeSetLayerEnabled(layer.index, layer.isEnabled)
                                AudioBridge.nativeSetLayerVolume(layer.index, layer.volume)
                                AudioBridge.nativeSetLayerPan(layer.index, layer.pan)
                                AudioBridge.nativeSetLayerTranspose(layer.index, layer.transposeSemitones)
                                val restored = layer.soundPath.isBlank() || AudioBridge.nativeSetLayerSoundPath(layer.index, layer.soundPath)
                                if (restored && layer.soundPath.isNotBlank() && layer.presetBank >= 0 && layer.presetProgram >= 0) {
                                    val beforeRevision = AudioBridge.nativeGetLayerPresetDiagnostics(layer.index).split('|').getOrNull(5)?.toLongOrNull() ?: 0L
                                    val queued = AudioBridge.nativeSetLayerBankPreset(layer.index, layer.presetBank, layer.presetProgram)
                                    var confirmed = false
                                    if (queued) {
                                        for (attempt in 0 until 100) {
                                            val state = AudioBridge.nativeGetLayerPresetDiagnostics(layer.index).split('|')
                                            val revision = state.getOrNull(5)?.toLongOrNull() ?: 0L
                                            if (revision > beforeRevision) {
                                                confirmed = state.getOrNull(0)?.toIntOrNull() == layer.presetBank &&
                                                    state.getOrNull(1)?.toIntOrNull() == layer.presetProgram &&
                                                    state.getOrNull(2)?.toIntOrNull() == layer.presetBank &&
                                                    state.getOrNull(3)?.toIntOrNull() == layer.presetProgram && state.getOrNull(4) == "1"
                                                break
                                            }
                                            Thread.sleep(10)
                                        }
                                    }
                                    if (!confirmed) failedRestorePresets.add(layer.index)
                                } else if (!restored) add(layer.index)
                            }
                        }
                    }
                    failedRestoreSlots.forEach { index ->
                        val layer = layers[index]
                        android.util.Log.e("TMTECLAS_SF2", "Falha ao restaurar SF2 do CH ${index + 1}: ${layer.soundPath}")
                        layers[index] = layer.copy(soundName = "", soundPath = "", presetBank = -1, presetProgram = -1)
                    }
                    failedRestorePresets.forEach { index ->
                        val layer = layers[index]
                        val message = "TinySoundFont não restaurou B${layer.presetBank} P${layer.presetProgram} no CH ${index + 1}; verificar se o preset existe no SoundFont salvo."
                        AudioBridgeGuard.lastError = message
                        android.util.Log.e("TMTECLAS_SF2", message)
                    }
                }

                fun elapsedMs(startNs: Long): Double =
                    (android.os.SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000.0

                fun applyToneToSlot(slotIndex: Int, tone: ImportedToneItem?) {
                    if (slotIndex !in 0..7) return
                    if (tone != null) lastLibraryPresetChangeAtMs[slotIndex] = android.os.SystemClock.elapsedRealtime()
                    val benchmarkId = ToneSelectionBenchmark.beginIfEnabled(
                        toneName = tone?.displayName ?: "Timbre interno",
                        fileBytes = tone?.sizeBytes ?: 0L,
                        channel = slotIndex + 1
                    )
                    val totalStartNs = android.os.SystemClock.elapsedRealtimeNanos()
                    val generation = ++toneLoadGenerations[slotIndex]
                    toneLoadJobs[slotIndex]?.cancel()
                    val previous = layers[slotIndex]
                    if (tone == null) {
                        // Solta somente as notas que estavam direcionadas a este SLOT.
                        // Não usa nativeAllNotesOff(), não altera CC64/Sustain e não toca no SLOT 8 (2º teclado).
                        activeKeyboardNoteSlots.toMap().forEach { (note, slotsForNote) ->
                            if (slotIndex in slotsForNote) {
                                safeAudio { AudioBridge.nativeNoteOff(slotIndex, note) }
                                val remaining = slotsForNote.filterNot { it == slotIndex }
                                if (remaining.isEmpty()) activeKeyboardNoteSlots.remove(note)
                                else activeKeyboardNoteSlots[note] = remaining
                            }
                        }
                        activeMidiNoteSlots.toMap().forEach { (channelAndNote, noteInstances) ->
                            for (instanceIndex in noteInstances.indices.reversed()) {
                                val slotsForInstance = noteInstances[instanceIndex]
                                if (slotIndex in slotsForInstance) {
                                    safeAudio { AudioBridge.nativeNoteOff(slotIndex, channelAndNote.second) }
                                    val remaining = slotsForInstance.filterNot { it == slotIndex }
                                    if (remaining.isEmpty()) noteInstances.removeAt(instanceIndex)
                                    else noteInstances[instanceIndex] = remaining
                                }
                            }
                            if (noteInstances.isEmpty()) activeMidiNoteSlots.remove(channelAndNote)
                        }
                        toneLoadingStates[slotIndex].value = true
                        toneLoadJobs[slotIndex] = scope.launch {
                            val loadStartNs = android.os.SystemClock.elapsedRealtimeNanos()
                            val cleared = withContext(Dispatchers.IO) {
                                toneLoadMutexes[slotIndex].withLock {
                                    currentCoroutineContext().ensureActive()
                                    AudioBridge.nativeSetLayerSoundPath(slotIndex, "")
                                }
                            }
                            if (generation != toneLoadGenerations[slotIndex]) {
                                ToneSelectionBenchmark.finish(benchmarkId, totalStartNs, false, true,
                                    loadMs = elapsedMs(loadStartNs))
                                return@launch
                            }
                            layers[slotIndex] = if (cleared) previous.copy(soundName = "", soundPath = "", presetBank = -1, presetProgram = -1) else previous
                            toneLoadingStates[slotIndex].value = false
                            ToneSelectionBenchmark.finish(benchmarkId, totalStartNs, cleared, false,
                                loadMs = elapsedMs(loadStartNs))
                        }
                        return
                    }
                    if (!tone.format.startsWith("SF2", ignoreCase = true)) {
                        importProgress = ImportProgressState(isImporting = false, currentLabel = "CH ${slotIndex + 1}",
                            statusSummary = "Este formato está salvo na biblioteca, mas não pode ser reproduzido pelo motor SF2.")
                        ToneSelectionBenchmark.finish(benchmarkId, totalStartNs, false, false, error = "Formato não reproduzível")
                        return
                    }
                    val requestedFile = java.io.File(tone.internalPath)
                    toneLoadingStates[slotIndex].value = true
                    toneLoadJobs[slotIndex] = scope.launch {
                        var resolveMs = 0.0
                        var loadMs = 0.0
                        var presetMs = 0.0
                        var cacheStatus = "MISS/RELOAD"
                        var nativeParseMs = -1.0
                        var nativeSwapWaitMs = -1.0
                        val loaded = runCatching {
                            withContext(Dispatchers.IO) {
                                toneLoadMutexes[slotIndex].withLock {
                                    currentCoroutineContext().ensureActive()
                                    val resolveStart = android.os.SystemClock.elapsedRealtimeNanos()
                                    val validLocalFile = requestedFile.isFile && requestedFile.canRead() && requestedFile.length() > 0L
                                    resolveMs = elapsedMs(resolveStart)
                                    android.util.Log.i("TMTeclasSF2", "CH ${slotIndex + 1} file_resolve_ms=${resolveMs} local=${validLocalFile} bytes=${requestedFile.length()}")
                                    if (!validLocalFile) return@withLock false
                                    val cacheCheckStart = android.os.SystemClock.elapsedRealtimeNanos()
                                    val sameSoundFont = previous.soundPath == tone.internalPath && AudioBridge.nativeIsLayerSoundFontLoaded(slotIndex)
                                    cacheStatus = if (sameSoundFont) "HIT (já ativo no canal)" else "MISS/RELOAD (ou LRU nativo)"
                                    val loadStart = android.os.SystemClock.elapsedRealtimeNanos()
                                    val ok = sameSoundFont || AudioBridge.nativeSetLayerSoundPath(slotIndex, tone.internalPath)
                                    loadMs = elapsedMs(loadStart)
                                    if (!sameSoundFont && ok) {
                                        val nativeParts = AudioBridge.nativeGetLayerSoundFontDiagnostics(slotIndex).split('|')
                                        if (nativeParts.size >= 6 && nativeParts[0] == "1") {
                                            cacheStatus = if (nativeParts[2] == "1") "HIT (LRU nativo)" else "MISS (parse novo)"
                                            nativeParseMs = nativeParts[4].toDoubleOrNull() ?: -1.0
                                            nativeSwapWaitMs = nativeParts[5].toDoubleOrNull() ?: -1.0
                                        }
                                    }
                                    if (ok && tone.bank >= 0 && tone.program >= 0) {
                                        val presetStart = android.os.SystemClock.elapsedRealtimeNanos()
                                        val beforeRevision = AudioBridge.nativeGetLayerPresetDiagnostics(slotIndex).split('|').getOrNull(5)?.toLongOrNull() ?: 0L
                                        if (!AudioBridge.nativeSetLayerBankPreset(slotIndex, tone.bank, tone.program)) {
                                            throw IllegalStateException("Fila de áudio recusou Bank ${tone.bank} / Preset ${tone.program} no CH ${slotIndex + 1}")
                                        }
                                        var confirmed = false
                                        var lastPresetState = "sem resposta do motor"
                                        for (attempt in 0 until 100) {
                                            currentCoroutineContext().ensureActive()
                                            val state = AudioBridge.nativeGetLayerPresetDiagnostics(slotIndex).split('|')
                                            lastPresetState = state.joinToString("|")
                                            val revision = state.getOrNull(5)?.toLongOrNull() ?: 0L
                                            if (revision > beforeRevision) {
                                                confirmed = state.getOrNull(0)?.toIntOrNull() == tone.bank &&
                                                    state.getOrNull(1)?.toIntOrNull() == tone.program &&
                                                    state.getOrNull(2)?.toIntOrNull() == tone.bank &&
                                                    state.getOrNull(3)?.toIntOrNull() == tone.program &&
                                                    state.getOrNull(4) == "1"
                                                break
                                            }
                                            delay(10)
                                        }
                                        presetMs = elapsedMs(presetStart)
                                        if (!confirmed) {
                                            val errorMessage = "TinySoundFont não confirmou B${tone.bank} P${tone.program} no CH ${slotIndex + 1}; estado=$lastPresetState"
                                            AudioBridgeGuard.lastError = errorMessage
                                            android.util.Log.e("TMTECLAS_SF2", errorMessage)
                                            throw IllegalStateException(errorMessage)
                                        }
                                    }
                                    android.util.Log.i("TMTeclasSF2_BENCH", "CH ${slotIndex + 1} cache=${cacheStatus} cache_check_ms=${elapsedMs(cacheCheckStart)} kotlin_load_call_ms=${loadMs} native_parse_ms=${nativeParseMs} native_swap_wait_ms=${nativeSwapWaitMs} select_preset_ms=${presetMs}")
                                    ok
                                }
                            }
                        }.getOrElse { error ->
                            if (error !is kotlinx.coroutines.CancellationException) {
                                AudioBridgeGuard.lastError = "CH ${slotIndex + 1}: ${error.message ?: "falha ao carregar SF2"}"
                                android.util.Log.e("TMTECLAS_SF2", "Falha ao carregar SF2 no CH ${slotIndex + 1}", error)
                            }
                            false
                        }
                        if (!isActive || generation != toneLoadGenerations[slotIndex]) {
                            ToneSelectionBenchmark.finish(benchmarkId, totalStartNs, false, true, resolveMs, loadMs, presetMs)
                            return@launch
                        }
                        toneLoadingStates[slotIndex].value = false
                        if (!loaded) {
                            AudioBridgeGuard.lastError = "CH ${slotIndex + 1}: falha ao ativar ${tone.displayName}; timbre anterior mantido"
                            ToneSelectionBenchmark.finish(benchmarkId, totalStartNs, false, false, resolveMs, loadMs, presetMs, error = "Falha ao carregar/ativar")
                            return@launch
                        }
                        layers[slotIndex] = previous.copy(soundName = "${tone.displayName} (${tone.format})",
                            soundPath = tone.internalPath, presetBank = tone.bank, presetProgram = tone.program)
                        ToneSelectionBenchmark.finish(benchmarkId, totalStartNs, true, false, resolveMs, loadMs, presetMs,
                            cache = cacheStatus, fileBytes = tone.sizeBytes,
                            nativeParseMs = nativeParseMs, nativeSwapWaitMs = nativeSwapWaitMs)
                    }
                }

                fun executeMappedRule(rule: MidiMappingRule, isNoteOn: Boolean, value0To127: Int) {
                    val norm = (value0To127 / 127f).coerceIn(0f, 1f)
                    val sIdx = rule.slotIndex.coerceIn(0, 7)
                    when (rule.targetAction) {
                        "SLOT_VOL" -> {
                            val enabledByVolume = norm > 0.001f
                            layers[sIdx] = layers[sIdx].copy(volume = norm, isEnabled = enabledByVolume)
                            safeAudio {
                                AudioBridge.nativeSetLayerEnabled(sIdx, enabledByVolume)
                                AudioBridge.nativeSetLayerVolume(sIdx, norm)
                            }
                        }
                        "SLOT_TOGGLE" -> {
                            if (isNoteOn || value0To127 >= 64) {
                                val nextEnabled = !layers[sIdx].isEnabled && layers[sIdx].volume > 0.001f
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
                        "SECOND_KEYBOARD_VOL" -> {
                            val enabledByVolume = norm > 0.001f
                            safeAudio {
                                AudioBridge.nativeSetLayerEnabled(8, enabledByVolume)
                                AudioBridge.nativeSetLayerVolume(8, norm)
                            }
                            context.getSharedPreferences("tmteclas_second_keyboard", android.content.Context.MODE_PRIVATE)
                                .edit().putFloat("volume", norm).apply()
                        }
                        "SUSTAIN" -> {
                            val down = if (rule.controlType == "CC") value0To127 >= 64 else isNoteOn
                            safeAudio { (0..7).forEach { slot -> AudioBridge.nativeSetLayerSustain(slot, down) } }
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
                    lastMidiSummary = if (learnTargetAction == "SECOND_KEYBOARD_VOL") {
                        "Aprendido: $type $number -> Volume do Segundo Teclado"
                    } else {
                        "Aprendido: $type $number -> ${learnTargetAction} (Slot ${learnTargetSlot + 1})"
                    }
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
                            importProgress = ImportProgressState(
                                isImporting = true,
                                currentLabel = "Arquivo selecionado",
                                statusSummary = "Importando arquivo para a biblioteca..."
                            )
                            try {
                                val updated = SoundBankLoader.importSingleFile(context, uri) { prog ->
                                    importProgress = prog
                                }
                                toneLibrary.clear()
                                toneLibrary.addAll(updated)
                                // O item importado fica no final da lista; só autoatribui se for SF2.
                                updated.lastOrNull()
                                    ?.takeIf { it.format.startsWith("SF2", ignoreCase = true) }
                                    ?.let { latest -> applyToneToSlot(selectedSlot, latest) }
                            } catch (error: Exception) {
                                android.util.Log.e("TMTECLAS_IMPORT", "Falha ao importar arquivo", error)
                                importProgress = ImportProgressState(
                                    isImporting = false,
                                    statusSummary = "Falha ao importar arquivo: ${error.localizedMessage ?: "verifique o formato e tente novamente."}"
                                )
                            }
                        }
                    }
                }

                val folderTreePicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { treeUri ->
                    if (treeUri != null) {
                        try {
                            // A biblioteca só precisa ler a pasta de origem; não solicita
                            // permissão de escrita desnecessária ao provedor SAF.
                            context.contentResolver.takePersistableUriPermission(
                                treeUri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION
                            )
                        } catch (_: Exception) {
                        }
                        scope.launch {
                            importProgress = ImportProgressState(
                                isImporting = true,
                                currentLabel = "Pasta selecionada",
                                statusSummary = "Lendo arquivos da pasta..."
                            )
                            try {
                                val updated = SoundBankLoader.importFolderTree(context, treeUri) { prog ->
                                    importProgress = prog
                                }
                                toneLibrary.clear()
                                toneLibrary.addAll(updated)
                                if (layers[selectedSlot].soundPath.isEmpty()) {
                                    // Só atribui automaticamente um preset SF2 reproduzível.
                                    // WAV é armazenado, mas o motor atual ainda não o reproduz.
                                    updated.lastOrNull { it.format.startsWith("SF2", ignoreCase = true) }
                                        ?.let { applyToneToSlot(selectedSlot, it) }
                                }
                            } catch (error: Exception) {
                                android.util.Log.e("TMTECLAS_IMPORT", "Falha ao importar pasta", error)
                                importProgress = ImportProgressState(
                                    isImporting = false,
                                    statusSummary = "Falha ao importar pasta: ${error.localizedMessage ?: "selecione outra pasta e tente novamente."}"
                                )
                            }
                        }
                    }
                }

                val midiManager = remember {
                    MidiControllerManager(
                        context = context,
                        onControllerStatusChange = { status ->
                            midiStatus = status
                            if (status.contains("conect", ignoreCase = true) && !status.contains("desconect", ignoreCase = true)) {
                                midiConnectedAtMs = android.os.SystemClock.elapsedRealtime()
                            }
                        },
                        onMidiDevicesChange = { devices -> availableMidiDevices = devices },
                        onMidiControlChange = { cc, channel, value ->
                            val arrangerTrack = ArrangerTrack.entries.firstOrNull { it.midiChannel == channel }
                            if (arrangerTrack != null && (cc == 7 || cc == 11 || cc == 80)) {
                                val current = arrangerTracks[arrangerTrack] ?: ArrangerTrackSettings()
                                arrangerTracks[arrangerTrack] = if (cc == 80) current.copy(enabled = value >= 64 && current.volume > 0.001f) else {
                                    val volume = value / 127f
                                    current.copy(volume = volume, enabled = volume > 0.001f)
                                }
                            }
                            lastMidiSummary = "CC $cc: $value (Ch ${channel + 1})"
                            // O aprendizado e os mapeamentos podem usar qualquer canal MIDI (1–16).
                            // Só os comandos padrão de voz/sustain ficam limitados aos SLOTs 1–8.
                            if (midiLearnArmed && cc != 64) {
                                handleMidiLearnCapture("CC", cc, channel)
                                return@MidiControllerManager
                            }
                            midiRules.filter { it.controlType == "CC" && it.controlNumber == cc && it.channel == channel }.forEach { rule ->
                                executeMappedRule(rule, isNoteOn = value >= 64, value0To127 = value)
                            }
                            if (channel !in 0..7) return@MidiControllerManager
                            val midiSlot = channel
                            if (cc == 64) {
                                safeAudio { AudioBridge.nativeSetLayerSustain(midiSlot, value >= 64) }
                            }
                            // CC120 (All Sound Off) e CC123 (All Notes Off) limpam também
                            // o sustain do canal para impedir notas retidas após PANIC/USB.
                            if (cc == 120 || cc == 123) {
                                safeAudio { AudioBridge.nativeSetLayerSustain(midiSlot, false) }
                            }
                        },
                        onMidiNoteOn = { note, channel, velocity ->
                            val displayKey = channel to note
                            activeMidiDisplayKeyCounts[displayKey] = (activeMidiDisplayKeyCounts[displayKey] ?: 0) + 1
                            activeMidiDisplayKeys = activeMidiDisplayKeys + displayKey
                            midiKeyboardFocusNote = note
                            chordDetector.noteOn(note, channel, velocity)
                            lastMidiSummary = "Nota $note • Vel $velocity (Ch ${channel + 1})"
                            if (channel in 0..7 && velocity > 0) activeNoteSlot = channel
                            // MIDI Learn e regras explícitas continuam válidos nos 16 canais.
                            if (midiLearnArmed && velocity > 0) {
                                handleMidiLearnCapture("NOTE", note, channel)
                                return@MidiControllerManager
                            }
                            val noteRules = midiRules.filter { it.controlType == "NOTE" && it.controlNumber == note && it.channel == channel }
                            if (noteRules.isNotEmpty()) {
                                noteRules.forEach { rule ->
                                    executeMappedRule(rule, isNoteOn = true, value0To127 = velocity)
                                }
                            } else {
                                // Em CAMADAS, qualquer canal de entrada toca todos os SLOTs ativos.
                                // Fora do modo, preserva o roteamento individual CH 1–8.
                                val targetSlots = if (layerModeEnabled) {
                                    layers.filter { it.isEnabled && it.volume > 0.005f }.map { it.index }
                                } else if (channel in 0..7) {
                                    layers.getOrNull(channel)?.takeIf { it.isEnabled && it.volume > 0.005f }?.let { listOf(it.index) } ?: emptyList()
                                } else emptyList()
                                activeMidiNoteSlots.getOrPut(channel to note) { mutableListOf() }.add(targetSlots)
                                targetSlots.forEach { slot -> safeAudio { AudioBridge.nativeNoteOn(slot, note, velocity) } }
                            }
                        },
                        onMidiNoteOff = { note, channel ->
                            val displayKey = channel to note
                            val displayCount = (activeMidiDisplayKeyCounts[displayKey] ?: 0) - 1
                            if (displayCount <= 0) {
                                activeMidiDisplayKeyCounts.remove(displayKey)
                                activeMidiDisplayKeys = activeMidiDisplayKeys - displayKey
                            } else {
                                activeMidiDisplayKeyCounts[displayKey] = displayCount
                            }
                            midiKeyboardFocusNote = activeMidiDisplayKeys.lastOrNull()?.second ?: -1
                            chordDetector.noteOff(note, channel)
                            if (channel in 0..7) activeNoteSlot = -1
                            val noteRules = midiRules.filter { it.controlType == "NOTE" && it.controlNumber == note && it.channel == channel }
                            if (noteRules.isEmpty()) {
                                val noteInstances = activeMidiNoteSlots[channel to note]
                                val slots = if (noteInstances.isNullOrEmpty()) {
                                    // Note Off sem Note On roteado não pode atingir um SLOT por fallback.
                                    emptyList()
                                } else {
                                    val firstInstance = noteInstances.removeAt(0)
                                    if (noteInstances.isEmpty()) activeMidiNoteSlots.remove(channel to note)
                                    firstInstance
                                }
                                slots.forEach { slot -> safeAudio { AudioBridge.nativeNoteOff(slot, note) } }
                            }
                        },
                        onMidiProgramChange = { program, bank, channel ->
                            lastMidiSummary = "Timbre MIDI: Programa ${program + 1} • Banco $bank (Ch ${channel + 1})"
                            if (channel !in 0..7) return@MidiControllerManager
                            val midiSlot = channel
                            val now = android.os.SystemClock.elapsedRealtime()
                            val isStartupDefaultProgram = bank == 0 && program == 0 &&
                                (now - midiConnectedAtMs in 0..1500L || now - lastLibraryPresetChangeAtMs[midiSlot] in 0..1000L)
                            if (isStartupDefaultProgram) {
                                lastMidiSummary = "Program Change 0 inicial ignorado no CH ${midiSlot + 1}; preset local preservado"
                                android.util.Log.i("TMTECLAS_MIDI", lastMidiSummary)
                                return@MidiControllerManager
                            }
                            val targetLayer = layers.getOrNull(midiSlot)
                            if (targetLayer != null && targetLayer.soundPath.isNotBlank()) {
                                val beforeRevision = AudioBridge.nativeGetLayerPresetDiagnostics(midiSlot).split('|').getOrNull(5)?.toLongOrNull() ?: 0L
                                if (!AudioBridge.nativeSetLayerBankPreset(midiSlot, bank, program)) {
                                    val message = "Fila de áudio recusou MIDI Bank $bank / Program $program no CH ${midiSlot + 1}"
                                    AudioBridgeGuard.lastError = message
                                    android.util.Log.e("TMTECLAS_MIDI", message)
                                } else scope.launch {
                                    val applied = withContext(Dispatchers.IO) {
                                        for (attempt in 0 until 100) {
                                            val state = AudioBridge.nativeGetLayerPresetDiagnostics(midiSlot).split('|')
                                            val revision = state.getOrNull(5)?.toLongOrNull() ?: 0L
                                            if (revision > beforeRevision) {
                                                return@withContext state.getOrNull(0)?.toIntOrNull() == bank &&
                                                    state.getOrNull(1)?.toIntOrNull() == program &&
                                                    state.getOrNull(2)?.toIntOrNull() == bank &&
                                                    state.getOrNull(3)?.toIntOrNull() == program &&
                                                    state.getOrNull(4) == "1"
                                            }
                                            delay(10)
                                        }
                                        false
                                    }
                                    if (applied) {
                                        layers[midiSlot] = layers[midiSlot].copy(presetBank = bank, presetProgram = program)
                                    } else {
                                        val message = "TinySoundFont rejeitou MIDI Bank $bank / Program $program no CH ${midiSlot + 1}"
                                        AudioBridgeGuard.lastError = message
                                        android.util.Log.e("TMTECLAS_MIDI", message)
                                    }
                                }
                            }
                        },
                        onMidiPitchBend = { value14, channel ->
                            if (channel !in 0..7) return@MidiControllerManager
                            val semitones = ((value14 - 8192) / 8192f) * 2.0f
                            safeAudio { AudioBridge.nativeSetLayerPitchBend(channel, semitones) }
                        },
                        onLastMidiEvent = { ev -> lastMidiEvent = ev }
                    )
                }

                LaunchedEffect(arrangerTracks.toMap()) {
                    val failedSoundFonts = withContext(Dispatchers.IO) {
                        buildList {
                            arrangerTracks.forEach { (track, settings) ->
                                arrangerPrefs.edit()
                                    .putBoolean("${track.name}_enabled", settings.enabled)
                                    .putFloat("${track.name}_volume", settings.volume)
                                    .putString("${track.name}_path", settings.soundFontPath)
                                    .putInt("${track.name}_bank", settings.bank)
                                    .putInt("${track.name}_preset", settings.preset)
                                    .apply()
                                runCatching {
                                    if (!AudioBridgeGuard.ensureLoaded("tmteclas_audio")) {
                                        false
                                    } else {
                                        AudioBridge.nativeSetLayerEnabled(track.layer, settings.enabled)
                                        AudioBridge.nativeSetLayerVolume(track.layer, settings.volume)
                                        val cachedPath = loadedArrangerSoundFonts[track]
                                        val cachedFontStillLoaded = cachedPath == settings.soundFontPath &&
                                            AudioBridge.nativeIsLayerSoundFontLoaded(track.layer)
                                        val loaded = if (cachedFontStillLoaded) {
                                            true
                                        } else {
                                            AudioBridge.nativeSetLayerSoundPath(track.layer, settings.soundFontPath).also { success ->
                                                if (success) loadedArrangerSoundFonts[track] = settings.soundFontPath
                                                else loadedArrangerSoundFonts.remove(track)
                                            }
                                        }
                                        if (loaded) {
                                            AudioBridge.nativeSetLayerBankPreset(track.layer, settings.bank, settings.preset)
                                        }
                                        loaded
                                    }
                                }.onFailure { error ->
                                    AudioBridgeGuard.lastError = "Arranjador • ${track.title}: ${error.message ?: "falha ao carregar SF2"}"
                                }.getOrElse { false }.let { loaded ->
                                    if (settings.soundFontPath.isNotBlank() && !loaded) add(track)
                                }
                            }
                        }
                    }
                    failedSoundFonts.forEach { track ->
                        val current = arrangerTracks[track] ?: ArrangerTrackSettings()
                        arrangerTracks[track] = current.copy(soundFontPath = "", enabled = false)
                        AudioBridgeGuard.lastError = "Arranjador • ${track.title}: não foi possível carregar o SF2. A seleção foi desativada; verifique o arquivo."
                    }
                }

                LaunchedEffect(arrangerPlaying, arrangerStyle, arrangerBpm) {
                    if (!arrangerPlaying) return@LaunchedEffect
                    val engine = arrangerEngine
                    engine.setStyle(arrangerStyle)
                    engine.setTempo(arrangerBpm)
                    val activeNotes = java.util.Collections.synchronizedSet(mutableSetOf<Pair<ArrangerTrack, Int>>())
                    var currentBar = arrangerBar
                    var barsInSection = 0
                    var lastSection = arrangerSection
                    try {
                        while (isActive) {
                            if (arrangerSection != lastSection) {
                                barsInSection = 0
                                lastSection = arrangerSection
                            }
                            engine.setSection(arrangerSection)
                            val chord = withContext(Dispatchers.Default) { chordDetector.current() }
                            arrangerChord = chord?.displayName ?: "—"
                            val sectionConfig = (arrangerSectionSettings[arrangerSection] ?: ArrangerSectionSettings()).normalized()
                            engine.setAutoFillBars(sectionConfig.bars)
                            val events = withContext(Dispatchers.Default) {
                                engine.generateBar(chord, currentBar.toInt()).filter { event ->
                                    val essential = event.role == com.tmteclas.app.arranger.ArrangerEvent.Role.BASS ||
                                        event.role == com.tmteclas.app.arranger.ArrangerEvent.Role.PAD ||
                                        event.role == com.tmteclas.app.arranger.ArrangerEvent.Role.DRUM_KICK ||
                                        event.role == com.tmteclas.app.arranger.ArrangerEvent.Role.DRUM_SNARE
                                    essential || Math.floorMod(event.step * 17 + currentBar.toInt() * 13 + event.midiNote, 100) < (sectionConfig.density * 100).toInt()
                                }
                            }
                            val steps = if (arrangerStyle == GospelStyle.WORSHIP_68) 12 else 16
                            val stepMs = (60_000.0 / arrangerBpm.coerceIn(40, 220) / 4.0).toLong().coerceAtLeast(1L)
                            val startAt = System.currentTimeMillis()
                            // Section KIT/BAIXO are fallbacks. An explicitly assigned SF2
                            // owns its bank/program and must not be overwritten every bar.
                            val selectedTrackTones = arrangerTracks.toMap()
                            withContext(Dispatchers.IO) {
                                if (selectedTrackTones[ArrangerTrack.DRUMS]?.soundFontPath.isNullOrBlank()) {
                                    safeAudio { AudioBridge.nativeSetLayerBankPreset(ArrangerTrack.DRUMS.layer, 128, sectionConfig.drumKit) }
                                }
                                if (selectedTrackTones[ArrangerTrack.BASS]?.soundFontPath.isNullOrBlank()) {
                                    safeAudio { AudioBridge.nativeSetLayerBankPreset(ArrangerTrack.BASS.layer, 0, sectionConfig.bassPreset) }
                                }
                            }
                            for (step in 0 until steps) {
                                if (!isActive || !arrangerPlaying) break
                                val swingDelay = if (step % 2 == 1) (stepMs * sectionConfig.swing).toLong() else 0L
                                val target = startAt + step * stepMs + swingDelay
                                val wait = target - System.currentTimeMillis()
                                if (wait > 0) delay(wait)
                                val activeTracks = arrangerTracks.toMap()
                                val stepEvents = events.filter { it.step == step }
                                withContext(Dispatchers.Default) {
                                    stepEvents.forEach { event ->
                                        val track = event.role.track()
                                        val settings = activeTracks[track] ?: return@forEach
                                        if (!settings.enabled || (settings.soundFontPath.isBlank() && track != ArrangerTrack.DRUMS && track != ArrangerTrack.BASS)) return@forEach
                                        val velocity = (event.velocity * settings.volume).toInt().coerceIn(1, 127)
                                        AudioBridge.nativeNoteOn(track.layer, event.midiNote, velocity)
                                        midiManager.sendNoteOn(event.midiNote, velocity, track.midiChannel)
                                        val activeKey = track to event.midiNote
                                        activeNotes.add(activeKey)
                                        launch(Dispatchers.Default) {
                                            try {
                                                delay((event.durationSteps * stepMs).coerceAtLeast(35L))
                                            } finally {
                                                AudioBridge.nativeNoteOff(track.layer, event.midiNote)
                                                midiManager.sendNoteOff(event.midiNote, track.midiChannel)
                                                activeNotes.remove(activeKey)
                                            }
                                        }
                                    }
                                }
                            }
                            currentBar++
                            arrangerBar = currentBar
                            barsInSection++
                            val autoSection = engine.advanceBar()
                            if (autoSection == ArrangementSection.FILL) {
                                arrangerSection = ArrangementSection.FILL
                                barsInSection = 0
                            } else if (barsInSection >= sectionConfig.bars) {
                                barsInSection = 0
                                arrangerSection = when (arrangerSection) {
                                    ArrangementSection.INTRO -> ArrangementSection.VERSE
                                    ArrangementSection.VERSE, ArrangementSection.MAIN_A -> ArrangementSection.CHORUS
                                    ArrangementSection.CHORUS, ArrangementSection.MAIN_B -> ArrangementSection.VERSE
                                    ArrangementSection.BRIDGE -> ArrangementSection.CHORUS
                                    ArrangementSection.FILL, ArrangementSection.FILL_IN, ArrangementSection.BREAK -> ArrangementSection.CHORUS
                                    ArrangementSection.ENDING -> ArrangementSection.ENDING
                                }
                            } else if (autoSection != arrangerSection) {
                                arrangerSection = autoSection
                            }
                            arrangerPrefs.edit()
                                .putString("style", arrangerStyle.name)
                                .putString("section", arrangerSection.name)
                                .putInt("bpm", arrangerBpm)
                                .putBoolean("bass_lock", bassLockEnabled)
                                .apply()
                            midiManager.updateLaunchkeyArranger(arrangerStyle.title, arrangerChord, "BAR ${currentBar}")
                        }
                    } finally {
                        // STOP, troca de estilo/BPM ou saída da tela não podem deixar notas do Arranger presas.
                        val pendingNotes = synchronized(activeNotes) {
                            activeNotes.toList().also { activeNotes.clear() }
                        }
                        withContext(kotlinx.coroutines.NonCancellable + Dispatchers.Default) {
                            pendingNotes.forEach { (track, note) ->
                                AudioBridge.nativeNoteOff(track.layer, note)
                                midiManager.sendNoteOff(note, track.midiChannel)
                            }
                        }
                    }
                }

                DisposableEffect(Unit) {
                    safeAudio { AudioBridge.nativeStartEngine() }
                    midiManager.start()
                    onDispose {
                        midiManager.stop()
                        safeAudio { AudioBridge.nativeAllNotesOff() }
                    }
                }

                LaunchedEffect(
                    selectedSlot,
                    layers[selectedSlot].soundName,
                    layers[selectedSlot].isEnabled,
                    layers[selectedSlot].volume
                ) {
                    val activeLayer = layers[selectedSlot]
                    midiManager.updateLaunchkeyDisplay(
                        slot = selectedSlot,
                        toneName = activeLayer.soundName,
                        enabled = activeLayer.isEnabled,
                        volume = activeLayer.volume
                    )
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
                        title = { Text("O Teclas ao Senhor encontrou um problema") },
                        text = {
                            androidx.compose.foundation.layout.Column {
                                Text(
                                    "O relatório abaixo ajuda a identificar por que o aplicativo fechou ou apresentou uma falha. Copie ou compartilhe e envie aqui para análise.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 10.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(text = errMsg, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        },
                        confirmButton = {
                            androidx.compose.foundation.layout.Row(
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                            ) {
                                androidx.compose.material3.TextButton(onClick = {
                                    val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Diagnóstico Teclas ao Senhor", errMsg))
                                    android.widget.Toast.makeText(this@MainActivity, "Relatório copiado", android.widget.Toast.LENGTH_SHORT).show()
                                }) { Text("COPIAR") }
                                androidx.compose.material3.TextButton(onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Diagnóstico — Teclas ao Senhor")
                                        putExtra(Intent.EXTRA_TEXT, errMsg)
                                    }
                                    startActivity(Intent.createChooser(send, "Compartilhar diagnóstico"))
                                }) { Text("COMPARTILHAR") }
                                Button(onClick = { diagText = null }) { Text("FECHAR") }
                            }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = {
                                crashFile.delete()
                                AudioBridgeGuard.lastError = null
                                diagText = null
                            }) { Text("LIMPAR") }
                        }
                    )
                }

                if (showArrangerRename) {
                    AlertDialog(
                        onDismissRequest = { showArrangerRename = false },
                        title = { Text("Renomear estilo") },
                        text = { OutlinedTextField(value = arrangerRenameText, onValueChange = { arrangerRenameText = it.take(48) }, label = { Text("Nome do arranjo") }, singleLine = true) },
                        confirmButton = {
                            Button(onClick = {
                                arrangerStyleName = arrangerRenameText.trim().ifBlank { "Meu Arranjo" }
                                arrangerPrefs.edit().putString("style_name", arrangerStyleName).apply()
                                showArrangerRename = false
                            }) { Text("SALVAR") }
                        },
                        dismissButton = { Button(onClick = { showArrangerRename = false }) { Text("CANCELAR") } }
                    )
                }

                var sceneExportName by remember { mutableStateOf("Minha cena") }
                var showSceneExportDialog by remember { mutableStateOf(false) }
                val sceneExportLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri != null) runCatching {
                        // Sincroniza a cena Montage ativa com os valores ao vivo antes do backup.
                        val montagePrefs = context.getSharedPreferences("tmteclas_montage_scenes", android.content.Context.MODE_PRIVATE)
                        val activeScene = montagePrefs.getInt("active_scene", 0).coerceIn(0, 7)
                        val liveScene = org.json.JSONArray()
                        layers.sortedBy { it.index }.forEach { layer ->
                            liveScene.put(org.json.JSONObject().apply {
                                put("i", layer.index); put("n", layer.soundName); put("p", layer.soundPath)
                                put("b", layer.presetBank); put("g", layer.presetProgram); put("e", layer.isEnabled)
                                put("v", layer.volume.toDouble()); put("a", layer.pan.toDouble()); put("t", layer.transposeSemitones)
                            })
                        }
                        check(montagePrefs.edit().putString("scene_$activeScene", liveScene.toString()).commit()) {
                            "Não foi possível sincronizar a cena ativa antes da exportação."
                        }
                        val payload = SceneBackup.export(context, sceneExportName)
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(payload) }
                            ?: error("Não foi possível gravar o arquivo escolhido.")
                        android.widget.Toast.makeText(context, "Cena exportada com sucesso.", android.widget.Toast.LENGTH_LONG).show()
                    }.onFailure {
                        android.util.Log.e("TMTECLAS_SCENE", "Falha ao exportar cena", it)
                        android.widget.Toast.makeText(context, "Falha ao exportar: ${it.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
                val sceneImportLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) runCatching {
                        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Não foi possível ler o arquivo da cena.")
                        val restoredName = SceneBackup.restore(context, raw)
                        android.widget.Toast.makeText(context, "Cena '$restoredName' importada. Reabrindo o palco...", android.widget.Toast.LENGTH_LONG).show()
                        recreate()
                    }.onFailure {
                        android.util.Log.e("TMTECLAS_SCENE", "Falha ao importar cena", it)
                        android.widget.Toast.makeText(context, "Falha ao importar: ${it.localizedMessage}", android.widget.Toast.LENGTH_LONG).show()
                    }
                }

                if (showSceneExportDialog) {
                    AlertDialog(
                        onDismissRequest = { showSceneExportDialog = false },
                        title = { Text("Exportar cena completa") },
                        text = {
                            androidx.compose.foundation.layout.Column {
                                Text("Salva canais, timbres/presets, volumes, PAN, estados, cenas Montage, Segundo Teclado e Arranjador.")
                                OutlinedTextField(
                                    value = sceneExportName,
                                    onValueChange = { sceneExportName = it.take(48) },
                                    label = { Text("Nome da cena") },
                                    singleLine = true
                                )
                                Text("Os arquivos SF2 não são duplicados no pacote: eles continuam na Biblioteca local e são referenciados pela cena.")
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                showSceneExportDialog = false
                                val safeName = sceneExportName.trim().ifBlank { "Minha cena" }
                                    .replace(Regex("[^A-Za-z0-9 _-]"), "_")
                                sceneExportName = safeName
                                sceneExportLauncher.launch("$safeName.tmteclas-scene.json")
                            }) { Text("EXPORTAR") }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { showSceneExportDialog = false }) { Text("CANCELAR") }
                        }
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = OledPalette.Background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (showMidiLearnConfirm) {
                            val matchingMappings = midiRules.filter {
                                it.targetAction == pendingLearnAction &&
                                    (pendingLearnAction == "MASTER_VOL" || it.slotIndex == pendingLearnSlot)
                            }
                            AlertDialog(
                                onDismissRequest = { showMidiLearnConfirm = false },
                                title = { Text("CONTROLE MIDI") },
                                text = {
                                    Text(
                                        when (pendingLearnAction) {
                                            "MASTER_VOL" -> "Volume MASTER. Escolha mapear um controle físico ou remover o mapeamento atual."
                                            "SECOND_KEYBOARD_VOL" -> "Volume do Segundo Teclado. Escolha mapear um controle físico ou remover o mapeamento atual."
                                            else -> "Volume do SLOT ${pendingLearnSlot + 1}. Escolha mapear um controle físico ou remover o mapeamento atual."
                                        }
                                    )
                                },
                                confirmButton = {
                                    androidx.compose.foundation.layout.Row(
                                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(onClick = {
                                            learnTargetAction = pendingLearnAction
                                            learnTargetSlot = pendingLearnSlot
                                            midiLearnArmed = true
                                            showMidiLearnConfirm = false
                                            lastMidiSummary = "Aguardando controle MIDI para ${pendingLearnAction}..."
                                        }) { Text("MAPEAR") }
                                        if (matchingMappings.isNotEmpty()) {
                                            Button(
                                                onClick = {
                                                    val removed = matchingMappings.map { it.id }.toSet()
                                                    midiRules.removeAll { it.id in removed }
                                                    SoundBankLoader.saveMidiMappings(context, midiRules.toList())
                                                    showMidiLearnConfirm = false
                                                    lastMidiSummary = "Mapeamento removido: ${pendingLearnAction}"
                                                },
                                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = androidx.compose.ui.graphics.Color(0xFF8B252D))
                                            ) { Text("REMOVER MAPEAMENTO") }
                                        }
                                    }
                                },
                                dismissButton = {
                                    Button(onClick = { showMidiLearnConfirm = false }) { Text("CANCELAR") }
                                }
                            )
                        }
                        TMTeclasStageScreen(
                                midiStatus = midiStatus,
                                availableMidiDevices = availableMidiDevices,
                                lastMidiSummary = lastMidiSummary,
                                lastMidiEvent = lastMidiEvent,
                                midiPortDiagnostics = midiManager.diagnosticSnapshot(),
                                masterVolume = masterVolume,
                                layers = layers.toList(),
                                toneLoadingStates = toneLoadingStates,
                                selectedSlotIndex = selectedSlot,
                                layerModeEnabled = layerModeEnabled,
                                onToggleLayerMode = { layerModeEnabled = !layerModeEnabled },
                                activeMidiNotes = activeMidiDisplayKeys.mapTo(mutableSetOf()) { it.second },
                                midiFocusNote = midiKeyboardFocusNote,
                                activeNoteSlot = activeNoteSlot,
                                soloedSlot = soloedSlot,
                                toneLibrary = toneLibrarySnapshot,
                                importProgress = importProgress,
                                midiLearnArmed = midiLearnArmed,
                                learnTargetAction = learnTargetAction,
                                learnTargetSlot = learnTargetSlot,
                                midiRules = midiRules.toList(),
                                onSelectSlot = { idx -> selectedSlot = idx.coerceIn(0, 7) },
                                onToggleSlot = { idx ->
                                    val s = idx.coerceIn(0, 7)
                                    val next = !layers[s].isEnabled && layers[s].volume > 0.001f
                                    layers[s] = layers[s].copy(isEnabled = next)
                                    safeAudio { AudioBridge.nativeSetLayerEnabled(s, next) }
                                },
                                onSoloSlot = { idx ->
                                    val s = idx.coerceIn(0, 7)
                                    if (soloedSlot == s) {
                                        soloRestoreStates.forEach { (slot, wasEnabled) ->
                                            val restoredEnabled = wasEnabled && layers[slot].volume > 0.001f
                                            layers[slot] = layers[slot].copy(isEnabled = restoredEnabled)
                                            safeAudio { AudioBridge.nativeSetLayerEnabled(slot, restoredEnabled) }
                                        }
                                        soloRestoreStates.clear()
                                        soloedSlot = -1
                                    } else {
                                        if (soloedSlot == -1) {
                                            layers.forEach { soloRestoreStates[it.index] = it.isEnabled }
                                        } else {
                                            soloRestoreStates.forEach { (slot, wasEnabled) ->
                                                layers[slot] = layers[slot].copy(isEnabled = wasEnabled)
                                                safeAudio { AudioBridge.nativeSetLayerEnabled(slot, wasEnabled) }
                                            }
                                        }
                                        layers.forEach { layer ->
                                            val enabled = layer.index == s && layer.volume > 0.001f
                                            layers[layer.index] = layers[layer.index].copy(isEnabled = enabled)
                                            safeAudio { AudioBridge.nativeSetLayerEnabled(layer.index, enabled) }
                                        }
                                        soloedSlot = s
                                    }
                                },
                                onChangeSlotPan = { idx, pan ->
                                    val s = idx.coerceIn(0, 7)
                                    // O callback recebe PAN em faixa real: -1 (esquerda), 0 (centro), +1 (direita).
                                    // Não remapear para 0..1: isso fazia o valor 0 (centro) virar esquerda.
                                    val p = pan.coerceIn(-1f, 1f)
                                    layers[s] = layers[s].copy(pan = p)
                                    safeAudio { AudioBridge.nativeSetLayerPan(s, p) }
                                },
                                onChangeSlotVolume = { idx, vol ->
                                    val s = idx.coerceIn(0, 7)
                                    selectedSlot = s
                                    val v = vol.coerceIn(0f, 1f)
                                    val enabledByVolume = v > 0.001f
                                    layers[s] = layers[s].copy(volume = v, isEnabled = enabledByVolume)
                                    safeAudio {
                                        AudioBridge.nativeSetLayerEnabled(s, enabledByVolume)
                                        AudioBridge.nativeSetLayerVolume(s, v)
                                    }
                                    // Cada SLOT controla a expressão MIDI (CC11) do seu canal 1–8.
                                    midiManager.sendControlChange(11, (v * 127f).roundToInt(), s)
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
                                    // O MASTER aplica volume MIDI geral (CC7) aos 16 canais.
                                    val midiVolume = (v * 127f).roundToInt()
                                    for (channel in 0..15) {
                                        midiManager.sendControlChange(7, midiVolume, channel)
                                    }
                                },
                                onRequestMidiLearn = { action, slotIdx ->
                                    pendingLearnAction = action
                                    pendingLearnSlot = slotIdx.coerceIn(0, 8)
                                    showMidiLearnConfirm = true
                                },
                                onCheckForUpdates = checkForUpdates,
                                onExportScene = { showSceneExportDialog = true },
                                onImportScene = { sceneImportLauncher.launch(arrayOf("application/json", "text/json", "application/octet-stream")) },
                                onPanic = {
                                    activeKeyboardNoteSlots.clear()
                                    activeMidiNoteSlots.clear()
                                    activeMidiDisplayKeyCounts.clear()
                                    activeMidiDisplayKeys = emptySet()
                                    midiKeyboardFocusNote = -1
                                    safeAudio { AudioBridge.nativeAllNotesOff() }
                                    midiManager.sendAllNotesOff()
                                },
                                onTriggerQuickPad = { note, vel ->
                                    val selected = selectedSlot.coerceIn(0, 7)
                                    chordDetector.noteOn(note, selected, vel)
                                    // Volume zero é OFF real: o teclado não pode reativar o SLOT
                                    // nem restaurar volume automaticamente ao receber uma nota.
                                    val targetSlots = if (layerModeEnabled) {
                                        layers.filter { it.isEnabled && it.volume > 0.001f }.map { it.index }
                                    } else {
                                        layers.getOrNull(selected)
                                            ?.takeIf { it.isEnabled && it.volume > 0.001f }
                                            ?.let { listOf(it.index) }
                                            ?: emptyList()
                                    }
                                    activeNoteSlot = if (targetSlots.isNotEmpty()) selected else -1
                                    activeKeyboardNoteSlots[note] = targetSlots
                                    if (targetSlots.isNotEmpty()) {
                                        safeAudio { AudioBridge.nativeStartEngine() }
                                        targetSlots.forEach { noteSlot ->
                                            midiManager.sendNoteOn(note, vel, noteSlot)
                                            safeAudio { AudioBridge.nativeNoteOn(noteSlot, note, vel) }
                                        }
                                    }
                                },
                                onReleaseQuickPad = { note ->
                                    chordDetector.noteOff(note, selectedSlot.coerceIn(0, 7))
                                    val noteSlots = activeKeyboardNoteSlots.remove(note).orEmpty()
                                    activeNoteSlot = -1
                                    noteSlots.forEach { noteSlot ->
                                        midiManager.sendNoteOff(note, noteSlot)
                                        safeAudio { AudioBridge.nativeNoteOff(noteSlot, note) }
                                    }
                                },
                                onImportSingleFile = {
                                    singleFilePicker.launch(arrayOf("*/*"))
                                },
                                onImportFolder = {
                                    folderTreePicker.launch(null)
                                },
                                onSelectToneForSlot = { slotIdx, tone ->
                                    applyToneToSlot(slotIdx, tone)
                                },
                                onReleaseChannel = { slotIndex ->
                                    // Ocultar um canal libera somente as notas atualmente roteadas a esse SLOT.
                                    // Os demais SLOTs da mesma nota, CC64/Sustain, PANIC e SLOT 8 ficam intactos.
                                    activeKeyboardNoteSlots.toMap().forEach { (note, slotsForNote) ->
                                        if (slotIndex in slotsForNote) {
                                            safeAudio { AudioBridge.nativeNoteOff(slotIndex, note) }
                                            val remaining = slotsForNote.filterNot { it == slotIndex }
                                            if (remaining.isEmpty()) activeKeyboardNoteSlots.remove(note)
                                            else activeKeyboardNoteSlots[note] = remaining
                                        }
                                    }
                                    activeMidiNoteSlots.toMap().forEach { (channelAndNote, noteInstances) ->
                                        for (instanceIndex in noteInstances.indices.reversed()) {
                                            val slotsForInstance = noteInstances[instanceIndex]
                                            if (slotIndex in slotsForInstance) {
                                                safeAudio { AudioBridge.nativeNoteOff(slotIndex, channelAndNote.second) }
                                                val remaining = slotsForInstance.filterNot { it == slotIndex }
                                                if (remaining.isEmpty()) noteInstances.removeAt(instanceIndex)
                                                else noteInstances[instanceIndex] = remaining
                                            }
                                        }
                                        if (noteInstances.isEmpty()) activeMidiNoteSlots.remove(channelAndNote)
                                    }
                                    if (activeNoteSlot == slotIndex) activeNoteSlot = -1
                                },
                                onArmMidiLearn = { action, slotIdx ->
                                    learnTargetAction = action
                                    learnTargetSlot = slotIdx.coerceIn(0, 7)
                                    midiLearnArmed = true
                                    lastMidiSummary = "MIDI Learn ativo: mova o controle no segundo teclado..."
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
                                onSelectMidiDevice = { deviceId ->
                                    midiManager.selectDevice(deviceId)
                                },
                                onSendMidiBankProgram = { bank, program, channel ->
                                    midiManager.sendBankSelect(bank, program, channel)
                                    lastMidiSummary = "MIDI OUT: Banco $bank • Programa ${program + 1} • Canal ${channel + 1}"
                                },
                                onSendMidiPitchBend = { value14, channel ->
                                    midiManager.sendPitchBend(value14, channel)
                                    lastMidiSummary = "MIDI OUT: Pitch Bend ${value14 - 8192} • Canal ${channel + 1}"
                                },
                                audioOutputs = audioOutputs,
                                selectedAudioOutputKey = selectedAudioOutputKey,
                                audioRouteStatus = audioRouteStatus,
                                onSelectAudioOutput = { option -> applyAudioOutput(option) },
                                audioBufferBursts = audioBufferBursts,
                                audioMaxVoices = audioMaxVoices,
                                onAudioBufferBursts = { value -> updateAudioBufferBursts(value) },
                                onAudioMaxVoices = { value -> updateAudioMaxVoices(value) },
                                arrangerUi = ArrangerUiState(
                                    playing = arrangerPlaying,
                                    bpm = arrangerBpm,
                                    style = arrangerStyle,
                                    section = arrangerSection,
                                    bar = arrangerBar,
                                    chord = arrangerChord,
                                    bassLock = bassLockEnabled
                                ),
                                arrangerTracks = arrangerTracks.toMap(),
                                arrangerSectionSettings = arrangerSectionSettings.toMap(),
                                onArrangerPlay = { arrangerPlaying = !arrangerPlaying },
                                onArrangerStyle = { style -> arrangerStyle = style; arrangerBpm = style.defaultBpm },
                                onArrangerSection = { section -> arrangerSection = section },
                                onArrangerTempo = { bpm -> arrangerBpm = bpm.coerceIn(40, 220) },
                                onArrangerBassLock = { enabled -> bassLockEnabled = enabled; chordDetector.bassLock = enabled; arrangerPrefs.edit().putBoolean("bass_lock", enabled).apply() },
                                onArrangerTrackChange = { track, settings -> arrangerTracks[track] = settings },
                                onArrangerAssignTone = { track, tone ->
                                    if (tone != null) {
                                        val current = arrangerTracks[track] ?: ArrangerTrackSettings()
                                        arrangerTracks[track] = current.copy(
                                            soundFontPath = tone.internalPath,
                                            bank = tone.bank.coerceAtLeast(0),
                                            preset = tone.program.coerceAtLeast(0),
                                            enabled = true
                                        )
                                    }
                                },
                                onArrangerSectionSettings = { section, settings -> arrangerSectionSettings[section] = settings.normalized() },
                                onArrangerTapTempo = {
                                    val now = System.currentTimeMillis()
                                    tapTempoTimes.add(now)
                                    while (tapTempoTimes.size > 7) tapTempoTimes.removeAt(0)
                                    arrangerEngine.tapTempo(tapTempoTimes.zipWithNext { a, b -> b - a })?.let { arrangerBpm = it }
                                },
                                onArrangerSaveStyle = {
                                    arrangerPrefs.edit()
                                        .putString("saved_style", ArrangerStylePackage(arrangerStyleName, arrangerStyle, arrangerBpm, arrangerSectionSettings.toMap()).toJson())
                                        .putString("style_name", arrangerStyleName)
                                        .apply()
                                },
                                onArrangerDuplicateStyle = {
                                    arrangerStyleName = "${arrangerStyleName} - cópia".take(48)
                                    arrangerPrefs.edit()
                                        .putString("style_name", arrangerStyleName)
                                        .putString("saved_style", ArrangerStylePackage(arrangerStyleName, arrangerStyle, arrangerBpm, arrangerSectionSettings.toMap()).toJson())
                                        .apply()
                                },
                                onArrangerRenameStyle = { arrangerRenameText = arrangerStyleName; showArrangerRename = true },
                                onArrangerExportStyle = { arrangerExportLauncher.launch("${arrangerStyleName.replace(Regex("[^A-Za-z0-9_-]"), "_")}.tmarranger.json") },
                                onArrangerImportStyle = { arrangerImportLauncher.launch(arrayOf("application/json", "text/json", "application/octet-stream")) }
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
                    text = "Erro ao iniciar Teclas ao Senhor:\n\n" + t.stackTraceToString()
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

}

package com.tmtimbres.app.ui

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiReceiver
import android.os.Build
import android.os.Handler
import android.os.SystemClock
import android.widget.Toast
import com.tmtimbres.app.audio.AudioEngineBridge
import com.tmtimbres.app.model.AudioDeviceEntry
import com.tmtimbres.app.model.LayerUiState
import com.tmtimbres.app.model.MidiPortOption
import com.tmtimbres.app.ui.instrument.TimbrePresetOption

class TmMidiAudioController(
    private val context: Context,
    private val mainHandler: Handler,
    private val prefs: SharedPreferences,
    private val prefStore: SharedPreferences,
    private val audioEngine: AudioEngineBridge,
    private val layers: MutableList<LayerUiState>,
    private val timbreOptions: List<TimbrePresetOption>,
    private val midiMap: MutableMap<String, String>,
    private val onStatusChange: (String) -> Unit,
    private val onSustainChange: (Boolean) -> Unit,
    private val onApplyFxOnly: (LayerUiState) -> Unit,
    private val onLoadLayerByPreset: (LayerUiState, TimbrePresetOption) -> Unit,
    private val onMidiLearnStateChange: (listening: Boolean, key: String?, label: String?) -> Unit,
    private val isListeningMidiProvider: () -> Boolean,
    private val midiLearnKeyProvider: () -> String?,
    private val midiLearnLabelProvider: () -> String?,
    private val isMutedProvider: () -> Boolean,
    private val masterVolProvider: () -> Float,
    private val bufferBurstsProvider: () -> Int,
    private val onAudioConfirmedChange: (Boolean) -> Unit,
    private val onLatencyChange: (Float) -> Unit
) {
    val audioDevices = mutableListOf<AudioDeviceEntry>()
    val midiPorts = mutableListOf<MidiPortOption>()
    private val openedMidiDevices = mutableMapOf<Int, MidiDevice>()
    private val lastNoteTriggerMs = mutableMapOf<String, Long>()

    var selectedAudioId: Int = -1
    var selectedMidiId: Int = -1

    fun estimateLatencyMs(bursts: Int): Float {
        val nativeLatency = runCatching { audioEngine.getEstimatedLatencyMs() }.getOrDefault(0f)
        return if (nativeLatency > 0f) nativeLatency else (bursts.coerceAtLeast(1) * 6.0f)
    }

    fun saveMidiMapToPrefs() {
        val serialized = midiMap.entries.joinToString(";") { "${it.key}=${it.value}" }
        prefs.edit().putString("midi_map_entries", serialized).apply()
    }

    fun loadMidiMapFromPrefs() {
        val raw = prefs.getString("midi_map_entries", "").orEmpty()
        if (raw.isBlank()) return
        midiMap.clear()
        raw.split(";").forEach { entry ->
            val idx = entry.indexOf('=')
            if (idx > 0 && idx < entry.length - 1) {
                val k = entry.substring(0, idx).trim()
                val v = entry.substring(idx + 1).trim()
                if (k.isNotEmpty() && v.isNotEmpty()) {
                    midiMap[k] = v
                }
            }
        }
    }

    fun handleIncomingMidiControl(controlTag: String, normalizedValue: Float) {
        if (isListeningMidiProvider() && midiLearnKeyProvider() != null) {
            val targetKey = midiLearnKeyProvider()!!
            val targetTitle = midiLearnLabelProvider() ?: targetKey
            midiMap[targetKey] = controlTag
            saveMidiMapToPrefs()
            val confirmMsg = "MIDI OK: $targetTitle -> $controlTag"
            onStatusChange(confirmMsg)
            onMidiLearnStateChange(false, null, null)
            Toast.makeText(context, confirmMsg, Toast.LENGTH_SHORT).show()
            return
        }

        if (controlTag.equals("cc_64", ignoreCase = true)) {
            val sustDown = normalizedValue >= 0.5f
            onSustainChange(sustDown)
            runCatching { audioEngine.setSustain(sustDown) }
        }

        val mappedEntry = midiMap.entries.find { it.value.equals(controlTag, ignoreCase = true) } ?: return
        val key = mappedEntry.key

        val slotMatch = Regex("^slot_(\d+)_(vol|pan|tone|bass|mid|treble|reverb|solo|mute|preset)$").find(key)
        if (slotMatch != null) {
            val slotNum = slotMatch.groupValues[1].toIntOrNull() ?: return
            val slotIdx = slotNum - 1
            if (slotIdx !in layers.indices) return
            val action = slotMatch.groupValues[2]
            val current = layers[slotIdx]

            when (action) {
                "vol" -> {
                    val v = normalizedValue.coerceIn(0f, 1f)
                    onApplyFxOnly(
                        current.copy(
                            volume01 = v,
                            enabled = if (v > 0.01f && current.sfLabel.isNotBlank()) true else current.enabled
                        )
                    )
                }
                "pan" -> {
                    val panVal = (normalizedValue.coerceIn(0f, 1f) * 2f) - 1f
                    onApplyFxOnly(current.copy(pan = panVal))
                }
                "tone" -> {
                    val toneVal = normalizedValue.coerceIn(0f, 1f)
                    onApplyFxOnly(current.copy(brightness01 = toneVal, treble01 = toneVal))
                }
                "bass" -> onApplyFxOnly(current.copy(bass01 = normalizedValue.coerceIn(0f, 1f)))
                "mid" -> onApplyFxOnly(current.copy(mid01 = normalizedValue.coerceIn(0f, 1f)))
                "treble" -> onApplyFxOnly(current.copy(treble01 = normalizedValue.coerceIn(0f, 1f)))
                "reverb" -> onApplyFxOnly(current.copy(reverb01 = normalizedValue.coerceIn(0f, 1f)))
                "mute" -> {
                    if (normalizedValue > 0.5f) {
                        onApplyFxOnly(current.copy(enabled = !current.enabled))
                    }
                }
                "solo" -> {
                    if (normalizedValue > 0.5f) {
                        layers.forEachIndexed { idx, l ->
                            onApplyFxOnly(l.copy(enabled = idx == slotIdx && l.sfLabel.isNotBlank()))
                        }
                    }
                }
                "preset" -> {
                    if (normalizedValue > 0.5f && timbreOptions.isNotEmpty()) {
                        val nextIdx = (timbreOptions.indexOfFirst {
                            it.presetName == current.presetName && it.sfLabel == current.sfLabel
                        } + 1) % timbreOptions.size
                        onLoadLayerByPreset(current, timbreOptions[nextIdx])
                    }
                }
            }
        }
    }

    fun attachMidiReceiverToDevice(device: MidiDevice) {
        val portCount = device.info.outputPortCount
        if (portCount <= 0) return
        val receiver = object : MidiReceiver() {
            override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
                var i = offset
                val end = offset + count
                while (i < end) {
                    val statusByte = msg[i].toInt() and 0xFF
                    if (statusByte == 0xF8 || statusByte == 0xFE) {
                        i++
                        continue
                    }
                    if ((statusByte and 0x80) == 0) {
                        i++
                        continue
                    }
                    when (statusByte and 0xF0) {
                        0xB0 -> {
                            if (i + 2 < end) {
                                val ccNum = msg[i + 1].toInt() and 0x7F
                                val ccVal = msg[i + 2].toInt() and 0x7F
                                val norm = (ccVal / 127f).coerceIn(0f, 1f)
                                mainHandler.post { handleIncomingMidiControl("cc_$ccNum", norm) }
                                i += 3
                            } else break
                        }
                        0x90 -> {
                            if (i + 2 < end) {
                                val note = msg[i + 1].toInt() and 0x7F
                                val vel = msg[i + 2].toInt() and 0x7F
                                if (vel > 0) {
                                    val tag = "note_$note"
                                    mainHandler.post {
                                        val now = SystemClock.elapsedRealtime()
                                        val prev = lastNoteTriggerMs[tag] ?: 0L
                                        if (isListeningMidiProvider() && midiLearnKeyProvider() != null) {
                                            lastNoteTriggerMs[tag] = now
                                            handleIncomingMidiControl(tag, 1f)
                                        } else if (now - prev > 80L) {
                                            lastNoteTriggerMs[tag] = now
                                            val mappedKey = midiMap.entries.find {
                                                it.value.equals(tag, ignoreCase = true)
                                            }?.key
                                            if (mappedKey != null && (
                                                    mappedKey.endsWith("_mute") ||
                                                        mappedKey.endsWith("_solo") ||
                                                        mappedKey.endsWith("_preset")
                                                    )
                                            ) {
                                                handleIncomingMidiControl(tag, 1f)
                                            }
                                        }
                                    }
                                }
                                i += 3
                            } else break
                        }
                        0xE0 -> {
                            if (i + 2 < end) {
                                val lsb = msg[i + 1].toInt() and 0x7F
                                val msb = msg[i + 2].toInt() and 0x7F
                                val bend14 = ((msb shl 7) or lsb).coerceIn(0, 16383)
                                val bendFloat = ((bend14 - 8192) / 8192f).coerceIn(-1f, 1f)
                                mainHandler.post { runCatching { audioEngine.setPitchBend(bendFloat) } }
                                i += 3
                            } else break
                        }
                        0x80 -> if (i + 2 < end) i += 3 else break
                        0xC0, 0xD0 -> if (i + 1 < end) i += 2 else break
                        else -> i++
                    }
                }
            }
        }
        for (p in 0 until portCount) {
            runCatching { device.openOutputPort(p)?.connect(receiver) }
        }
    }

    fun openMidiInputsForListening() {
        runCatching {
            val mm = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager ?: return
            val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                mm.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
            } else {
                @Suppress("DEPRECATION")
                mm.devices.orEmpty().toList()
            }
            infos.filter { it.outputPortCount > 0 }.forEach { info ->
                if (!openedMidiDevices.containsKey(info.id)) {
                    mm.openDevice(info, { opened ->
                        if (opened != null) {
                            openedMidiDevices[info.id] = opened
                            attachMidiReceiverToDevice(opened)
                        }
                    }, mainHandler)
                } else {
                    openedMidiDevices[info.id]?.let { attachMidiReceiverToDevice(it) }
                }
            }
        }
    }

    fun startMidiLearnFlow(key: String, label: String) {
        onMidiLearnStateChange(true, key, label)
        onStatusChange("MIDI: $label (TOCA NO CONTROLADOR)")
        openMidiInputsForListening()
    }

    fun refreshMidiPortsList() {
        runCatching {
            val mm = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager ?: return
            midiPorts.clear()
            val infos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                mm.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM)
            } else {
                @Suppress("DEPRECATION")
                mm.devices.orEmpty().toList()
            }
            infos.forEachIndexed { idx, info ->
                val name = info.properties?.getString(MidiDeviceInfo.PROPERTY_NAME)
                    ?.takeIf { it.isNotBlank() }
                    ?: "Controlador MIDI ${idx + 1}"
                midiPorts.add(MidiPortOption(id = info.id, label = name))
            }
            val savedMidiIds = prefStore.getString("preferred_midi_ids", null)
                .orEmpty()
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
            val preferredId = savedMidiIds.firstOrNull { id -> midiPorts.any { it.id == id } }
            if (preferredId != null) {
                selectedMidiId = preferredId
            } else if (selectedMidiId == -1 && midiPorts.isNotEmpty()) {
                selectedMidiId = midiPorts.first().id
            }
        }
    }

    fun refreshAudioDevicesList() {
        runCatching {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val outs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            audioDevices.clear()
            outs.forEach { dev ->
                val isUsb = dev.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                    dev.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    dev.type == AudioDeviceInfo.TYPE_USB_ACCESSORY
                val typeName = when (dev.type) {
                    AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_ACCESSORY -> "Placa / Áudio USB"
                    AudioDeviceInfo.TYPE_USB_HEADSET -> "Placa / DAC USB"
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Áudio"
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Fone com Fio"
                    AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Headset com Fio"
                    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Alto-falante do Telemóvel"
                    else -> "Saída (${dev.type})"
                }
                val label = dev.productName?.toString()?.takeIf { it.isNotBlank() } ?: typeName
                audioDevices.add(
                    AudioDeviceEntry(
                        id = dev.id,
                        label = label,
                        typeName = typeName,
                        isUsbPlate = isUsb
                    )
                )
            }
            val savedAudioId = prefStore.getInt("preferred_audio_id", -1)
            if (savedAudioId > 0 && audioDevices.any { it.id == savedAudioId }) {
                selectedAudioId = savedAudioId
            } else if (selectedAudioId == -1 && audioDevices.isNotEmpty()) {
                selectedAudioId = audioDevices.firstOrNull { it.typeName.contains("Alto-falante", ignoreCase = true) }?.id
                    ?: audioDevices.first().id
            }
        }
        refreshMidiPortsList()
    }

    fun confirmAudioAndMidi() {
        val chosenAudio = audioDevices.find { it.id == selectedAudioId }?.label ?: "Padrão"
        val chosenMidi = midiPorts.find { it.id == selectedMidiId }?.label ?: "Sem MIDI"
        val bursts = bufferBurstsProvider()
        prefs.edit()
            .putInt("selected_audio_id", selectedAudioId)
            .putInt("selected_midi_id", selectedMidiId)
            .apply()
        if (selectedAudioId > 0) {
            prefStore.edit().putInt("preferred_audio_id", selectedAudioId).apply()
        }

        val audioOk = runCatching {
            if (selectedAudioId > 0) {
                audioEngine.setAudioOutputConfig(selectedAudioId, bursts) || audioEngine.startAudio()
            } else {
                audioEngine.startAudio()
            }
        }.getOrDefault(false)

        onAudioConfirmedChange(audioOk)
        onLatencyChange(estimateLatencyMs(bursts))
        val vol = if (isMutedProvider()) 0f else masterVolProvider()
        runCatching { audioEngine.setMasterVolume(vol) }
        openMidiInputsForListening()
        onStatusChange(if (audioOk) "OK: $chosenAudio · $chosenMidi" else "Áudio falhou: $chosenAudio")
    }

    fun dispose() {
        lastNoteTriggerMs.clear()
        openedMidiDevices.values.forEach { dev -> runCatching { dev.close() } }
        openedMidiDevices.clear()
    }
}

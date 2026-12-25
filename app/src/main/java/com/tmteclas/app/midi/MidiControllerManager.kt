package com.tmteclas.app

import android.content.Context
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiInputPort
import android.media.midi.MidiReceiver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log

data class LastMidiEvent(
    val controlType: String, // "CC" ou "NOTE"
    val controlNumber: Int,
    val channel: Int,
    val value: Int,
    val summary: String
)

class MidiControllerManager(
    private val context: Context,
    private val onControllerStatusChange: (String) -> Unit,
    private val onMidiControlChange: (cc: Int, channel: Int, value: Int) -> Unit,
    private val onMidiNoteOn: (note: Int, channel: Int, velocity: Int) -> Unit,
    private val onMidiNoteOff: (note: Int, channel: Int) -> Unit,
    private val onMidiPitchBend: (channel: Int, value14Bit: Int) -> Unit,
    private val onMidiProgramChange: (channel: Int, program: Int) -> Unit,
    private val onMidiDisconnected: () -> Unit,
    private val onMidiSystemReset: () -> Unit,
    private val onLastMidiEvent: (LastMidiEvent) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val midiManager: MidiManager? = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    private var openDevice: android.media.midi.MidiDevice? = null
    private var connectedDeviceId: Int? = null
    private var connectionGeneration: Int = 0
    private val midiOutPorts = mutableListOf<MidiInputPort>()
    private val sendLock = Any()

    // O parser mantém running status e mensagens fragmentadas entre chamadas onSend.
    private val parserLock = Any()
    private var runningStatus = -1
    private var pendingStatus = -1
    private var pendingData1 = -1
    private var pendingDataCount = 0
    private var inSystemExclusive = false
    private var systemBytesRemaining = 0

    private val portReceiver = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            val end = (offset + count).coerceAtMost(msg.size)
            val dispatches = ArrayList<() -> Unit>()
            synchronized(parserLock) {
                for (index in offset.coerceAtLeast(0) until end) {
                    val value = msg[index].toInt() and 0xFF

                    // MIDI real-time pode aparecer entre bytes de qualquer mensagem.
                    if (value == 0xFF) {
                        // MIDI System Reset is real-time, but unlike clock/active-sense
                        // it must release sounding notes and clear parser running status.
                        runningStatus = -1
                        pendingStatus = -1
                        pendingData1 = -1
                        pendingDataCount = 0
                        inSystemExclusive = false
                        systemBytesRemaining = 0
                        dispatches.add { onMidiSystemReset() }
                        continue
                    }
                    if (value >= 0xF8) {
                        // Clock, transport and active-sensing messages can be interleaved
                        // with channel messages without disturbing running status.
                        continue
                    }

                    if (inSystemExclusive) {
                        if (value == 0xF7) {
                            inSystemExclusive = false
                            continue
                        }
                        if (value < 0x80) continue
                        // Um novo status encerra um SysEx interrompido e é processado abaixo.
                        inSystemExclusive = false
                    }

                    if (systemBytesRemaining > 0) {
                        if (value < 0x80) {
                            systemBytesRemaining--
                            continue
                        }
                        // Um novo status aborta uma mensagem System Common incompleta.
                        systemBytesRemaining = 0
                    }

                    if (value >= 0x80) {
                        pendingDataCount = 0
                        pendingData1 = -1
                        when (value) {
                            0xF0 -> {
                                inSystemExclusive = true
                                runningStatus = -1
                                pendingStatus = -1
                            }
                            0xF1, 0xF3 -> {
                                runningStatus = -1
                                pendingStatus = -1
                                systemBytesRemaining = 1
                            }
                            0xF2 -> {
                                runningStatus = -1
                                pendingStatus = -1
                                systemBytesRemaining = 2
                            }
                            0xF6, 0xF7 -> {
                                runningStatus = -1
                                pendingStatus = -1
                            }
                            in 0x80..0xEF -> {
                                runningStatus = value
                                pendingStatus = value
                            }
                            else -> {
                                runningStatus = -1
                                pendingStatus = -1
                            }
                        }
                        continue
                    }

                    val status = if (pendingStatus >= 0) pendingStatus else runningStatus
                    if (status < 0) continue
                    val type = status and 0xF0
                    val required = if (type == 0xC0 || type == 0xD0) 1 else 2
                    if (pendingDataCount == 0) {
                        pendingData1 = value and 0x7F
                        pendingDataCount = 1
                    } else {
                        dispatchMidiMessage(status, pendingData1, value and 0x7F, dispatches)
                        pendingDataCount = 0
                        pendingData1 = -1
                    }
                    if (required == 1 && pendingDataCount == 1) {
                        dispatchMidiMessage(status, pendingData1, 0, dispatches)
                        pendingDataCount = 0
                        pendingData1 = -1
                    }
                    pendingStatus = runningStatus
                }
                if (dispatches.isNotEmpty()) {
                    // Um único envio por bloco recebido reduz a pressão na fila da UI.
                    // O post permanece dentro do parserLock para preservar a ordem entre blocos.
                    mainHandler.post { dispatches.forEach { it() } }
                }
            }
        }
    }

    private fun dispatchMidiMessage(
        status: Int,
        data1: Int,
        data2: Int,
        dispatches: MutableList<() -> Unit>
    ) {
        val type = status and 0xF0
        val channel = status and 0x0F
        when (type) {
            0x90 -> {
                // Prioriza Note On/Off sobre atualizações visuais pendentes.
                dispatches.add {
                    onLastMidiEvent(LastMidiEvent("NOTE", data1, channel, data2,
                        if (data2 > 0) "Nota $data1 • Vel $data2 • Ch ${channel + 1}"
                        else "Nota $data1 OFF • Ch ${channel + 1}"))
                    if (data2 > 0) onMidiNoteOn(data1, channel, data2)
                    else onMidiNoteOff(data1, channel)
                }
            }
            0x80 -> dispatches.add {
                onLastMidiEvent(LastMidiEvent("NOTE", data1, channel, 0,
                    "Nota $data1 OFF • Ch ${channel + 1}"))
                onMidiNoteOff(data1, channel)
            }
            0xB0 -> dispatches.add {
                onLastMidiEvent(LastMidiEvent("CC", data1, channel, data2,
                    "CC $data1: $data2 • Ch ${channel + 1}"))
                onMidiControlChange(data1, channel, data2)
            }
            0xE0 -> {
                val bend14Bit = (data2 shl 7) or data1
                dispatches.add {
                    onLastMidiEvent(LastMidiEvent("PITCH_BEND", 0xE0, channel, bend14Bit,
                        "Pitch Bend: $bend14Bit • Ch ${channel + 1}"))
                    onMidiPitchBend(channel, bend14Bit)
                }
            }
            0xC0 -> dispatches.add {
                onLastMidiEvent(LastMidiEvent("PROGRAM", data1, channel, data1,
                    "Program Change: ${data1 + 1} • Ch ${channel + 1}"))
                onMidiProgramChange(channel, data1)
            }
            0xA0, 0xD0 -> {
                // Aftertouch é reconhecido e preserva o parser; ainda não altera parâmetros.
            }
        }
    }

    private fun resetParserState() {
        synchronized(parserLock) {
            runningStatus = -1
            pendingStatus = -1
            pendingData1 = -1
            pendingDataCount = 0
            inSystemExclusive = false
            systemBytesRemaining = 0
        }
    }

    private val deviceCallback = object : MidiManager.DeviceCallback() {
        override fun onDeviceAdded(device: MidiDeviceInfo) {
            mainHandler.post { scanAndConnect() }
        }

        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            mainHandler.post { scanAndConnect() }
        }
    }

    fun start() {
        val mgr = midiManager
        if (mgr == null) {
            onControllerStatusChange("MIDI indisponível neste aparelho")
            return
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                mgr.registerDeviceCallback(
                    MidiManager.TRANSPORT_MIDI_BYTE_STREAM,
                    { cmd -> mainHandler.post(cmd) },
                    deviceCallback
                )
            } else {
                @Suppress("DEPRECATION")
                mgr.registerDeviceCallback(deviceCallback, mainHandler)
            }
        } catch (_: Exception) {
        }
        scanAndConnect()
    }

    fun scanAndConnect() {
        val mgr = midiManager ?: return
        val devices: List<MidiDeviceInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            mgr.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM).toList()
        } else {
            @Suppress("DEPRECATION")
            mgr.devices?.toList() ?: emptyList()
        }

        // Prefer a bidirectional controller so MIDI IN and MIDI OUT are available
        // through the same connection whenever the device exposes both port types.
        // Otherwise prioritize MIDI IN, then fall back to MIDI OUT only.
        val target = devices.firstOrNull { it.outputPortCount > 0 && it.inputPortCount > 0 }
            ?: devices.firstOrNull { it.outputPortCount > 0 }
            ?: devices.firstOrNull { it.inputPortCount > 0 }
        if (target == null) {
            connectionGeneration++
            resetParserState()
            closeMidiOutPorts()
            openDevice?.close()
            openDevice = null
            connectedDeviceId = null
            onMidiDisconnected()
            onMidiPitchBend(0, 8192)
            onControllerStatusChange("Controlador MIDI desconectado")
            return
        }

        // Evita abrir o mesmo controlador novamente em cada callback de dispositivo.
        if (connectedDeviceId == target.id && openDevice != null) return

        val props = target.properties
        val label = props.getString(MidiDeviceInfo.PROPERTY_NAME)
            ?: props.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
            ?: "Controlador MIDI"

        if (target.outputPortCount <= 0 && target.inputPortCount <= 0) {
            connectionGeneration++
            closeMidiOutPorts()
            openDevice?.close()
            openDevice = null
            connectedDeviceId = null
            onControllerStatusChange("$label detectado (sem portas de saída)")
            return
        }

        val generation = ++connectionGeneration
        resetParserState()
        closeMidiOutPorts()
        openDevice?.close()
        openDevice = null
        connectedDeviceId = null
        onMidiDisconnected()
        onMidiPitchBend(0, 8192)

        mgr.openDevice(target, { device ->
            if (generation != connectionGeneration) {
                device?.close()
                return@openDevice
            }
            if (device == null) {
                mainHandler.post { onControllerStatusChange("Falha ao abrir $label") }
                return@openDevice
            }
            openDevice = device
            connectedDeviceId = target.id

            var boundPorts = 0
            var sendPorts = 0
            for (portIndex in 0 until target.outputPortCount) {
                val outPort = device.openOutputPort(portIndex)
                if (outPort != null) {
                    outPort.connect(portReceiver)
                    boundPorts++
                }
            }
            for (portIndex in 0 until target.inputPortCount) {
                val inPort = device.openInputPort(portIndex)
                if (inPort != null) {
                    synchronized(sendLock) { midiOutPorts.add(inPort) }
                    sendPorts++
                }
            }

            mainHandler.post {
                val capabilities = buildList {
                    if (boundPorts > 0) add("IN $boundPorts")
                    if (sendPorts > 0) add("OUT $sendPorts")
                }.joinToString(" • ")
                onControllerStatusChange(if (capabilities.isNotEmpty()) "MIDI: $label ($capabilities)" else "$label conectado (sem portas compatíveis)")
            }
        }, mainHandler)
    }

    private fun closeMidiOutPorts() {
        synchronized(sendLock) {
            midiOutPorts.forEach { try { it.close() } catch (_: Exception) {} }
            midiOutPorts.clear()
        }
    }

    /** Envia uma mensagem MIDI curta para todas as portas de entrada do dispositivo. */
    fun sendMidiMessage(vararg bytes: Int) {
        if (bytes.isEmpty() || bytes.any { it !in 0..255 }) return
        val payload = ByteArray(bytes.size) { index -> bytes[index].toByte() }
        synchronized(sendLock) {
            midiOutPorts.forEach { port ->
                try { port.send(payload, 0, payload.size) }
                catch (ex: Exception) { Log.w("TMTeclasMidi", "Falha ao enviar MIDI OUT", ex) }
            }
        }
    }

    fun sendNoteOn(channel: Int, note: Int, velocity: Int) {
        if (channel !in 0..15 || note !in 0..127 || velocity !in 1..127) return
        sendMidiMessage(0x90 or channel, note, velocity)
    }

    fun sendNoteOff(channel: Int, note: Int) {
        if (channel !in 0..15 || note !in 0..127) return
        sendMidiMessage(0x80 or channel, note, 0)
    }

    fun sendControlChange(channel: Int, controller: Int, value: Int) {
        if (channel !in 0..15 || controller !in 0..127 || value !in 0..127) return
        sendMidiMessage(0xB0 or channel, controller, value)
    }

    fun sendPitchBend(channel: Int, value14Bit: Int) {
        if (channel !in 0..15 || value14Bit !in 0..16383) return
        sendMidiMessage(0xE0 or channel, value14Bit and 0x7F, (value14Bit shr 7) and 0x7F)
    }

    fun sendProgramChange(channel: Int, program: Int) {
        if (channel !in 0..15 || program !in 0..127) return
        sendMidiMessage(0xC0 or channel, program)
    }

    fun stop() {
        try {
            connectionGeneration++
            resetParserState()
            midiManager?.unregisterDeviceCallback(deviceCallback)
            closeMidiOutPorts()
            openDevice?.close()
            openDevice = null
            connectedDeviceId = null
            onMidiDisconnected()
            onMidiPitchBend(0, 8192)
        } catch (ex: Exception) {
            Log.w("TMTeclasMidi", "Erro ao encerrar MIDI", ex)
        }
    }
}

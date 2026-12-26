package com.tmteclas.app

import android.content.Context
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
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
    private val onMidiProgramChange: (program: Int, bank: Int, channel: Int) -> Unit,
    private val onMidiPitchBend: (value14: Int, channel: Int) -> Unit,
    private val onLastMidiEvent: (LastMidiEvent) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val midiManager: MidiManager? = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    private var openDevice: android.media.midi.MidiDevice? = null

    // O Android pode dividir o fluxo MIDI em vários onSend(). Mantemos o estado
    // entre pacotes para suportar running status e mensagens incompletas.
    private var runningStatus: Int = 0
    private var currentStatus: Int = 0
    private var expectedDataBytes: Int = 0
    private val pendingData = ArrayList<Int>(2)
    private var insideSysEx = false
    private val bankMsb = IntArray(16)
    private val bankLsb = IntArray(16)

    private val portReceiver = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            synchronized(this@MidiControllerManager) {
                val end = (offset + count).coerceAtMost(msg.size)
                var i = offset.coerceAtLeast(0)
                while (i < end) {
                    val value = msg[i].toInt() and 0xFF
                    i++

                    // Real-time pode aparecer entre bytes de qualquer mensagem.
                    if (value >= 0xF8) continue

                    if (insideSysEx) {
                        if (value == 0xF7) insideSysEx = false
                        continue
                    }

                    if (value and 0x80 != 0) {
                        when {
                            value == 0xF0 -> {
                                insideSysEx = true
                                runningStatus = 0
                                currentStatus = 0
                                expectedDataBytes = 0
                                pendingData.clear()
                            }
                            value >= 0xF0 -> {
                                // System Common cancela running status.
                                runningStatus = 0
                                currentStatus = value
                                pendingData.clear()
                                expectedDataBytes = when (value) {
                                    0xF1, 0xF3 -> 1
                                    0xF2 -> 2
                                    else -> 0
                                }
                                if (expectedDataBytes == 0) currentStatus = 0
                            }
                            else -> {
                                runningStatus = value
                                currentStatus = value
                                pendingData.clear()
                                val type = value and 0xF0
                                expectedDataBytes = if (type == 0xC0 || type == 0xD0) 1 else 2
                            }
                        }
                        continue
                    }

                    if (currentStatus == 0) {
                        if (runningStatus == 0) continue
                        currentStatus = runningStatus
                        expectedDataBytes = if ((runningStatus and 0xF0) == 0xC0 ||
                            (runningStatus and 0xF0) == 0xD0) 1 else 2
                        pendingData.clear()
                    }

                    pendingData.add(value and 0x7F)
                    if (pendingData.size >= expectedDataBytes) {
                        val status = currentStatus
                        val data1 = pendingData.getOrElse(0) { 0 }
                        val data2 = pendingData.getOrElse(1) { 0 }
                        dispatchMidiMessage(status, data1, data2)
                        pendingData.clear()
                        if (status in 0x80..0xEF) {
                            currentStatus = runningStatus
                        } else {
                            currentStatus = 0
                            expectedDataBytes = 0
                        }
                    }
                }
            }
        }
    }

    private fun dispatchMidiMessage(status: Int, data1: Int, data2: Int) {
        val type = status and 0xF0
        val channel = status and 0x0F
        when (type) {
            0x90 -> {
                val velocity = data2
                mainHandler.post {
                    onLastMidiEvent(LastMidiEvent("NOTE", data1, channel, velocity,
                        "Nota $data1 • Vel $velocity • Ch ${channel + 1}"))
                    if (velocity > 0) onMidiNoteOn(data1, channel, velocity)
                    else onMidiNoteOff(data1, channel)
                }
            }
            0x80 -> mainHandler.post {
                onLastMidiEvent(LastMidiEvent("NOTE", data1, channel, 0,
                    "Nota $data1 OFF • Ch ${channel + 1}"))
                onMidiNoteOff(data1, channel)
            }
            0xB0 -> {
                if (data1 == 0) bankMsb[channel] = data2
                if (data1 == 32) bankLsb[channel] = data2
                mainHandler.post {
                    onLastMidiEvent(LastMidiEvent("CC", data1, channel, data2,
                        "CC $data1: $data2 • Ch ${channel + 1}"))
                    onMidiControlChange(data1, channel, data2)
                }
            }
            0xC0 -> {
                val bank = (bankMsb[channel] shl 7) or bankLsb[channel]
                mainHandler.post {
                onLastMidiEvent(LastMidiEvent("PC", data1, channel, data1,
                    "Program Change $data1 • Bank $bank • Ch ${channel + 1}"))
                onMidiProgramChange(data1, bank, channel)
                }
            }
            0xE0 -> mainHandler.post {
                val bend = (data2 shl 7) or data1
                onLastMidiEvent(LastMidiEvent("BEND", 0, channel, bend,
                    "Pitch Bend $bend/16383 • Ch ${channel + 1}"))
                onMidiPitchBend(bend, channel)
            }
            // Channel Pressure é reconhecido pelo parser, mas não altera o timbre.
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

        val target = devices.firstOrNull { it.outputPortCount > 0 } ?: devices.firstOrNull()
        if (target == null) {
            openDevice?.close()
            openDevice = null
            onControllerStatusChange("Controlador MIDI desconectado")
            return
        }

        val props = target.properties
        val label = props.getString(MidiDeviceInfo.PROPERTY_NAME)
            ?: props.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
            ?: "Controlador MIDI"

        if (target.outputPortCount <= 0) {
            onControllerStatusChange("$label detectado (sem portas de saída)")
            return
        }

        mgr.openDevice(target, { device ->
            if (device == null) {
                mainHandler.post { onControllerStatusChange("Falha ao abrir $label") }
                return@openDevice
            }
            openDevice?.close()
            openDevice = device

            var boundPorts = 0
            for (portIndex in 0 until target.outputPortCount) {
                val outPort = device.openOutputPort(portIndex)
                if (outPort != null) {
                    outPort.connect(portReceiver)
                    boundPorts++
                }
            }

            mainHandler.post {
                if (boundPorts > 0) {
                    onControllerStatusChange("Auto-MIDI: $label ($boundPorts porta(s))")
                } else {
                    onControllerStatusChange("$label conectado (sem porta aberta)")
                }
            }
        }, mainHandler)
    }

    fun stop() {
        try {
            midiManager?.unregisterDeviceCallback(deviceCallback)
            openDevice?.close()
            openDevice = null
        } catch (ex: Exception) {
            Log.w("TMTeclasMidi", "Erro ao encerrar MIDI", ex)
        }
    }
}

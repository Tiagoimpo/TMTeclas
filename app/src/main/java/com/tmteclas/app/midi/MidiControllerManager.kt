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
    private val onMidiPitchBend: (channel: Int, value14Bit: Int) -> Unit,
    private val onLastMidiEvent: (LastMidiEvent) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private companion object { const val pitchBendControlNumber =  0xE0 }
    private val unusedParserGuard = Unit
    private val midiManager: MidiManager? = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    private var openDevice: android.media.midi.MidiDevice? = null

    private val portReceiver = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            var i = offset
            val end = offset + count
            while (i < end) {
                val statusByte = msg[i].toInt() and 0xFF
                if (statusByte >= 0xF8) {
                    // Mensagens de tempo em tempo real de 1 byte
                    i += 1
                    continue
                }
                if (statusByte < 0x80) {
                    i += 1
                    continue
                }

                val msgType = statusByte and 0xF0
                val channel = statusByte and 0x0F

                when (msgType) {
                    0x90 -> {
                        if (i + 2 < end) {
                            val note = msg[i + 1].toInt() and 0x7F
                            val vel = msg[i + 2].toInt() and 0x7F
                            mainHandler.post {
                                onLastMidiEvent(LastMidiEvent("NOTE", note, channel, vel, "Nota $note • Vel $vel • Ch ${channel + 1}"))
                                if (vel > 0) {
                                    onMidiNoteOn(note, channel, vel)
                                } else {
                                    onMidiNoteOff(note, channel)
                                }
                            }
                            i += 3
                        } else {
                            break
                        }
                    }
                    0x80 -> {
                        if (i + 2 < end) {
                            val note = msg[i + 1].toInt() and 0x7F
                            val vel = msg[i + 2].toInt() and 0x7F
                            mainHandler.post {
                                onLastMidiEvent(LastMidiEvent("NOTE", note, channel, 0, "Nota $note OFF • Ch ${channel + 1}"))
                                onMidiNoteOff(note, channel)
                            }
                            i += 3
                        } else {
                            break
                        }
                    }
                    0xB0 -> {
                        if (i + 2 < end) {
                            val cc = msg[i + 1].toInt() and 0x7F
                            val value = msg[i + 2].toInt() and 0x7F
                            mainHandler.post {
                                onLastMidiEvent(LastMidiEvent("CC", cc, channel, value, "CC $cc: $value • Ch ${channel + 1}"))
                                onMidiControlChange(cc, channel, value)
                            }
                            i += 3
                        } else {
                            break
                        }
                    }
                    0xC0, 0xD0 -> {
                        i += 2
                    }
                    0xE0 -> {
                        if (i + 2 < end) {
                            val lsb = msg[i + 1].toInt() and 0x7F
                            val msb = msg[i + 2].toInt() and 0x7F
                            val bend14Bit = (msb shl 7) or lsb
                            mainHandler.post {
                                onLastMidiEvent(LastMidiEvent(
                                    "PITCH_BEND", 0xE0, channel, bend14Bit,
                                    "Pitch Bend: $bend14Bit • Ch ${channel + 1}"
                                ))
                                onMidiPitchBend(channel, bend14Bit)
                            }
                            i += 3
                        } else {
                            break
                        }
                    }
                    0xA0 -> {
                        // Polyphonic aftertouch ainda não está mapeado para parâmetros do motor.
                        i += if (i + 2 < end) 3 else end - i
                    }
                    else -> {
                        i += 1
                    }
                }
            }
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
            onMidiPitchBend(0, 8192)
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
            onMidiPitchBend(0, 8192)
        } catch (ex: Exception) {
            Log.w("TMTeclasMidi", "Erro ao encerrar MIDI", ex)
        }
    }
}

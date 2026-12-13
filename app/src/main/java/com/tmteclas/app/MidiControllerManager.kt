package com.tmteclas.app

import android.content.Context
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiReceiver
import android.os.Handler
import android.os.Looper
import android.util.Log

class MidiControllerManager(
    context: Context,
    private val onControllerStatusChange: (String) -> Unit = {},
    private val onCcEvent: (controllerNumber: Int, value: Int) -> Unit = { _, _ -> }
) {
    private val midiManager = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var openDevice: android.media.midi.MidiDevice? = null

    private val receiver = object : MidiReceiver() {
        override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) {
            var i = offset
            val end = offset + count
            while (i < end) {
                val statusByte = msg[i].toInt() and 0xFF
                if (statusByte >= 0xF8) {
                    i += 1
                    continue
                }
                val command = statusByte and 0xF0
                val channel = statusByte and 0x0F

                when (command) {
                    0x90 -> {
                        if (i + 2 < end) {
                            val note = msg[i + 1].toInt() and 0x7F
                            val velocity = msg[i + 2].toInt() and 0x7F
                            if (velocity > 0) {
                                AudioBridge.nativeNoteOn(channel, note, velocity)
                            } else {
                                AudioBridge.nativeNoteOff(channel, note)
                            }
                            i += 3
                        } else {
                            break
                        }
                    }
                    0x80 -> {
                        if (i + 2 < end) {
                            val note = msg[i + 1].toInt() and 0x7F
                            AudioBridge.nativeNoteOff(channel, note)
                            i += 3
                        } else {
                            break
                        }
                    }
                    0xB0 -> {
                        if (i + 2 < end) {
                            val cc = msg[i + 1].toInt() and 0x7F
                            val value = msg[i + 2].toInt() and 0x7F
                            if (cc == 64) {
                                AudioBridge.nativeSetSustain(value >= 64)
                            } else if (cc == 120 || cc == 123) {
                                AudioBridge.nativeAllNotesOff()
                            }
                            mainHandler.post { onCcEvent(cc, value) }
                            i += 3
                        } else {
                            break
                        }
                    }
                    0xC0, 0xD0 -> {
                        i += 2
                    }
                    0xE0 -> {
                        i += 3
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
            connectDevice(device)
        }

        override fun onDeviceRemoved(device: MidiDeviceInfo) {
            mainHandler.post { onControllerStatusChange("Controlador MIDI desconectado") }
        }
    }

    fun startScanning() {
        val manager = midiManager ?: run {
            onControllerStatusChange("Serviço MIDI indisponível neste dispositivo")
            return
        }

        val existingDevices = manager.devices
        if (existingDevices.isNotEmpty()) {
            connectDevice(existingDevices.first())
        } else {
            onControllerStatusChange("Aguardando Launchkey 61 MK4 via USB...")
        }

        manager.registerDeviceCallback(deviceCallback, mainHandler)
    }

    fun connectDevice(deviceInfo: MidiDeviceInfo) {
        val manager = midiManager ?: return
        val name = deviceInfo.properties.getString(MidiDeviceInfo.PROPERTY_NAME)
            ?: "Controlador USB MIDI"

        manager.openDevice(deviceInfo, { device ->
            if (device == null) {
                mainHandler.post { onControllerStatusChange("Falha ao abrir $name") }
                return@openDevice
            }
            openDevice?.close()
            openDevice = device

            var boundPorts = 0
            for (portIndex in 0 until deviceInfo.outputPortCount) {
                val port = device.openOutputPort(portIndex)
                if (port != null) {
                    port.connect(receiver)
                    boundPorts++
                }
            }

            mainHandler.post {
                if (boundPorts > 0) {
                    onControllerStatusChange("Ligado: $name ($boundPorts porta(s))")
                } else {
                    onControllerStatusChange("$name detetado (sem portas de saída)")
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

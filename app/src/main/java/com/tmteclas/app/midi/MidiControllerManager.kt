package com.tmteclas.app

import android.content.Context
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiInputPort
import android.media.midi.MidiManager
import android.media.midi.MidiReceiver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log

data class MidiDeviceOption(
    val id: Int,
    val name: String,
    val inputPortCount: Int,
    val outputPortCount: Int
)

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
    private val onMidiDevicesChange: (List<MidiDeviceOption>) -> Unit,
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
    private val midiInputPorts = mutableListOf<MidiInputPort>()
    // Porta de entrada do dispositivo reservada à interface DAW do Launchkey MK4.
    // Notas/CC continuam sendo enviados apenas pelas portas MIDI convencionais.
    private var dawInputPort: MidiInputPort? = null
    private var isLaunchkeyMk4: Boolean = false
    private var dawModeActive: Boolean = false
    @Volatile private var launchkeySysExAvailable: Boolean = false
    private val launchkeyDisplay = LaunchkeyMk4Display(::sendDawSysEx)
    private var connectionGeneration: Long = 0L
    private var connectedDeviceId: Int? = null
    private var connectedControllerOutputPorts: Int = 0
    private var isStarted: Boolean = false
    private var selectedDeviceId: Int? = null

    // O Android pode dividir o fluxo MIDI em vários onSend(). Mantemos o estado
    // entre pacotes para suportar running status e mensagens incompletas.
    private var runningStatus: Int = 0
    private var currentStatus: Int = 0
    private var expectedDataBytes: Int = 0
    private val pendingData = ArrayList<Int>(2)
    private var insideSysEx = false
    private val bankMsb = IntArray(16)
    private val bankLsb = IntArray(16)
    // Notas recebidas por canal: permite liberar exatamente o que ficou pressionado
    // quando o controlador USB é removido ou a conexão é substituída.
    private val activeNotesByChannel = Array(16) { IntArray(128) }

    private fun releaseTrackedNotes() {
        for (channel in 0..15) {
            val notesToRelease = ArrayList<Int>()
            val notes = activeNotesByChannel[channel]
            for (note in 0..127) {
                val count = notes[note]
                if (count > 0) {
                    repeat(count) { notesToRelease.add(note) }
                    notes[note] = 0
                }
            }
            mainHandler.post {
                notesToRelease.forEach { note -> onMidiNoteOff(note, channel) }
                onMidiControlChange(64, channel, 0)
            }
        }
        runningStatus = 0
        currentStatus = 0
        expectedDataBytes = 0
        pendingData.clear()
        insideSysEx = false
        bankMsb.fill(0)
        bankLsb.fill(0)
    }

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
                if (velocity > 0) {
                    val count = activeNotesByChannel[channel][data1]
                    if (count < Int.MAX_VALUE) activeNotesByChannel[channel][data1] = count + 1
                } else if (activeNotesByChannel[channel][data1] > 0) {
                    activeNotesByChannel[channel][data1]--
                }
                mainHandler.post {
                    onLastMidiEvent(LastMidiEvent("NOTE", data1, channel, velocity,
                        "Nota $data1 • Vel $velocity • Ch ${channel + 1}"))
                    if (velocity > 0) onMidiNoteOn(data1, channel, velocity)
                    else onMidiNoteOff(data1, channel)
                }
            }
            0x80 -> {
                if (activeNotesByChannel[channel][data1] > 0) activeNotesByChannel[channel][data1]--
                mainHandler.post {
                onLastMidiEvent(LastMidiEvent("NOTE", data1, channel, 0,
                    "Nota $data1 OFF • Ch ${channel + 1}"))
                onMidiNoteOff(data1, channel)
                }
            }
            0xB0 -> {
                if (data1 == 120 || data1 == 123) {
                    val notesToRelease = ArrayList<Int>()
                    val notes = activeNotesByChannel[channel]
                    for (note in 0..127) {
                        val count = notes[note]
                        if (count > 0) {
                            repeat(count) { notesToRelease.add(note) }
                            notes[note] = 0
                        }
                    }
                    mainHandler.post { notesToRelease.forEach { onMidiNoteOff(it, channel) } }
                }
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

    private fun sendMessage(bytes: ByteArray) {
        synchronized(this) {
            midiInputPorts.toList().forEach { port ->
                try {
                    port.send(bytes, 0, bytes.size, System.nanoTime())
                } catch (ex: Exception) {
                    Log.w("TMTeclasMidi", "Falha ao enviar MIDI OUT", ex)
                }
            }
        }
    }

    private fun sendDawMessage(bytes: ByteArray): Boolean {
        synchronized(this) {
            val port = dawInputPort ?: return false
            return try {
                port.send(bytes, 0, bytes.size, System.nanoTime())
                true
            } catch (ex: Exception) {
                Log.w("TMTeclasMidi", "Porta DAW do Launchkey indisponível", ex)
                false
            }
        }
    }

    private fun sendDawSysEx(bytes: ByteArray): Boolean {
        if (!launchkeySysExAvailable) return false
        val sent = sendDawMessage(bytes)
        if (!sent) {
            launchkeySysExAvailable = false
            launchkeyDisplay.setAvailable(false)
            Log.w("TMTeclasMidi", "SysEx do Launchkey indisponível; display desativado.")
        }
        return sent
    }

    private fun enterLaunchkeyDawMode(modelHeader: Int) {
        launchkeySysExAvailable = true
        val entered = sendDawMessage(byteArrayOf(0x9F.toByte(), 0x0C, 0x7F))
        dawModeActive = entered
        if (entered) {
            launchkeyDisplay.setModelHeader(modelHeader)
            launchkeyDisplay.setAvailable(true)
        } else {
            launchkeySysExAvailable = false
            launchkeyDisplay.setAvailable(false)
        }
    }

    /** Limpa o OLED e devolve o controlador ao modo Standalone antes de fechar a porta DAW. */
    private fun leaveLaunchkeyDawMode() {
        launchkeyDisplay.clear()
        if (dawModeActive) sendDawMessage(byteArrayOf(0x9F.toByte(), 0x0C, 0x00))
        dawModeActive = false
        launchkeySysExAvailable = false
        launchkeyDisplay.setAvailable(false)
        runCatching { dawInputPort?.close() }
        dawInputPort = null
        isLaunchkeyMk4 = false
    }

    fun updateLaunchkeyDisplay(slot: Int, toneName: String, enabled: Boolean, volume: Float) {
        launchkeyDisplay.update(slot, toneName, enabled, volume)
    }

    fun updateLaunchkeyArranger(style: String, chord: String, octave: String) {
        launchkeyDisplay.updateArranger(style, chord, octave)
    }

    /** Snapshot das portas efetivamente abertas, não apenas anunciadas pelo dispositivo. */
    fun diagnosticSnapshot(): String = synchronized(this) {
        val deviceId = connectedDeviceId?.toString() ?: "N/D"
        val controllerInputs = connectedControllerOutputPorts
        val appOutputPorts = midiInputPorts.size
        val daw = if (dawInputPort != null) "aberta" else "fechada"
        "deviceId=$deviceId; portas MIDI IN conectadas=$controllerInputs; portas MIDI OUT abertas=$appOutputPorts; porta DAW=$daw"
    }

    fun sendNoteOn(note: Int, velocity: Int, channel: Int = 0) {
        sendMessage(byteArrayOf((0x90 or (channel and 0x0F)).toByte(), (note and 0x7F).toByte(), velocity.coerceIn(1, 127).toByte()))
    }

    fun sendNoteOff(note: Int, channel: Int = 0) {
        sendMessage(byteArrayOf((0x80 or (channel and 0x0F)).toByte(), (note and 0x7F).toByte(), 0))
    }

    fun sendControlChange(controller: Int, value: Int, channel: Int = 0) {
        sendMessage(byteArrayOf((0xB0 or (channel and 0x0F)).toByte(), (controller and 0x7F).toByte(), (value and 0x7F).toByte()))
    }

    fun sendProgramChange(program: Int, channel: Int = 0) {
        sendMessage(byteArrayOf((0xC0 or (channel and 0x0F)).toByte(), (program and 0x7F).toByte()))
    }

    fun sendBankSelect(bank: Int, program: Int, channel: Int = 0) {
        val safeBank = bank.coerceIn(0, 16383)
        sendControlChange(0, (safeBank shr 7) and 0x7F, channel)
        sendControlChange(32, safeBank and 0x7F, channel)
        sendProgramChange(program, channel)
    }

    fun sendPitchBend(value14: Int, channel: Int = 0) {
        val value = value14.coerceIn(0, 16383)
        sendMessage(byteArrayOf((0xE0 or (channel and 0x0F)).toByte(), (value and 0x7F).toByte(), ((value shr 7) and 0x7F).toByte()))
    }

    /** Envia All Notes Off em todos os canais por padrão; aceita um canal específico. */
    fun sendAllNotesOff(channel: Int? = null) {
        if (channel == null) {
            for (midiChannel in 0..15) {
                sendControlChange(123, 0, midiChannel)
            }
        } else {
            sendControlChange(123, 0, channel.coerceIn(0, 15))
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
        synchronized(this) {
            if (isStarted) {
                mainHandler.post { scanAndConnect() }
                return
            }
            isStarted = true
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
        } catch (ex: Exception) {
            Log.w("TMTeclasMidi", "Falha ao registrar callback MIDI", ex)
        }
        scanAndConnect()
    }

    fun selectDevice(deviceId: Int?) {
        synchronized(this) { selectedDeviceId = deviceId }
        scanAndConnect(deviceId)
    }

    fun scanAndConnect(deviceId: Int? = synchronized(this) { selectedDeviceId }) {
        val mgr = midiManager ?: return
        val devices: List<MidiDeviceInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            mgr.getDevicesForTransport(MidiManager.TRANSPORT_MIDI_BYTE_STREAM).toList()
        } else {
            @Suppress("DEPRECATION")
            mgr.devices?.toList() ?: emptyList()
        }

        onMidiDevicesChange(
            devices.map { info ->
                val props = info.properties
                MidiDeviceOption(
                    id = info.id,
                    name = props.getString(MidiDeviceInfo.PROPERTY_NAME)
                        ?: props.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
                        ?: "Controlador MIDI #${info.id}",
                    inputPortCount = info.inputPortCount,
                    outputPortCount = info.outputPortCount
                )
            }
        )
        val target = (deviceId?.let { selected -> devices.firstOrNull { it.id == selected } })
            ?: devices.firstOrNull { it.outputPortCount > 0 || it.inputPortCount > 0 }
        if (target == null) {
            val oldDevice: android.media.midi.MidiDevice?
            val oldPorts: List<MidiInputPort>
            synchronized(this) {
                connectionGeneration++
                releaseTrackedNotes()
                leaveLaunchkeyDawMode()
                oldDevice = openDevice
                oldPorts = midiInputPorts.toList()
                midiInputPorts.clear()
                openDevice = null
                connectedDeviceId = null
                connectedControllerOutputPorts = 0
            }
            oldPorts.forEach { runCatching { it.close() } }
            runCatching { oldDevice?.close() }
            onControllerStatusChange("Controlador MIDI desconectado")
            return
        }

        val alreadyConnected = synchronized(this) {
            isStarted && connectedDeviceId == target.id && openDevice != null
        }
        if (alreadyConnected) return

        val generation = synchronized(this) {
            connectionGeneration++
            val token = connectionGeneration
            releaseTrackedNotes()
            leaveLaunchkeyDawMode()
            val oldPorts = midiInputPorts.toList()
            midiInputPorts.clear()
            val oldDevice = openDevice
            openDevice = null
            connectedDeviceId = null
            connectedControllerOutputPorts = 0
            oldPorts.forEach { runCatching { it.close() } }
            runCatching { oldDevice?.close() }
            token
        }

        val props = target.properties
        val label = props.getString(MidiDeviceInfo.PROPERTY_NAME)
            ?: props.getString(MidiDeviceInfo.PROPERTY_PRODUCT)
            ?: "Controlador MIDI"
        val deviceIdentity = listOf(
            props.getString(MidiDeviceInfo.PROPERTY_MANUFACTURER).orEmpty(),
            props.getString(MidiDeviceInfo.PROPERTY_PRODUCT).orEmpty(),
            props.getString(MidiDeviceInfo.PROPERTY_NAME).orEmpty()
        ).joinToString(" ")
        val isLaunchkeyTarget = deviceIdentity.contains("Launchkey", ignoreCase = true) &&
            deviceIdentity.contains("MK4", ignoreCase = true)
        val inputPortInfos = target.ports
            .filter { it.type == MidiDeviceInfo.PortInfo.TYPE_INPUT }
            .sortedBy { it.portNumber }
        // Preferir o nome da porta; a segunda porta é o fallback documentado para DAW In/Out.
        val dawPortInfo = if (isLaunchkeyTarget) {
            inputPortInfos.firstOrNull { it.name.contains("DAW", ignoreCase = true) }
                ?: inputPortInfos.getOrNull(1)
        } else null
        val launchkeyModelHeader = if (deviceIdentity.contains("Mini", ignoreCase = true)) 0x13 else 0x14

        mgr.openDevice(target, { device ->
            if (device == null) {
                mainHandler.post {
                    val stillCurrent = synchronized(this) {
                        isStarted && connectionGeneration == generation
                    }
                    if (stillCurrent) onControllerStatusChange("Falha ao abrir $label")
                }
                return@openDevice
            }

            val stillCurrent = synchronized(this) {
                if (!isStarted || connectionGeneration != generation) {
                    false
                } else {
                    openDevice = device
                    connectedDeviceId = target.id
                    isLaunchkeyMk4 = isLaunchkeyTarget && dawPortInfo != null
                    var boundPorts = 0
                    for (portIndex in 0 until target.outputPortCount) {
                        val outPort = device.openOutputPort(portIndex)
                        if (outPort != null) {
                            outPort.connect(portReceiver)
                            boundPorts++
                        }
                    }
                    connectedControllerOutputPorts = boundPorts
                    var midiOutPorts = 0
                    val inputPortNumbers = if (inputPortInfos.isNotEmpty()) {
                        inputPortInfos.map { it.portNumber }
                    } else (0 until target.inputPortCount).toList()
                    for (portIndex in inputPortNumbers) {
                        if (isLaunchkeyMk4 && dawPortInfo?.portNumber == portIndex) {
                            dawInputPort = device.openInputPort(portIndex)
                            continue
                        }
                        val inPort = device.openInputPort(portIndex)
                        if (inPort != null) {
                            midiInputPorts.add(inPort)
                            midiOutPorts++
                        }
                    }
                    if (isLaunchkeyMk4 && dawInputPort != null) {
                        enterLaunchkeyDawMode(launchkeyModelHeader)
                    }
                    mainHandler.post {
                        val stillActive = synchronized(this) {
                            isStarted && connectionGeneration == generation && openDevice === device
                        }
                        if (stillActive) {
                            val dawLabel = if (isLaunchkeyMk4 && dawModeActive) " • DAW/OLED ativo" else ""
                            onControllerStatusChange("MIDI: $label • Entrada $boundPorts • Saída $midiOutPorts$dawLabel")
                        }
                    }
                    true
                }
            }
            if (!stillCurrent) runCatching { device.close() }
        }, mainHandler)
    }

    fun stop() {
        sendAllNotesOff()
        val oldDevice: android.media.midi.MidiDevice?
        val oldPorts: List<MidiInputPort>
        val wasStarted: Boolean
        synchronized(this) {
            wasStarted = isStarted
            isStarted = false
            connectionGeneration++
            releaseTrackedNotes()
            leaveLaunchkeyDawMode()
            oldDevice = openDevice
            oldPorts = midiInputPorts.toList()
            midiInputPorts.clear()
            openDevice = null
            connectedDeviceId = null
            connectedControllerOutputPorts = 0
        }
        if (wasStarted) {
            try {
                midiManager?.unregisterDeviceCallback(deviceCallback)
            } catch (ex: Exception) {
                Log.w("TMTeclasMidi", "Erro ao remover callback MIDI", ex)
            }
        }
        oldPorts.forEach { runCatching { it.close() } }
        runCatching { oldDevice?.close() }
    }
}

package com.tmteclas.app

import android.os.Handler
import android.os.Looper
import java.text.Normalizer

/** Display OLED de duas linhas do Launchkey MK4, com debounce e limite de 16 caracteres. */
class LaunchkeyMk4Display(private val sendSysEx: (ByteArray) -> Boolean) {
    private data class DisplayState(
        val slot: Int,
        val toneName: String,
        val enabled: Boolean,
        val volume: Float,
        val firstLineOverride: String? = null,
        val secondLineOverride: String? = null
    )

    private val handler = Handler(Looper.getMainLooper())
    private var modelHeader = 0x14
    private var available = false
    private var pendingState: DisplayState? = null
    private var stateVersion: Long = 0L
    private var pendingUpdate: Runnable? = null

    fun setModelHeader(header: Int) {
        modelHeader = if (header == 0x13) 0x13 else 0x14
    }

    fun setAvailable(value: Boolean) {
        available = value
        if (!value) {
            pendingUpdate?.let(handler::removeCallbacks)
            pendingUpdate = null
        } else scheduleUpdate()
    }

    fun update(slot: Int, toneName: String, enabled: Boolean, volume: Float) {
        pendingState = DisplayState(slot.coerceIn(0, 7), toneName, enabled, volume.coerceIn(0f, 1f))
        stateVersion++
        scheduleUpdate()
    }

    /** Atualiza o OLED com o contexto musical do arranger sem tocar no fluxo de notas/CC. */
    fun updateArranger(style: String, chord: String, octave: String) {
        pendingState = DisplayState(
            slot = 0,
            toneName = "",
            enabled = true,
            volume = 0f,
            firstLineOverride = ascii("$style • $chord"),
            secondLineOverride = ascii(octave)
        )
        stateVersion++
        scheduleUpdate()
    }

    private fun scheduleUpdate() {
        if (!available || pendingState == null) return
        // Throttle de 80 ms: durante o arraste não reinicia o timer a cada frame.
        // Cada disparo envia o estado mais recente, mantendo o OLED atualizado
        // continuamente sem inundar a porta DAW com SysEx.
        if (pendingUpdate != null) return
        val task = Runnable {
            pendingUpdate = null
            val versionAtSend = stateVersion
            pendingState?.let(::sendDisplay)
            // Só agenda outro ciclo se um valor novo chegou durante o envio.
            if (stateVersion != versionAtSend && available) scheduleUpdate()
        }
        pendingUpdate = task
        handler.postDelayed(task, 80L)
    }

    private fun sendDisplay(state: DisplayState) {
        if (!available) return
        val name = if (state.enabled) ascii(state.toneName.substringBefore(" (").ifBlank { "SEM TIMBRE" }) else "MUTE"
        // 1Ch é o glifo "Filled Box" definido no mapa de caracteres do guia Novation.
        val firstLine = (state.firstLineOverride ?: "F${state.slot + 1} \u001C ${name}").take(16).padEnd(16, ' ')
        val percent = (state.volume * 100f).toInt().coerceIn(0, 100)
        val secondLine = (state.secondLineOverride ?: (if (state.enabled) "VOL ${percent}% ON" else "MUTE ${percent}% OFF"))
            .take(16).padEnd(16, ' ')

        // Arrangement 1: Field 0 = nome; Field 1 = valor textual.
        if (!sendSysEx(configure(0x01))) return
        if (!sendSysEx(textField(0, firstLine))) return
        if (!sendSysEx(textField(1, secondLine))) return
        sendSysEx(configure(0x7F))
    }

    fun clear() {
        pendingUpdate?.let(handler::removeCallbacks)
        pendingUpdate = null
        pendingState = null
        stateVersion++
        if (available) sendSysEx(configure(0x00))
    }

    private fun configure(config: Int): ByteArray = byteArrayOf(
        0xF0.toByte(), 0x00, 0x20, 0x29, 0x02, modelHeader.toByte(),
        0x04, 0x20, config.toByte(), 0xF7.toByte()
    )

    private fun textField(field: Int, value: String): ByteArray {
        val chars = value.map { it.code.toByte() }.toByteArray()
        return byteArrayOf(
            0xF0.toByte(), 0x00, 0x20, 0x29, 0x02, modelHeader.toByte(),
            0x06, 0x20, field.toByte()
        ) + chars + byteArrayOf(0xF7.toByte())
    }

    private fun ascii(value: String): String {
        val normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return normalized.map { if (it.code in 32..126) it else ' ' }
            .joinToString("").trim().replace(Regex("\\s+"), " ")
    }
}

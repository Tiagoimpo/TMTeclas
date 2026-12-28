package com.tmteclas.app

import androidx.compose.runtime.mutableStateListOf
import java.util.Locale

data class ToneBenchmarkEntry(
    val name: String,
    val sizeBytes: Long,
    val channel: Int,
    val cache: String,
    val resolveMs: Double,
    val loadCallMs: Double,
    val nativeParseMs: Double,
    val nativeSwapWaitMs: Double,
    val presetMs: Double,
    val totalMs: Double,
    val success: Boolean,
    val cancelled: Boolean,
    val error: String
)

object ToneSelectionBenchmark {
    @Volatile var enabled: Boolean = false
    private val entries = mutableStateListOf<ToneBenchmarkEntry>()
    @Synchronized fun beginIfEnabled(toneName: String, fileBytes: Long, channel: Int): Long {
        if (!enabled) return 0L
        val id = android.os.SystemClock.elapsedRealtimeNanos()
        pendingMetadata[id] = Triple(toneName, fileBytes, channel)
        return id
    }

    @Synchronized fun finish(
        id: Long,
        totalStartNs: Long,
        success: Boolean,
        cancelled: Boolean,
        resolveMs: Double = 0.0,
        loadMs: Double = 0.0,
        presetMs: Double = 0.0,
        nativeParseMs: Double = -1.0,
        nativeSwapWaitMs: Double = -1.0,
        error: String = "",
        cache: String = "N/D",
        fileBytes: Long = 0L
    ) {
        if (id == 0L) return
        // The current entry metadata is attached by the caller's active selection below.
        val pending = pendingMetadata.remove(id) ?: return
        entries.add(ToneBenchmarkEntry(
            pending.first, if (fileBytes > 0L) fileBytes else pending.second, pending.third,
            cache, resolveMs, loadMs, nativeParseMs, nativeSwapWaitMs, presetMs,
            (android.os.SystemClock.elapsedRealtimeNanos() - totalStartNs) / 1_000_000.0,
            success, cancelled, error
        ))
    }

    private val pendingMetadata = mutableMapOf<Long, Triple<String, Long, Int>>()
    @Synchronized fun registerMetadata(id: Long, name: String, bytes: Long, channel: Int) {
        if (id != 0L) pendingMetadata[id] = Triple(name, bytes, channel)
    }
    fun count(): Int = entries.size
    fun snapshot(): List<ToneBenchmarkEntry> = entries.toList()
    fun clear() { entries.clear(); pendingMetadata.clear() }
    fun report(device: String, androidVersion: String, freeRamMb: Long): String = buildString {
        appendLine("TM TECLAS AO SENHOR • BENCHMARK DE TIMBRES")
        appendLine("Aparelho: $device")
        appendLine("Android: $androidVersion")
        appendLine("RAM livre aprox.: $freeRamMb MB")
        appendLine("Medições: ${entries.size}")
        appendLine("Nota: PARSE_MS e SWAP_WAIT_MS vêm do diagnóstico nativo por seleção; -1.000 = indisponível (ex.: timbre já ativo no canal). LOAD_CALL_MS inclui a chamada JNI completa.")
        appendLine("Nº | TIMBRE | TAMANHO_MB | CANAL | CACHE | RESOLVE_MS | LOAD_CALL_MS | PARSE_MS | SWAP_WAIT_MS | PRESET_MS | TOTAL_MS | RESULTADO")
        entries.forEachIndexed { i, e ->
            appendLine(String.format(Locale.US,
                "%d | %s | %.2f | CH %d | %s | %.3f | %.3f | %.3f | %.3f | %.3f | %.3f | %s",
                i + 1, e.name.replace("|", "/"), e.sizeBytes / 1048576.0, e.channel, e.cache,
                e.resolveMs, e.loadCallMs, e.nativeParseMs, e.nativeSwapWaitMs, e.presetMs, e.totalMs,
                when { e.cancelled -> "CANCELADO"; e.success -> "OK"; else -> "FALHA: ${e.error}" }))
        }
    }
}

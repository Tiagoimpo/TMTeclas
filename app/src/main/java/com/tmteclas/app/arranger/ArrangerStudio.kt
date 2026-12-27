package com.tmteclas.app.arranger

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/** Six independent accompaniment tracks; indices 0–9 remain untouched. */
enum class ArrangerTrack(val title: String, val layer: Int, val midiChannel: Int) {
    BASS("Baixo", 10, 10),
    DRUMS("Bateria", 11, 11),
    PAD("Pad", 12, 12),
    GUITAR_ARP("Guitar / Arp", 13, 13),
    KEYS("Keys", 14, 14),
    PERCUSSION("Percussão", 15, 15)
}

data class ArrangerUiState(
    val playing: Boolean = false,
    val bpm: Int = 72,
    val style: GospelStyle = GospelStyle.WORSHIP_44,
    val section: ArrangementSection = ArrangementSection.VERSE,
    val bar: Long = 1L,
    val chord: String = "—",
    val bassLock: Boolean = true
)

data class ArrangerTrackSettings(
    val enabled: Boolean = false,
    val volume: Float = 0.8f,
    val soundFontPath: String = "",
    val bank: Int = 0,
    val preset: Int = 0
)

data class ArrangerSectionSettings(
    val bars: Int = 4,
    val density: Float = 0.55f,
    val swing: Float = 0f,
    val drumKit: Int = 0,
    val bassPreset: Int = 0
) {
    fun normalized() = copy(
        bars = bars.coerceIn(1, 32),
        density = density.coerceIn(0f, 1f),
        swing = swing.coerceIn(-0.5f, 0.5f),
        drumKit = drumKit.coerceIn(0, 127),
        bassPreset = bassPreset.coerceIn(0, 127)
    )
}

data class ArrangerStylePackage(
    val name: String,
    val style: GospelStyle,
    val bpm: Int,
    val sections: Map<ArrangementSection, ArrangerSectionSettings>
) {
    fun toJson(): String {
        val sectionJson = JSONObject()
        sections.forEach { (section, settings) ->
            val value = settings.normalized()
            sectionJson.put(section.name, JSONObject()
                .put("bars", value.bars)
                .put("density", value.density.toDouble())
                .put("swing", value.swing.toDouble())
                .put("drumKit", value.drumKit)
                .put("bassPreset", value.bassPreset))
        }
        return JSONObject()
            .put("format", "TMTECLAS_ARRANGER")
            .put("version", 1)
            .put("name", name.take(48))
            .put("style", style.name)
            .put("bpm", bpm.coerceIn(40, 220))
            .put("sections", sectionJson)
            .toString(2)
    }

    companion object {
        fun fromJson(raw: String): ArrangerStylePackage {
            val root = JSONObject(raw)
            require(root.optString("format") == "TMTECLAS_ARRANGER") { "Pacote de estilo inválido" }
            require(root.optInt("version") == 1) { "Versão de pacote não suportada" }
            val style = GospelStyle.valueOf(root.getString("style"))
            val sectionObject = root.getJSONObject("sections")
            val sections = linkedMapOf<ArrangementSection, ArrangerSectionSettings>()
            ArrangementSection.entries.forEach { section ->
                val item = sectionObject.optJSONObject(section.name) ?: return@forEach
                sections[section] = ArrangerSectionSettings(
                    bars = item.optInt("bars", 4),
                    density = item.optDouble("density", 0.55).toFloat(),
                    swing = item.optDouble("swing", 0.0).toFloat(),
                    drumKit = item.optInt("drumKit", 0),
                    bassPreset = item.optInt("bassPreset", 0)
                ).normalized()
            }
            return ArrangerStylePackage(
                name = root.optString("name", "Meu Arranjo").take(48),
                style = style,
                bpm = root.optInt("bpm", style.defaultBpm).coerceIn(40, 220),
                sections = sections
            )
        }
    }
}

/**
 * Chord detector with chord extensions, inversions and explicit bass-lock handling.
 * Input is collected from MIDI/UI callbacks; current() is queried on the arranger worker.
 */
class IntelligentChordDetector(
    private val gracePeriodMs: Long = 150L
) {
    private data class NoteKey(val channel: Int, val note: Int)
    private data class NoteState(val velocity: Int, var releasedAt: Long? = null)
    // Uma mesma tecla pode estar pressionada em canais MIDI diferentes.
    private val notes = linkedMapOf<NoteKey, NoteState>()
    private var inputChannel: Int? = null
    private var lowNote = 36
    private var highNote = 84
    var bassLock: Boolean = true

    @Synchronized fun configure(channel: Int? = null, lowest: Int = 36, highest: Int = 84, lockBass: Boolean = true) {
        inputChannel = channel?.coerceIn(0, 15)
        lowNote = lowest.coerceIn(0, 127)
        highNote = highest.coerceIn(lowNote, 127)
        bassLock = lockBass
        notes.keys.removeAll { it.note !in lowNote..highNote }
    }

    @Synchronized fun noteOn(note: Int, channel: Int, velocity: Int) {
        if (channel !in 0..15 || (inputChannel != null && inputChannel != channel)) return
        if (note !in lowNote..highNote || velocity <= 0) return
        notes[NoteKey(channel, note)] = NoteState(velocity.coerceIn(1, 127))
    }

    @Synchronized fun noteOff(note: Int, channel: Int, nowMs: Long = System.currentTimeMillis()) {
        if (channel !in 0..15 || (inputChannel != null && inputChannel != channel)) return
        notes[NoteKey(channel, note)]?.releasedAt = nowMs
    }

    @Synchronized fun current(nowMs: Long = System.currentTimeMillis()): DetectedChord? {
        notes.entries.removeAll { (_, state) -> state.releasedAt?.let { nowMs - it > gracePeriodMs } == true }
        val active = notes.keys.map { it.note }.sorted()
        if (active.size < 2) return null
        val pcs = active.map { Math.floorMod(it, 12) }.toSet()
        if (pcs.size < 2) return null
        val bass = Math.floorMod(active.first(), 12)

        data class Template(val quality: ChordQuality, val intervals: Set<Int>, val suffix: String, val priority: Int)
        val templates = listOf(
            Template(ChordQuality.MAJ7, setOf(0,4,7,11), "maj7", 9),
            Template(ChordQuality.MIN7, setOf(0,3,7,10), "m7", 9),
            Template(ChordQuality.DOM7, setOf(0,4,7,10), "7", 9),
            Template(ChordQuality.MIN7_FLAT5, setOf(0,3,6,10), "m7b5", 9),
            Template(ChordQuality.DIM7, setOf(0,3,6,9), "dim7", 9),
            Template(ChordQuality.MAJOR, setOf(0,4,7), "", 6),
            Template(ChordQuality.MINOR, setOf(0,3,7), "m", 6),
            Template(ChordQuality.SUS2, setOf(0,2,7), "sus2", 7),
            Template(ChordQuality.SUS4, setOf(0,5,7), "sus4", 7),
            Template(ChordQuality.DIMINISHED, setOf(0,3,6), "dim", 6),
            Template(ChordQuality.AUGMENTED, setOf(0,4,8), "aug", 6)
        )
        data class Candidate(val root: Int, val template: Template, val score: Int)
        val candidates = mutableListOf<Candidate>()
        for (root in 0..11) for (template in templates) {
            val expected = template.intervals.map { (root + it) % 12 }.toSet()
            if (!pcs.containsAll(expected)) continue
            val extras = pcs - expected
            // Add9/9/11/13 color tones are accepted without replacing the chord's core identity.
            val score = template.priority * 10 + expected.size * 3 - extras.size * 2 +
                if (bass == root) 2 else 0
            candidates += Candidate(root, template, score)
        }
        val best = candidates.maxByOrNull { it.score }
        val root = best?.root ?: bass
        val quality = best?.template?.quality ?: ChordQuality.UNKNOWN
        val pitchNames = listOf("C","C#","D","D#","E","F","F#","G","G#","A","A#","B")
        val effectiveBass = if (bassLock) bass else root
        val inversion = if (best == null || effectiveBass == root) 0 else {
            val interval = Math.floorMod(effectiveBass - root, 12)
            when (interval) {
                3, 4 -> 1
                7, 8 -> 2
                10, 11 -> 3
                else -> 0
            }
        }
        val extraIntervals = if (best == null) emptySet() else pcs.map { Math.floorMod(it - root, 12) }.toSet() - best.template.intervals
        val extension = when {
            2 in extraIntervals && 10 in best?.template?.intervals.orEmpty() ->
                when (quality) { ChordQuality.MAJ7 -> "maj9"; ChordQuality.MIN7 -> "m9"; else -> "9" }
            5 in extraIntervals && 10 in best?.template?.intervals.orEmpty() -> "11"
            9 in extraIntervals && 10 in best?.template?.intervals.orEmpty() -> "13"
            2 in extraIntervals -> "add9"
            5 in extraIntervals -> "add11"
            9 in extraIntervals -> "6"
            else -> ""
        }
        val slash = if (effectiveBass != root) "/${pitchNames[effectiveBass]}" else ""
        val display = pitchNames[root] + (best?.template?.suffix ?: "?") + extension + slash
        // Bass Lock never discards the actual lowest pressed note: bassPitchClass is always it.
        return DetectedChord(root, quality, effectiveBass, inversion, active.size, display)
    }

    @Synchronized fun clear() = notes.clear()
}

/** Event-to-track routing used by the worker scheduler; never called by Oboe. */
fun ArrangerEvent.Role.track(): ArrangerTrack = when (this) {
    ArrangerEvent.Role.BASS -> ArrangerTrack.BASS
    ArrangerEvent.Role.PAD -> ArrangerTrack.PAD
    ArrangerEvent.Role.DRUM_KICK,
    ArrangerEvent.Role.DRUM_SNARE,
    ArrangerEvent.Role.DRUM_RIM,
    ArrangerEvent.Role.DRUM_HIHAT,
    ArrangerEvent.Role.DRUM_RIDE,
    ArrangerEvent.Role.DRUM_CRASH -> ArrangerTrack.DRUMS
    ArrangerEvent.Role.GUITAR_ARP -> ArrangerTrack.GUITAR_ARP
    ArrangerEvent.Role.KEYS -> ArrangerTrack.KEYS
    ArrangerEvent.Role.PERCUSSION -> ArrangerTrack.PERCUSSION
}

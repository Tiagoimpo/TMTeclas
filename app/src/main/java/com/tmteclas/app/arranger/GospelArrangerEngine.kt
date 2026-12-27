package com.tmteclas.app.arranger

import kotlin.math.max

/** Pure Kotlin arranger primitives. All generation is requested by the control thread,
 * never from Oboe's real-time audio callback. */
enum class GospelStyle(val title: String, val defaultBpm: Int, val numerator: Int, val denominator: Int) {
    WORSHIP_44("Worship 4/4", 72, 4, 4),
    WORSHIP_68("Worship 6/8", 68, 6, 8),
    POP_WORSHIP("Pop Worship", 124, 4, 4),
    BLACK_GOSPEL("Groove / Black Gospel", 108, 4, 4),
    PENTECOSTAL("Pentecostal Moderno", 132, 4, 4)
}

enum class ArrangementSection { INTRO, VERSE, CHORUS, MAIN_A, MAIN_B, BRIDGE, FILL, FILL_IN, BREAK, ENDING }
enum class ChordQuality { MAJOR, MINOR, DIMINISHED, AUGMENTED, SUS2, SUS4, DOM7, MAJ7, MIN7, MIN7_FLAT5, DIM7, UNKNOWN }

data class DetectedChord(
    val rootPitchClass: Int,
    val quality: ChordQuality,
    val bassPitchClass: Int,
    val inversion: Int,
    val noteCount: Int,
    val displayName: String
)

data class ArrangerClock(
    val bpm: Int,
    val numerator: Int,
    val denominator: Int,
    val bar: Long,
    val beat: Int,
    val subdivision: Int
)

data class ArrangerEvent(
    val step: Int,
    val role: Role,
    val midiNote: Int,
    val velocity: Int,
    val durationSteps: Int = 1
) {
    enum class Role { DRUM_KICK, DRUM_SNARE, DRUM_RIM, DRUM_HIHAT, DRUM_RIDE, DRUM_CRASH, BASS, PAD, GUITAR_ARP, KEYS, PERCUSSION }
}

/** Tracks the configured chord zone and holds released notes briefly to avoid chord flicker. */
class ChordDetector(
    private val gracePeriodMs: Long = 140L,
    private val pitchNames: List<String> = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
) {
    private data class HeldNote(var velocity: Int, var releasedAtMs: Long? = null)
    private val held = linkedMapOf<Int, HeldNote>()
    private var channelFilter: Int? = null
    private var lowestNote = 0
    private var highestNote = 127

    fun configureZone(channel: Int?, lowest: Int = 0, highest: Int = 127) {
        channelFilter = channel?.coerceIn(0, 15)
        lowestNote = lowest.coerceIn(0, 127)
        highestNote = highest.coerceIn(lowestNote, 127)
        held.keys.removeAll { it !in lowestNote..highestNote }
    }

    fun noteOn(note: Int, channel: Int, velocity: Int, nowMs: Long) {
        if (channelFilter != null && channelFilter != channel) return
        if (note !in lowestNote..highestNote || velocity <= 0) return
        held[note] = HeldNote(velocity.coerceIn(1, 127))
    }

    fun noteOff(note: Int, channel: Int, nowMs: Long) {
        if (channelFilter != null && channelFilter != channel) return
        held[note]?.releasedAtMs = nowMs
    }

    fun current(nowMs: Long): DetectedChord? {
        held.entries.removeAll { (_, value) ->
            value.releasedAtMs?.let { nowMs - it > gracePeriodMs } ?: false
        }
        val notes = held.keys.sorted()
        if (notes.size < 2) return null
        val pcs = notes.map { Math.floorMod(it, 12) }.toSet()
        if (pcs.size < 2) return null

        val templates = listOf(
            ChordQuality.MAJOR to setOf(0, 4, 7),
            ChordQuality.MINOR to setOf(0, 3, 7),
            ChordQuality.DIMINISHED to setOf(0, 3, 6),
            ChordQuality.AUGMENTED to setOf(0, 4, 8),
            ChordQuality.SUS2 to setOf(0, 2, 7),
            ChordQuality.SUS4 to setOf(0, 5, 7),
            ChordQuality.DOM7 to setOf(0, 4, 7, 10),
            ChordQuality.MAJ7 to setOf(0, 4, 7, 11),
            ChordQuality.MIN7 to setOf(0, 3, 7, 10),
            ChordQuality.MIN7_FLAT5 to setOf(0, 3, 6, 10),
            ChordQuality.DIM7 to setOf(0, 3, 6, 9)
        )
        var match: Pair<Int, ChordQuality>? = null
        for ((quality, intervals) in templates.sortedByDescending { it.second.size }) {
            for (root in 0..11) {
                val expected = intervals.map { (root + it) % 12 }.toSet()
                if (pcs == expected || (pcs.size > expected.size && pcs.containsAll(expected))) {
                    match = root to quality
                    break
                }
            }
            if (match != null) break
        }
        val bass = notes.first() % 12
        val root = match?.first ?: bass
        val quality = match?.second ?: ChordQuality.UNKNOWN
        val inversion = when {
            bass == root -> 0
            quality == ChordQuality.MAJOR && bass == (root + 4) % 12 -> 1
            quality == ChordQuality.MAJOR && bass == (root + 7) % 12 -> 2
            quality == ChordQuality.MINOR && bass == (root + 3) % 12 -> 1
            quality == ChordQuality.MINOR && bass == (root + 7) % 12 -> 2
            else -> 0
        }
        val suffix = when (quality) {
            ChordQuality.MAJOR -> ""
            ChordQuality.MINOR -> "m"
            ChordQuality.DIMINISHED -> "dim"
            ChordQuality.AUGMENTED -> "aug"
            ChordQuality.SUS2 -> "sus2"
            ChordQuality.SUS4 -> "sus4"
            ChordQuality.DOM7 -> "7"
            ChordQuality.MAJ7 -> "maj7"
            ChordQuality.MIN7 -> "m7"
            ChordQuality.MIN7_FLAT5 -> "m7b5"
            ChordQuality.DIM7 -> "dim7"
            ChordQuality.UNKNOWN -> "?"
        }
        val name = pitchNames[root] + suffix + if (bass != root) "/${pitchNames[bass]}" else ""
        return DetectedChord(root, quality, bass, inversion, notes.size, name)
    }

    fun clear() = held.clear()
}

/** Clock math shared by the arranger UI and its worker-thread pattern scheduler. */
class GospelArrangerEngine(
    initialStyle: GospelStyle = GospelStyle.WORSHIP_44
) {
    private var currentStyle: GospelStyle = initialStyle
    val style: GospelStyle get() = currentStyle
    var bpm: Int = style.defaultBpm
        private set
    var section: ArrangementSection = ArrangementSection.MAIN_A
        private set
    var bar: Long = 1L
        private set
    var autoFillBars: Int = 4
        private set

    fun setTempo(value: Int) { bpm = value.coerceIn(40, 220) }
    fun setStyle(value: GospelStyle) {
        currentStyle = value
        setTempo(value.defaultBpm)
    }
    fun setSection(value: ArrangementSection) { section = value }
    fun setAutoFillBars(value: Int) { autoFillBars = if (value <= 4) 4 else 8 }
    fun resetClock() { bar = 1L }

    fun clock(stepInBar: Int): ArrangerClock {
        val stepsPerBeat = if (style.denominator == 8) 2 else 4
        val beat = (stepInBar / stepsPerBeat).coerceIn(0, style.numerator - 1)
        return ArrangerClock(bpm, style.numerator, style.denominator, bar, beat + 1, stepInBar % stepsPerBeat + 1)
    }

    fun advanceBar(): ArrangementSection {
        bar++
        if (section == ArrangementSection.MAIN_A || section == ArrangementSection.MAIN_B || section == ArrangementSection.VERSE || section == ArrangementSection.CHORUS) {
            if (bar > 1L && (bar - 1L) % autoFillBars == 0L) section = ArrangementSection.FILL
        } else if (section == ArrangementSection.FILL || section == ArrangementSection.FILL_IN) {
            section = ArrangementSection.MAIN_B
        }
        return section
    }

    /** Builds one bar of MIDI-like events. Call from a worker/control dispatcher, not audio callback. */
    fun generateBar(chord: DetectedChord?, seed: Int = bar.toInt()): List<ArrangerEvent> {
        val sixEight = style == GospelStyle.WORSHIP_68
        val steps = if (sixEight) 24 else 16
        val events = mutableListOf<ArrangerEvent>()
        val variation = Math.floorMod(seed, 7)
        fun add(step: Int, role: ArrangerEvent.Role, note: Int, velocity: Int, duration: Int = 1) {
            if (step in 0 until steps) events += ArrangerEvent(step, role, note, velocity.coerceIn(1, 127), duration)
        }
        val kick = when (style) {
            GospelStyle.WORSHIP_68 -> listOf(0, 12)
            GospelStyle.POP_WORSHIP -> listOf(0, 8)
            GospelStyle.BLACK_GOSPEL -> listOf(0, 6, 10)
            GospelStyle.PENTECOSTAL -> listOf(0, 8)
            else -> listOf(0)
        }
        kick.forEach { add(it, ArrangerEvent.Role.DRUM_KICK, 36, 94 + (variation % 4) * 4) }
        when (style) {
            GospelStyle.WORSHIP_68 -> {
                listOf(6, 18).forEach { add(it, ArrangerEvent.Role.DRUM_SNARE, 38, 72) }
                (0 until 24 step 4).forEach { add(it, ArrangerEvent.Role.DRUM_RIDE, 51, 48 + (it % 3) * 5) }
            }
            GospelStyle.BLACK_GOSPEL -> {
                listOf(4, 12).forEach { add(it, ArrangerEvent.Role.DRUM_RIM, 37, 74) }
                listOf(3, 7, 11, 15).forEach { add(it, ArrangerEvent.Role.DRUM_HIHAT, 42, 38 + variation * 3) }
                if (variation % 2 == 0) add(14, ArrangerEvent.Role.DRUM_SNARE, 40, 42)
            }
            else -> {
                listOf(4, 12).forEach { add(it, ArrangerEvent.Role.DRUM_SNARE, 38, 76) }
                (0 until 16 step 2).forEach { add(it, ArrangerEvent.Role.DRUM_HIHAT, 42, 42 + (it % 4) * 5) }
            }
        }
        if (section == ArrangementSection.FILL || section == ArrangementSection.FILL_IN || section == ArrangementSection.ENDING) {
            val fillSteps = if (sixEight) listOf(16, 18, 20, 22) else listOf(12, 13, 14, 15)
            fillSteps.forEachIndexed { index, step ->
                add(step, ArrangerEvent.Role.DRUM_SNARE, 38, 62 + index * 12)
            }
            add(steps - 1, ArrangerEvent.Role.DRUM_CRASH, 49, 88)
        } else if (section == ArrangementSection.MAIN_B || section == ArrangementSection.CHORUS || section == ArrangementSection.INTRO) {
            add(0, ArrangerEvent.Role.DRUM_CRASH, 49, 82)
        }
        val root = chord?.rootPitchClass ?: 0
        val third = when (chord?.quality) {
            ChordQuality.MINOR, ChordQuality.MIN7, ChordQuality.MIN7_FLAT5, ChordQuality.DIMINISHED, ChordQuality.DIM7 -> 3
            ChordQuality.SUS2 -> 2
            ChordQuality.SUS4 -> 5
            else -> 4
        }
        val bassMidi = 36 + root
        val bassSteps = when (style) {
            GospelStyle.BLACK_GOSPEL, GospelStyle.POP_WORSHIP -> listOf(0, 4, 8, 12)
            GospelStyle.WORSHIP_68 -> listOf(0, 8, 16)
            else -> listOf(0, 8)
        }
        bassSteps.forEachIndexed { index, step ->
            val approach = if (index == bassSteps.lastIndex && chord != null) (root + 11) % 12 else root
            add(step, ArrangerEvent.Role.BASS, 36 + approach, if (index == 0) 96 else 76, 3)
        }
        if (section != ArrangementSection.BREAK) {
            val padNotes = listOf(48 + root, 48 + root + third, 55 + root)
            padNotes.forEach { add(0, ArrangerEvent.Role.PAD, it, if (section == ArrangementSection.MAIN_B || section == ArrangementSection.CHORUS) 62 else 44, steps) }
            // Guitar/Arp e Keys são pistas próprias; densidade varia conforme a seção e o estilo.
            val arpDensity = when (section) {
                ArrangementSection.CHORUS, ArrangementSection.MAIN_B -> 1.0
                ArrangementSection.BRIDGE, ArrangementSection.BREAK -> 0.25
                else -> 0.65
            }
            val arpIntervals = listOf(0, third, 7, 12)
            for (step in 0 until steps) {
                val pulse = if (sixEight) step % 3 == 0 else step % 2 == 0
                if (pulse && ((step + variation) % 10) / 10.0 < arpDensity) {
                    val degree = arpIntervals[(step / 2 + variation) % arpIntervals.size]
                    add(step, ArrangerEvent.Role.GUITAR_ARP, 60 + root + degree, 42 + (step % 4) * 5, 1)
                }
            }
            val keysVelocity = if (section == ArrangementSection.CHORUS || section == ArrangementSection.MAIN_B) 68 else 48
            listOf(0, if (sixEight) 12 else 8).forEach { step ->
                add(step, ArrangerEvent.Role.KEYS, 60 + root, keysVelocity, if (sixEight) 10 else 7)
                add(step, ArrangerEvent.Role.KEYS, 60 + root + third, keysVelocity - 5, if (sixEight) 10 else 7)
            }
        }
        // Percussão auxiliar discreta, separada da bateria principal.
        val percussionSteps = if (sixEight) listOf(4, 10, 16, 22) else listOf(2, 6, 10, 14)
        percussionSteps.forEachIndexed { index, step ->
            if ((index + variation) % 3 != 0) add(step, ArrangerEvent.Role.PERCUSSION,  shakerNote(), 28 + (index % 3) * 7)
        }
        return events.sortedBy { it.step }
    }

    fun millisecondsPerBeat(): Long = (60_000.0 / max(1, bpm)).toLong()

    fun tapTempo(intervalsMs: List<Long>): Int? {
        val valid = intervalsMs.filter { it in 250L..1500L }.takeLast(6)
        if (valid.size < 2) return null
        val average = valid.average()
        return (60_000.0 / average).toInt().coerceIn(40, 220).also { setTempo(it) }
    }

    private fun shakerNote(): Int = 82
}

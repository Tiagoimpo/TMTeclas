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
        // Grade em semicolcheias: 16 passos em 4/4 e 12 em 6/8.
        // Em 6/8, cada um dos seis tempos de colcheia ocupa dois passos.
        val sixEight = style == GospelStyle.WORSHIP_68
        val steps = if (sixEight) 12 else 16
        val events = mutableListOf<ArrangerEvent>()
        val variation = Math.floorMod(seed, 8)
        fun add(step: Int, role: ArrangerEvent.Role, note: Int, velocity: Int, duration: Int = 1) {
            if (step in 0 until steps) {
                events += ArrangerEvent(step, role, note, velocity.coerceIn(1, 127), duration.coerceAtLeast(1))
            }
        }

        // Bateria com grooves diferentes por estilo; BREAK abre espaço para a banda.
        if (section != ArrangementSection.BREAK) {
            if (sixEight) {
                listOf(0, 6).forEachIndexed { i, step ->
                    add(step, ArrangerEvent.Role.DRUM_KICK, 36, if (i == 0) 102 else 88)
                }
                listOf(3, 9).forEach { add(it, ArrangerEvent.Role.DRUM_SNARE, 38, 70 + variation % 3 * 3) }
                (0 until 12 step 2).forEach { step ->
                    add(step, ArrangerEvent.Role.DRUM_RIDE, 51, if (step == 0 || step == 6) 62 else 43 + (step % 4) * 3)
                }
                if (variation % 3 == 1) add(11, ArrangerEvent.Role.DRUM_HIHAT, 46, 58)
            } else {
                when (style) {
                    GospelStyle.WORSHIP_44 -> {
                        listOf(0, 8).forEach { add(it, ArrangerEvent.Role.DRUM_KICK, 36, if (it == 0) 100 else 86) }
                        listOf(4, 12).forEach { add(it, ArrangerEvent.Role.DRUM_SNARE, 38, 76) }
                        (0 until 16 step 2).forEach { add(it, ArrangerEvent.Role.DRUM_HIHAT, 42, 42 + (it % 4) * 4) }
                        if (variation % 4 == 2) add(10, ArrangerEvent.Role.DRUM_KICK, 36, 66)
                    }
                    GospelStyle.POP_WORSHIP -> {
                        listOf(0, 6, 8, 14).forEachIndexed { i, step ->
                            add(step, ArrangerEvent.Role.DRUM_KICK, 36, if (i == 0) 102 else 78 + (i % 2) * 8)
                        }
                        listOf(4, 12).forEach { add(it, ArrangerEvent.Role.DRUM_SNARE, 38, 82) }
                        (0 until 16 step 2).forEach { add(it, ArrangerEvent.Role.DRUM_HIHAT, 42, 45 + (it % 4) * 5) }
                        if (variation % 2 == 0) add(15, ArrangerEvent.Role.DRUM_SNARE, 38, 42)
                    }
                    GospelStyle.BLACK_GOSPEL -> {
                        listOf(0, 3, 8, 11).forEachIndexed { i, step ->
                            add(step, ArrangerEvent.Role.DRUM_KICK, 36, if (i == 0) 106 else 72 + (i % 2) * 10)
                        }
                        listOf(4, 12).forEach { add(it, ArrangerEvent.Role.DRUM_SNARE, 38, 86) }
                        listOf(2, 10).forEach { add(it, ArrangerEvent.Role.DRUM_RIM, 37, 58) }
                        (0 until 16 step 2).forEach { step ->
                            add(step, ArrangerEvent.Role.DRUM_HIHAT, 42, if (step % 4 == 0) 58 else 39)
                        }
                        if (variation % 2 == 1) add(14, ArrangerEvent.Role.DRUM_SNARE, 40, 48)
                    }
                    GospelStyle.PENTECOSTAL -> {
                        listOf(0, 6, 8, 14).forEachIndexed { i, step ->
                            add(step, ArrangerEvent.Role.DRUM_KICK, 36, if (i == 0) 108 else 80)
                        }
                        listOf(4, 12).forEach { add(it, ArrangerEvent.Role.DRUM_SNARE, 38, 88) }
                        (0 until 16 step 2).forEach { add(it, ArrangerEvent.Role.DRUM_HIHAT, 42, 48 + (it % 4) * 5) }
                        if (variation % 3 == 0) add(7, ArrangerEvent.Role.DRUM_KICK, 36, 62)
                    }
                    GospelStyle.WORSHIP_68 -> Unit
                }
            }

            if (section == ArrangementSection.CHORUS || section == ArrangementSection.MAIN_B ||
                section == ArrangementSection.INTRO) {
                add(0, ArrangerEvent.Role.DRUM_CRASH, 49, if (section == ArrangementSection.INTRO) 72 else 88)
            }
            if (section == ArrangementSection.CHORUS || section == ArrangementSection.MAIN_B) {
                add(steps - 2, ArrangerEvent.Role.DRUM_HIHAT, 46, 62)
            }
        } else {
            // BREAK mantém somente a marcação de prato no início, sem bumbo/caixa contínuos.
            add(0, ArrangerEvent.Role.DRUM_CRASH, 49, 56)
        }

        if (section == ArrangementSection.FILL || section == ArrangementSection.FILL_IN ||
            section == ArrangementSection.ENDING) {
            val fillSteps = if (sixEight) listOf(8, 9, 10, 11) else listOf(12, 13, 14, 15)
            val toms = listOf(45, 47, 50, 38)
            fillSteps.forEachIndexed { index, step ->
                val role = if (index == 3) ArrangerEvent.Role.DRUM_SNARE else ArrangerEvent.Role.DRUM_RIM
                add(step, role, toms[index], 62 + index * 13)
            }
            add(steps - 1, ArrangerEvent.Role.DRUM_CRASH, 49, 92)
        }

        val root = chord?.rootPitchClass ?: 0
        val third = when (chord?.quality) {
            ChordQuality.MINOR, ChordQuality.MIN7, ChordQuality.MIN7_FLAT5,
            ChordQuality.DIMINISHED, ChordQuality.DIM7 -> 3
            ChordQuality.SUS2 -> 2
            ChordQuality.SUS4 -> 5
            else -> 4
        }
        val bassSteps = if (section == ArrangementSection.BREAK) emptyList() else when (style) {
            GospelStyle.BLACK_GOSPEL, GospelStyle.POP_WORSHIP -> listOf(0, 4, 8, 12).filter { it < steps }
            GospelStyle.WORSHIP_68 -> listOf(0, 4, 8)
            else -> listOf(0, 8)
        }
        bassSteps.forEachIndexed { index, step ->
            val approach = if (index == bassSteps.lastIndex && chord != null) (root + 11) % 12 else root
            add(step, ArrangerEvent.Role.BASS, 36 + approach, if (index == 0) 96 else 76, 3)
        }

        if (section != ArrangementSection.BREAK) {
            val padNotes = listOf(48 + root, 48 + root + third, 55 + root)
            padNotes.forEach {
                add(0, ArrangerEvent.Role.PAD, it,
                    if (section == ArrangementSection.MAIN_B || section == ArrangementSection.CHORUS) 62 else 44,
                    steps)
            }
            val arpDensity = when (section) {
                ArrangementSection.CHORUS, ArrangementSection.MAIN_B -> 1.0
                ArrangementSection.BRIDGE -> 0.25
                else -> 0.65
            }
            val arpIntervals = listOf(0, third, 7, 12)
            for (step in 0 until steps) {
                val pulse = step % 2 == 0
                if (pulse && ((step + variation) % 10) / 10.0 < arpDensity) {
                    val degree = arpIntervals[(step / 2 + variation) % arpIntervals.size]
                    add(step, ArrangerEvent.Role.GUITAR_ARP, 60 + root + degree, 42 + (step % 4) * 5)
                }
            }
            val keysVelocity = if (section == ArrangementSection.CHORUS || section == ArrangementSection.MAIN_B) 68 else 48
            listOf(0, if (sixEight) 6 else 8).forEach { step ->
                add(step, ArrangerEvent.Role.KEYS, 60 + root, keysVelocity, if (sixEight) 5 else 7)
                add(step, ArrangerEvent.Role.KEYS, 60 + root + third, keysVelocity - 5, if (sixEight) 5 else 7)
            }
        }

        // Shaker auxiliar em contratempo, separado do kit principal.
        val percussionSteps = if (sixEight) listOf(2, 6, 10) else listOf(2, 6, 10, 14)
        percussionSteps.forEachIndexed { index, step ->
            if (section != ArrangementSection.BREAK && (index + variation) % 3 != 0) {
                add(step, ArrangerEvent.Role.PERCUSSION, shakerNote(), 28 + (index % 3) * 7)
            }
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

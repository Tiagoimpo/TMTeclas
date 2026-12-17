package com.tmteclas.app.stage

enum class StageTab(val label: String) {
    SLOTS("SLOTS"),
    PADS_DRUM("PADS & DRUM"),
    LIBRARY("LIBRARY"),
    MIDI_CONFIG("MIDI & CONFIG")
}

data class LibraryInstrument(
    val id: String,
    val name: String,
    val category: String,
    val sf2FileName: String
)

data class StageSlot(
    val id: Int,
    val name: String,
    val category: String = "Piano",
    val soundFontName: String = "grand_piano_stage.sf2",
    val volume: Float = 0.85f,
    val octave: Int = 0,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val isActive: Boolean = true
)

object DefaultStageCatalog {
    val pianosAndLayers = listOf(
        LibraryInstrument("p_grand", "Grand Piano Stage", "Piano", "grand_piano_stage.sf2"),
        LibraryInstrument("p_bright", "Bright Worship Piano", "Piano", "bright_worship_piano.sf2"),
        LibraryInstrument("p_ep", "Rhodes Suitcase EP", "Piano", "rhodes_suitcase.sf2"),
        LibraryInstrument("pad_warm", "Warm Strings Pad", "Pad", "warm_strings_pad.sf2"),
        LibraryInstrument("synth_lead", "Analog Stage Lead", "Synth", "analog_stage_lead.sf2")
    )

    fun initialSlots(): List<StageSlot> = listOf(
        StageSlot(1, "Grand Piano Stage", "Piano", "grand_piano_stage.sf2", volume = 0.90f),
        StageSlot(2, "Warm Strings Pad", "Pad", "warm_strings_pad.sf2", volume = 0.65f),
        StageSlot(3, "Rhodes Suitcase EP", "Piano", "rhodes_suitcase.sf2", volume = 0.75f, isActive = false),
        StageSlot(4, "Bright Worship Piano", "Piano", "bright_worship_piano.sf2", volume = 0.80f, isActive = false)
    )
}

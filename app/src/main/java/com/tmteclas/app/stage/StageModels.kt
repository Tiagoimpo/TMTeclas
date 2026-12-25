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
    val category: String = "VAZIO",
    val soundFontName: String = "",
    val volume: Float = 0.85f,
    val octave: Int = 0,
    val isMuted: Boolean = false,
    val isSolo: Boolean = false,
    val isActive: Boolean = false
)

object DefaultStageCatalog {
    val pianosAndLayers = listOf(
        LibraryInstrument("p_grand", "Grand Piano Stage", "Piano", "grand_piano_stage.sf2"),
        LibraryInstrument("p_bright", "Bright Worship Piano", "Piano", "bright_worship_piano.sf2"),
        LibraryInstrument("p_ep", "Rhodes Suitcase EP", "Piano", "rhodes_suitcase.sf2"),
        LibraryInstrument("pad_warm", "Warm Strings Pad", "Pad", "warm_strings_pad.sf2"),
        LibraryInstrument("synth_lead", "Analog Stage Lead", "Synth", "analog_stage_lead.sf2")
    )

    fun initialSlots(): List<StageSlot> = List(8) { index ->
        StageSlot(
            id = index + 1,
            name = "SLOT ${String.format("%02d", index + 1)} — Sem timbre",
            category = "VAZIO",
            soundFontName = "",
            volume = 0.85f,
            isActive = false
        )
    }
}

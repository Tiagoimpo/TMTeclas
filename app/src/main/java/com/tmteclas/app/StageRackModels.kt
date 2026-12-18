package com.tmteclas.app

data class RackSnapshot(
    val id: String,
    val label: String,
    val programName: String,
    val bpm: Int = 120,
    val keyTranspose: Int = 0,
    val organLevel: Float = 0.7f,
    val pianoLevel: Float = 0.85f,
    val synthLevel: Float = 0.5f,
    val loopsLevel: Float = 0.4f
)

data class ContinuousPadItem(
    val noteLabel: String,
    val active: Boolean = false,
    val level: Float = 0.65f
)

data class StageRackUiState(
    val bpm: Int = 120,
    val keyTranspose: Int = 0,
    val midiConnected: Boolean = false,
    val cpuLoadPercent: Int = 18,
    val ramMb: Int = 220,
    val activeSnapshotId: String = "A",
    val snapshots: List<RackSnapshot> = listOf(
        RackSnapshot("A", "A", "Worship Atmosphere", 120, 0, 0.6f, 0.9f, 0.45f, 0.3f),
        RackSnapshot("B", "B", "Pad & Piano", 116, 0, 0.3f, 0.95f, 0.6f, 0.2f),
        RackSnapshot("C", "C", "Full Synth Lead", 128, 2, 0.8f, 0.75f, 0.9f, 0.5f),
        RackSnapshot("D", "D", "Intro Loops", 112, -1, 0.4f, 0.6f, 0.4f, 0.85f)
    ),
    val organDrawbars: List<Float> = listOf(0.8f, 0.7f, 0.9f, 0.5f, 0.4f, 0.6f),
    val rotaryFast: Boolean = false,
    val pianoEq: Float = 0.5f,
    val pianoSoft: Float = 0.3f,
    val pianoBoost: Float = 0.2f,
    val synthLayers: List<Float> = listOf(0.7f, 0.55f, 0.4f, 0.25f),
    val loopLevels: List<Float> = listOf(0.75f, 0.5f, 0.35f, 0.6f),
    val pads: List<ContinuousPadItem> = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")
        .map { ContinuousPadItem(it) },
    val arpEnabled: Boolean = false,
    val arpPattern: String = "UP 1/8"
)

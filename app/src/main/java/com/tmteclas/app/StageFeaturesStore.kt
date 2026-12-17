package com.tmteclas.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class LightingProfile(val label: String) {
    STAGE_DARK("Palco Escuro"),
    OUTDOOR_SUN("Sol / Externo"),
    STUDIO("Estudio")
}

data class KeyZoneSplit(
    val slotIndex: Int,
    val minNote: Int = 0,
    val maxNote: Int = 127,
    val octaveShift: Int = 0
)

data class StageScenePreset(
    val id: String,
    val name: String,
    val songKey: String = "C",
    val transposeSemitones: Int = 0,
    val bpm: Int = 120,
    val masterVolume: Float = 0.85f,
    val slotVolumes: List<Float> = List(8) { 0.8f },
    val slotMuted: List<Boolean> = List(8) { false },
    val splits: List<KeyZoneSplit> = (0 until 8).map { KeyZoneSplit(it) }
)

data class StageAudioDiagnostics(
    val sampleRateHz: Int = 48000,
    val burstFrames: Int = 128,
    val estimatedLatencyMs: Float = 5.3f,
    val activeVoicesHint: Int = 0
)

data class StageSuiteState(
    val scenes: List<StageScenePreset> = emptyList(),
    val activeSceneId: String? = null,
    val transposeSemitones: Int = 0,
    val songKey: String = "C",
    val chordDisplay: String = "C",
    val bpm: Int = 120,
    val metronomeEnabled: Boolean = false,
    val lightingProfile: LightingProfile = LightingProfile.STAGE_DARK,
    val isRecordingIdea: Boolean = false,
    val lastRecordingPath: String? = null,
    val panicFadeMs: Int = 80,
    val audioDiagnostics: StageAudioDiagnostics = StageAudioDiagnostics()
)

object StageFeaturesStore {
    private const val PREFS_NAME = "tm_teclas_stage_suite"
    private const val KEY_JSON = "stage_suite_json"

    fun defaultScenes(): List<StageScenePreset> = listOf(
        StageScenePreset(
            id = "scene_piano_pad",
            name = "Piano + Pad",
            songKey = "G",
            transposeSemitones = 0,
            bpm = 72
        ),
        StageScenePreset(
            id = "scene_split_bass",
            name = "Split Baixo / Lead",
            songKey = "C",
            transposeSemitones = 0,
            bpm = 118,
            splits = (0 until 8).map { idx ->
                when (idx) {
                    0 -> KeyZoneSplit(idx, minNote = 24, maxNote = 59, octaveShift = -1)
                    1 -> KeyZoneSplit(idx, minNote = 60, maxNote = 108, octaveShift = 0)
                    else -> KeyZoneSplit(idx)
                }
            }
        )
    )

    fun loadState(context: Context): StageSuiteState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_JSON, null)
        if (raw.isNullOrBlank()) {
            val initialScenes = defaultScenes()
            return StageSuiteState(
                scenes = initialScenes,
                activeSceneId = initialScenes.firstOrNull()?.id
            )
        }
        return runCatching { parseJson(JSONObject(raw)) }.getOrElse {
            val initialScenes = defaultScenes()
            StageSuiteState(scenes = initialScenes, activeSceneId = initialScenes.firstOrNull()?.id)
        }
    }

    fun saveState(context: Context, state: StageSuiteState) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_JSON, toJson(state).toString()).apply()
    }

    fun exportBackupFile(context: Context, state: StageSuiteState): File {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "tm_teclas_backup.json")
        file.writeText(toJson(state).toString(2), Charsets.UTF_8)
        return file
    }

    fun importBackupFile(context: Context, file: File): Result<StageSuiteState> {
        return runCatching {
            val parsed = parseJson(JSONObject(file.readText(Charsets.UTF_8)))
            saveState(context, parsed)
            parsed
        }
    }

    fun createRecordingTargetFile(context: Context): File {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "recordings")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "ideia_${System.currentTimeMillis()}.wav")
    }

    fun computeTapBpm(previousTaps: List<Long>, nowMs: Long, currentBpm: Int): Pair<Int, List<Long>> {
        val filtered = (previousTaps + nowMs).filter { nowMs - it <= 4000L }.takeLast(6)
        if (filtered.size < 2) return currentBpm to filtered
        val intervals = filtered.zipWithNext { a, b -> b - a }.filter { it in 200L..2500L }
        if (intervals.isEmpty()) return currentBpm to filtered
        val avgMs = intervals.average()
        val newBpm = (60000.0 / avgMs).toInt().coerceIn(40, 260)
        return newBpm to filtered
    }

    fun toJson(state: StageSuiteState): JSONObject = JSONObject().apply {
        put("activeSceneId", state.activeSceneId ?: JSONObject.NULL)
        put("transposeSemitones", state.transposeSemitones)
        put("songKey", state.songKey)
        put("chordDisplay", state.chordDisplay)
        put("bpm", state.bpm)
        put("metronomeEnabled", state.metronomeEnabled)
        put("lightingProfile", state.lightingProfile.name)
        put("lastRecordingPath", state.lastRecordingPath ?: JSONObject.NULL)
        put("panicFadeMs", state.panicFadeMs)
        put("audioDiagnostics", JSONObject().apply {
            put("sampleRateHz", state.audioDiagnostics.sampleRateHz)
            put("burstFrames", state.audioDiagnostics.burstFrames)
            put("estimatedLatencyMs", state.audioDiagnostics.estimatedLatencyMs.toDouble())
            put("activeVoicesHint", state.audioDiagnostics.activeVoicesHint)
        })
        put("scenes", JSONArray().apply {
            state.scenes.forEach { scene ->
                put(JSONObject().apply {
                    put("id", scene.id)
                    put("name", scene.name)
                    put("songKey", scene.songKey)
                    put("transposeSemitones", scene.transposeSemitones)
                    put("bpm", scene.bpm)
                    put("masterVolume", scene.masterVolume.toDouble())
                    put("slotVolumes", JSONArray(scene.slotVolumes.map { it.toDouble() }))
                    put("slotMuted", JSONArray(scene.slotMuted))
                    put("splits", JSONArray().apply {
                        scene.splits.forEach { sp ->
                            put(JSONObject().apply {
                                put("slotIndex", sp.slotIndex)
                                put("minNote", sp.minNote)
                                put("maxNote", sp.maxNote)
                                put("octaveShift", sp.octaveShift)
                            })
                        }
                    })
                })
            }
        })
    }

    private fun parseJson(obj: JSONObject): StageSuiteState {
        val scenesArr = obj.optJSONArray("scenes") ?: JSONArray()
        val scenes = (0 until scenesArr.length()).map { i ->
            val s = scenesArr.getJSONObject(i)
            val volsArr = s.optJSONArray("slotVolumes")
            val vols = if (volsArr != null && volsArr.length() == 8) {
                (0 until 8).map { idx -> volsArr.optDouble(idx, 0.8).toFloat() }
            } else List(8) { 0.8f }

            val muteArr = s.optJSONArray("slotMuted")
            val muted = if (muteArr != null && muteArr.length() == 8) {
                (0 until 8).map { idx -> muteArr.optBoolean(idx, false) }
            } else List(8) { false }

            val splitsArr = s.optJSONArray("splits")
            val splits = if (splitsArr != null && splitsArr.length() == 8) {
                (0 until 8).map { idx ->
                    val sp = splitsArr.getJSONObject(idx)
                    KeyZoneSplit(
                        slotIndex = sp.optInt("slotIndex", idx),
                        minNote = sp.optInt("minNote", 0),
                        maxNote = sp.optInt("maxNote", 127),
                        octaveShift = sp.optInt("octaveShift", 0)
                    )
                }
            } else (0 until 8).map { KeyZoneSplit(it) }

            StageScenePreset(
                id = s.optString("id", "scene_$i"),
                name = s.optString("name", "Cena ${i + 1}"),
                songKey = s.optString("songKey", "C"),
                transposeSemitones = s.optInt("transposeSemitones", 0),
                bpm = s.optInt("bpm", 120),
                masterVolume = s.optDouble("masterVolume", 0.85).toFloat(),
                slotVolumes = vols,
                slotMuted = muted,
                splits = splits
            )
        }

        val diagObj = obj.optJSONObject("audioDiagnostics")
        val diag = StageAudioDiagnostics(
            sampleRateHz = diagObj?.optInt("sampleRateHz", 48000) ?: 48000,
            burstFrames = diagObj?.optInt("burstFrames", 128) ?: 128,
            estimatedLatencyMs = diagObj?.optDouble("estimatedLatencyMs", 5.3)?.toFloat() ?: 5.3f,
            activeVoicesHint = diagObj?.optInt("activeVoicesHint", 0) ?: 0
        )

        val profileName = obj.optString("lightingProfile", LightingProfile.STAGE_DARK.name)
        val profile = runCatching { LightingProfile.valueOf(profileName) }
            .getOrDefault(LightingProfile.STAGE_DARK)

        val activeIdRaw = obj.optString("activeSceneId", "")
        return StageSuiteState(
            scenes = if (scenes.isEmpty()) defaultScenes() else scenes,
            activeSceneId = activeIdRaw.ifBlank { null },
            transposeSemitones = obj.optInt("transposeSemitones", 0),
            songKey = obj.optString("songKey", "C"),
            chordDisplay = obj.optString("chordDisplay", "C"),
            bpm = obj.optInt("bpm", 120),
            metronomeEnabled = obj.optBoolean("metronomeEnabled", false),
            lightingProfile = profile,
            lastRecordingPath = obj.optString("lastRecordingPath", "").ifBlank { null },
            panicFadeMs = obj.optInt("panicFadeMs", 80),
            audioDiagnostics = diag
        )
    }
}

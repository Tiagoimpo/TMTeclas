package com.tmteclas.app

import android.content.Context
import com.tmteclas.app.palco.LayerUiState
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class AppSessionSnapshot(
    val layers: List<LayerUiState>,
    val selectedSlot: Int = 0,
    val masterVolume: Float = 0.95f,
    val activeScreen: String = "MODULES"
)

object AppSessionPersistence {
    private const val PREFS = "tmteclas_last_session"
    private const val KEY_SESSION = "session_json_v1"

    fun defaultSession(): AppSessionSnapshot = AppSessionSnapshot(
        layers = List(8) { index ->
            LayerUiState(
                index = index,
                title = "SLOT ${index + 1}",
                soundName = "Sem timbre",
                soundPath = "",
                isEnabled = false,
                volume = if (index == 0) 1.0f else 0.85f,
                pan = 0f,
                transposeSemitones = 0,
                presetIndex = 0,
                midiChannel = index + 1,
                soundError = false
            )
        }
    )

    fun load(context: Context): AppSessionSnapshot {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SESSION, null) ?: return defaultSession()
        return runCatching {
            val root = JSONObject(raw)
            val array = root.optJSONArray("layers") ?: JSONArray()
            val parsed = MutableList(8) { index ->
                val obj = array.optJSONObject(index)
                if (obj == null) {
                    defaultSession().layers[index]
                } else {
                    val path = obj.optString("soundPath", "").trim()
                    val exists = path.isNotBlank() && File(path).isFile && File(path).length() > 0L
                    val missingAssignedFile = path.isNotBlank() && !exists
                    val savedError = obj.optBoolean("soundError", false)
                    LayerUiState(
                        index = index,
                        title = obj.optString("title", "SLOT ${index + 1}"),
                        soundName = when {
                            missingAssignedFile -> "SF2 não encontrado"
                            savedError && path.isBlank() -> obj.optString("soundName", "SF2 não encontrado")
                            path.isBlank() -> "Sem timbre"
                            else -> obj.optString("soundName", "Timbre")
                        },
                        soundPath = if (exists) path else "",
                        isEnabled = exists && obj.optBoolean("isEnabled", false),
                        volume = obj.optDouble("volume", 0.85).toFloat().coerceIn(0f, 1f),
                        pan = obj.optDouble("pan", 0.0).toFloat().coerceIn(-1f, 1f),
                        transposeSemitones = obj.optInt("transposeSemitones", 0).coerceIn(-24, 24),
                        presetIndex = obj.optInt("presetIndex", 0).coerceAtLeast(0),
                        midiChannel = obj.optInt("midiChannel", index + 1).coerceIn(1, 16),
                        soundError = missingAssignedFile || savedError
                    )
                }
            }
            AppSessionSnapshot(
                layers = parsed,
                selectedSlot = root.optInt("selectedSlot", 0).coerceIn(0, 7),
                masterVolume = root.optDouble("masterVolume", 0.95).toFloat().coerceIn(0f, 1f),
                activeScreen = root.optString("activeScreen", "MODULES")
                    .takeIf { it in setOf("MODULES", "PALCO", "SECOND_KEYBOARD", "FADERS", "VS", "TIMBRES", "MIDI", "CIFRAS") }
                    ?: "MODULES"
            )
        }.getOrElse { defaultSession() }
    }

    fun save(context: Context, snapshot: AppSessionSnapshot) {
        val root = JSONObject().apply {
            put("selectedSlot", snapshot.selectedSlot.coerceIn(0, 7))
            put("masterVolume", snapshot.masterVolume.coerceIn(0f, 1f).toDouble())
            put("activeScreen", snapshot.activeScreen)
            put("layers", JSONArray().apply {
                snapshot.layers.take(8).forEachIndexed { index, layer ->
                    put(JSONObject().apply {
                        put("index", index)
                        put("title", layer.title)
                        put("soundName", layer.soundName)
                        put("soundPath", layer.soundPath)
                        put("presetIndex", layer.presetIndex)
                        put("midiChannel", layer.midiChannel)
                        put("volume", layer.volume.coerceIn(0f, 1f).toDouble())
                        put("pan", layer.pan.coerceIn(-1f, 1f).toDouble())
                        put("transposeSemitones", layer.transposeSemitones)
                        put("isEnabled", layer.isEnabled && layer.soundPath.isNotBlank() && !layer.soundError)
                        put("soundError", layer.soundError)
                    })
                }
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SESSION, root.toString())
            .apply()
    }
}

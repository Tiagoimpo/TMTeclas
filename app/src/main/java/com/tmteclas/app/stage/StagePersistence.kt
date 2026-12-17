package com.tmteclas.app.stage

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object StagePersistence {
    private const val PREFS_NAME = "tm_teclas_stage_prefs"
    private const val KEY_SLOTS_JSON = "slots_json_v1"

    suspend fun loadSlots(context: Context): List<StageSlot> = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SLOTS_JSON, null) ?: return@withContext emptyList()
        runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        StageSlot(
                            id = obj.optInt("id", i + 1),
                            name = obj.optString("name", "SLOT ${i + 1}"),
                            category = obj.optString("category", "Piano"),
                            soundFontName = obj.optString("soundFontName", "grand_piano_stage.sf2"),
                            volume = obj.optDouble("volume", 0.85).toFloat().coerceIn(0f, 1f),
                            octave = obj.optInt("octave", 0).coerceIn(-2, 2),
                            isMuted = obj.optBoolean("isMuted", false),
                            isSolo = obj.optBoolean("isSolo", false),
                            isActive = obj.optBoolean("isActive", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveSlots(context: Context, slots: List<StageSlot>) = withContext(Dispatchers.IO) {
        val array = JSONArray()
        slots.forEach { slot ->
            val obj = JSONObject().apply {
                put("id", slot.id)
                put("name", slot.name)
                put("category", slot.category)
                put("soundFontName", slot.soundFontName)
                put("volume", slot.volume.toDouble())
                put("octave", slot.octave)
                put("isMuted", slot.isMuted)
                put("isSolo", slot.isSolo)
                put("isActive", slot.isActive)
            }
            array.put(obj)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SLOTS_JSON, array.toString()).apply()
    }
}

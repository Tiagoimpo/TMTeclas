package com.tmteclas.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Backup portátil das preferências que compõem uma cena de performance.
 * Os SoundFonts permanecem na biblioteca local; o pacote guarda seus caminhos,
 * presets e parâmetros, sem duplicar arquivos SF2 que podem ter vários GB.
 */
object SceneBackup {
    private const val FORMAT = "tmteclas-scene"
    private const val VERSION = 1
    private val preferenceFiles = listOf(
        "tmteclas_audio_session",
        "tmteclas_second_keyboard",
        "tmteclas_arranger",
        "tmteclas_montage_scenes",
        "tmteclas_ui_session",
        "tmteclas_display",
        "tmteclas_stage_theme"
    )

    fun export(context: Context, name: String): String {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("name", name.trim().ifBlank { "Minha cena" })
            .put("createdAt", System.currentTimeMillis())
        val prefsJson = JSONObject()
        preferenceFiles.forEach { fileName ->
            val values = context.getSharedPreferences(fileName, Context.MODE_PRIVATE).all
            val entries = JSONObject()
            values.forEach { (key, value) ->
                val typed = JSONObject()
                when (value) {
                    is String -> typed.put("type", "string").put("value", value)
                    is Boolean -> typed.put("type", "boolean").put("value", value)
                    is Int -> typed.put("type", "int").put("value", value)
                    is Long -> typed.put("type", "long").put("value", value)
                    is Float -> typed.put("type", "float").put("value", value.toDouble())
                    is Set<*> -> typed.put("type", "string_set").put("value", JSONArray(value.filterIsInstance<String>()))
                    else -> return@forEach
                }
                entries.put(key, typed)
            }
            prefsJson.put(fileName, entries)
        }
        root.put("preferences", prefsJson)
        return root.toString(2)
    }

    fun restore(context: Context, raw: String): String {
        val root = JSONObject(raw)
        require(root.optString("format") == FORMAT) { "Este arquivo não é uma cena do Teclas ao Senhor." }
        require(root.optInt("version", -1) == VERSION) { "Versão de cena não compatível com esta versão do aplicativo." }
        val prefsJson = root.optJSONObject("preferences")
            ?: throw IllegalArgumentException("O arquivo não contém as configurações da cena.")
        val restored = mutableListOf<String>()
        preferenceFiles.forEach { fileName ->
            val entries = prefsJson.optJSONObject(fileName) ?: return@forEach
            val editor = context.getSharedPreferences(fileName, Context.MODE_PRIVATE).edit().clear()
            val keys = entries.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val item = entries.optJSONObject(key) ?: continue
                when (item.optString("type")) {
                    "string" -> editor.putString(key, item.optString("value"))
                    "boolean" -> editor.putBoolean(key, item.optBoolean("value"))
                    "int" -> editor.putInt(key, item.optInt("value"))
                    "long" -> editor.putLong(key, item.optLong("value"))
                    "float" -> editor.putFloat(key, item.optDouble("value").toFloat())
                    "string_set" -> {
                        val array = item.optJSONArray("value") ?: JSONArray()
                        editor.putStringSet(key, (0 until array.length()).map { array.optString(it) }.toSet())
                    }
                }
            }
            check(editor.commit()) { "Não foi possível gravar as configurações de $fileName." }
            restored.add(fileName)
        }
        require(restored.isNotEmpty()) { "O arquivo não contém configurações reconhecidas." }
        return root.optString("name", "Cena importada")
    }
}

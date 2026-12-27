package com.tmteclas.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class SoundFontPreset(val name: String, val bank: Int, val program: Int, val index: Int) {
    val category: String get() {
        val n = name.lowercase()
        return when {
            listOf("piano", "keys", "rhodes", "clav", "harpsi").any(n::contains) -> "Piano"
            listOf("organ", "hammond", "church").any(n::contains) -> "Órgão"
            listOf("guitar", "guit", "bass", "baixo", "violin", "viola", "cello", "string", "orchestra").any(n::contains) -> "Cordas"
            listOf("brass", "trumpet", "trombone", "horn", "tuba").any(n::contains) -> "Metais"
            listOf("flute", "oboe", "clarinet", "sax", "reed", "pipe").any(n::contains) -> "Sopros"
            listOf("synth", "lead", "pad", "fx", "ambient").any(n::contains) -> "Synth"
            listOf("drum", "percussion", "timpani").any(n::contains) -> "Percussão"
            else -> "Outros"
        }
    }
}

object SoundFontPresetCatalog {
    private const val CACHE_FILE = "sf2_preset_catalog_v1.json"
    suspend fun load(context: Context, path: String): List<SoundFontPreset> = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.isFile || file.length() <= 0L) return@withContext emptyList()
        val cacheFile = File(context.filesDir, CACHE_FILE)
        val cache = runCatching { JSONObject(if (cacheFile.exists()) cacheFile.readText() else "{}") }.getOrDefault(JSONObject())
        val cached = cache.optJSONObject(path)
        val size = file.length()
        val modified = file.lastModified()
        if (cached != null && cached.optLong("size") == size && cached.optLong("modified") == modified) {
            return@withContext parse(cached.optJSONArray("presets") ?: JSONArray())
        }
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(128 * 1024)
            while (true) { val count = input.read(buffer); if (count < 0) break; digest.update(buffer, 0, count) }
        }
        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        val raw = runCatching { AudioBridge.nativeInspectSoundFontPresets(path) }.getOrDefault("[]")
        val array = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        cache.put(path, JSONObject().apply {
            put("hash", hash); put("size", size); put("modified", modified); put("presets", array)
        })
        runCatching { cacheFile.writeText(cache.toString()) }
        parse(array)
    }
    private fun parse(array: JSONArray): List<SoundFontPreset> = buildList {
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            add(SoundFontPreset(item.optString("name", "Preset ${i+1}"), item.optInt("bank", 0), item.optInt("program", 0), item.optInt("index", i)))
        }
    }
}

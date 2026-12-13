package com.tmteclas.app

import java.io.File

object SoundBankLoader {
    val supportedExtensions = setOf("sf2", "sf3", "sfz", "dspreset", "wav")

    data class SoundPreset(
        val name: String,
        val path: String,
        val format: String
    )

    fun scanDirectory(directoryPath: String): List<SoundPreset> {
        val dir = File(directoryPath)
        if (!dir.exists() || !dir.isDirectory) {
            return emptyList()
        }

        return dir.walkTopDown()
            .filter { it.isFile }
            .mapNotNull { file ->
                val ext = file.extension.lowercase()
                if (ext in supportedExtensions) {
                    SoundPreset(
                        name = file.nameWithoutExtension,
                        path = file.absolutePath,
                        format = ext.uppercase()
                    )
                } else {
                    null
                }
            }
            .sortedBy { it.name.lowercase() }
            .toList()
    }

    fun assignPresetToSlot(slot: Int, preset: SoundPreset) {
        AudioBridge.nativeSetLayerSoundPath(slot, preset.path)
        AudioBridge.nativeSetLayerVolume(slot, 0.85f)
        AudioBridge.nativeSetLayerMute(slot, false)
    }
}

#include <jni.h>
#include <string>
#include <chrono>
#include <android/log.h>
#include <algorithm>
#include <cstdio>
#include <cstdint>
#include <cstring>
#include <fstream>
#include <vector>
#include <utility>
#include "../audio/OboeAudioStream.h"

namespace {
tmt::audio::OboeAudioStream gAudio;

float clamp01(float v) {
    return std::max(0.0f, std::min(1.0f, v));
}

float clampPan(float p) {
    return std::max(-1.0f, std::min(1.0f, p));
}

struct Sf2PresetMetadata {
    uint16_t bank = 0;
    uint16_t preset = 0;
    std::string name;
};

// Read only the RIFF/pdta/phdr metadata. Do not instantiate TinySoundFont just
// to populate the library: parsing sample headers and allocating sample data
// during import/listing caused a full, unnecessary SoundFont load.
bool readSf2PresetMetadata(const std::string& path, std::vector<Sf2PresetMetadata>& presets) {
    presets.clear();
    std::ifstream file(path, std::ios::binary);
    if (!file) return false;

    file.seekg(0, std::ios::end);
    const std::streamoff fileLength = file.tellg();
    if (fileLength < 12) return false;
    file.seekg(0, std::ios::beg);

    auto readU32 = [&file](uint32_t& value) -> bool {
        unsigned char b[4];
        if (!file.read(reinterpret_cast<char*>(b), sizeof(b))) return false;
        value = static_cast<uint32_t>(b[0]) |
            (static_cast<uint32_t>(b[1]) << 8) |
            (static_cast<uint32_t>(b[2]) << 16) |
            (static_cast<uint32_t>(b[3]) << 24);
        return true;
    };
    auto readU16 = [](const unsigned char* b) -> uint16_t {
        return static_cast<uint16_t>(b[0]) |
            (static_cast<uint16_t>(b[1]) << 8);
    };

    char riff[4], form[4];
    uint32_t riffSize = 0;
    if (!file.read(riff, 4) || std::memcmp(riff, "RIFF", 4) != 0 ||
        !readU32(riffSize) || !file.read(form, 4) || std::memcmp(form, "sfbk", 4) != 0) {
        return false;
    }
    const uint64_t riffEnd = 8ull + riffSize;
    if (riffSize < 4 || riffEnd > static_cast<uint64_t>(fileLength)) return false;

    bool foundPhdr = false;
    uint64_t position = 12;
    while (position + 8 <= riffEnd) {
        file.seekg(static_cast<std::streamoff>(position), std::ios::beg);
        char chunkId[4];
        uint32_t chunkSize = 0;
        if (!file.read(chunkId, 4) || !readU32(chunkSize)) return false;
        const uint64_t dataStart = position + 8;
        const uint64_t chunkEnd = dataStart + static_cast<uint64_t>(chunkSize);
        if (chunkEnd > riffEnd || chunkEnd < dataStart) return false;

        if (std::memcmp(chunkId, "LIST", 4) == 0 && chunkSize >= 4) {
            file.seekg(static_cast<std::streamoff>(dataStart), std::ios::beg);
            char listType[4];
            if (!file.read(listType, 4)) return false;
            if (std::memcmp(listType, "pdta", 4) == 0) {
                uint64_t subPosition = dataStart + 4;
                while (subPosition + 8 <= chunkEnd) {
                    file.seekg(static_cast<std::streamoff>(subPosition), std::ios::beg);
                    char subId[4];
                    uint32_t subSize = 0;
                    if (!file.read(subId, 4) || !readU32(subSize)) return false;
                    const uint64_t subData = subPosition + 8;
                    const uint64_t subEnd = subData + static_cast<uint64_t>(subSize);
                    if (subEnd > chunkEnd || subEnd < subData) return false;

                    if (std::memcmp(subId, "phdr", 4) == 0) {
                        constexpr uint32_t kPresetHeaderBytes = 38;
                        if (subSize < kPresetHeaderBytes * 2 ||
                            subSize % kPresetHeaderBytes != 0) return false;
                        const uint32_t records = subSize / kPresetHeaderBytes;
                        presets.reserve(records - 1); // final EOP record is metadata only
                        file.seekg(static_cast<std::streamoff>(subData), std::ios::beg);
                        for (uint32_t i = 0; i + 1 < records; ++i) {
                            unsigned char record[kPresetHeaderBytes];
                            if (!file.read(reinterpret_cast<char*>(record), sizeof(record))) {
                                presets.clear();
                                return false;
                            }
                            size_t nameLength = 0;
                            while (nameLength < 20 && record[nameLength] != 0) ++nameLength;
                            Sf2PresetMetadata item;
                            item.name.assign(reinterpret_cast<const char*>(record), nameLength);
                            item.preset = readU16(record + 20);
                            item.bank = readU16(record + 22);
                            presets.push_back(std::move(item));
                        }
                        foundPhdr = true;
                        break;
                    }
                    subPosition = subEnd + (subSize & 1u);
                }
                if (foundPhdr) break;
            }
        }
        position = chunkEnd + (chunkSize & 1u);
    }
    return foundPhdr && !presets.empty();
}
} // namespace

extern "C" {

JNIEXPORT jobjectArray JNICALL
Java_com_tmteclas_app_AudioBridge_nativeListSoundFontPresets(
    JNIEnv* env, jobject /*thiz*/, jstring path
) {
    jclass stringClass = env->FindClass("java/lang/String");
    jobjectArray empty = env->NewObjectArray(0, stringClass, nullptr);
    if (path == nullptr) return empty;

    const char* rawPath = env->GetStringUTFChars(path, nullptr);
    if (rawPath == nullptr) return empty;
    const std::string filePath(rawPath);
    env->ReleaseStringUTFChars(path, rawPath);

    std::vector<Sf2PresetMetadata> presets;
    if (!readSf2PresetMetadata(filePath, presets)) return empty;

    jobjectArray result = env->NewObjectArray(static_cast<jsize>(presets.size()), stringClass, nullptr);
    for (size_t i = 0; i < presets.size(); ++i) {
        const auto& preset = presets[i];
        const std::string name = preset.name.empty()
            ? "Preset " + std::to_string(i + 1) : preset.name;
        const std::string entry = std::to_string(preset.bank) + "\t" +
            std::to_string(preset.preset) + "\t" + name;
        jstring value = env->NewStringUTF(entry.c_str());
        env->SetObjectArrayElement(result, static_cast<jsize>(i), value);
        env->DeleteLocalRef(value);
    }
    return result;
}

// --- Funções principais chamadas pelo AudioBridge em MainActivity.kt ---

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeStartEngine(JNIEnv* /*env*/, jobject /*thiz*/) {
    if (!gAudio.isRunning()) {
        gAudio.start();
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeStopEngine(JNIEnv* /*env*/, jobject /*thiz*/) {
    gAudio.stop();
}

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetOutputDevice(
    JNIEnv* /*env*/, jobject /*thiz*/, jint deviceId
) {
    return gAudio.setOutputDevice(static_cast<int32_t>(deviceId)) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetBufferBursts(JNIEnv* /*env*/, jobject /*thiz*/, jint bursts) {
    gAudio.setBufferBursts(static_cast<int>(bursts));
}

JNIEXPORT jint JNICALL
Java_com_tmteclas_app_AudioBridge_nativeGetBufferBursts(JNIEnv* /*env*/, jobject /*thiz*/) {
    return static_cast<jint>(gAudio.getBufferBursts());
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetMaxVoices(JNIEnv* /*env*/, jobject /*thiz*/, jint voices) {
    gAudio.setMaxVoices(static_cast<int>(voices));
}

JNIEXPORT jint JNICALL
Java_com_tmteclas_app_AudioBridge_nativeGetMaxVoices(JNIEnv* /*env*/, jobject /*thiz*/) {
    return static_cast<jint>(gAudio.getMaxVoices());
}

JNIEXPORT jint JNICALL
Java_com_tmteclas_app_AudioBridge_nativeGetSampleRate(JNIEnv* /*env*/, jobject /*thiz*/) {
    return static_cast<jint>(gAudio.getActualSampleRate());
}

JNIEXPORT jint JNICALL
Java_com_tmteclas_app_AudioBridge_nativeGetBufferSizeInFrames(JNIEnv* /*env*/, jobject /*thiz*/) {
    return static_cast<jint>(gAudio.getActualBufferSizeInFrames());
}

JNIEXPORT jint JNICALL
Java_com_tmteclas_app_AudioBridge_nativeGetSharingMode(JNIEnv* /*env*/, jobject /*thiz*/) {
    return static_cast<jint>(gAudio.getActualSharingMode());
}

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_AudioBridge_nativeIsRunning(JNIEnv* /*env*/, jobject /*thiz*/) {
    return gAudio.isRunning() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeNoteOn(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jint note,
    jint velocity
) {
    if (!gAudio.isRunning()) {
        gAudio.start();
    }
    const float velNorm = clamp01(static_cast<float>(velocity) / 127.0f);
    gAudio.noteOn(static_cast<int>(note), velNorm, static_cast<int>(slot));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeNoteOff(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jint note
) {
    gAudio.noteOff(static_cast<int>(note), static_cast<int>(slot));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeAllNotesOff(JNIEnv* /*env*/, jobject /*thiz*/) {
    gAudio.setSustain(false);
    for (int n = 0; n < 128; ++n) {
        gAudio.noteOff(n);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetSustain(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jboolean down
) {
    gAudio.setSustain(down == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerSustain(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jboolean down
) {
    gAudio.setLayerSustain(static_cast<int>(slot), down == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetSecondKeyboardRelease(
    JNIEnv* /*env*/, jobject /*thiz*/, jfloat seconds
) {
    gAudio.setSecondKeyboardRelease(static_cast<float>(seconds));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerPitchBend(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jfloat semitones
) {
    gAudio.setLayerPitchBend(static_cast<int>(slot), static_cast<float>(semitones));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerEnabled(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jboolean enabled
) {
    gAudio.setLayerEnabled(static_cast<int>(slot), enabled == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerVolume(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jfloat volume
) {
    gAudio.setLayerVolume(static_cast<int>(slot), clamp01(static_cast<float>(volume)));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerFxSend(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jfloat send
) {
    gAudio.setLayerFxSend(static_cast<int>(slot), clamp01(static_cast<float>(send)));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerPan(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jfloat pan
) {
    gAudio.setLayerPan(static_cast<int>(slot), clampPan(static_cast<float>(pan)));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerTranspose(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jint semitones
) {
    gAudio.setLayerTranspose(static_cast<int>(slot), static_cast<int>(semitones));
}

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerBankPreset(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jint bank, jint program
) {
    return gAudio.setPreset(static_cast<int>(bank), static_cast<int>(program), static_cast<int>(slot))
        ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetPitchBend(
    JNIEnv* /*env*/, jobject /*thiz*/, jfloat semitones
) {
    gAudio.setPitchBend(static_cast<float>(semitones));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerPreset(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jint presetIndex
) {
    gAudio.setPreset(0, static_cast<int>(presetIndex), static_cast<int>(slot));
}

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_AudioBridge_nativeIsLayerSoundFontLoaded(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slot
) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return JNI_FALSE;
    return gAudio.isSoundFontLoaded(static_cast<int>(slot)) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jstring JNICALL
Java_com_tmteclas_app_AudioBridge_nativeGetLayerPresetDiagnostics(
    JNIEnv* env, jobject /*thiz*/, jint slot
) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return env->NewStringUTF("-1|-1|-1|-1|0|0");
    const auto d = gAudio.layerPresetDiagnostics(static_cast<int>(slot));
    char buffer[128];
    std::snprintf(buffer, sizeof(buffer), "%d|%d|%d|%d|%d|%llu",
        d.requestedBank, d.requestedPreset, d.appliedBank, d.appliedPreset,
        d.success ? 1 : 0, static_cast<unsigned long long>(d.revision));
    return env->NewStringUTF(buffer);
}

JNIEXPORT jint JNICALL
Java_com_tmteclas_app_AudioBridge_nativeGetLayerSoundFontActiveVoiceCount(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slot
) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return 0;
    return static_cast<jint>(gAudio.layerSoundFontActiveVoiceCount(static_cast<int>(slot)));
}

JNIEXPORT jstring JNICALL
Java_com_tmteclas_app_AudioBridge_nativeGetLayerSoundFontVoiceStats(
    JNIEnv* env, jobject /*thiz*/, jint slot
) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return env->NewStringUTF("0|0|0|0");
    const int index = static_cast<int>(slot);
    char buffer[128];
    std::snprintf(buffer, sizeof(buffer), "%d|%d|%llu|%llu",
        gAudio.layerSoundFontMaxVoiceCount(index),
        gAudio.layerSoundFontActiveVoiceCount(index),
        static_cast<unsigned long long>(gAudio.layerSoundFontVoiceStealCount(index)),
        static_cast<unsigned long long>(gAudio.layerSoundFontVoiceDropCount(index)));
    return env->NewStringUTF(buffer);
}

JNIEXPORT jint JNICALL
Java_com_tmteclas_app_AudioBridge_nativeGetMainPartsSoundFontActiveVoiceCount(
    JNIEnv* /*env*/, jobject /*thiz*/
) {
    return static_cast<jint>(gAudio.mainPartsSoundFontActiveVoiceCount());
}

JNIEXPORT jstring JNICALL
Java_com_tmteclas_app_AudioBridge_nativeGetLayerSoundFontDiagnostics(
    JNIEnv* env, jobject /*thiz*/, jint slot
) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return env->NewStringUTF("0|0|0|0|0|0");
    const auto d = gAudio.soundFontLoadDiagnostics(static_cast<int>(slot));
    char buffer[160];
    std::snprintf(buffer, sizeof(buffer), "%d|%d|%d|%.3f|%.3f|%.3f",
        d.valid ? 1 : 0, d.success ? 1 : 0, d.cacheHit ? 1 : 0,
        d.loadMs, d.parseMs, d.swapWaitMs);
    return env->NewStringUTF(buffer);
}

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerSoundPath(
    JNIEnv* env,
    jobject /*thiz*/,
    jint slot,
    jstring path
) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return JNI_FALSE;
    if (path == nullptr) {
        return gAudio.loadSoundFontSlot(static_cast<int>(slot), "") ? JNI_TRUE : JNI_FALSE;
    }
    const auto resolveStart = std::chrono::steady_clock::now();
    const char* cStr = env->GetStringUTFChars(path, nullptr);
    if (cStr == nullptr) return JNI_FALSE;
    std::string stdPath(cStr);
    env->ReleaseStringUTFChars(path, cStr);
    const auto resolveMs = std::chrono::duration_cast<std::chrono::milliseconds>(
        std::chrono::steady_clock::now() - resolveStart).count();
    __android_log_print(ANDROID_LOG_INFO, "TMTeclasSF2", "slot=%d file_resolve_ms=%lld path=%s",
        static_cast<int>(slot) + 1, static_cast<long long>(resolveMs), stdPath.c_str());
    if (stdPath.empty()) return gAudio.loadSoundFontSlot(static_cast<int>(slot), "") ? JNI_TRUE : JNI_FALSE;
    const bool loaded = gAudio.loadSoundFontSlot(static_cast<int>(slot), stdPath);
    return loaded ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetMasterVolume(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jfloat volume
) {
    gAudio.setMasterVolume(clamp01(static_cast<float>(volume)));
}

// --- Compatibilidade com chamadas legadas em MainActivity ---

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_MainActivity_nativeInit(JNIEnv* /*env*/, jobject /*thiz*/) {
    return gAudio.start() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeRelease(JNIEnv* /*env*/, jobject /*thiz*/) {
    gAudio.stop();
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetMasterVolume(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jfloat volume
) {
    gAudio.setMasterVolume(clamp01(static_cast<float>(volume)));
}

JNIEXPORT jfloat JNICALL
Java_com_tmteclas_app_MainActivity_nativeGetMasterVolume(JNIEnv* /*env*/, jobject /*thiz*/) {
    return gAudio.getMasterVolume();
}

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_MainActivity_nativeIsRunning(JNIEnv* /*env*/, jobject /*thiz*/) {
    return gAudio.isRunning() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeNoteOn(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint midiNote,
    jfloat velocity,
    jint layer
) {
    if (!gAudio.isRunning()) {
        gAudio.start();
    }
    gAudio.noteOn(static_cast<int>(midiNote), clamp01(static_cast<float>(velocity)), static_cast<int>(layer));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeNoteOff(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint midiNote
) {
    gAudio.noteOff(static_cast<int>(midiNote));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetPitchBend(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jfloat semitones
) {
    gAudio.setPitchBend(static_cast<float>(semitones));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetSustain(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jboolean down
) {
    gAudio.setSustain(down == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetReverbMix(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jfloat mix
) {
    gAudio.setReverbMix(clamp01(static_cast<float>(mix)));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetEq(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jfloat bassDb,
    jfloat midDb,
    jfloat trebleDb
) {
    gAudio.setEq(
        static_cast<float>(bassDb),
        static_cast<float>(midDb),
        static_cast<float>(trebleDb)
    );
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetLayerEnabled(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jboolean enabled
) {
    gAudio.setLayerEnabled(static_cast<int>(slot), enabled == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetLayerVolume(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jfloat volume
) {
    gAudio.setLayerVolume(static_cast<int>(slot), clamp01(static_cast<float>(volume)));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetLayerPan(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jfloat pan
) {
    gAudio.setLayerPan(static_cast<int>(slot), clampPan(static_cast<float>(pan)));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetLayerTranspose(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jint semitones
) {
    gAudio.setLayerTranspose(static_cast<int>(slot), static_cast<int>(semitones));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetLayerPreset(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jint presetIndex
) {
    gAudio.setPreset(0, static_cast<int>(presetIndex), static_cast<int>(slot));
}

} // extern "C"

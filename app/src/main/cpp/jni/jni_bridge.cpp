#include <jni.h>
#include <string>
#include <chrono>
#include <android/log.h>
#include <algorithm>
#include <cstdio>
#include "../audio/OboeAudioStream.h"
#include "../soundfont/tsf.h"

namespace {
tmt::audio::OboeAudioStream gAudio;

float clamp01(float v) {
    return std::max(0.0f, std::min(1.0f, v));
}

float clampPan(float p) {
    return std::max(-1.0f, std::min(1.0f, p));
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
    tsf* font = tsf_load_filename(rawPath);
    env->ReleaseStringUTFChars(path, rawPath);
    if (font == nullptr) return empty;

    const int count = std::max(0, tsf_get_presetcount(font));
    jobjectArray result = env->NewObjectArray(count, stringClass, nullptr);
    for (int i = 0; i < count; ++i) {
        const char* rawName = tsf_get_presetname(font, i);
        const std::string name = rawName != nullptr ? rawName : "Preset " + std::to_string(i + 1);
        const std::string entry = std::to_string(tsf_get_presetbank(font, i)) + "\t" +
            std::to_string(tsf_get_presetnumber(font, i)) + "\t" + name;
        jstring value = env->NewStringUTF(entry.c_str());
        env->SetObjectArrayElement(result, i, value);
        env->DeleteLocalRef(value);
    }
    tsf_close(font);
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

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerBankPreset(
    JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jint bank, jint program
) {
    gAudio.setPreset(static_cast<int>(bank), static_cast<int>(program), static_cast<int>(slot));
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

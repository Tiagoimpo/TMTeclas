#include <jni.h>
#include <string>
#include <algorithm>
#include "../audio/OboeAudioStream.h"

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
    gAudio.allNotesOff();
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
Java_com_tmteclas_app_AudioBridge_nativeSetLayerEnabled(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jboolean enabled
) {
    gAudio.setLayerEnabled(static_cast<int>(slot), enabled == JNI_TRUE);
    if (!gAudio.isRunning()) gAudio.start();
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
Java_com_tmteclas_app_AudioBridge_nativeSetLayerPreset(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot,
    jint presetIndex
) {
    gAudio.setPreset(static_cast<int>(slot), 0, static_cast<int>(presetIndex));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerSoundPath(
    JNIEnv* env,
    jobject /*thiz*/,
    jint slot,
    jstring path
) {
    if (path == nullptr) {
        gAudio.loadSoundFontSlot(static_cast<int>(slot), "");
        return;
    }
    const char* cStr = env->GetStringUTFChars(path, nullptr);
    std::string stdPath = cStr != nullptr ? std::string(cStr) : std::string();
    if (cStr != nullptr) {
        env->ReleaseStringUTFChars(path, cStr);
    }
    gAudio.loadSoundFontSlot(static_cast<int>(slot), stdPath);
}

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_AudioBridge_nativeIsLayerSoundLoaded(
    JNIEnv* /*env*/,
    jobject /*thiz*/,
    jint slot
) {
    return gAudio.isLayerSoundLoaded(static_cast<int>(slot)) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetIndependentSoundPath(JNIEnv* env, jobject /*thiz*/, jstring path) {
    if (!gAudio.isRunning()) gAudio.start();
    if (path == nullptr) { gAudio.loadIndependentSoundFont(""); return; }
    const char* chars = env->GetStringUTFChars(path, nullptr);
    const std::string value = chars != nullptr ? std::string(chars) : std::string();
    if (chars != nullptr) env->ReleaseStringUTFChars(path, chars);
    gAudio.loadIndependentSoundFont(value);
}

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_AudioBridge_nativeIsIndependentSoundLoaded(JNIEnv* /*env*/, jobject /*thiz*/) {
    return gAudio.isIndependentSoundFontLoaded() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetIndependentPreset(JNIEnv* /*env*/, jobject /*thiz*/, jint preset) {
    gAudio.setIndependentPreset(0, static_cast<int>(preset));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetIndependentVolume(JNIEnv* /*env*/, jobject /*thiz*/, jfloat volume) {
    gAudio.setIndependentVolume(clamp01(static_cast<float>(volume)));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetIndependentTranspose(JNIEnv* /*env*/, jobject /*thiz*/, jint semitones) {
    gAudio.setIndependentTranspose(static_cast<int>(semitones));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeIndependentNoteOn(JNIEnv* /*env*/, jobject /*thiz*/, jint note, jint velocity) {
    if (!gAudio.isRunning()) gAudio.start();
    gAudio.independentNoteOn(static_cast<int>(note), clamp01(static_cast<float>(velocity) / 127.0f));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeIndependentNoteOff(JNIEnv* /*env*/, jobject /*thiz*/, jint note) {
    gAudio.independentNoteOff(static_cast<int>(note));
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeIndependentAllNotesOff(JNIEnv* /*env*/, jobject /*thiz*/) {
    gAudio.independentAllNotesOff();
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
    gAudio.noteOff(static_cast<int>(midiNote), 0);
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
    if (!gAudio.isRunning()) gAudio.start();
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
    gAudio.setPreset(static_cast<int>(slot), 0, static_cast<int>(presetIndex));
}

} // extern "C"

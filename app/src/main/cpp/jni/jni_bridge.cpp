#include <jni.h>
#include <string>
#include "../audio/OboeAudioStream.h"

namespace {
tmt::audio::OboeAudioStream gAudio;
} // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_MainActivity_nativeInit(JNIEnv* /*env*/, jobject /*thiz*/) {
    return gAudio.start() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeRelease(JNIEnv* /*env*/, jobject /*thiz*/) {
    gAudio.stop();
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetMasterVolume(JNIEnv* /*env*/, jobject /*thiz*/, jfloat volume) {
    gAudio.setMasterVolume(volume);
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
Java_com_tmteclas_app_MainActivity_nativeNoteOn(JNIEnv* /*env*/, jobject /*thiz*/, jint midiNote, jfloat velocity, jint layer) {
    gAudio.noteOn(midiNote, velocity, layer);
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeNoteOff(JNIEnv* /*env*/, jobject /*thiz*/, jint midiNote) {
    gAudio.noteOff(midiNote);
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetPitchBend(JNIEnv* /*env*/, jobject /*thiz*/, jfloat semitones) {
    gAudio.setPitchBend(semitones);
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetSustain(JNIEnv* /*env*/, jobject /*thiz*/, jboolean down) {
    gAudio.setSustain(down == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetReverbMix(JNIEnv* /*env*/, jobject /*thiz*/, jfloat mix) {
    gAudio.setReverbMix(mix);
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetEq(JNIEnv* /*env*/, jobject /*thiz*/, jfloat bassDb, jfloat midDb, jfloat trebleDb) {
    gAudio.setEq(bassDb, midDb, trebleDb);
}

JNIEXPORT jint JNICALL
Java_com_tmteclas_app_MainActivity_nativeGetActiveVoiceCount(JNIEnv* /*env*/, jobject /*thiz*/) {
    return gAudio.getActiveVoiceCount();
}

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_MainActivity_nativeLoadSoundFont(JNIEnv* env, jobject /*thiz*/, jint slotIndex, jstring pathStr) {
    if (pathStr == nullptr) return JNI_FALSE;
    const char* chars = env->GetStringUTFChars(pathStr, nullptr);
    std::string path(chars ? chars : "");
    if (chars != nullptr) {
        env->ReleaseStringUTFChars(pathStr, chars);
    }
    return gAudio.loadSoundFontSlot(slotIndex, path) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetPreset(JNIEnv* /*env*/, jobject /*thiz*/, jint bank, jint preset) {
    gAudio.setPreset(bank, preset);
}

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_MainActivity_nativeIsSoundFontLoaded(JNIEnv* /*env*/, jobject /*thiz*/) {
    return gAudio.isSoundFontLoaded() ? JNI_TRUE : JNI_FALSE;
}


JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_MainActivity_nativeSetLayerSoundPath(JNIEnv* env, jobject /*thiz*/, jint slotIndex, jstring pathStr) {
    std::string path;
    if (pathStr != nullptr) {
        const char* chars = env->GetStringUTFChars(pathStr, nullptr);
        if (chars != nullptr) {
            path.assign(chars);
            env->ReleaseStringUTFChars(pathStr, chars);
        }
    }
    return gAudio.loadSoundFontSlot(slotIndex, path) ? JNI_TRUE : JNI_FALSE;
}

} // extern "C"

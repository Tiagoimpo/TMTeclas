// TMTECLAS_NULL_GUARD
#include <jni.h>
#include <string>
#include "AudioEngine.h"

namespace {
AudioEngine* gEngine = nullptr;
}

extern "C" {

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeStartEngine(JNIEnv* /*env*/, jobject /*thiz*/) {
    try {
        if (!gEngine) {
            gEngine = new AudioEngine();
        }
        if (gEngine) {
            gEngine->start();
        }
    } catch (...) {
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeStopEngine(JNIEnv* /*env*/, jobject /*thiz*/) {
    if (gEngine) {
        gEngine->stop();
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeNoteOn(JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jint note, jint velocity) {
    if (gEngine) {
        gEngine->noteOn(slot, note, velocity);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeNoteOff(JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jint note) {
    if (gEngine) {
        gEngine->noteOff(slot, note);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeAllNotesOff(JNIEnv* /*env*/, jobject /*thiz*/) {
    if (gEngine) {
        gEngine->allNotesOff();
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetSustain(JNIEnv* /*env*/, jobject /*thiz*/, jboolean down) {
    if (gEngine) {
        gEngine->setSustainPedal(down == JNI_TRUE);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerEnabled(JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jboolean enabled) {
    if (gEngine) {
        gEngine->setLayerEnabled(slot, enabled == JNI_TRUE);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerVolume(JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jfloat volume) {
    if (gEngine) {
        gEngine->setLayerVolume(slot, volume);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerPan(JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jfloat pan) {
    if (gEngine) {
        gEngine->setLayerPan(slot, pan);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerTranspose(JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jint semitones) {
    if (gEngine) {
        gEngine->setLayerTranspose(slot, semitones);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerPreset(JNIEnv* /*env*/, jobject /*thiz*/, jint slot, jint presetIndex) {
    if (gEngine) {
        gEngine->setLayerPreset(slot, presetIndex);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerSoundPath(JNIEnv* env, jobject /*thiz*/, jint slot, jstring path) {
    if (!gEngine || path == nullptr) return;
    const char* chars = env->GetStringUTFChars(path, nullptr);
    if (chars != nullptr) {
        gEngine->setLayerSoundPath(slot, std::string(chars));
        env->ReleaseStringUTFChars(path, chars);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetMasterVolume(JNIEnv* /*env*/, jobject /*thiz*/, jfloat volume) {
    if (gEngine) {
        gEngine->setMasterVolume(volume);
    }
}

} // extern "C"

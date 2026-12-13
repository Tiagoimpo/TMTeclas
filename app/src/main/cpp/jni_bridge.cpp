#include "AudioEngine.h"

#include <jni.h>
#include <memory>
#include <string>

namespace {
    std::unique_ptr<AudioEngine> gAudioEngine;
}

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_tmteclas_app_AudioBridge_nativeStart(JNIEnv * /*env*/, jobject /*thiz*/, jint bufferFrames) {
    if (!gAudioEngine) {
        gAudioEngine = std::make_unique<AudioEngine>();
    }
    return gAudioEngine->start(bufferFrames) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeStop(JNIEnv * /*env*/, jobject /*thiz*/) {
    if (gAudioEngine) {
        gAudioEngine->stop();
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeNoteOn(JNIEnv * /*env*/, jobject /*thiz*/, jint channel, jint note, jint velocity) {
    if (gAudioEngine) {
        gAudioEngine->noteOn(channel, note, velocity);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeNoteOff(JNIEnv * /*env*/, jobject /*thiz*/, jint channel, jint note) {
    if (gAudioEngine) {
        gAudioEngine->noteOff(channel, note);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetSustain(JNIEnv * /*env*/, jobject /*thiz*/, jboolean down) {
    if (gAudioEngine) {
        gAudioEngine->setSustain(down == JNI_TRUE);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeAllNotesOff(JNIEnv * /*env*/, jobject /*thiz*/) {
    if (gAudioEngine) {
        gAudioEngine->allNotesOff();
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerVolume(JNIEnv * /*env*/, jobject /*thiz*/, jint slot, jfloat volume) {
    if (gAudioEngine) {
        gAudioEngine->setLayerVolume(slot, volume);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerMute(JNIEnv * /*env*/, jobject /*thiz*/, jint slot, jboolean muted) {
    if (gAudioEngine) {
        gAudioEngine->setLayerMute(slot, muted == JNI_TRUE);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerRange(JNIEnv * /*env*/, jobject /*thiz*/, jint slot, jint keyMin, jint keyMax) {
    if (gAudioEngine) {
        gAudioEngine->setLayerRange(slot, keyMin, keyMax);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerTranspose(JNIEnv * /*env*/, jobject /*thiz*/, jint slot, jint semitones) {
    if (gAudioEngine) {
        gAudioEngine->setLayerTranspose(slot, semitones);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetLayerSoundPath(JNIEnv *env, jobject /*thiz*/, jint slot, jstring path) {
    if (!gAudioEngine || path == nullptr) return;
    const char *chars = env->GetStringUTFChars(path, nullptr);
    if (chars != nullptr) {
        gAudioEngine->setLayerSoundPath(slot, std::string(chars));
        env->ReleaseStringUTFChars(path, chars);
    }
}

JNIEXPORT void JNICALL
Java_com_tmteclas_app_AudioBridge_nativeSetMasterVolume(JNIEnv * /*env*/, jobject /*thiz*/, jfloat volume) {
    if (gAudioEngine) {
        gAudioEngine->setMasterVolume(volume);
    }
}

}

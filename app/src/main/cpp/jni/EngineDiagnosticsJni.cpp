#include <jni.h>
#include "engine/VoiceManager.h"

namespace {
tm::engine::VoiceManager gDiagVoiceManager(64);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_tmtimbres_app_audio_AudioEngineBridge_nativeActiveVoiceCount(
        JNIEnv*,
        jobject) {
    return gDiagVoiceManager.activeCount();
}

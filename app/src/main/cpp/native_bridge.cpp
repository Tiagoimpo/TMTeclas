#include <jni.h>
#include <android/log.h>
#include <atomic>

#define LOG_TAG "TmTimbresNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

namespace {
std::atomic<bool> gEngineRunning{false};
std::atomic<float> gMasterVolume{0.8f};
} // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_tmtimbres_app_NativeEngineBridge_nativeInit(JNIEnv* env, jobject thiz) {
    (void)env;
    (void)thiz;
    gEngineRunning.store(true);
    LOGI("NativeEngineBridge inicializado");
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_tmtimbres_app_NativeEngineBridge_nativeRelease(JNIEnv* env, jobject thiz) {
    (void)env;
    (void)thiz;
    gEngineRunning.store(false);
    LOGI("NativeEngineBridge liberado");
}

JNIEXPORT void JNICALL
Java_com_tmtimbres_app_NativeEngineBridge_nativeSetMasterVolume(JNIEnv* env, jobject thiz, jfloat volume) {
    (void)env;
    (void)thiz;
    float clamped = volume < 0.0f ? 0.0f : (volume > 1.0f ? 1.0f : volume);
    gMasterVolume.store(clamped);
}

JNIEXPORT jfloat JNICALL
Java_com_tmtimbres_app_NativeEngineBridge_nativeGetMasterVolume(JNIEnv* env, jobject thiz) {
    (void)env;
    (void)thiz;
    return gMasterVolume.load();
}

JNIEXPORT jboolean JNICALL
Java_com_tmtimbres_app_NativeEngineBridge_nativeIsRunning(JNIEnv* env, jobject thiz) {
    (void)env;
    (void)thiz;
    return gEngineRunning.load() ? JNI_TRUE : JNI_FALSE;
}

} // extern "C"

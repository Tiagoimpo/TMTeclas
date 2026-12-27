#include <jni.h>
#include <string>
#include <algorithm>
#include <sstream>
#include "../audio/OboeAudioStream.h"

namespace {
tmt::audio::OboeAudioStream gAudio;
float clamp01(float v){return std::clamp(v,0.0f,1.0f);}
float clampPan(float v){return std::clamp(v,-1.0f,1.0f);}
}

extern "C" {
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeStartEngine(JNIEnv*,jobject){
    if(!gAudio.isRunning())gAudio.start();
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeStopEngine(JNIEnv*,jobject){gAudio.stop();}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeNoteOn(JNIEnv*,jobject,jint slot,jint note,jint velocity){
    if(!gAudio.isRunning()&&!gAudio.start())return;
    gAudio.noteOn(static_cast<int>(note),clamp01(static_cast<float>(velocity)/127.0f),static_cast<int>(slot));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeNoteOff(JNIEnv*,jobject,jint slot,jint note){
    gAudio.noteOff(static_cast<int>(slot),static_cast<int>(note));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeAllNotesOff(JNIEnv*,jobject){gAudio.allNotesOff();}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetSustain(JNIEnv*,jobject,jboolean down){
    gAudio.setSustain(down==JNI_TRUE);
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetPitchBend(JNIEnv*,jobject,jfloat semitones){
    gAudio.setPitchBend(std::clamp(static_cast<float>(semitones),-2.0f,2.0f));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeMidiControlChange(JNIEnv*,jobject,jint controller,jint value){
    gAudio.setMidiControlChange(static_cast<int>(controller),static_cast<int>(value));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetLayerSustain(JNIEnv*,jobject,jint slot,jboolean down){
    gAudio.setLayerSustain(static_cast<int>(slot),down==JNI_TRUE);
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetLayerPitchBend(JNIEnv*,jobject,jint slot,jfloat semitones){
    gAudio.setLayerPitchBend(static_cast<int>(slot),std::clamp(static_cast<float>(semitones),-2.0f,2.0f));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetLayerControlChange(JNIEnv*,jobject,jint slot,jint controller,jint value){
    gAudio.setLayerControlChange(static_cast<int>(slot),static_cast<int>(controller),static_cast<int>(value));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeAllNotesOffLayer(JNIEnv*,jobject,jint slot){
    gAudio.allNotesOffLayer(static_cast<int>(slot));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetLayerEnabled(JNIEnv*,jobject,jint slot,jboolean enabled){
    gAudio.setLayerEnabled(static_cast<int>(slot),enabled==JNI_TRUE);
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetLayerVolume(JNIEnv*,jobject,jint slot,jfloat volume){
    gAudio.setLayerVolume(static_cast<int>(slot),clamp01(static_cast<float>(volume)));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetLayerPan(JNIEnv*,jobject,jint slot,jfloat pan){
    gAudio.setLayerPan(static_cast<int>(slot),clampPan(static_cast<float>(pan)));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetLayerTranspose(JNIEnv*,jobject,jint slot,jint semitones){
    gAudio.setLayerTranspose(static_cast<int>(slot),static_cast<float>(semitones));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetLayerPreset(JNIEnv*,jobject,jint slot,jint preset){
    gAudio.setLayerPreset(static_cast<int>(slot),0,static_cast<int>(preset));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetLayerPresetIndex(JNIEnv*,jobject,jint slot,jint presetIndex){
    gAudio.setLayerPresetIndex(static_cast<int>(slot),static_cast<int>(presetIndex));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetLayerPresetWithBank(JNIEnv*,jobject,jint slot,jint bank,jint preset){
    gAudio.setLayerPreset(static_cast<int>(slot),static_cast<int>(bank),static_cast<int>(preset));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetLayerSoundPath(JNIEnv* env,jobject,jint slot,jstring path){
    if(path==nullptr){gAudio.loadSoundFontSlot(static_cast<int>(slot),"");return;}
    const char* chars=env->GetStringUTFChars(path,nullptr);
    if(!chars){gAudio.loadSoundFontSlot(static_cast<int>(slot),"");return;}
    const std::string filePath(chars);
    env->ReleaseStringUTFChars(path,chars);
    gAudio.loadSoundFontSlot(static_cast<int>(slot),filePath);
}

JNIEXPORT jstring JNICALL Java_com_tmteclas_app_AudioBridge_nativeInspectSoundFontPresets(JNIEnv* env,jobject,jstring path){
    if(path==nullptr)return env->NewStringUTF("[]");
    const char* chars=env->GetStringUTFChars(path,nullptr);
    if(!chars)return env->NewStringUTF("[]");
    const auto presets=tmt::sf::SoundFontLoader::inspectPresets(std::string(chars));
    env->ReleaseStringUTFChars(path,chars);
    auto escape=[](const std::string& value){
        std::string out;
        for(char c:value){ if(c=='"'||c=='\\')out.push_back('\\'); if(c=='\n'||c=='\r')continue; out.push_back(c); }
        return out;
    };
    std::ostringstream json; json<<"[";
    for(std::size_t i=0;i<presets.size();++i){
        if(i)json<<",";
        const auto& p=presets[i];
        json<<"{\"name\":\""<<escape(p.name)<<"\",\"bank\":"<<p.bank
            <<",\"program\":"<<p.program<<",\"index\":"<<p.index<<"}";
    }
    json<<"]";
    return env->NewStringUTF(json.str().c_str());
}

JNIEXPORT void JNICALL Java_com_tmteclas_app_AudioBridge_nativeSetMasterVolume(JNIEnv*,jobject,jfloat volume){
    gAudio.setMasterVolume(clamp01(static_cast<float>(volume)));
}

// Compatibility symbols for older Kotlin declarations.
JNIEXPORT jboolean JNICALL Java_com_tmteclas_app_MainActivity_nativeInit(JNIEnv*,jobject){
    return gAudio.start()?JNI_TRUE:JNI_FALSE;
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_MainActivity_nativeRelease(JNIEnv*,jobject){gAudio.stop();}
JNIEXPORT void JNICALL Java_com_tmteclas_app_MainActivity_nativeSetMasterVolume(JNIEnv*,jobject,jfloat volume){
    gAudio.setMasterVolume(clamp01(static_cast<float>(volume)));
}
JNIEXPORT jfloat JNICALL Java_com_tmteclas_app_MainActivity_nativeGetMasterVolume(JNIEnv*,jobject){
    return gAudio.getMasterVolume();
}
JNIEXPORT jboolean JNICALL Java_com_tmteclas_app_MainActivity_nativeIsRunning(JNIEnv*,jobject){
    return gAudio.isRunning()?JNI_TRUE:JNI_FALSE;
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_MainActivity_nativeNoteOn(JNIEnv*,jobject,jint note,jfloat velocity,jint layer){
    if(!gAudio.isRunning()&&!gAudio.start())return;
    gAudio.noteOn(static_cast<int>(note),clamp01(static_cast<float>(velocity)),static_cast<int>(layer));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_MainActivity_nativeNoteOff(JNIEnv*,jobject,jint note){
    gAudio.noteOff(0,static_cast<int>(note));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_MainActivity_nativeSetPitchBend(JNIEnv*,jobject,jfloat semitones){
    gAudio.setPitchBend(static_cast<float>(semitones));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_MainActivity_nativeSetSustain(JNIEnv*,jobject,jboolean down){
    gAudio.setSustain(down==JNI_TRUE);
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_MainActivity_nativeSetReverbMix(JNIEnv*,jobject,jfloat mix){
    gAudio.setReverbMix(clamp01(static_cast<float>(mix)));
}
JNIEXPORT void JNICALL Java_com_tmteclas_app_MainActivity_nativeSetEq(JNIEnv*,jobject,jfloat bass,jfloat mid,jfloat treble){
    gAudio.setEq(static_cast<float>(bass),static_cast<float>(mid),static_cast<float>(treble));
}
} // extern "C"

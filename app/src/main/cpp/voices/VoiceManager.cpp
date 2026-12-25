#include "VoiceManager.h"
#include <algorithm>

namespace tmt::voices {
int VoiceManager::pickSlot() {
    // Cada Note On cria uma voz própria, inclusive quando a mesma tecla
    // é repetida antes do Note Off anterior.
    for (int i=0;i<kMaxVoices;++i) if (!voices_[i].active) return i;
    int oldest=0;
    for (int i=1;i<kMaxVoices;++i) if (voices_[i].age<voices_[oldest].age) oldest=i;
    return oldest;
}
void VoiceManager::noteOn(int note,float velocity,int layer) {
    if(note<0||note>127||layer<0||layer>=8)return;
    const float vel=std::clamp(velocity,0.0f,1.0f);
    if(vel<=0.001f){noteOffForLayer(note,layer,false);return;}
    std::lock_guard<std::mutex> lock(mutex_);
    auto& v=voices_[pickSlot()];
    v.active=true;v.note=note;v.layer=layer;v.velocity=vel;v.phase=0.0;v.env=0.0f;
    v.sustained=false;v.releasing=false;v.age=++counter_;
}
void VoiceManager::noteOff(int note,bool sustain) {
    std::lock_guard<std::mutex> lock(mutex_);
    SynthVoice* oldest=nullptr;
    for(auto&v:voices_) {
        if(v.active&&v.note==note&&!v.releasing&&
           (!oldest||v.age<oldest->age)) oldest=&v;
    }
    if(oldest) {
        if(sustain){oldest->sustained=true;oldest->releasing=false;}
        else{oldest->sustained=false;oldest->releasing=true;}
    }
}
void VoiceManager::noteOffForLayer(int note,int layer,bool sustain) {
    std::lock_guard<std::mutex> lock(mutex_);
    // Solta uma ocorrência por Note Off; notas repetidas continuam sustentadas.
    SynthVoice* oldest=nullptr;
    for(auto&v:voices_) {
        if(v.active&&v.note==note&&v.layer==layer&&!v.releasing&&
           (!oldest||v.age<oldest->age)) oldest=&v;
    }
    if(oldest) {
        if(sustain){oldest->sustained=true;oldest->releasing=false;}
        else{oldest->sustained=false;oldest->releasing=true;}
    }
}
void VoiceManager::releaseSustainedNotes() {
    std::lock_guard<std::mutex> lock(mutex_);
    for(auto&v:voices_)if(v.active&&v.sustained){v.sustained=false;v.releasing=true;}
}
void VoiceManager::allNotesOff() {
    std::lock_guard<std::mutex> lock(mutex_);
    for(auto&v:voices_){v.active=false;v.env=0.0f;v.sustained=false;v.releasing=false;v.note=-1;}
}
void VoiceManager::allNotesOffForLayer(int layer) {
    if(layer<0||layer>=8)return;
    std::lock_guard<std::mutex> lock(mutex_);
    for(auto&v:voices_)if(v.active&&v.layer==layer){v.active=false;v.env=0.0f;v.sustained=false;v.releasing=false;v.note=-1;}
}
int VoiceManager::activeVoiceCount() {
    std::lock_guard<std::mutex> lock(mutex_);
    int n=0;for(const auto&v:voices_)if(v.active)++n;return n;
}
} // namespace tmt::voices

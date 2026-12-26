#include "VoiceManager.h"

namespace tmt::voices {

int VoiceManager::pickSlot(int midiNote, int layer) {
    for (int i = 0; i < kMaxVoices; ++i) {
        if (voices_[i].active && voices_[i].note == midiNote && voices_[i].layer == layer) {
            return i;
        }
    }
    for (int i = 0; i < kMaxVoices; ++i) {
        if (!voices_[i].active) {
            return i;
        }
    }
    int oldestIdx = 0;
    uint64_t oldestAge = voices_[0].age;
    for (int i = 1; i < kMaxVoices; ++i) {
        if (voices_[i].age < oldestAge) {
            oldestAge = voices_[i].age;
            oldestIdx = i;
        }
    }
    return oldestIdx;
}

void VoiceManager::noteOn(int midiNote, float velocity, int layer, int soundingNote) {
    if (midiNote < 0 || midiNote > 127) return;
    float vel = velocity < 0.0f ? 0.0f : (velocity > 1.0f ? 1.0f : velocity);
    if (vel <= 0.001f) {
        noteOff(midiNote, false, layer);
        return;
    }

    std::lock_guard<std::mutex> lock(mutex_);
    int slot = pickSlot(midiNote, layer);
    SynthVoice& v = voices_[slot];
    v.active = true;
    v.note = midiNote;
    v.soundingNote = (soundingNote >= 0 && soundingNote <= 127) ? soundingNote : midiNote;
    v.layer = layer;
    v.velocity = vel;
    v.phase = 0.0;
    v.env = 0.01f;
    v.sustained = false;
    v.releasing = false;
    v.age = ++counter_;
}

void VoiceManager::noteOff(int midiNote, bool sustainDown, int layer) {
    std::lock_guard<std::mutex> lock(mutex_);
    for (auto& v : voices_) {
        if (v.active && v.note == midiNote && (layer < 0 || v.layer == layer)) {
            if (sustainDown) {
                v.sustained = true;
                v.releasing = false;
            } else {
                v.sustained = false;
                v.releasing = true;
            }
        }
    }
}

void VoiceManager::releaseSustainedNotes(int layer) {
    std::lock_guard<std::mutex> lock(mutex_);
    for (auto& v : voices_) {
        if (v.active && v.sustained && (layer < 0 || v.layer == layer)) {
            v.sustained = false;
            v.releasing = true;
        }
    }
}

void VoiceManager::allNotesOff() {
    std::lock_guard<std::mutex> lock(mutex_);
    for (auto& v : voices_) {
        v.active = false;
        v.env = 0.0f;
        v.sustained = false;
        v.releasing = false;
        v.note = -1;
    }
}

int VoiceManager::activeVoiceCount() {
    std::lock_guard<std::mutex> lock(mutex_);
    int count = 0;
    for (const auto& v : voices_) {
        if (v.active) ++count;
    }
    return count;
}

} // namespace tmt::voices

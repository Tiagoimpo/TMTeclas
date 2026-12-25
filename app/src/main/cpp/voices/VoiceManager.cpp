#include "VoiceManager.h"

namespace tmt::voices {

int VoiceManager::pickSlot(int midiNote, int layer) {
    // Reaproveita a voz da mesma nota/canal quando já estiver ativa.
    for (int i = 0; i < kMaxVoices; ++i) {
        if (voices_[i].active && voices_[i].note == midiNote && voices_[i].layer == layer) {
            return i;
        }
    }

    constexpr int kMaxVoicesPerLayer = 16;
    int layerVoiceCount = 0;
    int layerVictim = -1;
    int firstFree = -1;

    // Varre todas as vozes para contar o slot mesmo quando há vagas globais.
    for (int i = 0; i < kMaxVoices; ++i) {
        if (!voices_[i].active) {
            if (firstFree < 0) firstFree = i;
            continue;
        }
        if (voices_[i].layer != layer) continue;
        ++layerVoiceCount;

        if (layerVictim < 0) {
            layerVictim = i;
            continue;
        }

        const SynthVoice& candidate = voices_[i];
        const SynthVoice& current = voices_[layerVictim];
        // Prioridade: release/sustain primeiro, depois envelope mais baixo,
        // e por último a voz mais antiga.
        const int candidatePriority = (candidate.releasing || candidate.sustained) ? 0 : 1;
        const int currentPriority = (current.releasing || current.sustained) ? 0 : 1;
        if (candidatePriority < currentPriority ||
            (candidatePriority == currentPriority &&
             (candidate.env < current.env ||
              (candidate.env == current.env && candidate.age < current.age)))) {
            layerVictim = i;
        }
    }

    // Ao atingir o teto do slot, rouba uma voz daquele mesmo slot.
    if (layerVoiceCount >= kMaxVoicesPerLayer && layerVictim >= 0) {
        return layerVictim;
    }
    if (firstFree >= 0) return firstFree;

    // Atingido o limite global, aplica a mesma política de prioridade
    // entre todas as vozes para preservar a nota recém-solicitada.
    int victim = 0;
    for (int i = 1; i < kMaxVoices; ++i) {
        const SynthVoice& candidate = voices_[i];
        const SynthVoice& current = voices_[victim];
        const int candidatePriority = (candidate.releasing || candidate.sustained) ? 0 : 1;
        const int currentPriority = (current.releasing || current.sustained) ? 0 : 1;
        if (candidatePriority < currentPriority ||
            (candidatePriority == currentPriority &&
             (candidate.env < current.env ||
              (candidate.env == current.env && candidate.age < current.age)))) {
            victim = i;
        }
    }
    return victim;
}

void VoiceManager::noteOn(int midiNote, float velocity, int layer) {
    if (midiNote < 0 || midiNote > 127) return;
    float vel = velocity < 0.0f ? 0.0f : (velocity > 1.0f ? 1.0f : velocity);
    if (vel <= 0.001f) {
        noteOff(midiNote, layer, false);
        return;
    }

    std::lock_guard<std::mutex> lock(mutex_);
    int slot = pickSlot(midiNote, layer);
    SynthVoice& v = voices_[slot];
    v.active = true;
    v.note = midiNote;
    v.layer = layer;
    v.velocity = vel;
    v.phase = 0.0;
    v.env = 0.01f;
    v.sustained = false;
    v.releasing = false;
    v.age = ++counter_;
}

void VoiceManager::noteOff(int midiNote, int layer, bool sustainDown) {
    std::lock_guard<std::mutex> lock(mutex_);
    for (auto& v : voices_) {
        if (v.active && v.note == midiNote && v.layer == layer) {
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

void VoiceManager::releaseSustainedNotes() {
    std::lock_guard<std::mutex> lock(mutex_);
    for (auto& v : voices_) {
        if (v.active && v.sustained) {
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
    publishedActiveVoiceCount_.store(0, std::memory_order_relaxed);
}

void VoiceManager::noteOnRealtime(int midiNote, float velocity, int layer) {
    if (midiNote < 0 || midiNote > 127) return;
    const float vel = velocity < 0.0f ? 0.0f : (velocity > 1.0f ? 1.0f : velocity);
    if (vel <= 0.001f) {
        noteOffRealtime(midiNote, layer, false);
        return;
    }
    const int slot = pickSlot(midiNote, layer);
    SynthVoice& v = voices_[slot];
    v.active = true;
    v.note = midiNote;
    v.layer = layer;
    v.velocity = vel;
    v.phase = 0.0;
    v.env = 0.01f;
    v.sustained = false;
    v.releasing = false;
    v.age = ++counter_;
}

void VoiceManager::noteOffRealtime(int midiNote, int layer, bool sustainDown) {
    for (auto& v : voices_) {
        if (v.active && v.note == midiNote && v.layer == layer) {
            v.sustained = sustainDown;
            v.releasing = !sustainDown;
        }
    }
}

void VoiceManager::releaseSustainedNotesRealtime() {
    for (auto& v : voices_) {
        if (v.active && v.sustained) {
            v.sustained = false;
            v.releasing = true;
        }
    }
}

void VoiceManager::allNotesOffRealtime() {
    for (auto& v : voices_) {
        v.active = false;
        v.env = 0.0f;
        v.sustained = false;
        v.releasing = false;
        v.note = -1;
    }
    publishedActiveVoiceCount_.store(0, std::memory_order_relaxed);
}

void VoiceManager::publishActiveVoiceCount() {
    int count = 0;
    for (const auto& v : voices_) if (v.active) ++count;
    publishedActiveVoiceCount_.store(count, std::memory_order_relaxed);
}

int VoiceManager::activeVoiceCount() {
    return publishedActiveVoiceCount_.load(std::memory_order_relaxed);
}

} // namespace tmt::voices

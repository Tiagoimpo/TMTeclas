#include "VoiceManager.h"
#include <algorithm>

namespace tmt::voices {

int VoiceManager::pickSlot(int midiNote, int layer) noexcept {
    const int limit = voiceLimit();
    // Cada Note On, inclusive da mesma altura/camada, recebe uma voz própria.
    // Reutilizar a voz da nota anterior encurta acordes repetidos e perde sobreposição.
    for (int i = 0; i < limit; ++i) {
        if (!voices_[i].active) return i;
    }

    // Voice stealing: prioriza uma voz já em release; caso contrário, a mais antiga.
    int selected = 0;
    uint64_t oldest = UINT64_MAX;
    for (int i = 0; i < limit; ++i) {
        const auto& voice = voices_[i];
        const uint64_t score = voice.releasing ? voice.age : voice.age + (uint64_t{1} << 63);
        if (score < oldest) {
            oldest = score;
            selected = i;
        }
    }
    return selected;
}

void VoiceManager::noteOn(int midiNote, float velocity, int layer, int soundingNote) noexcept {
    if (midiNote < 0 || midiNote > 127) return;
    const float vel = std::clamp(velocity, 0.0f, 1.0f);
    if (vel <= 0.001f) {
        noteOff(midiNote, false, layer);
        return;
    }

    const int slot = pickSlot(midiNote, layer);
    SynthVoice& voice = voices_[slot];
    if (!voice.active) activeCount_.fetch_add(1, std::memory_order_relaxed);
    voice.active = true;
    voice.note = midiNote;
    voice.soundingNote = (soundingNote >= 0 && soundingNote <= 127) ? soundingNote : midiNote;
    voice.layer = layer;
    voice.velocity = vel;
    voice.phase = 0.0;
    voice.env = 0.01f;
    voice.sustained = false;
    voice.releasing = false;
    voice.age = ++counter_;
}

void VoiceManager::noteOff(int midiNote, bool sustainDown, int layer) noexcept {
    // Um Note Off libera somente a instância mais antiga ainda pressionada.
    // Isso mantém corretas duas ou mais execuções simultâneas da mesma tecla.
    SynthVoice* oldest = nullptr;
    for (auto& voice : voices_) {
        if (!voice.active || voice.note != midiNote || voice.sustained || voice.releasing ||
            (layer >= 0 && voice.layer != layer)) continue;
        if (!oldest || voice.age < oldest->age) oldest = &voice;
    }
    if (!oldest) return;
    if (sustainDown) {
        oldest->sustained = true;
        oldest->releasing = false;
    } else {
        oldest->sustained = false;
        oldest->releasing = true;
    }
}

void VoiceManager::releaseSustainedNotes(int layer) noexcept {
    for (auto& voice : voices_) {
        if (voice.active && voice.sustained && (layer < 0 || voice.layer == layer)) {
            voice.sustained = false;
            voice.releasing = true;
        }
    }
}

void VoiceManager::deactivate(SynthVoice& voice) noexcept {
    if (!voice.active) return;
    voice.active = false;
    voice.env = 0.0f;
    voice.sustained = false;
    voice.releasing = false;
    voice.note = -1;
    activeCount_.fetch_sub(1, std::memory_order_relaxed);
}

void VoiceManager::allNotesOff() noexcept {
    for (auto& voice : voices_) {
        voice.active = false;
        voice.env = 0.0f;
        voice.sustained = false;
        voice.releasing = false;
        voice.note = -1;
    }
    activeCount_.store(0, std::memory_order_relaxed);
}

int VoiceManager::activeVoiceCount() const noexcept {
    return activeCount_.load(std::memory_order_relaxed);
}

} // namespace tmt::voices

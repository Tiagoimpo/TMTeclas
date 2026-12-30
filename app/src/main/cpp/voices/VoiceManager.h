#pragma once

#include <atomic>
#include <cstdint>

namespace tmt::voices {

// Pool ampliado para suportar arranjos/camadas sem teto artificial baixo.
constexpr int kMaxVoices = 512;

struct SynthVoice {
    bool active = false;
    int note = -1;
    int soundingNote = -1;
    int layer = 0;
    float velocity = 0.0f;
    double phase = 0.0;
    float env = 0.0f;
    bool sustained = false;
    bool releasing = false;
    uint64_t age = 0;
};

class VoiceManager {
public:
    // Todas as mutações e iterações pertencem exclusivamente ao thread de áudio.
    void noteOn(int midiNote, float velocity, int layer = 0, int soundingNote = -1) noexcept;
    void noteOff(int midiNote, bool sustainDown, int layer = -1) noexcept;
    void releaseSustainedNotes(int layer = -1) noexcept;
    void allNotesOff() noexcept;
    void deactivate(SynthVoice& voice) noexcept;
    int activeVoiceCount() const noexcept;
    void setVoiceLimit(int limit) noexcept { voiceLimit_.store(limit < 1 ? 1 : (limit > kMaxVoices ? kMaxVoices : limit), std::memory_order_release); }
    int voiceLimit() const noexcept { return voiceLimit_.load(std::memory_order_acquire); }

    template <typename Fn>
    void forEachActiveVoice(Fn&& fn) noexcept {
        for (auto& voice : voices_) {
            if (voice.active) fn(voice);
        }
    }

private:
    int pickSlot(int midiNote, int layer) noexcept;

    SynthVoice voices_[kMaxVoices]{};
    uint64_t counter_ = 0;
    std::atomic<int> activeCount_{0};
    std::atomic<int> voiceLimit_{kMaxVoices};
};

} // namespace tmt::voices

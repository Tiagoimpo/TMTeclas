#pragma once
#include <cstdint>
#include <mutex>

namespace tmt::voices {
constexpr int kMaxVoices = 128;
struct SynthVoice {
    bool active = false;
    int note = -1;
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
    void noteOn(int midiNote, float velocity, int layer = 0);
    void noteOff(int midiNote, bool sustainDown);
    void noteOffForLayer(int midiNote, int layer, bool sustainDown);
    void releaseSustainedNotes();
    void allNotesOff();
    void allNotesOffForLayer(int layer);
    int activeVoiceCount();
    template <typename Fn>
    void forEachActiveVoice(Fn&& fn) {
        std::lock_guard<std::mutex> lock(mutex_);
        for (auto& voice : voices_) if (voice.active) fn(voice);
    }
    template <typename Fn>
    bool tryForEachActiveVoice(Fn&& fn) {
        std::unique_lock<std::mutex> lock(mutex_, std::try_to_lock);
        if (!lock.owns_lock()) return false;
        for (auto& voice : voices_) if (voice.active) fn(voice);
        return true;
    }
private:
    int pickSlot(int midiNote, int layer);
    std::mutex mutex_;
    SynthVoice voices_[kMaxVoices];
    uint64_t counter_ = 0;
};
} // namespace tmt::voices

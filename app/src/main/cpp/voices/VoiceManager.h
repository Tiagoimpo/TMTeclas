#pragma once

#include <cstdint>
#include <atomic>
#include <mutex>

namespace tmt::voices {

constexpr int kMaxVoices = 64;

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
    void noteOff(int midiNote, int layer, bool sustainDown);
    void releaseSustainedNotes();
    void allNotesOff();
    int activeVoiceCount();

    // Audio-thread-only operations: caller guarantees exclusive voice ownership.
    void noteOnRealtime(int midiNote, float velocity, int layer = 0);
    void noteOffRealtime(int midiNote, int layer, bool sustainDown);
    void releaseSustainedNotesRealtime();
    void allNotesOffRealtime();
    void publishActiveVoiceCount();

    template <typename Fn>
    void forEachActiveVoice(Fn&& fn) {
        std::lock_guard<std::mutex> lock(mutex_);
        for (auto& v : voices_) {
            if (v.active) fn(v);
        }
    }

    template <typename Fn>
    void forEachActiveVoiceRealtime(Fn&& fn) {
        for (auto& v : voices_) {
            if (v.active) fn(v);
        }
    }

private:
    int pickSlot(int midiNote, int layer);

    std::mutex mutex_;
    SynthVoice voices_[kMaxVoices];
    uint64_t counter_ = 0;
    std::atomic<int> publishedActiveVoiceCount_{0};
};

} // namespace tmt::voices

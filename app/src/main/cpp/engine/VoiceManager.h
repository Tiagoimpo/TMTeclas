#pragma once

#include <array>
#include <atomic>

namespace tm::engine {

struct ActiveVoiceSlot {
    bool active = false;
    int layerIndex = -1;
    int note = -1;
    float velocity = 0.0f;
    unsigned long long age = 0;
};

class VoiceManager {
public:
    static constexpr int kMaxSlots = 128;

    explicit VoiceManager(int maxPolyphony = 64);

    void setMaxPolyphony(int maxVoices);
    int maxPolyphony() const;

    int allocateVoice(int layerIndex, int note, float velocity, bool* outStolen = nullptr);
    void releaseNote(int note);
    void releaseLayer(int layerIndex);
    void allNotesOff();
    void stepAge();
    int activeCount() const;

private:
    std::array<ActiveVoiceSlot, kMaxSlots> slots_{};
    int maxPolyphony_ = 64;
    unsigned long long ageCounter_ = 0;
    std::atomic<int> activeVoices_{0};

    void recalculateActiveCount();
};

} // namespace tm::engine

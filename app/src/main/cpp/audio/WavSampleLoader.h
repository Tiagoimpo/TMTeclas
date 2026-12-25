#pragma once
#include <array>
#include <atomic>
#include <cstdint>
#include <mutex>
#include <string>
#include <vector>

namespace tmt::audio {
class WavSampleLoader {
public:
    bool load(const std::string& path);
    void unload();
    bool isLoaded() const;
    void noteOn(int note, float velocity, float outputSampleRate);
    void noteOff(int note);
    void setSustain(bool down);
    void allNotesOff();
    void setTranspose(float semitones);
    void setModulationWheel(int value);
    void setMonophonicGlide(bool enabled, float glideTimeMs);
    void renderSamples(float* stereoBuffer, int frames, float outputSampleRate);
private:
    struct Voice {
        bool active=false, attacking=false, releasing=false, sustained=false;
        int note=-1;
        double position=0.0, baseIncrement=1.0, targetIncrement=1.0;
        int glideRemainingFrames=0;
        float gain=0.0f, envelope=0.0f;
        double vibratoPhase=0.0;
        float currentModulationDepth=0.0f;
        uint64_t age=0;
    };
    static constexpr int kVoiceCount=32;
    mutable std::mutex mutex_;
    std::atomic<bool> loaded_{false};
    std::atomic<float> transpose_{0.0f};
    std::atomic<float> modulationDepth_{0.0f};
    std::atomic<bool> monophonicGlide_{false};
    std::atomic<float> glideTimeMs_{250.0f};
    std::vector<float> stereoSamples_;
    std::array<Voice,kVoiceCount> voices_{};
    int sourceSampleRate_=48000;
    bool sustainDown_=false;
    uint64_t ageCounter_=0;
};
} // namespace tmt::audio

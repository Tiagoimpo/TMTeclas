#pragma once

#include <atomic>
#include <cstdint>

namespace tmt::core {

constexpr int kMaxLayers = 8;

struct LayerConfig {
    bool enabled = true;
    float gain = 1.0f;
    float pan = 0.0f;
    float bassDb = 0.0f;
    float midDb = 0.0f;
    float trebleDb = 0.0f;
    float reverbSend = 0.25f;
    int bank = 0;
    int preset = 0;
};

class EngineCore {
public:
    void setSampleRate(int sampleRate);
    int getSampleRate() const;

    void setMasterVolume(float volume);
    float getMasterVolume() const;

    void setPitchBend(float semitones);
    float getPitchBend() const;

    void setSustain(bool down);
    bool isSustainDown() const;

    void setReverbMix(float mix);
    float getReverbMix() const;

    void setLayerConfig(int layerIndex, const LayerConfig& cfg);
    LayerConfig getLayerConfig(int layerIndex) const;

private:
    std::atomic<int> sampleRate_{48000};
    std::atomic<float> masterVolume_{0.85f};
    std::atomic<float> pitchBendSemitones_{0.0f};
    std::atomic<bool> sustainDown_{false};
    std::atomic<float> reverbMix_{0.25f};
    LayerConfig layers_[kMaxLayers];
};

} // namespace tmt::core

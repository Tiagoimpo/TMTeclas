#pragma once

#include <atomic>
#include <cstdint>

namespace tmt::core {

// Canais existentes preservados: SOM 01–08 (0–7), Segundo Teclado (8), pré-escuta (9).
// Canais internos exclusivos do Arranger Gospel: baixo (10), bateria (11), PAD (12).
constexpr int kBassArrangerLayer = 10;
constexpr int kDrumsArrangerLayer = 11;
constexpr int kPadArrangerLayer = 12;
constexpr int kGuitarArpArrangerLayer = 13;
constexpr int kKeysArrangerLayer = 14;
constexpr int kPercussionArrangerLayer = 15;
constexpr int kMaxLayers = 16;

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
    int transpose = 0;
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
    struct AtomicLayerConfig {
        std::atomic<bool> enabled{true};
        std::atomic<float> gain{1.0f};
        std::atomic<float> pan{0.0f};
        std::atomic<float> bassDb{0.0f};
        std::atomic<float> midDb{0.0f};
        std::atomic<float> trebleDb{0.0f};
        std::atomic<float> reverbSend{0.25f};
        std::atomic<int> bank{0};
        std::atomic<int> preset{0};
        std::atomic<int> transpose{0};
    };

    std::atomic<int> sampleRate_{48000};
    std::atomic<float> masterVolume_{0.85f};
    std::atomic<float> pitchBendSemitones_{0.0f};
    std::atomic<bool> sustainDown_{false};
    std::atomic<float> reverbMix_{0.25f};
    AtomicLayerConfig layers_[kMaxLayers];
};

} // namespace tmt::core

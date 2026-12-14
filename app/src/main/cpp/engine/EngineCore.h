#pragma once

#include <atomic>
#include <array>
#include "engine/VoiceManager.h"
#include "dsp/AudioDsp.h"
#include "dsp/EqAndReverb.h"
#include "soundfont/SoundFontRegistry.h"

namespace tm::engine {

class EngineCore {
public:
    static constexpr int kMaxLayers = 12;

    EngineCore();

    void setMasterVolume(float vol);
    float masterVolume() const;
    void setMuted(bool muted);
    bool isMuted() const;
    void setSustain(bool sustain);
    bool isSustain() const;
    void setPitchBend(float bend);
    float pitchBend() const;

    void setLayerParams(int layerIndex, const tm::dsp::LayerParams& params);
    tm::dsp::LayerParams layerParams(int layerIndex) const;
    void setLayerSoundFontPath(int layerIndex, const std::string& path);

    void noteOn(int layerIndex, int note, float velocity);
    void noteOff(int note);
    void allNotesOff();

    // Processa um bloco estéreo intercalado (L, R, L, R...) com limitador suave e pico
    void processStereoBlock(float* interleavedStereo, int numFrames, int sampleRate);

    int activeVoiceCount() const;
    float layerPeak(int layerIndex) const;

private:
    VoiceManager voiceManager_;
    tm::sf::SoundFontRegistry sfRegistry_;
    std::array<tm::dsp::LayerParams, kMaxLayers> layerParams_{};
    std::array<tm::dsp::EqAndReverb, kMaxLayers> layerEqReverb_{};
    std::array<std::atomic<float>, kMaxLayers> layerPeaks_{};

    std::atomic<float> masterVol_{0.85f};
    std::atomic<bool> muted_{false};
    std::atomic<bool> sustain_{false};
    std::atomic<float> pitchBend_{0.0f};
};

} // namespace tm::engine

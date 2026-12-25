#pragma once

#include "../core/EngineCore.h"
#include "../dsp/AudioDsp.h"
#include "../soundfont/SoundFontLoader.h"
#include "../soundfont/SoundFontRegistry.h"
#include "../voices/VoiceManager.h"

#include <oboe/Oboe.h>
#include <atomic>
#include <array>
#include <cmath>
#include <mutex>
#include <string>
#include <vector>

namespace tmt::audio {

class OboeAudioStream : public oboe::AudioStreamDataCallback {
public:
    OboeAudioStream();
    bool start();
    void stop();
    bool isRunning() const;

    void setMasterVolume(float volume);
    void setLayerEnabled(int slot, bool enabled);
    void setLayerVolume(int slot, float volume);
    void setLayerPan(int slot, float pan);
    void setLayerTranspose(int slot, int semitones);
    float getMasterVolume() const;

    void setPitchBend(float semitones);
    void setSustain(bool down);
    void setReverbMix(float mix);
    void setEq(float bassDb, float midDb, float trebleDb);

    void noteOn(int midiNote, float velocity, int layer = 0);
    void noteOff(int midiNote, int layer = 0);
    int getActiveVoiceCount();

    bool loadSoundFontSlot(int slotIndex, const std::string& path);
    void setPreset(int slotIndex, int bank, int preset);
    bool isSoundFontLoaded() const;

    oboe::DataCallbackResult onAudioReady(
        oboe::AudioStream* audioStream,
        void* audioData,
        int32_t numFrames
    ) override;

private:
    std::mutex streamMutex_;
    std::shared_ptr<oboe::AudioStream> stream_;
    std::atomic<bool> running_{false};

    tmt::core::EngineCore core_;
    tmt::voices::VoiceManager voices_;
    tmt::dsp::Eq3Band eq_;
    tmt::dsp::StereoReverb reverb_;
    tmt::sf::SoundFontRegistry registry_;
    std::array<tmt::sf::SoundFontLoader, tmt::core::kMaxLayers> sfLoaders_;

    std::atomic<float> eqBass_{0.0f};
    std::atomic<float> eqMid_{0.0f};
    std::atomic<float> eqTreble_{0.0f};

    std::array<std::vector<float>, tmt::core::kMaxLayers> sfScratch_;
    std::array<std::atomic<bool>, tmt::core::kMaxLayers> layerEnabled_{};
    std::array<std::atomic<float>, tmt::core::kMaxLayers> layerVolume_{};
    std::array<std::atomic<float>, tmt::core::kMaxLayers> layerPan_{};
    std::array<std::atomic<int>, tmt::core::kMaxLayers> layerTranspose_{};
    std::array<std::array<std::atomic<int>, 128>, tmt::core::kMaxLayers> transposedNotes_{};
    std::vector<float> synthScratch_;
};

} // namespace tmt::audio

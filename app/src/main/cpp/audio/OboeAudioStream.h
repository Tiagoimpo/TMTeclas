#pragma once

#include "../core/EngineCore.h"
#include "../dsp/AudioDsp.h"
#include "../soundfont/SoundFontLoader.h"
#include "../soundfont/SoundFontRegistry.h"
#include "../voices/VoiceManager.h"

#include <oboe/Oboe.h>
#include <atomic>
#include <cmath>
#include <mutex>
#include <string>
#include <vector>

namespace tm::audio {

class OboeAudioStream : public oboe::AudioStreamDataCallback {
public:
    bool start();
    void stop();
    bool isRunning() const;

    void setMasterVolume(float volume);
    float getMasterVolume() const;

    void setPitchBend(float semitones);
    void setSustain(bool down);
    void setReverbMix(float mix);
    void setEq(float bassDb, float midDb, float trebleDb);

    void noteOn(int midiNote, float velocity, int layer = 0);
    void noteOff(int midiNote);
    int getActiveVoiceCount();

    bool loadSoundFontSlot(int slotIndex, const std::string& path);
    void setPreset(int bank, int preset);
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
    tm::voices::VoiceManager voices_;
    tm::dsp::Eq3Band eq_;
    tm::dsp::StereoReverb reverb_;
    tm::sf::SoundFontRegistry registry_;
    tm::sf::SoundFontLoader sfLoader_;

    std::atomic<float> eqBass_{0.0f};
    std::atomic<float> eqMid_{0.0f};
    std::atomic<float> eqTreble_{0.0f};

    std::vector<float> sfScratch_;
};

} // namespace tm::audio

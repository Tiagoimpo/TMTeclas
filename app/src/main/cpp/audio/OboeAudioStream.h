#pragma once

#include "../core/EngineCore.h"
#include "../dsp/AudioDsp.h"
#include "../soundfont/SoundFontLoader.h"
#include "../soundfont/SoundFontRegistry.h"
#include "../voices/VoiceManager.h"
#include "LockFreeMidiQueue.h"

#include <oboe/Oboe.h>
#include <atomic>
#include <cstdint>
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
    void allNotesOff();
    int getActiveVoiceCount();

    bool loadSoundFontSlot(int slotIndex, const std::string& path);
    bool isLayerSoundLoaded(int slotIndex) const;
    void setPreset(int slotIndex, int bank, int preset);
    bool isSoundFontLoaded() const;

    // Canal dedicado do Segundo Teclado: não compartilha índices nem estado dos 8 módulos.
    bool loadIndependentSoundFont(const std::string& path);
    bool isIndependentSoundFontLoaded() const;
    void setIndependentPreset(int bank, int preset);
    void setIndependentVolume(float volume);
    void setIndependentTranspose(int semitones);
    void independentNoteOn(int midiNote, float velocity);
    void independentNoteOff(int midiNote);
    void independentAllNotesOff();

    oboe::DataCallbackResult onAudioReady(
        oboe::AudioStream* audioStream,
        void* audioData,
        int32_t numFrames
    ) override;

private:
    enum class MidiEventType : uint8_t { NoteOn, NoteOff, ReleaseSustain, AllNotesOff };
    struct MidiEvent {
        MidiEventType type = MidiEventType::NoteOn;
        int note = 0;
        int layer = 0;
        float velocity = 0.0f;
        bool sustainDown = false;
    };

    bool enqueueMidiEvent(const MidiEvent& event);

    std::mutex streamMutex_;
    std::shared_ptr<oboe::AudioStream> stream_;
    std::atomic<bool> running_{false};

    tmt::core::EngineCore core_;
    tmt::voices::VoiceManager voices_;
    LockFreeMidiQueue<MidiEvent, 1024> midiQueue_;
    std::atomic<bool> midiQueueOverflow_{false};
    tmt::dsp::Eq3Band eq_;
    tmt::dsp::StereoReverb reverb_;
    tmt::sf::SoundFontRegistry registry_;
    std::array<tmt::sf::SoundFontLoader, tmt::core::kMaxLayers> sfLoaders_;
    tmt::sf::SoundFontLoader independentLoader_;
    std::vector<float> independentScratch_;
    std::atomic<float> independentVolume_{0.85f};
    std::atomic<int> independentTranspose_{0};
    std::array<std::atomic<int>, 128> independentTransposedNotes_{};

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

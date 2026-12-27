#pragma once

#include "../core/EngineCore.h"
#include "../dsp/AudioDsp.h"
#include "../soundfont/SoundFontLoader.h"
#include "../soundfont/SoundFontRegistry.h"
#include "../voices/VoiceManager.h"
#include "WavSampleLoader.h"
#include <oboe/Oboe.h>
#include <array>
#include <cstdint>
#include <cstddef>
#include <atomic>
#include <memory>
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
    float getMasterVolume() const;
    void setPitchBend(float semitones);
    void setSustain(bool down);
    void setLayerSustain(int slot, bool down);
    void setLayerPitchBend(int slot, float semitones);
    void setLayerControlChange(int slot, int controller, int value);
    void allNotesOffLayer(int slot);
    void setMidiControlChange(int controller, int value);
    void setReverbMix(float mix);
    void setEq(float bassDb, float midDb, float trebleDb);
    void setLayerEnabled(int slot, bool enabled);
    void setLayerVolume(int slot, float volume);
    void setLayerPan(int slot, float pan);
    void setLayerTranspose(int slot, float semitones);
    void setLayerGlide(int slot, bool enabled, float glideTimeMs);
    void setLayerPreset(int slot, int bank, int preset);
    void setLayerPresetIndex(int slot, int presetIndex);
    void noteOn(int midiNote, float velocity, int layer = 0);
    void noteOff(int layer, int midiNote);
    void allNotesOff();
    int getActiveVoiceCount();
    bool loadSoundFontSlot(int slotIndex, const std::string& path);
    bool isSoundFontLoaded(int slotIndex) const;

    oboe::DataCallbackResult onAudioReady(oboe::AudioStream*, void*, int32_t) override;

private:
    static constexpr int kMaxCallbackFrames = 8192;
    static constexpr std::size_t kCommandQueueCapacity = 1024;
    enum class CommandType : std::uint8_t { NoteOn, NoteOff, Sustain, PitchBend, ControlChange, AllNotesOff, LayerEnabled, LayerTranspose, LayerGlide, LayerPreset, LayerSustain, LayerPitchBend, LayerControlChange, LayerAllNotesOff, LayerPresetIndex };
    struct AudioCommand { CommandType type = CommandType::AllNotesOff; int a = 0; int b = 0; float value = 0.0f; };
    struct CommandCell { std::atomic<std::size_t> sequence{0}; AudioCommand command{}; };
    bool enqueueCommand(const AudioCommand& command);
    bool dequeueCommand(AudioCommand& command);
    void processQueuedCommands();
    std::array<CommandCell, kCommandQueueCapacity> commandQueue_{};
    std::atomic<size_t> enqueuePosition_{0};
    std::atomic<size_t> dequeuePosition_{0};
    std::atomic<bool> commandOverflow_{false};
    std::mutex streamMutex_;
    std::mutex loaderMutex_;
    std::atomic<bool> loaderMaintenance_{false};
    std::atomic<int> activeAudioCallbacks_{0};
    std::shared_ptr<oboe::AudioStream> stream_;
    std::atomic<bool> running_{false};
    tmt::core::EngineCore core_;
    tmt::voices::VoiceManager voices_;
    tmt::dsp::Eq3Band eq_;
    tmt::dsp::StereoReverb reverb_;
    tmt::dsp::StereoChorus chorus_;
    tmt::sf::SoundFontRegistry registry_;
    std::array<tmt::sf::SoundFontLoader, tmt::core::kMaxLayers> soundFonts_;
    std::array<WavSampleLoader, tmt::core::kMaxLayers> wavSamples_;
    // Global wheel and per-PART wheel are independent MIDI controls.
    float globalPitchBend_ = 0.0f;
    std::array<float, tmt::core::kMaxLayers> layerPitchBend_{};
    std::atomic<float> eqBass_{0.0f}, eqMid_{0.0f}, eqTreble_{0.0f};
    std::atomic<float> chorusMix_{0.0f};
    std::array<std::vector<float>, tmt::core::kMaxLayers> layerScratch_;
};
} // namespace tmt::audio

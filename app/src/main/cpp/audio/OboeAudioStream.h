#pragma once

#include "../core/EngineCore.h"
#include "../dsp/AudioDsp.h"
#include "../soundfont/SoundFontLoader.h"
#include "../soundfont/SoundFontRegistry.h"
#include "../voices/VoiceManager.h"

#include <oboe/Oboe.h>
#include <array>
#include <atomic>
#include <cmath>
#include <cstdint>
#include <type_traits>
#include <mutex>
#include <string>
#include <vector>

namespace tmt::audio {

class OboeAudioStream : public oboe::AudioStreamDataCallback {
public:
    // Inicializa explicitamente os atomics por layer também em toolchains C++17,
    // nas quais o construtor padrão de std::atomic não garante valor inicial.
    OboeAudioStream() {
        for (auto& value : layerPitchBend_) value.store(0.0f, std::memory_order_relaxed);
        for (auto& value : layerSustainDown_) value.store(false, std::memory_order_relaxed);
        // Os três canais do Arranger começam isolados e silenciados até serem ativados.
        for (int layer = tmt::core::kBassArrangerLayer; layer < tmt::core::kMaxLayers; ++layer) {
            tmt::core::LayerConfig config;
            config.enabled = false;
            config.gain = 0.8f;
            core_.setLayerConfig(layer, config);
        }
    }

    bool start();
    void stop();
    // Reabre o stream na saída solicitada sem descarregar os SoundFonts.
    bool setOutputDevice(int32_t deviceId);
    bool isRunning() const;
    int getActualSampleRate() const;
    int getActualBufferSizeInFrames() const;
    int getActualSharingMode() const;
    void setBufferBursts(int bursts);
    int getBufferBursts() const noexcept { return requestedBufferBursts_.load(std::memory_order_acquire); }
    void setMaxVoices(int voices) noexcept { voices_.setVoiceLimit(voices); }
    int getMaxVoices() const noexcept { return voices_.voiceLimit(); }
    uint64_t getCommandOverflowCount() const noexcept { return commandOverflowCount_.load(std::memory_order_acquire); }
    uint64_t getOversizedCallbackCount() const noexcept { return oversizedCallbackCount_.load(std::memory_order_acquire); }

    void setMasterVolume(float volume);
    float getMasterVolume() const;

    void setPitchBend(float semitones);
    void setSustain(bool down);
    void setLayerPitchBend(int layer, float semitones);
    void setLayerSustain(int layer, bool down);
    // RELEASE exclusivo do Segundo Teclado (layer 8 / canal interno 09).
    void setSecondKeyboardRelease(float seconds);
    void setReverbMix(float mix);
    void setEq(float bassDb, float midDb, float trebleDb);

    void noteOn(int midiNote, float velocity, int layer = 0);
    void noteOff(int midiNote, int layer = -1);
    void setLayerEnabled(int layer, bool enabled);
    void setLayerVolume(int layer, float volume);
    void setLayerPan(int layer, float pan);
    void setLayerFxSend(int layer, float send);
    void setLayerTranspose(int layer, int semitones);
    int getActiveVoiceCount();

    bool loadSoundFontSlot(int slotIndex, const std::string& path);
    tmt::sf::SoundFontLoadDiagnostics soundFontLoadDiagnostics(int slotIndex) const;
    int layerSoundFontActiveVoiceCount(int slotIndex) const noexcept;
    int layerSoundFontMaxVoiceCount(int slotIndex) const noexcept;
    uint64_t layerSoundFontVoiceStealCount(int slotIndex) const noexcept;
    uint64_t layerSoundFontVoiceDropCount(int slotIndex) const noexcept;
    int mainPartsSoundFontActiveVoiceCount() const noexcept;
    bool setPreset(int bank, int preset, int layer = 0);
    tmt::sf::SoundFontPresetDiagnostics layerPresetDiagnostics(int slotIndex) const noexcept;
    bool isSoundFontLoaded() const;
    bool isSoundFontLoaded(int slotIndex) const;

    oboe::DataCallbackResult onAudioReady(
        oboe::AudioStream* audioStream,
        void* audioData,
        int32_t numFrames
    ) override;

private:
    enum class CommandType : uint8_t { NoteOn, NoteOff, Sustain, PitchBend, Preset, ReleaseTime, Panic };
    struct AudioCommand {
        CommandType type = CommandType::Panic;
        int note = 0;
        int layer = -1;
        int data = 0;
        float value = 0.0f;
    };
    static constexpr size_t kCommandCapacity = 2048;
    struct CommandCell {
        std::atomic<size_t> sequence{0};
        AudioCommand command{};
    };
    class CommandQueue {
    public:
        CommandQueue() noexcept {
            for (size_t i = 0; i < kCommandCapacity; ++i) cells_[i].sequence.store(i, std::memory_order_relaxed);
        }
        bool push(const AudioCommand& command) noexcept {
            size_t position = enqueuePosition_.load(std::memory_order_relaxed);
            for (;;) {
                CommandCell& cell = cells_[position & (kCommandCapacity - 1)];
                const size_t sequence = cell.sequence.load(std::memory_order_acquire);
                const std::intptr_t difference = static_cast<std::intptr_t>(sequence) - static_cast<std::intptr_t>(position);
                if (difference == 0) {
                    if (enqueuePosition_.compare_exchange_weak(position, position + 1, std::memory_order_relaxed)) {
                        cell.command = command;
                        cell.sequence.store(position + 1, std::memory_order_release);
                        return true;
                    }
                } else if (difference < 0) {
                    return false;
                } else {
                    position = enqueuePosition_.load(std::memory_order_relaxed);
                }
            }
        }
        bool pop(AudioCommand& command) noexcept {
            const size_t position = dequeuePosition_.load(std::memory_order_relaxed);
            CommandCell& cell = cells_[position & (kCommandCapacity - 1)];
            const size_t sequence = cell.sequence.load(std::memory_order_acquire);
            const std::intptr_t difference = static_cast<std::intptr_t>(sequence) - static_cast<std::intptr_t>(position + 1);
            if (difference != 0) return false;
            command = cell.command;
            cell.sequence.store(position + kCommandCapacity, std::memory_order_release);
            dequeuePosition_.store(position + 1, std::memory_order_relaxed);
            return true;
        }
    private:
        std::array<CommandCell, kCommandCapacity> cells_{};
        std::atomic<size_t> enqueuePosition_{0};
        std::atomic<size_t> dequeuePosition_{0};
    };

    bool enqueueCommand(const AudioCommand& command) noexcept;
    void processPendingCommands() noexcept;
    void applyPanic() noexcept;

    struct DrumSynthVoice {
        std::atomic<int> state{0}; // 0 livre, 1 sendo preenchido, 2 ativo
        std::atomic<int> note{36};
        std::atomic<float> velocity{0.0f};
        std::atomic<float> phase{0.0f};
        std::atomic<float> ageSeconds{0.0f};
        std::atomic<uint32_t> noiseState{1u};
    };

    void triggerDrum(int midiNote, float velocity);
    void renderDrumFallback(float* stereoOut, int frames, float sampleRate, float masterVolume);

    bool openStreamLocked();
    void closeStreamLocked(bool unloadSoundFonts);

    std::mutex streamMutex_;
    int32_t requestedOutputDeviceId_ = oboe::kUnspecified;
    std::shared_ptr<oboe::AudioStream> stream_;
    std::atomic<bool> running_{false};
    std::atomic<int> actualSampleRate_{0};
    std::atomic<int> actualBufferSizeInFrames_{0};
    // -1 = indisponível, 0 = Shared, 1 = Exclusive.
    std::atomic<int> actualSharingMode_{-1};
    std::atomic<int> requestedBufferBursts_{2};

    tmt::core::EngineCore core_;
    tmt::voices::VoiceManager voices_;
    tmt::dsp::Eq3Band eq_;
    tmt::dsp::StereoReverb reverb_;
    tmt::sf::SoundFontRegistry registry_;
    std::array<tmt::sf::SoundFontLoader, tmt::core::kMaxLayers> sfLoaders_;
    std::array<std::atomic<float>, tmt::core::kMaxLayers> layerPitchBend_{};
    std::array<std::atomic<bool>, tmt::core::kMaxLayers> layerSustainDown_{};
    std::array<tmt::dsp::ParamSmoother, tmt::core::kMaxLayers> layerFxSendSmoothers_{};
    std::array<DrumSynthVoice, 16> drumVoices_{};
    std::atomic<float> secondKeyboardReleaseSeconds_{0.045f};

    std::atomic<float> eqBass_{0.0f};
    std::atomic<float> eqMid_{0.0f};
    std::atomic<float> eqTreble_{0.0f};
    std::atomic<uint64_t> eqRevision_{1};
    // Estado abaixo é exclusivo do callback de áudio.
    uint64_t appliedEqRevision_ = 0;
    int eqConfiguredSampleRate_ = 0;

    CommandQueue commandQueue_;
    std::atomic<bool> emergencyPanic_{false};
    std::atomic<uint64_t> commandOverflowCount_{0};
    std::atomic<uint64_t> oversizedCallbackCount_{0};

    std::vector<float> sfScratch_;
    std::vector<float> fxScratch_;
    std::vector<float> synthScratch_;
};

} // namespace tmt::audio

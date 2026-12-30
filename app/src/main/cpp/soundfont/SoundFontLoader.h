#pragma once

#include <array>
#include <atomic>
#include <cstdint>
#include <mutex>
#include <string>
#include <vector>

struct tsf;

namespace tmt::sf {

struct SoundFontInfo {
    bool valid = false;
    int presetCount = 0;
    std::string message;
};

struct SoundFontLoadDiagnostics {
    bool valid = false;
    bool success = false;
    bool cacheHit = false;
    double loadMs = 0.0;
    double parseMs = 0.0;
    double swapWaitMs = 0.0;
};

struct SoundFontPresetDiagnostics {
    int requestedBank = -1;
    int requestedPreset = -1;
    int appliedBank = -1;
    int appliedPreset = -1;
    bool success = false;
    uint64_t revision = 0;
};

class SoundFontLoader {
public:
    ~SoundFontLoader();

    SoundFontInfo inspectFile(const std::string& filePath);
    // A preparação do SF2 ocorre fora do callback. A troca do ponteiro é atômica;
    // a liberação do banco anterior espera leitores terminarem no thread chamador.
    bool loadSoundFont(const std::string& filePath, float sampleRate);
    SoundFontLoadDiagnostics lastLoadDiagnostics() const;
    void unload();
    bool isLoaded() const;
    // Snapshot atualizado no thread de render; leitura segura fora do callback.
    int activeVoiceCount() const noexcept;
    int maxVoiceCount() const noexcept;
    uint64_t voiceStealCount() const noexcept;
    uint64_t voiceDropCount() const noexcept;
    SoundFontPresetDiagnostics presetDiagnostics() const noexcept;

    // Após a publicação do SF2, estes métodos são chamados somente pelo thread de áudio.
    bool setPreset(int bank, int preset) noexcept;
    void setSustain(bool down) noexcept;
    void setPitchBend(int value14) noexcept;
    void setReleaseTime(float seconds) noexcept;
    void noteOn(int midiNote, float velocity) noexcept;
    void noteOff(int midiNote) noexcept;
    void renderSamples(float* stereoBuffer, int numFrames) noexcept;

private:
    mutable std::mutex writerMutex_; // Exclusivo para load/unload fora do callback.
    std::atomic<tsf*> tsf_{nullptr};
    std::atomic<tsf*> transitionTsf_{nullptr};
    std::atomic<tsf*> finishedTransitionTsf_{nullptr};
    std::atomic<int> transitionFramesRemaining_{0};
    std::atomic<int> transitionTotalFrames_{0};
    std::array<float, 16384> transitionScratch_{}; // até 8192 frames estéreo
    std::atomic<uint32_t> renderReaders_{0};
    std::atomic<bool> loaded_{false};
    std::atomic<int> activeVoiceCount_{0};
    std::atomic<int> configuredVoiceLimit_{0};
    std::atomic<uint64_t> voiceStealCount_{0};
    std::atomic<uint64_t> voiceDropCount_{0};
    std::atomic<int> requestedPresetBank_{-1};
    std::atomic<int> requestedPresetNumber_{-1};
    std::atomic<int> appliedPresetBank_{-1};
    std::atomic<int> appliedPresetNumber_{-1};
    std::atomic<bool> presetApplySuccess_{false};
    std::atomic<uint64_t> presetRevision_{0};
    struct CachedBank { std::string path; tsf* bank = nullptr; };
    std::vector<CachedBank> bankCache_; // LRU por canal; somente writerMutex_ acessa.
    static constexpr size_t kMaxCachedBanks = 2;
    SoundFontLoadDiagnostics lastLoadDiagnostics_{};
    std::string loadedPath_;
    std::string transitionPath_;
    std::string finishedTransitionPath_;
    std::atomic<bool> sustainDown_{false};
    std::atomic<int> pitchBend_{8192};
    std::atomic<float> releaseTimeSeconds_{0.0f};
};

} // namespace tmt::sf

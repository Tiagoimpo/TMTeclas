#pragma once

#include <array>
#include <atomic>
#include <mutex>
#include <string>

struct tsf;

namespace tmt::sf {

struct SoundFontInfo {
    bool valid = false;
    int presetCount = 0;
    std::string message;
};

class SoundFontLoader {
public:
    ~SoundFontLoader();

    SoundFontInfo inspectFile(const std::string& filePath);
    // A preparação do SF2 ocorre fora do callback. A troca do ponteiro é atômica;
    // a liberação do banco anterior espera leitores terminarem no thread chamador.
    bool loadSoundFont(const std::string& filePath, float sampleRate);
    void unload();
    bool isLoaded() const;

    // Após a publicação do SF2, estes métodos são chamados somente pelo thread de áudio.
    void setPreset(int bank, int preset) noexcept;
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
    std::array<float, 8192> transitionScratch_{};
    std::atomic<uint32_t> renderReaders_{0};
    std::atomic<bool> loaded_{false};
    std::string loadedPath_;
    std::atomic<bool> sustainDown_{false};
    std::atomic<int> pitchBend_{8192};
    std::atomic<float> releaseTimeSeconds_{0.0f};
};

} // namespace tmt::sf

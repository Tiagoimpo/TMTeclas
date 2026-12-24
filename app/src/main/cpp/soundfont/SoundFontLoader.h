#pragma once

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
    bool loadSoundFont(const std::string& filePath, float sampleRate);
    void unload();
    bool isLoaded() const;
    void setPreset(int bank, int preset);
    void setTranspose(float semitones);
    void setSustain(bool down);
    void allNotesOff();
    void noteOn(int midiNote, float velocity);
    void noteOff(int midiNote);
    void renderSamples(float* stereoBuffer, int numFrames);
private:
    mutable std::mutex mutex_;
    std::atomic<bool> loaded_{false};
    tsf* tsf_ = nullptr;
    std::string loadedPath_;
};
} // namespace tmt::sf

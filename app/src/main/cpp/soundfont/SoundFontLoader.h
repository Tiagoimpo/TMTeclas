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
    void setSustain(bool down);
    void setPitchBend(int value14);
    void setReleaseTime(float seconds);
    void noteOn(int midiNote, float velocity);
    void noteOff(int midiNote);
    void renderSamples(float* stereoBuffer, int numFrames);

private:
    mutable std::mutex mutex_;
    std::atomic<bool> loaded_{false};
    tsf* tsf_ = nullptr;
    std::string loadedPath_;
    bool sustainDown_ = false;
    int pitchBend_ = 8192;
    float releaseTimeSeconds_ = 0.0f;
};

} // namespace tmt::sf

#pragma once

#include <atomic>
#include <mutex>
#include <string>
#include <vector>

struct tsf;

namespace tmt::sf {
struct SoundFontPresetInfo { std::string name; int bank = 0; int program = 0; int index = 0; };

struct SoundFontInfo {
    bool valid = false;
    int presetCount = 0;
    std::string message;
};

class SoundFontLoader {
public:
    ~SoundFontLoader();
    SoundFontInfo inspectFile(const std::string& filePath);
    static std::vector<SoundFontPresetInfo> inspectPresets(const std::string& filePath);
    bool loadSoundFont(const std::string& filePath, float sampleRate);
    void unload();
    bool isLoaded() const;
    void setPreset(int bank, int preset);
    void setPresetIndex(int presetIndex);
    void setTranspose(float semitones);
    void setMonophonicGlide(bool enabled, float glideTimeMs);
    void setSustain(bool down);
    void controlChange(int controller, int value);
    void allNotesOff();
    void noteOn(int midiNote, float velocity);
    void noteOff(int midiNote);
    void renderSamples(float* stereoBuffer, int numFrames);
private:
    mutable std::mutex mutex_;
    std::atomic<bool> loaded_{false};
    tsf* tsf_ = nullptr;
    std::string loadedPath_;
    int sampleRate_ = 48000;
    bool monophonicGlide_ = false;
    int activeKeyNote_ = -1;
    int soundingNote_ = -1;
    int glideRemainingFrames_ = 0;
    float baseTranspose_ = 0.0f;
    float glideBend_ = 0.0f;
    float targetGlideBend_ = 0.0f;
    float glideTimeMs_ = 350.0f;
};
} // namespace tmt::sf

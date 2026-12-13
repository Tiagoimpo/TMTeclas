#pragma once

#include <oboe/Oboe.h>
#include <array>
#include <atomic>
#include <cmath>
#include <cstdint>
#include <mutex>
#include <string>
#include <vector>

struct tsf;

struct WavClip {
    int sampleRate = 48000;
    int channels = 1;
    std::vector<float> samples; // interleaved
    int rootNote = 60;
    bool valid = false;
};

struct SoundSlot {
    std::atomic<bool> enabled{true};
    std::atomic<float> volume{1.0f};
    std::atomic<float> pan{0.0f};
    std::atomic<int> transposeSemitones{0};
    std::atomic<int> presetIndex{0};
    std::string soundPath;
    int formatType = 0; // 0 = synth, 1 = sf2, 2 = wav
    tsf* sfHandle = nullptr;
    WavClip wavClip;
};

struct ActiveVoice {
    bool active = false;
    int slotIndex = 0;
    int midiNote = 60;
    float velocityGain = 0.8f;
    double phase = 0.0;
    double phaseIncrement = 0.0;
    double samplePos = 0.0;
    double sampleStep = 1.0;
    float envLevel = 0.0f;
    bool releasing = false;
    bool sustainedByPedal = false;
};

class AudioEngine : public oboe::AudioStreamDataCallback, public oboe::AudioStreamErrorCallback {
public:
    static constexpr int kNumSlots = 8;
    static constexpr int kMaxVoices = 32;

    AudioEngine();
    ~AudioEngine() override;

    bool start();
    void stop();
    bool isRunning() const { return mRunning.load(); }

    void noteOn(int slot, int midiNote, int velocity);
    void noteOff(int slot, int midiNote);
    void allNotesOff();
    void setSustainPedal(bool down);

    void setLayerEnabled(int slot, bool enabled);
    void setLayerVolume(int slot, float volume);
    void setLayerPan(int slot, float pan);
    void setLayerTranspose(int slot, int semitones);
    void setLayerPreset(int slot, int presetIndex);
    void setLayerSoundPath(int slot, const std::string& path);
    void setMasterVolume(float volume);

    oboe::DataCallbackResult onAudioReady(
        oboe::AudioStream* audioStream,
        void* audioData,
        int32_t numFrames) override;

    void onErrorAfterClose(
        oboe::AudioStream* audioStream,
        oboe::Result error) override;

private:
    bool openStreamLocked();
    void closeStreamLocked();
    void releaseSlotSoundLocked(SoundSlot& slot);
    bool loadWavFile(const std::string& path, WavClip& outClip);
    double noteToFreq(double midiNote) const;
    float softClip(float x) const;

    mutable std::mutex mMutex;
    std::shared_ptr<oboe::AudioStream> mStream;
    std::atomic<bool> mRunning{false};
    std::atomic<bool> mSustainDown{false};
    std::atomic<float> mMasterVolume{0.9f};
    double mSampleRate = 48000.0;

    std::array<SoundSlot, kNumSlots> mSlots;
    std::array<ActiveVoice, kMaxVoices> mVoices;
};

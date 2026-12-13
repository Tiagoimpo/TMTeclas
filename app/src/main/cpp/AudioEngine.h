#pragma once

#include <oboe/Oboe.h>
#include <array>
#include <atomic>
#include <cstdint>
#include <mutex>
#include <string>
#include <vector>

struct LayerSlot {
    bool active = false;
    bool muted = false;
    float volume = 0.8f;
    float pan = 0.0f;
    int transpose = 0;
    int keyMin = 0;
    int keyMax = 127;
    std::string soundPath;
};

struct ActiveVoice {
    int slotIndex = -1;
    int note = -1;
    float phase = 0.0f;
    float phaseIncrement = 0.0f;
    float envLevel = 0.0f;
    float velocityGain = 1.0f;
    bool released = false;
};

class AudioEngine : public oboe::AudioStreamDataCallback {
public:
    static constexpr int MAX_LAYERS = 8;
    static constexpr int MAX_VOICES = 64;

    AudioEngine();
    ~AudioEngine() override;

    bool start(int32_t bufferSizeFrames = 128);
    void stop();

    void noteOn(int channel, int note, int velocity);
    void noteOff(int channel, int note);
    void setSustain(bool down);
    void allNotesOff();

    void setLayerVolume(int slot, float volume);
    void setLayerMute(int slot, bool muted);
    void setLayerRange(int slot, int keyMin, int keyMax);
    void setLayerTranspose(int slot, int semitones);
    void setLayerSoundPath(int slot, const std::string& path);
    void setMasterVolume(float volume);

    oboe::DataCallbackResult onAudioReady(
        oboe::AudioStream *audioStream,
        void *audioData,
        int32_t numFrames) override;

private:
    float midiNoteToFreq(int midiNote) const;
    float applyLimiter(float sample) const;

    std::shared_ptr<oboe::AudioStream> mStream;
    std::mutex mMutex;

    std::array<LayerSlot, MAX_LAYERS> mLayers;
    std::array<ActiveVoice, MAX_VOICES> mVoices;

    std::atomic<bool> mSustainDown{false};
    std::atomic<float> mMasterVolume{0.85f};
    double mSampleRate = 48000.0;
};

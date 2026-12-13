#include "AudioEngine.h"

#include <android/log.h>
#include <algorithm>
#include <cmath>

#define LOG_TAG "TMTeclasAudioEngine"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {
    constexpr double TWO_PI = 6.28318530717958647692;
}

AudioEngine::AudioEngine() {
    for (int i = 0; i < MAX_LAYERS; ++i) {
        mLayers[i].active = (i == 0);
        mLayers[i].muted = false;
        mLayers[i].volume = (i == 0) ? 0.85f : 0.0f;
        mLayers[i].pan = 0.0f;
        mLayers[i].transpose = 0;
        mLayers[i].keyMin = 0;
        mLayers[i].keyMax = 127;
    }
    for (auto& voice : mVoices) {
        voice.slotIndex = -1;
        voice.envLevel = 0.0f;
        voice.released = true;
    }
}

AudioEngine::~AudioEngine() {
    stop();
}

bool AudioEngine::start(int32_t bufferSizeFrames) {
    std::lock_guard<std::mutex> lock(mMutex);
    if (mStream) {
        return true;
    }

    oboe::AudioStreamBuilder builder;
    builder.setDirection(oboe::Direction::Output)
           ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
           ->setSharingMode(oboe::SharingMode::Exclusive)
           ->setFormat(oboe::AudioFormat::Float)
           ->setChannelCount(oboe::ChannelCount::Stereo)
           ->setFramesPerDataCallback(bufferSizeFrames)
           ->setDataCallback(this);

    oboe::Result result = builder.openStream(mStream);
    if (result != oboe::Result::OK) {
        builder.setSharingMode(oboe::SharingMode::Shared);
        result = builder.openStream(mStream);
    }
    if (result != oboe::Result::OK || !mStream) {
        LOGE("Falha ao abrir stream Oboe: %s", oboe::convertToText(result));
        return false;
    }

    mSampleRate = static_cast<double>(mStream->getSampleRate());
    if (mSampleRate <= 0.0) {
        mSampleRate = 48000.0;
    }

    result = mStream->requestStart();
    if (result != oboe::Result::OK) {
        LOGE("Falha ao iniciar stream Oboe: %s", oboe::convertToText(result));
        mStream->close();
        mStream.reset();
        return false;
    }

    LOGI("AudioEngine iniciado (sampleRate=%.1f, buffer=%d)", mSampleRate, bufferSizeFrames);
    return true;
}

void AudioEngine::stop() {
    std::shared_ptr<oboe::AudioStream> streamCopy;
    {
        std::lock_guard<std::mutex> lock(mMutex);
        streamCopy = mStream;
        mStream.reset();
    }
    if (streamCopy) {
        streamCopy->requestStop();
        streamCopy->close();
    }
}

float AudioEngine::midiNoteToFreq(int midiNote) const {
    const int clamped = std::clamp(midiNote, 0, 127);
    return 440.0f * std::pow(2.0f, (static_cast<float>(clamped) - 69.0f) / 12.0f);
}

float AudioEngine::applyLimiter(float sample) const {
    constexpr float threshold = 0.92f;
    if (sample > threshold) {
        return threshold + (1.0f - threshold) * std::tanh((sample - threshold) / (1.0f - threshold));
    }
    if (sample < -threshold) {
        return -threshold + (1.0f - threshold) * std::tanh((sample + threshold) / (1.0f - threshold));
    }
    return sample;
}

void AudioEngine::noteOn(int /*channel*/, int note, int velocity) {
    if (velocity <= 0) {
        noteOff(0, note);
        return;
    }

    std::lock_guard<std::mutex> lock(mMutex);
    const float velGain = std::clamp(static_cast<float>(velocity) / 127.0f, 0.05f, 1.0f);

    for (int slot = 0; slot < MAX_LAYERS; ++slot) {
        const auto& layer = mLayers[slot];
        if (!layer.active || layer.muted || layer.volume <= 0.0001f) {
            continue;
        }
        if (note < layer.keyMin || note > layer.keyMax) {
            continue;
        }

        const int transposedNote = std::clamp(note + layer.transpose, 0, 127);
        const float freq = midiNoteToFreq(transposedNote);

        int targetVoice = -1;
        float lowestEnv = 10.0f;
        for (int v = 0; v < MAX_VOICES; ++v) {
            if (mVoices[v].slotIndex == -1 || mVoices[v].envLevel <= 0.0001f) {
                targetVoice = v;
                break;
            }
            if (mVoices[v].envLevel < lowestEnv) {
                lowestEnv = mVoices[v].envLevel;
                targetVoice = v;
            }
        }

        if (targetVoice >= 0) {
            ActiveVoice& voice = mVoices[targetVoice];
            voice.slotIndex = slot;
            voice.note = note;
            voice.phase = 0.0f;
            voice.phaseIncrement = static_cast<float>((TWO_PI * freq) / mSampleRate);
            voice.envLevel = 1.0f;
            voice.velocityGain = velGain;
            voice.released = false;
        }
    }
}

void AudioEngine::noteOff(int /*channel*/, int note) {
    std::lock_guard<std::mutex> lock(mMutex);
    const bool sustained = mSustainDown.load();
    for (auto& voice : mVoices) {
        if (voice.slotIndex != -1 && voice.note == note) {
            voice.released = true;
            if (!sustained) {
                voice.envLevel = 0.0f;
                voice.slotIndex = -1;
            }
        }
    }
}

void AudioEngine::setSustain(bool down) {
    mSustainDown.store(down);
    if (!down) {
        std::lock_guard<std::mutex> lock(mMutex);
        for (auto& voice : mVoices) {
            if (voice.slotIndex != -1 && voice.released) {
                voice.envLevel = 0.0f;
                voice.slotIndex = -1;
            }
        }
    }
}

void AudioEngine::allNotesOff() {
    std::lock_guard<std::mutex> lock(mMutex);
    for (auto& voice : mVoices) {
        voice.slotIndex = -1;
        voice.envLevel = 0.0f;
        voice.released = true;
    }
}

void AudioEngine::setLayerVolume(int slot, float volume) {
    if (slot < 0 || slot >= MAX_LAYERS) return;
    std::lock_guard<std::mutex> lock(mMutex);
    const float clamped = std::clamp(volume, 0.0f, 1.0f);
    mLayers[slot].volume = clamped;
    if (clamped > 0.001f) {
        mLayers[slot].active = true;
    }
}

void AudioEngine::setLayerMute(int slot, bool muted) {
    if (slot < 0 || slot >= MAX_LAYERS) return;
    std::lock_guard<std::mutex> lock(mMutex);
    mLayers[slot].muted = muted;
}

void AudioEngine::setLayerRange(int slot, int keyMin, int keyMax) {
    if (slot < 0 || slot >= MAX_LAYERS) return;
    std::lock_guard<std::mutex> lock(mMutex);
    mLayers[slot].keyMin = std::clamp(std::min(keyMin, keyMax), 0, 127);
    mLayers[slot].keyMax = std::clamp(std::max(keyMin, keyMax), 0, 127);
}

void AudioEngine::setLayerTranspose(int slot, int semitones) {
    if (slot < 0 || slot >= MAX_LAYERS) return;
    std::lock_guard<std::mutex> lock(mMutex);
    mLayers[slot].transpose = std::clamp(semitones, -24, 24);
}

void AudioEngine::setLayerSoundPath(int slot, const std::string& path) {
    if (slot < 0 || slot >= MAX_LAYERS) return;
    std::lock_guard<std::mutex> lock(mMutex);
    mLayers[slot].soundPath = path;
    if (!path.empty()) {
        mLayers[slot].active = true;
    }
}

void AudioEngine::setMasterVolume(float volume) {
    mMasterVolume.store(std::clamp(volume, 0.0f, 1.0f));
}

oboe::DataCallbackResult AudioEngine::onAudioReady(
    oboe::AudioStream * /*audioStream*/,
    void *audioData,
    int32_t numFrames) {
    auto *output = static_cast<float *>(audioData);
    const float master = mMasterVolume.load();
    const bool sustained = mSustainDown.load();
    const float releaseDecay = static_cast<float>(1.0 / (mSampleRate * 0.25));

    std::lock_guard<std::mutex> lock(mMutex);

    for (int32_t i = 0; i < numFrames; ++i) {
        float mixL = 0.0f;
        float mixR = 0.0f;

        for (auto& voice : mVoices) {
            if (voice.slotIndex < 0 || voice.slotIndex >= MAX_LAYERS) {
                continue;
            }
            const auto& layer = mLayers[voice.slotIndex];
            if (!layer.active || layer.muted) {
                continue;
            }

            if (voice.released && !sustained) {
                voice.envLevel -= releaseDecay;
                if (voice.envLevel <= 0.0f) {
                    voice.envLevel = 0.0f;
                    voice.slotIndex = -1;
                    continue;
                }
            }

            const float sample = std::sin(voice.phase) * 0.18f * voice.velocityGain * voice.envLevel * layer.volume;
            voice.phase += voice.phaseIncrement;
            if (voice.phase >= TWO_PI) {
                voice.phase -= TWO_PI;
            }

            const float panNorm = std::clamp((layer.pan + 1.0f) * 0.5f, 0.0f, 1.0f);
            const float gainL = std::cos(panNorm * 1.5707963f);
            const float gainR = std::sin(panNorm * 1.5707963f);

            mixL += sample * gainL;
            mixR += sample * gainR;
        }

        output[i * 2] = applyLimiter(mixL * master);
        output[i * 2 + 1] = applyLimiter(mixR * master);
    }

    return oboe::DataCallbackResult::Continue;
}

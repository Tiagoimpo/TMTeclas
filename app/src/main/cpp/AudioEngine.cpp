#include "AudioEngine.h"

#define TSF_IMPLEMENTATION
#include "tsf.h"

#include <android/log.h>
#include <algorithm>
#include <cstring>
#include <fstream>

#define LOG_TAG "TMTeclasAudio"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)

namespace {
constexpr double kTwoPi = 6.28318530717958647692;
constexpr float kPiHalf = 1.57079632679f;

std::string toLowerCopy(const std::string& s) {
    std::string out = s;
    for (char& c : out) {
        c = static_cast<char>(std::tolower(static_cast<unsigned char>(c)));
    }
    return out;
}

bool endsWith(const std::string& str, const std::string& suffix) {
    if (str.size() < suffix.size()) return false;
    return str.compare(str.size() - suffix.size(), suffix.size(), suffix) == 0;
}

uint16_t readU16LE(const uint8_t* p) {
    return static_cast<uint16_t>(p[0]) | (static_cast<uint16_t>(p[1]) << 8);
}

uint32_t readU32LE(const uint8_t* p) {
    return static_cast<uint32_t>(p[0]) |
           (static_cast<uint32_t>(p[1]) << 8) |
           (static_cast<uint32_t>(p[2]) << 16) |
           (static_cast<uint32_t>(p[3]) << 24);
}

int32_t readS24LE(const uint8_t* p) {
    int32_t v = static_cast<int32_t>(p[0]) |
                (static_cast<int32_t>(p[1]) << 8) |
                (static_cast<int32_t>(p[2]) << 16);
    if (v & 0x00800000) v |= ~0x00FFFFFF;
    return v;
}
} // namespace

AudioEngine::AudioEngine() {
    for (int i = 0; i < kNumSlots; ++i) {
        mSlots[i].enabled.store(true);
        mSlots[i].volume.store(i == 0 ? 1.0f : 0.85f);
        mSlots[i].pan.store(0.0f);
        mSlots[i].transposeSemitones.store(0);
        mSlots[i].presetIndex.store(0);
    }
}

AudioEngine::~AudioEngine() {
    stop();
    std::lock_guard<std::mutex> lock(mMutex);
    for (auto& slot : mSlots) {
        releaseSlotSoundLocked(slot);
    }
}

bool AudioEngine::openStreamLocked() {
    if (mStream) {
        return true;
    }

    oboe::AudioStreamBuilder builder;
    builder.setDirection(oboe::Direction::Output)
        ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
        ->setSharingMode(oboe::SharingMode::Shared)
        ->setFormat(oboe::AudioFormat::Float)
        ->setChannelCount(oboe::ChannelCount::Stereo)
        ->setSampleRateConversionQuality(oboe::SampleRateConversionQuality::Medium)
        ->setDataCallback(this)
        ->setErrorCallback(this);

    oboe::Result result = builder.openStream(mStream);
    if (result != oboe::Result::OK || !mStream) {
        LOGW("Falha ao abrir stream Oboe: %s", oboe::convertToText(result));
        mStream.reset();
        return false;
    }

    mSampleRate = static_cast<double>(mStream->getSampleRate());
    if (mSampleRate <= 8000.0) {
        mSampleRate = 48000.0;
    }

    for (auto& slot : mSlots) {
        if (slot.sfHandle) {
            tsf_set_output(slot.sfHandle, TSF_STEREO_INTERLEAVED, static_cast<int>(mSampleRate), 0.0f);
        }
    }

    result = mStream->requestStart();
    if (result != oboe::Result::OK) {
        LOGW("Falha ao iniciar stream Oboe: %s", oboe::convertToText(result));
        mStream->close();
        mStream.reset();
        return false;
    }

    mRunning.store(true);
    LOGI("Oboe iniciado com sucesso em %.0f Hz", mSampleRate);
    return true;
}

void AudioEngine::closeStreamLocked() {
    mRunning.store(false);
    if (mStream) {
        mStream->requestStop();
        mStream->close();
        mStream.reset();
    }
}

bool AudioEngine::start() {
    std::lock_guard<std::mutex> lock(mMutex);
    return openStreamLocked();
}

void AudioEngine::stop() {
    std::lock_guard<std::mutex> lock(mMutex);
    closeStreamLocked();
}

void AudioEngine::releaseSlotSoundLocked(SoundSlot& slot) {
    for (auto& v : mVoices) {
        if (v.active && v.slotIndex == static_cast<int>(&slot - &mSlots[0])) {
            v.active = false;
        }
    }
    if (slot.sfHandle) {
        tsf_close(slot.sfHandle);
        slot.sfHandle = nullptr;
    }
    slot.wavClip = WavClip{};
    slot.soundPath.clear();
    slot.formatType = 0;
}

bool AudioEngine::loadWavFile(const std::string& path, WavClip& outClip) {
    std::ifstream file(path, std::ios::binary | std::ios::ate);
    if (!file.is_open()) {
        return false;
    }
    const auto fileSize = static_cast<size_t>(file.tellg());
    if (fileSize < 44) {
        return false;
    }
    file.seekg(0, std::ios::beg);
    std::vector<uint8_t> bytes(fileSize);
    if (!file.read(reinterpret_cast<char*>(bytes.data()), static_cast<std::streamsize>(fileSize))) {
        return false;
    }

    if (std::memcmp(bytes.data(), "RIFF", 4) != 0 || std::memcmp(bytes.data() + 8, "WAVE", 4) != 0) {
        return false;
    }

    uint16_t audioFormat = 0;
    uint16_t numChannels = 0;
    uint32_t sampleRate = 44100;
    uint16_t bitsPerSample = 16;
    int rootNote = 60;
    const uint8_t* dataPtr = nullptr;
    size_t dataSize = 0;

    size_t pos = 12;
    while (pos + 8 <= bytes.size()) {
        const char* chunkId = reinterpret_cast<const char*>(bytes.data() + pos);
        uint32_t chunkSize = readU32LE(bytes.data() + pos + 4);
        size_t chunkDataOffset = pos + 8;
        if (chunkDataOffset + chunkSize > bytes.size()) {
            chunkSize = static_cast<uint32_t>(bytes.size() - chunkDataOffset);
        }

        if (std::memcmp(chunkId, "fmt ", 4) == 0 && chunkSize >= 16) {
            audioFormat = readU16LE(bytes.data() + chunkDataOffset);
            numChannels = readU16LE(bytes.data() + chunkDataOffset + 2);
            sampleRate = readU32LE(bytes.data() + chunkDataOffset + 4);
            bitsPerSample = readU16LE(bytes.data() + chunkDataOffset + 14);
        } else if (std::memcmp(chunkId, "smpl", 4) == 0 && chunkSize >= 36) {
            uint32_t midiUnity = readU32LE(bytes.data() + chunkDataOffset + 20);
            if (midiUnity <= 127) {
                rootNote = static_cast<int>(midiUnity);
            }
        } else if (std::memcmp(chunkId, "data", 4) == 0) {
            dataPtr = bytes.data() + chunkDataOffset;
            dataSize = chunkSize;
        }

        pos = chunkDataOffset + chunkSize + (chunkSize & 1u);
    }

    if (!dataPtr || dataSize == 0 || numChannels == 0 || sampleRate == 0) {
        return false;
    }

    WavClip clip;
    clip.sampleRate = static_cast<int>(sampleRate);
    clip.channels = static_cast<int>(numChannels);
    clip.rootNote = rootNote;

    if (audioFormat == 1 && bitsPerSample == 16) {
        size_t count = dataSize / 2;
        clip.samples.resize(count);
        for (size_t i = 0; i < count; ++i) {
            int16_t s = static_cast<int16_t>(readU16LE(dataPtr + i * 2));
            clip.samples[i] = static_cast<float>(s) / 32768.0f;
        }
    } else if (audioFormat == 1 && bitsPerSample == 24) {
        size_t count = dataSize / 3;
        clip.samples.resize(count);
        for (size_t i = 0; i < count; ++i) {
            int32_t s = readS24LE(dataPtr + i * 3);
            clip.samples[i] = static_cast<float>(s) / 8388608.0f;
        }
    } else if (audioFormat == 1 && bitsPerSample == 8) {
        clip.samples.resize(dataSize);
        for (size_t i = 0; i < dataSize; ++i) {
            clip.samples[i] = (static_cast<float>(dataPtr[i]) - 128.0f) / 128.0f;
        }
    } else if (audioFormat == 3 && bitsPerSample == 32) {
        size_t count = dataSize / 4;
        clip.samples.resize(count);
        for (size_t i = 0; i < count; ++i) {
            uint32_t raw = readU32LE(dataPtr + i * 4);
            float f = 0.0f;
            std::memcpy(&f, &raw, sizeof(float));
            clip.samples[i] = std::clamp(f, -1.0f, 1.0f);
        }
    } else {
        return false;
    }

    if (clip.samples.empty()) {
        return false;
    }

    clip.valid = true;
    outClip = std::move(clip);
    return true;
}

double AudioEngine::noteToFreq(double midiNote) const {
    return 440.0 * std::pow(2.0, (midiNote - 69.0) / 12.0);
}

float AudioEngine::softClip(float x) const {
    if (x > 0.98f || x < -0.98f) {
        return std::tanh(x);
    }
    return x;
}

void AudioEngine::noteOn(int slot, int midiNote, int velocity) {
    if (slot < 0 || slot >= kNumSlots) return;
    if (velocity <= 0) {
        noteOff(slot, midiNote);
        return;
    }

    std::lock_guard<std::mutex> lock(mMutex);
    if (!mRunning.load()) {
        openStreamLocked();
    }

    SoundSlot& s = mSlots[slot];
    if (!s.enabled.load()) return;

    int shiftedNote = std::clamp(midiNote + s.transposeSemitones.load(), 0, 127);
    float velGain = std::clamp(static_cast<float>(velocity) / 127.0f, 0.05f, 1.0f);

    if (s.formatType == 1 && s.sfHandle != nullptr) {
        int preset = std::max(0, s.presetIndex.load());
        int presetCount = tsf_get_preset_count(s.sfHandle);
        if (presetCount > 0 && preset >= presetCount) {
            preset = preset % presetCount;
        }
        tsf_note_on(s.sfHandle, preset, shiftedNote, velGain);
    }

    int freeIdx = -1;
    int oldestIdx = 0;
    for (int i = 0; i < kMaxVoices; ++i) {
        if (!mVoices[i].active) {
            freeIdx = i;
            break;
        }
        if (mVoices[i].envLevel < mVoices[oldestIdx].envLevel) {
            oldestIdx = i;
        }
    }
    int idx = (freeIdx >= 0) ? freeIdx : oldestIdx;

    ActiveVoice& v = mVoices[idx];
    v.active = true;
    v.slotIndex = slot;
    v.midiNote = midiNote;
    v.velocityGain = velGain;
    v.phase = 0.0;
    v.samplePos = 0.0;
    v.envLevel = 0.05f;
    v.releasing = false;
    v.sustainedByPedal = false;

    double freq = noteToFreq(static_cast<double>(shiftedNote));
    v.phaseIncrement = (kTwoPi * freq) / mSampleRate;

    if (s.formatType == 2 && s.wavClip.valid) {
        double pitchRatio = std::pow(2.0, (static_cast<double>(shiftedNote) - static_cast<double>(s.wavClip.rootNote)) / 12.0);
        v.sampleStep = pitchRatio * (static_cast<double>(s.wavClip.sampleRate) / mSampleRate);
    } else {
        v.sampleStep = 1.0;
    }
}

void AudioEngine::noteOff(int slot, int midiNote) {
    if (slot < 0 || slot >= kNumSlots) return;
    std::lock_guard<std::mutex> lock(mMutex);

    SoundSlot& s = mSlots[slot];
    int shiftedNote = std::clamp(midiNote + s.transposeSemitones.load(), 0, 127);
    bool pedalDown = mSustainDown.load();

    for (auto& v : mVoices) {
        if (v.active && v.slotIndex == slot && v.midiNote == midiNote && !v.releasing) {
            if (pedalDown) {
                v.sustainedByPedal = true;
            } else {
                v.releasing = true;
                if (s.formatType == 1 && s.sfHandle != nullptr) {
                    int preset = std::max(0, s.presetIndex.load());
                    tsf_note_off(s.sfHandle, preset, shiftedNote);
                }
            }
        }
    }
}

void AudioEngine::allNotesOff() {
    std::lock_guard<std::mutex> lock(mMutex);
    mSustainDown.store(false);
    for (auto& slot : mSlots) {
        if (slot.sfHandle != nullptr) {
            tsf_note_off_all(slot.sfHandle);
        }
    }
    for (auto& v : mVoices) {
        v.active = false;
        v.releasing = false;
        v.sustainedByPedal = false;
        v.envLevel = 0.0f;
    }
}

void AudioEngine::setSustainPedal(bool down) {
    std::lock_guard<std::mutex> lock(mMutex);
    mSustainDown.store(down);
    if (!down) {
        for (auto& v : mVoices) {
            if (v.active && v.sustainedByPedal) {
                v.sustainedByPedal = false;
                v.releasing = true;
                SoundSlot& s = mSlots[v.slotIndex];
                if (s.formatType == 1 && s.sfHandle != nullptr) {
                    int shifted = std::clamp(v.midiNote + s.transposeSemitones.load(), 0, 127);
                    tsf_note_off(s.sfHandle, std::max(0, s.presetIndex.load()), shifted);
                }
            }
        }
    }
}

void AudioEngine::setLayerEnabled(int slot, bool enabled) {
    if (slot < 0 || slot >= kNumSlots) return;
    std::lock_guard<std::mutex> lock(mMutex);
    mSlots[slot].enabled.store(enabled);
    if (!enabled) {
        for (auto& v : mVoices) {
            if (v.active && v.slotIndex == slot) {
                v.active = false;
            }
        }
    }
}

void AudioEngine::setLayerVolume(int slot, float volume) {
    if (slot < 0 || slot >= kNumSlots) return;
    mSlots[slot].volume.store(std::clamp(volume, 0.0f, 1.5f));
}

void AudioEngine::setLayerPan(int slot, float pan) {
    if (slot < 0 || slot >= kNumSlots) return;
    mSlots[slot].pan.store(std::clamp(pan, -1.0f, 1.0f));
}

void AudioEngine::setLayerTranspose(int slot, int semitones) {
    if (slot < 0 || slot >= kNumSlots) return;
    mSlots[slot].transposeSemitones.store(std::clamp(semitones, -24, 24));
}

void AudioEngine::setLayerPreset(int slot, int presetIndex) {
    if (slot < 0 || slot >= kNumSlots) return;
    std::lock_guard<std::mutex> lock(mMutex);
    mSlots[slot].presetIndex.store(std::max(0, presetIndex));
}

void AudioEngine::setLayerSoundPath(int slot, const std::string& path) {
    if (slot < 0 || slot >= kNumSlots) return;
    std::lock_guard<std::mutex> lock(mMutex);

    SoundSlot& s = mSlots[slot];
    releaseSlotSoundLocked(s);

    if (path.empty()) {
        LOGI("Slot %d definido para timbre interno sintético", slot);
        return;
    }

    std::string lower = toLowerCopy(path);
    if (endsWith(lower, ".sf2")) {
        tsf* handle = tsf_load_filename(path.c_str());
        if (handle != nullptr) {
            tsf_set_output(handle, TSF_STEREO_INTERLEAVED, static_cast<int>(mSampleRate), 0.0f);
            s.sfHandle = handle;
            s.formatType = 1;
            s.soundPath = path;
            s.presetIndex.store(0);
            LOGI("Slot %d carregou SF2: %s (presets: %d)", slot, path.c_str(), tsf_get_preset_count(handle));
            return;
        }
        LOGW("Falha ao carregar SF2 em %s; mantendo fallback sintético", path.c_str());
    } else if (endsWith(lower, ".wav")) {
        WavClip clip;
        if (loadWavFile(path, clip)) {
            s.wavClip = std::move(clip);
            s.formatType = 2;
            s.soundPath = path;
            LOGI("Slot %d carregou WAV: %s (%d Hz, %d ch)", slot, path.c_str(), s.wavClip.sampleRate, s.wavClip.channels);
            return;
        }
        LOGW("Falha ao carregar WAV em %s; mantendo fallback sintético", path.c_str());
    }

    s.soundPath = path;
    s.formatType = 0;
}

void AudioEngine::setMasterVolume(float volume) {
    mMasterVolume.store(std::clamp(volume, 0.0f, 1.5f));
}

oboe::DataCallbackResult AudioEngine::onAudioReady(
    oboe::AudioStream* /*audioStream*/,
    void* audioData,
    int32_t numFrames) {
    auto* out = static_cast<float*>(audioData);
    std::fill_n(out, static_cast<size_t>(numFrames) * 2, 0.0f);

    std::lock_guard<std::mutex> lock(mMutex);

    const float master = mMasterVolume.load();
    const float attackStep = static_cast<float>(1.0 / (0.008 * mSampleRate));
    const float releaseStep = static_cast<float>(1.0 / (0.045 * mSampleRate));

    std::array<float, kNumSlots> slotSF2Buffer{};
    for (int sIdx = 0; sIdx < kNumSlots; ++sIdx) {
        SoundSlot& slot = mSlots[sIdx];
        if (slot.enabled.load() && slot.formatType == 1 && slot.sfHandle != nullptr) {
            // Renderiza em blocos pequenos se necessário
        }
        (void)slotSF2Buffer;
    }

    for (int32_t frame = 0; frame < numFrames; ++frame) {
        float mixL = 0.0f;
        float mixR = 0.0f;

        for (auto& v : mVoices) {
            if (!v.active) continue;

            SoundSlot& slot = mSlots[v.slotIndex];
            if (!slot.enabled.load()) {
                v.active = false;
                continue;
            }

            if (v.releasing) {
                v.envLevel -= releaseStep;
                if (v.envLevel <= 0.0005f) {
                    v.active = false;
                    v.envLevel = 0.0f;
                    continue;
                }
            } else {
                v.envLevel = std::min(1.0f, v.envLevel + attackStep);
            }

            float rawSample = 0.0f;
            if (slot.formatType == 2 && slot.wavClip.valid) {
                const auto& clip = slot.wavClip;
                size_t totalFrames = clip.samples.size() / static_cast<size_t>(clip.channels);
                if (totalFrames > 1) {
                    size_t idx0 = static_cast<size_t>(v.samplePos);
                    if (idx0 + 1 < totalFrames) {
                        float frac = static_cast<float>(v.samplePos - static_cast<double>(idx0));
                        size_t s0 = idx0 * static_cast<size_t>(clip.channels);
                        size_t s1 = (idx0 + 1) * static_cast<size_t>(clip.channels);
                        float a = clip.samples[s0];
                        float b = clip.samples[s1];
                        rawSample = a + (b - a) * frac;
                    } else {
                        v.releasing = true;
                    }
                    v.samplePos += v.sampleStep;
                }
            } else {
                // Timbre sintético rico de apoio (fundamental + oitava + quinto suave)
                float s1 = static_cast<float>(std::sin(v.phase)) * 0.55f;
                float s2 = static_cast<float>(std::sin(v.phase * 2.0)) * 0.18f;
                float s3 = static_cast<float>(std::sin(v.phase * 1.498307)) * 0.10f;
                rawSample = s1 + s2 + s3;
                v.phase += v.phaseIncrement;
                if (v.phase >= kTwoPi) {
                    v.phase -= kTwoPi;
                }
            }

            float amp = rawSample * v.envLevel * v.velocityGain * slot.volume.load() * 0.42f;
            float panNorm = std::clamp((slot.pan.load() + 1.0f) * 0.5f, 0.0f, 1.0f);
            float gainL = std::cos(panNorm * kPiHalf);
            float gainR = std::sin(panNorm * kPiHalf);

            mixL += amp * gainL;
            mixR += amp * gainR;
        }

        // Renderiza camadas .sf2 ativas via TinySoundFont
        for (int sIdx = 0; sIdx < kNumSlots; ++sIdx) {
            SoundSlot& slot = mSlots[sIdx];
            if (slot.enabled.load() && slot.formatType == 1 && slot.sfHandle != nullptr) {
                float sfPair[2] = {0.0f, 0.0f};
                tsf_render_float(slot.sfHandle, sfPair, 1, 0);
                float vol = slot.volume.load();
                float panNorm = std::clamp((slot.pan.load() + 1.0f) * 0.5f, 0.0f, 1.0f);
                float gainL = std::cos(panNorm * kPiHalf) * vol;
                float gainR = std::sin(panNorm * kPiHalf) * vol;
                mixL += (sfPair[0] * gainL + sfPair[1] * gainL * 0.25f) * 0.75f;
                mixR += (sfPair[1] * gainR + sfPair[0] * gainR * 0.25f) * 0.75f;
            }
        }

        out[static_cast<size_t>(frame) * 2] = softClip(mixL * master);
        out[static_cast<size_t>(frame) * 2 + 1] = softClip(mixR * master);
    }

    return oboe::DataCallbackResult::Continue;
}

void AudioEngine::onErrorAfterClose(
    oboe::AudioStream* /*audioStream*/,
    oboe::Result error) {
    LOGW("Stream Oboe fechado com erro: %s; tentando reabrir", oboe::convertToText(error));
    std::lock_guard<std::mutex> lock(mMutex);
    mRunning.store(false);
    mStream.reset();
    openStreamLocked();
}

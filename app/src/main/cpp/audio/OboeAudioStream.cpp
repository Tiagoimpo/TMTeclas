#include "OboeAudioStream.h"
#include <android/log.h>
#include <algorithm>
#include <cmath>
#include <vector>

#define LOG_TAG "TMTeclasAudio"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace tmt::audio {

OboeAudioStream::OboeAudioStream() {
    for (int slot = 0; slot < tmt::core::kMaxLayers; ++slot) {
        const size_t index = static_cast<size_t>(slot);
        layerEnabled_[index].store(true);
        layerVolume_[index].store(slot == 0 ? 1.0f : 0.85f);
        layerPan_[index].store(0.0f);
        layerTranspose_[index].store(0);
        for (auto& note : transposedNotes_[index]) note.store(0);
    }
}

namespace {
constexpr double kTwoPi = 6.28318530717958647692;
} // namespace

bool OboeAudioStream::start() {
    std::lock_guard<std::mutex> lock(streamMutex_);
    if (stream_ != nullptr && running_.load()) {
        return true;
    }

    if (stream_ != nullptr) {
        running_.store(false);
        stream_->stop();
        stream_->close();
        stream_.reset();
    }

    if (core_.getSampleRate() <= 0) {
        core_.setSampleRate(48000);
    }

    auto tryOpenAndStart = [&](oboe::SharingMode mode) -> oboe::Result {
        stream_.reset();
        oboe::AudioStreamBuilder builder;
        builder.setDirection(oboe::Direction::Output)
            ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
            ->setSharingMode(mode)
            ->setUsage(oboe::Usage::Media)
            ->setContentType(oboe::ContentType::Music)
            ->setFormat(oboe::AudioFormat::Float)
            ->setChannelCount(oboe::ChannelCount::Stereo)
            ->setDataCallback(this);

        oboe::Result res = builder.openStream(stream_);
        if (res != oboe::Result::OK || stream_ == nullptr) {
            stream_.reset();
            return res;
        }

        int sr = stream_->getSampleRate() > 0 ? stream_->getSampleRate() : 48000;
        core_.setSampleRate(sr);

        // Mantém o buffer de saída pequeno para baixa latência e reserva memória
        // antes da callback começar, evitando alocação no caminho de tempo real.
        const int32_t burst = stream_->getFramesPerBurst();
        if (burst > 0) {
            stream_->setBufferSizeInFrames(burst * 2);
        }
        const int32_t configuredFrames = stream_->getBufferSizeInFrames();
        const int32_t scratchFrames = std::max({256, burst * 2, configuredFrames, 2048});
        for (auto& scratch : sfScratch_) {
            scratch.resize(static_cast<size_t>(scratchFrames) * 2);
        }
        synthScratch_.resize(static_cast<size_t>(scratchFrames));

        // Saída limpa: sem equalizador ou reverb no caminho do áudio.
        res = stream_->requestStart();
        if (res != oboe::Result::OK) {
            stream_->close();
            stream_.reset();
            return res;
        }
        return oboe::Result::OK;
    };

    oboe::Result result = tryOpenAndStart(oboe::SharingMode::Exclusive);
    if (result != oboe::Result::OK) {
        LOGI("Exclusive indisponivel (%s), tentando Shared...", oboe::convertToText(result));
        result = tryOpenAndStart(oboe::SharingMode::Shared);
    }
    if (result != oboe::Result::OK || stream_ == nullptr) {
        LOGE("Erro ao abrir/iniciar Oboe: %s", oboe::convertToText(result));
        running_.store(false);
        return false;
    }

    running_.store(true);
    LOGI("OboeAudioStream ativo em %d Hz", core_.getSampleRate());
    return true;
}

void OboeAudioStream::stop() {
    std::lock_guard<std::mutex> lock(streamMutex_);
    running_.store(false);
    voices_.allNotesOff();
    for (auto& loader : sfLoaders_) loader.unload();
    if (stream_ != nullptr) {
        stream_->stop();
        stream_->close();
        stream_.reset();
    }
    LOGI("OboeAudioStream encerrado");
}

bool OboeAudioStream::isRunning() const {
    return running_.load() && stream_ != nullptr;
}

void OboeAudioStream::setMasterVolume(float volume) {
    core_.setMasterVolume(volume);
}

float OboeAudioStream::getMasterVolume() const {
    return core_.getMasterVolume();
}

void OboeAudioStream::setLayerEnabled(int slot, bool enabled) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return;
    layerEnabled_[static_cast<size_t>(slot)].store(enabled);
}

void OboeAudioStream::setLayerVolume(int slot, float volume) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return;
    layerVolume_[static_cast<size_t>(slot)].store(std::max(0.0f, std::min(1.0f, volume)));
}

void OboeAudioStream::setLayerPan(int slot, float pan) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return;
    layerPan_[static_cast<size_t>(slot)].store(std::max(-1.0f, std::min(1.0f, pan)));
}

void OboeAudioStream::setLayerTranspose(int slot, int semitones) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return;
    layerTranspose_[static_cast<size_t>(slot)].store(std::max(-24, std::min(24, semitones)));
}

void OboeAudioStream::setPitchBend(float semitones) {
    core_.setPitchBend(semitones);
}

void OboeAudioStream::setSustain(bool down) {
    core_.setSustain(down);
    if (!down) {
        voices_.releaseSustainedNotes();
    }
}

void OboeAudioStream::setReverbMix(float mix) {
    core_.setReverbMix(mix);
    reverb_.setMix(core_.getReverbMix());
}

void OboeAudioStream::setEq(float bassDb, float midDb, float trebleDb) {
    eqBass_.store(bassDb);
    eqMid_.store(midDb);
    eqTreble_.store(trebleDb);
    const int sr = core_.getSampleRate() > 0 ? core_.getSampleRate() : 48000;
    eq_.configure(static_cast<float>(sr), bassDb, midDb, trebleDb);
}

void OboeAudioStream::noteOn(int midiNote, float velocity, int layer) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers || midiNote < 0 || midiNote > 127) return;
    const size_t index = static_cast<size_t>(layer);
    if (!layerEnabled_[index].load()) return;
    const int transposed = midiNote + layerTranspose_[index].load();
    if (transposed < 0 || transposed > 127) return;
    transposedNotes_[index][static_cast<size_t>(midiNote)].store(transposed + 1);
    voices_.noteOn(transposed, velocity, layer);
    if (sfLoaders_[index].isLoaded()) sfLoaders_[index].noteOn(transposed, velocity);
}

void OboeAudioStream::noteOff(int midiNote, int layer) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers || midiNote < 0 || midiNote > 127) return;
    const size_t index = static_cast<size_t>(layer);
    const int mapped = transposedNotes_[index][static_cast<size_t>(midiNote)].exchange(0);
    if (mapped <= 0) return;
    const int transposed = mapped - 1;
    if (transposed < 0 || transposed > 127) return;
    voices_.noteOff(transposed, layer, core_.isSustainDown());
    if (sfLoaders_[index].isLoaded()) sfLoaders_[index].noteOff(transposed);
}

int OboeAudioStream::getActiveVoiceCount() {
    return voices_.activeVoiceCount();
}

bool OboeAudioStream::loadSoundFontSlot(int slotIndex, const std::string& path) {
    if (slotIndex < 0 || slotIndex >= tmt::core::kMaxLayers) return false;
    registry_.registerPath(slotIndex, path);
    auto& loader = sfLoaders_[static_cast<size_t>(slotIndex)];
    if (path.empty()) {
        loader.unload();
        return true;
    }
    float sr = static_cast<float>(core_.getSampleRate());
    if (sr <= 0.0f) {
        sr = 48000.0f;
    }
    const bool ok = loader.loadSoundFont(path, sr);
    if (!ok) {
        LOGE("Falha ao carregar SoundFont em '%s'", path.c_str());
    }
    return ok;
}

void OboeAudioStream::setPreset(int slotIndex, int bank, int preset) {
    if (slotIndex < 0 || slotIndex >= tmt::core::kMaxLayers) return;
    sfLoaders_[static_cast<size_t>(slotIndex)].setPreset(bank, preset);
}

bool OboeAudioStream::isSoundFontLoaded() const {
    for (const auto& loader : sfLoaders_) if (loader.isLoaded()) return true;
    return false;
}

oboe::DataCallbackResult OboeAudioStream::onAudioReady(
    oboe::AudioStream* /*audioStream*/,
    void* audioData,
    int32_t numFrames
) {
    auto* out = static_cast<float*>(audioData);
    if (out == nullptr || numFrames <= 0) {
        return oboe::DataCallbackResult::Continue;
    }

    const int frames = static_cast<int>(numFrames);
    std::fill(out, out + frames * 2, 0.0f);

    if (!running_.load()) {
        return oboe::DataCallbackResult::Continue;
    }

    const int srInt = core_.getSampleRate() > 0 ? core_.getSampleRate() : 48000;
    const double sr = static_cast<double>(srInt);
    const float masterVol = core_.getMasterVolume();
    const double bendRatio = std::pow(2.0, static_cast<double>(core_.getPitchBend()) / 12.0);
    const float attackStep = 1.0f / std::max(1.0f, 0.003f * static_cast<float>(sr));
    const float releaseStep = 1.0f / std::max(1.0f, 0.045f * static_cast<float>(sr));

    if (static_cast<int>(synthScratch_.size()) < frames) {
        synthScratch_.resize(static_cast<size_t>(frames));
    }
    std::fill(synthScratch_.begin(), synthScratch_.begin() + frames, 0.0f);

    bool sfLoaded = false;
    for (int slot = 0; slot < tmt::core::kMaxLayers; ++slot) {
        const size_t slotIndex = static_cast<size_t>(slot);
        auto& loader = sfLoaders_[slotIndex];
        const float slotGain = layerVolume_[slotIndex].load();
        if (!layerEnabled_[slotIndex].load() || slotGain <= 0.0001f || !loader.isLoaded()) continue;
        sfLoaded = true;
        auto& scratch = sfScratch_[static_cast<size_t>(slot)];
        if (static_cast<int>(scratch.size()) < frames * 2) scratch.resize(static_cast<size_t>(frames) * 2);
        loader.renderSamples(scratch.data(), frames);
        const float pan = layerPan_[slotIndex].load();
        const float leftGain = slotGain * std::sqrt(0.5f * (1.0f - pan));
        const float rightGain = slotGain * std::sqrt(0.5f * (1.0f + pan));
        for (int i = 0; i < frames; ++i) {
            out[i * 2] += scratch[static_cast<size_t>(i * 2)] * leftGain;
            out[i * 2 + 1] += scratch[static_cast<size_t>(i * 2 + 1)] * rightGain;
        }
    }
    if (!sfLoaded) {
        // Oscilador simples fica apenas como fallback quando não há SoundFont.
        voices_.forEachActiveVoice([&](tmt::voices::SynthVoice& v) {
            if (v.layer < 0 || v.layer >= tmt::core::kMaxLayers) return;
            const size_t voiceSlot = static_cast<size_t>(v.layer);
            const float voiceGain = layerVolume_[voiceSlot].load();
            if (!layerEnabled_[voiceSlot].load() || voiceGain <= 0.0001f) return;
            if (v.releasing) {
                v.env -= releaseStep;
                if (v.env <= 0.0f) {
                    v.env = 0.0f;
                    v.active = false;
                    v.releasing = false;
                    return;
                }
            } else if (v.env < 1.0f) {
                v.env += attackStep;
                if (v.env > 1.0f) v.env = 1.0f;
            }

            const double freq = 440.0 * std::pow(2.0, (v.note - 69) / 12.0) * bendRatio;
            const double phaseInc = (kTwoPi * freq) / sr;
            for (int i = 0; i < frames; ++i) {
                const float wave = static_cast<float>(
                    0.70 * std::sin(v.phase) +
                    0.22 * std::sin(2.0 * v.phase) +
                    0.08 * std::sin(3.0 * v.phase)
                );
                v.phase += phaseInc;
                if (v.phase >= kTwoPi) v.phase -= kTwoPi;
                synthScratch_[i] += wave * v.velocity * v.env * voiceGain * 0.36f;
            }
        });
    }

    // Master com soft limiter para conter picos ao somar vários slots.
    const float ampGain = masterVol * 0.85f;
    for (int i = 0; i < frames; ++i) {
        if (sfLoaded) {
            out[i * 2] = std::tanh(out[i * 2] * ampGain);
            out[i * 2 + 1] = std::tanh(out[i * 2 + 1] * ampGain);
        } else {
            const float centered = std::tanh(synthScratch_[i] * ampGain * 0.70710678f);
            out[i * 2] = centered;
            out[i * 2 + 1] = centered;
        }
    }

    return oboe::DataCallbackResult::Continue;
}

} // namespace tmt::audio

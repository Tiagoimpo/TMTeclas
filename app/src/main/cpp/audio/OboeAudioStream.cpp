#include "OboeAudioStream.h"
#include <android/log.h>
#include <algorithm>
#include <cmath>
#include <vector>

#define LOG_TAG "TMTeclasAudio"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace tmt::audio {

namespace {
constexpr double kTwoPi = 6.28318530717958647692;

// Soft-knee limiter sem estado compartilhado, alocação ou sincronização.
// Mantém a região normal linear e comprime suavemente picos acima de -1.7 dBFS.
inline float softLimit(float sample) {
    if (!std::isfinite(sample)) return 0.0f;
    constexpr float knee = 0.82f;
    constexpr float range = 0.18f;
    const float magnitude = std::fabs(sample);
    if (magnitude <= knee) return sample;
    const float limited = knee + range * std::tanh((magnitude - knee) / range);
    return std::copysign(limited, sample);
}
} // namespace

bool OboeAudioStream::start() {
    std::lock_guard<std::mutex> lock(streamMutex_);
    if (stream_ != nullptr && running_.load()) return true;
    if (stream_ != nullptr) closeStreamLocked(false);
    return openStreamLocked();
}

bool OboeAudioStream::openStreamLocked() {
    if (stream_ != nullptr && running_.load()) return true;
    if (core_.getSampleRate() <= 0) core_.setSampleRate(48000);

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
        if (requestedOutputDeviceId_ != oboe::kUnspecified) {
            builder.setDeviceId(requestedOutputDeviceId_);
        }

        oboe::Result res = builder.openStream(stream_);
        if (res != oboe::Result::OK || stream_ == nullptr) {
            stream_.reset();
            return res;
        }
        if (requestedOutputDeviceId_ != oboe::kUnspecified &&
            stream_->getDeviceId() != requestedOutputDeviceId_) {
            LOGE("Rota solicitada %d, mas Oboe abriu deviceId %d",
                 requestedOutputDeviceId_, stream_->getDeviceId());
            stream_->close();
            stream_.reset();
            return oboe::Result::ErrorUnavailable;
        }

        const int sr = stream_->getSampleRate() > 0 ? stream_->getSampleRate() : 48000;
        core_.setSampleRate(sr);
        actualSampleRate_.store(sr, std::memory_order_release);
        actualSharingMode_.store(mode == oboe::SharingMode::Exclusive ? 1 : 0, std::memory_order_release);
        // Prepara buffers do reverb antes de iniciar o callback de tempo real.
        reverb_.setSampleRate(static_cast<float>(sr));
        const int32_t burst = stream_->getFramesPerBurst();
        if (burst > 0) stream_->setBufferSizeInFrames(burst * 2);
        const int32_t configuredFrames = stream_->getBufferSizeInFrames();
        actualBufferSizeInFrames_.store(std::max<int32_t>(0, configuredFrames), std::memory_order_release);
        const int32_t scratchFrames = std::max({256, burst * 2, configuredFrames, 2048});
        sfScratch_.resize(static_cast<size_t>(scratchFrames) * 2);
        synthScratch_.resize(static_cast<size_t>(scratchFrames));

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
    LOGI("OboeAudioStream ativo em %d Hz, deviceId=%d",
         core_.getSampleRate(), stream_->getDeviceId());

    // A nova rota pode usar outra taxa de amostragem. Recarrega os SF2
    // registrados para que o TinySoundFont acompanhe a taxa do novo stream.
    for (int layer = 0; layer < tmt::core::kMaxLayers; ++layer) {
        const std::string path = registry_.getPath(layer);
        if (!path.empty()) loadSoundFontSlot(layer, path);
    }
    return true;
}

void OboeAudioStream::closeStreamLocked(bool unloadSoundFonts) {
    running_.store(false);
    actualSampleRate_.store(0, std::memory_order_release);
    actualBufferSizeInFrames_.store(0, std::memory_order_release);
    actualSharingMode_.store(-1, std::memory_order_release);
    voices_.allNotesOff();

    // Solta as notas SoundFont antes da troca, sem perder o estado do pedal.
    for (int layer = 0; layer < tmt::core::kMaxLayers; ++layer) {
        const size_t index = static_cast<size_t>(layer);
        const bool sustainWasDown = layerSustainDown_[index].load(std::memory_order_relaxed);
        sfLoaders_[index].setSustain(false);
        for (int note = 0; note < 128; ++note) sfLoaders_[index].noteOff(note);
        sfLoaders_[index].setSustain(sustainWasDown);
    }

    if (stream_ != nullptr) {
        stream_->stop();
        stream_->close();
        stream_.reset();
    }
    if (unloadSoundFonts) {
        for (auto& loader : sfLoaders_) loader.unload();
    }
}

void OboeAudioStream::stop() {
    std::lock_guard<std::mutex> lock(streamMutex_);
    closeStreamLocked(true);
    LOGI("OboeAudioStream encerrado");
}

bool OboeAudioStream::setOutputDevice(int32_t deviceId) {
    std::lock_guard<std::mutex> lock(streamMutex_);
    if (deviceId == requestedOutputDeviceId_ && stream_ != nullptr && running_.load()) {
        return true;
    }
    const bool wasRunning = stream_ != nullptr && running_.load();
    if (stream_ != nullptr) closeStreamLocked(false);
    requestedOutputDeviceId_ = deviceId;
    if (!wasRunning) return true;
    if (openStreamLocked()) return true;

    // Se a rota sumiu entre a enumeração e a abertura, volta para a saída
    // padrão do Android. Os caminhos SF2 permanecem registrados para reload.
    LOGE("Falha ao abrir deviceId %d; retornando para a saída padrão", deviceId);
    requestedOutputDeviceId_ = oboe::kUnspecified;
    openStreamLocked();
    return false;
}

bool OboeAudioStream::isRunning() const {
    return running_.load(std::memory_order_acquire);
}

int OboeAudioStream::getActualSampleRate() const {
    return actualSampleRate_.load(std::memory_order_acquire);
}

int OboeAudioStream::getActualBufferSizeInFrames() const {
    return actualBufferSizeInFrames_.load(std::memory_order_acquire);
}

int OboeAudioStream::getActualSharingMode() const {
    return actualSharingMode_.load(std::memory_order_acquire);
}

void OboeAudioStream::setMasterVolume(float volume) {
    core_.setMasterVolume(volume);
}

float OboeAudioStream::getMasterVolume() const {
    return core_.getMasterVolume();
}

void OboeAudioStream::setPitchBend(float semitones) {
    for (int layer = 0; layer < tmt::core::kMaxLayers; ++layer) {
        setLayerPitchBend(layer, semitones);
    }
}

void OboeAudioStream::setSustain(bool down) {
    for (int layer = 0; layer < tmt::core::kMaxLayers; ++layer) {
        setLayerSustain(layer, down);
    }
}

void OboeAudioStream::setLayerPitchBend(int layer, float semitones) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers) return;
    const float normalized = std::max(-2.0f, std::min(2.0f, semitones));
    layerPitchBend_[static_cast<size_t>(layer)].store(normalized, std::memory_order_relaxed);
    const int wheel = static_cast<int>(std::lround(8192.0f + (normalized / 2.0f) * 8192.0f));
    sfLoaders_[static_cast<size_t>(layer)].setPitchBend(wheel);
}

void OboeAudioStream::setSecondKeyboardRelease(float seconds) {
    const float normalized = seconds <= 0.0f ? 0.0f : std::max(0.05f, std::min(5.0f, seconds));
    secondKeyboardReleaseSeconds_.store(normalized > 0.0f ? normalized : 0.045f, std::memory_order_relaxed);
    // O loader é independente por layer; nunca propagar aos SOM 01–08 ou preview.
    sfLoaders_[8].setReleaseTime(normalized);
}

void OboeAudioStream::setLayerSustain(int layer, bool down) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers) return;
    layerSustainDown_[static_cast<size_t>(layer)].store(down, std::memory_order_relaxed);
    sfLoaders_[static_cast<size_t>(layer)].setSustain(down);
    if (!down) voices_.releaseSustainedNotes(layer);
}

void OboeAudioStream::setReverbMix(float mix) {
    // O callback aplica o parâmetro; evita escrita concorrente no DSP.
    core_.setReverbMix(mix);
}

void OboeAudioStream::setEq(float bassDb, float midDb, float trebleDb) {
    eqBass_.store(std::max(-18.0f, std::min(18.0f, bassDb)), std::memory_order_relaxed);
    eqMid_.store(std::max(-18.0f, std::min(18.0f, midDb)), std::memory_order_relaxed);
    eqTreble_.store(std::max(-18.0f, std::min(18.0f, trebleDb)), std::memory_order_relaxed);
    // Coeficientes são atualizados somente pelo callback, evitando data race.
    eqRevision_.fetch_add(1, std::memory_order_release);
}

void OboeAudioStream::triggerDrum(int midiNote, float velocity) {
    if (midiNote < 0 || midiNote > 127 || velocity <= 0.0f) return;
    for (auto& voice : drumVoices_) {
        int expected = 0;
        if (!voice.state.compare_exchange_strong(expected, 1, std::memory_order_acq_rel)) continue;
        voice.note.store(midiNote, std::memory_order_relaxed);
        voice.velocity.store(std::max(0.0f, std::min(1.0f, velocity)), std::memory_order_relaxed);
        voice.phase.store(0.0f, std::memory_order_relaxed);
        voice.ageSeconds.store(0.0f, std::memory_order_relaxed);
        voice.noiseState.store(0x9E3779B9u ^ static_cast<uint32_t>(midiNote * 2654435761u), std::memory_order_relaxed);
        voice.state.store(2, std::memory_order_release);
        return;
    }
    // Se todas as vozes estiverem ocupadas, descarta o novo golpe sem bloquear o áudio.
}

void OboeAudioStream::renderDrumFallback(float* stereoOut, int frames, float sampleRate, float masterVolume) {
    const auto config = core_.getLayerConfig(tmt::core::kDrumsArrangerLayer);
    if (!config.enabled || sampleRate <= 0.0f) return;
    const float left = std::sqrt(0.5f * (1.0f - std::max(-1.0f, std::min(1.0f, config.pan)))) *
        config.gain * masterVolume * 0.42f;
    const float right = std::sqrt(0.5f * (1.0f + std::max(-1.0f, std::min(1.0f, config.pan)))) *
        config.gain * masterVolume * 0.42f;

    for (auto& voice : drumVoices_) {
        if (voice.state.load(std::memory_order_acquire) != 2) continue;
        const int note = voice.note.load(std::memory_order_relaxed);
        const float velocity = voice.velocity.load(std::memory_order_relaxed);
        float phase = voice.phase.load(std::memory_order_relaxed);
        float age = voice.ageSeconds.load(std::memory_order_relaxed);
        uint32_t noise = voice.noiseState.load(std::memory_order_relaxed);
        const float decay = (note == 42 ? 58.0f : note == 46 ? 17.0f :
            note == 49 ? 4.5f : note == 51 ? 8.0f :
            note == 38 || note == 40 || note == 37 ? 19.0f :
            note == 45 || note == 47 || note == 50 ? 9.0f : 8.5f);

        bool finished = false;
        for (int i = 0; i < frames; ++i) {
            const float envelope = std::exp(-age * decay);
            if (envelope < 0.0012f) {
                finished = true;
                break;
            }

            noise = noise * 1664525u + 1013904223u;
            const float white = (static_cast<float>(noise >> 8) / 8388607.5f) - 1.0f;
            float sample = 0.0f;
            if (note == 36) { // bumbo: queda rápida de afinação
                const float frequency = 43.0f + 62.0f * std::exp(-age * 25.0f);
                sample = std::sin(phase) * envelope;
                phase += static_cast<float>(kTwoPi) * frequency / sampleRate;
            } else if (note == 38 || note == 40 || note == 37) { // caixa / aro
                sample = (white * 0.78f + std::sin(phase) * 0.22f) * envelope;
                phase += static_cast<float>(kTwoPi) * 185.0f / sampleRate;
            } else if (note == 42 || note == 46 || note == 49 || note == 51 || note == 82) { // pratos / chimbal / shaker
                const float metallic = std::sin(phase * 2.71f) * 0.12f;
                sample = (white * 0.88f + metallic) * envelope;
                phase += static_cast<float>(kTwoPi) * (note == 51 ? 6200.0f : 8400.0f) / sampleRate;
            } else { // tons
                const float baseFrequency = note == 45 ? 150.0f : note == 47 ? 125.0f : 105.0f;
                const float frequency = baseFrequency * (0.78f + 0.22f * std::exp(-age * 7.0f));
                sample = std::sin(phase) * envelope;
                phase += static_cast<float>(kTwoPi) * frequency / sampleRate;
            }

            const float value = sample * velocity;
            stereoOut[i * 2] += value * left;
            stereoOut[i * 2 + 1] += value * right;
            age += 1.0f / sampleRate;
            if (phase >= static_cast<float>(kTwoPi)) phase = std::fmod(phase, static_cast<float>(kTwoPi));
        }

        if (finished) {
            voice.state.store(0, std::memory_order_release);
        } else {
            voice.phase.store(phase, std::memory_order_relaxed);
            voice.ageSeconds.store(age, std::memory_order_relaxed);
            voice.noiseState.store(noise, std::memory_order_relaxed);
        }
    }
}

void OboeAudioStream::noteOn(int midiNote, float velocity, int layer) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers) return;
    const auto config = core_.getLayerConfig(layer);
    if (!config.enabled) return;

    // Bateria interna sem SF2: sons percussivos sintetizados, independentes dos canais principais.
    if (layer == tmt::core::kDrumsArrangerLayer &&
        !sfLoaders_[static_cast<size_t>(layer)].isLoaded()) {
        triggerDrum(midiNote, velocity);
        return;
    }

    const int soundingNote = midiNote + config.transpose;
    voices_.noteOn(midiNote, velocity, layer, soundingNote);
    sfLoaders_[static_cast<size_t>(layer)].noteOn(midiNote + config.transpose, velocity);
}

void OboeAudioStream::noteOff(int midiNote, int layer) {
    if (layer >= 0 && layer < tmt::core::kMaxLayers) {
        const auto cfg = core_.getLayerConfig(layer);
        const auto index = static_cast<size_t>(layer);
        voices_.noteOff(midiNote, layerSustainDown_[index].load(std::memory_order_relaxed), layer);
        sfLoaders_[index].noteOff(midiNote + cfg.transpose);
        return;
    }
    for (int index = 0; index < tmt::core::kMaxLayers; ++index) {
        const auto cfg = core_.getLayerConfig(index);
        const auto slot = static_cast<size_t>(index);
        voices_.noteOff(midiNote, layerSustainDown_[slot].load(std::memory_order_relaxed), index);
        sfLoaders_[slot].noteOff(midiNote + cfg.transpose);
    }
}


void OboeAudioStream::setLayerEnabled(int layer, bool enabled) {
    auto cfg = core_.getLayerConfig(layer);
    cfg.enabled = enabled;
    core_.setLayerConfig(layer, cfg);
}

void OboeAudioStream::setLayerVolume(int layer, float volume) {
    auto cfg = core_.getLayerConfig(layer);
    cfg.gain = volume;
    core_.setLayerConfig(layer, cfg);
}

void OboeAudioStream::setLayerPan(int layer, float pan) {
    auto cfg = core_.getLayerConfig(layer);
    cfg.pan = pan;
    core_.setLayerConfig(layer, cfg);
}

void OboeAudioStream::setLayerTranspose(int layer, int semitones) {
    auto cfg = core_.getLayerConfig(layer);
    cfg.transpose = semitones;
    core_.setLayerConfig(layer, cfg);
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

void OboeAudioStream::setPreset(int bank, int preset, int layer) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers) return;
    sfLoaders_[static_cast<size_t>(layer)].setPreset(bank, preset);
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
    const float attackStep = 1.0f / std::max(1.0f, 0.003f * static_cast<float>(sr));
    const float defaultReleaseStep = 1.0f / std::max(1.0f, 0.045f * static_cast<float>(sr));

    // A callback de áudio não pode alocar memória. Se o backend entregar
    // um bloco maior que o reservado em start(), mantemos a saída em silêncio
    // neste bloco em vez de redimensionar vetores no thread de tempo real.
    if (synthScratch_.size() < static_cast<size_t>(frames) ||
        sfScratch_.size() < static_cast<size_t>(frames) * 2) {
        return oboe::DataCallbackResult::Continue;
    }
    std::fill(synthScratch_.begin(), synthScratch_.begin() + frames, 0.0f);

    const uint64_t eqRevision = eqRevision_.load(std::memory_order_acquire);
    if (eqRevision != appliedEqRevision_ || eqConfiguredSampleRate_ != srInt) {
        eq_.configure(static_cast<float>(srInt),
            eqBass_.load(std::memory_order_relaxed),
            eqMid_.load(std::memory_order_relaxed),
            eqTreble_.load(std::memory_order_relaxed));
        appliedEqRevision_ = eqRevision;
        eqConfiguredSampleRate_ = srInt;
    }
    reverb_.setMix(core_.getReverbMix());

    for (int layer = 0; layer < tmt::core::kMaxLayers; ++layer) {
        const auto cfg = core_.getLayerConfig(layer);
        auto& loader = sfLoaders_[static_cast<size_t>(layer)];
        if (!cfg.enabled || !loader.isLoaded()) continue;
        std::fill(sfScratch_.begin(), sfScratch_.begin() + frames * 2, 0.0f);
        loader.renderSamples(sfScratch_.data(), frames);
        const float pan = std::max(-1.0f, std::min(1.0f, cfg.pan));
        const float left = std::sqrt(0.5f * (1.0f - pan)) * cfg.gain * masterVol * 0.85f;
        const float right = std::sqrt(0.5f * (1.0f + pan)) * cfg.gain * masterVol * 0.85f;
        for (int i = 0; i < frames; ++i) { out[i*2] += sfScratch_[i*2] * left; out[i*2+1] += sfScratch_[i*2+1] * right; }
    }
    // Kit percussivo interno usado quando a pista de bateria não tem SoundFont.
    if (!sfLoaders_[static_cast<size_t>(tmt::core::kDrumsArrangerLayer)].isLoaded()) {
        renderDrumFallback(out, frames, static_cast<float>(sr), masterVol);
    }

    voices_.forEachActiveVoice([&](tmt::voices::SynthVoice& v) {
        if (v.layer < 0 || v.layer >= tmt::core::kMaxLayers) return;
        const auto cfg = core_.getLayerConfig(v.layer);
        if (!cfg.enabled || sfLoaders_[static_cast<size_t>(v.layer)].isLoaded()) return;
        if (v.releasing) {
            const float releaseSeconds = v.layer == 8
                ? secondKeyboardReleaseSeconds_.load(std::memory_order_relaxed)
                : 0.045f;
            const float releaseStep = v.layer == 8
                ? 1.0f / std::max(1.0f, releaseSeconds * static_cast<float>(sr))
                : defaultReleaseStep;
            v.env -= releaseStep;
            if (v.env <= 0.0f) { v.env = 0.0f; v.active = false; v.releasing = false; return; }
        }
        else if (v.env < 1.0f) { v.env += attackStep; if (v.env > 1.0f) v.env = 1.0f; }
        const float layerBend = layerPitchBend_[static_cast<size_t>(v.layer)].load(std::memory_order_relaxed);
        const double bendRatio = std::pow(2.0, static_cast<double>(layerBend) / 12.0);
        const double freq = 440.0 * std::pow(2.0, (v.soundingNote - 69) / 12.0) * bendRatio;
        const double phaseInc = (kTwoPi * freq) / sr;
        const float pan = std::max(-1.0f, std::min(1.0f, cfg.pan));
        const float left = std::sqrt(0.5f * (1.0f-pan)) * cfg.gain * masterVol * 0.85f;
        const float right = std::sqrt(0.5f * (1.0f+pan)) * cfg.gain * masterVol * 0.85f;
        for (int i=0;i<frames;++i) { const float wave=static_cast<float>(0.70*std::sin(v.phase)+0.22*std::sin(2.0*v.phase)+0.08*std::sin(3.0*v.phase)); v.phase+=phaseInc; if(v.phase>=kTwoPi)v.phase-=kTwoPi; const float sample=wave*v.velocity*v.env*0.36f; out[i*2]+=sample*left; out[i*2+1]+=sample*right; }
    });

    // Efeitos globais aplicados após somar todos os layers.
    for (int i = 0; i < frames; ++i) {
        float wetL = 0.0f;
        float wetR = 0.0f;
        reverb_.processStereo(out[i * 2], out[i * 2 + 1], wetL, wetR);
        eq_.processStereo(wetL, wetR);
        // Limiter estéreo no master: impede clipping quando vários SLOTs,
        // bateria e efeitos somam picos simultâneos.
        out[i * 2] = softLimit(wetL);
        out[i * 2 + 1] = softLimit(wetR);
    }

    return oboe::DataCallbackResult::Continue;
}

} // namespace tmt::audio

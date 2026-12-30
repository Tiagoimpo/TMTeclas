#include "OboeAudioStream.h"
#include <android/log.h>
#include <algorithm>
#include <cmath>
#include <vector>
#include <chrono>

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
        if (burst > 0) stream_->setBufferSizeInFrames(burst * requestedBufferBursts_.load(std::memory_order_acquire));
        const int32_t configuredFrames = stream_->getBufferSizeInFrames();
        actualBufferSizeInFrames_.store(std::max<int32_t>(0, configuredFrames), std::memory_order_release);
        // Reserva ampla fora do callback para absorver variações de tamanho do Oboe.
        // 8192 frames representam ~170 ms em 48 kHz e custam pouca RAM (buffers float).
        const int32_t scratchFrames = std::max({8192, burst * 4, configuredFrames * 2, 2048});
        sfScratch_.resize(static_cast<size_t>(scratchFrames) * 2);
        fxScratch_.resize(static_cast<size_t>(scratchFrames) * 2);
        for (auto& smoother : layerFxSendSmoothers_) { smoother.setSampleRate(static_cast<float>(sr)); smoother.snap(0.25f); }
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
    running_.store(false, std::memory_order_release);
    actualSampleRate_.store(0, std::memory_order_release);
    actualBufferSizeInFrames_.store(0, std::memory_order_release);
    actualSharingMode_.store(-1, std::memory_order_release);

    // Primeiro encerra o callback; só depois toca no estado exclusivo do áudio.
    if (stream_ != nullptr) {
        stream_->stop();
        stream_->close();
        stream_.reset();
    }
    voices_.allNotesOff();
    for (int layer = 0; layer < tmt::core::kMaxLayers; ++layer) {
        const size_t index = static_cast<size_t>(layer);
        const bool sustainWasDown = layerSustainDown_[index].load(std::memory_order_relaxed);
        sfLoaders_[index].setSustain(false);
        for (int note = 0; note < 128; ++note) sfLoaders_[index].noteOff(note);
        sfLoaders_[index].setSustain(sustainWasDown);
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

void OboeAudioStream::setBufferBursts(int bursts) {
    const int safeBursts = std::clamp(bursts, 1, 8);
    std::lock_guard<std::mutex> lock(streamMutex_);
    requestedBufferBursts_.store(safeBursts, std::memory_order_release);
    if (stream_ != nullptr && running_.load()) {
        const int32_t burst = stream_->getFramesPerBurst();
        if (burst > 0) {
            stream_->setBufferSizeInFrames(burst * safeBursts);
            actualBufferSizeInFrames_.store(stream_->getBufferSizeInFrames(), std::memory_order_release);
        }
    }
}

void OboeAudioStream::setMasterVolume(float volume) {
    core_.setMasterVolume(volume);
}

float OboeAudioStream::getMasterVolume() const {
    return core_.getMasterVolume();
}

void OboeAudioStream::setPitchBend(float semitones) {
    for (int layer = 0; layer < tmt::core::kMaxLayers; ++layer) setLayerPitchBend(layer, semitones);
}

void OboeAudioStream::setSustain(bool down) {
    for (int layer = 0; layer < tmt::core::kMaxLayers; ++layer) setLayerSustain(layer, down);
}

void OboeAudioStream::setLayerPitchBend(int layer, float semitones) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers) return;
    AudioCommand command;
    command.type = CommandType::PitchBend;
    command.layer = layer;
    command.value = std::clamp(semitones, -2.0f, 2.0f);
    enqueueCommand(command);
}

void OboeAudioStream::setSecondKeyboardRelease(float seconds) {
    const float normalized = seconds <= 0.0f ? 0.0f : std::clamp(seconds, 0.05f, 5.0f);
    secondKeyboardReleaseSeconds_.store(normalized > 0.0f ? normalized : 0.045f, std::memory_order_relaxed);
    AudioCommand command;
    command.type = CommandType::ReleaseTime;
    command.layer = 8;
    command.value = normalized;
    enqueueCommand(command);
}

void OboeAudioStream::setLayerSustain(int layer, bool down) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers) return;
    AudioCommand command;
    command.type = CommandType::Sustain;
    command.layer = layer;
    command.data = down ? 1 : 0;
    enqueueCommand(command);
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
    if (midiNote < 0 || midiNote > 127 || layer < 0 || layer >= tmt::core::kMaxLayers) return;
    if (velocity <= 0.001f) {
        noteOff(midiNote, layer);
        return;
    }
    AudioCommand command;
    command.type = CommandType::NoteOn;
    command.note = midiNote;
    command.layer = layer;
    command.value = std::clamp(velocity, 0.0f, 1.0f);
    enqueueCommand(command);
}

void OboeAudioStream::noteOff(int midiNote, int layer) {
    if (midiNote < 0 || midiNote > 127 || (layer < 0 ? layer != -1 : layer >= tmt::core::kMaxLayers)) return;
    AudioCommand command;
    command.type = CommandType::NoteOff;
    command.note = midiNote;
    command.layer = layer;
    enqueueCommand(command);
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

void OboeAudioStream::setLayerFxSend(int layer, float send) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers) return;
    auto cfg = core_.getLayerConfig(layer);
    cfg.reverbSend = std::clamp(send, 0.0f, 1.0f);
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
    auto& loader = sfLoaders_[static_cast<size_t>(slotIndex)];
    if (path.empty()) {
        loader.unload();
        registry_.registerPath(slotIndex, "");
        return true;
    }
    const auto loadStart = std::chrono::steady_clock::now();
    float sr = static_cast<float>(core_.getSampleRate());
    if (sr <= 0.0f) sr = 48000.0f;
    const bool ok = loader.loadSoundFont(path, sr);
    const auto elapsed = std::chrono::duration_cast<std::chrono::milliseconds>(
        std::chrono::steady_clock::now() - loadStart).count();
    LOGI("slot=%d engine_swap_ms=%lld path=%s", slotIndex + 1, static_cast<long long>(elapsed), path.c_str());
    if (!ok) {
        LOGE("Falha ao carregar SoundFont em '%s'; mantendo o timbre anterior", path.c_str());
        return false;
    }
    registry_.registerPath(slotIndex, path);
    return true;
}

bool OboeAudioStream::setPreset(int bank, int preset, int layer) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers || bank < 0 || bank > 65535 || preset < 0 || preset > 127) return false;
    AudioCommand command;
    command.type = CommandType::Preset;
    command.layer = layer;
    command.note = preset;
    command.data = bank;
    return enqueueCommand(command);
}

tmt::sf::SoundFontPresetDiagnostics OboeAudioStream::layerPresetDiagnostics(int slotIndex) const noexcept {
    if (slotIndex < 0 || slotIndex >= tmt::core::kMaxLayers) return {};
    return sfLoaders_[static_cast<size_t>(slotIndex)].presetDiagnostics();
}

tmt::sf::SoundFontLoadDiagnostics OboeAudioStream::soundFontLoadDiagnostics(int slotIndex) const {
    if (slotIndex < 0 || slotIndex >= tmt::core::kMaxLayers) return {};
    return sfLoaders_[static_cast<size_t>(slotIndex)].lastLoadDiagnostics();
}

int OboeAudioStream::layerSoundFontActiveVoiceCount(int slotIndex) const noexcept {
    if (slotIndex < 0 || slotIndex >= tmt::core::kMaxLayers) return 0;
    return sfLoaders_[static_cast<size_t>(slotIndex)].activeVoiceCount();
}
int OboeAudioStream::layerSoundFontMaxVoiceCount(int slotIndex) const noexcept {
    if (slotIndex < 0 || slotIndex >= tmt::core::kMaxLayers) return 0;
    return sfLoaders_[static_cast<size_t>(slotIndex)].maxVoiceCount();
}
uint64_t OboeAudioStream::layerSoundFontVoiceStealCount(int slotIndex) const noexcept {
    if (slotIndex < 0 || slotIndex >= tmt::core::kMaxLayers) return 0;
    return sfLoaders_[static_cast<size_t>(slotIndex)].voiceStealCount();
}
uint64_t OboeAudioStream::layerSoundFontVoiceDropCount(int slotIndex) const noexcept {
    if (slotIndex < 0 || slotIndex >= tmt::core::kMaxLayers) return 0;
    return sfLoaders_[static_cast<size_t>(slotIndex)].voiceDropCount();
}

int OboeAudioStream::mainPartsSoundFontActiveVoiceCount() const noexcept {
    int total = 0;
    for (int part = 0; part < 8; ++part) {
        total += sfLoaders_[static_cast<size_t>(part)].activeVoiceCount();
    }
    return total;
}

bool OboeAudioStream::isSoundFontLoaded() const {
    for (const auto& loader : sfLoaders_) if (loader.isLoaded()) return true;
    return false;
}

bool OboeAudioStream::isSoundFontLoaded(int slotIndex) const {
    if (slotIndex < 0 || slotIndex >= tmt::core::kMaxLayers) return false;
    return sfLoaders_[static_cast<size_t>(slotIndex)].isLoaded();
}

bool OboeAudioStream::enqueueCommand(const AudioCommand& command) noexcept {
    if (commandQueue_.push(command)) return true;
    commandOverflowCount_.fetch_add(1, std::memory_order_relaxed);
    // Perder Note Off/Sustain up nunca pode deixar uma nota presa: silencia tudo no próximo callback.
    emergencyPanic_.store(true, std::memory_order_release);
    return false;
}

void OboeAudioStream::applyPanic() noexcept {
    voices_.allNotesOff();
    for (int layer = 0; layer < tmt::core::kMaxLayers; ++layer) {
        const size_t index = static_cast<size_t>(layer);
        layerSustainDown_[index].store(false, std::memory_order_relaxed);
        auto& loader = sfLoaders_[index];
        loader.setSustain(false);
        for (int note = 0; note < 128; ++note) loader.noteOff(note);
    }
    for (auto& voice : drumVoices_) voice.state.store(0, std::memory_order_release);
}

void OboeAudioStream::processPendingCommands() noexcept {
    // Overflow invalida os comandos pendentes: descarte-os antes do PANIC para
    // que um Note On antigo não seja reproduzido depois da limpeza.
    if (emergencyPanic_.exchange(false, std::memory_order_acq_rel)) {
        AudioCommand staleCommand;
        while (commandQueue_.pop(staleCommand)) {}
        applyPanic();
        return;
    }

    // Limita o trabalho de controle por callback. Uma fila continuamente
    // alimentada não pode monopolizar o orçamento de tempo real do áudio.
    constexpr int kMaxCommandsPerCallback = 128;
    AudioCommand command;
    for (int processed = 0; processed < kMaxCommandsPerCallback && commandQueue_.pop(command); ++processed) {
        switch (command.type) {
            case CommandType::NoteOn: {
                const auto config = core_.getLayerConfig(command.layer);
                if (!config.enabled || command.value <= 0.001f) break;
                auto& loader = sfLoaders_[static_cast<size_t>(command.layer)];
                if (command.layer == tmt::core::kDrumsArrangerLayer && !loader.isLoaded()) {
                    triggerDrum(command.note, command.value);
                    break;
                }
                const int soundingNote = command.note + config.transpose;
                voices_.noteOn(command.note, command.value, command.layer, soundingNote);
                loader.noteOn(soundingNote, command.value);
                break;
            }
            case CommandType::NoteOff: {
                const int first = command.layer < 0 ? 0 : command.layer;
                const int last = command.layer < 0 ? tmt::core::kMaxLayers : command.layer + 1;
                for (int layer = first; layer < last; ++layer) {
                    const auto config = core_.getLayerConfig(layer);
                    const size_t index = static_cast<size_t>(layer);
                    voices_.noteOff(command.note, layerSustainDown_[index].load(std::memory_order_relaxed), layer);
                    sfLoaders_[index].noteOff(command.note + config.transpose);
                }
                break;
            }
            case CommandType::Sustain: {
                const int first = command.layer < 0 ? 0 : command.layer;
                const int last = command.layer < 0 ? tmt::core::kMaxLayers : command.layer + 1;
                const bool down = command.data != 0;
                for (int layer = first; layer < last; ++layer) {
                    const size_t index = static_cast<size_t>(layer);
                    layerSustainDown_[index].store(down, std::memory_order_relaxed);
                    sfLoaders_[index].setSustain(down);
                    if (!down) voices_.releaseSustainedNotes(layer);
                }
                break;
            }
            case CommandType::PitchBend: {
                const int first = command.layer < 0 ? 0 : command.layer;
                const int last = command.layer < 0 ? tmt::core::kMaxLayers : command.layer + 1;
                const float semitones = std::clamp(command.value, -2.0f, 2.0f);
                for (int layer = first; layer < last; ++layer) {
                    layerPitchBend_[static_cast<size_t>(layer)].store(semitones, std::memory_order_relaxed);
                    const int wheel = static_cast<int>(std::lround(8192.0f + (semitones / 2.0f) * 8192.0f));
                    sfLoaders_[static_cast<size_t>(layer)].setPitchBend(wheel);
                }
                break;
            }
            case CommandType::Preset: {
                // Failure is published atomically by SoundFontLoader; do not
                // silently replace an unavailable Bank/Program with piano.
                sfLoaders_[static_cast<size_t>(command.layer)].setPreset(command.data, command.note);
                break;
            }
            case CommandType::ReleaseTime:
                sfLoaders_[static_cast<size_t>(command.layer)].setReleaseTime(command.value);
                break;
            case CommandType::Panic:
                applyPanic();
                break;
        }
    }

    // Se a fila saturar durante o processamento, limpa também o restante da
    // fila e aplica o PANIC por último, evitando reativar notas antigas.
    if (emergencyPanic_.exchange(false, std::memory_order_acq_rel)) {
        AudioCommand staleCommand;
        while (commandQueue_.pop(staleCommand)) {}
        applyPanic();
    }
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

    if (!running_.load(std::memory_order_acquire)) {
        return oboe::DataCallbackResult::Continue;
    }

    processPendingCommands();

    const int srInt = core_.getSampleRate() > 0 ? core_.getSampleRate() : 48000;
    const double sr = static_cast<double>(srInt);
    const float masterVol = core_.getMasterVolume();
    const float attackStep = 1.0f / std::max(1.0f, 0.003f * static_cast<float>(sr));
    const float defaultReleaseStep = 1.0f / std::max(1.0f, 0.045f * static_cast<float>(sr));

    // A callback de áudio não pode alocar memória. Se o backend entregar
    // um bloco maior que o reservado em start(), mantemos a saída em silêncio
    // neste bloco em vez de redimensionar vetores no thread de tempo real.
    if (synthScratch_.size() < static_cast<size_t>(frames) ||
        sfScratch_.size() < static_cast<size_t>(frames) * 2 ||
        fxScratch_.size() < static_cast<size_t>(frames) * 2) {
        oversizedCallbackCount_.fetch_add(1, std::memory_order_relaxed);
        return oboe::DataCallbackResult::Continue;
    }
    std::fill(synthScratch_.begin(), synthScratch_.begin() + frames, 0.0f);
    std::fill(fxScratch_.begin(), fxScratch_.begin() + frames * 2, 0.0f);
    std::array<float, tmt::core::kMaxLayers> layerFxSend{};
    for (int layer = 0; layer < tmt::core::kMaxLayers; ++layer) {
        const auto cfg = core_.getLayerConfig(layer);
        auto& smoother = layerFxSendSmoothers_[static_cast<size_t>(layer)];
        smoother.setTarget(cfg.reverbSend);
        layerFxSend[static_cast<size_t>(layer)] = smoother.next();
    }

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
        const float send = layerFxSend[static_cast<size_t>(layer)];
        for (int i = 0; i < frames; ++i) {
            const float l = sfScratch_[i*2], r = sfScratch_[i*2+1];
            out[i*2] += l * left; out[i*2+1] += r * right;
            fxScratch_[i*2] += l * left * send; fxScratch_[i*2+1] += r * right * send;
        }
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
            if (v.env <= 0.0f) { voices_.deactivate(v); return; }
        }
        else if (v.env < 1.0f) { v.env += attackStep; if (v.env > 1.0f) v.env = 1.0f; }
        const float layerBend = layerPitchBend_[static_cast<size_t>(v.layer)].load(std::memory_order_relaxed);
        const double bendRatio = std::pow(2.0, static_cast<double>(layerBend) / 12.0);
        const double freq = 440.0 * std::pow(2.0, (v.soundingNote - 69) / 12.0) * bendRatio;
        const double phaseInc = (kTwoPi * freq) / sr;
        const float pan = std::max(-1.0f, std::min(1.0f, cfg.pan));
        const float left = std::sqrt(0.5f * (1.0f-pan)) * cfg.gain * masterVol * 0.85f;
        const float right = std::sqrt(0.5f * (1.0f+pan)) * cfg.gain * masterVol * 0.85f;
        const float send = layerFxSend[static_cast<size_t>(v.layer)];
        for (int i=0;i<frames;++i) { const float wave=static_cast<float>(0.70*std::sin(v.phase)+0.22*std::sin(2.0*v.phase)+0.08*std::sin(3.0*v.phase)); v.phase+=phaseInc; if(v.phase>=kTwoPi)v.phase-=kTwoPi; const float sample=wave*v.velocity*v.env*0.36f; const float l=sample*left, r=sample*right; out[i*2]+=l; out[i*2+1]+=r; fxScratch_[i*2]+=l*send; fxScratch_[i*2+1]+=r*send; }
    });

    // Reverb recebe somente o bus enviado por cada layer; o sinal dry permanece intacto.
    // O mix global controla a proporção dry/wet dentro do retorno do efeito.
    for (int i = 0; i < frames; ++i) {
        float wetL = 0.0f, wetR = 0.0f;
        reverb_.processStereo(fxScratch_[i * 2], fxScratch_[i * 2 + 1], wetL, wetR);
        out[i * 2] += wetL;
        out[i * 2 + 1] += wetR;
        eq_.processStereo(out[i * 2], out[i * 2 + 1]);
        out[i * 2] = softLimit(out[i * 2]);
        out[i * 2 + 1] = softLimit(out[i * 2 + 1]);
    }

    return oboe::DataCallbackResult::Continue;
}

} // namespace tmt::audio

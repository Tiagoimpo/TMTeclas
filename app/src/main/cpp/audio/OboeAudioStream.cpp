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
        layerEnabled_[index].store(false);
        layerVolume_[index].store(0.0f);
        layerPan_[index].store(0.0f);
        layerTranspose_[index].store(0);
        for (auto& note : transposedNotes_[index]) note.store(0);
    }
}

namespace {
constexpr int kMaxCallbackFrames = 8192;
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
        // Capacidade fixa alocada antes da callback; nunca redimensionar no tempo real.
        for (auto& scratch : sfScratch_) {
            scratch.resize(static_cast<size_t>(kMaxCallbackFrames) * 2);
        }
        synthScratch_.resize(static_cast<size_t>(kMaxCallbackFrames));
        independentScratch_.resize(static_cast<size_t>(kMaxCallbackFrames) * 2);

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
    // Encerra a callback antes de alterar/destruir qualquer estado de áudio.
    if (stream_ != nullptr) {
        stream_->stop();
        stream_->close();
        stream_.reset();
    }
    voices_.allNotesOff();
    midiQueueOverflow_.store(false, std::memory_order_relaxed);
    MidiEvent pending;
    while (midiQueue_.tryPop(pending)) {}
    for (auto& loader : sfLoaders_) loader.unload();
    independentLoader_.unload();
    for (auto& note : independentTransposedNotes_) note.store(0);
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
    const size_t index = static_cast<size_t>(slot);
    layerEnabled_[index].store(enabled);
    if (!enabled) {
        // Evita que notas sustentadas fiquem congeladas e reapareçam ao reativar o slot.
        sfLoaders_[index].allNotesOff();
        for (auto& note : transposedNotes_[index]) {
            note.store(0);
        }
    }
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
        enqueueMidiEvent(MidiEvent{MidiEventType::ReleaseSustain});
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

bool OboeAudioStream::enqueueMidiEvent(const MidiEvent& event) {
    if (midiQueue_.tryPush(event)) return true;
    // Overflow não bloqueia a thread produtora; o áudio limpa as vozes
    // fallback no próximo bloco para evitar notas presas.
    midiQueueOverflow_.store(true, std::memory_order_release);
    return false;
}

void OboeAudioStream::noteOn(int midiNote, float velocity, int layer) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers || midiNote < 0 || midiNote > 127) return;
    const size_t index = static_cast<size_t>(layer);
    if (!layerEnabled_[index].load()) return;
    auto& loader = sfLoaders_[index];
    // Slot sem SF2 atribuído é realmente silencioso: nunca cria voz de fallback.
    if (!loader.isLoaded()) return;
    const int transposed = midiNote + layerTranspose_[index].load();
    if (transposed < 0 || transposed > 127) return;
    transposedNotes_[index][static_cast<size_t>(midiNote)].store(transposed + 1);
    loader.noteOn(transposed, velocity);
}

void OboeAudioStream::noteOff(int midiNote, int layer) {
    if (layer < 0 || layer >= tmt::core::kMaxLayers || midiNote < 0 || midiNote > 127) return;
    const size_t index = static_cast<size_t>(layer);
    const int mapped = transposedNotes_[index][static_cast<size_t>(midiNote)].exchange(0);
    if (mapped <= 0) return;
    const int transposed = mapped - 1;
    if (transposed < 0 || transposed > 127) return;
    auto& loader = sfLoaders_[index];
    if (loader.isLoaded()) loader.noteOff(transposed);
}

void OboeAudioStream::allNotesOff() {
    enqueueMidiEvent(MidiEvent{MidiEventType::AllNotesOff});
    for (int slot = 0; slot < tmt::core::kMaxLayers; ++slot) {
        const size_t index = static_cast<size_t>(slot);
        for (int note = 0; note < 128; ++note) {
            const int mapped = transposedNotes_[index][static_cast<size_t>(note)].exchange(0);
            if (mapped > 0 && sfLoaders_[index].isLoaded()) {
                sfLoaders_[index].noteOff(mapped - 1);
            }
        }
    }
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

bool OboeAudioStream::isLayerSoundLoaded(int slotIndex) const {
    if (slotIndex < 0 || slotIndex >= tmt::core::kMaxLayers) return false;
    return sfLoaders_[static_cast<size_t>(slotIndex)].isLoaded();
}

bool OboeAudioStream::loadIndependentSoundFont(const std::string& path) {
    independentAllNotesOff();
    if (path.empty()) { independentLoader_.unload(); return true; }
    const float sr = core_.getSampleRate() > 0 ? static_cast<float>(core_.getSampleRate()) : 48000.0f;
    return independentLoader_.loadSoundFont(path, sr);
}

bool OboeAudioStream::isIndependentSoundFontLoaded() const { return independentLoader_.isLoaded(); }
void OboeAudioStream::setIndependentPreset(int bank, int preset) { independentLoader_.setPreset(bank, preset); }
void OboeAudioStream::setIndependentVolume(float volume) { independentVolume_.store(std::max(0.0f, std::min(1.0f, volume))); }
void OboeAudioStream::setIndependentTranspose(int semitones) { independentTranspose_.store(std::max(-24, std::min(24, semitones))); }
void OboeAudioStream::independentNoteOn(int midiNote, float velocity) {
    if (midiNote < 0 || midiNote > 127 || !independentLoader_.isLoaded()) return;
    const int transposed = midiNote + independentTranspose_.load();
    if (transposed < 0 || transposed > 127) return;
    independentTransposedNotes_[static_cast<size_t>(midiNote)].store(transposed + 1);
    independentLoader_.noteOn(transposed, std::max(0.0f, std::min(1.0f, velocity)));
}
void OboeAudioStream::independentNoteOff(int midiNote) {
    if (midiNote < 0 || midiNote > 127) return;
    const int mapped = independentTransposedNotes_[static_cast<size_t>(midiNote)].exchange(0);
    if (mapped > 0 && independentLoader_.isLoaded()) independentLoader_.noteOff(mapped - 1);
}
void OboeAudioStream::independentAllNotesOff() {
    independentLoader_.allNotesOff();
    for (auto& note : independentTransposedNotes_) note.store(0);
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
    if (frames > kMaxCallbackFrames) {
        // Proteção sem alocação: callback fora da capacidade recebe silêncio.
        return oboe::DataCallbackResult::Continue;
    }

    if (!running_.load()) {
        return oboe::DataCallbackResult::Continue;
    }

    const float masterVol = core_.getMasterVolume();

    // Consome eventos MIDI na thread de áudio: VoiceManager passa a ter
    // propriedade exclusiva das vozes durante a reprodução, sem mutex na callback.
    MidiEvent midiEvent;
    while (midiQueue_.tryPop(midiEvent)) {
        switch (midiEvent.type) {
            case MidiEventType::NoteOn:
                voices_.noteOnRealtime(midiEvent.note, midiEvent.velocity, midiEvent.layer);
                break;
            case MidiEventType::NoteOff:
                voices_.noteOffRealtime(midiEvent.note, midiEvent.layer, midiEvent.sustainDown);
                break;
            case MidiEventType::ReleaseSustain:
                voices_.releaseSustainedNotesRealtime();
                break;
            case MidiEventType::AllNotesOff:
                voices_.allNotesOffRealtime();
                break;
        }
    }
    // Se houve overflow, limpa após consumir o lote para não reativar notas
    // antigas que ainda estavam na fila.
    if (midiQueueOverflow_.exchange(false, std::memory_order_acq_rel)) {
        voices_.allNotesOffRealtime();
    }

    // Cacheia o estado dos SoundFonts uma vez por bloco. O fallback é avaliado
    // individualmente por slot, para não silenciar slots sem SF2 quando outro slot
    // já possui um SoundFont carregado.
    std::array<bool, tmt::core::kMaxLayers> sfSlotLoaded{};
    for (int slot = 0; slot < tmt::core::kMaxLayers; ++slot) {
        const size_t slotIndex = static_cast<size_t>(slot);
        auto& loader = sfLoaders_[slotIndex];
        sfSlotLoaded[slotIndex] = loader.isLoaded();
        const float slotGain = layerVolume_[slotIndex].load();
        if (!layerEnabled_[slotIndex].load() || slotGain <= 0.0001f || !sfSlotLoaded[slotIndex]) continue;
        auto& scratch = sfScratch_[slotIndex];
        loader.renderSamples(scratch.data(), frames);
        const float pan = layerPan_[slotIndex].load();
        const float leftGain = slotGain * std::sqrt(0.5f * (1.0f - pan));
        const float rightGain = slotGain * std::sqrt(0.5f * (1.0f + pan));
        for (int i = 0; i < frames; ++i) {
            out[i * 2] += scratch[static_cast<size_t>(i * 2)] * leftGain;
            out[i * 2 + 1] += scratch[static_cast<size_t>(i * 2 + 1)] * rightGain;
        }
    }

    // O Segundo Teclado é renderizado por loader/buffer próprios, fora dos oito slots.
    if (independentLoader_.isLoaded()) {
        const float independentGain = independentVolume_.load();
        if (independentGain > 0.0001f) {
            independentLoader_.renderSamples(independentScratch_.data(), frames);
            const float gain = independentGain * 0.70710678f;
            for (int i = 0; i < frames; ++i) {
                out[i * 2] += independentScratch_[static_cast<size_t>(i * 2)] * gain;
                out[i * 2 + 1] += independentScratch_[static_cast<size_t>(i * 2 + 1)] * gain;
            }
        }
    }

    // Slots sem SF2 não produzem áudio; não há oscilador ou preset substituto.
    voices_.publishActiveVoiceCount();

    // Master com soft limiter para conter picos ao somar SF2 e fallback.
    const float ampGain = masterVol * 0.85f;
    for (int i = 0; i < frames; ++i) {
        out[i * 2] = std::tanh(out[i * 2] * ampGain);
        out[i * 2 + 1] = std::tanh(out[i * 2 + 1] * ampGain);
    }

    return oboe::DataCallbackResult::Continue;
}

} // namespace tmt::audio

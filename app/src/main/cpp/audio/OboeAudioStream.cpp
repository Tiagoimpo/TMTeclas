#include "OboeAudioStream.h"
#include <android/log.h>
#include <algorithm>
#include <cmath>
#include <cctype>
#include <thread>

#define LOG_TAG "TMTeclasAudio"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace tmt::audio {
OboeAudioStream::OboeAudioStream() {
    for (size_t i = 0; i < kCommandQueueCapacity; ++i)
        commandQueue_[i].sequence.store(i, std::memory_order_relaxed);
}

bool OboeAudioStream::enqueueCommand(const AudioCommand& command) {
    CommandCell* cell;
    std::size_t position = enqueuePosition_.load(std::memory_order_relaxed);
    for (;;) {
        cell = &commandQueue_[position & (kCommandQueueCapacity - 1)];
        const size_t sequence = cell->sequence.load(std::memory_order_acquire);
        const intptr_t difference = static_cast<std::intptr_t>(sequence) - static_cast<intptr_t>(position);
        if (difference == 0) {
            if (enqueuePosition_.compare_exchange_weak(position, position + 1,
                    std::memory_order_relaxed, std::memory_order_relaxed)) break;
        } else if (difference < 0) {
            commandOverflow_.store(true, std::memory_order_release);
            return false;
        } else position = enqueuePosition_.load(std::memory_order_relaxed);
    }
    cell->command = command;
    cell->sequence.store(position + 1, std::memory_order_release);
    return true;
}

bool OboeAudioStream::dequeueCommand(AudioCommand& command) {
    CommandCell* cell;
    size_t position = dequeuePosition_.load(std::memory_order_relaxed);
    for (;;) {
        cell = &commandQueue_[position & (kCommandQueueCapacity - 1)];
        const size_t sequence = cell->sequence.load(std::memory_order_acquire);
        const intptr_t difference = static_cast<intptr_t>(sequence) - static_cast<intptr_t>(position + 1);
        if (difference == 0) {
            if (dequeuePosition_.compare_exchange_weak(position, position + 1,
                    std::memory_order_relaxed, std::memory_order_relaxed)) break;
        } else if (difference < 0) return false;
        else position = dequeuePosition_.load(std::memory_order_relaxed);
    }
    command = cell->command;
    cell->sequence.store(position + kCommandQueueCapacity, std::memory_order_release);
    return true;
}

void OboeAudioStream::processQueuedCommands() {
    AudioCommand command;
    // Bound the amount of control work performed by a single real-time callback.
    // Remaining events stay queued for the next block; overflow still triggers panic.
    constexpr int kMaxCommandsPerCallback = 256;
    int processed = 0;
    while (processed < kMaxCommandsPerCallback && dequeueCommand(command)) {
        ++processed;
        switch (command.type) {
            case CommandType::NoteOn: {
                const int layer = command.a, note = command.b;
                if (layer < 0 || layer >= tmt::core::kMaxLayers || note < 0 || note > 127) break;
                const auto cfg = core_.getLayerConfig(layer);
                if (!cfg.enabled || cfg.gain <= 0.0001f) break;
                const float velocity = std::clamp(command.value, 0.0f, 1.0f);
                // Empty PARTs stay silent. Only a WAV or SoundFont explicitly assigned
                // by the user may generate sound; do not fall back to the factory sine voice.
                if (wavSamples_[layer].isLoaded()) wavSamples_[layer].noteOn(note, velocity, static_cast<float>(core_.getSampleRate()));
                else if (soundFonts_[layer].isLoaded()) soundFonts_[layer].noteOn(note, velocity);
                break;
            }
            case CommandType::NoteOff: {
                const int layer = command.a, note = command.b;
                if (layer < 0 || layer >= tmt::core::kMaxLayers || note < 0 || note > 127) break;
                soundFonts_[layer].noteOff(note);
                wavSamples_[layer].noteOff(note);
                voices_.noteOffForLayer(note, layer, core_.isSustainDown());
                break;
            }
            case CommandType::Sustain: {
                const bool down = command.a != 0;
                core_.setSustain(down);
                for (auto& font : soundFonts_) font.setSustain(down);
                for (auto& sampler : wavSamples_) sampler.setSustain(down);
                if (!down) voices_.releaseSustainedNotes();
                break;
            }
            case CommandType::PitchBend: {
                core_.setPitchBend(std::clamp(command.value, -2.0f, 2.0f));
                globalPitchBend_ = core_.getPitchBend();
                for (int i = 0; i < tmt::core::kMaxLayers; ++i) {
                    const auto cfg = core_.getLayerConfig(i);
                    const float totalBend = std::clamp(globalPitchBend_ + layerPitchBend_[i], -4.0f, 4.0f);
                    soundFonts_[i].setTranspose(cfg.transpose + totalBend);
                    wavSamples_[i].setTranspose(cfg.transpose + totalBend);
                }
                break;
            }
            case CommandType::ControlChange:
                if (command.a < 0 || command.a > 127 || command.b < 0 || command.b > 127) break;
                for (auto& font : soundFonts_) font.controlChange(command.a, command.b);
                if (command.a == 1) for (auto& sampler : wavSamples_) sampler.setModulationWheel(command.b);
                break;
            case CommandType::LayerEnabled: {
                const int slot = command.a;
                if (slot < 0 || slot >= tmt::core::kMaxLayers) break;
                const bool enabled = command.b != 0;
                core_.setLayerEnabled(slot, enabled);
                if (!enabled) {
                    voices_.allNotesOffForLayer(slot);
                    soundFonts_[slot].setSustain(false);
                    soundFonts_[slot].allNotesOff();
                    wavSamples_[slot].setSustain(false);
                    wavSamples_[slot].allNotesOff();
                }
                break;
            }
            case CommandType::LayerTranspose: {
                const int slot = command.a;
                if (slot < 0 || slot >= tmt::core::kMaxLayers) break;
                core_.setLayerTranspose(slot, command.value);
                const float total = core_.getLayerConfig(slot).transpose + globalPitchBend_ + layerPitchBend_[slot];
                soundFonts_[slot].setTranspose(total);
                wavSamples_[slot].setTranspose(total);
                break;
            }
            case CommandType::LayerGlide: {
                const int slot = command.a;
                if (slot < 0 || slot >= tmt::core::kMaxLayers) break;
                wavSamples_[slot].setMonophonicGlide(command.b != 0, command.value);
                soundFonts_[slot].setMonophonicGlide(command.b != 0, command.value);
                break;
            }
            case CommandType::LayerSustain: {
                const int slot = command.a;
                if (slot < 0 || slot >= tmt::core::kMaxLayers) break;
                const bool down = command.b != 0;
                soundFonts_[slot].setSustain(down);
                wavSamples_[slot].setSustain(down);
                break;
            }
            case CommandType::LayerPitchBend: {
                const int slot = command.a;
                if (slot < 0 || slot >= tmt::core::kMaxLayers) break;
                layerPitchBend_[slot] = std::clamp(command.value, -2.0f, 2.0f);
                const float total = core_.getLayerConfig(slot).transpose + globalPitchBend_ + layerPitchBend_[slot];
                soundFonts_[slot].setTranspose(total);
                wavSamples_[slot].setTranspose(total);
                break;
            }
            case CommandType::LayerControlChange: {
                const int slot = command.a, controller = command.b;
                const int value = static_cast<int>(command.value);
                if (slot < 0 || slot >= tmt::core::kMaxLayers || controller < 0 || controller > 127 || value < 0 || value > 127) break;
                soundFonts_[slot].controlChange(controller, value);
                if (controller == 1) wavSamples_[slot].setModulationWheel(value);
                break;
            }
            case CommandType::LayerAllNotesOff: {
                const int slot = command.a;
                if (slot < 0 || slot >= tmt::core::kMaxLayers) break;
                soundFonts_[slot].setSustain(false);
                soundFonts_[slot].allNotesOff();
                wavSamples_[slot].setSustain(false);
                wavSamples_[slot].allNotesOff();
                voices_.allNotesOffForLayer(slot);
                break;
            }
            case CommandType::LayerPresetIndex: {
                const int slot = command.a;
                if (slot < 0 || slot >= tmt::core::kMaxLayers) break;
                soundFonts_[slot].setPresetIndex(command.b);
                break;
            }
            case CommandType::LayerPreset: {
                const int slot = command.a;
                if (slot < 0 || slot >= tmt::core::kMaxLayers) break;
                const int bank = command.b;
                const int preset = static_cast<int>(command.value);
                core_.setLayerPreset(slot, bank, preset);
                soundFonts_[slot].setPreset(bank, preset);
                break;
            }
            case CommandType::AllNotesOff:
                core_.setSustain(false);
                voices_.allNotesOff();
                for (auto& font : soundFonts_) { font.setSustain(false); font.allNotesOff(); }
                for (auto& sampler : wavSamples_) { sampler.setSustain(false); sampler.allNotesOff(); }
                break;
        }
    }
    if (commandOverflow_.exchange(false, std::memory_order_acq_rel)) {
        // Discard the backlog as well as resetting voices: otherwise a queued Note On
        // could be replayed after its matching Note Off was lost during queue saturation.
        while (dequeueCommand(command)) {}
        core_.setSustain(false);
        voices_.allNotesOff();
        for (auto& font : soundFonts_) { font.setSustain(false); font.allNotesOff(); }
        for (auto& sampler : wavSamples_) { sampler.setSustain(false); sampler.allNotesOff(); }
        // Overflow is a hard recovery boundary: reset the stored bend values
        // and immediately restore each sampler/SoundFont to its base transpose.
        // Without this, the internal bend arrays would be zero while the loaded
        // instruments kept rendering at the last bent pitch.
        core_.setPitchBend(0.0f);
        globalPitchBend_ = 0.0f;
        layerPitchBend_.fill(0.0f);
        for (int slot = 0; slot < tmt::core::kMaxLayers; ++slot) {
            const auto cfg = core_.getLayerConfig(slot);
            soundFonts_[slot].setTranspose(cfg.transpose);
            wavSamples_[slot].setTranspose(cfg.transpose);
        }
    }
}

namespace {
constexpr double kTwoPi = 6.28318530717958647692;
inline float clamp01(float v) { return std::clamp(v, 0.0f, 1.0f); }
inline float clampPan(float v) { return std::clamp(v, -1.0f, 1.0f); }
}

bool OboeAudioStream::start() {
    std::lock_guard<std::mutex> lock(streamMutex_);
    if (stream_ && running_.load()) return true;
    if (stream_) {
        running_.store(false);
        stream_->stop();
        stream_->close();
        stream_.reset();
    }

    auto openAndStart = [&](oboe::SharingMode mode) -> oboe::Result {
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
        auto result = builder.openStream(stream_);
        if (result != oboe::Result::OK || !stream_) { stream_.reset(); return result; }

        const int sampleRate = stream_->getSampleRate() > 0 ? stream_->getSampleRate() : 48000;
        core_.setSampleRate(sampleRate);
        const int32_t burst = stream_->getFramesPerBurst();
        if (burst > 0) stream_->setBufferSizeInFrames(burst * 2);

        // All callback buffers and DSP delay lines are allocated before playback starts.
        for (auto& scratch : layerScratch_) scratch.assign(static_cast<size_t>(kMaxCallbackFrames) * 2, 0.0f);
        eq_.setSampleRate(static_cast<float>(sampleRate));
        eq_.setGainsDb(eqBass_.load(), eqMid_.load(), eqTreble_.load());
        reverb_.setSampleRate(static_cast<float>(sampleRate));
        reverb_.setMix(core_.getReverbMix());
        chorus_.setSampleRate(static_cast<float>(sampleRate));
        chorus_.setMix(chorusMix_.load());

        result = stream_->requestStart();
        if (result != oboe::Result::OK) {
            stream_->close();
            stream_.reset();
        }
        return result;
    };

    auto result = openAndStart(oboe::SharingMode::Exclusive);
    if (result != oboe::Result::OK) {
        LOGI("Exclusive indisponivel (%s), tentando Shared...", oboe::convertToText(result));
        result = openAndStart(oboe::SharingMode::Shared);
    }
    if (result != oboe::Result::OK || !stream_) {
        LOGE("Falha ao iniciar Oboe: %s", oboe::convertToText(result));
        running_.store(false);
        return false;
    }
    running_.store(true);
    LOGI("Motor multitimbral ativo: %d Hz, 8 parts", core_.getSampleRate());
    return true;
}

void OboeAudioStream::stop() {
    std::lock_guard<std::mutex> lock(streamMutex_);
    running_.store(false);
    if (stream_) {
        stream_->stop();
        stream_->close();
        stream_.reset();
    }
    // Reset every voice engine before a later restart. In particular, WAV
    // samplers keep their own sustain/voice state and must not resume old notes.
    core_.setSustain(false);
    voices_.allNotesOff();
    for (auto& font : soundFonts_) {
        font.setSustain(false);
        font.allNotesOff();
    }
    for (auto& sampler : wavSamples_) { sampler.setSustain(false); sampler.allNotesOff(); }
    // Discard commands queued before shutdown; never replay stale Note On after restart.
    AudioCommand pending;
    while (dequeueCommand(pending)) {}
    commandOverflow_.store(false, std::memory_order_release);
    LOGI("Motor de audio encerrado");
}

bool OboeAudioStream::isRunning() const { return running_.load(); }
void OboeAudioStream::setMasterVolume(float v) { core_.setMasterVolume(v); }
float OboeAudioStream::getMasterVolume() const { return core_.getMasterVolume(); }

void OboeAudioStream::setPitchBend(float semitones) {
    enqueueCommand({CommandType::PitchBend, 0, 0, std::clamp(semitones, -2.0f, 2.0f)});
}
void OboeAudioStream::setSustain(bool down) {
    enqueueCommand({CommandType::Sustain, down ? 1 : 0, 0, 0.0f});
}
void OboeAudioStream::setLayerSustain(int slot, bool down) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return;
    enqueueCommand({CommandType::LayerSustain, slot, down ? 1 : 0, 0.0f});
}
void OboeAudioStream::setLayerPitchBend(int slot, float semitones) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return;
    enqueueCommand({CommandType::LayerPitchBend, slot, 0, std::clamp(semitones, -2.0f, 2.0f)});
}
void OboeAudioStream::setLayerControlChange(int slot, int controller, int value) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers || controller < 0 || controller > 127 || value < 0 || value > 127) return;
    enqueueCommand({CommandType::LayerControlChange, slot, controller, static_cast<float>(value)});
}
void OboeAudioStream::allNotesOffLayer(int slot) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return;
    enqueueCommand({CommandType::LayerAllNotesOff, slot, 0, 0.0f});
}
void OboeAudioStream::setMidiControlChange(int controller,int value) {
    if(controller<0||controller>127||value<0||value>127)return;
    enqueueCommand({CommandType::ControlChange, controller, value, 0.0f});
}
void OboeAudioStream::setReverbMix(float mix) { core_.setReverbMix(mix); }
void OboeAudioStream::setEq(float bass, float mid, float treble) {
    eqBass_.store(std::clamp(bass,-18.0f,18.0f));
    eqMid_.store(std::clamp(mid,-18.0f,18.0f));
    eqTreble_.store(std::clamp(treble,-18.0f,18.0f));
}
void OboeAudioStream::setLayerEnabled(int slot,bool enabled) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return;
    enqueueCommand({CommandType::LayerEnabled, slot, enabled ? 1 : 0, 0.0f});
}
void OboeAudioStream::setLayerVolume(int slot,float volume) { core_.setLayerVolume(slot,volume); }
void OboeAudioStream::setLayerPan(int slot,float pan) { core_.setLayerPan(slot,pan); }
void OboeAudioStream::setLayerTranspose(int slot,float semitones) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return;
    enqueueCommand({CommandType::LayerTranspose, slot, 0, std::clamp(semitones, -48.0f, 48.0f)});
}
void OboeAudioStream::setLayerGlide(int slot,bool enabled,float glideTimeMs) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return;
    enqueueCommand({CommandType::LayerGlide, slot, enabled ? 1 : 0,
                    std::clamp(glideTimeMs, 0.0f, 2000.0f)});
}
void OboeAudioStream::setLayerPreset(int slot,int bank,int preset) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers || bank < 0 || preset < 0) return;
    // SoundFont state is owned by the audio callback. Queue preset changes so
    // UI/JNI threads never contend with the real-time renderer's loader mutex.
    enqueueCommand({CommandType::LayerPreset, slot, bank, static_cast<float>(preset)});
}
void OboeAudioStream::noteOn(int note,float velocity,int layer) {
    if(layer<0||layer>=tmt::core::kMaxLayers||note<0||note>127)return;
    enqueueCommand({CommandType::NoteOn, layer, note, clamp01(velocity)});
}
void OboeAudioStream::noteOff(int layer,int note) {
    if(layer<0||layer>=tmt::core::kMaxLayers||note<0||note>127)return;
    enqueueCommand({CommandType::NoteOff, layer, note, 0.0f});
}
void OboeAudioStream::allNotesOff() {
    enqueueCommand({CommandType::AllNotesOff, 0, 0, 0.0f});
}
int OboeAudioStream::getActiveVoiceCount() { return voices_.activeVoiceCount(); }

void OboeAudioStream::setLayerPresetIndex(int slot, int presetIndex) {
    if (slot < 0 || slot >= tmt::core::kMaxLayers) return;
    enqueueCommand({CommandType::LayerPresetIndex, slot, presetIndex, 0.0f});
}

bool OboeAudioStream::loadSoundFontSlot(int slot,const std::string& path) {
    if(slot<0||slot>=tmt::core::kMaxLayers)return false;
    // File decoding and TinySoundFont replacement happen off the real-time thread.
    // Temporarily gate callbacks so no renderer can access a buffer while it is
    // being replaced or destroyed. The callback outputs silence rather than waiting.
    std::lock_guard<std::mutex> loadLock(loaderMutex_);
    loaderMaintenance_.store(true, std::memory_order_release);
    struct MaintenanceRelease {
        std::atomic<bool>& flag;
        ~MaintenanceRelease() { flag.store(false, std::memory_order_release); }
    } release{loaderMaintenance_};
    while(activeAudioCallbacks_.load(std::memory_order_acquire)>0)
        std::this_thread::yield();

    if(path.empty()){
        registry_.registerPath(slot,path);
        soundFonts_[slot].unload();
        wavSamples_[slot].unload();
        return true;
    }
    std::string lower=path;
    std::transform(lower.begin(),lower.end(),lower.begin(),[](unsigned char c){return static_cast<char>(std::tolower(c));});
    if(lower.size()>=4&&lower.substr(lower.size()-4)==".wav"){
        // Keep the currently assigned timbre until the replacement has loaded
        // and decoded successfully. A corrupt/unsupported WAV must not erase
        // the working SF2 (or previous WAV) from this PART.
        if(!wavSamples_[slot].load(path)){
            LOGE("Falha ao carregar WAV no PART %d: %s",slot+1,path.c_str());
            return false;
        }
        const auto cfg=core_.getLayerConfig(slot);
        wavSamples_[slot].setTranspose(cfg.transpose+globalPitchBend_+layerPitchBend_[slot]);
        soundFonts_[slot].unload();
        registry_.registerPath(slot,path);
        return true;
    }
    // SoundFontLoader only replaces its current instance after a successful
    // parse, so load first and unload the WAV only after the SF2 is ready.
    const float sr=static_cast<float>(std::max(1000,core_.getSampleRate()));
    if(!soundFonts_[slot].loadSoundFont(path,sr)){
        LOGE("Falha ao carregar SF2 no PART %d: %s",slot+1,path.c_str());
        return false;
    }
    const auto cfg=core_.getLayerConfig(slot);
    soundFonts_[slot].setPreset(cfg.bank,cfg.preset);
    soundFonts_[slot].setTranspose(cfg.transpose+globalPitchBend_+layerPitchBend_[slot]);
    soundFonts_[slot].setSustain(core_.isSustainDown());
    wavSamples_[slot].unload();
    registry_.registerPath(slot,path);
    return true;
}
bool OboeAudioStream::isSoundFontLoaded(int slot) const {
    return slot>=0&&slot<tmt::core::kMaxLayers&&
        (soundFonts_[slot].isLoaded()||wavSamples_[slot].isLoaded());
}

oboe::DataCallbackResult OboeAudioStream::onAudioReady(
    oboe::AudioStream*,void* audioData,int32_t numFrames) {
    auto* out=static_cast<float*>(audioData);
    if(!out||numFrames<=0)return oboe::DataCallbackResult::Continue;
    const int frames=static_cast<int>(numFrames);
    std::fill(out,out+frames*2,0.0f);
    if(!running_.load()||frames>kMaxCallbackFrames)return oboe::DataCallbackResult::Continue;
    if(loaderMaintenance_.load(std::memory_order_acquire))return oboe::DataCallbackResult::Continue;
    activeAudioCallbacks_.fetch_add(1, std::memory_order_acq_rel);
    if(loaderMaintenance_.load(std::memory_order_acquire)) {
        activeAudioCallbacks_.fetch_sub(1, std::memory_order_acq_rel);
        return oboe::DataCallbackResult::Continue;
    }
    struct AudioCallbackRelease {
        std::atomic<int>& active;
        ~AudioCallbackRelease() { active.fetch_sub(1, std::memory_order_acq_rel); }
    } callbackRelease{activeAudioCallbacks_};

    processQueuedCommands();

    for(auto& scratch:layerScratch_)
        std::fill(scratch.begin(),scratch.begin()+frames*2,0.0f);

    const float sr=static_cast<float>(std::max(1000,core_.getSampleRate()));
    const float attackStep=1.0f/std::max(1.0f,0.008f*sr);
    const float releaseStep=1.0f/std::max(1.0f,0.16f*sr);

    // Fallback oscillator voices are rendered per part; SoundFont parts are rendered
    // by their own TinySoundFont instance below.
    voices_.tryForEachActiveVoice([&](tmt::voices::SynthVoice& voice) {
        const int layer=voice.layer;
        if(layer<0||layer>=tmt::core::kMaxLayers||soundFonts_[layer].isLoaded()||wavSamples_[layer].isLoaded())return;
        const auto cfg=core_.getLayerConfig(layer);
        if(!cfg.enabled){voice.releasing=true;}
        if(voice.releasing){
            voice.env-=releaseStep;
            if(voice.env<=0.0f){voice.env=0.0f;voice.active=false;voice.releasing=false;return;}
        } else if(voice.env<1.0f) {
            voice.env=std::min(1.0f,voice.env+attackStep);
        }
        const double semitones=static_cast<double>(voice.note-69)+
            static_cast<double>(cfg.transpose+globalPitchBend_+layerPitchBend_[layer]);
        const double frequency=440.0*std::pow(2.0,semitones/12.0);
        const double phaseInc=kTwoPi*frequency/static_cast<double>(sr);
        auto& scratch=layerScratch_[layer];
        const float amp=voice.velocity*voice.env*0.22f;
        for(int i=0;i<frames;++i){
            const float wave=static_cast<float>(0.72*std::sin(voice.phase)+
                0.20*std::sin(2.0*voice.phase)+0.08*std::sin(3.0*voice.phase));
            voice.phase+=phaseInc;
            if(voice.phase>=kTwoPi)voice.phase-=kTwoPi;
            const float sample=wave*amp;
            scratch[i*2]+=sample;
            scratch[i*2+1]+=sample;
        }
    });

    for(int layer=0;layer<tmt::core::kMaxLayers;++layer){
        const auto cfg=core_.getLayerConfig(layer);
        if(!cfg.enabled||cfg.gain<=0.00001f)continue;
        if(wavSamples_[layer].isLoaded())
            wavSamples_[layer].renderSamples(layerScratch_[layer].data(),frames,static_cast<float>(core_.getSampleRate()));
        else if(soundFonts_[layer].isLoaded())
            soundFonts_[layer].renderSamples(layerScratch_[layer].data(),frames);
        const float pan=clampPan(cfg.pan);
        const float leftGain=pan>0.0f?1.0f-pan:1.0f;
        const float rightGain=pan<0.0f?1.0f+pan:1.0f;
        const float gain=cfg.gain;
        const auto& scratch=layerScratch_[layer];
        for(int i=0;i<frames;++i){
            out[i*2]+=scratch[i*2]*gain*leftGain;
            out[i*2+1]+=scratch[i*2+1]*gain*rightGain;
        }
    }

    eq_.setGainsDb(eqBass_.load(),eqMid_.load(),eqTreble_.load());
    reverb_.setMix(core_.getReverbMix());
    chorus_.setMix(chorusMix_.load());
    const float master=core_.getMasterVolume();
    for(int i=0;i<frames;++i){
        float left=out[i*2],right=out[i*2+1];
        eq_.processStereo(left,right);
        float chorusL=left,chorusR=right;
        chorus_.processStereo(left,right,chorusL,chorusR);
        float wetL=chorusL,wetR=chorusR;
        reverb_.processStereo(chorusL,chorusR,wetL,wetR);
        out[i*2]=tmt::dsp::AudioDsp::softLimit(wetL*master*0.92f);
        out[i*2+1]=tmt::dsp::AudioDsp::softLimit(wetR*master*0.92f);
    }
    return oboe::DataCallbackResult::Continue;
}
} // namespace tmt::audio

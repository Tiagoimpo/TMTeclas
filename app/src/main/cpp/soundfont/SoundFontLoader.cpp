#include "SoundFontLoader.h"
#include <algorithm>
#include <thread>
#include <chrono>
#include <cstdint>
#include <cstring>
#include <fstream>
#include <android/log.h>

#define TM_SF_LOG(...) __android_log_print(ANDROID_LOG_INFO, "TMTeclasSF2", __VA_ARGS__)

#if defined(__has_include)
#  if __has_include("tsf.h")
#    define TM_HAS_TSF 1
#    define TSF_IMPLEMENTATION
#    include "tsf.h"
#  else
#    define TM_HAS_TSF 0
#  endif
#else
#  define TM_HAS_TSF 0
#endif

namespace tmt::sf {

SoundFontLoader::~SoundFontLoader() { unload(); }

SoundFontInfo SoundFontLoader::inspectFile(const std::string& filePath) {
    SoundFontInfo info;
    if (filePath.empty()) {
        info.message = "Caminho vazio";
        return info;
    }

    // Read only RIFF LIST/pdta/phdr metadata. Never load sample payloads merely
    // to inspect a bank: large SF2 files can contain hundreds of MB of samples.
    std::ifstream file(filePath, std::ios::binary);
    if (!file) {
        info.message = "Falha ao abrir arquivo SF2";
        return info;
    }
    file.seekg(0, std::ios::end);
    const std::streamoff fileLength = file.tellg();
    if (fileLength < 12) {
        info.message = "Arquivo SF2 inválido";
        return info;
    }
    file.seekg(0, std::ios::beg);
    auto readU32 = [&file](uint32_t& value) -> bool {
        unsigned char b[4];
        if (!file.read(reinterpret_cast<char*>(b), sizeof(b))) return false;
        value = static_cast<uint32_t>(b[0]) |
            (static_cast<uint32_t>(b[1]) << 8) |
            (static_cast<uint32_t>(b[2]) << 16) |
            (static_cast<uint32_t>(b[3]) << 24);
        return true;
    };
    char riff[4], form[4];
    uint32_t riffSize = 0;
    if (!file.read(riff, 4) || std::memcmp(riff, "RIFF", 4) != 0 ||
        !readU32(riffSize) || !file.read(form, 4) || std::memcmp(form, "sfbk", 4) != 0) {
        info.message = "Cabeçalho RIFF/SF2 inválido";
        return info;
    }
    const uint64_t riffEnd = 8ull + riffSize;
    if (riffSize < 4 || riffEnd > static_cast<uint64_t>(fileLength)) {
        info.message = "Estrutura RIFF/SF2 truncada";
        return info;
    }

    bool foundPhdr = false;
    uint64_t position = 12;
    while (position + 8 <= riffEnd) {
        file.seekg(static_cast<std::streamoff>(position), std::ios::beg);
        char chunkId[4];
        uint32_t chunkSize = 0;
        if (!file.read(chunkId, 4) || !readU32(chunkSize)) break;
        const uint64_t dataStart = position + 8;
        const uint64_t chunkEnd = dataStart + static_cast<uint64_t>(chunkSize);
        if (chunkEnd > riffEnd || chunkEnd < dataStart) break;

        if (std::memcmp(chunkId, "LIST", 4) == 0 && chunkSize >= 4) {
            file.seekg(static_cast<std::streamoff>(dataStart), std::ios::beg);
            char listType[4];
            if (!file.read(listType, 4)) break;
            if (std::memcmp(listType, "pdta", 4) == 0) {
                uint64_t subPosition = dataStart + 4;
                while (subPosition + 8 <= chunkEnd) {
                    file.seekg(static_cast<std::streamoff>(subPosition), std::ios::beg);
                    char subId[4];
                    uint32_t subSize = 0;
                    if (!file.read(subId, 4) || !readU32(subSize)) break;
                    const uint64_t subData = subPosition + 8;
                    const uint64_t subEnd = subData + static_cast<uint64_t>(subSize);
                    if (subEnd > chunkEnd || subEnd < subData) break;
                    if (std::memcmp(subId, "phdr", 4) == 0) {
                        constexpr uint32_t kPresetHeaderBytes = 38;
                        if (subSize >= kPresetHeaderBytes * 2 &&
                            subSize % kPresetHeaderBytes == 0) {
                            info.presetCount = static_cast<int>(subSize / kPresetHeaderBytes) - 1;
                            foundPhdr = info.presetCount > 0;
                        }
                        break;
                    }
                    subPosition = subEnd + (subSize & 1u);
                }
                if (foundPhdr) break;
            }
        }
        position = chunkEnd + (chunkSize & 1u);
    }

    info.valid = foundPhdr;
    info.message = foundPhdr ? "SF2 válido" : "Metadados de presets SF2 inválidos ou ausentes";
    return info;
}

bool SoundFontLoader::loadSoundFont(const std::string& filePath, float sampleRate) {
    std::lock_guard<std::mutex> writerLock(writerMutex_);
#if TM_HAS_TSF
    using Clock = std::chrono::steady_clock;
    const auto loadStart = Clock::now();
    lastLoadDiagnostics_ = SoundFontLoadDiagnostics{};
    tsf* loaded = nullptr;
    bool cacheHit = false;

    // Promote a transition that has already finished before searching the LRU.
    // Otherwise a request for that same bank would miss once, parse it again,
    // and only then make the completed instance available to the next request.
    tsf* completedTransition = finishedTransitionTsf_.exchange(nullptr, std::memory_order_seq_cst);
    const std::string completedPath = finishedTransitionPath_;
    if (completedTransition) {
        while (renderReaders_.load(std::memory_order_seq_cst) != 0) std::this_thread::yield();
        if (!completedPath.empty()) {
            for (auto it = bankCache_.begin(); it != bankCache_.end();) {
                if (it->path == completedPath || it->bank == completedTransition) {
                    if (it->bank != completedTransition) tsf_close(it->bank);
                    it = bankCache_.erase(it);
                } else {
                    ++it;
                }
            }
            bankCache_.insert(bankCache_.begin(), CachedBank{completedPath, completedTransition});
            while (bankCache_.size() > kMaxCachedBanks) {
                tsf_close(bankCache_.back().bank);
                bankCache_.pop_back();
            }
        } else {
            tsf_close(completedTransition);
        }
    }

    // Nunca substitua uma segunda vez enquanto o banco anterior ainda tiver
    // vozes audíveis. Isso evita cortar notas sustentadas ou a cauda de release.
    // O chamador pode repetir a seleção assim que o banco antigo terminar.
    if (transitionTsf_.load(std::memory_order_seq_cst) != nullptr) {
        TM_SF_LOG("swap recusado: banco anterior ainda possui cauda de áudio; aguardando Note Off/sustain up");
        lastLoadDiagnostics_.valid = true;
        lastLoadDiagnostics_.success = false;
        lastLoadDiagnostics_.loadMs =
            std::chrono::duration<double, std::milli>(Clock::now() - loadStart).count();
        return false;
    }

    for (auto it = bankCache_.begin(); it != bankCache_.end(); ++it) {
        if (it->path == filePath && it->bank) {
            loaded = it->bank;
            bankCache_.erase(it);
            cacheHit = true;
            break;
        }
    }
    if (loaded) {
        // Instância TSF é exclusiva deste canal. Zera vozes antigas e reaproveita
        // o SoundFont já parseado; a troca de preset ocorre depois no callback.
        tsf_reset(loaded);
    } else {
        loaded = tsf_load_filename(filePath.c_str());
    }
    const auto parsedAt = Clock::now();
    lastLoadDiagnostics_.valid = true;
    lastLoadDiagnostics_.cacheHit = cacheHit;
    lastLoadDiagnostics_.parseMs = cacheHit ? 0.0 : std::chrono::duration<double, std::milli>(parsedAt - loadStart).count();
    if (!loaded) {
        lastLoadDiagnostics_.success = false;
        lastLoadDiagnostics_.loadMs = std::chrono::duration<double, std::milli>(Clock::now() - loadStart).count();
        return false;
    }

    // Aim high, but degrade gracefully if the device cannot reserve the
    // requested voice pool. Apply this to cache hits too, so older cached banks
    // are upgraded instead of silently staying at the previous lower limit.
    // Prioriza a maior reserva real que o aparelho conseguir alocar. O TSF pré-aloca
    // o pool e o usa para evitar realloc no caminho MIDI/áudio em tempo real.
    // Os degraus menores são apenas fallback de memória, nunca o alvo padrão.
    constexpr std::array<int, 11> kSoundFontVoiceLimits{
        1024, 768, 512, 384, 256, 192, 128, 96, 64, 48, 32
    };
    int configuredVoiceLimit = 0;
    for (const int candidate : kSoundFontVoiceLimits) {
        if (tsf_set_max_voices(loaded, candidate)) {
            configuredVoiceLimit = candidate;
            break;
        }
    }
    if (configuredVoiceLimit == 0) {
        tsf_close(loaded);
        lastLoadDiagnostics_.success = false;
        lastLoadDiagnostics_.loadMs = std::chrono::duration<double, std::milli>(Clock::now() - loadStart).count();
        return false;
    }
    const int actualVoiceLimit = tsf_get_max_voices(loaded);
    configuredVoiceLimit_.store(actualVoiceLimit > 0 ? actualVoiceLimit : configuredVoiceLimit, std::memory_order_release);
    voiceStealCount_.store(0, std::memory_order_release);
    voiceDropCount_.store(0, std::memory_order_release);
    tsf_set_output(loaded, TSF_STEREO_INTERLEAVED,
        sampleRate > 0.0f ? sampleRate : 48000.0f, 0.0f);
    tsf_set_release_time(loaded, releaseTimeSeconds_.load(std::memory_order_relaxed));
    if (sustainDown_.load(std::memory_order_relaxed)) tsf_channel_midi_control(loaded, 0, 64, 127);
    tsf_channel_set_pitchrange(loaded, 0, 2.0f);
    tsf_channel_set_pitchwheel(loaded, 0, pitchBend_.load(std::memory_order_relaxed));
    // tsf_reset()/new loads reset channel 0 to bank 0/program 0. Restore the
    // last successfully applied selection before publishing this instance.
    const int restoreBank = appliedPresetBank_.load(std::memory_order_acquire);
    const int restorePreset = appliedPresetNumber_.load(std::memory_order_acquire);
    if (restoreBank >= 0 && restorePreset >= 0) {
        const bool restored = tsf_channel_set_bank_preset(loaded, 0, restoreBank, restorePreset) != 0;
        presetApplySuccess_.store(restored, std::memory_order_release);
        if (!restored) {
            appliedPresetBank_.store(-1, std::memory_order_release);
            appliedPresetNumber_.store(-1, std::memory_order_release);
        }
    }

    tsf* previous = tsf_.exchange(loaded, std::memory_order_seq_cst);
    tsf* previousTransition = transitionTsf_.exchange(previous, std::memory_order_seq_cst);
    const std::string previousPath = loadedPath_;
    const std::string previousTransitionPath = transitionPath_;
    const int fadeFrames = previous
        ? std::clamp(static_cast<int>((sampleRate > 1000.0f ? sampleRate : 48000.0f) * 0.012f), 128, 2048)
        : 0;
    transitionTotalFrames_.store(fadeFrames, std::memory_order_release);
    transitionFramesRemaining_.store(fadeFrames, std::memory_order_release);
    loadedPath_ = filePath;
    transitionPath_ = previousPath;
    finishedTransitionPath_ = previousPath;
    loaded_.store(true, std::memory_order_release);

    const auto swapStart = Clock::now();
    while (renderReaders_.load(std::memory_order_seq_cst) != 0) std::this_thread::yield();
    const auto swapFinishedAt = Clock::now();
    lastLoadDiagnostics_.swapWaitMs = std::chrono::duration<double, std::milli>(swapFinishedAt - swapStart).count();

    // A render callback may finish the outgoing transition after the initial
    // finishedTransitionTsf_ exchange at the start of this load. Once all
    // readers have exited, collect that late completion using the path captured
    // for the outgoing transition in this writer transaction.
    tsf* completedDuringSwap = finishedTransitionTsf_.exchange(nullptr, std::memory_order_seq_cst);
    if (completedDuringSwap && completedDuringSwap != previousTransition) {
        if (!previousTransitionPath.empty()) {
            for (auto it = bankCache_.begin(); it != bankCache_.end();) {
                if (it->path == previousTransitionPath || it->bank == completedDuringSwap) {
                    if (it->bank != completedDuringSwap) tsf_close(it->bank);
                    it = bankCache_.erase(it);
                } else ++it;
            }
            bankCache_.insert(bankCache_.begin(), CachedBank{previousTransitionPath, completedDuringSwap});
            while (bankCache_.size() > kMaxCachedBanks) {
                tsf_close(bankCache_.back().bank);
                bankCache_.pop_back();
            }
        } else {
            tsf_close(completedDuringSwap);
        }
    }
    if (previousTransition && previousTransition != previous) {
        if (!previousTransitionPath.empty()) {
            for (auto it = bankCache_.begin(); it != bankCache_.end();) {
                if (it->path == previousTransitionPath || it->bank == previousTransition) {
                    if (it->bank != previousTransition) tsf_close(it->bank);
                    it = bankCache_.erase(it);
                } else ++it;
            }
            bankCache_.insert(bankCache_.begin(), CachedBank{previousTransitionPath, previousTransition});
            while (bankCache_.size() > kMaxCachedBanks) {
                tsf_close(bankCache_.back().bank);
                bankCache_.pop_back();
            }
        } else {
            tsf_close(previousTransition);
        }
    }
    const auto finishedAt = Clock::now();
    lastLoadDiagnostics_.valid = true;
    lastLoadDiagnostics_.success = true;
    lastLoadDiagnostics_.loadMs = std::chrono::duration<double, std::milli>(finishedAt - loadStart).count();
    TM_SF_LOG("load_ms=%.3f cache=%s parse_ms=%.3f swap_wait_ms=%.3f path=%s",
        lastLoadDiagnostics_.loadMs, cacheHit ? "hit" : "miss",
        lastLoadDiagnostics_.parseMs, lastLoadDiagnostics_.swapWaitMs, filePath.c_str());
    return true;
#else
    (void)filePath;
    (void)sampleRate;
    return false;
#endif
}

void SoundFontLoader::unload() {
    std::lock_guard<std::mutex> writerLock(writerMutex_);
    tsf* previous = tsf_.exchange(nullptr, std::memory_order_seq_cst);
    tsf* transition = transitionTsf_.exchange(nullptr, std::memory_order_seq_cst);
    tsf* completed = finishedTransitionTsf_.exchange(nullptr, std::memory_order_seq_cst);
    transitionFramesRemaining_.store(0, std::memory_order_release);
    transitionTotalFrames_.store(0, std::memory_order_release);
    loaded_.store(false, std::memory_order_release);
    activeVoiceCount_.store(0, std::memory_order_release);
    configuredVoiceLimit_.store(0, std::memory_order_release);
    voiceStealCount_.store(0, std::memory_order_release);
    voiceDropCount_.store(0, std::memory_order_release);
    requestedPresetBank_.store(-1, std::memory_order_release);
    requestedPresetNumber_.store(-1, std::memory_order_release);
    appliedPresetBank_.store(-1, std::memory_order_release);
    appliedPresetNumber_.store(-1, std::memory_order_release);
    presetApplySuccess_.store(false, std::memory_order_release);
    presetRevision_.fetch_add(1, std::memory_order_acq_rel);
    loadedPath_.clear(); transitionPath_.clear(); finishedTransitionPath_.clear();
    while (renderReaders_.load(std::memory_order_seq_cst) != 0) std::this_thread::yield();
#if TM_HAS_TSF
    if (previous) tsf_close(previous);
    if (transition && transition != previous) tsf_close(transition);
    if (completed && completed != previous && completed != transition) tsf_close(completed);
    for (auto& entry : bankCache_) if (entry.bank && entry.bank != previous && entry.bank != transition && entry.bank != completed) tsf_close(entry.bank);
    bankCache_.clear();
#else
    (void)previous;
#endif
}

SoundFontLoadDiagnostics SoundFontLoader::lastLoadDiagnostics() const {
    std::lock_guard<std::mutex> lock(writerMutex_);
    return lastLoadDiagnostics_;
}

bool SoundFontLoader::isLoaded() const {
    return loaded_.load(std::memory_order_acquire);
}

int SoundFontLoader::activeVoiceCount() const noexcept {
    return activeVoiceCount_.load(std::memory_order_acquire);
}
int SoundFontLoader::maxVoiceCount() const noexcept { return configuredVoiceLimit_.load(std::memory_order_acquire); }
uint64_t SoundFontLoader::voiceStealCount() const noexcept { return voiceStealCount_.load(std::memory_order_acquire); }
uint64_t SoundFontLoader::voiceDropCount() const noexcept { return voiceDropCount_.load(std::memory_order_acquire); }

SoundFontPresetDiagnostics SoundFontLoader::presetDiagnostics() const noexcept {
    SoundFontPresetDiagnostics state;
    state.requestedBank = requestedPresetBank_.load(std::memory_order_acquire);
    state.requestedPreset = requestedPresetNumber_.load(std::memory_order_acquire);
    state.appliedBank = appliedPresetBank_.load(std::memory_order_acquire);
    state.appliedPreset = appliedPresetNumber_.load(std::memory_order_acquire);
    state.success = presetApplySuccess_.load(std::memory_order_acquire);
    state.revision = presetRevision_.load(std::memory_order_acquire);
    return state;
}

bool SoundFontLoader::setPreset(int bank, int preset) noexcept {
    requestedPresetBank_.store(bank, std::memory_order_relaxed);
    requestedPresetNumber_.store(preset, std::memory_order_relaxed);
    presetApplySuccess_.store(false, std::memory_order_relaxed);
    bool applied = false;
#if TM_HAS_TSF
    renderReaders_.fetch_add(1, std::memory_order_seq_cst);
    tsf* current = tsf_.load(std::memory_order_seq_cst);
    if (current && bank >= 0 && preset >= 0) {
        applied = tsf_channel_set_bank_preset(current, 0, bank, preset) != 0;
    }
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#else
    (void)bank; (void)preset;
#endif
    if (applied) {
        appliedPresetBank_.store(bank, std::memory_order_relaxed);
        appliedPresetNumber_.store(preset, std::memory_order_relaxed);
    }
    presetApplySuccess_.store(applied, std::memory_order_release);
    presetRevision_.fetch_add(1, std::memory_order_acq_rel);
    return applied;
}

void SoundFontLoader::setPitchBend(int value14) noexcept {
    const int value = std::clamp(value14, 0, 16383);
    pitchBend_.store(value, std::memory_order_relaxed);
#if TM_HAS_TSF
    renderReaders_.fetch_add(1, std::memory_order_seq_cst);
    tsf* current = tsf_.load(std::memory_order_seq_cst);
    tsf* transition = transitionTsf_.load(std::memory_order_seq_cst);
    if (current) tsf_channel_set_pitchwheel(current, 0, value);
    if (transition && transition != current) tsf_channel_set_pitchwheel(transition, 0, value);
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#endif
}

void SoundFontLoader::setReleaseTime(float seconds) noexcept {
    const float value = std::clamp(seconds, 0.0f, 5.0f);
    releaseTimeSeconds_.store(value, std::memory_order_relaxed);
#if TM_HAS_TSF
    renderReaders_.fetch_add(1, std::memory_order_seq_cst);
    tsf* current = tsf_.load(std::memory_order_seq_cst);
    tsf* transition = transitionTsf_.load(std::memory_order_seq_cst);
    if (current) tsf_set_release_time(current, value);
    if (transition && transition != current) tsf_set_release_time(transition, value);
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#endif
}

void SoundFontLoader::setSustain(bool down) noexcept {
    sustainDown_.store(down, std::memory_order_relaxed);
#if TM_HAS_TSF
    renderReaders_.fetch_add(1, std::memory_order_seq_cst);
    tsf* current = tsf_.load(std::memory_order_seq_cst);
    tsf* transition = transitionTsf_.load(std::memory_order_seq_cst);
    if (current) tsf_channel_midi_control(current, 0, 64, down ? 127 : 0);
    if (transition && transition != current) tsf_channel_midi_control(transition, 0, 64, down ? 127 : 0);
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#endif
}

void SoundFontLoader::noteOn(int midiNote, float velocity) noexcept {
#if TM_HAS_TSF
    renderReaders_.fetch_add(1, std::memory_order_seq_cst);
    tsf* current = tsf_.load(std::memory_order_seq_cst);
    // Use the channel preset selected by tsf_channel_set_bank_preset().
    // tsf_note_on(current, 0, ...) hard-coded preset index 0 and ignored the
    // selected Bank/Program, making every library item sound like piano.
    if (current && midiNote >= 0 && midiNote <= 127) tsf_channel_note_on(current, 0, midiNote, velocity);
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#else
    (void)midiNote; (void)velocity;
#endif
}

void SoundFontLoader::noteOff(int midiNote) noexcept {
#if TM_HAS_TSF
    renderReaders_.fetch_add(1, std::memory_order_seq_cst);
    tsf* current = tsf_.load(std::memory_order_seq_cst);
    tsf* transition = transitionTsf_.load(std::memory_order_seq_cst);
    if (current && midiNote >= 0 && midiNote <= 127) tsf_channel_note_off(current, 0, midiNote);
    if (transition && transition != current && midiNote >= 0 && midiNote <= 127) {
        tsf_channel_note_off(transition, 0, midiNote);
    }
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#else
    (void)midiNote;
#endif
}

void SoundFontLoader::renderSamples(float* stereoBuffer, int numFrames) noexcept {
    if (!stereoBuffer || numFrames <= 0) return;
#if TM_HAS_TSF
    renderReaders_.fetch_add(1, std::memory_order_seq_cst);
    tsf* current = tsf_.load(std::memory_order_seq_cst);
    tsf* transition = transitionTsf_.load(std::memory_order_seq_cst);
    const int remaining = transitionFramesRemaining_.load(std::memory_order_relaxed);
    const int total = transitionTotalFrames_.load(std::memory_order_relaxed);
    if (current) tsf_render_float(current, stereoBuffer, numFrames, 0);
    else std::fill(stereoBuffer, stereoBuffer + numFrames * 2, 0.0f);

    const bool hasTransition = transition && transition != current;
    if (hasTransition && numFrames <= static_cast<int>(transitionScratch_.size() / 2)) {
        // O banco antigo continua sendo renderizado mesmo depois do crossfade.
        // Suas vozes sustentadas/release permanecem audíveis até terminarem.
        tsf_render_float(transition, transitionScratch_.data(), numFrames, 0);
        for (int frame = 0; frame < numFrames; ++frame) {
            float newGain = 1.0f;
            if (remaining > 0 && total > 0) {
                newGain = std::clamp(
                    static_cast<float>(total - remaining + frame + 1) / static_cast<float>(total),
                    0.0f, 1.0f);
            }
            // O banco antigo não sofre fade-out artificial: somente o novo
            // banco entra gradualmente. A cauda antiga termina pelo envelope SF2.
            stereoBuffer[frame * 2] =
                transitionScratch_[frame * 2] + stereoBuffer[frame * 2] * newGain;
            stereoBuffer[frame * 2 + 1] =
                transitionScratch_[frame * 2 + 1] + stereoBuffer[frame * 2 + 1] * newGain;
        }
    }

    if (hasTransition && remaining > 0) {
        const int before = transitionFramesRemaining_.fetch_sub(numFrames, std::memory_order_acq_rel);
        if (before <= numFrames) transitionFramesRemaining_.store(0, std::memory_order_release);
    }

    int transitionVoices = hasTransition ? tsf_active_voice_count(transition) : 0;
    if (hasTransition && transitionVoices == 0) {
        // Só libera/cacheia o banco antigo depois que todas as notas, inclusive
        // as retidas pelo CC64, concluíram naturalmente o envelope de release.
        tsf* expected = transition;
        if (transitionTsf_.compare_exchange_strong(expected, nullptr, std::memory_order_acq_rel)) {
            finishedTransitionTsf_.store(transition, std::memory_order_release);
            transitionFramesRemaining_.store(0, std::memory_order_release);
            transitionTotalFrames_.store(0, std::memory_order_release);
        }
    }

    int voiceCount = current ? tsf_active_voice_count(current) : 0;
    if (hasTransition) voiceCount += transitionVoices;
    activeVoiceCount_.store(voiceCount, std::memory_order_release);
    uint64_t steals = current ? tsf_get_voice_steal_count(current) : 0;
    uint64_t drops = current ? tsf_get_voice_drop_count(current) : 0;
    if (transition && transition != current && remaining > 0) {
        steals += tsf_get_voice_steal_count(transition);
        drops += tsf_get_voice_drop_count(transition);
    }
    voiceStealCount_.store(steals, std::memory_order_release);
    voiceDropCount_.store(drops, std::memory_order_release);
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#else
    activeVoiceCount_.store(0, std::memory_order_release);
    std::fill(stereoBuffer, stereoBuffer + numFrames * 2, 0.0f);
#endif
}

} // namespace tmt::sf

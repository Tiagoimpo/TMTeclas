#include "SoundFontLoader.h"
#include <algorithm>
#include <thread>
#include <chrono>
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
#if TM_HAS_TSF
    tsf* temp = tsf_load_filename(filePath.c_str());
    if (!temp) {
        info.message = "Falha ao ler arquivo SF2";
        return info;
    }
    info.valid = true;
    info.presetCount = tsf_get_presetcount(temp);
    info.message = "SF2 válido";
    tsf_close(temp);
#else
    (void)filePath;
    info.message = "TinySoundFont header ausente";
#endif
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
    constexpr std::array<int, 5> kSoundFontVoiceLimits{128, 96, 64, 48, 32};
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
    tsf_set_output(loaded, TSF_STEREO_INTERLEAVED,
        sampleRate > 0.0f ? sampleRate : 48000.0f, 0.0f);
    tsf_set_release_time(loaded, releaseTimeSeconds_.load(std::memory_order_relaxed));
    if (sustainDown_.load(std::memory_order_relaxed)) tsf_channel_midi_control(loaded, 0, 64, 127);
    tsf_channel_set_pitchrange(loaded, 0, 2.0f);
    tsf_channel_set_pitchwheel(loaded, 0, pitchBend_.load(std::memory_order_relaxed));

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

void SoundFontLoader::setPreset(int bank, int preset) noexcept {
#if TM_HAS_TSF
    renderReaders_.fetch_add(1, std::memory_order_seq_cst);
    tsf* current = tsf_.load(std::memory_order_seq_cst);
    if (current) tsf_channel_set_bank_preset(current, 0, bank, preset);
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#else
    (void)bank; (void)preset;
#endif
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
    if (current && midiNote >= 0 && midiNote <= 127) tsf_note_on(current, 0, midiNote, velocity);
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

    if (transition && transition != current && remaining > 0 && total > 0 &&
        numFrames <= static_cast<int>(transitionScratch_.size() / 2)) {
        tsf_render_float(transition, transitionScratch_.data(), numFrames, 0);
        for (int frame = 0; frame < numFrames; ++frame) {
            const float progress = std::clamp(
                static_cast<float>(total - remaining + frame + 1) / static_cast<float>(total), 0.0f, 1.0f);
            const float oldGain = 1.0f - progress;
            const float newGain = progress;
            stereoBuffer[frame * 2] = transitionScratch_[frame * 2] * oldGain + stereoBuffer[frame * 2] * newGain;
            stereoBuffer[frame * 2 + 1] = transitionScratch_[frame * 2 + 1] * oldGain + stereoBuffer[frame * 2 + 1] * newGain;
        }
    }

    if (transition && remaining > 0) {
        const int before = transitionFramesRemaining_.fetch_sub(numFrames, std::memory_order_acq_rel);
        if (before <= numFrames) {
            tsf* expected = transition;
            if (transitionTsf_.compare_exchange_strong(expected, nullptr, std::memory_order_acq_rel)) {
                finishedTransitionTsf_.store(transition, std::memory_order_release);
                transitionFramesRemaining_.store(0, std::memory_order_release);
            }
        }
    }
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#else
    std::fill(stereoBuffer, stereoBuffer + numFrames * 2, 0.0f);
#endif
}

} // namespace tmt::sf

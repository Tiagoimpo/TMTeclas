#include "SoundFontLoader.h"
#include <algorithm>
#include <thread>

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
    tsf* loaded = tsf_load_filename(filePath.c_str());
    if (!loaded) return false;

    tsf_set_output(loaded, TSF_STEREO_INTERLEAVED,
        sampleRate > 0.0f ? sampleRate : 48000.0f, 0.0f);
    tsf_set_release_time(loaded, releaseTimeSeconds_.load(std::memory_order_relaxed));
    if (sustainDown_.load(std::memory_order_relaxed)) {
        tsf_channel_midi_control(loaded, 0, 64, 127);
    }
    tsf_channel_set_pitchrange(loaded, 0, 2.0f);
    tsf_channel_set_pitchwheel(loaded, 0, pitchBend_.load(std::memory_order_relaxed));

    // O callback nunca espera: só incrementa/decrementa o contador e usa o ponteiro publicado.
    tsf* previous = tsf_.exchange(loaded, std::memory_order_seq_cst);
    loadedPath_ = filePath;
    loaded_.store(true, std::memory_order_release);
    while (renderReaders_.load(std::memory_order_seq_cst) != 0) std::this_thread::yield();
    if (previous) tsf_close(previous);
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
    loaded_.store(false, std::memory_order_release);
    loadedPath_.clear();
    while (renderReaders_.load(std::memory_order_seq_cst) != 0) std::this_thread::yield();
#if TM_HAS_TSF
    if (previous) tsf_close(previous);
#else
    (void)previous;
#endif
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
    if (current) tsf_channel_set_pitchwheel(current, 0, value);
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#endif
}

void SoundFontLoader::setReleaseTime(float seconds) noexcept {
    const float value = std::clamp(seconds, 0.0f, 5.0f);
    releaseTimeSeconds_.store(value, std::memory_order_relaxed);
#if TM_HAS_TSF
    renderReaders_.fetch_add(1, std::memory_order_seq_cst);
    tsf* current = tsf_.load(std::memory_order_seq_cst);
    if (current) tsf_set_release_time(current, value);
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#endif
}

void SoundFontLoader::setSustain(bool down) noexcept {
    sustainDown_.store(down, std::memory_order_relaxed);
#if TM_HAS_TSF
    renderReaders_.fetch_add(1, std::memory_order_seq_cst);
    tsf* current = tsf_.load(std::memory_order_seq_cst);
    if (current) tsf_channel_midi_control(current, 0, 64, down ? 127 : 0);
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
    if (current && midiNote >= 0 && midiNote <= 127) tsf_channel_note_off(current, 0, midiNote);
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
    if (current) {
        tsf_render_float(current, stereoBuffer, numFrames, 0);
    } else {
        std::fill(stereoBuffer, stereoBuffer + numFrames * 2, 0.0f);
    }
    renderReaders_.fetch_sub(1, std::memory_order_seq_cst);
#else
    std::fill(stereoBuffer, stereoBuffer + numFrames * 2, 0.0f);
#endif
}

} // namespace tmt::sf

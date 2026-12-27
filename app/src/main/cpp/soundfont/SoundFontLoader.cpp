#include "SoundFontLoader.h"
#include <algorithm>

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

SoundFontLoader::~SoundFontLoader() {
    unload();
}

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
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    // Carrega e configura o novo banco antes de substituir o atual.
    // Se o arquivo falhar, o timbre anterior continua tocando normalmente.
    tsf* loaded = tsf_load_filename(filePath.c_str());
    if (!loaded) {
        return false;
    }
    tsf_set_output(loaded, TSF_STEREO_INTERLEAVED, sampleRate > 0.0f ? sampleRate : 48000.0f, 0.0f);
    tsf_set_release_time(loaded, releaseTimeSeconds_);
    if (sustainDown_) {
        tsf_channel_midi_control(loaded, 0, 64, 127);
    }
    tsf_channel_set_pitchrange(loaded, 0, 2.0f);
    tsf_channel_set_pitchwheel(loaded, 0, pitchBend_);

    tsf* previous = tsf_;
    tsf_ = loaded;
    loadedPath_ = filePath;
    loaded_.store(true);
    if (previous != nullptr) {
        tsf_close(previous);
    }
    return true;
#else
    (void)filePath;
    (void)sampleRate;
    return false;
#endif
}

void SoundFontLoader::unload() {
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_ != nullptr) {
        tsf_close(tsf_);
        tsf_ = nullptr;
    }
#endif
    loadedPath_.clear();
    loaded_.store(false);
}

bool SoundFontLoader::isLoaded() const {
#if TM_HAS_TSF
    return loaded_.load();
#else
    return false;
#endif
}

void SoundFontLoader::setPreset(int bank, int preset) {
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_ != nullptr) {
        // Mantém o timbre atual se o banco/programa não existir no SF2.
        tsf_channel_set_bank_preset(tsf_, 0, bank, preset);
    }
#else
    (void)bank;
    (void)preset;
#endif
}

void SoundFontLoader::setPitchBend(int value14) {
    std::lock_guard<std::mutex> lock(mutex_);
    pitchBend_ = std::max(0, std::min(16383, value14));
#if TM_HAS_TSF
    if (tsf_ != nullptr) {
        tsf_channel_set_pitchwheel(tsf_, 0, pitchBend_);
    }
#endif
}

void SoundFontLoader::setReleaseTime(float seconds) {
    std::lock_guard<std::mutex> lock(mutex_);
    releaseTimeSeconds_ = std::max(0.0f, std::min(5.0f, seconds));
#if TM_HAS_TSF
    if (tsf_ != nullptr) tsf_set_release_time(tsf_, releaseTimeSeconds_);
#endif
}

void SoundFontLoader::setSustain(bool down) {
    std::lock_guard<std::mutex> lock(mutex_);
    sustainDown_ = down;
#if TM_HAS_TSF
    if (tsf_ != nullptr) {
        tsf_channel_midi_control(tsf_, 0, 64, down ? 127 : 0);
    }
#endif
}

void SoundFontLoader::noteOn(int midiNote, float velocity) {
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_ != nullptr && midiNote >= 0 && midiNote <= 127) {
        tsf_note_on(tsf_, 0, midiNote, velocity);
    }
#else
    (void)midiNote;
    (void)velocity;
#endif
}

void SoundFontLoader::noteOff(int midiNote) {
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_ != nullptr && midiNote >= 0 && midiNote <= 127) {
        tsf_channel_note_off(tsf_, 0, midiNote);
    }
#else
    (void)midiNote;
#endif
}

void SoundFontLoader::renderSamples(float* stereoBuffer, int numFrames) {
    if (stereoBuffer == nullptr || numFrames <= 0) return;
    std::unique_lock<std::mutex> lock(mutex_, std::try_to_lock);
    if (!lock.owns_lock()) {
        for (int i = 0; i < numFrames * 2; ++i) stereoBuffer[i] = 0.0f;
        return;
    }
#if TM_HAS_TSF
    if (tsf_ != nullptr) {
        tsf_render_float(tsf_, stereoBuffer, numFrames, 0);
        return;
    }
#endif
    for (int i = 0; i < numFrames * 2; ++i) {
        stereoBuffer[i] = 0.0f;
    }
}

} // namespace tmt::sf

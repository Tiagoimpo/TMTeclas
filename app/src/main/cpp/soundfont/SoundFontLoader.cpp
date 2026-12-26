#include "SoundFontLoader.h"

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
    if (tsf_ != nullptr) {
        tsf_close(tsf_);
        tsf_ = nullptr;
    }
    tsf* loaded = tsf_load_filename(filePath.c_str());
    if (!loaded) {
        loaded_.store(false);
        return false;
    }
    tsf_set_output(loaded, TSF_STEREO_INTERLEAVED, sampleRate > 0.0f ? sampleRate : 48000.0f, 0.0f);
    if (sustainDown_) {
        tsf_channel_midi_control(loaded, 0, 64, 127);
    }
    tsf_ = loaded;
    loadedPath_ = filePath;
    loaded_.store(true);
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
        int idx = tsf_get_presetindex(tsf_, bank, preset);
        if (idx < 0) {
            idx = 0;
        }
        if (tsf_get_presetcount(tsf_) > 0) {
            tsf_channel_set_presetindex(tsf_, 0, idx);
        }
    }
#else
    (void)bank;
    (void)preset;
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
        tsf_note_off(tsf_, 0, midiNote);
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

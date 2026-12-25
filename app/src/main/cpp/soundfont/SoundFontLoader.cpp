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

#include <algorithm>
#include <cmath>

namespace tmt::sf {
namespace { constexpr int kTsfChannel = 0; }

SoundFontLoader::~SoundFontLoader() { unload(); }

SoundFontInfo SoundFontLoader::inspectFile(const std::string& path) {
    SoundFontInfo info;
    if (path.empty()) { info.message = "Caminho vazio"; return info; }
#if TM_HAS_TSF
    tsf* temp = tsf_load_filename(path.c_str());
    if (!temp) { info.message = "Falha ao ler arquivo SF2"; return info; }
    info.valid = true;
    info.presetCount = tsf_get_presetcount(temp);
    info.message = "SF2 válido";
    tsf_close(temp);
#else
    info.message = "TinySoundFont header ausente";
#endif
    return info;
}

bool SoundFontLoader::loadSoundFont(const std::string& path, float sampleRate) {
    if (path.empty()) return false;
#if TM_HAS_TSF
    // Parse the new font before taking the lock so the audio callback is blocked
    // for the shortest possible time when replacing an instrument.
    tsf* loaded = tsf_load_filename(path.c_str());
    if (!loaded) return false;
    tsf_set_output(loaded, TSF_STEREO_INTERLEAVED,
                   sampleRate > 1000.0f ? static_cast<int>(sampleRate) : 48000, 0.0f);
    std::lock_guard<std::mutex> lock(mutex_);
    if (tsf_) tsf_close(tsf_);
    tsf_ = loaded;
    loadedPath_ = path;
    sampleRate_ = outputRate;
    activeKeyNote_ = soundingNote_ = -1;
    glideRemainingFrames_ = 0;
    baseTranspose_ = glideBend_ = targetGlideBend_ = 0.0f;
    tsf_channel_set_bank_preset(tsf_, kTsfChannel, 0, 0);
    loaded_.store(true);
    return true;
#else
    (void)sampleRate;
    return false;
#endif
}

void SoundFontLoader::unload() {
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_) { tsf_close(tsf_); tsf_ = nullptr; }
#endif
    loadedPath_.clear();
    loaded_.store(false);
}

bool SoundFontLoader::isLoaded() const { return loaded_.load(); }

void SoundFontLoader::setPreset(int bank, int preset) {
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_) {
        const int index = tsf_get_presetindex(tsf_, std::max(0, bank), std::max(0, preset));
        if (index >= 0) tsf_channel_set_presetindex(tsf_, kTsfChannel, index);
    }
#else
    (void)bank; (void)preset;
#endif
}

void SoundFontLoader::setTranspose(float semitones) {
    std::lock_guard<std::mutex> lock(mutex_);
    baseTranspose_ = std::clamp(semitones, -48.0f, 48.0f);
#if TM_HAS_TSF
    if (tsf_) {
        tsf_channel_set_pitchrange(tsf_, kTsfChannel, 48.0f);
        const float total = std::clamp(baseTranspose_ + glideBend_, -48.0f, 48.0f);
        const int wheel = std::clamp(static_cast<int>(8192.0f + (total / 48.0f) * 8192.0f), 0, 16383);
        tsf_channel_set_pitchwheel(tsf_, kTsfChannel, wheel);
    }
#endif
}

void SoundFontLoader::setMonophonicGlide(bool enabled, float glideTimeMs) {
    std::lock_guard<std::mutex> lock(mutex_);
    monophonicGlide_ = enabled;
    glideTimeMs_ = std::clamp(glideTimeMs, 0.0f, 2000.0f);
    if (!enabled) {
        activeKeyNote_ = soundingNote_ = -1;
        glideRemainingFrames_ = 0;
        glideBend_ = targetGlideBend_ = 0.0f;
#if TM_HAS_TSF
        if (tsf_) {
            const int wheel = std::clamp(static_cast<int>(8192.0f + (baseTranspose_ / 48.0f) * 8192.0f), 0, 16383);
            tsf_channel_set_pitchwheel(tsf_, kTsfChannel, wheel);
        }
#endif
    }
}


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

std::vector<SoundFontPresetInfo> SoundFontLoader::inspectPresets(const std::string& path) {
    std::vector<SoundFontPresetInfo> result;
    if (path.empty()) return result;
#if TM_HAS_TSF
    tsf* temp = tsf_load_filename(path.c_str());
    if (!temp) return result;
    const int count = std::max(0, tsf_get_presetcount(temp));
    result.reserve(static_cast<std::size_t>(count));
    for (int i = 0; i < count; ++i) {
        const auto& preset = temp->presets[i];
        result.push_back({std::string(preset.presetName), static_cast<int>(preset.bank),
                          static_cast<int>(preset.preset), i});
    }
    tsf_close(temp);
#endif
    return result;
}

bool SoundFontLoader::loadSoundFont(const std::string& path, float sampleRate) {
    if (path.empty()) return false;
#if TM_HAS_TSF
    tsf* loaded = tsf_load_filename(path.c_str());
    if (!loaded) return false;
    const int outputRate = sampleRate > 1000.0f ? static_cast<int>(sampleRate) : 48000;
    tsf_set_output(loaded, TSF_STEREO_INTERLEAVED, outputRate, 0.0f);
    std::lock_guard<std::mutex> lock(mutex_);
    if (tsf_) tsf_close(tsf_);
    tsf_ = loaded;
    loadedPath_ = path;
    sampleRate_ = outputRate;
    activeKeyNote_ = soundingNote_ = -1;
    glideRemainingFrames_ = 0;
    baseTranspose_ = glideBend_ = targetGlideBend_ = 0.0f;
    tsf_channel_set_bank_preset(tsf_, kTsfChannel, 0, 0);
    tsf_channel_set_pitchrange(tsf_, kTsfChannel, 48.0f);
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
    activeKeyNote_ = soundingNote_ = -1;
    glideRemainingFrames_ = 0;
    glideBend_ = targetGlideBend_ = 0.0f;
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

void SoundFontLoader::setPresetIndex(int presetIndex) {
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_) {
        const int count = tsf_get_presetcount(tsf_);
        const int safeIndex = (presetIndex >= 0 && presetIndex < count) ? presetIndex : 0;
        if (count > 0) tsf_channel_set_presetindex(tsf_, kTsfChannel, safeIndex);
    }
#else
    (void)presetIndex;
#endif
}

void SoundFontLoader::setTranspose(float semitones) {
    std::lock_guard<std::mutex> lock(mutex_);
    baseTranspose_ = std::clamp(semitones, -48.0f, 48.0f);
#if TM_HAS_TSF
    if (tsf_) {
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

void SoundFontLoader::setSustain(bool down) {
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_) tsf_channel_set_sustain(tsf_, kTsfChannel, down ? 1 : 0);
#else
    (void)down;
#endif
}

void SoundFontLoader::controlChange(int controller, int value) {
    if (controller < 0 || controller > 127 || value < 0 || value > 127) return;
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_) tsf_channel_midi_control(tsf_, kTsfChannel, controller, value);
#endif
}

void SoundFontLoader::allNotesOff() {
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_) tsf_channel_sounds_off_all(tsf_, kTsfChannel);
#endif
    activeKeyNote_ = soundingNote_ = -1;
    glideRemainingFrames_ = 0;
    glideBend_ = targetGlideBend_ = 0.0f;
}

void SoundFontLoader::noteOn(int note, float velocity) {
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_ && note >= 0 && note <= 127 && velocity > 0.0f) {
        if (monophonicGlide_ && activeKeyNote_ >= 0 && soundingNote_ >= 0) {
            activeKeyNote_ = note;
            targetGlideBend_ = static_cast<float>(note - soundingNote_);
            glideRemainingFrames_ = static_cast<int>(glideTimeMs_ * 0.001f * static_cast<float>(sampleRate_));
            if (glideRemainingFrames_ <= 0) glideBend_ = targetGlideBend_;
        } else {
            activeKeyNote_ = note;
            soundingNote_ = note;
            glideBend_ = targetGlideBend_ = 0.0f;
            glideRemainingFrames_ = 0;
            tsf_channel_note_on(tsf_, kTsfChannel, note, std::clamp(velocity, 0.0f, 1.0f));
        }
    }
#else
    (void)note; (void)velocity;
#endif
}

void SoundFontLoader::noteOff(int note) {
    std::lock_guard<std::mutex> lock(mutex_);
#if TM_HAS_TSF
    if (tsf_ && note >= 0 && note <= 127) {
        if (monophonicGlide_) {
            if (note == activeKeyNote_ && soundingNote_ >= 0) {
                tsf_channel_note_off(tsf_, kTsfChannel, soundingNote_);
                activeKeyNote_ = soundingNote_ = -1;
                glideRemainingFrames_ = 0;
                glideBend_ = targetGlideBend_ = 0.0f;
                const int wheel = std::clamp(static_cast<int>(8192.0f + (baseTranspose_ / 48.0f) * 8192.0f), 0, 16383);
                tsf_channel_set_pitchwheel(tsf_, kTsfChannel, wheel);
            }
        } else {
            tsf_channel_note_off(tsf_, kTsfChannel, note);
        }
    }
#else
    (void)note;
#endif
}

void SoundFontLoader::renderSamples(float* buffer, int frames) {
    if (!buffer || frames <= 0) return;
    std::unique_lock<std::mutex> lock(mutex_, std::try_to_lock);
    if (!lock.owns_lock()) {
        std::fill(buffer, buffer + frames * 2, 0.0f);
        return;
    }
#if TM_HAS_TSF
    if (tsf_) {
        int offset = 0;
        while (offset < frames) {
            const int block = std::min(32, frames - offset);
            if (glideRemainingFrames_ > 0) {
                const int advance = std::min(block, glideRemainingFrames_);
                glideBend_ += (targetGlideBend_ - glideBend_) *
                    (static_cast<float>(advance) / static_cast<float>(glideRemainingFrames_));
                glideRemainingFrames_ -= advance;
                if (glideRemainingFrames_ == 0) glideBend_ = targetGlideBend_;
                const float total = std::clamp(baseTranspose_ + glideBend_, -48.0f, 48.0f);
                const int wheel = std::clamp(static_cast<int>(8192.0f + (total / 48.0f) * 8192.0f), 0, 16383);
                tsf_channel_set_pitchwheel(tsf_, kTsfChannel, wheel);
            }
            tsf_render_float(tsf_, buffer + offset * 2, block, 0);
            offset += block;
        }
        return;
    }
#endif
    std::fill(buffer, buffer + frames * 2, 0.0f);
}
} // namespace tmt::sf

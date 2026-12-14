#include "engine/EngineCore.h"
#include <algorithm>
#include <cmath>

namespace tm::engine {

EngineCore::EngineCore() : voiceManager_(64) {
    for (int i = 0; i < kMaxLayers; ++i) {
        layerPeaks_[i].store(0.0f, std::memory_order_relaxed);
    }
}

void EngineCore::setMasterVolume(float vol) {
    masterVol_.store(std::clamp(vol, 0.0f, 1.0f), std::memory_order_relaxed);
}

float EngineCore::masterVolume() const {
    return masterVol_.load(std::memory_order_relaxed);
}

void EngineCore::setMuted(bool muted) {
    muted_.store(muted, std::memory_order_relaxed);
}

bool EngineCore::isMuted() const {
    return muted_.load(std::memory_order_relaxed);
}

void EngineCore::setSustain(bool sustain) {
    sustain_.store(sustain, std::memory_order_relaxed);
    if (!sustain) {
        // Gancho futuro para libertar notas sustentadas após soltar o pedal
    }
}

bool EngineCore::isSustain() const {
    return sustain_.load(std::memory_order_relaxed);
}

void EngineCore::setPitchBend(float bend) {
    pitchBend_.store(std::clamp(bend, -1.0f, 1.0f), std::memory_order_relaxed);
}

float EngineCore::pitchBend() const {
    return pitchBend_.load(std::memory_order_relaxed);
}

void EngineCore::setLayerParams(int layerIndex, const tm::dsp::LayerParams& params) {
    if (layerIndex < 0 || layerIndex >= kMaxLayers) return;
    layerParams_[layerIndex] = params;
    layerEqReverb_[layerIndex].configure(
        params.bass,
        params.mid,
        params.treble,
        params.reverb
    );
}

tm::dsp::LayerParams EngineCore::layerParams(int layerIndex) const {
    if (layerIndex < 0 || layerIndex >= kMaxLayers) return tm::dsp::LayerParams{};
    return layerParams_[layerIndex];
}

void EngineCore::setLayerSoundFontPath(int layerIndex, const std::string& path) {
    if (layerIndex < 0 || layerIndex >= kMaxLayers) return;
    sfRegistry_.registerPath(layerIndex, path);
}

void EngineCore::noteOn(int layerIndex, int note, float velocity) {
    if (layerIndex < 0 || layerIndex >= kMaxLayers) return;
    const int safeNote = std::clamp(note, 0, 127);
    const float safeVel = std::clamp(velocity, 0.0f, 1.0f);
    voiceManager_.allocateVoice(layerIndex, safeNote, safeVel);
}

void EngineCore::noteOff(int note) {
    if (sustain_.load(std::memory_order_relaxed)) return;
    voiceManager_.releaseNote(std::clamp(note, 0, 127));
}

void EngineCore::allNotesOff() {
    voiceManager_.allNotesOff();
}

void EngineCore::processStereoBlock(float* interleavedStereo, int numFrames, int sampleRate) {
    if (!interleavedStereo || numFrames <= 0) return;

    const bool isMuted = muted_.load(std::memory_order_relaxed);
    const float masterGain = isMuted ? 0.0f : masterVol_.load(std::memory_order_relaxed);

    for (int i = 0; i < kMaxLayers; ++i) {
        layerEqReverb_[i].setSampleRate(sampleRate > 0 ? static_cast<float>(sampleRate) : 48000.0f);
    }

    for (int f = 0; f < numFrames; ++f) {
        float mixL = 0.0f;
        float mixR = 0.0f;

        for (int l = 0; l < kMaxLayers; ++l) {
            const auto& p = layerParams_[l];
            const float effectiveGain = p.volume * p.crossfadeGain * masterGain;
            float inL = interleavedStereo[f * 2] * effectiveGain;
            float inR = interleavedStereo[f * 2 + 1] * effectiveGain;

            float outL = inL;
            float outR = inR;
            layerEqReverb_[l].processSample(inL, inR, outL, outR);
            tm::dsp::AudioDsp::applyPan(outL, outR, p.pan, outL, outR);

            const float framePeak = std::max(std::abs(outL), std::abs(outR));
            const float prevPeak = layerPeaks_[l].load(std::memory_order_relaxed);
            layerPeaks_[l].store(
                tm::dsp::AudioDsp::updatePeak(prevPeak, framePeak),
                std::memory_order_relaxed
            );

            mixL += outL;
            mixR += outR;
        }

        interleavedStereo[f * 2] = tm::dsp::AudioDsp::softLimit(mixL);
        interleavedStereo[f * 2 + 1] = tm::dsp::AudioDsp::softLimit(mixR);
    }

    voiceManager_.stepAge();
}

int EngineCore::activeVoiceCount() const {
    return voiceManager_.activeCount();
}

float EngineCore::layerPeak(int layerIndex) const {
    if (layerIndex < 0 || layerIndex >= kMaxLayers) return 0.0f;
    return layerPeaks_[layerIndex].load(std::memory_order_relaxed);
}

} // namespace tm::engine

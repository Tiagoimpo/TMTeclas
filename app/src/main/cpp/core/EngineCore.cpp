#include "EngineCore.h"

namespace tmt::core {

namespace {
float clamp01(float v) {
    return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
}
} // namespace

void EngineCore::setSampleRate(int sampleRate) {
    if (sampleRate > 0) {
        sampleRate_.store(sampleRate);
    }
}

int EngineCore::getSampleRate() const {
    return sampleRate_.load();
}

void EngineCore::setMasterVolume(float volume) {
    masterVolume_.store(clamp01(volume));
}

float EngineCore::getMasterVolume() const {
    return masterVolume_.load();
}

void EngineCore::setPitchBend(float semitones) {
    float clamped = semitones < -24.0f ? -24.0f : (semitones > 24.0f ? 24.0f : semitones);
    pitchBendSemitones_.store(clamped);
}

float EngineCore::getPitchBend() const {
    return pitchBendSemitones_.load();
}

void EngineCore::setSustain(bool down) {
    sustainDown_.store(down);
}

bool EngineCore::isSustainDown() const {
    return sustainDown_.load();
}

void EngineCore::setReverbMix(float mix) {
    reverbMix_.store(clamp01(mix));
}

float EngineCore::getReverbMix() const {
    return reverbMix_.load();
}

void EngineCore::setLayerConfig(int layerIndex, const LayerConfig& cfg) {
    if (layerIndex < 0 || layerIndex >= kMaxLayers) {
        return;
    }
    LayerConfig sanitized = cfg;
    sanitized.gain = clamp01(cfg.gain);
    sanitized.pan = cfg.pan < -1.0f ? -1.0f : (cfg.pan > 1.0f ? 1.0f : cfg.pan);
    sanitized.reverbSend = clamp01(cfg.reverbSend);
    layers_[layerIndex] = sanitized;
}

LayerConfig EngineCore::getLayerConfig(int layerIndex) const {
    if (layerIndex < 0 || layerIndex >= kMaxLayers) {
        return LayerConfig{};
    }
    return layers_[layerIndex];
}

} // namespace tmt::core

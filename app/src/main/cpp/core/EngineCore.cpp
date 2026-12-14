#include "EngineCore.h"

namespace {
float clamp01(float v) {
    return v < 0.0f ? 0.0f : (v > 1.0f ? 1.0f : v);
}
} // namespace

void tm::core::EngineCore::setSampleRate(int sampleRate) {
    if (sampleRate > 0) {
        sampleRate_.store(sampleRate);
    }
}

int tm::core::EngineCore::getSampleRate() const {
    return sampleRate_.load();
}

void tm::core::EngineCore::setMasterVolume(float volume) {
    masterVolume_.store(clamp01(volume));
}

float tm::core::EngineCore::getMasterVolume() const {
    return masterVolume_.load();
}

void tm::core::EngineCore::setPitchBend(float semitones) {
    float clamped = semitones < -24.0f ? -24.0f : (semitones > 24.0f ? 24.0f : semitones);
    pitchBendSemitones_.store(clamped);
}

float tm::core::EngineCore::getPitchBend() const {
    return pitchBendSemitones_.load();
}

void tm::core::EngineCore::setSustain(bool down) {
    sustainDown_.store(down);
}

bool tm::core::EngineCore::isSustainDown() const {
    return sustainDown_.load();
}

void tm::core::EngineCore::setReverbMix(float mix) {
    reverbMix_.store(clamp01(mix));
}

float tm::core::EngineCore::getReverbMix() const {
    return reverbMix_.load();
}

void tm::core::EngineCore::setLayerConfig(int layerIndex, const LayerConfig& cfg) {
    if (layerIndex < 0 || layerIndex >= kMaxLayers) return;
    layers_[layerIndex] = cfg;
    layers_[layerIndex].gain = clamp01(cfg.gain);
    layers_[layerIndex].pan = cfg.pan < -1.0f ? -1.0f : (cfg.pan > 1.0f ? 1.0f : cfg.pan);
    layers_[layerIndex].reverbSend = clamp01(cfg.reverbSend);
}

tm::core::LayerConfig tm::core::EngineCore::getLayerConfig(int layerIndex) const {
    if (layerIndex < 0 || layerIndex >= kMaxLayers) {
        return LayerConfig{};
    }
    return layers_[layerIndex];
}

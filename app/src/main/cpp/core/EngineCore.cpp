#include "EngineCore.h"
#include <algorithm>

namespace tmt::core {

namespace {
float clamp01(float v) { return std::clamp(v, 0.0f, 1.0f); }
}

void EngineCore::setSampleRate(int v) { if (v > 0) sampleRate_.store(v, std::memory_order_relaxed); }
int EngineCore::getSampleRate() const { return sampleRate_.load(std::memory_order_relaxed); }
void EngineCore::setMasterVolume(float v) { masterVolume_.store(clamp01(v), std::memory_order_relaxed); }
float EngineCore::getMasterVolume() const { return masterVolume_.load(std::memory_order_relaxed); }
void EngineCore::setPitchBend(float v) { pitchBendSemitones_.store(std::clamp(v, -24.0f, 24.0f), std::memory_order_relaxed); }
float EngineCore::getPitchBend() const { return pitchBendSemitones_.load(std::memory_order_relaxed); }
void EngineCore::setSustain(bool v) { sustainDown_.store(v, std::memory_order_relaxed); }
bool EngineCore::isSustainDown() const { return sustainDown_.load(std::memory_order_relaxed); }
void EngineCore::setReverbMix(float v) { reverbMix_.store(clamp01(v), std::memory_order_relaxed); }
float EngineCore::getReverbMix() const { return reverbMix_.load(std::memory_order_relaxed); }

void EngineCore::setLayerConfig(int i, const LayerConfig& c) {
    if (i < 0 || i >= kMaxLayers) return;
    auto& a = layers_[i];
    a.enabled.store(c.enabled, std::memory_order_relaxed);
    a.gain.store(clamp01(c.gain), std::memory_order_relaxed);
    a.pan.store(std::clamp(c.pan, -1.0f, 1.0f), std::memory_order_relaxed);
    a.bassDb.store(std::clamp(c.bassDb, -18.0f, 18.0f), std::memory_order_relaxed);
    a.midDb.store(std::clamp(c.midDb, -18.0f, 18.0f), std::memory_order_relaxed);
    a.trebleDb.store(std::clamp(c.trebleDb, -18.0f, 18.0f), std::memory_order_relaxed);
    a.reverbSend.store(clamp01(c.reverbSend), std::memory_order_relaxed);
    a.bank.store(std::max(0, c.bank), std::memory_order_relaxed);
    a.preset.store(std::max(0, c.preset), std::memory_order_relaxed);
    a.transpose.store(std::clamp(c.transpose, -48, 48), std::memory_order_relaxed);
}

LayerConfig EngineCore::getLayerConfig(int i) const {
    LayerConfig c;
    if (i < 0 || i >= kMaxLayers) return c;
    const auto& a = layers_[i];
    c.enabled = a.enabled.load(std::memory_order_relaxed);
    c.gain = a.gain.load(std::memory_order_relaxed);
    c.pan = a.pan.load(std::memory_order_relaxed);
    c.bassDb = a.bassDb.load(std::memory_order_relaxed);
    c.midDb = a.midDb.load(std::memory_order_relaxed);
    c.trebleDb = a.trebleDb.load(std::memory_order_relaxed);
    c.reverbSend = a.reverbSend.load(std::memory_order_relaxed);
    c.bank = a.bank.load(std::memory_order_relaxed);
    c.preset = a.preset.load(std::memory_order_relaxed);
    c.transpose = a.transpose.load(std::memory_order_relaxed);
    return c;
}

} // namespace tmt::core

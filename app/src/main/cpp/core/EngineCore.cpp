#include "EngineCore.h"
#include <algorithm>

namespace tmt::core {
namespace {
float clamp01(float v) { return std::clamp(v, 0.0f, 1.0f); }
float clampPan(float v) { return std::clamp(v, -1.0f, 1.0f); }
float clampTranspose(float v) { return std::clamp(v, -48.0f, 48.0f); }
bool validLayer(int i) { return i >= 0 && i < kMaxLayers; }
}

void EngineCore::setSampleRate(int v) { if (v > 0) sampleRate_.store(v); }
int EngineCore::getSampleRate() const { return sampleRate_.load(); }
void EngineCore::setMasterVolume(float v) { masterVolume_.store(clamp01(v)); }
float EngineCore::getMasterVolume() const { return masterVolume_.load(); }
void EngineCore::setPitchBend(float v) { pitchBendSemitones_.store(std::clamp(v, -24.0f, 24.0f)); }
float EngineCore::getPitchBend() const { return pitchBendSemitones_.load(); }
void EngineCore::setSustain(bool v) { sustainDown_.store(v); }
bool EngineCore::isSustainDown() const { return sustainDown_.load(); }
void EngineCore::setReverbMix(float v) { reverbMix_.store(clamp01(v)); }
float EngineCore::getReverbMix() const { return reverbMix_.load(); }

void EngineCore::setLayerConfig(int i, const LayerConfig& c) {
    if (!validLayer(i)) return;
    auto& a = layers_[i];
    a.enabled.store(c.enabled);
    a.gain.store(clamp01(c.gain));
    a.pan.store(clampPan(c.pan));
    a.transpose.store(clampTranspose(c.transpose));
    a.bassDb.store(std::clamp(c.bassDb, -18.0f, 18.0f));
    a.midDb.store(std::clamp(c.midDb, -18.0f, 18.0f));
    a.trebleDb.store(std::clamp(c.trebleDb, -18.0f, 18.0f));
    a.reverbSend.store(clamp01(c.reverbSend));
    a.bank.store(std::max(0, c.bank));
    a.preset.store(std::max(0, c.preset));
}
LayerConfig EngineCore::getLayerConfig(int i) const {
    LayerConfig c;
    if (!validLayer(i)) { c.enabled = false; c.gain = 0.0f; return c; }
    const auto& a = layers_[i];
    c.enabled = a.enabled.load();
    c.gain = a.gain.load();
    c.pan = a.pan.load();
    c.transpose = a.transpose.load();
    c.bassDb = a.bassDb.load();
    c.midDb = a.midDb.load();
    c.trebleDb = a.trebleDb.load();
    c.reverbSend = a.reverbSend.load();
    c.bank = a.bank.load();
    c.preset = a.preset.load();
    return c;
}
void EngineCore::setLayerEnabled(int i, bool v) { if (validLayer(i)) layers_[i].enabled.store(v); }
void EngineCore::setLayerVolume(int i, float v) { if (validLayer(i)) layers_[i].gain.store(clamp01(v)); }
void EngineCore::setLayerPan(int i, float v) { if (validLayer(i)) layers_[i].pan.store(clampPan(v)); }
void EngineCore::setLayerTranspose(int i, float v) { if (validLayer(i)) layers_[i].transpose.store(clampTranspose(v)); }
void EngineCore::setLayerPreset(int i, int b, int p) {
    if (!validLayer(i)) return;
    layers_[i].bank.store(std::max(0, b));
    layers_[i].preset.store(std::max(0, p));
}
} // namespace tmt::core

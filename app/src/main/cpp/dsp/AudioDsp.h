#pragma once

#include <cmath>

namespace tm::dsp {

struct LayerParams {
    float volume = 0.85f;
    float pan = 0.0f;         // -1.0 (esq) a +1.0 (dir)
    float bass = 0.5f;        // 0.0 a 1.0
    float mid = 0.5f;         // 0.0 a 1.0
    float treble = 0.5f;      // 0.0 a 1.0
    float reverb = 0.0f;      // 0.0 a 1.0
    float crossfadeGain = 1.0f;
    float peakLevel = 0.0f;
};

class AudioDsp {
public:
    static inline float softLimit(float sample) {
        // Limitador suave por tangente hiperbólica para evitar estalos e clipping
        return std::tanh(sample * 1.15f) / std::tanh(1.15f);
    }

    static inline void applyPan(float monoOrL, float monoOrR, float pan, float& outL, float& outR) {
        const float clampedPan = pan < -1.0f ? -1.0f : (pan > 1.0f ? 1.0f : pan);
        const float angle = (clampedPan + 1.0f) * 0.25f * 3.14159265f;
        outL = monoOrL * std::cos(angle);
        outR = monoOrR * std::sin(angle);
    }

    static inline float updatePeak(float currentPeak, float sampleAbs, float decay = 0.9992f) {
        if (sampleAbs > currentPeak) return sampleAbs;
        const float decayed = currentPeak * decay;
        return decayed < 0.0001f ? 0.0f : decayed;
    }
};

} // namespace tm::dsp

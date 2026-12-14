#pragma once

#include <array>

namespace tm::dsp {

class EqAndReverb {
public:
    void setSampleRate(float sampleRate);
    void configure(float bass01, float mid01, float treble01, float reverb01);
    void processSample(float inL, float inR, float& outL, float& outR);

private:
    float sampleRate_ = 48000.0f;
    float bassGain_ = 1.0f;
    float midGain_ = 1.0f;
    float trebleGain_ = 1.0f;
    float reverbMix_ = 0.0f;

    float lowStateL_ = 0.0f;
    float lowStateR_ = 0.0f;
    float highStateL_ = 0.0f;
    float highStateR_ = 0.0f;

    // Pequeno atraso simples para eco/reverb leve por camada
    static constexpr int kDelayLen = 4096;
    std::array<float, kDelayLen> delayL_{};
    std::array<float, kDelayLen> delayR_{};
    int delayIdx_ = 0;
};

} // namespace tm::dsp

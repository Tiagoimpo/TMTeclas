#include "dsp/EqAndReverb.h"
#include <algorithm>
#include <cmath>

namespace tm::dsp {

void EqAndReverb::setSampleRate(float sampleRate) {
    if (sampleRate > 8000.0f) {
        sampleRate_ = sampleRate;
    }
}

void EqAndReverb::configure(float bass01, float mid01, float treble01, float reverb01) {
    bassGain_ = 0.2f + std::clamp(bass01, 0.0f, 1.0f) * 1.6f;
    midGain_ = 0.3f + std::clamp(mid01, 0.0f, 1.0f) * 1.4f;
    trebleGain_ = 0.2f + std::clamp(treble01, 0.0f, 1.0f) * 1.6f;
    reverbMix_ = std::clamp(reverb01, 0.0f, 1.0f) * 0.45f;
}

void EqAndReverb::processSample(float inL, float inR, float& outL, float& outR) {
    const float lpAlpha = std::clamp(180.0f / sampleRate_, 0.001f, 0.5f);
    const float hpAlpha = std::clamp(3200.0f / sampleRate_, 0.01f, 0.9f);

    lowStateL_ += lpAlpha * (inL - lowStateL_);
    lowStateR_ += lpAlpha * (inR - lowStateR_);

    const float hpRawL = inL - (lowStateL_);
    const float hpRawR = inR - (lowStateR_);
    highStateL_ += hpAlpha * (hpRawL - highStateL_);
    highStateR_ += hpAlpha * (hpRawR - highStateR_);

    const float midL = (inL - lowStateL_) - highStateL_;
    const float midR = (inR - lowStateR_) - highStateR_;

    const float eqL = lowStateL_ * bassGain_ + midL * midGain_ + highStateL_ * trebleGain_;
    const float eqR = lowStateR_ * bassGain_ + midR * midGain_ + highStateR_ * trebleGain_;

    const int readIdx = (delayIdx_ + 1) % kDelayLen;
    const float wetL = delayL_[readIdx];
    const float wetR = delayR_[readIdx];

    delayL_[delayIdx_] = std::clamp(eqL + wetL * 0.35f, -2.0f, 2.0f);
    delayR_[delayIdx_] = std::clamp(eqR + wetR * 0.35f, -2.0f, 2.0f);
    delayIdx_ = (delayIdx_ + 1) % kDelayLen;

    outL = eqL * (1.0f - reverbMix_ * 0.5f) + wetL * reverbMix_;
    outR = eqR * (1.0f - reverbMix_ * 0.5f) + wetR * reverbMix_;
}

} // namespace tm::dsp

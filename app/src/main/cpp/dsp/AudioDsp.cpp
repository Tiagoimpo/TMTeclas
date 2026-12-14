#include "AudioDsp.h"
#include <algorithm>

namespace tmt::dsp {

namespace {
constexpr float kPi = 3.14159265358979323846f;
constexpr float kTwoPi = 6.28318530717958647692f;
} // namespace

void BiquadFilter::setCoeffs(float b0, float b1, float b2, float a0, float a1, float a2) {
    if (std::abs(a0) < 1e-7f) return;
    b0_ = b0 / a0;
    b1_ = b1 / a0;
    b2_ = b2 / a0;
    a1_ = a1 / a0;
    a2_ = a2 / a0;
}

void BiquadFilter::setLowShelf(float sampleRate, float freq, float gainDb) {
    float a = std::pow(10.0f, gainDb / 40.0f);
    float w0 = kTwoPi * freq / sampleRate;
    float cosw = std::cos(w0);
    float sinw = std::sin(w0);
    float alpha = sinw / 2.0f * std::sqrt((a + 1.0f / a) * (1.0f / 0.707f - 1.0f) + 2.0f);
    float twoSqrtAAlpha = 2.0f * std::sqrt(a) * alpha;

    setCoeffs(
        a * ((a + 1.0f) - (a - 1.0f) * cosw + twoSqrtAAlpha),
        2.0f * a * ((a - 1.0f) - (a + 1.0f) * cosw),
        a * ((a + 1.0f) - (a - 1.0f) * cosw - twoSqrtAAlpha),
        (a + 1.0f) + (a - 1.0f) * cosw + twoSqrtAAlpha,
        -2.0f * ((a - 1.0f) + (a + 1.0f) * cosw),
        (a + 1.0f) + (a - 1.0f) * cosw - twoSqrtAAlpha
    );
}

void BiquadFilter::setPeaking(float sampleRate, float freq, float q, float gainDb) {
    float a = std::pow(10.0f, gainDb / 40.0f);
    float w0 = kTwoPi * freq / sampleRate;
    float cosw = std::cos(w0);
    float sinw = std::sin(w0);
    float alpha = sinw / (2.0f * std::max(0.1f, q));

    setCoeffs(
        1.0f + alpha * a,
        -2.0f * cosw,
        1.0f - alpha * a,
        1.0f + alpha / a,
        -2.0f * cosw,
        1.0f - alpha / a
    );
}

void BiquadFilter::setHighShelf(float sampleRate, float freq, float gainDb) {
    float a = std::pow(10.0f, gainDb / 40.0f);
    float w0 = kTwoPi * freq / sampleRate;
    float cosw = std::cos(w0);
    float sinw = std::sin(w0);
    float alpha = sinw / 2.0f * std::sqrt((a + 1.0f / a) * (1.0f / 0.707f - 1.0f) + 2.0f);
    float twoSqrtAAlpha = 2.0f * std::sqrt(a) * alpha;

    setCoeffs(
        a * ((a + 1.0f) + (a - 1.0f) * cosw + twoSqrtAAlpha),
        -2.0f * a * ((a - 1.0f) + (a + 1.0f) * cosw),
        a * ((a + 1.0f) + (a - 1.0f) * cosw - twoSqrtAAlpha),
        (a + 1.0f) - (a - 1.0f) * cosw + twoSqrtAAlpha,
        2.0f * ((a - 1.0f) - (a + 1.0f) * cosw),
        (a + 1.0f) - (a - 1.0f) * cosw - twoSqrtAAlpha
    );
}

void BiquadFilter::reset() {
    z1_ = 0.0f;
    z2_ = 0.0f;
}

float BiquadFilter::process(float x) {
    float y = b0_ * x + z1_;
    z1_ = b1_ * x - a1_ * y + z2_;
    z2_ = b2_ * x - a2_ * y;
    return y;
}

void Eq3Band::configure(float sampleRate, float bassDb, float midDb, float trebleDb) {
    if (sampleRate == lastSr_ && bassDb == lastBass_ && midDb == lastMid_ && trebleDb == lastTreble_) {
        return;
    }
    lastSr_ = sampleRate;
    lastBass_ = bassDb;
    lastMid_ = midDb;
    lastTreble_ = trebleDb;

    low_.setLowShelf(sampleRate, 140.0f, bassDb);
    mid_.setPeaking(sampleRate, 1100.0f, 1.0f, midDb);
    high_.setHighShelf(sampleRate, 4800.0f, trebleDb);
}

void Eq3Band::reset() {
    low_.reset();
    mid_.reset();
    high_.reset();
}

float Eq3Band::process(float x) {
    return high_.process(mid_.process(low_.process(x)));
}

void StereoReverb::setSampleRate(float sampleRate) {
    if (sampleRate > 0.0f) {
        ensureBuffers(sampleRate);
    }
}

void StereoReverb::setMix(float mix) {
    mix_ = std::clamp(mix, 0.0f, 1.0f);
}

void StereoReverb::ensureBuffers(float sampleRate) {
    if (sampleRate == sampleRate_ && !bufL_.empty() && !bufR_.empty()) {
        return;
    }
    sampleRate_ = sampleRate;
    size_t lenL = std::max<size_t>(1, static_cast<size_t>(sampleRate * 0.047f));
    size_t lenR = std::max<size_t>(1, static_cast<size_t>(sampleRate * 0.059f));
    bufL_.assign(lenL, 0.0f);
    bufR_.assign(lenR, 0.0f);
    idxL_ = 0;
    idxR_ = 0;
    lpL_ = 0.0f;
    lpR_ = 0.0f;
}

void StereoReverb::processStereo(float inL, float inR, float& outL, float& outR) {
    if (bufL_.empty() || bufR_.empty()) {
        ensureBuffers(sampleRate_);
    }

    float delayedL = bufL_[idxL_];
    float delayedR = bufR_[idxR_];

    lpL_ = 0.72f * lpL_ + 0.28f * delayedL;
    lpR_ = 0.72f * lpR_ + 0.28f * delayedR;

    constexpr float kFeedback = 0.62f;
    bufL_[idxL_] = inL + lpR_ * kFeedback;
    bufR_[idxR_] = inR + lpL_ * kFeedback;

    idxL_ = (idxL_ + 1) % bufL_.size();
    idxR_ = (idxR_ + 1) % bufR_.size();

    outL = inL * (1.0f - mix_) + delayedL * mix_;
    outR = inR * (1.0f - mix_) + delayedR * mix_;
}

void AudioDsp::applyPan(float monoIn, float pan, float& outL, float& outR) {
    float p = std::clamp(pan, -1.0f, 1.0f);
    float angle = (p + 1.0f) * 0.25f * kPi;
    outL = monoIn * std::cos(angle);
    outR = monoIn * std::sin(angle);
}

float AudioDsp::softLimit(float x) {
    return std::tanh(x);
}

} // namespace tmt::dsp

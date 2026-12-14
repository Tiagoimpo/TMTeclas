#include "AudioDsp.h"

#include <algorithm>
#include <cmath>

namespace tmt::dsp {

namespace {
constexpr double kPi = 3.14159265358979323846;
} // namespace

void BiquadEq3Band::updateCoefficients(float bassDb, float midDb, float trebleDb) noexcept {
    const double sr = static_cast<double>(sampleRate_);

    {
        const double f0 = 110.0;
        const double A = std::pow(10.0, static_cast<double>(bassDb) / 40.0);
        const double w0 = 2.0 * kPi * f0 / sr;
        const double cosW = std::cos(w0);
        const double sinW = std::sin(w0);
        const double alpha = sinW / 2.0 * std::sqrt((A + 1.0 / A) * (1.0 / 0.707 - 1.0) + 2.0);
        const double twoSqrtAAlpha = 2.0 * std::sqrt(A) * alpha;
        const double a0 = (A + 1.0) + (A - 1.0) * cosW + twoSqrtAAlpha;

        low_.b0 = (A * ((A + 1.0) - (A - 1.0) * cosW + twoSqrtAAlpha)) / a0;
        low_.b1 = (2.0 * A * ((A - 1.0) - (A + 1.0) * cosW)) / a0;
        low_.b2 = (A * ((A + 1.0) - (A - 1.0) * cosW - twoSqrtAAlpha)) / a0;
        low_.a1 = (-2.0 * ((A - 1.0) + (A + 1.0) * cosW)) / a0;
        low_.a2 = ((A + 1.0) + (A - 1.0) * cosW - twoSqrtAAlpha) / a0;
    }

    {
        const double f0 = 1200.0;
        const double A = std::pow(10.0, static_cast<double>(midDb) / 40.0);
        const double w0 = 2.0 * kPi * f0 / sr;
        const double cosW = std::cos(w0);
        const double sinW = std::sin(w0);
        const double alpha = sinW / 2.0;
        const double a0 = 1.0 + alpha / A;

        mid_.b0 = (1.0 + alpha * A) / a0;
        mid_.b1 = (-2.0 * cosW) / a0;
        mid_.b2 = (1.0 - alpha * A) / a0;
        mid_.a1 = (-2.0 * cosW) / a0;
        mid_.a2 = (1.0 - alpha / A) / a0;
    }

    {
        const double f0 = 6500.0;
        const double A = std::pow(10.0, static_cast<double>(trebleDb) / 40.0);
        const double w0 = 2.0 * kPi * f0 / sr;
        const double cosW = std::cos(w0);
        const double sinW = std::sin(w0);
        const double alpha = sinW / 2.0 * std::sqrt((A + 1.0 / A) * (1.0 / 0.707 - 1.0) + 2.0);
        const double twoSqrtAAlpha = 2.0 * std::sqrt(A) * alpha;
        const double a0 = (A + 1.0) - (A - 1.0) * cosW + twoSqrtAAlpha;

        high_.b0 = (A * ((A + 1.0) + (A - 1.0) * cosW + twoSqrtAAlpha)) / a0;
        high_.b1 = (-2.0 * A * ((A - 1.0) + (A + 1.0) * cosW)) / a0;
        high_.b2 = (A * ((A + 1.0) + (A - 1.0) * cosW - twoSqrtAAlpha)) / a0;
        high_.a1 = (2.0 * ((A - 1.0) - (A + 1.0) * cosW)) / a0;
        high_.a2 = ((A + 1.0) - (A - 1.0) * cosW - twoSqrtAAlpha) / a0;
    }
}

void StereoReverb::setSampleRate(float sampleRate) {
    ensureBuffers(sampleRate);
}

void StereoReverb::setMix(float mix) {
    mix_ = std::clamp(mix, 0.0f, 1.0f);
}

void StereoReverb::reset() noexcept {
    std::fill(bufL_.begin(), bufL_.end(), 0.0f);
    std::fill(bufR_.begin(), bufR_.end(), 0.0f);
    idxL_ = 0;
    idxR_ = 0;
    lpL_ = 0.0f;
    lpR_ = 0.0f;
}

void StereoReverb::ensureBuffers(float sampleRate) {
    const float sr = sampleRate > 1000.0f ? sampleRate : 48000.0f;
    const size_t nL = std::max<size_t>(16, static_cast<size_t>(sr * 0.043f));
    const size_t nR = std::max<size_t>(16, static_cast<size_t>(sr * 0.059f));
    if (sampleRate_ != sr || bufL_.size() != nL || bufR_.size() != nR) {
        sampleRate_ = sr;
        bufL_.assign(nL, 0.0f);
        bufR_.assign(nR, 0.0f);
        idxL_ = 0;
        idxR_ = 0;
        lpL_ = 0.0f;
        lpR_ = 0.0f;
    }
}

void StereoReverb::processStereo(float inL, float inR, float& outL, float& outR) {
    ensureBuffers(sampleRate_);

    const float cInL = flushDenormal(inL);
    const float cInR = flushDenormal(inR);

    if (mix_ <= 0.0001f || bufL_.empty() || bufR_.empty()) {
        outL = cInL;
        outR = cInR;
        return;
    }

    const float delayedL = bufL_[idxL_];
    const float delayedR = bufR_[idxR_];

    const float dampKeep = 1.0f - damping_;
    lpL_ = flushDenormal(lpL_ + dampKeep * (delayedL - lpL_));
    lpR_ = flushDenormal(lpR_ + dampKeep * (delayedR - lpR_));

    bufL_[idxL_] = flushDenormal(cInL + lpR_ * decay_);
    bufR_[idxR_] = flushDenormal(cInR + lpL_ * decay_);

    idxL_ = (idxL_ + 1) % bufL_.size();
    idxR_ = (idxR_ + 1) % bufR_.size();

    outL = flushDenormal(cInL * (1.0f - mix_) + lpL_ * mix_);
    outR = flushDenormal(cInR * (1.0f - mix_) + lpR_ * mix_);
}

void AudioDsp::applyPan(float monoIn, float pan, float& outL, float& outR) {
    const float clampedPan = std::clamp(pan, -1.0f, 1.0f);
    const float angle = (clampedPan + 1.0f) * 0.25f * static_cast<float>(kPi);
    outL = flushDenormal(monoIn * std::cos(angle));
    outR = flushDenormal(monoIn * std::sin(angle));
}

float AudioDsp::softLimit(float x) {
    const float clean = flushDenormal(x);
    constexpr float kDrive = 1.05f;
    return std::tanh(clean * kDrive) / std::tanh(kDrive);
}

} // namespace tmt::dsp

#pragma once

#include <algorithm>
#include <cmath>
#include <cstddef>
#include <vector>

namespace tmt::dsp {

inline float flushDenormal(float x) noexcept {
    constexpr float kTiny = 1.0e-20f;
    return (std::fabs(x) < kTiny) ? 0.0f : x;
}

class ParamSmoother {
public:
    void setSampleRate(float sampleRate) noexcept {
        sampleRate_ = sampleRate > 1000.0f ? sampleRate : 48000.0f;
        setSmoothingTimeMs(smoothingMs_);
    }

    void setSmoothingTimeMs(float ms) noexcept {
        smoothingMs_ = ms < 0.5f ? 0.5f : (ms > 250.0f ? 250.0f : ms);
        const float samples = (smoothingMs_ * 0.001f) * sampleRate_;
        coeff_ = samples > 1.0f ? (1.0f - std::exp(-1.0f / samples)) : 1.0f;
    }

    void snap(float value) noexcept {
        current_ = value;
        target_ = value;
    }

    void setTarget(float value) noexcept {
        target_ = value;
    }

    float target() const noexcept {
        return target_;
    }

    float next() noexcept {
        current_ = flushDenormal(current_ + coeff_ * (target_ - current_));
        if (std::fabs(target_ - current_) < 1.0e-6f) {
            current_ = target_;
        }
        return current_;
    }

private:
    float sampleRate_ = 48000.0f;
    float smoothingMs_ = 8.0f;
    float coeff_ = 0.01f;
    float current_ = 0.0f;
    float target_ = 0.0f;
};

class DcBlocker {
public:
    void setSampleRate(float sampleRate) noexcept {
        const float sr = sampleRate > 1000.0f ? sampleRate : 48000.0f;
        constexpr double kPi = 3.14159265358979323846;
        constexpr double fc = 18.0;
        r_ = static_cast<float>(std::exp(-2.0 * kPi * fc / static_cast<double>(sr)));
    }

    void reset() noexcept {
        x1L_ = x1R_ = y1L_ = y1R_ = 0.0f;
    }


    void configure(float sampleRate, float bassDb, float midDb, float trebleDb) noexcept {
        setSampleRate(sampleRate);
        const float b = std::clamp(bassDb, -18.0f, 18.0f);
        const float m = std::clamp(midDb, -18.0f, 18.0f);
        const float t = std::clamp(trebleDb, -18.0f, 18.0f);
        lastBass_ = b;
        lastMid_ = m;
        lastTreble_ = t;
        updateCoefficients(b, m, t);
    }

    // Realtime mono-compatible entry point for OboeAudioStream
    float process(float sample) noexcept {
        float l = flushDenormal(sample);
        float r = l;
        processStereo(l, r);
        return l;
    }

    void processStereo(float& ioL, float& ioR) noexcept {
        const float outL = flushDenormal(ioL - x1L_ + r_ * y1L_);
        x1L_ = flushDenormal(ioL);
        y1L_ = outL;
        ioL = outL;

        const float outR = flushDenormal(ioR - x1R_ + r_ * y1R_);
        x1R_ = flushDenormal(ioR);
        y1R_ = outR;
        ioR = outR;
    }

private:
    float r_ = 0.9976f;
    float x1L_ = 0.0f, x1R_ = 0.0f, y1L_ = 0.0f, y1R_ = 0.0f;
};

class BiquadEq3Band {
public:
    void setSampleRate(float sampleRate) noexcept {
        sampleRate_ = sampleRate > 1000.0f ? sampleRate : 48000.0f;
        lastBass_ = 999.0f;
        lastMid_ = 999.0f;
        lastTreble_ = 999.0f;
    }

    void reset() noexcept {
        z1LowL_ = z2LowL_ = z1LowR_ = z2LowR_ = 0.0;
        z1MidL_ = z2MidL_ = z1MidR_ = z2MidR_ = 0.0;
        z1HighL_ = z2HighL_ = z1HighR_ = z2HighR_ = 0.0;
    }

    void setGainsDb(float bassDb, float midDb, float trebleDb) noexcept {
        const float b = std::clamp(bassDb, -18.0f, 18.0f);
        const float m = std::clamp(midDb, -18.0f, 18.0f);
        const float t = std::clamp(trebleDb, -18.0f, 18.0f);
        if (b == lastBass_ && m == lastMid_ && t == lastTreble_) {
            return;
        }
        lastBass_ = b;
        lastMid_ = m;
        lastTreble_ = t;
        updateCoefficients(b, m, t);
    }

    void processStereo(float& ioL, float& ioR) noexcept {
        double l = static_cast<double>(ioL);
        double r = static_cast<double>(ioR);

        l = runBiquad(l, z1LowL_, z2LowL_, low_);
        r = runBiquad(r, z1LowR_, z2LowR_, low_);

        l = runBiquad(l, z1MidL_, z2MidL_, mid_);
        r = runBiquad(r, z1MidR_, z2MidR_, mid_);

        l = runBiquad(l, z1HighL_, z2HighL_, high_);
        r = runBiquad(r, z1HighR_, z2HighR_, high_);

        ioL = flushDenormal(static_cast<float>(l));
        ioR = flushDenormal(static_cast<float>(r));
    }

private:
    struct Coeffs {
        double b0 = 1.0, b1 = 0.0, b2 = 0.0, a1 = 0.0, a2 = 0.0;
    };

    static double runBiquad(double in, double& z1, double& z2, const Coeffs& c) noexcept {
        const double out = c.b0 * in + z1;
        z1 = c.b1 * in - c.a1 * out + z2;
        z2 = c.b2 * in - c.a2 * out;
        if (std::fabs(z1) < 1.0e-25) z1 = 0.0;
        if (std::fabs(z2) < 1.0e-25) z2 = 0.0;
        return out;
    }

    void updateCoefficients(float bassDb, float midDb, float trebleDb) noexcept;

    float sampleRate_ = 48000.0f;
    float lastBass_ = 999.0f;
    float lastMid_ = 999.0f;
    float lastTreble_ = 999.0f;

    Coeffs low_{};
    Coeffs mid_{};
    Coeffs high_{};

    double z1LowL_ = 0.0, z2LowL_ = 0.0, z1LowR_ = 0.0, z2LowR_ = 0.0;
    double z1MidL_ = 0.0, z2MidL_ = 0.0, z1MidR_ = 0.0, z2MidR_ = 0.0;
    double z1HighL_ = 0.0, z2HighL_ = 0.0, z1HighR_ = 0.0, z2HighR_ = 0.0;
};

class StereoSvf {
public:
    enum class Mode { LowPass = 0, HighPass = 1, BandPass = 2 };

    void setSampleRate(float sampleRate) noexcept {
        sampleRate_ = sampleRate > 1000.0f ? sampleRate : 48000.0f;
        updateFilter();
    }

    void reset() noexcept {
        ic1L_ = ic2L_ = ic1R_ = ic2R_ = 0.0f;
    }

    void setParameters(float cutoffHz, float resonance, Mode mode = Mode::LowPass) noexcept {
        cutoffHz_ = std::clamp(cutoffHz, 20.0f, sampleRate_ * 0.45f);
        resonance_ = std::clamp(resonance, 0.0f, 0.92f);
        mode_ = mode;
        updateFilter();
    }

    void processStereo(float& ioL, float& ioR) noexcept {
        ioL = flushDenormal(stepChannel(ioL, ic1L_, ic2L_));
        ioR = flushDenormal(stepChannel(ioR, ic1R_, ic2R_));
    }

private:
    void updateFilter() noexcept {
        constexpr float kPi = 3.14159265358979323846f;
        g_ = std::tan(kPi * cutoffHz_ / sampleRate_);
        k_ = 2.0f * (1.0f - resonance_);
        if (k_ < 0.16f) k_ = 0.16f;
        a1_ = 1.0f / (1.0f + g_ * (g_ + k_));
        a2_ = g_ * a1_;
        a3_ = g_ * a2_;
    }

    float stepChannel(float v0, float& ic1, float& ic2) noexcept {
        const float v3 = v0 - ic2;
        const float v1 = a1_ * ic1 + a2_ * v3;
        const float v2 = ic2 + a2_ * ic1 + a3_ * v3;
        ic1 = flushDenormal(2.0f * v1 - ic1);
        ic2 = flushDenormal(2.0f * v2 - ic2);

        switch (mode_) {
            case Mode::HighPass:
                return v0 - k_ * v1 - v2;
            case Mode::BandPass:
                return v1;
            case Mode::LowPass:
            default:
                return v2;
        }
    }

    float sampleRate_ = 48000.0f;
    float cutoffHz_ = 18000.0f;
    float resonance_ = 0.0f;
    Mode mode_ = Mode::LowPass;

    float g_ = 0.0f;
    float k_ = 2.0f;
    float a1_ = 1.0f;
    float a2_ = 0.0f;
    float a3_ = 0.0f;
    float ic1L_ = 0.0f, ic2L_ = 0.0f, ic1R_ = 0.0f, ic2R_ = 0.0f;
};

class StereoChorus {
public:
    void setSampleRate(float sampleRate) noexcept {
        sampleRate_ = sampleRate > 1000.0f ? sampleRate : 48000.0f;
        const size_t needed = static_cast<size_t>(sampleRate_ * 0.06f) + 8;
        if (bufL_.size() != needed) {
            bufL_.assign(needed, 0.0f);
            bufR_.assign(needed, 0.0f);
            writeIdx_ = 0;
        }
    }

    void reset() noexcept {
        std::fill(bufL_.begin(), bufL_.end(), 0.0f);
        std::fill(bufR_.begin(), bufR_.end(), 0.0f);
        writeIdx_ = 0;
        phase_ = 0.0f;
    }

    void setMix(float mix) noexcept { mix_ = std::clamp(mix, 0.0f, 1.0f); }
    void setRateHz(float rateHz) noexcept { rateHz_ = std::clamp(rateHz, 0.05f, 6.0f); }
    void setDepthMs(float depthMs) noexcept { depthMs_ = std::clamp(depthMs, 0.1f, 15.0f); }

    void processStereo(float inL, float inR, float& outL, float& outR) noexcept {
        if (bufL_.empty() || mix_ <= 0.0001f) {
            outL = inL;
            outR = inR;
            return;
        }

        const size_t size = bufL_.size();
        bufL_[writeIdx_] = flushDenormal(inL);
        bufR_[writeIdx_] = flushDenormal(inR);

        constexpr float kTwoPi = 6.28318530717958647692f;
        const float lfoL = std::sin(phase_);
        const float lfoR = std::sin(phase_ + kTwoPi * 0.25f);

        const float baseDelay = 0.012f * sampleRate_;
        const float modSamples = (depthMs_ * 0.001f) * sampleRate_;
        const float delayL = std::clamp(baseDelay + modSamples * lfoL, 1.0f, static_cast<float>(size - 3));
        const float delayR = std::clamp(baseDelay + modSamples * lfoR, 1.0f, static_cast<float>(size - 3));

        outL = flushDenormal(inL * (1.0f - 0.35f * mix_) + readInterpolated(bufL_, delayL) * mix_);
        outR = flushDenormal(inR * (1.0f - 0.35f * mix_) + readInterpolated(bufR_, delayR) * mix_);

        writeIdx_ = (writeIdx_ + 1) % size;
        phase_ += kTwoPi * rateHz_ / sampleRate_;
        if (phase_ >= kTwoPi) phase_ -= kTwoPi;
    }

private:
    float readInterpolated(const std::vector<float>& buf, float delaySamples) const noexcept {
        const size_t size = buf.size();
        const size_t dInt = static_cast<size_t>(delaySamples);
        const float frac = delaySamples - static_cast<float>(dInt);
        const size_t idx0 = (writeIdx_ + size - dInt) % size;
        const size_t idx1 = (idx0 + size - 1) % size;
        return buf[idx0] + frac * (buf[idx1] - buf[idx0]);
    }

    float sampleRate_ = 48000.0f;
    float mix_ = 0.0f;
    float rateHz_ = 0.65f;
    float depthMs_ = 3.2f;
    float phase_ = 0.0f;
    size_t writeIdx_ = 0;
    std::vector<float> bufL_;
    std::vector<float> bufR_;
};

class StereoWidener {
public:
    void setWidth(float width) noexcept { width_ = std::clamp(width, 0.0f, 2.0f); }

    void processStereo(float& ioL, float& ioR) const noexcept {
        if (std::fabs(width_ - 1.0f) < 1.0e-4f) return;
        const float mid = 0.5f * (ioL + ioR);
        const float side = 0.5f * (ioL - ioR) * width_;
        ioL = flushDenormal(mid + side);
        ioR = flushDenormal(mid - side);
    }

private:
    float width_ = 1.0f;
};

class StereoReverb {
public:
    void setSampleRate(float sampleRate);
    void setMix(float mix);
    void setDecay(float decay) noexcept { decay_ = std::clamp(decay, 0.1f, 0.92f); }
    void setDamping(float damping) noexcept { damping_ = std::clamp(damping, 0.05f, 0.95f); }
    void reset() noexcept;
    void processStereo(float inL, float inR, float& outL, float& outR);

private:
    void ensureBuffers(float sampleRate);

    float sampleRate_ = 48000.0f;
    float mix_ = 0.25f;
    float decay_ = 0.72f;
    float damping_ = 0.35f;
    std::vector<float> bufL_;
    std::vector<float> bufR_;
    size_t idxL_ = 0;
    size_t idxR_ = 0;
    float lpL_ = 0.0f;
    float lpR_ = 0.0f;
};

class AudioDsp {
public:
    static void applyPan(float monoIn, float pan, float& outL, float& outR);
    static float softLimit(float x);
};


using Eq3Band = BiquadEq3Band;
} // namespace tmt::dsp

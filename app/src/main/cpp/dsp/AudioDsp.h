#pragma once

#include <cmath>
#include <vector>

namespace tmt::dsp {

class BiquadFilter {
public:
    void setLowShelf(float sampleRate, float freq, float gainDb);
    void setPeaking(float sampleRate, float freq, float q, float gainDb);
    void setHighShelf(float sampleRate, float freq, float gainDb);
    void reset();
    float process(float x);

private:
    void setCoeffs(float b0, float b1, float b2, float a0, float a1, float a2);

    float b0_ = 1.0f, b1_ = 0.0f, b2_ = 0.0f;
    float a1_ = 0.0f, a2_ = 0.0f;
    float z1_ = 0.0f, z2_ = 0.0f;
};

class Eq3Band {
public:
    void configure(float sampleRate, float bassDb, float midDb, float trebleDb);
    void reset();
    float process(float x);

private:
    BiquadFilter low_;
    BiquadFilter mid_;
    BiquadFilter high_;
    float lastSr_ = -1.0f;
    float lastBass_ = 999.0f;
    float lastMid_ = 999.0f;
    float lastTreble_ = 999.0f;
};

class StereoReverb {
public:
    void setSampleRate(float sampleRate);
    void setMix(float mix);
    void processStereo(float inL, float inR, float& outL, float& outR);

private:
    void ensureBuffers(float sampleRate);

    float sampleRate_ = 48000.0f;
    float mix_ = 0.25f;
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

} // namespace tmt::dsp

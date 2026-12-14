#include "engine/VoiceManager.h"
#include <algorithm>

namespace tm::engine {

VoiceManager::VoiceManager(int maxPolyphony) {
    setMaxPolyphony(maxPolyphony);
}

void VoiceManager::setMaxPolyphony(int maxVoices) {
    maxPolyphony_ = std::clamp(maxVoices, 8, kMaxSlots);
    recalculateActiveCount();
}

int VoiceManager::maxPolyphony() const {
    return maxPolyphony_;
}

void VoiceManager::recalculateActiveCount() {
    int count = 0;
    for (int i = 0; i < maxPolyphony_; ++i) {
        if (slots_[i].active) ++count;
    }
    activeVoices_.store(count, std::memory_order_relaxed);
}

int VoiceManager::allocateVoice(int layerIndex, int note, float velocity, bool* outStolen) {
    if (outStolen) *outStolen = false;
    ++ageCounter_;

    int freeIdx = -1;
    int currentActive = 0;
    int stealIdx = 0;
    unsigned long long oldestAge = ~0ULL;

    for (int i = 0; i < maxPolyphony_; ++i) {
        if (slots_[i].active) {
            ++currentActive;
            if (slots_[i].age < oldestAge) {
                oldestAge = slots_[i].age;
                stealIdx = i;
            }
        } else if (freeIdx < 0) {
            freeIdx = i;
        }
    }

    int targetIdx = -1;
    if (currentActive < maxPolyphony_ && freeIdx >= 0) {
        targetIdx = freeIdx;
        ++currentActive;
    } else {
        targetIdx = stealIdx;
        if (outStolen) *outStolen = true;
    }

    slots_[targetIdx] = ActiveVoiceSlot{
        true,
        layerIndex,
        note,
        velocity,
        ageCounter_
    };
    activeVoices_.store(currentActive, std::memory_order_relaxed);
    return targetIdx;
}

void VoiceManager::releaseNote(int note) {
    for (int i = 0; i < maxPolyphony_; ++i) {
        if (slots_[i].active && slots_[i].note == note) {
            slots_[i].active = false;
        }
    }
    recalculateActiveCount();
}

void VoiceManager::releaseLayer(int layerIndex) {
    for (int i = 0; i < maxPolyphony_; ++i) {
        if (slots_[i].active && slots_[i].layerIndex == layerIndex) {
            slots_[i].active = false;
        }
    }
    recalculateActiveCount();
}

void VoiceManager::allNotesOff() {
    for (int i = 0; i < maxPolyphony_; ++i) {
        slots_[i].active = false;
    }
    activeVoices_.store(0, std::memory_order_relaxed);
}

void VoiceManager::stepAge() {
    ++ageCounter_;
}

int VoiceManager::activeCount() const {
    return activeVoices_.load(std::memory_order_relaxed);
}

} // namespace tm::engine

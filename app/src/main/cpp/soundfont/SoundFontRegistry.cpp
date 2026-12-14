#include "SoundFontRegistry.h"

namespace tmt::sf {

void SoundFontRegistry::registerPath(int slotIndex, const std::string& path) {
    std::lock_guard<std::mutex> lock(mutex_);
    slotPaths_[slotIndex] = path;
}

std::string SoundFontRegistry::getPath(int slotIndex) const {
    std::lock_guard<std::mutex> lock(mutex_);
    auto it = slotPaths_.find(slotIndex);
    if (it == slotPaths_.end()) {
        return {};
    }
    return it->second;
}

void SoundFontRegistry::clear() {
    std::lock_guard<std::mutex> lock(mutex_);
    slotPaths_.clear();
}

} // namespace tmt::sf

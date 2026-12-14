#include "soundfont/SoundFontRegistry.h"

namespace tm::sf {

void SoundFontRegistry::registerPath(int slotIndex, const std::string& path) {
    if (path.empty()) {
        slotPaths_.erase(slotIndex);
    } else {
        slotPaths_[slotIndex] = path;
    }
}

std::string SoundFontRegistry::getPath(int slotIndex) const {
    auto it = slotPaths_.find(slotIndex);
    return it != slotPaths_.end() ? it->second : std::string();
}

void SoundFontRegistry::clear() {
    slotPaths_.clear();
}

} // namespace tm::sf

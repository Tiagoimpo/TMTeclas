#pragma once

#include <mutex>
#include <string>
#include <unordered_map>

namespace tmt::sf {

class SoundFontRegistry {
public:
    void registerPath(int slotIndex, const std::string& path);
    std::string getPath(int slotIndex) const;
    void clear();

private:
    mutable std::mutex mutex_;
    std::unordered_map<int, std::string> slotPaths_;
};

} // namespace tmt::sf

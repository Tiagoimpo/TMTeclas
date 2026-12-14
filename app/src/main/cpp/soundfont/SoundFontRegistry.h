#pragma once

#include <string>
#include <unordered_map>

namespace tm::sf {

class SoundFontRegistry {
public:
    void registerPath(int slotIndex, const std::string& path);
    std::string getPath(int slotIndex) const;
    void clear();

private:
    std::unordered_map<int, std::string> slotPaths_;
};

} // namespace tm::sf

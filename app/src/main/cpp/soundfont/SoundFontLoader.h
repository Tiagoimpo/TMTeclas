#pragma once

#include <string>

namespace tm::sf {

struct SoundFontFileInfo {
    std::string path;
    long long sizeBytes = 0;
    bool valid = false;
};

class SoundFontLoader {
public:
    static SoundFontFileInfo inspectFile(const std::string& path);
};

} // namespace tm::sf

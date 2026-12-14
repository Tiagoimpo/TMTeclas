#include "soundfont/SoundFontLoader.h"
#include <sys/stat.h>

namespace tm::sf {

SoundFontFileInfo SoundFontLoader::inspectFile(const std::string& path) {
    SoundFontFileInfo info;
    info.path = path;
    if (path.empty()) return info;

    struct stat st {};
    if (stat(path.c_str(), &st) == 0 && st.st_size > 0) {
        info.sizeBytes = static_cast<long long>(st.st_size);
        info.valid = true;
    }
    return info;
}

} // namespace tm::sf

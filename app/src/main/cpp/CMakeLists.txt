cmake_minimum_required(VERSION 3.22.1)
project("tmtimbres")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

find_package(oboe REQUIRED CONFIG)

set(TM_MODULAR_SOURCES
    engine/VoiceManager.cpp
    engine/EngineCore.cpp
    dsp/AudioDsp.cpp
    dsp/EqAndReverb.cpp
    soundfont/SoundFontRegistry.cpp
    soundfont/SoundFontLoader.cpp
    jni/EngineDiagnosticsJni.cpp
)

add_library(
    tmtimbres
    SHARED
    AudioEngine.cpp
    jni_bridge.cpp
    ${TM_MODULAR_SOURCES}
)

target_include_directories(
    tmtimbres
    PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
)

if(MSVC)
    target_compile_options(tmtimbres PRIVATE /W4)
else()
    target_compile_options(tmtimbres PRIVATE -Wall -Wextra -Wno-unused-parameter)
endif()

target_link_libraries(
    tmtimbres
    oboe::oboe
    android
    log
)

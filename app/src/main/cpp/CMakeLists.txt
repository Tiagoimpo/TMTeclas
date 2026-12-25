cmake_minimum_required(VERSION 3.22.1)
project("tmteclas_audio")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

find_package(oboe REQUIRED CONFIG)
find_library(log-lib log)

add_library(
    tmteclas_audio
    SHARED
    core/EngineCore.cpp
    voices/VoiceManager.cpp
    dsp/AudioDsp.cpp
    soundfont/SoundFontRegistry.cpp
    soundfont/SoundFontLoader.cpp
    audio/OboeAudioStream.cpp
    audio/WavSampleLoader.cpp
    jni/jni_bridge.cpp
)

target_include_directories(
    tmteclas_audio
    PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
    ${CMAKE_CURRENT_SOURCE_DIR}/core
    ${CMAKE_CURRENT_SOURCE_DIR}/voices
    ${CMAKE_CURRENT_SOURCE_DIR}/dsp
    ${CMAKE_CURRENT_SOURCE_DIR}/soundfont
    ${CMAKE_CURRENT_SOURCE_DIR}/audio
    ${CMAKE_CURRENT_SOURCE_DIR}/jni
)

target_link_libraries(
    tmteclas_audio
    oboe::oboe
    ${log-lib}
)

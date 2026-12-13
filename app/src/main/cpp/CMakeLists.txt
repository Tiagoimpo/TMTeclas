cmake_minimum_required(VERSION 3.22.1)
project("tmteclas_audio")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

find_package(oboe REQUIRED CONFIG)

add_library(
    tmteclas_audio
    SHARED
    AudioEngine.cpp
    jni_bridge.cpp
)

target_include_directories(
    tmteclas_audio
    PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
)

target_link_libraries(
    tmteclas_audio
    PRIVATE
    oboe::oboe
    android
    log
)

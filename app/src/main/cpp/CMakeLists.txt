cmake_minimum_required(VERSION 3.22.1)
project("tmtimbres")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

find_package(oboe REQUIRED CONFIG)
find_library(log-lib log)

add_library(
    tmtimbres
    SHARED
    native_bridge.cpp
)

target_include_directories(
    tmtimbres
    PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
)

target_link_libraries(
    tmtimbres
    oboe::oboe
    ${log-lib}
)

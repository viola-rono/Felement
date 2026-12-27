cmake_minimum_required(VERSION 3.22)
project(telefam_core VERSION 1.0.0 LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

add_library(telefam_core SHARED
    src/telefam_core.cpp
    src/telefam_jni.cpp
)

target_include_directories(telefam_core PUBLIC
    ${CMAKE_CURRENT_SOURCE_DIR}/include
)

target_compile_options(telefam_core PRIVATE
    -Wall -Wextra -Wpedantic -O2 -fvisibility=hidden
)

if(ANDROID)
    find_library(log-lib log)
    target_link_libraries(telefam_core ${log-lib})
endif()

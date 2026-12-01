cmake_minimum_required(VERSION 3.20)
project(quickjsjni C)

set(CMAKE_C_STANDARD 11)
if(NOT CMAKE_BUILD_TYPE)
  set(CMAKE_BUILD_TYPE Release)
endif()

set(QJS_DIR ${CMAKE_CURRENT_SOURCE_DIR}/quickjs)

# Bellard QuickJS (VERSION 2026-06-04, pinned commit 04be2460) + our Android JNI shim.
add_library(quickjsjni SHARED
  quickjs_jni.c
  quickjs_json.c
  quickjs_pipe.c
  quickjs_hostfn.c
  quickjs_web.c
  quickjs_mse.c
  ${QJS_DIR}/quickjs.c
  ${QJS_DIR}/cutils.c
  ${QJS_DIR}/libregexp.c
  ${QJS_DIR}/libunicode.c
  ${QJS_DIR}/dtoa.c
)

target_include_directories(quickjsjni PRIVATE ${QJS_DIR})
target_link_libraries(quickjsjni mediandk log)
target_compile_definitions(quickjsjni PRIVATE _GNU_SOURCE CONFIG_VERSION="2026-06-04")
target_compile_options(quickjsjni PRIVATE -w -O2 -funsigned-char)
target_compile_options(quickjsjni PRIVATE -fvisibility=hidden -ffunction-sections -fdata-sections)
target_link_options(quickjsjni PRIVATE "-Wl,--gc-sections")

cmake_minimum_required(VERSION 3.20)
project(mseffmpegjni C)

set(CMAKE_C_STANDARD 11)
if(NOT CMAKE_BUILD_TYPE)
  set(CMAKE_BUILD_TYPE Release)
endif()

if(NOT DEFINED FFMPEG_ROOT)
  message(FATAL_ERROR "FFMPEG_ROOT must be ffmpeg-build out/android-<abi> (include/ + shared lib/)")
endif()

# The ffmpeg CLI and this JNI must load the same libav DSOs. A prefix that only has
# libavformat.a would silently static-link a second copy into libmseffmpegjni.
set(_avformat_shared "")
foreach(_d ${FFMPEG_ROOT}/lib ${FFMPEG_ROOT})
  if(EXISTS "${_d}/libavformat.so")
    set(_avformat_shared "${_d}/libavformat.so")
  endif()
endforeach()
if(NOT _avformat_shared)
  message(FATAL_ERROR
    "FFMPEG_ROOT=${FFMPEG_ROOT} has no shared libavformat.so. "
    "Rebuild ffmpeg-build with scripts/build-android.sh (--enable-shared). "
    "Do not static-link libav into mseffmpegjni.")
endif()

if(NOT DEFINED PRODUCTION)
  set(PRODUCTION 0)
endif()

set(MSE_SOURCES mse_ffmpeg.c mse_host.c mse_caps.c mse_vt.c mse_host_jni.c audio_fx.c audio_fx_jni.c
  vpresent.c vpresent_cpu.c vpipe.c)
add_library(mseffmpegjni SHARED ${MSE_SOURCES})
target_compile_definitions(mseffmpegjni PRIVATE PRODUCTION=${PRODUCTION})
target_include_directories(mseffmpegjni PRIVATE
  ${CMAKE_CURRENT_SOURCE_DIR}/../../quickjs/native
  ${FFMPEG_ROOT}/include)
target_link_directories(mseffmpegjni PRIVATE ${FFMPEG_ROOT}/lib)
target_link_libraries(mseffmpegjni PRIVATE avformat avcodec swscale swresample avutil)
target_compile_options(mseffmpegjni PRIVATE -O2 -Wall -Wextra)
target_compile_options(mseffmpegjni PRIVATE -fvisibility=hidden -ffunction-sections -fdata-sections)
target_link_options(mseffmpegjni PRIVATE "-Wl,--gc-sections")

find_library(log-lib log)
target_link_libraries(mseffmpegjni PRIVATE android ${log-lib} mediandk m z atomic)
target_link_options(mseffmpegjni PRIVATE
  "-Wl,-Bsymbolic"
  "-Wl,-z,max-page-size=16384"
  "-Wl,-rpath,\$ORIGIN")

cmake_minimum_required(VERSION 3.22.1)
project(forge_native LANGUAGES C CXX)
set(NATIVE_APP_GLUE_DIR "${CMAKE_ANDROID_NDK}/sources/android/native_app_glue")
add_library(android_native_app_glue STATIC "${NATIVE_APP_GLUE_DIR}/android_native_app_glue.c")
target_include_directories(android_native_app_glue PUBLIC "${NATIVE_APP_GLUE_DIR}")
add_library(forge SHARED
    "${CMAKE_CURRENT_LIST_DIR}/../../../../shared/native/main.cpp"
    "${CMAKE_CURRENT_LIST_DIR}/../../../../shared/native/telemetry.cpp")
target_include_directories(forge PRIVATE "${CMAKE_CURRENT_LIST_DIR}/../../../../shared/native")
target_compile_features(forge PRIVATE cxx_std_17)
target_compile_definitions(forge PRIVATE OG_ACCENT=0x173B55 OG_PRODUCT_ID=1)
target_link_libraries(forge PRIVATE android_native_app_glue android log)

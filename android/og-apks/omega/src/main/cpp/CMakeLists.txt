cmake_minimum_required(VERSION 3.22.1)
project(omega_native LANGUAGES C CXX)
set(NATIVE_APP_GLUE_DIR "${CMAKE_ANDROID_NDK}/sources/android/native_app_glue")
add_library(android_native_app_glue STATIC "${NATIVE_APP_GLUE_DIR}/android_native_app_glue.c")
target_include_directories(android_native_app_glue PUBLIC "${NATIVE_APP_GLUE_DIR}")
add_library(omega SHARED
    "${CMAKE_CURRENT_LIST_DIR}/../../../../shared/native/main.cpp"
    "${CMAKE_CURRENT_LIST_DIR}/../../../../shared/native/telemetry.cpp")
target_include_directories(omega PRIVATE "${CMAKE_CURRENT_LIST_DIR}/../../../../shared/native")
target_compile_features(omega PRIVATE cxx_std_17)
target_compile_definitions(omega PRIVATE OG_ACCENT=0x59421B OG_PRODUCT_ID=3)
target_link_libraries(omega PRIVATE android_native_app_glue android log)

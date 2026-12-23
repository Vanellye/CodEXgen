cmake_minimum_required(VERSION 3.22.1)
project(aegis_native LANGUAGES C CXX)
set(NATIVE_APP_GLUE_DIR "${CMAKE_ANDROID_NDK}/sources/android/native_app_glue")
add_library(android_native_app_glue STATIC "${NATIVE_APP_GLUE_DIR}/android_native_app_glue.c")
target_include_directories(android_native_app_glue PUBLIC "${NATIVE_APP_GLUE_DIR}")
add_library(aegis SHARED
    "${CMAKE_CURRENT_LIST_DIR}/../../../../shared/native/main.cpp"
    "${CMAKE_CURRENT_LIST_DIR}/../../../../shared/native/telemetry.cpp")
target_include_directories(aegis PRIVATE "${CMAKE_CURRENT_LIST_DIR}/../../../../shared/native")
target_compile_features(aegis PRIVATE cxx_std_17)
target_compile_definitions(aegis PRIVATE OG_ACCENT=0x183A5A OG_PRODUCT_ID=2)
target_link_libraries(aegis PRIVATE android_native_app_glue android log)

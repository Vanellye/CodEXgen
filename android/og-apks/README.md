# Ɣơ Native APK Shells (experimental)

Three independent Android NativeActivity targets:
- Null Void Forge — com.vanellye.nullvoidforge
- Aegis Nexus — com.vanellye.aegisnexus
- Omega Genesis — com.vanellye.omegagenesis

No Kotlin or Python application sources are included in these modules. Product identity/configuration stubs are authored as versioned .og files. The shared C++ NativeActivity entrypoint is a temporary minimal platform bootstrap, not the Ɣơ compiler, VM, or application runtime. The .og files are not compiled or executed yet.

## Build

Requires JDK 17, Android SDK platform 35, Android NDK, CMake 3.22.1, and the repository Gradle 8.9 wrapper.

From repository root:
```sh
./gradlew -p android/og-apks :forge:assembleDebug :aegis:assembleDebug :omega:assembleDebug
```

Expected outputs:
- android/og-apks/forge/build/outputs/apk/debug/forge-debug.apk
- android/og-apks/aegis/build/outputs/apk/debug/aegis-debug.apk
- android/og-apks/omega/build/outputs/apk/debug/omega-debug.apk

No build is claimed until a configured Android runner executes this command. No permissions are requested. Telemetry, file selection, background collection, and Three Wolves services are absent until capability and consent contracts are implemented and tested.

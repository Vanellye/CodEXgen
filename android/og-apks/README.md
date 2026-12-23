# Ɣơ Native APK Shells (experimental)

Three independent Android NativeActivity targets:
- Null Void Forge — `com.vanellye.nullvoidforge`
- Aegis Nexus — `com.vanellye.aegisnexus`
- Omega Genesis — `com.vanellye.omegagenesis`

No Kotlin or Python application sources are included in these modules. Product identity/configuration stubs are authored as versioned `.og` files. The shared C++ NativeActivity entrypoint is a temporary platform bootstrap, not the Ɣơ compiler, VM, or application runtime. The `.og` files are not compiled or executed yet.

## Build

Requires JDK 17, Android SDK platform 35, Android NDK 27.2.12479018, CMake 3.22.1, and the repository Gradle 8.9 wrapper.

From the repository root:
```sh
./gradlew --no-daemon -p android/og-apks \
  :forge:assembleDebug \
  :aegis:assembleDebug \
  :omega:assembleDebug
```

Expected outputs:
- `android/og-apks/forge/build/outputs/apk/debug/forge-debug.apk`
- `android/og-apks/aegis/build/outputs/apk/debug/aegis-debug.apk`
- `android/og-apks/omega/build/outputs/apk/debug/omega-debug.apk`

The CI workflow verifies each package ID and records SHA-256 digests before publishing the debug APK artifacts. A green workflow is required before claiming a build succeeded.

## Telemetry bridge and safe workarounds

See [TELEMETRY-BOUNDARIES-0.1.md](docs/TELEMETRY-BOUNDARIES-0.1.md).

- App diagnostics use an allowlisted, 256-event in-memory ring buffer. It records only this app's NativeActivity lifecycle/window events and monotonic timestamps.
- Collection is disabled by default. A real consent screen must explicitly enable it; revocation clears the buffer.
- The initial bridge has no network transport, disk persistence, background service, broad storage permission, or access to other apps' private data.
- For artifact analysis, the next adapter is Android's Storage Access Framework (`ACTION_OPEN_DOCUMENT`): user-selected files only, bounded streaming, digest/provenance capture, and no execution.
- When privileged system telemetry is unavailable, use app-owned lifecycle callbacks, app-owned diagnostics, Android's documented permission-gated APIs, and synthetic test fixtures. Never substitute root, hidden collection, accessibility abuse, log scraping, or permission bypass.

## Current limitations

The `.og` descriptors are not compiled or executed. This is a debug-shell build lane, not a completed security product. No live device-wide telemetry, file intake, Three Wolves processing, release signing, or device-install verification is claimed. No Android permissions are requested by the shell.

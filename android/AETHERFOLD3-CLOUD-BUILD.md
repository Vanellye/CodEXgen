# AETHERFOLD-3 cloud APK build in CodEXgen

This workflow builds the AETHERFOLD-3 Android companion in an isolated subdirectory. It does not replace CodEXgen's root Gradle project.

## Required source archive

Upload the contents of `AETHERFOLD3_Android_RF_Lab_Companion_0.4.0_CLOUD_BUILD.zip` as a single file named:

`android/AETHERFOLD3-source.zip`

The ZIP must contain `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, and `app/` at its root (not nested inside another folder).

## Run

1. Open the Actions tab.
2. Select **AETHERFOLD-3 Android Cloud Build**.
3. Choose **Run workflow** on branch `build/aetherfold3-android-cloud-apk`.
4. After the run completes, download the `AETHERFOLD3-debug-apk` artifact.
5. The APK filename is `app-debug.apk`.

The workflow runs unit fixtures before building. It does not communicate with instruments or enable RF output. The physical RF output lock remains in force.

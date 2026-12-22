# Ɣơ Evolution Monitor APK

## Purpose

The Android app presents a build-time snapshot of the language/runtime evolution, the source revision, the workflow run, and recent commit subjects. It is a local evidence viewer, not a remote-control or background monitoring agent.

## Data path

1. GitHub Actions checks out the exact source revision.
2. `tools/write_yoro_evolution_snapshot.py` records branch, commit, workflow run, capture time, lane labels, and recent commit subjects.
3. The JSON is packaged as `app/src/main/assets/evolution-status.json`.
4. The APK reads that immutable asset at launch.
5. A later verified build packages a newer snapshot.

## Status vocabulary

- `source-present`: source files exist; this is not a test-pass claim.
- `experimental`: prototype implementation exists; production gates remain.
- `research-only`: interfaces or research documents exist; physical controls are not implied.
- `planned`: work has not yet been implemented.
- `gate-pending`: release evidence is incomplete.
- CI results remain authoritative for pass/fail and are linked through the workflow run.

## Privacy and limitations

The app requests no network permission and does not collect device, account, or ambient network data. It does not poll GitHub, inspect other apps, or monitor the phone. It only displays the evidence snapshot bundled into the APK. It cannot update itself; install a newer APK to view a newer snapshot.

## Release gates

- Kotlin unit tests pass.
- Debug APK assembles successfully.
- APK contains the generated JSON asset.
- Artifact is uploaded by GitHub Actions.
- APK hash and build provenance are recorded before any release promotion.

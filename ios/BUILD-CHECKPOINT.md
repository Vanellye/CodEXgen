# iOS build checkpoint — 2026-12-02

Scope: ERIA host app + ORCHID keyboard extension + standalone LOTUS emoji app, simulator-only validation.

- Source branch: `feature/ios-testflight-admin-eria`
- Workflow: `.github/workflows/ios-testflight-readiness.yml`
- XcodeGen specification: `ios/project.yml`
- Host bundle identifier: `com.vanellye.eria.ios`
- LOTUS bundle identifier: `com.vanellye.lotus.ios` (proposed; Apple registration not verified)
- Keyboard extension bundle identifier: `com.vanellye.eria.ios.orchid-keyboard`
- Minimum deployment target: iOS 16.0
- Build mode: unsigned iOS Simulator build; no archive, signing, upload, tester invitation, or publication.
- Privacy invariant: ORCHID inserts local symbols only, has no Full Access, and must not capture or transmit typed text.
- Promotion gate: simulator build and device QA evidence first; Apple identifiers, signing assets, privacy metadata, and human approval remain separate requirements.

This file is a non-secret build checkpoint and intentionally triggers the branch's simulator-readiness workflow. It does not authorize a TestFlight upload.

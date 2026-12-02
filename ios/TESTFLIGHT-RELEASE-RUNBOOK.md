# ERIA iOS / TestFlight release runbook

## Current candidate
- ERIA SwiftUI host with Home, ORCHID setup, and Privacy tabs.
- ORCHID custom keyboard extension with local symbol insertion and Full Access disabled.
- iOS deployment target: 16.0.
- App bundle ID: `com.vanellye.eria.ios`.
- Keyboard bundle ID: `com.vanellye.eria.ios.orchid-keyboard`.
- Version: `1.0`; TestFlight build number is set from the GitHub Actions run number.

## Work rounds
1. Foundation — SwiftUI ERIA container and ORCHID custom keyboard extension.
2. Tester experience — in-app keyboard installation guide, symbol preview, and privacy disclosure.
3. Simulator validation — generate the Xcode project with XcodeGen and build both targets without signing.
4. Distribution archive — sign with the Apple Developer team, export an App Store Connect IPA, verify bundle metadata, and calculate SHA-256.
5. Artifact preservation — upload the signed IPA and checksum as a GitHub Actions artifact with 14-day retention.
6. TestFlight — upload using an App Store Connect API key, wait for Apple processing, then assign internal testers.
7. Device validation — install on a physical iPhone; test symbol insertion, keyboard switching, rotation, accessibility, and expected restrictions in secure fields.

## Privacy boundary
The ORCHID extension requests no Full Access and the current extension contains no network or keystroke collection code. The host app's privacy screen describes this implementation boundary. Reassess disclosures if future versions add networking, analytics, storage, or other data handling.

## Secure CI prerequisites
Configure these protected secrets in the GitHub Actions environment named `testflight-release`:
- `IOS_TEAM_ID`
- `APP_STORE_CONNECT_API_KEY_ID`
- `APP_STORE_CONNECT_ISSUER_ID`
- `APP_STORE_CONNECT_API_PRIVATE_KEY`

The Apple Developer team must have access to both bundle identifiers and the App Store Connect app record for `com.vanellye.eria.ios`. Confirm the identifiers are available before signing. Never paste secrets into chat or commit certificates, profiles, or API keys.

## Dispatching the guarded upload
1. Open the ERIA TestFlight upload workflow in GitHub Actions.
2. Select branch `feature/ios-testflight-admin-eria`.
3. Set `confirm_upload` to `true` only after reviewing and approving the candidate.
4. The workflow archives, exports an IPA, verifies its presence and bundle metadata, calculates SHA-256, preserves the IPA and checksum as a 14-day Actions artifact, then uploads it to TestFlight.
5. Verify the upload in App Store Connect and wait for Apple processing. Upload acceptance alone does not mean testers can install it.
6. Add the intended Apple ID as an internal tester, accept the invitation, and install through Apple's TestFlight app.

## Release gates
- Simulator build and unit/UI tests pass.
- Signing identity and provisioning match the app and keyboard extension identifiers.
- App Store Connect app record and Apple team permissions are confirmed.
- Privacy, export compliance, metadata, icon, screenshots, age rating, and human release approval are complete.
- Signed IPA artifact and checksum are available.
- Upload success and Apple processing are independently verified before claiming TestFlight availability.

The upload workflow is manual and approval-gated. No upload is triggered by this runbook.

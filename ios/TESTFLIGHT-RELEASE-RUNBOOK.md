# ERIA iOS / TestFlight release runbook

## Current candidate
- ERIA SwiftUI host with Home, ORCHID setup, and Privacy tabs.
- ORCHID custom keyboard extension with local symbol insertion and Full Access disabled.
- LOTUS standalone emoji garden app with category browsing, search, favorites, copy, and share.
- Proposed LOTUS bundle ID: `com.vanellye.lotus.ios` (must be registered and verified separately in Apple Developer / App Store Connect).
- iOS deployment target: 16.0.
- App bundle ID: `com.vanellye.eria.ios`.
- Keyboard extension bundle ID: `com.vanellye.eria.ios.orchid-keyboard`.
- Version: `1.0`; upload workflow sets build number from the GitHub Actions run number.

## Work rounds
1. Foundation — SwiftUI ERIA container and ORCHID custom keyboard extension.
2. Tester experience — in-app keyboard installation guide, symbol preview, and privacy disclosure.
3. Source validation — parse Swift, validate invitation evidence tool, generate Xcode project, and build ERIA, ORCHID, and LOTUS simulator targets.
4. Distribution archive — sign with Apple Developer team, export App Store Connect IPA, verify app/extension metadata, and calculate SHA-256.
5. Artifact preservation — upload signed IPA and checksum as a GitHub Actions artifact.
6. TestFlight — upload using protected App Store Connect API credentials and verify Apple's processing state.
7. Beta review and tester groups — external testing requires an external group, an available build, and applicable Apple beta review approval.
8. Invitation — issue an Apple email invitation or create an App Store Connect public link, then read it back.
9. Device validation — install on an iPhone; test symbol insertion, keyboard switching, rotation, accessibility, and expected restrictions in secure fields.

## Invitation terminology
For iOS/iPadOS, use an Apple email invitation or an App Store Connect-generated TestFlight public link. Do not manufacture an invitation code or guess a public URL. Redemption-code UI is used in device-specific flows such as Apple TV; it is not a substitute for an iOS public invitation link.

## Privacy boundary
The ORCHID extension requests no Full Access and the current extension contains no network or keystroke collection code. Reassess disclosures if future versions add networking, analytics, storage, or other data handling.

## Secure CI prerequisites
Configure these protected secrets in GitHub Actions environment `testflight-release`:
- `IOS_TEAM_ID`
- `APP_STORE_CONNECT_API_KEY_ID`
- `APP_STORE_CONNECT_ISSUER_ID`
- `APP_STORE_CONNECT_API_PRIVATE_KEY`

Confirm the Apple Developer team owns both bundle identifiers and an App Store Connect app record exists for `com.vanellye.eria.ios`. These are proposed candidate values until verified in the Apple account. Never paste secrets into chat or commit certificates, profiles, or API keys.

## Dispatching the guarded upload
1. Open the ERIA TestFlight upload workflow in GitHub Actions.
2. Select branch `feature/ios-testflight-admin-eria`.
3. Set `confirm_upload` to `true` only after reviewing and approving the candidate.
4. The workflow archives, exports, checks, and preserves a signed IPA, then uploads to TestFlight.
5. Verify the uploaded build in App Store Connect and wait for Apple processing.
6. For internal testing, add an eligible team member to the internal group. For external testing, create an external group, attach the build, and complete required beta review.
7. Generate an Apple-issued email invitation or public link. Read back the actual invite/link and verify it is active before handing it to the tester.

## Release gates
- Simulator build and tests pass after the latest source change.
- App Store Connect app record and identifiers are verified.
- Signing identity and provisioning match app and keyboard extension identifiers.
- Privacy, export compliance, metadata, icons, screenshots, age rating, and human release approval are complete.
- Signed IPA artifact and checksum are available.
- Upload and Apple processing are independently verified.
- Tester group membership and invitation/public link are read back from Apple.

The upload workflow is manual and approval-gated. No upload is triggered by this runbook.

# ERIA iOS / TestFlight release runbook

## Work rounds
1. Foundation — SwiftUI ERIA container and ORCHID custom keyboard extension.
2. Simulator validation — generate the Xcode project with XcodeGen and build both targets without signing.
3. Device validation — install on a physical iPhone, enable the keyboard, verify symbol insertion, keyboard switching, rotation, and accessibility.
4. Release identity — confirm the final bundle identifier, App Store Connect app record, privacy disclosures, icons, screenshots, age rating, and export compliance.
5. Signing — configure Apple Distribution certificate and App Store provisioning profiles in protected CI secrets; never commit certificates, profiles, or API keys.
6. TestFlight — archive, export an IPA, upload using an App Store Connect API key, wait for Apple processing, then assign internal testers.

## Current implementation boundary
The initial ORCHID extension inserts a small local symbol set. It requests no Full Access and contains no network or keystroke collection code. The current SwiftUI host is a minimal shell, not a feature-complete ERIA port.

## Secure CI prerequisites
- IOS_TEAM_ID
- Distribution signing certificate and password, stored as protected secrets or supplied by a dedicated signing service
- App Store Connect API key ID, issuer ID, and private key, stored as protected secrets
- An App Store Connect app record whose bundle ID matches com.vanellye.eria.ios

Do not paste secrets into chat or commit them to the repository. The bundle identifier is a proposed initial identifier and must be confirmed in the Apple Developer account before provisioning.

## Dispatching the guarded upload
1. In GitHub repository settings, create the Actions environment named testflight-release.
2. Add the four protected environment secrets listed above.
3. Confirm the Apple Developer team has access to the app identifier and both bundle identifiers:
   - com.vanellye.eria.ios
   - com.vanellye.eria.ios.orchid-keyboard
4. Confirm an App Store Connect app record exists for com.vanellye.eria.ios.
5. Run the ERIA TestFlight upload workflow manually and set confirm_upload to true only after reviewing the candidate.
6. Verify the uploaded build in App Store Connect after Apple processing; upload acceptance alone does not mean testers can install it.

The upload workflow is deliberately manual and approval-gated. It archives with automatic signing, exports an App Store IPA, then uploads using Fastlane and the App Store Connect API key. If the secrets, identifiers, or Apple account permissions are missing, it stops rather than bypassing signing.

## Release gates
- Simulator build and unit/UI tests pass.
- Physical-device keyboard extension test passes.
- Signing identity and provisioning profile match the app and extension identifiers.
- Privacy, export compliance, metadata, and human release approval are complete.
- Upload success and Apple processing are independently verified before claiming TestFlight availability.

No upload is triggered by this runbook.

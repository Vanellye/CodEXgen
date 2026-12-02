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

## Release gates
- Simulator build and unit/UI tests pass.
- Physical-device keyboard extension test passes.
- Signing identity and provisioning profile match the app and extension identifiers.
- Privacy, export compliance, metadata, and human release approval are complete.
- Upload success and Apple processing are independently verified before claiming TestFlight availability.

No upload is triggered by this runbook.

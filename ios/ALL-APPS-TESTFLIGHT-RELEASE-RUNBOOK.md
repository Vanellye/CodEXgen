# iOS all-apps TestFlight release runbook

## Distributable app inventory (from ios/project.yml)

| App | Scheme | Bundle ID | Associated extension |
|---|---|---|---|
| ERIA | ERIA | `com.vanellye.eria.ios` | ORCHID keyboard (`com.vanellye.eria.ios.orchid-keyboard`) embedded as an app extension |
| LOTUS | LOTUS | `com.vanellye.lotus.ios` | None declared |

ORCHID is an embedded extension and is not independently uploaded to TestFlight. If more app schemes or extensions are added, update this matrix and workflow before release.

## Workflow

Dispatch `.github/workflows/ios-all-apps-testflight-upload.yml` manually. `confirm_upload` defaults to false and must be explicitly set true for an upload. `include_lotus` defaults true. The workflow uses the protected `testflight-release` environment, macOS runner, validates protected secret presence and format, archives ERIA and LOTUS, verifies the ORCHID extension is embedded and signed with ERIA, exports App Store Connect IPAs, stores IPA/checksum artifacts, and uploads each selected app with Fastlane.

## Protected environment secrets

Configure these in the GitHub `testflight-release` environment; do not put them in source or chat:

- `IOS_TEAM_ID`
- `APP_STORE_CONNECT_API_KEY_ID`
- `APP_STORE_CONNECT_ISSUER_ID`
- `APP_STORE_CONNECT_API_PRIVATE_KEY`

The Apple Developer team, App Store Connect app records, bundle identifiers, provisioning profile/capabilities and API key permissions must correspond to each app. The current bundle identifiers are repository declarations, not proof that the Apple records exist or are controlled by the configured team. Validate them in App Store Connect before authorizing an upload.

## Evidence states

- `SOURCE_VERIFIED`: target inventory, branch and workflow inspected.
- `TEST_VERIFIED`: simulator/device tests and archive/package checks passed.
- `SIGNED_VERIFIED`: signed archive, IPA export, embedded extension verification and checksum passed.
- `UPLOADED_PROCESSING`: Fastlane upload action returned success; Apple processing may still be underway.
- `TESTFLIGHT_AVAILABLE_INTERNAL` / `TESTFLIGHT_AVAILABLE_EXTERNAL`: only after App Store Connect readback confirms the processed build and tester availability.

A GitHub Actions success or uploaded IPA artifact is not evidence that Apple processed the build. Sending invitations, enabling public links, external beta review and tester membership are separate operations requiring separate approval. Never fabricate an invite URL or redemption code or bypass Apple requirements.

## Current known limitations

The workflow uses the repository's declared bundle IDs and automatic signing. It cannot establish that Apple app records, capabilities, export-compliance declarations or beta-review status are correct until checked against the actual Apple account. The GitHub workflow currently uploads but does not independently poll App Store Connect to confirm processing or tester access; perform a separate readback before reporting distribution as available.

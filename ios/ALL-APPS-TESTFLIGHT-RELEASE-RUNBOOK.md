# iOS all-apps TestFlight release runbook

## Distributable app inventory (from ios/project.yml)

| App | Scheme | Bundle ID | Associated extension |
|---|---|---|---|
| ERIA | ERIA | `com.vanellye.eria.ios` | ORCHID keyboard (`com.vanellye.eria.ios.orchid-keyboard`) embedded as an app extension |
| LOTUS | LOTUS | `com.vanellye.lotus.ios` | None declared |

ORCHID is an embedded extension and is not independently uploaded to TestFlight. If more app schemes or extensions are added, update this matrix and workflow before release.

## Safe preflight and release workflow

Dispatch `.github/workflows/ios-all-apps-testflight-upload.yml` manually from the intended release branch.

- `preflight_only` defaults to `true`. With `confirm_upload=false`, this validates protected credential presence/format and performs read-only App Store Connect lookups for the ERIA and optional LOTUS app records. It does not archive, export, upload, invite testers, or modify Apple records.
- `confirm_upload` defaults to `false`. Signed archives, IPA exports, checksums, artifact upload, and TestFlight upload run only when this is explicitly set to `true`.
- `include_lotus` defaults to `true`; set it false only when intentionally releasing ERIA without LOTUS.
- The workflow checks out the selected dispatch branch, so verify the branch selector before starting.

The read-only preflight is intended to identify missing credentials, incorrect API-key access, or absent/inaccessible App Store Connect app records before spending time on signing and archive steps. A successful lookup establishes that the API key can see the record; it does not establish that signing, capabilities, processing, or tester distribution will succeed.

## Protected environment secrets

Configure these in the GitHub `testflight-release` environment; do not put them in source or chat:

- `IOS_TEAM_ID`
- `APP_STORE_CONNECT_API_KEY_ID`
- `APP_STORE_CONNECT_ISSUER_ID`
- `APP_STORE_CONNECT_API_PRIVATE_KEY`

The Apple Developer team, App Store Connect app records, bundle identifiers, provisioning profile/capabilities and API key permissions must correspond to each app. The current bundle identifiers are repository declarations, not proof that the Apple records exist or are controlled by the configured team. The preflight checks app-record visibility through the API; resolve any missing record or permission in the owning Apple account before authorizing an upload.

## Evidence states

- `SOURCE_VERIFIED`: target inventory, branch and workflow inspected.
- `PREFLIGHT_VERIFIED`: protected secrets passed format checks and requested app records were visible through App Store Connect API.
- `TEST_VERIFIED`: simulator/device tests and archive/package checks passed.
- `SIGNED_VERIFIED`: signed archive, IPA export, embedded extension verification and checksum passed.
- `UPLOADED_PROCESSING`: Fastlane upload action returned success; Apple processing may still be underway.
- `TESTFLIGHT_AVAILABLE_INTERNAL` / `TESTFLIGHT_AVAILABLE_EXTERNAL`: only after App Store Connect readback confirms the processed build and tester availability.

A GitHub Actions success or uploaded IPA artifact is not evidence that Apple processed the build. Sending invitations, enabling public links, external beta review and tester membership are separate operations requiring separate approval. Never fabricate an invite URL or redemption code or bypass Apple requirements.

## Current known limitations

The workflow uses the repository's declared bundle IDs and automatic signing. It cannot establish that capabilities, export-compliance declarations or beta-review status are correct until checked against the actual Apple account. The workflow uploads but does not independently poll App Store Connect to confirm processing or tester access; perform a separate readback before reporting distribution as available.

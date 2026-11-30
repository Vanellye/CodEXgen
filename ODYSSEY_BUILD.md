# Odyssey Android build

Odyssey is the Lotus edition of ERIA.

- Application ID: `com.vanellye.lotus`
- Version name: `1.2.0`
- Version code: `3`
- Minimum Android SDK: `24`

## Build and test

```bash
./gradlew --no-daemon clean :app:assembleLotusDebug :app:testLotusDebugUnitTest
```

The debug APK is produced under `app/build/outputs/apk/lotus/debug/`.

## Broadcast model

- Many-to-one: non-empty input lines become source atoms inside one authenticated encrypted envelope.
- One-to-many: an HTTPS endpoint receives the envelope plus an optional recipient routing manifest.
- Cellular: requests explicitly select an Android cellular network; carrier service and mobile data must be enabled.
- Bluetooth LE: the current implementation advertises a discovery beacon only. It does not send the encrypted payload over BLE.
- Security: AES-GCM keys are currently device-local in Android Keystore. Cross-device delivery requires a separately implemented and user-approved key-pairing/provisioning flow.

The GODmagic name is symbolic protocol branding; this implementation moves ordinary application data and does not provide interdimensional transmission.

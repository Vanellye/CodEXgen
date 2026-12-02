# Odyssey — standalone SIM broadcaster

Odyssey is a separate Android application identity and product flavor, not a Lotus rename.

- Application ID: `com.vanellye.odyssey`
- Product flavor: `odyssey`
- Launcher label: `Odyssey • SIM Broadcaster`
- Version name: `1.0.0`
- Version code: `1`
- Minimum Android SDK: `24`
- Lotus remains a separate application ID: `com.vanellye.lotus`

## Build and test

```bash
./gradlew --no-daemon clean :app:assembleOdysseyDebug :app:testOdysseyDebugUnitTest
```

The debug APK is produced under `app/build/outputs/apk/odyssey/debug/`.

## SIM and broadcast behavior

- Cellular delivery uses Android's normal carrier-provided mobile-data network. It does not read SIM secrets, clone a SIM, bypass carrier controls, or change radio power.
- Named transmission modes: INTERDIMENSIONAL (symbolic cross-domain namespace), GOD (global orchestration namespace), and GODMAGIC (authenticated encrypted payload namespace).
- Many-to-one: separate text lines become source atoms inside one authenticated encrypted envelope, tagged with the selected channel.
- One-to-many: the app prepares recipient-addressed payload copies and sends the envelope plus recipient routing manifest to an HTTPS fan-out endpoint.
- Bluetooth LE currently advertises a service-discovery beacon only; it does not carry the payload.
- AES-GCM keys are generated in Android Keystore and remain local to this installation. Secure cross-device key pairing and a compatible fan-out server are still required for recipient decryption/delivery.
- “Reality modulation” is an optional symbolic framing for user-authored data/state workflows. This software does not alter physical reality, minds, dimensions, or carrier networks.

## Permissions and user control

Network transmission occurs only after the user taps Broadcast and supplies an HTTPS endpoint. Android runtime Bluetooth permissions are requested when needed. Carrier service, mobile data, and a backend endpoint are required.

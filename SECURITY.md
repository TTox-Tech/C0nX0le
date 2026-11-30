# Security Policy — C0nX0le

**Publisher:** [TTox.Tech](https://www.ttox.tech) &nbsp;•&nbsp; **Security Contact:** `contact@ttox.tech`

C0nX0le is architected from the ground up as a **zero-trust, zero-telemetry, minimal-dependency** local gaming controller. This document defines our cryptographic controls, privacy boundaries, threat model, and responsible vulnerability disclosure process.

---

## 1. Privacy & Zero-Telemetry Pledge

- **Zero Cloud Servers:** C0nX0le never transmits controller state, device fingerprints, sensor telemetry, audio buffers, or camera frames to any external server.
- **Zero Third-Party Trackers:** No ad networks, analytics SDKs, crash-reporting wrappers, or social SDKs exist in `gradle/libs.versions.toml` or `app/build.gradle.kts`. Enforced automatically by Stage 1 of `scripts/pre_push_sanity_check.sh`.
- **Least-Privilege Android Permissions:**
  - **Never requested:** `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, `SYSTEM_ALERT_WINDOW`, `QUERY_ALL_PACKAGES`.
  - **Bluetooth Discovery:** Uses `BLUETOOTH_SCAN` strictly with `android:usesPermissionFlags="neverForLocation"` on Android 12+.
  - **Profile Sharing:** Uses Android's zero-permission Storage Access Framework (SAF).
  - **Opt-In Accessibility Labs:** `RECORD_AUDIO` (Breath-Switch / Voice Macros) and `CAMERA` (Head-Tracking Freelook) are strictly opt-in, processed 100% ephemerally in RAM, and **never recorded, saved, or streamed**.

---

## 2. Threat Model & Cryptographic Mitigations

### LAN Packet Spoofing & Replay Attacks (Shared Wi-Fi Networks)
When playing on shared Wi-Fi networks (dormitories, cafes, esports venues), unauthenticated UDP controller protocols are vulnerable to spoofed button presses or replay attacks.

**C0nX0le Mitigations (`BinaryProtocolCodec.kt`):**
1. **Session Key Derivation:** User enters a 6-digit pairing PIN shared out-of-band with the PC receiver. Both sides derive a 32-byte key via `SHA-256("TTox.Tech::C0nX0le::v1::" || PIN)`.
2. **Per-Packet Authentication:** Every 40-byte input frame (`32B payload + 8B tag`), 20-byte ping frame, and 16-byte incoming rumble frame is authenticated with **HMAC-SHA256** (truncated to 64 bits / 8 bytes).
3. **Constant-Time Verification:** Tag comparison uses `java.security.MessageDigest.isEqual(...)` to prevent timing side-channel leaks.
4. **Monotonic Replay Protection:** Every input frame carries a little-endian `uint32` `sequenceId`. Packets with `seq <= lastAcceptedSequence` are deterministically dropped.

### Bluetooth & Hardware Isolation
- **Bluetooth Classic HID (`BluetoothHidDevice`):** Relies on OS-level Bluetooth pairing and link encryption; exposes only standard Report ID 1 gamepad inputs (no arbitrary file/shell access).
- **Sensor Isolation:** High-rate IMU polling stays capped at Google Play–safe 200 Hz (`SENSOR_DELAY_GAME` / `5000 µs`), avoiding the sensitive `HIGH_SAMPLING_RATE_SENSORS` permission.

---

## 3. Supported Versions

| Version | Security Support Status |
| :--- | :--- |
| `1.0.x` | Supported (active security & Play policy updates) |
| `< 1.0.0` | Unsupported |

---

## 4. Reporting a Vulnerability

If you discover a security vulnerability, protocol flaw, cryptographic weakness, or privacy regression in C0nX0le:

1. **Do NOT open a public GitHub issue** disclosing exploit details.
2. Email **`contact@ttox.tech`** with the subject line `[SECURITY][C0nX0le] <short summary>`.
3. Include:
   - Affected file, protocol frame, or Android API level.
   - Step-by-step reproduction instructions or proof-of-concept packet dump.
   - Potential impact assessment.

**Response Commitments (TTox.Tech):**
- Initial acknowledgement within **48 hours**.
- Triage and remediation timeline within **5 business days**.
- Coordinated disclosure credit in `CHANGELOG.md` once a fix is verified and shipped.

# C0nX0le — Living Project Statefile (`STATE.md`)

> Deterministic single source of truth for build health, architecture invariants, feature coverage, verification results, and active engineering priorities.  
> **Publisher:** TTox.Tech (`https://www.ttox.tech` | `contact@ttox.tech`)

---

## 1. Release & Identity Snapshot

| Field | Value |
| :--- | :--- |
| **Project Name** | `C0nX0le` |
| **Application ID / Namespace** | `tech.ttox.c0nx0le` |
| **Current Version** | `1.2.0` (`versionCode = 5`) |
| **Target Platform** | Android API 28 – 36 (`minSdk = 28`, `compileSdk = 36`, `targetSdk = 36`) + Linux/Windows `pc-bridge` |
| **Toolchain** | Gradle 9.3.1 · AGP 9.1.1 · Kotlin 2.2.10 · Compose BOM `2024.09.00` · Python 3 stdlib (`uinput`) |
| **Orientation Policy** | Strictly Locked `sensorLandscape` + Percentage-Proportional `AdaptiveViewport` + Right/Left Handedness & Live Custom CAD |
| **Active Phase** | **Phase 7 Complete (`v1.2.0`)** — Expanded Glass Trackpad, Southpaw Ergonomics, Gyro/Tilt Inversion & 2-Stage Re-Calibration |
| **Built APK Artifact** | `releases/C0nX0le-v1.2.0.apk` (R8-minified, ART-profiled, `lintVital` clean) |
| **Overall Health** | **GREEN** — Build compiled, 14/14 JVM & Robolectric tests passing, PC Bridge verified, all 7 pre-push stages passed |

---

## 2. Architecture & Subsystem Status

| Subsystem | Module / Package | Status | Key Invariants Verified |
| :--- | :--- | :--- | :--- |
| **Core Models & Profiles** | `tech.ttox.c0nx0le.model` | **Stable** | 48 `FeatureDescriptor` entries, 5 adaptive skins, `ControllerSnapshot`, `FeatureEligibility` sealed states |
| **Hardware Profiler** | `engine/HardwareProfiler.kt` | **Stable** | Inspects 18 hardware/sensor domains; deterministic *"Not compatible on this device"* gating |
| **DSP & Sensor Classifiers** | `engine/DspAlgorithms.kt` | **Stable** | 1€ Filter, Elliptical Deadzone + 4 Curves, FFitts Law, Flick Stick, GripSense, BaroTouch, MagGetz, BreathSwitch, TiltSteering |
| **Background Sensor Fusion** | `engine/SensorFusionHub.kt` | **Stable** | Dedicated `HandlerThread("C0nX0leSensorThread")`, 200 Hz `@Volatile` snapshot bridge, 30 Hz UI StateFlow throttle |
| **Volumetric Haptics** | `engine/VolumetricHapticEngine.kt` | **Stable** | 5-tier auto-degrading LRA engine (`DUAL_LRA_STEREO` → `NONE`), Kim & Lee dual-stage trigger, PC rumble decoder |
| **Wire Codecs & Transport** | `transport/` | **Stable** | 40B UDP + HMAC-SHA256 v1, Cemuhook DSU v1001 (`:26760`) CRC32, Bluetooth Classic HID Report ID 1 (13B), `ControllerSessionService` |
| **Persistence Vault** | `data/ProfileRepository.kt` | **Stable** | Local `kotlinx.serialization` JSON store on `Dispatchers.IO`, zero-permission SAF import/export |
| **CNC Industrial UI** | `ui/` + `MainActivity.kt` | **Upgraded** | 36-point CNC Titanium/Carbon overhaul, cached GPU shaders, `62.dp` anodized rail, 5 pro screens |
| **Repo & Docs Suite** | Root + `docs/` + `scripts/` | **Upgraded** | `README.md`, `DEVPLAN.md`, `STATE.md`, `ARCHITECTURE.md`, `PROTOCOL.md`, `SECURITY.md`, `CONTRIBUTING.md`, `CHANGELOG.md` |

---

## 3. Feature & Polish Completion Ledger

### 48-Feature Hardware-Gated Matrix
| Domain | Feature IDs | Implemented | Hardware-Gated |
| :--- | :---: | :---: | :---: |
| **A. Touch & Ergonomics** | `#01 – #10` | `10 / 10` | `10 / 10` |
| **B. 6-Axis Motion & DSP** | `#11 – #18` | `8 / 8` | `8 / 8` |
| **C. Volumetric Haptics** | `#19 – #23` | `5 / 5` | `5 / 5` |
| **D. Multi-Protocol Connectivity** | `#24 – #30` | `7 / 7` | `7 / 7` |
| **E. Intelligence, Studio & Telemetry** | `#31 – #36` | `6 / 6` | `6 / 6` |
| **F. Accessibility & Experimental Sensor Lab** | `#37 – #48` | `12 / 12` | `12 / 12` |
| **Total** | **`#01 – #48`** | **`48 / 48 (100%)`** | **`48 / 48 (100%)`** |

### 46-Point Flagship Polish & Engineering Overhaul
- **Part 1 — Visual, Ergonomic & Industrial Hardware Polish (Points 1–36):** `36 / 36` implemented on disk (`Theme.kt`, `C0nX0leComponents.kt`, `MainActivity.kt`, `PlaySurfaceScreen.kt`, `CommandHubScreen.kt`, `LayoutStudioScreen.kt`, `SensorLabScreen.kt`, `AboutTToxScreen.kt`, `img_chassis_carbon.jpg`, `img_ttox_circuit.jpg`).
- **Part 2 — Open-Source Repository & Documentation Excellence (Points 37–46):** `10 / 10` implemented (`.gitignore`, `DEVPLAN.md`, `STATE.md`, `README.md`, `docs/ARCHITECTURE.md`, `docs/PROTOCOL.md`, `SECURITY.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, `scripts/pre_push_sanity_check.sh`).

---

## 4. Automated Verification Matrix (7-Stage Gate)

| Stage | Check | Verification Command / Target | Current Status |
| :---: | :--- | :--- | :---: |
| **1/7** | Supply-Chain Dependency Audit | Zero unapproved 3P SDKs in `libs.versions.toml` & `app/build.gradle.kts` | **PASS** |
| **2–4/7** | Compilation + JVM & Robolectric Tests | `gradle :app:testDebugUnitTest --no-daemon` (14 test cases) | **PASS** |
| **5/7** | Google Play Store Policy Preflight | Manifest permissions, `connectedDevice` FGS, `C0nX0le` label, mipmaps | **PASS** |
| **6/7** | Release R8 Minification & PC Bridge Audit | `isMinifyEnabled = true`, `isShrinkResources = true`, `py_compile pc-bridge/c0nx0le_bridge.py` | **PASS** |
| **7/7** | Public Repo Hygiene, Docs & `TTox.Tech` Signature | Required OSS docs present, clean open-source repository hygiene, `TTox.Tech` verified | **PASS** |

### Verified Unit & Robolectric Test Coverage (`DspAndProtocolTest.kt` & `HardwareEligibilityRobolectricTest.kt`)
1. `oneEuroFilter_attenuatesHighFrequencyTremorAtRest`
2. `flickStick_pushingDownSnaps180Degrees`
3. `stickCurves_respectInnerDeadzoneAndMonotonicity`
4. `ffittsHitbox_expandsGracefullyWithFingerContact`
5. `gripSenseBackTap_detectsZImpulseAndRejectsRumbleWindow`
6. `baroTouchAndMagGetzAndBreathSwitch_classifyThresholds`
7. `binaryCodec_authenticatesHmacAndRejectsTamperedOrReplayedPackets`
8. `cemuhookDsuPacket_hasValidHeaderAndCrc32`
9. `bluetoothHidSpec_descriptorAndReportAreWellFormed`
10. `pingPongHmacAndDsuHandshakeAndPairingUri_validateCorrectly`
11. `gyroAndTiltInversionAndHorizonWrap_behaveDeterministically`
12. `layoutProfile_roundTripsHandednessAndInversionSettings`
13. `hardwareProfiler_gracefullyMarksMissingHardwareUnsupported` (Robolectric headless hardware-absence validation)
14. `hardwareProfiler_reportsValidDeviceReportFields` (Robolectric hardware matrix audit)

---

## 5. Known Constraints & Next Engineering Priorities

- **PC Companion Bridge (`pc-bridge/c0nx0le_bridge.py`):** Shipped in `v1.1.0` with zero pip dependencies on Linux (`/dev/uinput`) and optional `vgamepad`/ViGEmBus support on Windows, plus native Cemuhook DSU `:26760` and driverless Composite Bluetooth Classic HID.
- **Release Signing Pipeline:** Configure production Play App Signing keystore strictly via external CI environment secrets (`C0NX0LE_KEYSTORE_PATH`, `C0NX0LE_KEYSTORE_PASSWORD`, `C0NX0LE_KEY_ALIAS`, `C0NX0LE_KEY_PASSWORD`) — all keystores remain excluded by `.gitignore`.
- **Real-Device Latency Profiling:** Capture 120 Hz / 240 Hz motion-to-photon telemetry benchmarks across dual-LRA flagship phones and foldable hinge devices.

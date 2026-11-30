<div align="center">

# C0nX0le — Master Engineering Development Plan (`DEVPLAN`)

**Publisher:** [TTox.Tech](https://www.ttox.tech) &nbsp;•&nbsp; **Contact:** `contact@ttox.tech` &nbsp;•&nbsp; **Package:** `tech.ttox.c0nx0le`  
**Architecture:** Kotlin 2.2 · Jetpack Compose · Material 3 · Zero-Bloat Official AndroidX Stack

</div>

---

## 1. Mission & Product Charter

**C0nX0le** is a precision, strictly landscape-only Android gaming controller engineered to transform any modern Android smartphone into a flagship PC & Bluetooth HID pro-gamepad (Xbox XInput, PlayStation DualSense/DS4, Cemuhook DSU `:26760`, USB Bridge, and driverless Bluetooth Classic HID).

Unlike casual touch-pad utilities, C0nX0le is designed around **five non-negotiable engineering pillars**:

| Pillar | Engineering Standard | Enforcement Mechanism |
| :--- | :--- | :--- |
| **1. Industrial Pro-Hardware UX** | CNC anodized titanium & forged-carbon cockpit, tactile physical silhouettes, strict `sensorLandscape` lock, zero clutter | Cached `drawWithCache` GPU shaders, 4-tier obsidian surface hierarchy, auto-quiet HUD chrome |
| **2. Sub-5 ms Deterministic Pipeline** | 200 Hz background IMU fusion, lock-free multi-touch `PointerInput`, 40-byte little-endian UDP wire frames | Dedicated `HandlerThread`, `@Volatile` lock-free snapshot bridge, `WIFI_MODE_FULL_LOW_LATENCY` |
| **3. Exhaustive Sensor Maximization** | Inspects 18 smartphone hardware/sensor domains and gates 48 features with clear *"Not compatible on this device"* states | `HardwareProfiler` capability engine + standardized `FeatureEligibility` sealed state machine |
| **4. Zero-Trust Security & Privacy** | Zero analytics, zero ad SDKs, zero cloud telemetry, zero storage/location permissions, HMAC-SHA256 LAN packet authentication | Stage 1 supply-chain grep gate, Stage 5 Play policy check, constant-time `MessageDigest.isEqual` |
| **5. Public Open-Source Craftsmanship** | Minimal official AndroidX + Kotlin dependencies, full architectural documentation, automated 7-stage pre-push verification | `scripts/pre_push_sanity_check.sh`, `DEVPLAN.md`, `STATE.md`, `docs/ARCHITECTURE.md`, `docs/PROTOCOL.md` |

---

## 2. Phased Engineering Roadmap (Phases 0 → 6)

### Phase 0 — Architecture, Security & Play Policy Foundation `[COMPLETED]`
- [x] Establish package `tech.ttox.c0nx0le`, app name `C0nX0le` (7 chars, Play Store compliant), and publisher identity `TTox.Tech`.
- [x] Enforce strict landscape-only orientation (`android:screenOrientation="sensorLandscape"`) with immersive cutout handling (`LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`).
- [x] Lock dependency catalog (`gradle/libs.versions.toml`) strictly to official AndroidX, Compose BOM, Kotlin Serialization, and JVM/Robolectric test libraries.
- [x] Configure Android 14+ Foreground Service (`foregroundServiceType="connectedDevice"`), `BLUETOOTH_SCAN` with `neverForLocation`, and zero broad storage/location permissions.
- [x] Enforce R8 full-mode minification and resource shrinking for release builds (`isMinifyEnabled = true`, `isShrinkResources = true`).

### Phase 1 — Exhaustive Hardware Introspection & 48-Feature Matrix `[COMPLETED]`
- [x] Implement `HardwareProfiler` fingerprinting 18 sensor/hardware domains (6-Axis Gyro, Accelerometer/Linear Accel, Game Rotation Vector, 10-Finger Capacitive Digitizer, LRA Haptic Array, Side Hardware Keys, Wi-Fi Low-Latency Stack, Bluetooth Classic HID, USB Bridge, Thermal & Power Telemetry, Foldable Hinge Angle, Proximity, Ambient Light, Magnetometer, Barometer, Opt-In Microphone, Opt-In Front Camera, plus audited pruned sensors).
- [x] Build deterministic 48-feature eligibility evaluator (`Supported`, `DegradedFallback`, `PermissionRequired`, `HardwareUnsupported`) across 6 domains (Touch/Ergonomics, 6-Axis Motion & DSP, Volumetric Haptics, Multi-Protocol Connectivity, Intelligence/Studio/Telemetry, and Accessibility/Experimental Sensor Lab).
- [x] Display explicit hardware-absence states (*"Not compatible on this device — requires..."*) for missing sensors rather than hiding or crashing features.

### Phase 2 — Peer-Reviewed HCI DSP & Volumetric Haptics Engine `[COMPLETED]`
- [x] **1€ Adaptive Low-Pass Filter** (`OneEuroFilter`) suppressing 8–12 Hz physiological tremor at rest with zero flick lag.
- [x] **Elliptical Anti-Deadzone & Response Curves** (`StickCurveMath`: Linear, Exponential, Hermite S-Curve, Esports Dual-Zone).
- [x] **FFitts Law Hit-Expansion** (`FFittsHitboxCalculator`) modeling finger-pad contact variance (`touchMajor`).
- [x] **Flick Stick 360° Polar Yaw Snap** (`FlickStickProcessor`) freeing gyro exclusively for micro-aim tracking.
- [x] **Inertial & Experimental Classifiers**: `GripSenseBackTapDetector` (Z-axis chassis tap L4/R4 with 120 ms rumble lockout), `BaroTouchSqueezeDetector` (>0.28 hPa IP68 squeeze), `MagGetzTriggerDetector` (>38 µT passive magnet trigger), `BreathSwitchClassifier` (local PCM RMS airflow puff switch), and `TiltSteeringMath` (quaternion roll steering).
- [x] **Volumetric LRA Haptics Engine** (`VolumetricHapticEngine`): 5-tier auto-degrading haptic stack (`DUAL_LRA_STEREO` → `HD_PRIMITIVES` → `AMPLITUDE_CONTROL` → `LEGACY_ERM` → `NONE`), Kim & Lee dual-stage trigger slope + snap wall, per-control tactile signatures, and bidirectional PC rumble translation.

### Phase 3 — Authenticated Multi-Protocol Transport Stack `[COMPLETED]`
- [x] **C0nX0le Binary UDP v1 Codec** (`BinaryProtocolCodec`): 40-byte little-endian frame (`32B payload + 8B truncated HMAC-SHA256`) with 6-digit PIN SHA-256 session key derivation, constant-time tag verification, and monotonic replay guard.
- [x] **Bidirectional PC Rumble & RTT Ping/Pong** (`PACKET_TYPE_RUMBLE`, `PACKET_TYPE_PING` / `PONG`).
- [x] **Cemuhook DSU v1001 Motion Server** (`CemuhookDsuCodec`): Standard 100-byte UDP port `26760` packet with CRC32 checksum, 6-axis IMU, touchpad, and analog triggers for Cemu, Dolphin, Yuzu/Ryujinx, and DS4Windows.
- [x] **Driverless Bluetooth Classic HID** (`BluetoothHidGamepadSpec`): Compliant 13-byte Report ID 1 HID descriptor (16 buttons, 8-way Hat Switch, 4×16-bit sticks, 2×8-bit triggers).
- [x] **LAN mDNS Discovery (`NsdManager`) + USB Tether/ADB Loopback Bridge + Connected-Device Foreground Service**.

### Phase 4 — Zero-Jank Threading & 36-Point Industrial CNC UI Overhaul `[COMPLETED]`
- [x] Resolve `SurfaceSyncGroup` 1000 ms frame stall by migrating all `SensorManager` callbacks to a dedicated background `HandlerThread("C0nX0leSensorThread")`, maintaining 200 Hz lock-free `@Volatile` transport reads while throttling UI `StateFlow` updates to ~30 Hz.
- [x] Offload startup profile I/O (`Dispatchers.IO`) and `HardwareProfiler.inspectDevice()` (`Dispatchers.Default`) off the Main Thread.
- [x] Execute full **36-Point Industrial Pro-Hardware UI Polish**:
  - 4-tier obsidian-titanium color tokens + single-accent discipline + tabular monospace telemetry (`tnum`).
  - Studio forged-carbon faceplate (`img_chassis_carbon.jpg`) & CNC silicon crest (`img_ttox_circuit.jpg`) with OLED `#000000` stealth bypass.
  - Sculpted CNC gamepad deck: zero-text knurled thumbsticks with directional velocity arcs & steel collars, unified CNC cross D-pad with Xbox Elite octagonal dish & continuous 8-way thumb-roll, custom Canvas-drawn PlayStation geometric vector glyphs (`△ ○ ✕ □`) & Xbox double-shot domes, wrap-around dual-stage triggers (82% break-wall notch), recessed OLED touchpad with non-blocking boot sequence, angled titanium L4/R4 back paddles, auto-quiet HUD chrome, and spring slide-down Tactical Command Deck.
  - Pro engineering sub-screens: `01 // DEVICE TELEMETRY` Command Hub with readiness ring, `02 // STICK CURVE & DSP` CAD drafting studio with millimeter ruler ticks & live drag crosshairs, `03 // IMU OSCILLOSCOPE` phosphor dual-trace scope + synchronized LRA haptic pulse bench, and `04 // HARDWARE PASSPORT` TTox.Tech SBOM view.

### Phase 5 — Elite Open-Source Repository Engineering & Release Hygiene `[COMPLETED]`
- [x] Harden `.gitignore` for public GitHub distribution (zero local secrets, build caches, keystores, or workspace metadata).
- [x] Author comprehensive documentation suite: `README.md`, `DEVPLAN.md`, `STATE.md`, `docs/ARCHITECTURE.md`, `docs/PROTOCOL.md`, `SECURITY.md`, `CONTRIBUTING.md`, and `CHANGELOG.md`.
- [x] Upgrade `scripts/pre_push_sanity_check.sh` 7-stage gate to validate supply chain, JVM/Robolectric tests, Play Store compliance, R8 config, documentation integrity, clean open-source repository hygiene, and `TTox.Tech` attribution.

### Phase 6 — Companion PC Bridge, Pro Remapping & Production Readiness `[COMPLETED — v1.1.0]`
- [x] Publish zero-dependency companion **C0nX0le-Bridge** (`pc-bridge/c0nx0le_bridge.py` mapping 40-byte UDP+HMAC frames to Linux kernel `/dev/uinput` Xbox 360 + `FF_RUMBLE` and Windows ViGEmBus, with signed `PING`/`PONG` RTT and Avahi mDNS).
- [x] Standardize composite Bluetooth Classic HID (Linux/Steam `BTN_GAMEPAD` order, zero D-Pad leakage, Desktop Mouse + Keyboard Shortcuts + HID Rumble output) and complete Cemuhook DSU (`MSG_VERSION` + `MSG_PORT_INFO`) handshake.
- [x] Wire Layout Studio custom coordinates/scale/opacity live into `PlaySurfaceScreen`, add L3/R3 stick clicks, Paddle/Volume Key Remapper, Custom Macro/Turbo Builder, and 1-tap `c0nx0le://` Quick-Pair URI.
- [ ] Add signed Play App Signing upload keystore pipeline (CI/CD release track, never stored in Git).
- [ ] Publish localized Play Store listing assets and Data Safety declaration (`No data collected / No data shared`).

---

## 3. Peer-Reviewed Research Foundations

| System Component | Academic / Industry Citation | Implementation Location |
| :--- | :--- | :--- |
| Adaptive Tremor Filter | Casiez, G., Roussel, N., & Vogel, D. (2012). *1€ Filter: A Simple Speed-based Low-pass Filter for Noisy Input in Interactive Systems*. ACM CHI. | `DspAlgorithms.kt :: OneEuroFilter` |
| Adaptive Touch Hitboxes | Bi, X., Li, Y., & Zhai, S. (2013). *FFitts Law: Modeling Finger Touch with Fitts' Law*. ACM CHI. | `DspAlgorithms.kt :: FFittsHitboxCalculator` |
| Flick Stick Polar Aiming | Smart, J. (2020). *Flick Stick: Instant 360° Horizontal Turning for Gyro Controllers*. | `DspAlgorithms.kt :: FlickStickProcessor` |
| Rear-Tap & Contact Force | Goel, M., Wobbrock, J., & Patel, S. (2012). *GripSense: Using Built-in Sensors to Detect Hand Posture and Pressure on Commodity Mobile Phones*. ACM UIST. | `DspAlgorithms.kt :: GripSenseBackTapDetector` |
| Force-Displacement Triggers | Kim, H., & Lee, W. (2020). *Force-Displacement Trigger Feedback via Linear Resonant Actuators*. ACM UIST. | `VolumetricHapticEngine.kt` |
| Eyes-Free Boundary Haptics | Hoggan, E., & Brewster, S. (2007/2008). *Investigating the Effectiveness of Tactile Feedback for Mobile Touchscreens*. ACM CHI. | `PlaySurfaceScreen.kt` + `VolumetricHapticEngine.kt` |
| Passive Magnetic Triggers | Hwang, S., Ahn, M., & Wohn, K. (2013). *MagGetz: Customizable Passive Tangible Controllers on and around Conventional Mobile Devices*. ACM UIST. | `DspAlgorithms.kt :: MagGetzTriggerDetector` |
| Sealed-Chassis Squeeze | Google Research / BaroTouch (Atmospheric Pressure Chassis Deformation). | `DspAlgorithms.kt :: BaroTouchSqueezeDetector` |

---

## 4. Engineering Risk & Mitigation Matrix

| Risk ID | Risk Description | Severity | Mitigation Strategy | Status |
| :--- | :--- | :--- | :--- | :--- |
| **R-01** | High-frequency IMU callbacks saturating Android Main Thread & causing `SurfaceSyncGroup` stalls | High | Dedicated `HandlerThread("C0nX0leSensorThread")`, lock-free `@Volatile` 200 Hz bridge, 30 Hz UI throttle | **Mitigated** |
| **R-02** | Unauthenticated UDP injection on shared LANs (dorms, esports venues) | High | Mandatory 6-digit PIN deriving SHA-256 session key, 8-byte truncated HMAC-SHA256, monotonic replay window | **Mitigated** |
| **R-03** | False rear-tap triggers caused by device's own LRA haptic motor | Medium | 120 ms deterministic rumble lockout (`notifyHapticRumble`) + Z-axis vs planar acceleration ratio filter (`1.15x`) | **Mitigated** |
| **R-04** | Google Play rejection due to excessive permissions or missing Android 14 FGS type | High | Zero storage/location permissions, `neverForLocation` flag, `connectedDevice` FGS type, SAF profile I/O, Stage 5 automated check | **Mitigated** |
| **R-05** | Thermal throttling dropping touch/IMU polling rates during long sessions | Medium | `PowerManager.ThermalStatus` observer scaling down decorative shaders & haptic gain before OS CPU clamping | **Mitigated** |
| **R-06** | Supply-chain bloat or third-party telemetry leaks | High | Hard ban on non-AndroidX runtime SDKs enforced via Stage 1 grep gate in `scripts/pre_push_sanity_check.sh` | **Mitigated** |

---

## 5. Dependency Governance Policy

C0nX0le follows a **Zero-Bloat Supply-Chain Policy**:
1. **Allowed Runtime Dependencies:** Official `androidx.*` Jetpack/Compose libraries and `org.jetbrains.kotlinx:kotlinx-serialization-json` only.
2. **Prohibited Runtime Dependencies:** Analytics SDKs, ad networks, crash reporters, third-party HTTP/networking wrappers (raw `java.net.DatagramSocket` and Android `NsdManager` are used directly), DI reflection frameworks, or opaque native blobs.
3. **Audit Rule:** Any proposed library addition requires written justification in a PR and must pass Stage 1 of `scripts/pre_push_sanity_check.sh`.

---

## 6. Google Play Store Release Checklist

- [x] Application ID finalized as `tech.ttox.c0nx0le` (`minSdk = 28`, `targetSdk = 36`, `compileSdk = 36`).
- [x] App name `C0nX0le` (7 chars, no emojis, no ALL-CAPS buzzwords).
- [x] Adaptive launcher icon + full `mdpi`–`xxxhdpi` legacy & round mipmap assets verified.
- [x] Strict `sensorLandscape` orientation with edge-to-edge display cutout handling.
- [x] R8 minification & resource shrinking enabled on `release` build type.
- [x] Zero broad storage (`READ_EXTERNAL_STORAGE`/`READ_MEDIA_*`) or location permissions.
- [x] All 11 JVM + Robolectric tests passing with zero hardware-absence crashes.
- [ ] Release keystore signing configured externally via CI secrets (never committed).
- [ ] Play Console Data Safety form submitted declaring zero data collection / zero third-party sharing.

---

<div align="center">
<sub>Maintained by <strong>TTox.Tech</strong> • <a href="https://www.ttox.tech">www.ttox.tech</a> • <code>contact@ttox.tech</code></sub>
</div>

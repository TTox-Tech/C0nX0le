<div align="center">

<img src="app/src/main/res/drawable/img_ttox_circuit.jpg" alt="C0nX0le by TTox.Tech — CNC Hardware Controller" width="100%" style="max-width: 820px; border-radius: 14px;" />

<br />
<br />

# C 0 n X 0 l e

### Flagship CNC-Grade Landscape Gaming Controller for Android → PC & Bluetooth HID

*Sub-5 ms Authenticated UDP · 6-Axis 1€ Gyro Aim & Flick Stick · 5-Tier Volumetric LRA Haptics · 18-Sensor Hardware Profiler · 48 Hardware-Gated Features · Zero Telemetry*

<br />

[![Version](https://img.shields.io/badge/Release-v1.2.0-00F0FF?style=for-the-badge)](CHANGELOG.md)
[![Platform](https://img.shields.io/badge/Android-API%2028%E2%80%9336-3DDC84?style=for-the-badge&logo=android&logoColor=white)](app/build.gradle.kts)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](gradle/libs.versions.toml)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](gradle/libs.versions.toml)
[![Orientation](https://img.shields.io/badge/Orientation-Sensor%20Landscape-FF3B5C?style=for-the-badge)](#industrial-cnc-cockpit)
[![Security](https://img.shields.io/badge/Auth-HMAC--SHA256%20%2B%20Replay%20Guard-00E5A0?style=for-the-badge)](docs/PROTOCOL.md)
[![Telemetry](https://img.shields.io/badge/Trackers%20%26%20Ads-ZERO-111827?style=for-the-badge)](SECURITY.md)
[![Publisher](https://img.shields.io/badge/Publisher-TTox.Tech-00F0FF?style=for-the-badge)](https://www.ttox.tech)

<br />

**[Architecture](#system-architecture)** ·
**[Wire Protocol](#40-byte-authenticated-wire-frame)** ·
**[48 Features](#48-hardware-gated-features)** ·
**[18-Sensor Matrix](#18-sensor-hardware-profiler)** ·
**[PC Quickstart](#pc--emulator-quickstart)** ·
**[SBOM & Security](#zero-bloat-sbom--security)** ·
**[DevPlan](DEVPLAN.md)** ·
**[Statefile](STATE.md)**

</div>

---

## Why C0nX0le?

Most mobile gamepad apps are cluttered overlays bloated with ad SDKs, sluggish main-thread polling, and flat buttons that feel lifeless on glass. **C0nX0le** by **[TTox.Tech](https://www.ttox.tech)** is engineered like pro-esports hardware firmware:

| Engineering Capability | C0nX0le Specification |
| :--- | :--- |
| **CNC Industrial Landscape Cockpit** | Strictly locked `sensorLandscape` with sculpted forged-carbon & brushed-titanium controls, knurled palm grip ribs, full **Right-Handed & Left-Handed (Southpaw)** deck mirroring, enlarged recessed OLED touchpad, and dynamic top telemetry capsule. |
| **Expanded Desktop Glass Trackpad** | Dedicated **`MOUSE` mode** opens a ~74% × ~85% precision multi-touch glass trackpad with velocity acceleration, 1-finger L-Click, 2-finger R-Click & smooth vertical scroll, handedness-mirrored knurled scroll rail, `0.9x/1.5x/2.3x` sensitivity presets, and PC shortcut dock. |
| **Zero-Jank 200 Hz Sensor & Calibration Engine** | Dedicated `HandlerThread("C0nX0leSensorThread")` with lock-free `@Volatile` snapshots, per-axis **Gyro Inversion (`Pitch` / `Yaw` / `Roll`)**, **Opposite-Motion Tilt-Steering Inversion**, instant **`0°` Horizon Re-Center**, and **1.5s Full IMU Bias & Horizon Calibration** with live progress bar. |
| **Peer-Reviewed HCI & DSP** | Built-in **1€ Adaptive Low-Pass Filter** (CHI 2012), **FFitts Law Hit-Expansion** (CHI 2013), **Elliptical Deadzone + 4 Esports Curves**, **Flick Stick 360° Yaw Snaps**, **GripSense Rear-Tap Paddles** (UIST 2012), **BaroTouch Squeeze**, **MagGetz Magnetic Trigger** (UIST 2013), and **QuadStick Breath-Switch**. |
| **Volumetric 5-Tier LRA Haptics** | Auto-profiles device actuators (`DUAL_LRA_STEREO` → `HD_PRIMITIVES` → `AMPLITUDE_CONTROL` → `LEGACY_ERM` → `NONE`), synthesizing Kim & Lee force-displacement trigger break-walls and bidirectional PC stereo rumble. |
| **4-Protocol Hybrid Transport** | Unified canonical state across **40B Authenticated UDP+HMAC-SHA256**, **USB Tether/ADB Loopback**, **Cemuhook DSU v1001 (`:26760`)**, and **Driverless Bluetooth Classic HID (13B Report ID 1 + Mouse Report ID 2)**. |
| **Honest Hardware Compatibility** | Automatically inspects 18 phone hardware domains on boot. Any unsupported feature displays a standardized *"Not compatible on this device — requires..."* badge instead of crashing or failing silently. |

---

## Industrial CNC Cockpit

C0nX0le ships with **5 hot-swappable industrial hardware skins** accessible live from the spring slide-down Tactical Command Deck without leaving your game:

| Skin Profile | Visual Identity | Best For |
| :--- | :--- | :--- |
| **`TACTICAL_CARBON`** | Forged carbon faceplate, brushed titanium rings, cyan plasma LED trim (`#00F0FF`) | Default flagship esports cockpit |
| **`XBOX_VELOCITY`** | Matte obsidian anodized shell, emerald pulse accent (`#10E860`), `A/B/X/Y` double-shot domes | PC Xbox XInput / Game Pass |
| **`PLAYSTATION_PULSE`** | Ceramic obsidian trim, cobalt lightbar (`#2979FF`), custom Canvas-drawn `△ ○ ✕ □` vector glyphs | PC DualSense / DS4 / Emulators |
| **`OLED_STEALTH`** | Pure `#000000` unlit pixel bypass, dim stealth HUD, sub-pixel burn-in drift | Dark-room AMOLED marathon sessions |
| **`HIGH_CONTRAST_A11Y`** | High-contrast WCAG AAA luminance rings, bold geometric differentiation, sticky ADS/Sprint latches | Daylight glare & accessible play |

---

## System Architecture

> Full mathematical DSP formulations, threading invariants, and GPU shader caching are documented in **[`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)**.

```mermaid
flowchart TB
    subgraph HW["Android Hardware Layer (18 Inspected Domains)"]
        S1["6-Axis Gyro + Accel + GameRot (200 Hz)"]
        S2["10-Finger Capacitive Digitizer (touchMajor)"]
        S3["Barometer / Magnetometer / Prox / Light / Hinge"]
        S4["Opt-In Mic PCM / Front Cam (RAM-Only)"]
    end

    subgraph CORE["C0nX0le Core Engine (Zero Main-Thread Blocking)"]
        TH["HandlerThread: C0nX0leSensorThread"]
        DSP["DSP Suite: 1€ Filter · FFitts · Flick Stick · Curves · Classifiers"]
        PROF["HardwareProfiler: 48-Feature Eligibility Matrix"]
        SNAP["Lock-Free @Volatile ControllerSnapshot (200 Hz)"]
    end

    subgraph UI["Jetpack Compose Industrial CNC UI (sensorLandscape · 30 Hz Telemetry)"]
        DECK["Play Surface · Command Hub · Layout CAD Studio · Sensor Lab · Passport"]
    end

    subgraph LINK["Multi-Protocol Transport & Feedback (Dispatchers.IO)"]
        UDP["40B UDP + HMAC-SHA256 (Wi-Fi LL / USB Bridge)"]
        DSU["Cemuhook DSU v1001 (:26760 · CRC32)"]
        BTHID["Bluetooth Classic HID (13B Report ID 1)"]
        HAPTIC["5-Tier Volumetric LRA Haptic Engine"]
    end

    S1 & S3 & S4 --> TH --> DSP --> SNAP
    S2 --> DECK --> DSP
    PROF --> DECK
    SNAP --> UDP & DSU & BTHID
    SNAP -. "33 ms Throttled StateFlow" .-> DECK
    UDP -- "Bidirectional PC Rumble (0x20)" --> HAPTIC
    DECK -- "Trigger Break-Wall & Detents" --> HAPTIC
```

---

## 40-Byte Authenticated Wire Frame

> Complete byte tables for UDP v1, PC Rumble (`0x20`), RTT Ping (`0x30`), Cemuhook DSU (`:26760`), and Bluetooth HID Report ID 1 live in **[`docs/PROTOCOL.md`](docs/PROTOCOL.md)**.

```text
Offset  0         1         2         3         4..7              8..11
      +---------+---------+---------+---------+-----------------+-----------------+
      | 'C' 0x43| '0' 0x30| Ver 0x01|ModeFlags|  sequenceId u32 | buttonsMask u32 |
      +---------+---------+---------+---------+-----------------+-----------------+
Offset 12..15             16..19              20..21            22..27
      +-------------------+-------------------+-----------------+-----------------+
      | Left Stick i16×2  | Right Stick i16×2 |  L2 / R2  u8×2  | 3-Axis Gyro i16 |
      +-------------------+-------------------+-----------------+-----------------+
Offset 28..29             30        31        32..39
      +-------------------+---------+---------+-----------------------------------+
      | Touchpad X/Y u8×2 | AuxFlag | Hinge u8|   HMAC-SHA256 Tag (64-bit trunc)  |
      +-------------------+---------+---------+-----------------------------------+
        Key = SHA-256("TTox.Tech::C0nX0le::v1::" || 6-Digit PIN)  ·  Constant-Time Check
```

---

## 48 Hardware-Gated Features

Every feature is evaluated at launch against real physical device sensors and runtime permissions (`HardwareProfiler.kt`). Missing sensors automatically render a clear *"Not compatible on this device"* diagnostic rather than failing silently.

<details>
<summary><strong>Explore All 48 Features Across 6 Domains (Click to Expand)</strong></summary>

<br />

#### Domain A — Touch & Ergonomics (`#01 – #10`)
| # | Feature | Engineering / HCI Basis |
| :-: | :--- | :--- |
| `01` | Floating Dynamic Thumbsticks | Ergonomic Thumb-Arc HCI |
| `02` | FFitts-Law Adaptive Hit-Expansion | Bi, Li & Zhai (ACM CHI 2013) |
| `03` | Elliptical Anti-Deadzone & Axial Snap | Accot-Zhai Steering Law |
| `04` | Custom Stick Response Curves (Linear, Exp, S-Curve, Dual-Zone) | Accot-Zhai Steering Law |
| `05` | Thumb-Arc Ergonomic Presets (Standard, Claw, Compact, Tablet-Split) | Mobile Ergonomics Research |
| `06` | 10-Finger Lock-Free Multi-Touch Pipeline | Compose Pointer-ID Isolation |
| `07` | Capacitive Force-Touch Analog Triggers (`touchMajor` + travel) | Goel et al. GripSense (UIST 2012) |
| `08` | Swipe-Combo & Chorded Face Buttons | Fast-Twitch Touch HCI |
| `09` | Virtual DualSense Center Touchpad (tap-click, scroll, lightbar) | DualSense HID Specification |
| `10` | OLED Anti-Burn-In Shift & Stealth Dimmer | AMOLED Display Longevity |

#### Domain B — 6-Axis Motion & DSP (`#11 – #18`)
| # | Feature | Hardware Gate |
| :-: | :--- | :--- |
| `11` | 6-Axis Gyro Aiming (Player & World Space) | `TYPE_GYROSCOPE` |
| `12` | 1€ Adaptive Low-Pass Tremor Filter (8–12 Hz suppression) | `TYPE_GYROSCOPE` |
| `13` | Flick Stick Instant 360° Polar Yaw Snap | `TYPE_GYROSCOPE` |
| `14` | Gyro Ratcheting Activation Modes (Always, ADS, Stick, Pause) | `TYPE_GYROSCOPE` |
| `15` | Tilt-Steering Wheel Mode (adjustable lock + center detent) | `TYPE_ACCELEROMETER` |
| `16` | Inertial Rear-Tap Back Paddles (`L4`/`R4` + 120 ms rumble lockout) | `TYPE_LINEAR_ACCELERATION` |
| `17` | Shake-to-Reload & Quick IMU Macros | `TYPE_ACCELEROMETER` |
| `18` | Stationary Gyro Bias Auto-Zero Calibration | `TYPE_GYROSCOPE` |

#### Domain C — Volumetric Haptics (`#19 – #23`)
| # | Feature | Hardware Gate |
| :-: | :--- | :--- |
| `19` | Force-Displacement Dual-Stage Adaptive Triggers (Kim & Lee, UIST) | Auto-Tiered LRA / Vibrator |
| `20` | Eyes-Free Haptic Boundary Detents (Hoggan & Brewster, CHI) | Auto-Tiered LRA / Vibrator |
| `21` | Bidirectional PC Rumble-to-LRA Translator | Auto-Tiered LRA / Vibrator |
| `22` | Per-Control Tactile Signatures (micro-switch, dome, heavy paddle) | Auto-Tiered LRA / Vibrator |
| `23` | Auto-Degrading 5-Tier Haptic Engine (`DUAL_LRA` → `NONE`) | `VibratorManager` / `Vibrator` |

#### Domain D — Multi-Protocol Connectivity (`#24 – #30`)
| # | Feature | Protocol / Spec |
| :-: | :--- | :--- |
| `24` | Hybrid USB / Wi-Fi UDP / Bluetooth HID Switcher | Unified Canonical Snapshot |
| `25` | Native Driverless Bluetooth Classic HID Gamepad | `BluetoothHidDevice` (13B Report ID 1) |
| `26` | PC Xbox 360 (XInput) Emulation Mode | 40B UDP+HMAC → ViGEmBus / `uinput` |
| `27` | PC DualSense / DS4 Emulation Mode | Touchpad + Triggers + 6-Axis IMU |
| `28` | Built-In Cemuhook DSU Motion Server | Standard UDP `:26760` (CRC32 v1001) |
| `29` | mDNS Auto-Discovery & 6-Digit PIN HMAC Auth | `NsdManager` + SHA-256 / HMAC-SHA256 |
| `30` | Deterministic Packet Pacing & Neutral-Axis Watchdog | Monotonic `seq` + Replay Guard |

#### Domain E — Intelligence, Studio & Telemetry (`#31 – #36`)
| # | Feature | Module |
| :-: | :--- | :--- |
| `31` | Automatic 18-Sensor Device Hardware Profiler | `HardwareProfiler.kt` |
| `32` | Visual Layout & Curve CAD Studio (mm ruler + live drag crosshairs) | `LayoutStudioScreen.kt` |
| `33` | Macro & Turbo Burst Engine | `C0nX0leViewModel.kt` |
| `34` | Local JSON Profile Vault & Zero-Perm SAF Share | `ProfileRepository.kt` |
| `35` | Live Esports Telemetry HUD & Phosphor Dual-Trace Oscilloscope | `SensorLabScreen.kt` |
| `36` | 5 Adaptive Console Skins & Physical Volume-Key L1/R1 Bumpers | `Theme.kt` + `MainActivity.kt` |

#### Domain F — Hardware Maximization, Accessibility & Experimental Sensor Lab (`#37 – #48`)
| # | Feature | Hardware / Opt-In Gate |
| :-: | :--- | :--- |
| `37` | Stereo Dual-LRA Directional Haptics (`CombinedVibration`) | Dual Vibrator Array (`API 31+`) |
| `38` | Wi-Fi Low-Latency Radio Lock (`WIFI_MODE_FULL_LOW_LATENCY`) | Android 10+ Wi-Fi Stack |
| `39` | Thermal Throttling Guard (`PowerManager.ThermalStatus`) | Android 10+ Thermal API |
| `40` | Proximity Hover-Trigger & Anti-Misfire Pocket Lock *(A11y)* | `TYPE_PROXIMITY` |
| `41` | Ambient Light Auto-Contrast & Dark-Room Dimmer | `TYPE_LIGHT` |
| `42` | Foldable Dual-Deck & Hinge Analog Throttle/Flap Axis | `TYPE_HINGE_ANGLE` (`API 30+`) |
| `43` | One-Handed Mode, Sticky ADS/Sprint Latches & WCAG Shapes *(A11y)* | Universal |
| `44` | QuadStick Breath-Switch / Blow-to-Boost Assist *(A11y · Exp)* | Opt-In `RECORD_AUDIO` (RAM-only) |
| `45` | On-Device Acoustic / Voice Macro Trigger *(A11y · Exp)* | Opt-In `RECORD_AUDIO` (RAM-only) |
| `46` | BaroTouch IP68 Sealed-Chassis Squeeze Trigger *(Exp)* | `TYPE_PRESSURE` |
| `47` | MagGetz Passive Magnetic Trigger & Ring *(Exp)* | `TYPE_MAGNETIC_FIELD` |
| `48` | On-Device Head-Tracking Freelook & Blink-Dwell Lab *(A11y · Exp)* | Opt-In Front `CAMERA` (RAM-only) |

</details>

---

## 18-Sensor Hardware Profiler

<details>
<summary><strong>Inspect All 18 Fingerprinted Smartphone Hardware Domains (Click to Expand)</strong></summary>

<br />

| # | Sensor / Hardware Domain | Android API | Feasibility Tier | Primary Gaming / Accessibility Role |
| :-: | :--- | :--- | :--- | :--- |
| 1 | 6-Axis Gyroscope | `TYPE_GYROSCOPE` | High · Core | Gyro Aim, Flick Stick micro-aim, stationary bias auto-zero |
| 2 | Accelerometer / Linear Accel | `TYPE_ACCELEROMETER` / `LINEAR_ACCEL` | High · Core | Tilt steering wheel, GripSense rear-tap `L4`/`R4`, shake macros |
| 3 | Game Rotation Vector | `TYPE_GAME_ROTATION_VECTOR` | High · Core | Magnetic-immune 6-DoF quaternion orientation |
| 4 | Multi-Touch Capacitive Digitizer | `PointerInput` (`touchMajor`) | High · Core | 10-finger floating sticks, FFitts expansion, force triggers |
| 5 | Haptic Actuator Array | `VibratorManager` / `Composition` | High · Core | Dual-stage triggers, boundary detents, stereo PC rumble |
| 6 | Side Hardware Keys | `KeyEvent` (Volume / Shoulder) | High · Core | Physical tactile `L1`/`R1` bumpers |
| 7 | Wi-Fi Low-Latency Stack | `WIFI_MODE_FULL_LOW_LATENCY` | High · Core | Sub-5 ms HMAC UDP + Cemuhook DSU |
| 8 | Bluetooth Classic HID | `BluetoothHidDevice` (`API 28+`) | High · Core | Driverless gamepad pairing (Windows/Linux/macOS/Steam Deck) |
| 9 | USB Tether / ADB Bridge | Local RNDIS / Loopback UDP | High · Core | Sub-2 ms wired tournament streaming + charging |
| 10 | Thermal & Power Telemetry | `PowerManager.ThermalStatus` | High · Core | Proactive shader/haptic step-down before CPU throttling |
| 11 | Foldable Hinge Angle | `TYPE_HINGE_ANGLE` (`API 30+`) | High · Foldable | Split dual-deck & analog hinge throttle/flap lever |
| 12 | Proximity Sensor | `TYPE_PROXIMITY` | High · A11y | Touchless hover pause/reload & pocket-lock guard |
| 13 | Ambient Light Sensor | `TYPE_LIGHT` | High · Ergonomics | Dark-room OLED dimmer & daylight glare boost |
| 14 | Magnetometer / Hall Sensor | `TYPE_MAGNETIC_FIELD` | Med-High · Exp | MagGetz passive clip-on magnet triggers & finger rings |
| 15 | Barometer (Air Pressure) | `TYPE_PRESSURE` | Medium · Exp | BaroTouch IP68 sealed-chassis squeeze trigger (`>0.28 hPa`) |
| 16 | Microphone Array *(Opt-In)* | `AudioRecord` (`RECORD_AUDIO`) | High · A11y Opt-In | Local RMS airflow Breath-Switch & acoustic macros (zero recording) |
| 17 | Front Camera *(Opt-In)* | Front `CAMERA` | Medium · A11y Opt-In | Local 3-DoF head-pose freelook lab (zero video stored) |
| 18 | Step / HR / Temp / UWB | *Intentionally Pruned* | Excluded · v1 | Audited & omitted to maximize battery & privacy |

</details>

---

## PC & Emulator Quickstart

<details>
<summary><strong>Connection Guides: Cemuhook DSU · Bluetooth Classic HID · USB Tether · Authenticated UDP (Click to Expand)</strong></summary>

<br />

### 1. Emulators & DS4Windows (Zero Companion App — Cemuhook DSU `:26760`)
1. Connect phone and PC to the same 5 GHz Wi-Fi network (or USB Tethering).
2. In C0nX0le → **`01 // DEVICE TELEMETRY`** (Command Hub), select **Cemuhook DSU** (`UDP :26760`) and press **CONNECT**.
3. Point **Cemu**, **Dolphin**, **Yuzu/Ryujinx**, or **DS4Windows** DSU client settings to your phone's LAN IP on port `26760` for instant 6-axis gyro + touchpad + analog sticks.

### 2. Driverless Bluetooth Classic HID (Windows / Linux / macOS / Steam Deck)
1. In Command Hub, select **BT HID** and grant `BLUETOOTH_CONNECT` (zero Location permission requested).
2. Pair your phone via standard OS Bluetooth settings — C0nX0le registers as a compliant 16-button, 8-way hat, 4-axis stick, 2-trigger HID Gamepad (`Report ID 1`).

### 3. Tournament Wired USB Bridge (Sub-2 ms + Charging)
1. Enable Android USB Tethering (RNDIS) or forward UDP over ADB loopback (`adb reverse udp:54820 udp:54820`).
2. Select **USB Bridge** in Command Hub and enter your 6-digit pairing PIN.

### 4. Zero-Dependency PC Receiver (`pc-bridge/c0nx0le_bridge.py`)
Run the included Python 3 bridge on Linux (`uinput`) or Windows (`ViGEmBus`) with zero pip installs required for Linux:
```bash
python3 pc-bridge/c0nx0le_bridge.py --pin 482910
```
Full wire-frame byte layouts and custom receiver references live in **[`docs/PROTOCOL.md`](docs/PROTOCOL.md)**.

</details>

---

## Zero-Bloat SBOM & Security

C0nX0le uses **exclusively official AndroidX, Jetpack Compose, and Kotlin libraries** — zero ad SDKs, zero analytics, zero third-party networking wrappers.

<details>
<summary><strong>View Complete Verified Software Bill of Materials (Click to Expand)</strong></summary>

<br />

| Artifact | Group | Version | Scope | Purpose |
| :--- | :--- | :---: | :---: | :--- |
| `core-ktx` | `androidx.core` | `1.18.0` | Runtime | Kotlin Android framework extensions |
| `activity-compose` | `androidx.activity` | `1.10.1` | Runtime | Edge-to-edge Compose host |
| `lifecycle-runtime-ktx` / `-compose` / `viewmodel-compose` | `androidx.lifecycle` | `2.8.7` | Runtime | Lifecycle-aware `StateFlow` MVVM |
| `compose-bom` (`ui`, `graphics`, `material3`, `icons-extended`) | `androidx.compose` | `2024.09.00` | Runtime | Material 3 & Canvas GPU UI |
| `navigation-compose` | `androidx.navigation` | `2.8.9` | Runtime | Type-safe screen navigation |
| `kotlinx-serialization-json` | `org.jetbrains.kotlinx` | `1.7.3` | Runtime | Local JSON profile vault |
| `junit` / `robolectric` / `androidx.test:core` | Test Only | `4.13.2` / `4.16.1` / `1.6.1` | `testImplementation` | Deterministic JVM & hardware-absence tests |

</details>

---

## Build & 7-Stage Pre-Push Verification

```bash
# 1. Run the deterministic 7-stage pre-push sanity gate (Supply Chain + Tests + Play Policy + R8 + Hygiene)
bash scripts/pre_push_sanity_check.sh

# 2. Run all JVM DSP, wire-protocol, and Robolectric hardware-absence tests directly
gradle :app:testDebugUnitTest --no-daemon

# 3. Assemble debug APK
gradle :app:assembleDebug --no-daemon
```

---

## Documentation Index

| Document | Description |
| :--- | :--- |
| **[`DEVPLAN.md`](DEVPLAN.md)** | Master Engineering Roadmap (Phases 0 → 6), academic research citations, risk matrix & Play release checklist |
| **[`STATE.md`](STATE.md)** | Living project statefile tracking build health, 48-feature & 46-point polish completion, and verified test suite |
| **[`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)** | Real-time `HandlerThread` concurrency, DSP math formulas, 5-tier LRA haptics & GPU rendering architecture |
| **[`docs/PROTOCOL.md`](docs/PROTOCOL.md)** | Implementer-ready byte layouts for 40B UDP+HMAC-SHA256, PC rumble, Cemuhook DSU v1001 & Bluetooth HID |
| **[`SECURITY.md`](SECURITY.md)** | Zero-telemetry pledge, LAN HMAC-SHA256 threat model & responsible disclosure policy |
| **[`CONTRIBUTING.md`](CONTRIBUTING.md)** | Code standards, landscape UX ergonomics, zero-bloat dependency policy & 7-stage PR gate |
| **[`CHANGELOG.md`](CHANGELOG.md)** | Semantic Versioning release history |

---

<div align="center">

<br />

**Engineered with precision by [TTox.Tech](https://www.ttox.tech)**  
Website: **[www.ttox.tech](https://www.ttox.tech)** &nbsp;•&nbsp; Contact & Security: **`contact@ttox.tech`**

<sub>Copyright © TTox.Tech. All rights reserved.</sub>

</div>
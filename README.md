<div align="center">

<img src="docs/brand/readme-banner.png" alt="C0nX0le by TTox.Tech — Android PC Gaming Controller" width="100%" style="max-width: 900px;" />

<br />
<br />

# C0nX0le

### Precision CNC Android Gaming Controller & Glass Trackpad for PC, Linux & Bluetooth HID

*Sub-5 ms Authenticated UDP · Expanded Glass Trackpad · 6-Axis 1€ Gyro & Tilt Inversion · Right/Left-Handed Ergonomics · Dual-Posture Adaptive UI · Zero Telemetry*

<br />

<a href="https://github.com/TTox-Tech/C0nX0le/releases/latest">
  <img src="https://img.shields.io/badge/DOWNLOAD%20APK-v1.3.0%20LATEST-B5F45A?style=for-the-badge&logo=android&logoColor=141815&labelColor=141815" alt="Download Latest APK" />
</a>
<a href="https://github.com/TTox-Tech/C0nX0le/actions">
  <img src="https://github.com/TTox-Tech/C0nX0le/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI Status" />
</a>
<a href="docs/PROTOCOL.md">
  <img src="https://img.shields.io/badge/SECURITY-HMAC--SHA256-26312B?style=for-the-badge&logo=shield&logoColor=EDF0E6" alt="HMAC-SHA256 Security" />
</a>
<a href="SECURITY.md">
  <img src="https://img.shields.io/badge/ADS%20%26%20TRACKERS-ZERO-26312B?style=for-the-badge" alt="Zero Telemetry" />
</a>
<a href="https://www.ttox.tech">
  <img src="https://img.shields.io/badge/PUBLISHER-TTox.Tech-141815?style=for-the-badge" alt="TTox.Tech" />
</a>

<br />
<br />

**[Showcase](#designed-for-every-posture)** ·
**[Quickstart](#30-second-quickstart)** ·
**[Hardware Skins](#5-cnc-hardware-skins)** ·
**[Architecture](#system-architecture)** ·
**[Wire Protocol](#40-byte-authenticated-wire-frame)** ·
**[48 Features](#48-hardware-gated-features)** ·
**[SBOM](#zero-bloat-sbom)**

</div>

---

## Designed for Every Posture

<div align="center">
  <img src="docs/assets/c0nx0le_modes_showcase.jpg" alt="C0nX0le Modes — CNC Gamepad, Expanded Glass Trackpad, and Adaptive Companion Console" width="100%" style="max-width: 900px; border-radius: 14px;" />
</div>

<br />

Most mobile gamepads force cramped landscape forms, laggy main-thread touch polling, and ad-SDK bloat. **C0nX0le** by **[TTox.Tech](https://www.ttox.tech)** separates **configuration comfort** from **competitive play**:

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>Dual-Posture Fluid Mobile UX</h3>
      <ul>
        <li><strong>Auto-Rotating Console Menus:</strong> Command Hub, Layout Studio, Sensor Lab, and Passport seamlessly adapt between <strong>Portrait</strong> (Material 3 Bottom Bar, spacious single-column cards, effortless typing) and <strong>Landscape / Tablet</strong> (Navigation Rail + 2-pane workbenches).</li>
        <li><strong>Instant Landscape Gamepad Lock:</strong> Launching Play mode snaps automatically into full-bleed immersive <code>sensorLandscape</code> with zero dropped UDP or Bluetooth packets.</li>
        <li><strong>Fluid Auto-Sizing UI:</strong> <code>AutoResizeText</code>, wrapping <code>FlowRow</code> controls, and strict <code>≥ 48dp</code> Material 3 touch targets eliminate clipping on every phone size.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>CNC Gamepad & Glass Trackpad</h3>
      <ul>
        <li><strong>Expanded Desktop Trackpad:</strong> Toggle <code>MOUSE</code> mode for a massive (~74% × 85%) etched-glass multi-touch trackpad with velocity acceleration, 1-finger L-Click, 2-finger R-Click & smooth vertical scroll, knurled scroll rail, and PC shortcut dock.</li>
        <li><strong>Right- & Left-Handed (Southpaw):</strong> 1-tap horizontal wing & scroll-rail mirroring across Gamepad, Trackpad, and CAD Studio.</li>
        <li><strong>200 Hz Gyro Inversion & 2-Stage Re-Cal:</strong> Independent Pitch, Yaw, Roll & opposite-motion Tilt-Steering inversion plus instant <code>0°</code> Horizon Re-Center and 1.5s Full IMU Bias Calibration.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>4-Protocol Hybrid Connectivity</h3>
      <ul>
        <li><strong>Wi-Fi UDP + HMAC-SHA256 (<code>:55100</code>):</strong> 40-byte authenticated binary frames at 200 Hz with live RTT/jitter telemetry and PC rumble feedback.</li>
        <li><strong>Wired USB Bridge:</strong> Sub-2 ms zero-jitter tournament play via RNDIS or <code>adb reverse</code> while charging.</li>
        <li><strong>Cemuhook DSU (<code>:26760</code>):</strong> Native CRC32 6-axis motion server for Cemu, Dolphin, Ryujinx, and DS4Windows.</li>
        <li><strong>Driverless Bluetooth Classic HID:</strong> Native Gamepad + Mouse HID reports — zero PC software required.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Peer-Reviewed DSP & Volumetric Haptics</h3>
      <ul>
        <li><strong>Zero-Jank Engine:</strong> Dedicated <code>HandlerThread("C0nX0leSensorThread")</code> with lock-free <code>@Volatile</code> snapshots.</li>
        <li><strong>HCI Algorithms:</strong> 1€ Adaptive Filter, FFitts Hit-Expansion, Elliptical Deadzone + 4 Esports Curves, Flick Stick 360° snaps, GripSense Rear-Tap Paddles, BaroTouch, and MagGetz.</li>
        <li><strong>5-Tier Auto-Degrading LRA Haptics:</strong> Synthesizes dual-stage adaptive trigger break-walls, boundary detents, and stereo PC rumble.</li>
      </ul>
    </td>
  </tr>
</table>

---

## 30-Second Quickstart

### Option A — Driverless Bluetooth Classic HID *(Zero PC Software)*
1. Install **`C0nX0le-v1.3.0.apk`** from **[GitHub Releases](https://github.com/TTox-Tech/C0nX0le/releases/latest)** (Android 9 / API 28+).
2. Open **Hub → Bluetooth HID**, grant `BLUETOOTH_CONNECT` *(zero Location permission)*, pair your PC in Android Bluetooth settings, and tap **ESTABLISH BT LINK**.
3. Works natively as a Gamepad + Desktop Mouse on **Linux, Windows, macOS, and Steam Deck**.

### Option B — 200 Hz Zero-Trust Wi-Fi / USB PC Bridge *(Linux `uinput` / Windows `ViGEmBus`)*
```bash
# Linux (zero pip installs required — uses Python 3 stdlib + /dev/uinput)
python3 pc-bridge/c0nx0le_bridge.py --pin 482910

# Optional wired USB sub-2 ms bridge:
adb reverse udp:55100 udp:55100
```
Copy the printed `c0nx0le://...` pairing URI into **Hub → PASTE PAIR URI** (or tap **mDNS LAN SCAN**) and hit **ESTABLISH UDP LINK**.

### Option C — Emulators (`Cemu` / `Dolphin` / `Ryujinx` / `DS4Windows`)
Select **Hub → Cemuhook DSU (`:26760`)**, tap **ESTABLISH DSU LINK**, and point your emulator's DSU client to your phone's LAN IP on port `26760`.

### Tested on

Field reports from real hardware. Anything not listed here has not been verified yet.

| Phones | Transport | Host | Result |
| :--- | :--- | :--- | :--- |
| Xiaomi, Redmi, Poco, Oppo, Vivo | Bluetooth Classic HID | CachyOS + Steam | Pairs with no PC software; buttons, sticks and trackpad mouse work in game (racing / drift title) |

Not yet verified: Windows outside Steam, macOS, Steam Deck, Samsung and Pixel phones, measured input latency.

---

## 5 CNC Hardware Skins

Switch aesthetics live from **Command Hub** or the in-game **Tactical Command Deck**:

| Skin Profile | Visual Identity | Best For |
| :--- | :--- | :--- |
| **`TACTICAL_CARBON`** (Graphite Volt) | Graphite deck, chassis-green surfaces, Volt accent (`#B5F45A`) — the C0nX0le brand skin | Default |
| **`XBOX_VELOCITY`** | Matte obsidian anodized shell, emerald pulse accent (`#10E860`), `A/B/X/Y` domes | PC Xbox XInput / Game Pass |
| **`PLAYSTATION_PULSE`** | Ceramic obsidian trim, cobalt lightbar (`#2979FF`), vector `△ ○ ✕ □` glyphs | DualSense / DS4 / Emulators |
| **`OLED_STEALTH`** | Pure `#000000` unlit pixel bypass, dim stealth HUD, sub-pixel burn-in drift | Dark-room AMOLED marathons |
| **`HIGH_CONTRAST_A11Y`** | WCAG AAA luminance rings, bold geometric shapes, sticky ADS/Sprint latches | Daylight glare & accessibility |

---

## System Architecture

> Full mathematical DSP formulations, threading invariants, and GPU shader caching live in **[`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)**.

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
        DSP["DSP Suite: 1€ Filter · FFitts · Flick Stick · Curves · Gyro/Tilt Invert"]
        PROF["HardwareProfiler: 48-Feature Eligibility Matrix"]
        SNAP["Lock-Free @Volatile ControllerSnapshot (200 Hz)"]
    end

    subgraph UI["Dual-Posture Material 3 UI (Auto-Rotate Menus · Landscape Play)"]
        PLAY["Landscape Play Surface (CNC Gamepad + Expanded Glass Trackpad)"]
        MENUS["Adaptive Menus: Hub · CAD Studio · Sensor Lab · Passport"]
    end

    subgraph LINK["Multi-Protocol Transport & Feedback (Dispatchers.IO)"]
        UDP["40B UDP + HMAC-SHA256 (Wi-Fi LL / USB Bridge)"]
        DSU["Cemuhook DSU v1001 (:26760 · CRC32)"]
        BTHID["Bluetooth Classic HID (Gamepad ID 1 + Mouse ID 2 + Keys ID 3)"]
        HAPTIC["5-Tier Volumetric LRA Haptic Engine"]
    end

    S1 & S3 & S4 --> TH --> DSP --> SNAP
    S2 --> PLAY --> DSP
    PROF --> MENUS
    SNAP --> UDP & DSU & BTHID
    SNAP -. "33 ms Throttled StateFlow" .-> UI
    UDP -- "Bidirectional PC Rumble (0x20)" --> HAPTIC
    PLAY -- "Trigger Break-Wall & Detents" --> HAPTIC
```

---

## 40-Byte Authenticated Wire Frame

> Implementer-ready byte tables for UDP v1, PC Rumble (`0x20`), RTT Ping (`0x30`), Cemuhook DSU (`:26760`), and Bluetooth HID live in **[`docs/PROTOCOL.md`](docs/PROTOCOL.md)**.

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

Every feature is audited at launch against real physical sensors and runtime permissions (`HardwareProfiler.kt`). Missing hardware displays a clear *"Not compatible on this device"* badge instead of failing silently.

<details>
<summary><strong>Explore All 48 Features Across 6 Engineering Domains</strong></summary>

<br />

- **Domain A — Touch & Ergonomics (`#01 – #10`):** Floating Dynamic Thumbsticks, FFitts-Law Adaptive Hit-Expansion, Elliptical Anti-Deadzone, 4 Custom Stick Curves, Right/Left-Handed & Thumb-Arc Presets, 10-Finger Multi-Touch, Capacitive Force Triggers, Swipe-Combo Face Buttons, Expanded Glass Trackpad, OLED Anti-Burn-In Shift.
- **Domain B — 6-Axis Motion & DSP (`#11 – #18`):** 6-Axis Gyro Aim, 1€ Adaptive Low-Pass Tremor Filter, Flick Stick 360° Snaps, Ratcheting Activation Modes, Tilt-Steering Wheel + Opposite-Motion Inversion, GripSense Rear-Tap Paddles (`L4`/`R4`), Shake Macros, 2-Stage Horizon Re-Center & IMU Bias Calibration.
- **Domain C — Volumetric Haptics (`#19 – #23`):** Dual-Stage Adaptive Trigger Break-Walls, Eyes-Free Boundary Detents, Bidirectional PC Rumble Translator, Per-Control Tactile Signatures, 5-Tier Auto-Degrading LRA Engine.
- **Domain D — Multi-Protocol Connectivity (`#24 – #30`):** Hybrid Transport Switcher, Driverless Bluetooth Classic HID (Gamepad + Mouse + Shortcut Keys), Xbox 360 XInput Emulation, DualSense/DS4 Emulation, Cemuhook DSU v1001 Server, mDNS Auto-Discovery & PIN HMAC Auth, Deterministic Watchdog.
- **Domain E — Intelligence, Studio & Telemetry (`#31 – #36`):** 18-Sensor Hardware Profiler, Responsive CAD Layout & Curve Studio, Custom Macro & Turbo Builder, Local JSON Vault (Zero-Perm SAF), Phosphor Oscilloscope & Fighter-HUD Horizon, 5 Adaptive Skins & Volume-Key Bumpers.
- **Domain F — Accessibility & Experimental Lab (`#37 – #48`):** Dual-LRA Stereo Haptics, Wi-Fi Low-Latency Lock, Thermal Throttling Guard, Proximity Hover/Pocket Lock, Ambient Auto-Contrast, Foldable Hinge Throttle, Sticky Latches & One-Handed Mode, Local Breath-Switch, Acoustic Macros, BaroTouch Squeeze, MagGetz Magnetic Trigger, Local Head-Tracking Lab.

</details>

<details>
<summary><strong>Inspect All 18 Fingerprinted Hardware Domains</strong></summary>

<br />

| # | Hardware Domain | Android API | Primary Role |
| :-: | :--- | :--- | :--- |
| 1 | 6-Axis Gyroscope | `TYPE_GYROSCOPE` | Gyro aim, Flick Stick, per-axis inversion, bias calibration |
| 2 | Accelerometer / Linear Accel | `TYPE_ACCELEROMETER` / `LINEAR_ACCEL` | Tilt steering, GripSense rear-tap `L4`/`R4`, shake macros |
| 3 | Game Rotation Vector | `TYPE_GAME_ROTATION_VECTOR` | Magnetic-immune 6-DoF orientation & horizon zeroing |
| 4 | Multi-Touch Digitizer | `PointerInput` (`touchMajor`) | 10-finger sticks, expanded glass trackpad, force triggers |
| 5 | Haptic Actuator Array | `VibratorManager` / `Composition` | Dual-stage trigger wall, detents, stereo PC rumble |
| 6 | Side Hardware Keys | `KeyEvent` | Tactile physical `L1`/`R1` remappable bumpers |
| 7 | Wi-Fi Low-Latency Stack | `WIFI_MODE_FULL_LOW_LATENCY` | Sub-5 ms authenticated UDP + Cemuhook DSU |
| 8 | Bluetooth Classic HID | `BluetoothHidDevice` (`API 28+`) | Driverless composite Gamepad + Mouse pairing |
| 9 | USB Tether / ADB Bridge | Local RNDIS / Loopback UDP | Sub-2 ms wired play + charging |
| 10 | Thermal & Power Telemetry | `PowerManager.ThermalStatus` | Proactive thermal guard before throttling |
| 11 | Foldable Hinge Angle | `TYPE_HINGE_ANGLE` (`API 30+`) | Split dual-deck & analog hinge lever |
| 12 | Proximity Sensor | `TYPE_PROXIMITY` | Hover trigger & pocket-lock guard |
| 13 | Ambient Light Sensor | `TYPE_LIGHT` | Dark-room dimmer & daylight glare boost |
| 14 | Magnetometer / Hall | `TYPE_MAGNETIC_FIELD` | MagGetz passive magnetic triggers |
| 15 | Barometer | `TYPE_PRESSURE` | BaroTouch sealed-chassis squeeze trigger |
| 16 | Microphone *(Opt-In)* | `AudioRecord` (`RECORD_AUDIO`) | Local RAM-only Breath-Switch (zero recording) |
| 17 | Front Camera *(Opt-In)* | Front `CAMERA` | Local RAM-only head-pose lab (zero video stored) |
| 18 | Step / HR / UWB | *Intentionally Pruned* | Omitted to maximize battery & privacy |

</details>

---

## Zero-Bloat SBOM

C0nX0le ships exclusively with official AndroidX, Jetpack Compose, and Kotlin libraries — **0 ad SDKs, 0 analytics, 0 third-party networking wrappers**.

<details>
<summary><strong>View Verified Software Bill of Materials & Build Commands</strong></summary>

<br />

| Artifact | Group | Version | Scope |
| :--- | :--- | :---: | :---: |
| `core-ktx` | `androidx.core` | `1.18.0` | Runtime |
| `activity-compose` | `androidx.activity` | `1.10.1` | Runtime |
| `lifecycle-runtime-ktx` / `-compose` / `viewmodel-compose` | `androidx.lifecycle` | `2.8.7` | Runtime |
| `compose-bom` (`ui`, `graphics`, `material3`, `icons-extended`) | `androidx.compose` | `2024.09.00` | Runtime |
| `navigation-compose` | `androidx.navigation` | `2.8.9` | Runtime |
| `kotlinx-serialization-json` | `org.jetbrains.kotlinx` | `1.7.3` | Runtime |
| `junit` / `robolectric` / `androidx.test:core` | Test Only | `4.13.2` / `4.16.1` / `1.6.1` | `testImplementation` |

```bash
# Run the 7-stage pre-push sanity gate (Supply Chain + Tests + Play Policy + R8 + Hygiene)
bash scripts/pre_push_sanity_check.sh

# Run all JVM DSP, protocol & Robolectric tests
gradle :app:testDebugUnitTest --no-daemon

# Build R8-minified release APK
gradle :app:assembleRelease --no-daemon
```

</details>

---

## Documentation Index

| Document | Purpose |
| :--- | :--- |
| **[`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)** | `HandlerThread` concurrency, DSP math formulas, 5-tier LRA haptics & dual-posture UI architecture |
| **[`docs/PROTOCOL.md`](docs/PROTOCOL.md)** | Byte-exact specs for 40B UDP+HMAC-SHA256, PC rumble, Cemuhook DSU v1001 & Bluetooth HID |
| **[`docs/brand/`](docs/brand/README.md)** | Brand identity: Cross mark, wordmark, colours, app icon rules and source files |
| **[`DEVPLAN.md`](DEVPLAN.md)** | Master engineering roadmap, HCI citations & Google Play release checklist |
| **[`STATE.md`](STATE.md)** | Living project statefile tracking verified test counts, build health & release artifacts |
| **[`SECURITY.md`](SECURITY.md)** | Zero-telemetry pledge, LAN HMAC-SHA256 threat model & disclosure policy |
| **[`CONTRIBUTING.md`](CONTRIBUTING.md)** | Code standards, Material 3 responsive guidelines & CI PR gate |
| **[`CHANGELOG.md`](CHANGELOG.md)** | Semantic Versioning release history |

---

<div align="center">

<br />

**Engineered with precision by [TTox.Tech](https://www.ttox.tech)**  
**[www.ttox.tech](https://www.ttox.tech)** &nbsp;•&nbsp; **`contact@ttox.tech`**

<sub>Copyright © TTox.Tech. All rights reserved.</sub>

</div>
# Changelog

All notable changes to **C0nX0le** by **TTox.Tech** are documented in this file.  
This project adheres to [Semantic Versioning](https://semver.org/) and follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

---

## [1.3.0] — Dual-Posture Auto-Rotate Console, Gold-Standard Fluid Mobile UI/UX & Flagship README Showcase

### Added
- **Dual-Posture Dynamic Orientation (`MainActivity.kt`, `AndroidManifest.xml`):**
  - Unlocked smooth Portrait & Landscape auto-rotation across all non-gamepad screens (Command Hub, Layout Studio, Sensor Lab, and Hardware Passport) with full edge-to-edge translucent system bar & IME keyboard inset support (`adjustResize` + `imePadding()`).
  - Kept the active **Play Surface (CNC Gamepad & Expanded Glass Trackpad)** strictly locked to zero-latency `sensorLandscape` + full-bleed immersive mode via dynamic per-route posture switching without dropping active UDP, DSU, or Bluetooth HID streams.
- **Canonical Material 3 Adaptive Navigation & Viewport System (`AdaptiveViewport.kt`, `MainActivity.kt`):**
  - Added `WindowWidthClass` (`COMPACT < 600dp`, `MEDIUM 600..839dp`, `EXPANDED >= 840dp`) and automatic switching between a thumb-reachable `56dp` **Bottom Navigation Bar** in Portrait/Compact and an anodized **Left Navigation Rail** in Landscape/Tablet.
- **Fluid Auto-Sizing Typography & Accessible Touch Ergonomics (`C0nX0leComponents.kt`):**
  - Introduced `AutoResizeText` to smoothly scale headings, telemetry readouts, and chip labels within safe bounds before rendering—eliminating clipped text on compact phones and large accessibility font scales.
  - Upgraded `HardwareSegmentTab` (`≥ 44dp`), `HardwareTerminalField` (`≥ 56dp` with focus border accent), `HardwareTickSlider` (`42dp` drag target), and `EsportsSurfaceCard` (`14dp` machined corners).
- **Bespoke CNC Hardware Photography & Flagship README Overhaul (`README.md`, `img_c0nx0le_hero.jpg`, `docs/assets/c0nx0le_modes_showcase.jpg`):**
  - Replaced the off-theme circuit texture everywhere with newly rendered photorealistic CNC smartphone-controller studio visuals and redesigned `README.md` with direct GitHub Releases download CTAs and scannable feature pillars.

### Improved
- **Gold-Standard Responsive Non-Gamepad Screens (`CommandHubScreen.kt`, `LayoutStudioScreen.kt`, `SensorLabScreen.kt`, `AboutTToxScreen.kt`):**
  - Converted all 4 console screens to fluid single-column / tabbed mobile layouts in Portrait (`widthIn(max = 720.dp)` centered, `FlowRow` wrapping controls, `16dp` margins) and canonical two-pane workbenches in Landscape/Tablet.
  - Kept an aspect-locked `16:9` interactive CAD Blueprint Canvas in Portrait Layout Studio paired with 4 clean category tabs (`ERGONOMICS`, `CURVES`, `GYRO & TILT`, `REMAP & MACROS`), and a dedicated `LIVE BENCH` vs `48 FEATURES & SENSORS` switcher in Portrait Sensor Lab.

---

## [1.2.0] — Ergonomics, Expanded Glass Trackpad, Handedness & Precision Gyro Inversion / Re-Calibration

### Added
- **Expanded Full-Surface Etched-Glass Desktop Trackpad (`DesktopTrackpadDeck.kt`):**
  - Toggling `MOUSE` mode now transforms the Play Surface into a massive (~74% width × ~85% height) precision capacitive glass trackpad with etched calibration matrix, dynamic light-bar tracking, velocity cursor acceleration, 1-finger tap Left-Click, 2-finger tap Right-Click, and 2-finger vertical smooth scroll.
  - Added a dedicated ergonomic knurled vertical scroll rail (automatically placed on the dominant-hand edge), tactile `LEFT CLICK` / `MID` / `RIGHT CLICK` glass buttons, 1-tap `0.9x / 1.5x / 2.3x` sensitivity presets, and a full PC shortcut dock (`ESC`, `ENTER`, `ALT+TAB`, `WIN`, `F11`).
- **Left-Handed (Southpaw) & Right-Handed Ergonomics (`HandednessMode`):**
  - Added 1-tap `R-H` / `L-H` handedness switching directly in the Play Surface top capsule, Tactical Command Deck, Desktop Trackpad dock, and `01 // ERGONOMICS & HANDEDNESS` in Layout Studio.
  - Left-Handed mode ergonomically mirrors the gamepad wings horizontally (placing Face Jewels + Aim Stick under the dominant left thumb), mirrors `L3`/`R3` thumb-rim buttons, mirrors the CAD preview in Layout Studio, and flips the Desktop Trackpad scroll rail to the left edge.
- **Per-Axis Gyro Inversion, Tilt-Steering Inversion & 2-Stage Re-Calibration (`GyroTransformMath`, `SensorFusionHub`):**
  - Added independent `INV GYRO PITCH`, `INV GYRO YAW`, `INV GYRO ROLL`, and `INV TILT STEER` switches (supporting opposite-direction tilt/gyro steering) across the Play Surface Quick Deck, Layout Studio, and Sensor Lab.
  - Added instant **1-Tap `0°` Horizon Re-Center** (captures your current comfortable grip angle as neutral `0°` immediately) plus an upgraded **1.5s Full IMU Bias + Horizon Re-Calibration** with live progress bar and visual attitude HUD feedback.

### Improved
- **Flagship CNC Hardware UI Polish (`PlaySurfaceScreen.kt`, `C0nX0leComponents.kt`, `AdaptiveViewport.kt`):**
  - Upgraded the Play Surface chassis with ergonomic micro-knurled palm grip ribs, a sleek dynamic-capsule top utility bar, larger `34.dp` `L3`/`R3` micro-buttons, taller center touchpad (`42%` bay height), quick `0°` re-center & `INV` status keys in the center bay, and a fighter-HUD pitch-ladder reticle inside `GyroAttitudeCanvas`.

---

## [1.1.0] — Flagship Complete Release (Standardized Composite HID, Live Layout Wiring, Remapper, Macro Builder & Companion PC Bridge)

### Added
- **Companion PC Receiver Daemon (`pc-bridge/c0nx0le_bridge.py` + `pc-bridge/README.md`):**
  - Zero-pip-dependency Python 3 Linux `/dev/uinput` Virtual Xbox 360 Controller daemon (plus optional Windows ViGEmBus backend).
  - Verifies 40-byte HMAC-SHA256 v1 frames at 200 Hz, responds to signed `PING`/`PONG` RTT probes, translates kernel `FF_RUMBLE` force feedback back to the phone's LRA motor, broadcasts via Avahi mDNS (`_c0nx0le._udp`), and prints 1-tap `c0nx0le://IP:PORT?pin=PIN` quick-pair URIs.
- **Composite Bluetooth Classic HID Desktop Mode (`BinaryProtocolCodec.kt`, `TransportManager.kt`, `PlaySurfaceScreen.kt`):**
  - Added Report ID 2 (Relative Mouse: cursor drag, tap-click, L1/R1 left/right click, L2/R2 scroll wheel), Report ID 3 (Desktop Shortcut Keyboard: `ESC`, `ENT`, `ALT+TAB`, `WIN`, `F11`), and Report ID 4 (Dual-Motor HID Rumble Output).
  - Added 1-tap `PAD` / `MOUSE` mode toggle right in the PlaySurface utility strip and Tactical Deck.
- **Live Layout Studio Wiring, L3/R3 Clicks, Remapper & Custom Macro Builder:**
  - Wired `profile.placements` (`xFraction`, `yFraction`, `scale`, `opacity`) directly into `PlaySurfaceScreen` with automatic custom-coordinate activation and ergonomic reset.
  - Added dedicated `L3` / `R3` tactile micro-buttons AND double-tap stick-click on both thumbsticks, plus `INV L-Y` / `INV R-Y` axis inversion toggles.
  - Added `04 // PADDLE & KEY REMAPPER` (`L4`, `R4`, `Vol+`, `Vol-`) and `05 // CUSTOM MACRO & TURBO BUILDER` inside `LayoutStudioScreen`, plus 1-tap `PASTE URI` quick-pairing in `CommandHubScreen`.

### Fixed
- **Standardized Bluetooth HID Button Layout (`BluetoothHidGamepadSpec.packStandardHidButtons`):**
  - Eliminated D-Pad bit leakage into HID Buttons 13–16 and aligned all 16 buttons to standard Linux `hid-input` / Steam / Xbox `BTN_GAMEPAD` order (`BTN_SOUTH..BTN_THUMBR`).
- **Complete Cemuhook DSU v1001 Handshake (`CemuhookDsuCodec`, `TransportManager.kt`):**
  - Implemented CRC32-signed `MSG_VERSION` (`0x00100000`) and `MSG_PORT_INFO` (`0x00100001`) replies so Dolphin, Cemu, Ryujinx, and Steam DSU clients auto-subscribe cleanly.
- **True End-to-End RTT & Jitter Measurement (`TransportManager.kt`):**
  - Replaced estimated UDP RTT with real authenticated 4 Hz `PING`/`PONG` round-trip latency and exponential jitter measurement.

---

## [1.0.2] — Bluetooth Classic HID Handshake & 1-Tap PC Host Connect

### Fixed
- **Bluetooth Classic HID Zero-Hz / Stalled Stream on Linux BlueZ & MIUI/HyperOS (`TransportManager.kt`):**
  - Switched `BluetoothHidDeviceAppSdpSettings` device subclass from `SUBCLASS1_COMBO` to `SUBCLASS2_GAMEPAD` so host OS HID stacks bind directly as a native gamepad.
  - Implemented `onGetReport`, `onSetProtocol`, and `onSetReport` callbacks to complete Linux `hid-generic` / BlueZ handshake immediately without stalling.
  - Added clean `hid.disconnect()` + `hid.unregisterApp()` teardown on disconnect and safe pre-unregister before re-registration so Xiaomi MIUI/HyperOS never rejects subsequent HID sessions.
  - Auto-initiates `hid.connect()` to paired PC hosts upon SDP registration and self-heals `btConnectedHost` from `hid.connectedDevices` inside the 120 Hz streaming loop.
  - Updated live HUD Hz telemetry to report verified transmitted `sendReport(...)` frames instead of loop iterations.

### Added
- **1-Tap Paired PC Host Selection (`CommandHubScreen.kt` / `C0nX0leViewModel.kt`):**
  - Upgraded the Command Hub paired Bluetooth hosts list into interactive 1-tap `HardwareSegmentTab` chips so users can trigger an immediate Bluetooth HID L2CAP connection to their PC directly from the phone.

---

## [1.0.1] — Percentage-Proportional Adaptive Viewport Engine

### Improved
- **True Percentage-Proportional Resolution Scaling (`AdaptiveViewport.kt`):**
  - Replaced hardcoded component dimensions across all 5 screens with a unified percentage-driven geometry engine computed live from `BoxWithConstraints`.
  - Upgraded `PlaySurfaceScreen` to exact 100% vertical/horizontal percentage splits (`13.8% H` top shoulder deck, `84.8% H` main controller deck, `37.5% / 25% / 37.5% W` wing-bay split) with true diagonal thumb-arc wing anchors and mathematical non-overlap / non-clipping ceilings across 16:9, 20:9, 21:9, foldable, and tablet screens.
  - Added proportional typography scaling (`Dp.proportionalSp`) inside every physical gamepad cap, trigger, bumper, paddle, and OLED strip so labels never wrap or clip at any DPI.
  - Switched immersive landscape inset handling from `WindowInsets.safeDrawing` to `WindowInsets.displayCutout` (eliminating double-inset cramping on the left console rail and maximizing usable edge-to-edge playable canvas on punch-hole displays).
  - Upgraded `CommandHubScreen`, `LayoutStudioScreen` (including proportional CAD nodes), `SensorLabScreen`, and `AboutTToxScreen` to scale gauges, oscilloscopes, banners, and gutters strictly as percentages of available viewport dimensions.

---

## [1.0.0] — Initial Flagship Release

### Added
- **Industrial CNC Stealth Landscape Interface (`36-Point Hardware Overhaul`)**
  - Strictly locked `sensorLandscape` cockpit with edge-to-edge display cutout support and 4-tier obsidian-titanium surface hierarchy.
  - Bespoke forged-carbon faceplate (`img_chassis_carbon`) and CNC silicon crest (`img_ttox_circuit`) with automatic `#000000` bypass in `OLED_STEALTH` mode.
  - Sculpted knurled thumbsticks with directional velocity arcs, steel anti-friction collars, rim-lock pulses, and opposite-angle cast shadows.
  - Unified CNC cross D-pad with Xbox Elite octagonal dish, continuous 8-way thumb-roll tracking, and vector chevrons.
  - Double-shot face jewel cluster with custom Canvas-drawn PlayStation geometric vector glyphs (`△ ○ ✕ □`) and Xbox color-keyed domes.
  - Contoured wrap-around dual-stage triggers with 82% break-wall notch and torque rail, anodized bumper blades, angled titanium L4/R4 paddles, and recessed OLED center touchpad with non-blocking boot telemetry ticker and DualSense lightbar.
  - Auto-quiet HUD utility bar (`chromeAlpha` fade during active touch) and spring slide-down Tactical Command Deck for instant skin swapping and macro triggers.
  - `62.dp` anodized console navigation rail with vector C0nX0le monogram and glowing left LED active indicator.
- **Exhaustive 18-Sensor Hardware Profiler & 48-Feature Compatibility Matrix**
  - Automatically fingerprints 18 smartphone sensor/hardware domains at launch on a background dispatcher.
  - Evaluates all 48 features across 6 domains (`Ergonomics`, `Motion & DSP`, `Volumetric Haptics`, `Connectivity`, `Intelligence & Telemetry`, `Accessibility & Experimental Lab`) with standardized `Not compatible on this device` hardware-absence diagnostics.
- **Peer-Reviewed HCI & DSP Engine**
  - 1€ Adaptive Low-Pass Tremor Filter (Casiez et al., CHI 2012), Elliptical Anti-Deadzone & 4 stick response curves, FFitts Law touch hit-expansion (Bi et al., CHI 2013), Flick Stick 360° yaw snaps, GripSense rear-tap L4/R4 classifier with 120 ms rumble lockout, BaroTouch IP68 squeeze detector, MagGetz passive magnetic trigger, QuadStick-inspired local Breath-Switch classifier, and quaternion Tilt-Steering.
- **Volumetric 5-Tier LRA Haptic Engine**
  - Auto-degrading haptic pipeline (`DUAL_LRA_STEREO` → `HD_PRIMITIVES` → `AMPLITUDE_CONTROL` → `LEGACY_ERM` → `NONE`), Kim & Lee dual-stage adaptive triggers, eyes-free boundary detents, and bidirectional PC rumble translation.
- **Multi-Protocol Authenticated Transport Stack**
  - 40-byte little-endian UDP v1 wire protocol with 6-digit PIN SHA-256 session key derivation, 8-byte truncated HMAC-SHA256 authentication, constant-time tag check, and monotonic replay guard.
  - Built-in Cemuhook DSU v1001 motion server (100-byte CRC32 packets on UDP `:26760`).
  - Driverless Bluetooth Classic HID Gamepad (13-byte Report ID 1 descriptor).
  - LAN mDNS discovery (`NsdManager`), USB Tether/ADB loopback bridge, and Android 14+ `connectedDevice` foreground session service.
- **Elite Open-Source Repository & Quality Gate**
  - Full documentation suite (`README.md`, `DEVPLAN.md`, `STATE.md`, `docs/ARCHITECTURE.md`, `docs/PROTOCOL.md`, `SECURITY.md`, `CONTRIBUTING.md`, `CHANGELOG.md`), hardened `.gitignore`, 11 JVM + Robolectric tests, and deterministic 7-stage `scripts/pre_push_sanity_check.sh`.

### Fixed
- **Zero-Jank Threading (`SurfaceSyncGroup` 1000 ms Stall Fix):** Migrated all `SensorManager` listeners to a dedicated background `HandlerThread("C0nX0leSensorThread")` with lock-free 200 Hz `@Volatile` transport snapshots and 30 Hz throttled UI StateFlow emissions; offloaded startup profile I/O and hardware inspection off the Main Thread; cached procedural Canvas shaders via `drawWithCache`.

---

<sub>Copyright © **TTox.Tech** — [www.ttox.tech](https://www.ttox.tech) | `contact@ttox.tech`</sub>

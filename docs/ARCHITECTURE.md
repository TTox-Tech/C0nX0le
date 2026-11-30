# C0nX0le — Systems & DSP Architecture (`docs/ARCHITECTURE.md`)

**Publisher:** [TTox.Tech](https://www.ttox.tech) &nbsp;•&nbsp; **Contact:** `contact@ttox.tech` &nbsp;•&nbsp; **Namespace:** `tech.ttox.c0nx0le`

This document details the real-time threading model, peer-reviewed DSP mathematics, volumetric LRA haptics pipeline, and zero-allocation Jetpack Compose GPU architecture powering **C0nX0le**.

---

## 1. End-to-End Real-Time Pipeline

C0nX0le is engineered to avoid Android Main Thread contention during competitive 200 Hz IMU polling and 10-finger multi-touch capture.

```mermaid
flowchart LR
    subgraph SENSORS["Hardware Sensors (Background HandlerThread: C0nX0leSensorThread)"]
        IMU["Gyroscope / Accel / GameRot (200 Hz)"]
        ENV["Barometer / Magnetometer / Prox / Light / Hinge"]
        MIC["Opt-In AudioRecord PCM (RAM-only)"]
    end

    subgraph DSP["Signal Processing & Classifiers (Lock-Free)"]
        EURO["1€ Adaptive Low-Pass Filter"]
        FLICK["Flick Stick Polar Yaw Engine"]
        GRIP["GripSense / BaroTouch / MagGetz / Breath"]
    end

    subgraph TOUCH["Compose PointerInput (Main Thread · 60-240 Hz)"]
        MT["10-Finger Pointer-ID Isolated Zones"]
        FFITTS["FFitts Hit-Expansion + StickCurveMath"]
    end

    subgraph BRIDGE["Lock-Free Atomic State Bridge"]
        SNAP["@Volatile latestReadings (200 Hz)"]
        UI_FLOW["Throttled UI StateFlow (~30 Hz / 33 ms)"]
    end

    subgraph OUT["Transport & Feedback (Dispatchers.IO)"]
        UDP["40B UDP + HMAC-SHA256"]
        DSU["Cemuhook DSU v1001 (:26760)"]
        BT["Bluetooth Classic HID (13B)"]
        LRA["VolumetricHapticEngine (5-Tier LRA)"]
    end

    IMU --> EURO --> SNAP
    ENV --> GRIP --> SNAP
    MIC --> GRIP
    MT --> FFITTS --> FLICK --> SNAP
    SNAP --> UDP & DSU & BT
    SNAP -. "33 ms throttle" .-> UI_FLOW
    UDP -- "PC Rumble 0x20" --> LRA
    MT -- "Detents & Trigger Wall" --> LRA
```

---

## 2. Threading & Zero-Jank Invariants

### Why High-Rate Sensors Never Touch the Main Thread
On Android, registering 6–8 sensors with `SensorManager` on the default Main Looper produces 600–800 callbacks/second on the UI thread, causing `SurfaceSyncGroup: Failed to receive transaction ready in 1000ms` frame stalls during immersive landscape transitions.

C0nX0le enforces strict thread isolation:
1. **`C0nX0leSensorThread` (`HandlerThread`):** All `SensorManager.registerListener(...)` calls pass a dedicated background `Handler`. Every sensor callback runs off the Main Thread, executes the 1€ filter and inertial classifiers in-place, and publishes an immutable `LiveSensorReadings` reference into a `@Volatile` field.
2. **200 Hz Transport vs. 30 Hz UI Decoupling:**
   - `TransportManager` polls the `@Volatile` `latestReadings` directly at up to 200 Hz with zero lock contention and zero Compose recomposition overhead.
   - `SensorFusionHub` rate-limits `MutableStateFlow<LiveSensorReadings>` emissions to `>= 33 ms` (~30 Hz), keeping live oscilloscopes and gyro medallions silky smooth while protecting UI frame budgets.
3. **Async Startup Bootstrapping (`C0nX0leViewModel`):**
   - `ProfileRepository.loadProfiles()` runs on `Dispatchers.IO`.
   - `HardwareProfiler.inspectDevice()` + `buildFeatureMatrix()` runs on `Dispatchers.Default`.
   - `SensorFusionHub.start()` executes asynchronously after startup bindings complete.
4. **Leaf-Scoped Compose Collection:** On `PlaySurfaceScreen`, `sensorReadings` is collected strictly inside isolated leaf composables (`LiveGyroCoreMedallion` and `ProximityLockOverlay`) so 30 Hz telemetry updates **never** recompose thumbsticks, D-pad, triggers, or face jewels.

---

## 3. Peer-Reviewed DSP & Classifier Mathematics (`DspAlgorithms.kt`)

### 3.1 1€ Adaptive Low-Pass Filter (Casiez, Roussel & Vogel — ACM CHI 2012)
Suppresses 8–12 Hz physiological hand tremor while stationary, yet automatically raises cutoff frequency during rapid aiming flicks to eliminate phase lag:

$$\hat{\dot{x}}_i = \text{lerp}\left(\hat{\dot{x}}_{i-1},\; \frac{x_i - \hat{x}_{i-1}}{\Delta t},\; \alpha(f_{c_d}, \Delta t)\right)$$

$$f_c = f_{c_{\min}} + \beta \cdot |\hat{\dot{x}}_i|, \qquad \alpha(f_c, \Delta t) = \frac{1}{1 + \frac{1}{2\pi f_c \Delta t}}$$

- **Default tuning:** `minCutoff = 1.2f Hz`, `beta = 0.04f`, `dCutoff = 1.0f Hz`, `dt` clamped to `[1e-4, 0.25]` seconds.

### 3.2 Elliptical Anti-Deadzone & Response Curves (`StickCurveMath`)
Normalizes radial stick deflection $r = \sqrt{x^2 + y^2}$ between inner deadzone $d_{\text{in}} \in [0, 0.45]$ and outer saturation $d_{\text{out}} \in [d_{\text{in}} + 0.1, 1.0]$:

$$u = \text{clamp}\left(\frac{r - d_{\text{in}}}{d_{\text{out}} - d_{\text{in}}},\; 0,\; 1\right)$$

Four selectable esports response curves map $u \mapsto f(u)$:
- **Linear:** $f(u) = u$
- **Exponential:** $f(u) = u^{\gamma}$ ($\gamma \in [1.0, 3.5]$, default `1.65`)
- **Hermite S-Curve:** $f(u) = 0.75 \cdot (3u^2 - 2u^3) + 0.25 u$ (micro-aim precision core + smooth ramp)
- **Esports Dual-Zone:** Linear micro-aiming core over $u \in [0, 0.72) \mapsto [0, 0.48)$, then power-1.4 rapid turn acceleration over $u \in [0.72, 1.0] \mapsto [0.48, 1.0]$.

### 3.3 FFitts Law Hitbox Expansion (Bi, Li & Zhai — ACM CHI 2013)
Compensates for dual-distribution finger-pad ambiguity on glass by dynamically expanding invisible hit radii using Android `touchMajor`:

$$R_{\text{eff}} = \min\left(R_{\text{vis}} + 0.28 \cdot \min(D_{\text{touch}},\; 1.4 R_{\text{vis}}),\; 1.42 R_{\text{vis}}\right)$$

### 3.4 Flick Stick Polar Yaw Processor (Jibb Smart)
When right-stick magnitude crosses `engageThreshold = 0.72f`, polar angle $\theta = \text{atan2}(x, -y)$ produces an instantaneous horizontal yaw snap (pushing straight down snaps $\pm 180^\circ$), followed by continuous wrapped $\Delta\theta \in [-\pi, \pi]$ angular tracking until release below `0.75 × engageThreshold`.

### 3.5 Auxiliary Sensor Classifiers
| Classifier | Sensor Input | Activation & Hysteresis Threshold | False-Positive Rejection |
| :--- | :--- | :--- | :--- |
| **`GripSenseBackTapDetector`** | `TYPE_LINEAR_ACCELERATION` | High-pass $|a_z| \ge 4.6\;\text{m/s}^2$, `160 ms` debounce | `120 ms` LRA rumble lockout + $|a_z| > 1.15 \sqrt{a_x^2 + a_y^2}$ planar shake rejection |
| **`BaroTouchSqueezeDetector`** | `TYPE_PRESSURE` | Engage $\Delta P \ge +0.28\;\text{hPa}$, Release $\le +0.12\;\text{hPa}$ | Slow EMA baseline tracker (`0.04` gain) compensates ambient weather/elevation drift |
| **`MagGetzTriggerDetector`** | `TYPE_MAGNETIC_FIELD` | Engage $|\Delta \|B\|| \ge 38\;\mu\text{T}$, Release $\le 20\;\mu\text{T}$ | User-calibratable `zeroBaseline(bx, by, bz)` vector magnitude norm |
| **`BreathSwitchClassifier`** | `AudioRecord` 16-bit PCM | Engage smoothed RMS $\ge 0.24$, Release $\le 0.14$ | `3.2x` low-airflow gain + `0.65/0.35` exponential smoother, 100% RAM-only |
| **`TiltSteeringMath`** | `TYPE_GAME_ROTATION_VECTOR` | Deadzone `2.5°`, lock range `15°–90°`, exponent `1.25` | Magnetic-immune quaternion-to-Euler extraction |

---

## 4. Volumetric 5-Tier LRA Haptic Engine (`VolumetricHapticEngine.kt`)

Automatically profiles device actuators at launch and degrades gracefully without crashes:

| Tier | Hardware Requirement | Rendering Strategy |
| :--- | :--- | :--- |
| **`DUAL_LRA_STEREO`** | Android 12+ (`API 31+`), `vibratorIds.size >= 2`, primitives supported | Routes left/right trigger walls, paddles, and Xbox low/high rumble to independent actuators via `CombinedVibration.startParallel()` |
| **`HD_PRIMITIVES`** | Android 12+, `PRIMITIVE_CLICK/TICK/LOW_TICK/THUD/SPIN/QUICK_FALL` | Composes Kim & Lee force-displacement trigger walls (`PRIMITIVE_LOW_TICK` slope → `PRIMITIVE_CLICK` + `PRIMITIVE_QUICK_FALL` break-wall) and layered PC rumble (`THUD` + delayed `SPIN`) |
| **`AMPLITUDE_CONTROL`** | `hasAmplitudeControl() == true` | Variable-amplitude `VibrationEffect.createOneShot(durationMs, scaledAmp)` per tactile signature |
| **`LEGACY_ERM`** | Legacy eccentric rotating mass motor | Short pulse timing fallback |
| **`NONE`** | Tablets / Chromebooks without vibrator | Safe no-op; `HardwareProfiler` marks haptic features `HardwareUnsupported` |

### Thermal Throttling Guard
`PowerManager.ThermalStatus` (`API 29+`) scales haptic intensity (`thermalScale`) and steps down decorative canvas glows before Android's thermal daemon throttles CPU/touch polling:
- `OPTIMAL` → `1.0x` haptics, full HUD shaders
- `WARM_STEPDOWN` → reduced visual shaders, `0.8x` haptics
- `HOT_CONSERVE` → minimal shaders, `0.5x` haptics
- `CRITICAL_MINIMAL` → pure flat HUD, haptics muted to preserve input stability

---

## 5. GPU Rendering & Industrial UI Architecture

- **4-Tier Obsidian-Titanium Surface Hierarchy (`Theme.kt`):** `#06080B` (recessed chassis well) → `#0D1016` (console deck) → `#141923` (bezel card) → `#1C2331` (raised keycap), paired with strict single-accent skin discipline and tabular monospace (`fontFeatureSettings = "tnum"`) for flicker-free telemetry readouts.
- **Zero-Allocation Hot Paths (`drawWithCache`):** Procedural unibody contours, radial bevel highlights, concentric thumbstick knurling, and phosphor oscilloscope grids are allocated once per layout size via `Modifier.drawWithCache`, keeping `onDrawBehind`/`onDrawWithContent` allocation-free at 120–240 Hz.
- **OLED Stealth Mode (`OLED_STEALTH`):** Bypasses the forged-carbon texture backdrop to render true `#000000` unlit OLED pixels alongside periodic sub-pixel burn-in drift protection.

---

## 6. Package Structure

```text
app/src/main/java/tech/ttox/c0nx0le/
├── MainActivity.kt                  # Strict sensorLandscape host, immersive cutouts, 62dp Anodized Rail
├── data/
│   └── ProfileRepository.kt         # Local kotlinx.serialization JSON vault + zero-perm SAF I/O
├── engine/
│   ├── DspAlgorithms.kt             # 1€ filter, StickCurveMath, FFitts, Flick Stick, 5 sensor classifiers
│   ├── HardwareProfiler.kt          # 18-sensor hardware introspection + 48-feature eligibility evaluator
│   ├── SensorFusionHub.kt           # Dedicated HandlerThread 200 Hz fusion + 30 Hz UI StateFlow bridge
│   └── VolumetricHapticEngine.kt    # 5-tier LRA haptics + Kim & Lee adaptive triggers + PC rumble
├── model/
│   ├── ControllerModels.kt          # Snapshots, button bitmasks, 5 skins, profiles, thermal & haptic tiers
│   └── HardwareModels.kt            # 18-sensor inventory, 48-feature descriptors & FeatureEligibility sealed states
├── transport/
│   ├── BinaryProtocolCodec.kt       # 40B UDP+HMAC-SHA256, Cemuhook DSU v1001, Bluetooth HID Report ID 1
│   ├── ControllerSessionService.kt  # Android 14+ connectedDevice Foreground Service + Wi-Fi LL lock
│   └── TransportManager.kt          # Unified UDP/USB/DSU/BT HID/mDNS session orchestrator
├── ui/
│   ├── components/
│   │   └── C0nX0leComponents.kt     # CarbonChassisBackdrop, EsportsSurfaceCard, Sparkline, TickSlider, Gauges
│   ├── screens/
│   │   ├── PlaySurfaceScreen.kt     # Sculpted landscape CNC gamepad deck + Tactical Command Deck
│   │   ├── CommandHubScreen.kt      # 01 // Device Telemetry, Readiness Gauge, Link Terminal & mDNS Radar
│   │   ├── LayoutStudioScreen.kt    # 02 // Stick Curve & DSP CAD studio with mm ruler & drag crosshairs
│   │   ├── SensorLabScreen.kt       # 03 // IMU Oscilloscope, LRA Haptic Bench & 48-Feature Matrix
│   │   └── AboutTToxScreen.kt       # 04 // Hardware Passport, SBOM audit & TTox.Tech verification
│   └── theme/
│       └── Theme.kt                 # 4-tier obsidian tokens, 5 adaptive skins, tabular typography
└── viewmodel/
    └── C0nX0leViewModel.kt          # Async MVVM state hub coordinating inputs, DSP, haptics & transport
```

---

<sub>Copyright © **TTox.Tech** — [www.ttox.tech](https://www.ttox.tech) | `contact@ttox.tech`</sub>

# Contributing to C0nX0le

Thank you for contributing to **C0nX0le** by **TTox.Tech** (`https://www.ttox.tech` | `contact@ttox.tech`).  
We hold this repository to flagship systems-engineering and industrial UX standards. Please review these guidelines before opening a pull request.

---

## 1. Core Engineering Standards

### Language & Architecture
- **100% Kotlin + Jetpack Compose + Material 3** (no XML layout views).
- Follow strict **MVVM + Unidirectional Data Flow**: `ViewModel` exposes immutable `StateFlow` UI state collected via `collectAsStateWithLifecycle()`.
- **Main Thread Discipline:** Never register `SensorManager` callbacks, perform disk I/O, or run blocking socket calls on the Main Thread. Sensor callbacks belong on `C0nX0leSensorThread`; persistence belongs on `Dispatchers.IO`.
- **Hardware-Absence Resilience:** Every new hardware or sensor feature MUST be registered in `HardwareProfiler.buildFeatureMatrix()` with explicit `FeatureEligibility.HardwareUnsupported` messaging so unsupported devices display a clean *"Not compatible on this device"* badge instead of crashing or silently failing.

### Landscape Industrial UI & Ergonomics
- C0nX0le is strictly **`sensorLandscape`**. Every screen and sheet must be designed and tested for horizontal handheld aspect ratios (including compact `360 dp` height phones and wide tablets/foldables).
- Use centralized tokens from `ui/theme/Theme.kt` (`MaterialTheme.colorScheme` + `LocalC0nX0leTokens`). Never hardcode ad-hoc hex colors in screens.
- Preserve **zero-allocation hot draw paths** on the Play Surface: cache radial/linear gradients and chassis meshes via `Modifier.drawWithCache`.
- Maintain **48 dp minimum touch targets**, `Modifier.testTag("snake_case_id")` on interactive elements, and meaningful `contentDescription` strings for accessibility.

### Zero-Bloat Dependency Policy
- Do **not** add third-party networking, analytics, ads, DI, or ORM libraries to `gradle/libs.versions.toml`.
- Use official AndroidX, Compose, Kotlin standard library, `kotlinx.serialization`, and Android framework APIs (`DatagramSocket`, `NsdManager`, `BluetoothHidDevice`, `VibratorManager`).

---

## 2. Local Development & Testing

### Prerequisites
- JDK 17+
- Android SDK 36 (`ANDROID_SDK_ROOT` configured; **never commit `local.properties`**)
- Gradle 9.3+

### Running Tests
```bash
# Run all JVM DSP, wire-protocol, and Robolectric hardware-absence tests
gradle :app:testDebugUnitTest --no-daemon

# Build debug APK
gradle :app:assembleDebug --no-daemon
```

When adding a new DSP algorithm, sensor classifier, or wire codec change, add a corresponding deterministic test in `app/src/test/java/tech/ttox/c0nx0le/DspAndProtocolTest.kt` or `HardwareEligibilityRobolectricTest.kt`.

---

## 3. Mandatory 7-Stage Pre-Push Quality Gate

Before committing or opening a pull request, run the deterministic pre-push gate from the repository root:

```bash
bash scripts/pre_push_sanity_check.sh
```

Your branch must pass **all 7 stages**:
1. **Supply-Chain Audit:** Verifies zero unapproved third-party SDKs.
2. **Build Verification:** Compiles Kotlin + Compose resources cleanly.
3. **JVM DSP & Codec Tests:** Verifies 1€ Filter, Flick Stick, FFitts Law, GripSense, BaroTouch, MagGetz, Breath-Switch, 40B HMAC codec, DSU CRC32, and BT HID report encoding.
4. **Robolectric Hardware-Absence Tests:** Verifies missing sensors degrade cleanly to `HardwareUnsupported`.
5. **Google Play Policy Preflight:** Audits `AndroidManifest.xml`, Android 14+ `connectedDevice` FGS type, app label, and adaptive/round mipmap icons.
6. **R8 Full-Mode Check:** Confirms release minification & resource shrinking remain enabled.
7. **Public Repository Hygiene & Attribution:** Confirms documentation integrity, clean public repo hygiene, and `TTox.Tech` publisher attribution.

---

## 4. Pull Request & Commit Conventions

- Follow **Conventional Commits**: `feat(dsp): ...`, `fix(ui): ...`, `perf(sensor): ...`, `docs(protocol): ...`, `security(udp): ...`.
- Update `STATE.md` and `CHANGELOG.md` whenever completing a milestone, adding a feature, or fixing a user-visible issue.
- Keep diffs surgical and focused on a single concern.

Questions? Reach the maintainers at **`contact@ttox.tech`** or visit **[www.ttox.tech](https://www.ttox.tech)**.

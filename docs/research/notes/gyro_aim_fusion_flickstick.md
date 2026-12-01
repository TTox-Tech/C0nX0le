# Gyro Aim, IMU Sensor Fusion and Flick Stick for a Phone-as-PC-Controller App

Source access note: several primary hosts were unreachable from the research sandbox (gery.casiez.net, gyrowiki.jibbsmart.com, source.android.com, x-io.co.uk, hal.science, partner.steamgames.com). Where those were the natural source, these notes use the same author's **source code on GitHub** instead: the official 1€ filter repo (Casiez/Roussel), JoyShockMapper and GamepadMotionHelpers (Jibb Smart, the GyroWiki author), and Madgwick's x-io Fusion repo. Those are primary, and in some cases more exact than the prose pages. Claims that rest only on recall of papers I could not re-fetch are marked **[unverified – from memory]**.

Abbreviations: JSM = JoyShockMapper README/source; GMH = GamepadMotionHelpers (`GamepadMotion.hpp`).

---

## 1. The 1€ filter: equations, tuning, units, and whether it suits gyro rate

### Takeaway
The 1€ filter is a first-order exponential low-pass. Its cutoff adapts to the filtered **derivative** of the input: `fc = minCutoff + beta·|dx̂|`. Run on gyro *rate*, that derivative is angular *acceleration*. So the filter opens only while the rate is changing. During slow, steady tracking it sits at minCutoff, and at 1.2 Hz that is a time constant of about 133 ms. `beta` also depends on units: it means something about 57× different in rad/s than in deg/s. Gyro-aim practitioners (JSM/GyroWiki) do **not** use 1€. They use "soft tiered smoothing" keyed on angular *speed*, apply it only below a small threshold, and leave it off by default.

### Cited Findings
- **Exact equations, from the official reference C++ implementation** ([casiez/OneEuroFilter cpp/OneEuroFilter.cpp](https://github.com/casiez/OneEuroFilter/blob/main/cpp/OneEuroFilter.cpp)):
  - Smoothing factor from cutoff: `te = 1/freq; tau = 1/(2π·cutoff); alpha = 1/(1 + tau/te)`. Equivalently α = 1/(1 + 1/(2π·fc·Te)).
  - Low-pass: `s_i = α·x_i + (1−α)·s_{i−1}`. The first sample passes through unfiltered.
  - Sample rate is re-estimated from timestamps on every call: `freq = 1/(t − t_last)`.
  - Derivative: `dx = (x − x̂_{prev})·freq`. A comment says this was "Fixed in 08/23 to use lastFilteredValue". Older ports differ by using the last *raw* value.
  - Derivative filtered at a fixed cutoff: `edx = LPF(dx, alpha(dcutoff))`.
  - Adaptive cutoff: `cutoff = mincutoff + beta·|edx|`, then `x̂ = LPF(x, alpha(cutoff))`.
- Reference defaults in the repo's test harness: `freq 120 Hz, mincutoff 1.0 Hz, beta 0.1, dcutoff 1.0` ([casiez/OneEuroFilter python test](https://github.com/casiez/OneEuroFilter/tree/main/python)). The C++ code falls back to `dcutoff = 1.0` and `freq = 120` when given invalid values ([OneEuroFilter.cpp](https://github.com/casiez/OneEuroFilter/blob/main/cpp/OneEuroFilter.cpp)).
- Design intent: "at low speeds, a low cutoff stabilizes the signal by reducing jitter, but as speed increases, the cutoff is increased to reduce lag … two easily understood parameters". Paper: Casiez, Roussel, Vogel, CHI 2012, pp. 2527–2530, DOI 10.1145/2207676.2208639 ([OneEuroFilter README](https://github.com/casiez/OneEuroFilter/blob/main/README.md)).
- Tuning procedure from the paper and official page **[unverified – from memory; gery.casiez.net was blocked]**:
  1. Set beta = 0 and mincutoff to a moderate value such as 1 Hz.
  2. Hold or move slowly. Lower mincutoff until jitter is acceptable.
  3. Move quickly. Raise beta until lag is acceptable.
  4. dcutoff is normally left at 1 Hz.
- Practitioner smoothing (GyroWiki author's JSM) is different in kind:
  - Smoothing "unavoidably introduces latency, so a game should *never* have *any* smoothing apply to *any input faster than a very small threshold*."
  - `GYRO_SMOOTH_THRESHOLD` defaults to 0 (smoothing off). `GYRO_SMOOTH_TIME` defaults to 0.125 s.
  - Full smoothing applies at ≤ ½·threshold and none at ≥ threshold.
  - Source: [JSM README §4](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md).

### Inferences
- **Units of beta.** `edx` has units of input/second. With gyro rate in rad/s, beta is in Hz per (rad/s²). With deg/s, the same beta acts 57.3× stronger. Our `beta 0.04` must be documented against a specific unit; filter coefficients do not carry over between rad/s and deg/s pipelines. (Follows from the equations above.)
- **Lag at our settings.** At 200 Hz with minCutoff 1.2 Hz: τ = 1/(2π·1.2) ≈ 0.133 s and α ≈ 0.036. A slow ramp therefore lags by roughly τ ≈ 130 ms. Even at |edx| = 10 rad/s² the cutoff is only 1.6 Hz (τ ≈ 100 ms). That is heavier than JSM's optional 125 ms moving average (mean delay about 62 ms), and JSM only applies that below a small speed threshold.
- **The derivative is the wrong adaptation signal for a rate.** The 1€ filter was designed for *position* signals, where the derivative is speed. When filtering ω, the relevant "speed" is |ω| itself. A constant-rate pan has dω/dt ≈ 0, so the filter sits at minCutoff while the user is moving fast. Recommendations:
  - Replace the gyro-path smoothing with JSM-style tiered smoothing keyed on |ω|, or
  - Modify the filter so that `cutoff = minCutoff + beta·|ω̂|` (speed-based on the rate magnitude), or
  - Apply the 1€ filter to the *integrated angle* and then difference it.
- **Starting values if we keep a 1€ stage on rate (deg/s units).** minCutoff in the 3–10 Hz range (τ 16–53 ms), or tiered smoothing with threshold around 5–10 deg/s and smoothTime 0.05–0.125 s. Expose it as an "advanced" option that defaults to off, as JSM does. These numbers are extrapolated, not sourced.

### Gaps
- Could not re-fetch the official tuning text or the interactive demo (gery.casiez.net blocked).
- No GyroWiki or JSM source publishes 1€ parameters for gyro aiming. I found no practitioner consensus values for 1€ on gyro.

---

## 2. Gyro calibration, bias/drift, stillness detection, and Android sensor types and rates

### Takeaway
Use `TYPE_GYROSCOPE_UNCALIBRATED`. It still has factory and temperature compensation, but no OEM bias "jumps". Run your own bias estimator that combines a manual "calibrate" button with optional, conservative stillness auto-calibration. Every practitioner source warns that auto-calibration sometimes mistakes slow tracking for stillness.

On Android 12+, `registerListener` is capped at 200 Hz unless the app declares `HIGH_SAMPLING_RATE_SENSORS`. SensorDirectChannel is capped at about 50 Hz (RATE_NORMAL) without that permission. Our 200 Hz HandlerThread design sits exactly at the cap.

### Cited Findings
- **Android gyro types** ([Android motion sensors](https://developer.android.com/develop/sensors-and-location/sensors/sensors_motion)):
  - `TYPE_GYROSCOPE` reports rad/s, counter-clockwise positive, in device axes.
  - `TYPE_GYROSCOPE_UNCALIBRATED`: `values[0..2]` are the rate "without drift compensation" and `values[3..5]` are the "estimated drift". "Factory calibration and temperature compensation are still applied." `calibrated_x ≈ uncalibrated_x − bias_estimate_x`.
  - "Uncalibrated sensors … contain fewer jumps from corrections applied through calibration … if an application is attempting to conduct its own sensor fusion, introducing calibrations can actually distort results."
  - "Standard gyroscopes provide raw rotational data without any filtering or correction for noise and drift (bias)."
- **Rotation vector**: unit quaternion (cos θ/2, x·sin θ/2, …) in a world frame (X≈East, Y≈magnetic North, Z up). The scalar component is optional ([Android motion sensors](https://developer.android.com/develop/sensors-and-location/sensors/sensors_motion)).
- **Rates**:
  - `SENSOR_DELAY_GAME` = 20,000 µs, `SENSOR_DELAY_UI` = 60,000 µs, `SENSOR_DELAY_NORMAL` = 200,000 µs, `SENSOR_DELAY_FASTEST` = 0 µs. "The delay that you specify is only a suggested delay."
  - Apps targeting Android 12 (API 31)+ are limited to **200 Hz** through `registerListener()`. Through `SensorDirectChannel` the limit is `RATE_NORMAL`, "usually about 50 Hz".
  - Higher rates require the `HIGH_SAMPLING_RATE_SENSORS` permission, otherwise a `SecurityException` is thrown. If the user turns off the microphone toggle, motion sensors are always rate-limited.
  - Continuous sensors deliver no events to background apps on Android 9+, so use a foreground service.
  - "Don't block the onSensorChanged() method."
  - Source: [Android sensors overview](https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview).
- `registerListener(..., samplingPeriodUs, maxReportLatencyUs)`: with maxReportLatency 0, "events are delivered as soon as they are available". Direct channel "is the recommended for high performance sensor applications that use high sensor rates (e.g. greater than 200Hz) and cares about sensor event latency" ([SensorManager reference](https://developer.android.com/reference/android/hardware/SensorManager)).
- **Why calibrate** (JSM README §4):
  - Bias is found by averaging angular velocity while still. It shifts with temperature: "after the controller warms up it could use calibrating again."
  - JSM's `AUTO_CALIBRATE_GYRO` is OFF by default because "every automatic calibration solution will *sometimes* interpret slow and steady movement as the controller being held still."
  - Source: [JSM README](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md).
- GMH: "There's no such thing as a 'good enough' auto-calibration solution … players have tried to track a slow or distant target only to have the aimer suddenly stop moving … it's important to let players manually calibrate" ([GMH README](https://github.com/JibbSmart/GamepadMotionHelpers/blob/main/README.md)).
- **GMH Stillness auto-calibration algorithm and defaults** ([GamepadMotion.hpp](https://github.com/JibbSmart/GamepadMotionHelpers/blob/main/GamepadMotion.hpp)):
  - Keeps a min/max window of gyro and accel samples.
  - "Still" when every per-axis (max−min) delta ≤ `MinDelta × RecalibrateThreshold`. MinDelta is the smallest delta seen so far, and it climbs at `StillnessSampleDeteriorationRate = 0.2/s` while confidence < 1.
  - Requires `MinStillnessSamples = 10` and `MinStillnessCollectionTime = 0.5 s`. Corrections start only after `MinStillnessCorrectionTime = 2 s`.
  - Bias update: `newBias = lerp(windowMidpoint, oldBias, 2^(−easeIn·dt/halfTime))`, with `StillnessCalibrationHalfTime = 0.1 s` scaled by confidence and `StillnessCalibrationEaseInTime = 3 s`.
  - `RecalibrateThreshold` climbs at 0.1/s up to `MaxStillnessError = 2`. It drops by 0.1 when movement ends a still period.
  - Units: gyro in deg/s, accel in g.
- GMH SensorFusion calibration mode derives an angular velocity from the change in the gravity direction. It can only correct axes not aligned with gravity: an axis is corrected only if `|gravity component| ≤ 0.7`. It is "more consistently not-quite-right without being terrible" ([GMH README](https://github.com/JibbSmart/GamepadMotionHelpers/blob/main/README.md); [GamepadMotion.hpp](https://github.com/JibbSmart/GamepadMotionHelpers/blob/main/GamepadMotion.hpp)).
- x-io Fusion "bias algorithm" (by Madgwick): stationary when |gyro| < `stationaryThreshold` = **3 deg/s** for `stationaryPeriod` = **3 s**. The offset is then updated with a very-low-cutoff high-pass. It can be saved and restored from non-volatile memory ([xioTechnologies/Fusion README](https://github.com/xioTechnologies/Fusion/blob/main/README.md)).
- JSM's manual flow: `RESTART_GYRO_CALIBRATION` / `FINISH_GYRO_CALIBRATION`, with the controller on a steady surface; "only take a second or so" ([JSM README](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md)).

### Inferences
- **Recommended pipeline.**
  1. Read `TYPE_GYROSCOPE_UNCALIBRATED` and `TYPE_ACCELEROMETER` at `samplingPeriodUs = 5000` (200 Hz) with maxReportLatency 0, on the HandlerThread.
  2. Use `event.timestamp` (ns) for dt, never wall-clock.
  3. Subtract **our own** bias, seeded from the OEM `values[3..5]` estimate on first run.
  4. Persist the bias per device. Re-seed it when the phone warms up.
- **Phones and stillness.** A phone on a desk (e.g. between matches) is a reliable stillness event, and so is the accelerometer showing a near-constant vector. Prefer **stillness with both gyro and accel deltas small**, as GMH does. Fusion's absolute 3 deg/s threshold is too permissive for aiming, because slow tracking of distant targets can be under 3 deg/s.
- **Auto-calibration policy.**
  - Pause auto-calibration while gyro aim is active (the gyro-enable button is held or ADS is on).
  - Always offer a manual "hold still to calibrate" action, about 1 s with the phone on a table.
  - The GMH defaults (0.5 s collection, 2 s before correction, 3 s ease-in) are a reasonable starting point.
- **Getting above 200 Hz** needs `HIGH_SAMPLING_RATE_SENSORS`, which is a normal-protection permission. It probably gives no aiming benefit, because the output (BT HID report rate) is the bottleneck. Integrate all sensor samples between reports, and send accumulated angle, not instantaneous rate (see §6).

### Gaps
- The exact AOSP definition of `GAME_ROTATION_VECTOR` was not re-fetched (source.android.com blocked). It is gyro+accel with no magnetometer, so yaw drifts slowly **[unverified – from memory]**.
- No per-phone gyro noise or temperature-drift statistics were found. Measure them in-app.

---

## 3. Orientation fusion: complementary, Madgwick, Mahony; when it is needed for aiming

### Takeaway
Aiming in **local space needs no orientation fusion at all**: it is calibrated gyro × sensitivity. Player and world space need only a reliable **gravity vector** in the device frame. A light complementary or Mahony-style gravity tracker gives that, as does Android's own `TYPE_GRAVITY`. Full quaternion AHRS (Madgwick/Mahony) is overkill for aiming. It is useful only for absolute-orientation features (tilt-steering, motion stick, lean).

### Cited Findings
- **Madgwick IMU update**, from the reference C code ([arduino-libraries/MadgwickAHRS](https://github.com/arduino-libraries/MadgwickAHRS/blob/master/src/MadgwickAHRS.cpp)):
  - Gyro term: `q̇_ω = ½ q ⊗ (0, ω)`.
  - When accel is non-zero: normalise a, compute the gradient `s = Jᵀ f` of the objective that aligns the predicted gravity with the measured a, normalise s, then `q̇ = q̇_ω − β·ŝ`.
  - Integrate `q += q̇·dt` and renormalise.
  - Defaults: `betaDef 0.1` ("2 * proportional gain"), `sampleFreqDef 512 Hz`.
- Madgwick 2010 report **[unverified – from memory; x-io.co.uk blocked]**:
  - β = √(3/4)·ω̃_β, where ω̃_β is the estimated mean gyro measurement error (rad/s).
  - The optional gyro-bias drift term uses ζ = √(3/4)·ω̃_ζ.
  - The report found optimal β ≈ 0.033 (IMU) and 0.041 (MARG).
- **Mahony explicit complementary filter** ([PaulStoffregen/MahonyAHRS](https://github.com/PaulStoffregen/MahonyAHRS/blob/master/src/MahonyAHRS.cpp)):
  - Error `e = â × v̂` (measured gravity × estimated gravity).
  - Integral: `I += 2Ki·e·dt` (only if Ki > 0, else I = 0 to prevent wind-up).
  - Corrected rate: `ω' = ω + I + 2Kp·e`, integrated into q.
  - Defaults: `twoKpDef = 2·0.5`, `twoKiDef = 2·0.0`, 512 Hz.
  - Theory (Mahony, Hamel, Pflimlin, IEEE TAC 2008) **[unverified – from memory; hal.science blocked]**: `ω_mes = Σ kᵢ vᵢ × v̂ᵢ`, `q̇ = ½ q ⊗ (ω − b̂ + kP·ω_mes)`, `b̂̇ = −kI·ω_mes`. kP sets the crossover frequency; kI estimates gyro bias.
- **x-io Fusion** (Madgwick's current revised AHRS) ([Fusion README](https://github.com/xioTechnologies/Fusion/blob/main/README.md)):
  - It "functions as a complementary filter that combines high-pass filtered gyroscope measurements with low-pass filtered measurements from other sensors with a corner frequency determined by the gain."
  - Recommended `gain 0.5`, `accelerationRejection 10°`, `rejectionTimeout 5 s`.
  - Startup ramps the gain from 10 down to the final value over 3 s.
  - Overrange recovery triggers at 98% of the gyro range.
- **GMH gravity tracking (used for player/world space)** ([GamepadMotion.hpp](https://github.com/JibbSmart/GamepadMotionHelpers/blob/main/GamepadMotion.hpp)):
  - Rotates gravity by the gyro.
  - Pulls it towards the smoothed accelerometer at a speed that blends from `GravityCorrectionStillSpeed = 1.0` to `GravityCorrectionShakySpeed = 0.1` as "shakiness" goes from 0.01 to 0.4 g.
  - Adds a gyro-proportional factor `GravityCorrectionGyroFactor = 0.1`, with thresholds 0.05–0.25, and a minimum speed of 0.01.
- GMH: yaw about gravity cannot be corrected by accelerometer ("yaw drift"), and game controllers lack magnetometers ([GMH README](https://github.com/JibbSmart/GamepadMotionHelpers/blob/main/README.md)).
- Android `TYPE_GRAVITY` and `TYPE_ROTATION_VECTOR` are fused virtual sensors that use the gyro when present. The AOSP versions report vendor "Google LLC", version 3 ([Android motion sensors](https://developer.android.com/develop/sensors-and-location/sensors/sensors_motion)).

### Inferences
- For player-space aim we need only `g_hat` (unit gravity in the device frame). Two options:
  - (a) Android `TYPE_GRAVITY` at the same rate. This is simplest, but its latency and filtering are OEM-specific.
  - (b) A Mahony-style gravity-only tracker on our HandlerThread: `g ← g − (ω × g)·dt` (the sign depends on convention), then `g ← normalize(g + k·(a_norm − g)·dt)` with k ≈ 0.5–1 /s, reduced when |a| deviates from 1 g. This mirrors GMH's still and shaky speeds.
- Because the GMH player-space formula clamps yaw to `√(ω_y²+ω_z²)`, small gravity errors cannot inject rotation. That makes a cheap gravity estimate acceptable.
- Our existing "200 Hz sensor fusion" does not need a full quaternion if it only drives aim. Keep the quaternion only for tilt and motion-stick features.

### Gaps
- Could not re-verify the Madgwick report's β/ζ experiment values or Mahony's gain guidance from the originals.

---

## 4. Gyro-to-camera mapping: local, player and world space

### Takeaway
- **Local space** maps device axes directly to yaw/pitch. It is best when the screen is part of the controller (handhelds and phones that show the game).
- **World space** projects rotation onto true gravity-yaw and a derived pitch axis.
- **Player space** (recommended default for a standalone controller) takes yaw as the component of rotation about gravity, relaxed by 1.41× and clamped to the yaw/roll magnitude, and pitch as local pitch. This gives robustness to grip angle without taking on gravity error.

For a phone used as a controller *for a PC screen*, player space is the right default. Keep local space as an option.

### Cited Findings
- **Player space** ([GamepadMotion.hpp `CalculatePlayerSpaceGyro`](https://github.com/JibbSmart/GamepadMotionHelpers/blob/main/GamepadMotion.hpp)), with GMH axes (X = pitch axis, Y = up, Z = toward player; gravity normalised):
  ```
  worldYaw = -(gravY*gyroY + gravZ*gyroZ)
  yaw   = sign(worldYaw) * min(|worldYaw| * yawRelaxFactor, sqrt(gyroY² + gyroZ²))   // yawRelaxFactor = 1.41
  pitch = gyroX
  ```
  The code comment says this takes "gravity into account without taking on any error from gravity".
- **World space** ([GamepadMotion.hpp `CalculateWorldSpaceGyro`](https://github.com/JibbSmart/GamepadMotionHelpers/blob/main/GamepadMotion.hpp)):
  ```
  yaw = -(g·ω)
  pitchAxis = normalize(X̂ − g·(g·X̂))      // local X projected onto the plane ⟂ gravity
  sideReduction = clamp((max(|gY|,|gZ|) − t)/t, 0, 1)   // t = sideReductionThreshold = 0.125
  pitch = sideReduction * (pitchAxis·ω)
  ```
  The side reduction suppresses the "nonsense" pitch when the controller is held on its side.
- JSM adds `WORLD_LEAN` and `PLAYER_LEAN` (roll about the derived roll axis = yaw × pitch) for players who lean the controller to turn ([JSM main.cpp](https://github.com/Electronicks/JoyShockMapper/blob/master/JoyShockMapper/src/main.cpp); [JSM README §4](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md)).
- JSM: `LOCAL` "is simple … but aiming can feel off as you tilt your controller more and more. If you'd prefer a more advanced reading of the gyro combined with the accelerometer to more naturally handle different controller positions, PLAYER_TURN is the way to go … WORLD_TURN and WORLD_LEAN account for gravity more strictly". `MOUSE_X_FROM_GYRO_AXIS` / `MOUSE_Y_FROM_GYRO_AXIS` (defaults Y, X) remap axes in LOCAL only. `GYRO_AXIS_X` / `GYRO_AXIS_Y` invert ([JSM README](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md)).
- GMH on choosing a space: player space "is robust, accommodates players who are used to both local space and world space gyro … ideal default for players using a standalone controller. For handheld (where the screen is part of the controller, such as mobile, Switch, or Steam Deck) local space … may be preferable." World space is "slightly less robust" because it takes on gravity error. Returned **Y is the horizontal (yaw) part and X is vertical (pitch)** ([GMH README](https://github.com/JibbSmart/GamepadMotionHelpers/blob/main/README.md)).
- GMH conventions: "Y-up coordinate system … follow[ing] … PlayStation controllers". Gyro in deg/s, accel in g. Gravity is about (0, −1, 0) when flat ([GamepadMotion.hpp](https://github.com/JibbSmart/GamepadMotionHelpers/blob/main/GamepadMotion.hpp); [GMH README](https://github.com/JibbSmart/GamepadMotionHelpers/blob/main/README.md)).
- Android device axes: X right, Y up along the screen, Z out of the screen, defined in the *natural* orientation. They "are not swapped when the device's screen orientation changes". Apps must use `getRotation()` and `remapCoordinateSystem()` to match the display ([Android sensors overview](https://developer.android.com/develop/sensors-and-location/sensors/sensors_overview)).

### Inferences
- **Remapping Android axes to GMH convention** (derived here, verify on-device). For a phone in landscape with the top to the left (`Surface.ROTATION_90`), held like a gamepad with the screen up or facing the player:
  - GMH_X (right) = −Android_Y
  - GMH_Y (out of face) = Android_Z
  - GMH_Z (toward player) = −Android_X
  - Gravity: `g_GMH = −normalize(accel_mapped)`, because Android's accelerometer reads +9.81 *upward* at rest.
  - Then `yaw = player-space Y` and `pitch = GMH X`. For `ROTATION_270`, negate the X and Z mappings.
  - Get this right before tuning, or yaw and roll will cross-couple.
- **Why player space handles grips.** A phone held at different screen angles (flat vs. upright) changes which local axis is "about gravity". Local yaw-only (ω_Y) loses turning as the phone tilts towards vertical. Player space recovers the yaw via `g·ω` and caps it by the yaw-plus-roll magnitude, so small gravity errors and roll-wobble do not leak into yaw.
- **Tilt inversion settings** map cleanly onto JSM's `GYRO_AXIS_X` / `GYRO_AXIS_Y` (STANDARD/INVERTED, applied after the space transform). Offer a space selector LOCAL / PLAYER_TURN / PLAYER_LEAN / WORLD_TURN, defaulting to PLAYER_TURN.

### Gaps
- The GyroWiki prose article (player-space derivation, diagrams, and any user-study evidence) could not be fetched. The equations above come from the author's code.

---

## 5. Sensitivity curves, acceleration, smoothing thresholds and deadband

### Takeaway
- Express gyro sensitivity as a **real-world-to-in-game angle ratio**.
- Implement acceleration as a **linear interpolation between two sensitivities**, keyed on angular speed between two thresholds in deg/s.
- Smooth only slow motion using **soft tiered smoothing**.
- **Do not use a hard deadband or cutoff speed.** Practitioners call it "never good". If needed, use the soft "cutoff recovery" ramp.

### Cited Findings
- **Sensitivity** ([JSM README §4](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md)):
  - `GYRO_SENS = 1` means the in-game camera turns the same angle as the controller.
  - For 2D cursors, use 8 or more (360/8 = 45° for full screen width).
  - A separate vertical sensitivity is supported.
- **Acceleration** ([JSM README](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md); [JSM main.cpp](https://github.com/Electronicks/JoyShockMapper/blob/master/JoyShockMapper/src/main.cpp)):
  ```
  t = clamp((|ω| − MIN_GYRO_THRESHOLD) / (MAX_GYRO_THRESHOLD − MIN_GYRO_THRESHOLD), 0, 1)
  sens = MIN_GYRO_SENS·(1−t) + MAX_GYRO_SENS·t        // per axis (x,y)
  ```
  Thresholds are "real life degrees per second" (e.g. 90 deg/s = a quarter turn in one second).
- **Soft tiered smoothing** ([JSM JoyShock.cpp `getSmoothedGyro`](https://github.com/Electronicks/JoyShockMapper/blob/master/JoyShockMapper/src/JoyShock.cpp); [JSM main.cpp](https://github.com/Electronicks/JoyShockMapper/blob/master/JoyShockMapper/src/main.cpp)):
  ```
  immediate = clamp((|ω| − T/2) / (T − T/2), 0, 1)   // T = GYRO_SMOOTH_THRESHOLD
  buffer.push(ω · (1 − immediate))
  out = mean(last N buffer entries) + ω · immediate  // N = GYRO_SMOOTH_TIME / tick (≥1)
  ```
  Defaults: threshold 0 (off), smooth time 0.125 s, tick 3 ms (about 333 Hz).
- **Cutoff and deadband** (JSM README): `GYRO_CUTOFF_SPEED`: "It's never good. Don't use it … if the cutoff speed is small enough that it doesn't make the player's experience worse, it's probably also small enough that it's actually not doing anything." The soft alternative from main.cpp:
  ```
  f = (|ω| − speed)/(recovery − speed)
  ω *= clamp(f, 0, 1)        // when recovery > speed
  ```
  `GYRO_CUTOFF_RECOVERY` "does a good job of reducing shakiness even when GYRO_CUTOFF_SPEED is 0", but the README calls it "a last resort".
- **Processing order in JSM** ([JSM main.cpp](https://github.com/Electronicks/JoyShockMapper/blob/master/JoyShockMapper/src/main.cpp)):
  1. space transform
  2. tiered smoothing
  3. cutoff/recovery
  4. gyro on/off button handling
  5. sensitivity / acceleration
  6. calibration-to-mouse conversion
- **Gyro to virtual stick** ([JSM README §6.3](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md)). This is the case when only a gamepad is emulated:
  - Gyro velocity maps to stick magnitude between `STICK_UNDEADZONE_INNER` (to beat the game's inner deadzone) and `STICK_UNDEADZONE_OUTER`.
  - `STICK_UNPOWER` inverts the game's response-curve exponent. `STICK_VIRTUAL_SCALE` scales it.
  - "Games sometimes do a lot of other processing to the stick input: easing in, acceleration, direction warping, angular deadzones … JSM does not yet have a way to counter these effects."

### Inferences
- **Mixing gyro into the right stick.** Our current approach is a velocity-to-position mapping:
  ```
  stick = sign · (innerDZ + (1 − innerDZ − outerDZ) · min(1, |ω·sens| / gameMaxTurnRate)^(1/gamePower))
  ```
  Consequences:
  - It saturates at the game's max stick turn rate, so fast flicks are clipped.
  - Inner-deadzone compensation is mandatory, or slow tracking dies.
  - Precision is limited by the 8–16-bit stick resolution after the game's deadzone and curves.
  - Expose UNDEADZONE_INNER, UNPOWER and "game max turn rate (deg/s)" per game profile, plus a "find deadzone" helper (JSM's trick: hold the stick at the inner-deadzone edge and raise it until the camera starts to drift).
- **Defaults to ship.**
  - Player-space gyro, GYRO_SENS around 1.0–2.0 (3D), smoothing OFF, cutoff OFF.
  - Optional acceleration preset: MIN_SENS 1, MAX_SENS 2–3, thresholds about 10 → 75 deg/s.
  - Optional tiered smoothing: T about 5–10 deg/s, 0.05–0.125 s.
  - These numbers are starting points extrapolated from JSM defaults and descriptions, not sourced recommendations.
- Our 1€ filter (minCutoff 1.2) acts much like an always-on smoother. Consider replacing it with the tiered smoother, or gating it to |ω| < T.

### Gaps
- The GyroWiki "Good gyro controls part 1" article (with its own suggested thresholds and figures) was not fetchable. Specific community-recommended acceleration presets were not found.

---

## 6. Flick Stick: math, smoothing, snapping and output limitations

### Takeaway
- When the stick crosses the outer threshold, the stick angle `atan2(−x, y)` becomes a one-shot horizontal turn, eased out over FLICK_TIME (default 0.1 s).
- While the stick is held, each tick's change in stick angle, wrapped to [−π, π), is applied 1:1 as yaw. Tiny changes get tiered smoothing to hide stick quantisation.
- Flick Stick needs **positional (mouse-like) output** with a per-game calibration. Over a gamepad-only output it degrades to "hold full tilt for angle / maxTurnRate seconds", which is "much less precise".

### Cited Findings
- **Trigger** ([JSM JoyShock.cpp `handleFlickStick`](https://github.com/Electronicks/JoyShockMapper/blob/master/JoyShockMapper/src/JoyShock.cpp)):
  - A flick fires when the deadzone-scaled `stickLength ≥ 1.0`. Hysteresis: the threshold drops to 0.9 while already flicking.
  - The outer threshold is set by `STICK_DEADZONE_OUTER` (default 0.1, so 90% raw tilt) ([JSM README §3](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md)).
- **Angle and snapping** ([JSM JoyShock.cpp](https://github.com/Electronicks/JoyShockMapper/blob/master/JoyShockMapper/src/JoyShock.cpp)):
  - `stickAngle = atan2(−x, y)`: 0 = forward, positive = counter-clockwise or left, range ±π.
  - Snapping: `snapped = round(angle/interval)·interval`, with interval π/2 (`FLICK_SNAP_MODE 4`) or π/4 (mode 8). `angle = lerp(angle, snapped, FLICK_SNAP_STRENGTH)` (default 1.0).
  - `FLICK_DEADZONE_ANGLE` (default 0°) forces |angle| < deadzone to 0, so you can enter rotation without turning.
- **Easing the flick** (mouse output):
  ```
  p = (t_since_flick / FLICK_TIME) / (|Δ|/π)^FLICK_TIME_EXPONENT,   p = min(p,1)
  shaped(p) = 1 − (1−p)²                                     // ease-out quadratic
  output_this_tick = (shaped(p_new) − shaped(p_old)) · Δ · REAL_WORLD_CALIBRATION · (180/π) / IN_GAME_SENS / os_mouse_speed
  ```
  `FLICK_TIME = 0.1 s` default ("snappy … still looking good"). `FLICK_TIME_EXPONENT = 0` default. With exponent 1, flick time is proportional to angle (90° takes 0.5·FLICK_TIME). Sources: [JSM JoyShock.cpp](https://github.com/Electronicks/JoyShockMapper/blob/master/JoyShockMapper/src/JoyShock.cpp), [JSM README §3.2](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md).
- **Rotation after the flick** ([JSM JoyShock.cpp](https://github.com/Electronicks/JoyShockMapper/blob/master/JoyShockMapper/src/JoyShock.cpp)):
  ```
  dθ = wrap(angle − lastAngle) into [−π, π)
  flickSpeed = −dθ · (REAL_WORLD_CALIBRATION·180/π / IN_GAME_SENS)
  out = tieredSmooth(flickSpeed, lo = k·0.02 rad, hi = k·0.04 rad, window ≤ 64 ms)
  ```
  - The thresholds approximate stick resolution (stepSize 0.01 rad). `ROTATE_SMOOTH_OVERRIDE` sets them manually: 0 disables, −1 is auto.
  - "Larger movements are not smoothed at all"; smoothing exists because DS4/DualSense stick resolution makes small rotations jittery.
  - JSM tracks cumulative flick plus rotation to compute calibration.
- **Calibration**: Flick Stick "relies on REAL_WORLD_CALIBRATION … JoyShockMapper can only point the camera in a given direction by making the *right* mouse movement". The procedure: flick forward, rotate one full turn back to the same target, then `CALCULATE_REAL_WORLD_CALIBRATION [turns]`. "A game that natively implements *flick stick* would have no need for calibration." The game's mouse acceleration must be off, `IN_GAME_SENS` must be set, and Windows "Enhance pointer precision" off or `COUNTER_OS_MOUSE_SPEED` used ([JSM README §5](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md)).
- **Over a virtual gamepad stick** ([JSM README §3.2](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md); [JoyShock.cpp](https://github.com/Electronicks/JoyShockMapper/blob/master/JoyShockMapper/src/JoyShock.cpp)):
  - `FLICK_STICK_OUTPUT = RIGHT_STICK`: "the virtual stick will be tilted at its full strength in the desired direction for enough time to complete the flick … much less precise than MOUSE mode".
  - `flickTime = |Δ| / (VIRTUAL_STICK_CALIBRATION·π/180)`, where `VIRTUAL_STICK_CALIBRATION` is "the maximum horizontal turning speed of the in game camera in degrees per second".
  - FLICK_TIME and its exponent are ignored.
  - Rotation is converted to a velocity: `camSpeed·180/(π·tick)`.
  - When gyro and flick share the stick output, they are summed.
- Flick Stick "only turns the camera horizontally, it's generally only practical in combination with gyro aiming that can handle vertical aiming" ([JSM README](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md)).

### Inferences
- **Our implementation (HID gamepad only).** Flick Stick is limited to the virtual-stick approximation. Error sources:
  - The game's stick acceleration and ramp-up (many games accelerate the turn after a delay).
  - Easing.
  - Report-rate quantisation of the hold time: at a 100 Hz report rate, 10 ms equals 3.6° at 360°/s.
  - Any in-game aim assist.
  
  Store a per-game "max yaw rate (deg/s)" and provide an in-app calibration flow: hold full right for a measured time, ask the user how many turns occurred, and solve for the rate.
- **Better path: add a relative mouse collection to the Bluetooth HID descriptor**, a composite gamepad + mouse using report IDs. `BluetoothHidDeviceAppSdpSettings` accepts arbitrary HID report descriptors up to 2048 bytes ([BluetoothHidDeviceAppSdpSettings](https://developer.android.com/reference/android/bluetooth/BluetoothHidDeviceAppSdpSettings)). Then:
  - Gyro becomes true mouse deltas: `counts = ω·dt·GYRO_SENS·REAL_WORLD_CALIBRATION/IN_GAME_SENS`.
  - Flick Stick uses JSM's mouse easing.
  - No PC software is needed.
  - Carry fractional remainders between reports (sub-count accumulation), or slow aim quantises to zero.
  - Caveat: games that ignore simultaneous mouse and gamepad input, or switch UI prompts, will flicker between input modes. JSM notes "some take simultaneous input better than others".
- Port JSM's constants directly: flick threshold 1.0 with 0.9 hysteresis on deadzone-scaled magnitude, outer deadzone 0.1, FLICK_TIME 0.1 s, ease `1−(1−p)²`, rotation smoothing thresholds 0.02/0.04 rad per tick with a 64 ms window, and snap modes NONE/4/8.
- Touch-screen sticks have much finer resolution than DS4 sticks, so the rotation-smoothing thresholds can likely be lowered. Calibrate them to touch jitter.

### Gaps
- The GyroWiki Flick Stick article (with its design rationale and any updated recommendations since 2020) was not fetchable. Constants above are from JSM source as of the current master clone.

---

## 7. Delivering gyro to the PC: DSU/Cemuhook, Steam Input, mouse; DS4/DualSense emulation feasibility

### Takeaway
There are three viable paths:
- **(a) In-app gyro-to-stick or gyro-to-mouse over Bluetooth HID.** No PC software is needed. A mouse collection is strongly preferred for quality.
- **(b) Stream raw motion via the Cemuhook DSU UDP protocol.** Needs a network link; consumed by emulators and DSU-aware tools.
- **(c) A PC companion that creates a virtual DS4/DualSense** (ViGEm-style) so Steam Input or SDL gets native gyro.

Emulating a DS4 *directly over Android's Bluetooth HID Device API* to get native Steam/SDL gyro looks **infeasible without system or root changes**. SDL identifies DS4 by VID/PID, and Android's HID Device API exposes no VID/PID field. The Bluetooth Device-ID record is system-configured.

### Cited Findings
- **Cemuhook DSU protocol** ([v1993/cemuhook-protocol](https://github.com/v1993/cemuhook-protocol/blob/master/README.md)):
  - UDP server at `localhost:26760`. 16-byte header: magic `DSUS`/`DSUC`, protocol version `1001`, length, CRC32 with the field zeroed, sender ID. This is followed by a 4-byte message type.
  - Message types: `0x100001` (controller info) and `0x100002` (data).
  - Data packet: `uint64` motion timestamp in **microseconds** (offset 48), accel X/Y/Z float in **g** (56–64), gyro **pitch/yaw/roll** float in **deg/s** (68–76). The device model byte is `2` for "full gyro".
  - Clients subscribe; servers must time out when requests stop. Rumble extensions are unofficial.
- **SDL's DS4 driver** ([SDL src/joystick/hidapi/SDL_hidapi_ps4.c](https://github.com/libsdl-org/SDL/blob/main/src/joystick/hidapi/SDL_hidapi_ps4.c)):
  - The input report carries 16-bit gyro X/Y/Z and accel X/Y/Z after a 16-bit timestamp.
  - Default scale: gyro `1/16` deg/s per LSB, accel `1/8192` g per LSB. These are overridden by calibration feature reports (`0x02` over USB, `0x05` over BT).
  - Device support requires the type to be PS4 (from VID/PID) or `HIDAPI_SupportsPlaystationDetection(vendor_id, product_id)` plus a capabilities feature report (size 48, `data[2]==0x27`) for third-party pads.
- Genuine DS4 IDs are 054c:05c4 (v1) and 054c:09cc (v2) ([Gentoo wiki](https://wiki.gentoo.org/wiki/Sony_DualShock)).
- **Android `BluetoothHidDeviceAppSdpSettings(name, description, provider, subclass, descriptors)`**: there is no vendor or product ID parameter. Descriptors can be up to 2048 bytes ([Android reference](https://developer.android.com/reference/android/bluetooth/BluetoothHidDeviceAppSdpSettings)).
- AOSP configures the Bluetooth Device ID (DID) record, including vendor ID and source, in the system file `bt_did.conf`, with a Broadcom default vendor ([AOSP bt_did.conf](https://android.googlesource.com/platform/system/bt/+/1e77fef/conf/bt_did.conf)).
- JSM's virtual controller (ViGEm Xbox/DS4): "While the virtual controller can't output gyro, JoyShockMapper can convert gyro input to stick output" (`GYRO_OUTPUT = RIGHT_STICK`) ([JSM README §6.3](https://github.com/Electronicks/JoyShockMapper/blob/master/README.md)).

### Inferences
- **Native Steam gyro via a BT-HID DS4 clone.** Even with a byte-exact DS4 descriptor and reports (and answering `onGetReport` for feature reports 0x05 and capabilities), SDL and Steam would still see Android's DID VID/PID. They would not select the PS4 driver, so the gyro would be ignored.
  - Changing the DID needs a system-level config (root or custom ROM). Treat this as **not shippable**.
  - Verify empirically by pairing and checking what VID/PID Windows reports for the phone.
- **DSU** works over Wi-Fi/LAN (UDP) rather than Bluetooth. It is useful for emulators (Cemu/Dolphin/Yuzu-family/Ryujinx-family) and for PC tools that turn DSU into a virtual DS4. Sending is trivial from the HandlerThread: deg/s plus g plus µs timestamps.
  - Map axes into DS4/DSU conventions (pitch about X, yaw about the up axis, roll about the forward axis).
  - Send at the sensor rate (about 200 Hz), not the HID report rate.
- **Recommended architecture.**
  1. Default: in-app processing to a mouse collection, with a stick fallback, over BT HID.
  2. Optional "advanced/emulator" mode: a DSU UDP server.
  3. Optional PC companion: a virtual DualShock 4 (ViGEmBus/ViGEm-style) fed by DSU or our own protocol, which unlocks Steam Input's full gyro UI.
- Over BT HID, always transmit **accumulated angle since the last report** (integrated from all 200 Hz samples), not the latest rate sample. Otherwise samples between reports are aliased or dropped.

### Gaps
- Steam Input's own gyro documentation (partner.steamgames.com) was blocked. I could not confirm which controller types Steam accepts gyro from today, or whether Steam consumes DSU directly. I have no source saying it does.
- SDL's `SDL_GetGamepadTypeFromVIDPID` list and the `HIDAPI_SupportsPlaystationDetection` VID list were not inspected line by line. The VID/PID dependence is inferred from the driver code above.
- No source was found on whether any Android OEM lets apps alter the Bluetooth DID record.
- Whether ViGEmBus is still maintained in late 2026 was not checked.

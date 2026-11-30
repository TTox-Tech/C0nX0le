/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Exhaustive Smartphone Hardware Profiler & 48-Feature Eligibility Matrix
 */
package tech.ttox.c0nx0le.engine

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Display
import androidx.core.content.ContextCompat
import tech.ttox.c0nx0le.model.DeviceCapabilityReport
import tech.ttox.c0nx0le.model.FeatureDescriptor
import tech.ttox.c0nx0le.model.FeatureDomain
import tech.ttox.c0nx0le.model.FeatureEligibility
import tech.ttox.c0nx0le.model.HapticTier
import tech.ttox.c0nx0le.model.RuntimePermissionType
import tech.ttox.c0nx0le.model.SensorCapabilityItem
import tech.ttox.c0nx0le.model.ThermalGuardState

class HardwareProfiler(private val context: Context) {

    fun inspectDevice(): DeviceCapabilityReport {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val pm = context.packageManager

        val gyro = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val linAccel = sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        val gameRot = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        val mag = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val baro = sensorManager?.getDefaultSensor(Sensor.TYPE_PRESSURE)
        val prox = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        val light = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        val hinge = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            sensorManager?.getDefaultSensor(Sensor.TYPE_HINGE_ANGLE)
        } else null

        val hasMic = pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
        val hasFrontCam = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val hasBtHid = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH) && btManager?.adapter != null
        val hasWifiLowLatency = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            pm.hasSystemFeature(PackageManager.FEATURE_WIFI)

        val refreshHz = detectDisplayRefreshHz()
        val (vibratorCount, hapticTier, primitives) = detectHapticCapabilities()
        val thermalState = detectThermalState()
        val batteryPct = detectBatteryPercent()

        val inventory = listOf(
            SensorCapabilityItem(
                id = "gyro",
                name = "6-Axis Gyroscope",
                androidApi = "TYPE_GYROSCOPE",
                present = gyro != null,
                specDetail = gyro?.let { "${it.name} (${safeHz(it.minDelay)} Hz max)" } ?: "Not detected",
                feasibility = "High • Core",
                primaryUsage = "6-axis Gyro Aim, Flick Stick micro-aim, drift bias calibration"
            ),
            SensorCapabilityItem(
                id = "accel",
                name = "Accelerometer / Linear Accel",
                androidApi = "TYPE_ACCELEROMETER",
                present = accel != null || linAccel != null,
                specDetail = (linAccel ?: accel)?.let { "${it.name} (${safeHz(it.minDelay)} Hz)" } ?: "Not detected",
                feasibility = "High • Core",
                primaryUsage = "Tilt steering wheel, GripSense rear-tap L4/R4 paddles, shake macros"
            ),
            SensorCapabilityItem(
                id = "game_rot",
                name = "Game Rotation Vector",
                androidApi = "TYPE_GAME_ROTATION_VECTOR",
                present = gameRot != null,
                specDetail = gameRot?.name ?: "Fallback to Accel+Gyro",
                feasibility = "High • Core",
                primaryUsage = "Magnetic-immune 6-DoF quaternion orientation for zero-drift aim"
            ),
            SensorCapabilityItem(
                id = "touch",
                name = "Multi-Touch Capacitive Digitizer",
                androidApi = "PointerInput (touchMajor)",
                present = pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN_MULTITOUCH),
                specDetail = "10-finger multi-touch • ${refreshHz} Hz display sync",
                feasibility = "High • Core",
                primaryUsage = "Floating sticks, FFitts hit-expansion, GripSense analog triggers, touchpad"
            ),
            SensorCapabilityItem(
                id = "haptics",
                name = "Haptic Actuator Array",
                androidApi = "VibratorManager / Composition",
                present = hapticTier != HapticTier.NONE,
                specDetail = "${hapticTier.label} ($vibratorCount actuator${if (vibratorCount == 1) "" else "s"})",
                feasibility = "High • Core",
                primaryUsage = "Dual-stage adaptive triggers, boundary detents, stereo PC rumble"
            ),
            SensorCapabilityItem(
                id = "hw_keys",
                name = "Side Hardware Keys",
                androidApi = "KeyEvent (Volume / AirTriggers)",
                present = true,
                specDetail = "Volume Up/Down + Gaming Shoulder KeyEvent interception",
                feasibility = "High • Core",
                primaryUsage = "Tactile physical L1/R1 bumpers without sacrificing glass space"
            ),
            SensorCapabilityItem(
                id = "wifi_ll",
                name = "Wi-Fi Low-Latency Stack",
                androidApi = "WIFI_MODE_FULL_LOW_LATENCY",
                present = hasWifiLowLatency,
                specDetail = if (hasWifiLowLatency) "802.11 Low-Latency Lock supported" else "Standard UDP socket",
                feasibility = "High • Core",
                primaryUsage = "Sub-5 ms HMAC-authenticated UDP + Cemuhook DSU motion server"
            ),
            SensorCapabilityItem(
                id = "bt_hid",
                name = "Bluetooth Classic HID",
                androidApi = "BluetoothHidDevice (API 28+)",
                present = hasBtHid,
                specDetail = if (hasBtHid) "HID Peripheral Profile ready (opt-in)" else "Bluetooth radio unavailable",
                feasibility = "High • Core",
                primaryUsage = "Driverless gamepad pairing on PC, Linux, macOS, and Steam Deck"
            ),
            SensorCapabilityItem(
                id = "usb_bridge",
                name = "USB Tether / ADB Bridge",
                androidApi = "Local RNDIS / Loopback UDP",
                present = true,
                specDetail = "Zero-jitter wired USB tunnel + simultaneous charging",
                feasibility = "High • Core",
                primaryUsage = "Sub-2 ms tournament-grade wired XInput/DualSense streaming"
            ),
            SensorCapabilityItem(
                id = "thermal",
                name = "Thermal & Power Telemetry",
                androidApi = "PowerManager.ThermalStatus",
                present = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
                specDetail = "${thermalState.label} • Battery $batteryPct%",
                feasibility = "High • Core",
                primaryUsage = "Proactive Thermal Throttling Guard preserving touch/IMU polling"
            ),
            SensorCapabilityItem(
                id = "hinge",
                name = "Foldable Hinge Angle",
                androidApi = "TYPE_HINGE_ANGLE (API 30+)",
                present = hinge != null,
                specDetail = hinge?.name ?: "Slab device (no hinge sensor)",
                feasibility = "High • Foldable",
                primaryUsage = "Dual-deck split layout & analog hinge throttle/flap lever"
            ),
            SensorCapabilityItem(
                id = "proximity",
                name = "Proximity Sensor",
                androidApi = "TYPE_PROXIMITY",
                present = prox != null,
                specDetail = prox?.let { "Range ${it.maximumRange} cm" } ?: "Not detected",
                feasibility = "High • Core/A11y",
                primaryUsage = "Touchless hand-wave hover trigger & anti-misfire pocket lock"
            ),
            SensorCapabilityItem(
                id = "light",
                name = "Ambient Light Sensor",
                androidApi = "TYPE_LIGHT",
                present = light != null,
                specDetail = light?.name ?: "Not detected",
                feasibility = "High • Ergonomics",
                primaryUsage = "Auto-adaptive OLED dark-room dimmer & daylight glare contrast"
            ),
            SensorCapabilityItem(
                id = "magnetometer",
                name = "Magnetometer / Hall Sensor",
                androidApi = "TYPE_MAGNETIC_FIELD",
                present = mag != null,
                specDetail = mag?.name ?: "Not detected",
                feasibility = "Med-High • Exp Lab",
                primaryUsage = "MagGetz unpowered clip-on magnetic triggers & finger-ring gestures"
            ),
            SensorCapabilityItem(
                id = "barometer",
                name = "Barometer (Air Pressure)",
                androidApi = "TYPE_PRESSURE",
                present = baro != null,
                specDetail = baro?.name ?: "Not detected",
                feasibility = "Medium • Exp Lab",
                primaryUsage = "BaroTouch IP68 sealed-chassis squeeze-to-sprint/clutch trigger"
            ),
            SensorCapabilityItem(
                id = "microphone",
                name = "Microphone Array (Opt-In)",
                androidApi = "AudioRecord (RECORD_AUDIO)",
                present = hasMic,
                specDetail = if (hasMic) "100% local RMS airflow & voice trigger ready" else "Not detected",
                feasibility = "High • A11y Opt-In",
                primaryUsage = "QuadStick-style Breath-Switch (blow-to-boost) & local voice macros"
            ),
            SensorCapabilityItem(
                id = "front_camera",
                name = "Front Camera (Opt-In)",
                androidApi = "Camera Front (CAMERA)",
                present = hasFrontCam,
                specDetail = if (hasFrontCam) "100% local 3DoF head-pose freelook lab" else "Not detected",
                feasibility = "Medium • A11y Opt-In",
                primaryUsage = "Sim cockpit head-tracking freelook & blink-dwell accessibility switch"
            ),
            SensorCapabilityItem(
                id = "pruned_sensors",
                name = "Step / HR / Temp / UWB",
                androidApi = "Intentionally Excluded",
                present = false,
                specDetail = "Audited & excluded to preserve battery & zero-bloat privacy",
                feasibility = "Pruned • v1",
                primaryUsage = "Excluded by TTox.Tech security & supply-chain minimalism policy"
            )
        )

        val coreChecks = listOf(
            gyro != null,
            accel != null,
            gameRot != null,
            hapticTier != HapticTier.NONE,
            hasBtHid,
            hasWifiLowLatency,
            prox != null,
            light != null,
            mag != null,
            baro != null,
            hasMic,
            hasFrontCam
        )
        val score = ((coreChecks.count { it }.toFloat() / coreChecks.size) * 100f).toInt().coerceIn(25, 100)

        return DeviceCapabilityReport(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidSdkInt = Build.VERSION.SDK_INT,
            displayRefreshHz = refreshHz,
            hasGyroscope = gyro != null,
            hasAccelerometer = accel != null,
            hasLinearAcceleration = linAccel != null,
            hasGameRotationVector = gameRot != null,
            hasMagnetometer = mag != null,
            hasBarometer = baro != null,
            hasProximity = prox != null,
            hasAmbientLight = light != null,
            hasHingeAngleSensor = hinge != null,
            hasMicrophone = hasMic,
            hasFrontCamera = hasFrontCam,
            hasBluetoothHidHardware = hasBtHid,
            hasWifiLowLatencyApi = hasWifiLowLatency,
            vibratorCount = vibratorCount,
            hapticTier = hapticTier,
            supportedHapticPrimitives = primitives,
            thermalGuardState = thermalState,
            batteryPercent = batteryPct,
            sensorInventory = inventory,
            compatibilityScorePercent = score
        )
    }

    fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasMicrophonePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Evaluates all 48 research-backed features against actual device hardware + runtime permissions.
     */
    fun buildFeatureMatrix(report: DeviceCapabilityReport): List<FeatureDescriptor> {
        val btPerm = hasBluetoothPermission()
        val micPerm = hasMicrophonePermission()
        val camPerm = hasCameraPermission()

        val gyroElig = if (report.hasGyroscope) {
            FeatureEligibility.Supported
        } else {
            FeatureEligibility.HardwareUnsupported(
                missingHardware = "Hardware Gyroscope",
                userMessage = "Not compatible on this device — requires a physical 6-axis Gyroscope sensor."
            )
        }

        val accelElig = if (report.hasAccelerometer || report.hasLinearAcceleration) {
            FeatureEligibility.Supported
        } else {
            FeatureEligibility.HardwareUnsupported(
                missingHardware = "Hardware Accelerometer",
                userMessage = "Not compatible on this device — requires an Accelerometer sensor."
            )
        }

        val hapticPrimaryElig = when (report.hapticTier) {
            HapticTier.DUAL_LRA_STEREO, HapticTier.HD_PRIMITIVES -> FeatureEligibility.Supported
            HapticTier.AMPLITUDE_CONTROL -> FeatureEligibility.DegradedFallback(
                fallbackLabel = "Amplitude Fallback",
                detailMessage = "Active using variable-amplitude pulses — HD LRA primitives not exposed by this motor."
            )
            HapticTier.LEGACY_ERM -> FeatureEligibility.DegradedFallback(
                fallbackLabel = "Legacy ERM",
                detailMessage = "Active using basic buzz fallback — Linear Resonant Actuator unavailable."
            )
            HapticTier.NONE -> FeatureEligibility.HardwareUnsupported(
                missingHardware = "Vibration Motor",
                userMessage = "Not compatible on this device — no haptic actuator detected."
            )
        }

        val stereoLraElig = if (report.hapticTier == HapticTier.DUAL_LRA_STEREO) {
            FeatureEligibility.Supported
        } else {
            FeatureEligibility.HardwareUnsupported(
                missingHardware = "Dual-Motor LRA Array",
                userMessage = "Not compatible on this phone — requires dual left/right vibrators (detected: ${report.vibratorCount})."
            )
        }

        val btHidElig = when {
            !report.hasBluetoothHidHardware -> FeatureEligibility.HardwareUnsupported(
                missingHardware = "Bluetooth Classic HID Radio",
                userMessage = "Not compatible on this device — Bluetooth HID peripheral hardware not detected."
            )
            !btPerm -> FeatureEligibility.PermissionRequired(
                permissionType = RuntimePermissionType.BLUETOOTH_HID,
                rationale = "Grant Bluetooth Connect (zero Location access) to emulate a driverless HID gamepad."
            )
            else -> FeatureEligibility.Supported
        }

        val proxElig = if (report.hasProximity) {
            FeatureEligibility.Supported
        } else {
            FeatureEligibility.HardwareUnsupported(
                missingHardware = "Proximity Sensor",
                userMessage = "Not compatible on this device — hardware Proximity sensor not detected."
            )
        }

        val lightElig = if (report.hasAmbientLight) {
            FeatureEligibility.Supported
        } else {
            FeatureEligibility.HardwareUnsupported(
                missingHardware = "Ambient Light Sensor",
                userMessage = "Not compatible on this device — Ambient Light sensor unavailable."
            )
        }

        val hingeElig = if (report.hasHingeAngleSensor) {
            FeatureEligibility.Supported
        } else {
            FeatureEligibility.HardwareUnsupported(
                missingHardware = "Foldable Hinge Sensor",
                userMessage = "Not compatible on slab phones — requires a foldable device with TYPE_HINGE_ANGLE."
            )
        }

        val baroElig = if (report.hasBarometer) {
            FeatureEligibility.Supported
        } else {
            FeatureEligibility.HardwareUnsupported(
                missingHardware = "Hardware Barometer (IP68)",
                userMessage = "Not compatible on this device — requires a built-in Barometer pressure sensor."
            )
        }

        val magElig = if (report.hasMagnetometer) {
            FeatureEligibility.Supported
        } else {
            FeatureEligibility.HardwareUnsupported(
                missingHardware = "Hardware Magnetometer",
                userMessage = "Not compatible on this device — Magnetometer / Hall sensor not detected."
            )
        }

        val micElig = when {
            !report.hasMicrophone -> FeatureEligibility.HardwareUnsupported(
                missingHardware = "Device Microphone",
                userMessage = "Not compatible on this device — microphone hardware not detected."
            )
            !micPerm -> FeatureEligibility.PermissionRequired(
                permissionType = RuntimePermissionType.MICROPHONE_LOCAL,
                rationale = "Opt-in local audio permission required for real-time breath RMS & voice macros (zero recording)."
            )
            else -> FeatureEligibility.Supported
        }

        val camElig = when {
            !report.hasFrontCamera -> FeatureEligibility.HardwareUnsupported(
                missingHardware = "Front Camera",
                userMessage = "Not compatible on this device — front-facing camera not detected."
            )
            !camPerm -> FeatureEligibility.PermissionRequired(
                permissionType = RuntimePermissionType.CAMERA_LOCAL,
                rationale = "Opt-in local camera permission required for on-device head-pose freelook (zero video stored)."
            )
            else -> FeatureEligibility.Supported
        }

        val wifiLockElig = if (report.hasWifiLowLatencyApi) {
            FeatureEligibility.Supported
        } else {
            FeatureEligibility.DegradedFallback(
                fallbackLabel = "Standard Wi-Fi",
                detailMessage = "Using standard UDP sockets — WIFI_MODE_FULL_LOW_LATENCY requires Android 10+."
            )
        }

        return listOf(
            // Domain A: Touch & Ergonomics (1-10)
            FeatureDescriptor(1, "floating_sticks", "Floating Dynamic Thumbsticks", "Stick origin spawns dynamically under thumb contact in left/right zones.", "Ergonomic Thumb-Arc HCI", FeatureDomain.ERGONOMICS, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(2, "ffitts_hitbox", "FFitts-Law Adaptive Hit-Expansion", "Invisible hitboxes expand with finger-pad touchMajor radius to prevent misses.", "Bi, Li & Zhai (ACM CHI 2013)", FeatureDomain.ERGONOMICS, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(3, "elliptical_deadzone", "Elliptical Anti-Deadzone & Axial Snap", "Inner/outer radial deadzone calibration matching hardware stick throw.", "Accot-Zhai Steering Law", FeatureDomain.ERGONOMICS, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(4, "response_curves", "Custom Stick Response Curves", "Linear, Exponential, S-Curve, and Esports Dual-Zone stick response curves.", "Accot-Zhai Steering Law", FeatureDomain.ERGONOMICS, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(5, "thumb_arc_presets", "Thumb-Arc Ergonomic Presets", "Auto-computed layouts for Standard, Claw, Compact, and Tablet-Split grips.", "Mobile Ergonomics Research", FeatureDomain.ERGONOMICS, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(6, "lockfree_multitouch", "10-Finger Lock-Free Touch Pipeline", "Pointer-ID isolated raw gesture loops preventing stick/button touch stealing.", "Compose PointerInput Spec", FeatureDomain.ERGONOMICS, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(7, "force_touch_triggers", "Capacitive Force-Touch Analog Triggers", "Maps touchMajor contact area + slide travel to 0-255 analog L2/R2 triggers.", "Goel et al. GripSense (UIST 2012)", FeatureDomain.ERGONOMICS, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(8, "swipe_combos", "Swipe-Combo & Chorded Face Buttons", "Slide thumb seamlessly across A/B/X/Y plus dedicated 2-button chords.", "Fast-Twitch Touch HCI", FeatureDomain.ERGONOMICS, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(9, "dualsense_touchpad", "Virtual DualSense Center Touchpad", "Multi-touch pad supporting tap-click, 2-finger scroll, and PC cursor mode.", "DualSense HID Specification", FeatureDomain.ERGONOMICS, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(10, "oled_burnin_shift", "OLED Anti-Burn-In Shift & Stealth Dimmer", "Subtle periodic sub-pixel drift and idle HUD fade protecting AMOLED displays.", "OLED Display Longevity", FeatureDomain.ERGONOMICS, eligibility = FeatureEligibility.Supported),

            // Domain B: 6-Axis Motion & DSP (11-18)
            FeatureDescriptor(11, "gyro_aim", "6-Axis Gyro Aiming (Player & World Space)", "Translates calibrated physical wrist rotation into mouse-grade PC aiming.", "Gyro Space Standards", FeatureDomain.MOTION_DSP, eligibility = gyroElig),
            FeatureDescriptor(12, "one_euro_filter", "1€ Adaptive Low-Pass Tremor Filter", "Speed-adaptive filter suppressing 8-12 Hz hand tremor with zero flick lag.", "Casiez et al. (ACM CHI 2012)", FeatureDomain.MOTION_DSP, eligibility = gyroElig),
            FeatureDescriptor(13, "flick_stick", "Flick Stick Instant 360° Yaw Snap", "Right-stick polar angle snaps camera yaw instantly while gyro owns tracking.", "Jibb Smart Flick Stick", FeatureDomain.MOTION_DSP, eligibility = gyroElig),
            FeatureDescriptor(14, "gyro_ratchet", "Gyro Ratcheting Activation Modes", "Always-On, L2 ADS trigger-gated, stick-touch gated, or ratchet pause.", "FPS Motion Aiming Best Practices", FeatureDomain.MOTION_DSP, eligibility = gyroElig),
            FeatureDescriptor(15, "tilt_steering", "Tilt-Steering Wheel Mode", "Precision roll-angle steering wheel with adjustable lock and center detent.", "Sim Racing IMU Telemetry", FeatureDomain.MOTION_DSP, eligibility = accelElig),
            FeatureDescriptor(16, "rear_tap_paddles", "Inertial Rear-Tap Back Paddles (L4/R4)", "High-pass Z-axis chassis tap classifier with automatic rumble rejection.", "Goel et al. GripSense (UIST 2012)", FeatureDomain.MOTION_DSP, eligibility = accelElig),
            FeatureDescriptor(17, "shake_macros", "Shake-to-Reload & Quick IMU Macros", "Sharp forward flick or tilt-peek gestures mapped to customizable actions.", "Inertial Gesture HCI", FeatureDomain.MOTION_DSP, eligibility = accelElig),
            FeatureDescriptor(18, "gyro_calibration", "Stationary Gyro Bias Auto-Zero", "1.5-second bias sampling eliminates slow rotational drift mid-match.", "MEMS IMU Calibration", FeatureDomain.MOTION_DSP, eligibility = gyroElig),

            // Domain C: Volumetric Haptics (19-23)
            FeatureDescriptor(19, "dual_stage_triggers", "Force-Displacement Dual-Stage Triggers", "Progressive slope ticks + sharp click wall simulating DualSense triggers.", "Kim & Lee (ACM UIST)", FeatureDomain.HAPTICS, eligibility = hapticPrimaryElig),
            FeatureDescriptor(20, "boundary_detents", "Eyes-Free Haptic Boundary Detents", "Subtle micro-ticks on stick rim crossing & face button edges for eyes-up play.", "Hoggan & Brewster (CHI 2007/08)", FeatureDomain.HAPTICS, eligibility = hapticPrimaryElig),
            FeatureDescriptor(21, "pc_rumble_decoder", "Bidirectional PC Rumble-to-LRA Translator", "Decodes Xbox/DualSense motor rumble packets into layered LRA compositions.", "Android VibrationEffect Composition", FeatureDomain.HAPTICS, eligibility = hapticPrimaryElig),
            FeatureDescriptor(22, "tactile_signatures", "Per-Control Tactile Signatures", "Distinct switch feels for D-pad micro-clicks, dome face keys, and heavy paddles.", "Data-Driven Vibrotactile Rendering", FeatureDomain.HAPTICS, eligibility = hapticPrimaryElig),
            FeatureDescriptor(23, "auto_degrade_haptics", "Auto-Degrading Multi-Tier Haptic Engine", "Adapts cleanly across Dual-LRA, HD Primitives, Amplitude, ERM, or No-Motor.", "Android VibratorManager API", FeatureDomain.HAPTICS, eligibility = hapticPrimaryElig),

            // Domain D: Multi-Protocol Connectivity (24-30)
            FeatureDescriptor(24, "hybrid_transport", "Hybrid USB / Wi-Fi UDP / BT HID Switcher", "Unified canonical state across wired USB, wireless LAN, DSU, and Bluetooth.", "Low-Latency Network Architecture", FeatureDomain.CONNECTIVITY, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(25, "bt_hid_gamepad", "Native Driverless Bluetooth HID Gamepad", "Compliant 16-bit multi-axis + 16-button HID descriptor via BluetoothHidDevice.", "USB/BT HID Usage Tables", FeatureDomain.CONNECTIVITY, eligibility = btHidElig),
            FeatureDescriptor(26, "xbox_xinput", "PC Xbox 360 (XInput) Emulation Mode", "Streams 32-byte authenticated frames to ViGEmBus / Linux uinput PC bridge.", "XInput / ViGEmBus Spec", FeatureDomain.CONNECTIVITY, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(27, "dualsense_emulation", "PC DualSense / DS4 Emulation Mode", "PlayStation button topology, center touchpad, adaptive triggers & 6-axis IMU.", "DualSense HID & Motion Spec", FeatureDomain.CONNECTIVITY, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(28, "dsu_server", "Built-In Cemuhook DSU Motion Server", "Standard UDP port 26760 protocol for Cemu, Dolphin, Yuzu/Ryujinx & DS4Windows.", "Cemuhook DSU Protocol v1001", FeatureDomain.CONNECTIVITY, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(29, "lan_hmac_pairing", "mDNS Auto-Discovery & PIN HMAC Auth", "NsdManager LAN discovery + 6-digit PIN deriving HMAC-SHA256 packet auth.", "Zero-Trust LAN Security", FeatureDomain.CONNECTIVITY, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(30, "watchdog_failsafe", "Deterministic Packet Pacing & Fail-Safe", "Monotonic sequence IDs, replay drop protection & neutral-axis auto-zero.", "Real-Time UDP Telemetry", FeatureDomain.CONNECTIVITY, eligibility = FeatureEligibility.Supported),

            // Domain E: Intelligence, Studio & Telemetry (31-36)
            FeatureDescriptor(31, "hardware_profiler", "Automatic Device Hardware Profiler", "Fingerprints all 18 sensors, display Hz, LRA primitives & thermal limits at launch.", "Android Hardware Introspection", FeatureDomain.INTELLIGENCE, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(32, "layout_studio", "Visual Layout Studio", "Drag, snap-to-grid, resize, opacity, curve editor, and profile management.", "Customizable Gamepad UI", FeatureDomain.INTELLIGENCE, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(33, "macro_turbo", "Macro & Turbo Burst Engine", "Record timed button sequences and adjustable rapid-fire Hz triggers.", "Esports Pro Controller Spec", FeatureDomain.INTELLIGENCE, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(34, "json_profile_vault", "JSON Profile Vault & Zero-Perm SAF Share", "Local kotlinx.serialization profile store with zero-permission SAF import/export.", "Google Play Storage Minimization", FeatureDomain.INTELLIGENCE, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(35, "telemetry_hud", "Live Esports Telemetry HUD & Oscilloscope", "Canvas sparklines for RTT ms, polling Hz, jitter, and raw vs. 1€-filtered gyro.", "Motion-to-Photon Benchmarking", FeatureDomain.INTELLIGENCE, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(36, "adaptive_skins_volkeys", "Adaptive Console Skins & Volume Bumpers", "Hot-swap Carbon, X-Style, P-Style, OLED & A11y skins + physical Volume L1/R1.", "Material 3 Adaptive Tokens", FeatureDomain.INTELLIGENCE, eligibility = FeatureEligibility.Supported),

            // Domain F: Hardware Maximization, Accessibility & Experimental Sensor Lab (37-48)
            FeatureDescriptor(37, "stereo_dual_lra", "Stereo Dual-LRA Directional Haptics", "Routes independent left/right motor effects via CombinedVibration on dual-LRA phones.", "Android VibratorManager API 31+", FeatureDomain.ACCESSIBILITY_LAB, eligibility = stereoLraElig),
            FeatureDescriptor(38, "wifi_low_latency", "Wi-Fi Low-Latency Radio Lock", "Disables 802.11 power-save sleep states during active wireless controller play.", "Android WifiLock API 29+", FeatureDomain.ACCESSIBILITY_LAB, eligibility = wifiLockElig),
            FeatureDescriptor(39, "thermal_guard", "Thermal Throttling Guard", "Listens to PowerManager thermal status to step down shaders before frame drops.", "Android PowerManager Thermal API", FeatureDomain.ACCESSIBILITY_LAB, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(40, "proximity_hover", "Proximity Hover-Trigger & Pocket-Lock", "Touchless hand-wave pause/reload and accidental pocket-press guard.", "Touchless Proximity HCI", FeatureDomain.ACCESSIBILITY_LAB, isAccessibility = true, eligibility = proxElig),
            FeatureDescriptor(41, "ambient_contrast", "Ambient Light Auto-Contrast & Night Dim", "Automatically adapts OLED luminance & bezel rim contrast to room lighting.", "Adaptive Display Ergonomics", FeatureDomain.ACCESSIBILITY_LAB, eligibility = lightElig),
            FeatureDescriptor(42, "foldable_hinge", "Foldable Dual-Deck & Hinge Analog Axis", "Splits foldables into tactile deck + telemetry HUD; maps hinge to analog throttle.", "Android TYPE_HINGE_ANGLE API 30+", FeatureDomain.ACCESSIBILITY_LAB, eligibility = hingeElig),
            FeatureDescriptor(43, "a11y_suite", "One-Handed, Sticky Latches & WCAG Shapes", "One-handed layout, toggle-hold ADS/Sprint latches, and high-contrast colorblind shapes.", "Accessible Gaming HCI (CHI PLAY)", FeatureDomain.ACCESSIBILITY_LAB, isAccessibility = true, eligibility = FeatureEligibility.Supported),
            FeatureDescriptor(44, "breath_switch", "Breath-Switch / Blow-to-Boost Assist", "Local mic RMS airflow detector maps gentle puffs to analog nitro or fire switch.", "QuadStick Assistive HCI", FeatureDomain.ACCESSIBILITY_LAB, isAccessibility = true, isExperimental = true, eligibility = micElig),
            FeatureDescriptor(45, "voice_macros", "On-Device Acoustic / Voice Macro Trigger", "Hands-free local acoustic burst/keyword triggers mapped to quick actions.", "Multimodal Assistive Input", FeatureDomain.ACCESSIBILITY_LAB, isAccessibility = true, isExperimental = true, eligibility = micElig),
            FeatureDescriptor(46, "baro_squeeze", "BaroTouch IP68 Chassis Squeeze Trigger", "Detects internal pressure spikes (>0.28 hPa) on waterproof phones to Sprint/Clutch.", "BaroTouch / Google Research", FeatureDomain.ACCESSIBILITY_LAB, isExperimental = true, eligibility = baroElig),
            FeatureDescriptor(47, "maggetz_trigger", "MagGetz Passive Magnetic Trigger & Ring", "Tracks unpowered clip-on magnet triggers or finger rings via calibrated magnetometer.", "Hwang et al. MagGetz (UIST 2013)", FeatureDomain.ACCESSIBILITY_LAB, isExperimental = true, eligibility = magElig),
            FeatureDescriptor(48, "head_track_lab", "Head-Tracking Freelook & Blink-Dwell Lab", "Opt-in on-device front-camera pitch/yaw estimator for sim cockpit freelook.", "Camera-Mouse & OpenTrack HCI", FeatureDomain.ACCESSIBILITY_LAB, isAccessibility = true, isExperimental = true, eligibility = camElig)
        )
    }

    private fun detectDisplayRefreshHz(): Int {
        return try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            display?.mode?.refreshRate?.toInt()?.coerceIn(60, 240) ?: 60
        } catch (_: Throwable) {
            60
        }
    }

    @Suppress("DEPRECATION")
    private fun detectHapticCapabilities(): Triple<Int, HapticTier, List<String>> {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                val ids = vm?.vibratorIds ?: intArrayOf()
                val defaultVib = vm?.defaultVibrator
                if (defaultVib == null || !defaultVib.hasVibrator()) {
                    return Triple(0, HapticTier.NONE, emptyList())
                }
                val primMap = listOf(
                    VibrationEffect.Composition.PRIMITIVE_CLICK to "CLICK",
                    VibrationEffect.Composition.PRIMITIVE_LOW_TICK to "LOW_TICK",
                    VibrationEffect.Composition.PRIMITIVE_TICK to "TICK",
                    VibrationEffect.Composition.PRIMITIVE_THUD to "THUD",
                    VibrationEffect.Composition.PRIMITIVE_SPIN to "SPIN",
                    VibrationEffect.Composition.PRIMITIVE_QUICK_FALL to "QUICK_FALL"
                )
                val supported = primMap.mapNotNull { (code, name) ->
                    val ok = try {
                        defaultVib.areAllPrimitivesSupported(code)
                    } catch (_: Throwable) {
                        false
                    }
                    if (ok) name else null
                }
                val tier = when {
                    ids.size >= 2 && supported.isNotEmpty() -> HapticTier.DUAL_LRA_STEREO
                    supported.isNotEmpty() -> HapticTier.HD_PRIMITIVES
                    defaultVib.hasAmplitudeControl() -> HapticTier.AMPLITUDE_CONTROL
                    else -> HapticTier.LEGACY_ERM
                }
                Triple(ids.size.coerceAtLeast(1), tier, supported)
            } else {
                val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (vib == null || !vib.hasVibrator()) {
                    Triple(0, HapticTier.NONE, emptyList())
                } else if (vib.hasAmplitudeControl()) {
                    Triple(1, HapticTier.AMPLITUDE_CONTROL, emptyList())
                } else {
                    Triple(1, HapticTier.LEGACY_ERM, emptyList())
                }
            }
        } catch (_: Throwable) {
            Triple(0, HapticTier.NONE, emptyList())
        }
    }

    private fun detectThermalState(): ThermalGuardState {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                mapThermalStatus(pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE)
            } else {
                ThermalGuardState.OPTIMAL
            }
        } catch (_: Throwable) {
            ThermalGuardState.OPTIMAL
        }
    }

    private fun detectBatteryPercent(): Int {
        return try {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
        } catch (_: Throwable) {
            100
        }
    }

    private fun safeHz(minDelayUs: Int): Int {
        if (minDelayUs <= 0) return 100
        return (1_000_000 / minDelayUs).coerceIn(1, 1000)
    }

    companion object {
        fun mapThermalStatus(status: Int): ThermalGuardState {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return ThermalGuardState.OPTIMAL
            return when (status) {
                PowerManager.THERMAL_STATUS_NONE,
                PowerManager.THERMAL_STATUS_LIGHT -> ThermalGuardState.OPTIMAL
                PowerManager.THERMAL_STATUS_MODERATE -> ThermalGuardState.WARM_STEPDOWN
                PowerManager.THERMAL_STATUS_SEVERE -> ThermalGuardState.HOT_CONSERVE
                else -> ThermalGuardState.CRITICAL_MINIMAL
            }
        }
    }
}

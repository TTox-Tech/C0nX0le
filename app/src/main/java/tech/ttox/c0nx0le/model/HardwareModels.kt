/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Hardware Capability & Standardized Feature Eligibility Models
 */
package tech.ttox.c0nx0le.model

enum class FeatureDomain(val title: String, val shortCode: String) {
    ERGONOMICS("A. Touch & Ergonomics", "TOUCH"),
    MOTION_DSP("B. 6-Axis Motion & DSP", "IMU"),
    HAPTICS("C. Volumetric Haptics", "HAPTICS"),
    CONNECTIVITY("D. Transports & Emulation", "NET/BT"),
    INTELLIGENCE("E. Profiler & Telemetry", "STUDIO"),
    ACCESSIBILITY_LAB("F. Hardware, A11y & Sensor Lab", "LAB")
}

enum class RuntimePermissionType {
    BLUETOOTH_HID,
    MICROPHONE_LOCAL,
    CAMERA_LOCAL
}

sealed interface FeatureEligibility {
    data object Supported : FeatureEligibility

    data class DegradedFallback(
        val fallbackLabel: String,
        val detailMessage: String
    ) : FeatureEligibility

    data class PermissionRequired(
        val permissionType: RuntimePermissionType,
        val rationale: String
    ) : FeatureEligibility

    data class HardwareUnsupported(
        val missingHardware: String,
        val userMessage: String
    ) : FeatureEligibility
}

data class SensorCapabilityItem(
    val id: String,
    val name: String,
    val androidApi: String,
    val present: Boolean,
    val specDetail: String,
    val feasibility: String,
    val primaryUsage: String
)

data class DeviceCapabilityReport(
    val manufacturer: String,
    val model: String,
    val androidSdkInt: Int,
    val displayRefreshHz: Int,
    val hasGyroscope: Boolean,
    val hasAccelerometer: Boolean,
    val hasLinearAcceleration: Boolean,
    val hasGameRotationVector: Boolean,
    val hasMagnetometer: Boolean,
    val hasBarometer: Boolean,
    val hasProximity: Boolean,
    val hasAmbientLight: Boolean,
    val hasHingeAngleSensor: Boolean,
    val hasMicrophone: Boolean,
    val hasFrontCamera: Boolean,
    val hasBluetoothHidHardware: Boolean,
    val hasWifiLowLatencyApi: Boolean,
    val vibratorCount: Int,
    val hapticTier: HapticTier,
    val supportedHapticPrimitives: List<String>,
    val thermalGuardState: ThermalGuardState,
    val batteryPercent: Int,
    val sensorInventory: List<SensorCapabilityItem>,
    val compatibilityScorePercent: Int
)

data class FeatureDescriptor(
    val number: Int,
    val key: String,
    val title: String,
    val summary: String,
    val researchBasis: String,
    val domain: FeatureDomain,
    val isExperimental: Boolean = false,
    val isAccessibility: Boolean = false,
    val eligibility: FeatureEligibility
)

data class DiscoveredHost(
    val name: String,
    val host: String,
    val port: Int,
    val protocol: String
)

data class LiveSensorReadings(
    val rawGyroX: Float = 0f,
    val rawGyroY: Float = 0f,
    val rawGyroZ: Float = 0f,
    val filteredGyroX: Float = 0f,
    val filteredGyroY: Float = 0f,
    val filteredGyroZ: Float = 0f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val yawDeg: Float = 0f,
    val rawPitchDeg: Float = 0f,
    val rawRollDeg: Float = 0f,
    val rawYawDeg: Float = 0f,
    val zeroPitchDeg: Float = 0f,
    val zeroRollDeg: Float = 0f,
    val zeroYawDeg: Float = 0f,
    val horizonZeroed: Boolean = false,
    val calibratingGyro: Boolean = false,
    val gyroCalibrationProgress: Float = 0f,
    val pressureHpa: Float = 1013.25f,
    val pressureDeltaHpa: Float = 0f,
    val magneticDeltaUt: Float = 0f,
    val proximityNear: Boolean = false,
    val ambientLux: Float = 180f,
    val hingeAngleDeg: Float = 180f,
    val breathRmsNormalized: Float = 0f,
    val rearTapCount: Int = 0,
    val gyroCalibrated: Boolean = false,
    val baroSealVerified: Boolean = false,
    val thermalGuardState: ThermalGuardState = ThermalGuardState.OPTIMAL
)

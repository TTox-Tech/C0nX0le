/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Hardware-Aware Esports PC Gamepad
 */
package tech.ttox.c0nx0le.model

import kotlinx.serialization.Serializable

@Serializable
enum class ControllerSkin(val displayName: String, val badge: String) {
    TACTICAL_CARBON("Tactical Carbon", "CARBON"),
    XBOX_VELOCITY("X-Style Velocity", "X-INPUT"),
    PLAYSTATION_PULSE("P-Style Pulse", "DUALSENSE"),
    OLED_STEALTH("OLED Stealth", "OLED"),
    HIGH_CONTRAST_A11Y("High-Contrast A11y", "WCAG AAA")
}

@Serializable
enum class EmulationTarget(val displayName: String, val shortCode: String) {
    XBOX_XINPUT("PC Xbox (XInput)", "XINPUT"),
    DUALSENSE_PS("PC DualSense / DS4", "DS5"),
    BLUETOOTH_HID("Bluetooth HID Gamepad", "BT-HID")
}

@Serializable
enum class TransportMode(val displayName: String, val shortCode: String) {
    WIFI_UDP("Wi-Fi UDP + HMAC", "UDP"),
    USB_BRIDGE("USB Wired Bridge", "USB"),
    DSU_CEMUHOOK("Cemuhook DSU Motion", "DSU"),
    BLUETOOTH_HID("Bluetooth Classic HID", "BT")
}

@Serializable
enum class ResponseCurve(val displayName: String) {
    LINEAR("Linear"),
    EXPONENTIAL("Exponential"),
    S_CURVE("Precision S-Curve"),
    DUAL_ZONE("Esports Dual-Zone")
}

@Serializable
enum class GyroActivationMode(val displayName: String) {
    ALWAYS_ON("Always On"),
    TRIGGER_L2("Trigger-Gated (L2 ADS)"),
    STICK_TOUCH("Right-Stick Touch"),
    RATCHET_TOGGLE("Ratchet Button")
}

@Serializable
enum class HandednessMode(val displayName: String, val shortCode: String) {
    RIGHT_HANDED("Right-Handed", "RIGHT"),
    LEFT_HANDED("Left-Handed (Southpaw)", "LEFT")
}

enum class HapticTier(val label: String) {
    DUAL_LRA_STEREO("HD Stereo Dual-LRA"),
    HD_PRIMITIVES("HD LRA Primitives"),
    AMPLITUDE_CONTROL("Variable Amplitude"),
    LEGACY_ERM("Legacy Vibration"),
    NONE("No Haptic Motor")
}

enum class ThermalGuardState(val label: String, val hapticScale: Float, val hudFpsCap: Int) {
    OPTIMAL("Thermal Optimal", 1.0f, 120),
    WARM_STEPDOWN("Warm — HUD Eco", 0.8f, 90),
    HOT_CONSERVE("Hot — Haptic Throttled", 0.45f, 60),
    CRITICAL_MINIMAL("Critical — Safe Mode", 0.0f, 30)
}

object ControllerButtons {
    const val SOUTH = 1 shl 0      // A / Cross
    const val EAST = 1 shl 1       // B / Circle
    const val WEST = 1 shl 2       // X / Square
    const val NORTH = 1 shl 3      // Y / Triangle
    const val L1 = 1 shl 4         // LB / L1
    const val R1 = 1 shl 5         // RB / R1
    const val L3 = 1 shl 6
    const val R3 = 1 shl 7
    const val START = 1 shl 8      // Menu / Options
    const val SELECT = 1 shl 9     // View / Create
    const val GUIDE = 1 shl 10     // Home / PS
    const val DPAD_UP = 1 shl 11
    const val DPAD_DOWN = 1 shl 12
    const val DPAD_LEFT = 1 shl 13
    const val DPAD_RIGHT = 1 shl 14
    const val L4_PADDLE = 1 shl 15 // Rear-Tap / Virtual Back Paddle Left
    const val R4_PADDLE = 1 shl 16 // Rear-Tap / Virtual Back Paddle Right
    const val TOUCHPAD_CLICK = 1 shl 17
}

data class ControllerSnapshot(
    val buttonsMask: Int = 0,
    val leftX: Float = 0f,
    val leftY: Float = 0f,
    val rightX: Float = 0f,
    val rightY: Float = 0f,
    val leftTrigger: Float = 0f,
    val rightTrigger: Float = 0f,
    val gyroPitchRadS: Float = 0f,
    val gyroYawRadS: Float = 0f,
    val gyroRollRadS: Float = 0f,
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 9.81f,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val yawDeg: Float = 0f,
    val touchpadX: Float = 0.5f,
    val touchpadY: Float = 0.5f,
    val touchpadActive: Boolean = false,
    val hingeAngleDeg: Float = 180f,
    val sequenceId: Int = 0,
    val timestampMicros: Long = 0L
)

@Serializable
data class ControlPlacement(
    val id: String,
    val label: String,
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float = 1.0f,
    val opacity: Float = 0.92f,
    val visible: Boolean = true
)

@Serializable
data class MacroBinding(
    val id: String,
    val name: String,
    val buttonMasks: List<Int>,
    val stepDelayMs: Int = 45,
    val turboEnabled: Boolean = false,
    val turboRateHz: Int = 12
)

@Serializable
data class LayoutProfile(
    val id: String,
    val name: String,
    val genre: String,
    val skin: ControllerSkin = ControllerSkin.TACTICAL_CARBON,
    val emulationTarget: EmulationTarget = EmulationTarget.XBOX_XINPUT,
    val floatingSticks: Boolean = true,
    val ffittsHitExpansion: Boolean = true,
    val stickDeadzone: Float = 0.08f,
    val outerDeadzone: Float = 0.96f,
    val responseCurve: ResponseCurve = ResponseCurve.DUAL_ZONE,
    val curveExponent: Float = 1.65f,
    val gyroEnabled: Boolean = true,
    val gyroSensitivity: Float = 1.35f,
    val gyroActivationMode: GyroActivationMode = GyroActivationMode.TRIGGER_L2,
    val flickStickEnabled: Boolean = false,
    val oneEuroMinCutoff: Float = 1.2f,
    val oneEuroBeta: Float = 0.04f,
    val tiltSteeringEnabled: Boolean = false,
    val tiltSteeringMaxDeg: Float = 45f,
    val rearTapPaddlesEnabled: Boolean = true,
    val shakeToReloadEnabled: Boolean = false,
    val dualStageTriggersEnabled: Boolean = true,
    val boundaryDetentsEnabled: Boolean = true,
    val volumeKeysAsBumpers: Boolean = true,
    val oledBurnInShift: Boolean = true,
    val proximityHoverEnabled: Boolean = false,
    val ambientAutoContrast: Boolean = true,
    val stickyTriggerLatchA11y: Boolean = false,
    val oneHandedMode: Boolean = false,
    val baroSqueezeEnabled: Boolean = false,
    val magTriggerEnabled: Boolean = false,
    val breathSwitchEnabled: Boolean = false,
    val voiceMacroEnabled: Boolean = false,
    val headTrackLabEnabled: Boolean = false,
    val hapticStrength: Float = 0.85f,
    val useCustomPlacements: Boolean = false,
    val handedness: HandednessMode = HandednessMode.RIGHT_HANDED,
    val invertLeftY: Boolean = false,
    val invertRightY: Boolean = false,
    val invertGyroPitch: Boolean = false,
    val invertGyroYaw: Boolean = false,
    val invertGyroRoll: Boolean = false,
    val invertTiltSteering: Boolean = false,
    val mouseSensitivity: Float = 1.55f,
    val paddleL4Mapping: Int = ControllerButtons.L4_PADDLE,
    val paddleR4Mapping: Int = ControllerButtons.R4_PADDLE,
    val volumeUpMapping: Int = ControllerButtons.L1,
    val volumeDownMapping: Int = ControllerButtons.R1,
    val placements: List<ControlPlacement> = defaultPlacements(),
    val macros: List<MacroBinding> = defaultMacros()
) {
    companion object {
        val remappableTargets: List<Pair<Int, String>> = listOf(
            ControllerButtons.SOUTH to "A / ✕",
            ControllerButtons.EAST to "B / ○",
            ControllerButtons.WEST to "X / □",
            ControllerButtons.NORTH to "Y / △",
            ControllerButtons.L1 to "L1 / LB",
            ControllerButtons.R1 to "R1 / RB",
            ControllerButtons.L3 to "L3 Click",
            ControllerButtons.R3 to "R3 Click",
            ControllerButtons.L4_PADDLE to "L4 Native",
            ControllerButtons.R4_PADDLE to "R4 Native",
            ControllerButtons.SELECT to "View / Crt",
            ControllerButtons.START to "Menu / Opt"
        )

        fun labelForButtonFlag(flag: Int): String =
            remappableTargets.firstOrNull { it.first == flag }?.second ?: "BTN"

        fun defaultPlacements(): List<ControlPlacement> = listOf(
            ControlPlacement("left_stick", "L-Stick", 0.17f, 0.62f, 1.0f),
            ControlPlacement("right_stick", "R-Stick", 0.67f, 0.72f, 0.95f),
            ControlPlacement("dpad", "D-Pad", 0.31f, 0.74f, 0.92f),
            ControlPlacement("face_cluster", "Face Buttons", 0.83f, 0.56f, 1.0f),
            ControlPlacement("l_trigger", "L1 / L2", 0.14f, 0.22f, 1.0f),
            ControlPlacement("r_trigger", "R1 / R2", 0.86f, 0.22f, 1.0f),
            ControlPlacement("touchpad", "Touchpad", 0.50f, 0.30f, 1.0f),
            ControlPlacement("paddles", "L4 / R4 Paddles", 0.50f, 0.78f, 0.95f)
        )

        fun defaultMacros(): List<MacroBinding> = listOf(
            MacroBinding(
                id = "macro_drop_shot",
                name = "Quick Slide Cancel",
                buttonMasks = listOf(ControllerButtons.EAST, ControllerButtons.SOUTH),
                stepDelayMs = 40
            ),
            MacroBinding(
                id = "macro_rapid_fire",
                name = "Turbo Burst (12 Hz)",
                buttonMasks = listOf(ControllerButtons.R1),
                stepDelayMs = 83,
                turboEnabled = true,
                turboRateHz = 12
            )
        )
    }
}

data class ParsedPairingUri(
    val host: String,
    val port: Int,
    val pin: String
)

object PairingUriCodec {
    /**
     * Parses `c0nx0le://<host>:<port>?pin=<6digits>` or `<host>:<port>:<pin>` quick-pair strings.
     */
    fun parse(raw: String): ParsedPairingUri? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return try {
            if (trimmed.startsWith("c0nx0le://", ignoreCase = true)) {
                val body = trimmed.substringAfter("://")
                val hostPort = body.substringBefore("?")
                val query = body.substringAfter("?", "")
                val host = hostPort.substringBefore(":").trim()
                val port = hostPort.substringAfter(":", "55100").toIntOrNull()?.coerceIn(1024, 65535) ?: 55100
                val pin = query.split("&")
                    .mapNotNull { part ->
                        val kv = part.split("=", limit = 2)
                        if (kv.size == 2 && kv[0].equals("pin", ignoreCase = true)) kv[1] else null
                    }
                    .firstOrNull()
                    ?.filter { it.isDigit() }
                    ?.take(6)
                    .orEmpty()
                if (host.isBlank() || pin.length < 4) null else ParsedPairingUri(host, port, pin)
            } else {
                val parts = trimmed.split(":")
                if (parts.size == 3) {
                    val host = parts[0].trim()
                    val port = parts[1].toIntOrNull()?.coerceIn(1024, 65535) ?: return null
                    val pin = parts[2].filter { it.isDigit() }.take(6)
                    if (host.isBlank() || pin.length < 4) null else ParsedPairingUri(host, port, pin)
                } else null
            }
        } catch (_: Throwable) {
            null
        }
    }
}

data class TelemetryStats(
    val connected: Boolean = false,
    val activeTransport: TransportMode = TransportMode.WIFI_UDP,
    val targetAddress: String = "192.168.1.100",
    val targetPort: Int = 55100,
    val dsuServerRunning: Boolean = false,
    val btHidRegistered: Boolean = false,
    val pairedHostName: String = "Not Paired",
    val rttMs: Float = 0f,
    val jitterMs: Float = 0f,
    val pollingHz: Int = 0,
    val packetsSent: Long = 0L,
    val packetsDropped: Long = 0L,
    val wifiLowLatencyLocked: Boolean = false,
    val rttHistory: List<Float> = emptyList(),
    val rawGyroHistory: List<Float> = emptyList(),
    val filteredGyroHistory: List<Float> = emptyList()
)

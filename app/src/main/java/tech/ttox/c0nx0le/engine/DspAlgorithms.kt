/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Peer-Reviewed HCI, Signal Processing & Sensor Classifiers
 */
package tech.ttox.c0nx0le.engine

import tech.ttox.c0nx0le.model.ResponseCurve
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 1 Euro Filter (Casiez, Roussel & Vogel, ACM CHI 2012).
 * Adaptive speed-based low-pass filter removing 8-12 Hz physiological hand tremor
 * at rest while eliminating lag during high-velocity aiming flicks.
 */
class OneEuroFilter(
    var minCutoff: Float = 1.2f,
    var beta: Float = 0.04f,
    var dCutoff: Float = 1.0f
) {
    private var prevValue: Float = 0f
    private var prevDerivative: Float = 0f
    private var prevTimestampSec: Double = Double.NaN

    fun filter(value: Float, timestampSec: Double): Float {
        if (prevTimestampSec.isNaN()) {
            prevTimestampSec = timestampSec
            prevValue = value
            prevDerivative = 0f
            return value
        }
        val dt = (timestampSec - prevTimestampSec).coerceIn(1e-4, 0.25).toFloat()
        prevTimestampSec = timestampSec

        val rawDerivative = (value - prevValue) / dt
        val alphaD = computeAlpha(dCutoff, dt)
        val filteredDerivative = lerp(prevDerivative, rawDerivative, alphaD)
        prevDerivative = filteredDerivative

        val dynamicCutoff = minCutoff + beta * abs(filteredDerivative)
        val alpha = computeAlpha(dynamicCutoff, dt)
        val filteredValue = lerp(prevValue, value, alpha)
        prevValue = filteredValue
        return filteredValue
    }

    fun reset() {
        prevTimestampSec = Double.NaN
        prevValue = 0f
        prevDerivative = 0f
    }

    private fun computeAlpha(cutoffHz: Float, dtSec: Float): Float {
        val tau = 1.0f / (2.0f * PI.toFloat() * cutoffHz.coerceAtLeast(0.01f))
        return 1.0f / (1.0f + tau / dtSec)
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}

/**
 * Elliptical Anti-Deadzone & Response Curves (Accot-Zhai Steering Law).
 */
object StickCurveMath {

    fun shapeAxis(
        rawX: Float,
        rawY: Float,
        innerDeadzone: Float,
        outerDeadzone: Float,
        curve: ResponseCurve,
        exponent: Float = 1.65f
    ): Pair<Float, Float> {
        val mag = hypot(rawX.toDouble(), rawY.toDouble()).toFloat()
        val inner = innerDeadzone.coerceIn(0f, 0.45f)
        val outer = outerDeadzone.coerceIn(inner + 0.1f, 1.0f)

        if (mag <= inner || mag == 0f) return 0f to 0f

        val normalized = ((mag - inner) / (outer - inner)).coerceIn(0f, 1f)
        val curved = applyCurve(normalized, curve, exponent)
        val nx = (rawX / mag) * curved
        val ny = (rawY / mag) * curved
        return nx.coerceIn(-1f, 1f) to ny.coerceIn(-1f, 1f)
    }

    fun applyCurve(input: Float, curve: ResponseCurve, exponent: Float = 1.65f): Float {
        val x = input.coerceIn(0f, 1f)
        return when (curve) {
            ResponseCurve.LINEAR -> x
            ResponseCurve.EXPONENTIAL -> x.pow(exponent.coerceIn(1.0f, 3.5f))
            ResponseCurve.S_CURVE -> {
                // Smooth Hermite-blended S-curve: micro precision center + controlled edge
                val s = x * x * (3f - 2f * x)
                (0.75f * s + 0.25f * x).coerceIn(0f, 1f)
            }
            ResponseCurve.DUAL_ZONE -> {
                // Esports Dual-Zone: fine 0..0.72 aiming core + rapid outer turn acceleration
                if (x < 0.72f) {
                    (x / 0.72f) * 0.48f
                } else {
                    val outerT = (x - 0.72f) / 0.28f
                    0.48f + (outerT.pow(1.4f)) * 0.52f
                }
            }
        }
    }
}

/**
 * FFitts Law Adaptive Touch Hitbox Calculator (Bi, Li & Zhai, ACM CHI 2013).
 * Models dual-distribution finger-touch ambiguity on glass to expand invisible hit radii.
 */
object FFittsHitboxCalculator {
    fun effectiveHitRadiusPx(
        visualRadiusPx: Float,
        touchMajorPx: Float,
        ffittsEnabled: Boolean
    ): Float {
        if (!ffittsEnabled) return visualRadiusPx
        val clampedContact = touchMajorPx.coerceIn(0f, visualRadiusPx * 1.4f)
        // Finger-pad ambiguity variance contribution (~0.28 * contact diameter)
        val ambiguityBonus = clampedContact * 0.28f
        return (visualRadiusPx + ambiguityBonus).coerceAtMost(visualRadiusPx * 1.42f)
    }
}

/**
 * Flick Stick Processor (Jibb Smart).
 * Maps right-stick polar angle to instantaneous 360-degree yaw snaps while freeing gyro for micro-aim.
 */
class FlickStickProcessor(
    private val engageThreshold: Float = 0.72f
) {
    private var engaged: Boolean = false
    private var lastAngleRad: Float = 0f

    /**
     * Returns delta yaw in degrees for the current frame.
     * Pushing straight down produces an instantaneous ~180 degree snap.
     */
    fun process(stickX: Float, stickY: Float): Float {
        val mag = hypot(stickX.toDouble(), stickY.toDouble()).toFloat()
        if (mag < engageThreshold * 0.75f) {
            engaged = false
            return 0f
        }
        // Up on screen is negative Y; forward = 0 rad, right = +PI/2, down = +/-PI
        val angle = atan2(stickX.toDouble(), (-stickY).toDouble()).toFloat()
        return if (!engaged && mag >= engageThreshold) {
            engaged = true
            lastAngleRad = angle
            Math.toDegrees(angle.toDouble()).toFloat()
        } else if (engaged) {
            var delta = angle - lastAngleRad
            while (delta > PI.toFloat()) delta -= (2.0 * PI).toFloat()
            while (delta < -PI.toFloat()) delta += (2.0 * PI).toFloat()
            lastAngleRad = angle
            Math.toDegrees(delta.toDouble()).toFloat()
        } else {
            0f
        }
    }

    fun reset() {
        engaged = false
        lastAngleRad = 0f
    }
}

/**
 * GripSense Inertial Rear-Tap Classifier (Goel, Wobbrock & Patel, ACM UIST 2012).
 * Detects sharp Z-axis chassis impulses as virtual L4/R4 back paddles while rejecting rumble.
 */
class GripSenseBackTapDetector(
    private val impulseThresholdMs2: Float = 4.6f,
    private val debounceMs: Long = 160L,
    private val rumbleLockoutMs: Long = 120L
) {
    private var filteredZ: Float = 0f
    private var lastTapTimeMs: Long = -1000L
    private var lastRumbleTimeMs: Long = -1000L

    fun notifyHapticRumble(nowMs: Long) {
        lastRumbleTimeMs = nowMs
    }

    /**
     * Returns: 0 = none, 1 = Left Back Paddle (L4), 2 = Right Back Paddle (R4)
     */
    fun processLinearAccel(ax: Float, ay: Float, az: Float, nowMs: Long): Int {
        val highPassZ = az - filteredZ
        filteredZ += 0.25f * highPassZ

        if (nowMs - lastRumbleTimeMs < rumbleLockoutMs) return 0
        if (nowMs - lastTapTimeMs < debounceMs) return 0

        val planarNoise = hypot(ax.toDouble(), ay.toDouble()).toFloat()
        // Reject broad shaking; select crisp perpendicular rear chassis tap
        if (abs(highPassZ) >= impulseThresholdMs2 && abs(highPassZ) > planarNoise * 1.15f) {
            lastTapTimeMs = nowMs
            // Positive lateral lean or right-side impulse maps to R4, else L4
            return if (ax >= 0f) 2 else 1
        }
        return 0
    }
}

/**
 * BaroTouch IP68 Sealed-Chassis Squeeze Detector (Google Research / BaroTouch).
 * Detects internal atmospheric air-pressure spikes (>0.28 hPa) on waterproof devices.
 */
class BaroTouchSqueezeDetector(
    private val triggerDeltaHpa: Float = 0.28f,
    private val releaseDeltaHpa: Float = 0.12f
) {
    private var baselineHpa: Float = Float.NaN
    private var active: Boolean = false

    fun process(pressureHpa: Float): Pair<Boolean, Float> {
        if (baselineHpa.isNaN()) {
            baselineHpa = pressureHpa
            return false to 0f
        }
        val delta = pressureHpa - baselineHpa
        // Slow baseline tracking when not squeezed to compensate weather/elevation drift
        if (!active && abs(delta) < triggerDeltaHpa) {
            baselineHpa += delta * 0.04f
        }
        if (!active && delta >= triggerDeltaHpa) {
            active = true
        } else if (active && delta <= releaseDeltaHpa) {
            active = false
        }
        return active to delta
    }

    fun reset() {
        baselineHpa = Float.NaN
        active = false
    }
}

/**
 * MagGetz Passive Magnetic Trigger Detector (Hwang, Ahn & Wohn, ACM UIST 2013).
 * Tracks calibrated magnetic field magnitude shifts from unpowered clip-on magnets or rings.
 */
class MagGetzTriggerDetector(
    private val triggerDeltaUt: Float = 38f,
    private val releaseDeltaUt: Float = 20f
) {
    private var baselineUt: Float = Float.NaN
    private var active: Boolean = false

    fun zeroBaseline(bx: Float, by: Float, bz: Float) {
        baselineUt = sqrt(bx * bx + by * by + bz * bz)
        active = false
    }

    fun process(bx: Float, by: Float, bz: Float): Pair<Boolean, Float> {
        val mag = sqrt(bx * bx + by * by + bz * bz)
        if (baselineUt.isNaN()) {
            baselineUt = mag
            return false to 0f
        }
        val delta = abs(mag - baselineUt)
        if (!active && delta >= triggerDeltaUt) {
            active = true
        } else if (active && delta <= releaseDeltaUt) {
            active = false
        }
        return active to delta
    }
}

/**
 * QuadStick-Inspired Breath-Switch Classifier (Assistive HCI).
 * Maps local microphone RMS airflow amplitude to normalized analog boost or discrete switch.
 */
class BreathSwitchClassifier(
    private val engageThreshold: Float = 0.24f,
    private val releaseThreshold: Float = 0.14f
) {
    private var smoothedRms: Float = 0f
    private var active: Boolean = false

    fun processPcmFrame(samples: ShortArray, count: Int): Pair<Boolean, Float> {
        if (count <= 0) return false to 0f
        var sumSq = 0.0
        for (i in 0 until count) {
            val s = samples[i] / 32768.0
            sumSq += s * s
        }
        val rms = sqrt(sumSq / count).toFloat().coerceIn(0f, 1f)
        // Boost low-level airflow curve for responsive puff detection
        val scaled = (rms * 3.2f).coerceIn(0f, 1f)
        smoothedRms = smoothedRms * 0.65f + scaled * 0.35f

        if (!active && smoothedRms >= engageThreshold) {
            active = true
        } else if (active && smoothedRms <= releaseThreshold) {
            active = false
        }
        return active to smoothedRms
    }

    fun reset() {
        smoothedRms = 0f
        active = false
    }
}

/**
 * Applies user-configurable gyro sensitivity and per-axis inversion (Pitch / Yaw / Roll)
 * for opposite-direction aiming or custom steering feel.
 */
object GyroTransformMath {
    fun apply(
        filteredPitchRadS: Float,
        filteredYawRadS: Float,
        filteredRollRadS: Float,
        sensitivity: Float,
        invertPitch: Boolean,
        invertYaw: Boolean,
        invertRoll: Boolean
    ): Triple<Float, Float, Float> {
        val sens = sensitivity.coerceIn(0.1f, 5.0f)
        val pSign = if (invertPitch) -1f else 1f
        val ySign = if (invertYaw) -1f else 1f
        val rSign = if (invertRoll) -1f else 1f
        return Triple(
            filteredPitchRadS * sens * pSign,
            filteredYawRadS * sens * ySign,
            filteredRollRadS * sens * rSign
        )
    }
}

/**
 * Helper converting quaternion/orientation roll angle into racing steering wheel output [-1, 1].
 */
object TiltSteeringMath {
    fun wrapAngleDeg(angleDeg: Float): Float {
        var wrapped = angleDeg % 360f
        if (wrapped > 180f) wrapped -= 360f
        if (wrapped < -180f) wrapped += 360f
        return wrapped
    }

    fun computeSteering(
        rollDeg: Float,
        maxLockDeg: Float,
        deadzoneDeg: Float = 2.5f,
        inverted: Boolean = false
    ): Float {
        val absRoll = abs(rollDeg)
        if (absRoll <= deadzoneDeg) return 0f
        val effectiveMax = maxLockDeg.coerceIn(15f, 90f)
        val norm = ((absRoll - deadzoneDeg) / (effectiveMax - deadzoneDeg)).coerceIn(0f, 1f)
        // Slight precision curve around center for straight-line stability
        val curved = norm.pow(1.25f)
        val dir = if (inverted) -sign(rollDeg) else sign(rollDeg)
        return (curved * dir).coerceIn(-1f, 1f)
    }

    fun computeQuaternionEulerDeg(q: FloatArray): Triple<Float, Float, Float> {
        // Expects rotation vector [x, y, z, w?] from TYPE_GAME_ROTATION_VECTOR
        val x = q.getOrElse(0) { 0f }
        val y = q.getOrElse(1) { 0f }
        val z = q.getOrElse(2) { 0f }
        val w = if (q.size >= 4) q[3] else sqrt((1f - x * x - y * y - z * z).coerceAtLeast(0f))

        val sinrCosp = 2.0 * (w * x + y * z)
        val cosrCosp = 1.0 - 2.0 * (x * x + y * y)
        val roll = Math.toDegrees(atan2(sinrCosp, cosrCosp)).toFloat()

        val sinp = (2.0 * (w * y - z * x)).coerceIn(-1.0, 1.0)
        val pitch = Math.toDegrees(kotlin.math.asin(sinp)).toFloat()

        val sinyCosp = 2.0 * (w * z + x * y)
        val cosyCosp = 1.0 - 2.0 * (y * y + z * z)
        val yaw = Math.toDegrees(atan2(sinyCosp, cosyCosp)).toFloat()

        return Triple(pitch, roll, yaw)
    }

    fun cosDeg(deg: Float): Float = cos(Math.toRadians(deg.toDouble())).toFloat()
    fun sinDeg(deg: Float): Float = sin(Math.toRadians(deg.toDouble())).toFloat()
}

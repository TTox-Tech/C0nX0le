/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Volumetric LRA Haptics & Force-Displacement Adaptive Trigger Engine
 */
package tech.ttox.c0nx0le.engine

import android.content.Context
import android.os.Build
import android.os.CombinedVibration
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import tech.ttox.c0nx0le.model.HapticTier
import tech.ttox.c0nx0le.model.ThermalGuardState

enum class TactileSignature {
    MECHANICAL_MICROSWITCH,
    SOFT_DOME_FACE,
    HEAVY_PADDLE_DETENT,
    BOUNDARY_TICK,
    TRIGGER_SLOPE_STEP,
    TRIGGER_WALL_SNAP
}

class VolumetricHapticEngine(
    private val context: Context,
    private val hapticTier: HapticTier,
    private val onRumbleEmitted: (Long) -> Unit = {}
) {
    private var strengthScale: Float = 0.85f
    private var thermalScale: Float = 1.0f

    fun updateScaling(userStrength: Float, thermalState: ThermalGuardState) {
        strengthScale = userStrength.coerceIn(0f, 1f)
        thermalScale = thermalState.hapticScale
    }

    fun playSignature(signature: TactileSignature, leftSide: Boolean = true) {
        val effectiveScale = (strengthScale * thermalScale).coerceIn(0f, 1f)
        if (effectiveScale <= 0.02f || hapticTier == HapticTier.NONE) return

        onRumbleEmitted(SystemClock.elapsedRealtime())

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager ?: return
                val effect = buildApi31Effect(signature, effectiveScale)
                val ids = vm.vibratorIds
                if (hapticTier == HapticTier.DUAL_LRA_STEREO && ids.size >= 2) {
                    val targetId = if (leftSide) ids[0] else ids[1]
                    val combined = CombinedVibration.startParallel()
                        .addVibrator(targetId, effect)
                        .combine()
                    vm.vibrate(combined)
                } else {
                    vm.defaultVibrator.vibrate(effect)
                }
            } else {
                @Suppress("DEPRECATION")
                val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
                val (durationMs, amp) = legacyParams(signature, effectiveScale)
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            }
        } catch (_: Throwable) {
            // Safe hardware degradation
        }
    }

    /**
     * Translates bidirectional PC Xbox/DualSense rumble packets (low-freq heavy motor + high-freq light motor)
     * into layered LRA compositions or dual-LRA stereo pulses.
     */
    fun playPcRumble(lowFreqMotor: Float, highFreqMotor: Float) {
        val effectiveScale = (strengthScale * thermalScale).coerceIn(0f, 1f)
        if (effectiveScale <= 0.02f || hapticTier == HapticTier.NONE) return
        val low = (lowFreqMotor * effectiveScale).coerceIn(0f, 1f)
        val high = (highFreqMotor * effectiveScale).coerceIn(0f, 1f)
        if (low < 0.04f && high < 0.04f) return

        onRumbleEmitted(SystemClock.elapsedRealtime())

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager ?: return
                val ids = vm.vibratorIds
                if (hapticTier == HapticTier.DUAL_LRA_STEREO && ids.size >= 2) {
                    val parallel = CombinedVibration.startParallel()
                    if (low >= 0.05f) {
                        parallel.addVibrator(
                            ids[0],
                            VibrationEffect.createOneShot(45L, (low * 255).toInt().coerceIn(1, 255))
                        )
                    }
                    if (high >= 0.05f) {
                        parallel.addVibrator(
                            ids[1],
                            VibrationEffect.createOneShot(30L, (high * 255).toInt().coerceIn(1, 255))
                        )
                    }
                    vm.vibrate(parallel.combine())
                } else if (hapticTier == HapticTier.HD_PRIMITIVES) {
                    val comp = VibrationEffect.startComposition()
                    if (low >= 0.05f) {
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, low)
                    }
                    if (high >= 0.05f) {
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_SPIN, high, 12)
                    }
                    vm.defaultVibrator.vibrate(comp.compose())
                } else {
                    val amp = (maxOf(low, high) * 255).toInt().coerceIn(1, 255)
                    vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(40L, amp))
                }
            } else {
                @Suppress("DEPRECATION")
                val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
                val amp = (maxOf(low, high) * 255).toInt().coerceIn(1, 255)
                vib.vibrate(VibrationEffect.createOneShot(40L, amp))
            }
        } catch (_: Throwable) {
        }
    }

    private fun buildApi31Effect(signature: TactileSignature, scale: Float): VibrationEffect {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (hapticTier == HapticTier.HD_PRIMITIVES || hapticTier == HapticTier.DUAL_LRA_STEREO)
        ) {
            return when (signature) {
                TactileSignature.MECHANICAL_MICROSWITCH -> VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.85f * scale).coerceIn(0.1f, 1f))
                    .compose()
                TactileSignature.SOFT_DOME_FACE -> VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.65f * scale).coerceIn(0.1f, 1f))
                    .compose()
                TactileSignature.HEAVY_PADDLE_DETENT -> VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (0.90f * scale).coerceIn(0.1f, 1f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.55f * scale).coerceIn(0.1f, 1f), 14)
                    .compose()
                TactileSignature.BOUNDARY_TICK -> VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.45f * scale).coerceIn(0.1f, 1f))
                    .compose()
                // Kim & Lee (UIST) Force-Displacement slope + snap trigger simulation
                TactileSignature.TRIGGER_SLOPE_STEP -> VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.52f * scale).coerceIn(0.1f, 1f))
                    .compose()
                TactileSignature.TRIGGER_WALL_SNAP -> VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (1.0f * scale).coerceIn(0.15f, 1f))
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, (0.45f * scale).coerceIn(0.1f, 1f), 8)
                    .compose()
            }
        }
        val (duration, amp) = legacyParams(signature, scale)
        return VibrationEffect.createOneShot(duration, amp)
    }

    private fun legacyParams(signature: TactileSignature, scale: Float): Pair<Long, Int> {
        val base = when (signature) {
            TactileSignature.MECHANICAL_MICROSWITCH -> 12L to 210
            TactileSignature.SOFT_DOME_FACE -> 10L to 150
            TactileSignature.HEAVY_PADDLE_DETENT -> 22L to 235
            TactileSignature.BOUNDARY_TICK -> 6L to 95
            TactileSignature.TRIGGER_SLOPE_STEP -> 8L to 115
            TactileSignature.TRIGGER_WALL_SNAP -> 18L to 250
        }
        return base.first to (base.second * scale).toInt().coerceIn(1, 255)
    }
}

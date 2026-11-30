/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — 03 // Dual-Trace Oscilloscope, Haptic Bench & 48-Feature Hardware Compatibility Matrix
 */
package tech.ttox.c0nx0le.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import tech.ttox.c0nx0le.engine.TactileSignature
import tech.ttox.c0nx0le.model.FeatureDescriptor
import tech.ttox.c0nx0le.model.FeatureDomain
import tech.ttox.c0nx0le.model.FeatureEligibility
import tech.ttox.c0nx0le.model.LayoutProfile
import tech.ttox.c0nx0le.ui.components.CarbonChassisBackdrop
import tech.ttox.c0nx0le.ui.components.EsportsSurfaceCard
import tech.ttox.c0nx0le.ui.components.FeatureCompatibilityCard
import tech.ttox.c0nx0le.ui.components.GyroAttitudeCanvas
import tech.ttox.c0nx0le.ui.components.HardwareSegmentTab
import tech.ttox.c0nx0le.ui.components.SectionEyebrow
import tech.ttox.c0nx0le.ui.components.StatusPill
import tech.ttox.c0nx0le.ui.components.TelemetrySparklineCanvas
import tech.ttox.c0nx0le.ui.theme.LocalC0nX0leColors
import tech.ttox.c0nx0le.ui.theme.rememberAdaptiveViewport
import tech.ttox.c0nx0le.viewmodel.C0nX0leViewModel

private enum class LabFilter(val label: String) {
    ALL("ALL 48"),
    READY("READY"),
    FALLBACK("FALLBACK"),
    OPT_IN("OPT-IN"),
    UNSUPPORTED("NOT COMPATIBLE")
}

@Composable
fun SensorLabScreen(viewModel: C0nX0leViewModel) {
    val report by viewModel.deviceReport.collectAsStateWithLifecycle()
    val features by viewModel.featureMatrix.collectAsStateWithLifecycle()
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val liveSensors by viewModel.sensorReadings.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val rawGyro by viewModel.gyroHistoryRaw.collectAsStateWithLifecycle()
    val filtGyro by viewModel.gyroHistoryFiltered.collectAsStateWithLifecycle()
    val ext = LocalC0nX0leColors.current

    var selectedDomain by remember { mutableStateOf<FeatureDomain?>(null) }
    var selectedCompat by remember { mutableStateOf(LabFilter.ALL) }
    var showInventoryTab by remember { mutableStateOf(false) }

    // Synchronized visual haptic test pulse
    var activeHapticLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(activeHapticLabel) {
        if (activeHapticLabel != null) {
            delay(320L)
            activeHapticLabel = null
        }
    }
    val hapticPulseBar by animateFloatAsState(
        targetValue = if (activeHapticLabel != null) 1f else 0.04f,
        animationSpec = tween(durationMillis = 140),
        label = "haptic_pulse"
    )

    val filteredFeatures = remember(features, selectedDomain, selectedCompat) {
        features.filter { feat ->
            val domainOk = selectedDomain == null || feat.domain == selectedDomain
            val compatOk = when (selectedCompat) {
                LabFilter.ALL -> true
                LabFilter.READY -> feat.eligibility is FeatureEligibility.Supported
                LabFilter.FALLBACK -> feat.eligibility is FeatureEligibility.DegradedFallback
                LabFilter.OPT_IN -> feat.eligibility is FeatureEligibility.PermissionRequired
                LabFilter.UNSUPPORTED -> feat.eligibility is FeatureEligibility.HardwareUnsupported
            }
            domainOk && compatOk
        }
    }

    CarbonChassisBackdrop(textureAlpha = 0.14f) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val vp = rememberAdaptiveViewport(maxWidth, maxHeight)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = vp.screenPadH, vertical = vp.screenPadV),
                horizontalArrangement = Arrangement.spacedBy(vp.paneGap)
            ) {
                // ── LEFT BENCH (42%): Dual-Trace Oscilloscope, Calibration & Synchronized LRA Bench ──
                EsportsSurfaceCard(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vp.cardPad),
                        verticalArrangement = Arrangement.spacedBy(vp.sectionGap)
                    ) {
                        SectionEyebrow(
                            index = "03",
                            title = "IMU OSCILLOSCOPE",
                            trailing = { StatusPill(text = "${report.compatibilityScorePercent}% HW", color = ext.readyStatus) }
                        )

                        val anyGyroInverted = profile.invertGyroPitch || profile.invertGyroYaw || profile.invertGyroRoll || profile.invertTiltSteering
                        val dispPitch = if (profile.invertGyroPitch) -liveSensors.pitchDeg else liveSensors.pitchDeg
                        val dispRoll = if (profile.invertTiltSteering || profile.invertGyroRoll) -liveSensors.rollDeg else liveSensors.rollDeg
                        val dispYaw = if (profile.invertGyroYaw) -liveSensors.yawDeg else liveSensors.yawDeg

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(vp.paneGap * 0.8f)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "P ${"%+5.1f".format(dispPitch)}°  R ${"%+5.1f".format(dispRoll)}°  Y ${"%+5.1f".format(dispYaw)}°" +
                                        if (liveSensors.horizonZeroed) "  [0°]" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (anyGyroInverted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                TelemetrySparklineCanvas(
                                    primarySeries = filtGyro,
                                    secondarySeries = rawGyro,
                                    primaryColor = if (profile.invertGyroYaw) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    secondaryColor = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(vp.scopeHeight)
                                )
                            }
                            GyroAttitudeCanvas(
                                pitchDeg = dispPitch,
                                rollDeg = dispRoll,
                                inverted = anyGyroInverted,
                                modifier = Modifier.size(vp.horizonSize)
                            )
                        }

                        if (liveSensors.calibratingGyro) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    "CALIBRATING IMU BIAS & HORIZON • ${(liveSensors.gyroCalibrationProgress * 100).toInt()}% (HOLD STILL)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(ext.recessedWell)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(liveSensors.gyroCalibrationProgress.coerceIn(0.05f, 1f))
                                            .fillMaxHeight()
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            HardwareSegmentTab(
                                label = "RE-CENTER 0°",
                                selected = liveSensors.horizonZeroed,
                                accent = MaterialTheme.colorScheme.primary,
                                onClick = { viewModel.recenterGyroHorizon() },
                                modifier = Modifier.testTag("recenter_horizon_button")
                            )
                            HardwareSegmentTab(
                                label = if (liveSensors.calibratingGyro) "ZEROING..." else if (liveSensors.gyroCalibrated) "IMU CALIBRATED" else "1.5s FULL RE-CAL",
                                selected = liveSensors.gyroCalibrated,
                                accent = ext.readyStatus,
                                onClick = { viewModel.runGyroCalibration() },
                                modifier = Modifier.testTag("calibrate_gyro_button")
                            )
                            HardwareSegmentTab(
                                label = "BARO ${"%.2f".format(liveSensors.pressureDeltaHpa)}hPa",
                                selected = liveSensors.baroSealVerified,
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = { viewModel.runBaroSealTest() },
                                modifier = Modifier.testTag("calibrate_baro_button")
                            )
                            HardwareSegmentTab(
                                label = "MAG ${"%.0f".format(liveSensors.magneticDeltaUt)}µT",
                                selected = false,
                                onClick = { viewModel.zeroMagGetzBaseline() },
                                modifier = Modifier.testTag("calibrate_mag_button")
                            )
                        }

                        // Live Gyro & Tilt Steering Axis Inversion Bench
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            HardwareSegmentTab(
                                label = "INV PITCH",
                                selected = profile.invertGyroPitch,
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = { viewModel.updateActiveProfile { it.copy(invertGyroPitch = !it.invertGyroPitch) } },
                                modifier = Modifier.testTag("lab_inv_pitch")
                            )
                            HardwareSegmentTab(
                                label = "INV YAW",
                                selected = profile.invertGyroYaw,
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = { viewModel.updateActiveProfile { it.copy(invertGyroYaw = !it.invertGyroYaw) } },
                                modifier = Modifier.testTag("lab_inv_yaw")
                            )
                            HardwareSegmentTab(
                                label = "INV ROLL",
                                selected = profile.invertGyroRoll,
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = { viewModel.updateActiveProfile { it.copy(invertGyroRoll = !it.invertGyroRoll) } },
                                modifier = Modifier.testTag("lab_inv_roll")
                            )
                            HardwareSegmentTab(
                                label = "INV TILT STEER",
                                selected = profile.invertTiltSteering,
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = { viewModel.updateActiveProfile { it.copy(invertTiltSteering = !it.invertTiltSteering) } },
                                modifier = Modifier.testTag("lab_inv_tilt_steer")
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(ext.recessedWell)
                                .border(0.8.dp, ext.bezelHairline, RoundedCornerShape(6.dp))
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "RTT ${"%.1f".format(telemetry.rttMs)}ms • ${telemetry.pollingHz}Hz • LUX ${"%.0f".format(liveSensors.ambientLux)} • HINGE ${"%.0f".format(liveSensors.hingeAngleDeg)}° • TAPS ${liveSensors.rearTapCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                    // Synchronized LRA Volumetric Haptic Bench
                    SectionEyebrow(
                        index = "04",
                        title = "LRA HAPTIC BENCH",
                        trailing = {
                            Text(
                                text = activeHapticLabel ?: report.hapticTier.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeHapticLabel != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )

                    // Synchronized visual haptic waveform pulse meter
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(ext.recessedWell)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hapticPulseBar)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        HardwareSegmentTab("MICROSWITCH", activeHapticLabel == "MICROSWITCH", {
                            activeHapticLabel = "MICROSWITCH"
                            viewModel.testHapticSignature(TactileSignature.MECHANICAL_MICROSWITCH)
                        }, Modifier.testTag("test_haptic_microswitch"))
                        HardwareSegmentTab("WALL SNAP", activeHapticLabel == "WALL SNAP", {
                            activeHapticLabel = "WALL SNAP"
                            viewModel.testHapticSignature(TactileSignature.TRIGGER_WALL_SNAP)
                        }, Modifier.testTag("test_haptic_wall"))
                        HardwareSegmentTab("PADDLE", activeHapticLabel == "PADDLE", {
                            activeHapticLabel = "PADDLE"
                            viewModel.testHapticSignature(TactileSignature.HEAVY_PADDLE_DETENT)
                        })
                        HardwareSegmentTab("STEREO RUMBLE", activeHapticLabel == "STEREO RUMBLE", {
                            activeHapticLabel = "STEREO RUMBLE"
                            viewModel.testStereoRumble()
                        }, Modifier.testTag("test_haptic_stereo"))
                    }

                    // Breath-Switch RMS Meter (100% local in memory)
                    if (profile.breathSwitchEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("BREATH-SWITCH RMS (LOCAL)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Text("${(liveSensors.breathRmsNormalized * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(ext.recessedWell)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(liveSensors.breathRmsNormalized.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                        }
                    }
                }
            }

            // ── RIGHT MATRIX PANE (58%): Executive 48-Feature Matrix / 18-Sensor Inventory ──
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HardwareSegmentTab("48 FEATURES", !showInventoryTab, { showInventoryTab = false })
                    HardwareSegmentTab("18 SENSORS", showInventoryTab, { showInventoryTab = true })
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (showInventoryTab) "${report.sensorInventory.count { it.present }}/${report.sensorInventory.size} PRESENT"
                        else "${filteredFeatures.size} SHOWN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!showInventoryTab) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        LabFilter.entries.forEach { f ->
                            HardwareSegmentTab(
                                label = f.label,
                                selected = selectedCompat == f,
                                onClick = { selectedCompat = f },
                                modifier = Modifier.testTag("compat_filter_${f.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        HardwareSegmentTab("ALL", selectedDomain == null, { selectedDomain = null })
                        FeatureDomain.entries.forEach { d ->
                            HardwareSegmentTab(
                                label = d.shortCode,
                                selected = selectedDomain == d,
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = { selectedDomain = if (selectedDomain == d) null else d }
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredFeatures, key = { it.key }) { feat ->
                            FeatureCompatibilityCard(
                                feature = feat,
                                isEnabled = resolveFeatureToggleState(feat, profile),
                                onToggle = buildFeatureToggleHandler(feat, viewModel),
                                onRequestPermission = { perm -> viewModel.requestPermissionDisclosure(perm) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(report.sensorInventory, key = { it.id }) { item ->
                            val rowShape = RoundedCornerShape(8.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .border(0.9.dp, ext.bezelHairline, rowShape)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (item.present) ext.readyStatus else MaterialTheme.colorScheme.error)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${item.androidApi}  •  ${item.specDetail}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        item.primaryUsage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = if (item.present) "DETECTED" else "ABSENT",
                                    color = if (item.present) ext.readyStatus else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

private fun resolveFeatureToggleState(feat: FeatureDescriptor, p: LayoutProfile): Boolean = when (feat.key) {
    "floating_sticks" -> p.floatingSticks
    "ffitts_expansion" -> p.ffittsHitExpansion
    "grip_analog_triggers" -> p.dualStageTriggersEnabled
    "gyro_1euro" -> p.gyroEnabled
    "flick_stick" -> p.flickStickEnabled
    "tilt_steering" -> p.tiltSteeringEnabled
    "rear_tap_paddles" -> p.rearTapPaddlesEnabled
    "shake_macros" -> p.shakeToReloadEnabled
    "dual_stage_triggers" -> p.dualStageTriggersEnabled
    "boundary_detents" -> p.boundaryDetentsEnabled
    "barotouch_squeeze" -> p.baroSqueezeEnabled
    "maggetz_trigger" -> p.magTriggerEnabled
    "proximity_hover" -> p.proximityHoverEnabled
    "ambient_auto_contrast" -> p.ambientAutoContrast
    "volume_key_bumpers" -> p.volumeKeysAsBumpers
    "breath_switch_a11y" -> p.breathSwitchEnabled
    "sticky_trigger_latch" -> p.stickyTriggerLatchA11y
    "one_handed_mode" -> p.oneHandedMode
    "oled_burnin_shift" -> p.oledBurnInShift
    else -> true
}

private fun buildFeatureToggleHandler(
    feat: FeatureDescriptor,
    vm: C0nX0leViewModel
): ((Boolean) -> Unit)? = when (feat.key) {
    "floating_sticks" -> { on -> vm.updateActiveProfile { it.copy(floatingSticks = on) } }
    "ffitts_expansion" -> { on -> vm.updateActiveProfile { it.copy(ffittsHitExpansion = on) } }
    "gyro_1euro" -> { on -> vm.updateActiveProfile { it.copy(gyroEnabled = on) } }
    "flick_stick" -> { on -> vm.updateActiveProfile { it.copy(flickStickEnabled = on) } }
    "tilt_steering" -> { on -> vm.updateActiveProfile { it.copy(tiltSteeringEnabled = on) } }
    "rear_tap_paddles" -> { on -> vm.updateActiveProfile { it.copy(rearTapPaddlesEnabled = on) } }
    "shake_macros" -> { on -> vm.updateActiveProfile { it.copy(shakeToReloadEnabled = on) } }
    "dual_stage_triggers" -> { on -> vm.updateActiveProfile { it.copy(dualStageTriggersEnabled = on) } }
    "boundary_detents" -> { on -> vm.updateActiveProfile { it.copy(boundaryDetentsEnabled = on) } }
    "barotouch_squeeze" -> { on -> vm.updateActiveProfile { it.copy(baroSqueezeEnabled = on) } }
    "maggetz_trigger" -> { on -> vm.updateActiveProfile { it.copy(magTriggerEnabled = on) } }
    "proximity_hover" -> { on -> vm.updateActiveProfile { it.copy(proximityHoverEnabled = on) } }
    "ambient_auto_contrast" -> { on -> vm.updateActiveProfile { it.copy(ambientAutoContrast = on) } }
    "volume_key_bumpers" -> { on -> vm.updateActiveProfile { it.copy(volumeKeysAsBumpers = on) } }
    "breath_switch_a11y" -> { on -> vm.updateActiveProfile { it.copy(breathSwitchEnabled = on) } }
    "sticky_trigger_latch" -> { on -> vm.updateActiveProfile { it.copy(stickyTriggerLatchA11y = on) } }
    "one_handed_mode" -> { on -> vm.updateActiveProfile { it.copy(oneHandedMode = on) } }
    "oled_burnin_shift" -> { on -> vm.updateActiveProfile { it.copy(oledBurnInShift = on) } }
    else -> null
}

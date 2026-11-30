/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — 02 // CAD Blueprint Layout Studio & Precision Curve Inspector
 */
package tech.ttox.c0nx0le.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tech.ttox.c0nx0le.model.GyroActivationMode
import tech.ttox.c0nx0le.model.HandednessMode
import tech.ttox.c0nx0le.model.ResponseCurve
import tech.ttox.c0nx0le.ui.components.CarbonChassisBackdrop
import tech.ttox.c0nx0le.ui.components.EsportsSurfaceCard
import tech.ttox.c0nx0le.ui.components.HardwareSegmentTab
import tech.ttox.c0nx0le.ui.components.HardwareTickSlider
import tech.ttox.c0nx0le.ui.components.ResponseCurveCanvas
import tech.ttox.c0nx0le.ui.components.SectionEyebrow
import tech.ttox.c0nx0le.ui.components.StatusPill
import tech.ttox.c0nx0le.ui.theme.LocalC0nX0leColors
import tech.ttox.c0nx0le.ui.theme.rememberAdaptiveViewport
import tech.ttox.c0nx0le.viewmodel.C0nX0leViewModel
import kotlin.math.roundToInt

@Composable
fun LayoutStudioScreen(viewModel: C0nX0leViewModel) {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val ext = LocalC0nX0leColors.current

    var selectedControlId by remember(profile.id) { mutableStateOf(profile.placements.firstOrNull()?.id ?: "left_stick") }
    var isDraggingNode by remember { mutableStateOf(false) }
    val selectedControl = profile.placements.firstOrNull { it.id == selectedControlId }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportActiveProfile(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importProfileFromUri(uri) }

    CarbonChassisBackdrop(textureAlpha = 0.14f) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val vp = rememberAdaptiveViewport(maxWidth, maxHeight)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = vp.screenPadH, vertical = vp.screenPadV),
                horizontalArrangement = Arrangement.spacedBy(vp.paneGap)
            ) {
                // ── LEFT PANE (58%): CAD Blueprint Drafting Canvas with Ruler Ticks & Crosshair Guides ──
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(vp.sectionGap)
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        profiles.forEach { p ->
                            HardwareSegmentTab(
                                label = p.name,
                                selected = p.id == profile.id,
                                onClick = { viewModel.selectProfile(p) },
                                modifier = Modifier.testTag("profile_chip_${p.id}")
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        HardwareSegmentTab("EXPORT", false, { exportLauncher.launch("${profile.id}_c0nx0le.json") }, Modifier.testTag("export_json_button"))
                        HardwareSegmentTab("IMPORT", false, { importLauncher.launch(arrayOf("application/json", "text/plain")) }, Modifier.testTag("import_json_button"))
                        HardwareSegmentTab("RESET", false, { viewModel.resetPlacementsToDefault() }, Modifier.testTag("reset_layout_button"))
                    }
                }

                val primaryColor = MaterialTheme.colorScheme.primary
                val cadShape = RoundedCornerShape(10.dp)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(cadShape)
                        .background(ext.recessedWell)
                        .border(1.dp, ext.bezelHairline, cadShape)
                ) {
                    val density = LocalDensity.current
                    val boxW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                    val boxH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val gridLine = ext.bezelHairline.copy(alpha = 0.55f)
                        val centerLine = primaryColor.copy(alpha = 0.28f)
                        // Subtle CAD grid
                        for (i in 1..11) {
                            val x = size.width * (i / 12f)
                            drawLine(if (i == 6) centerLine else gridLine, Offset(x, 14f), Offset(x, size.height), if (i == 6) 1.5f else 0.8f)
                        }
                        for (j in 1..5) {
                            val y = size.height * (j / 6f)
                            drawLine(if (j == 3) centerLine else gridLine, Offset(14f, y), Offset(size.width, y), if (j == 3) 1.5f else 0.8f)
                        }
                        // Top & Left precision millimeter CAD ruler ticks
                        for (t in 0..48) {
                            val tx = size.width * (t / 48f)
                            val len = if (t % 4 == 0) 10f else 5f
                            drawLine(ext.bezelHairline, Offset(tx, 0f), Offset(tx, len), 1f)
                        }
                        for (t in 0..24) {
                            val ty = size.height * (t / 24f)
                            val len = if (t % 4 == 0) 10f else 5f
                            drawLine(ext.bezelHairline, Offset(0f, ty), Offset(len, ty), 1f)
                        }

                        // Live dashed alignment crosshairs while positioning active node
                        if (selectedControl != null) {
                            val sx = selectedControl.xFraction * size.width
                            val sy = selectedControl.yFraction * size.height
                            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            val guideColor = primaryColor.copy(alpha = if (isDraggingNode) 0.72f else 0.30f)
                            drawLine(guideColor, Offset(sx, 0f), Offset(sx, size.height), 1.2f, pathEffect = dash)
                            drawLine(guideColor, Offset(0f, sy), Offset(size.width, sy), 1.2f, pathEffect = dash)
                        }
                    }

                    // Active coordinate telemetry readout badge in top-right of drafting table
                    if (selectedControl != null) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                text = "${selectedControl.label}  X:${(selectedControl.xFraction * 100).roundToInt()}  Y:${(selectedControl.yFraction * 100).roundToInt()}",
                                color = primaryColor
                            )
                        }
                    }

                    val isSouthpaw = profile.handedness == HandednessMode.LEFT_HANDED && !profile.useCustomPlacements
                    profile.placements.forEach { placement ->
                        val isSel = placement.id == selectedControlId
                        val displayX = if (isSouthpaw) (1f - placement.xFraction) else placement.xFraction
                        val chipW = (maxWidth * 0.145f).coerceIn(54.dp, 108.dp) * placement.scale
                        val chipH = (maxHeight * 0.125f).coerceIn(28.dp, 48.dp) * placement.scale
                        val chipWPx = with(density) { chipW.toPx() }
                        val chipHPx = with(density) { chipH.toPx() }
                        val offsetX = (displayX * boxW - chipWPx / 2f).roundToInt()
                        val offsetY = (placement.yFraction * boxH - chipHPx / 2f).roundToInt()

                        val nodeShape = RoundedCornerShape(6.dp)
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(offsetX, offsetY) }
                                .size(width = chipW, height = chipH)
                                .clip(nodeShape)
                                .background(
                                    if (isSel) primaryColor.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    width = if (isSel) 1.5.dp else 1.dp,
                                    color = if (isSel) primaryColor else ext.bezelHairline,
                                    shape = nodeShape
                                )
                                .pointerInput(placement.id, boxW, boxH) {
                                    detectDragGestures(
                                        onDragStart = {
                                            selectedControlId = placement.id
                                            isDraggingNode = true
                                        },
                                        onDragEnd = { isDraggingNode = false },
                                        onDragCancel = { isDraggingNode = false },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val rawX = placement.xFraction + (dragAmount.x / boxW)
                                            val rawY = placement.yFraction + (dragAmount.y / boxH)
                                            val snappedX = (rawX * 50f).roundToInt() / 50f
                                            val snappedY = (rawY * 50f).roundToInt() / 50f
                                            viewModel.updateControlPlacement(placement.id, snappedX, snappedY)
                                        }
                                    )
                                }
                                .testTag("editor_node_${placement.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = placement.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) primaryColor else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // ── RIGHT PANE (42%): Precision CAD Inspector & Response Curve Bench ──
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
                    SectionEyebrow(index = "01", title = "ERGONOMICS & HANDEDNESS")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HandednessMode.entries.forEach { mode ->
                            HardwareSegmentTab(
                                label = mode.displayName,
                                selected = profile.handedness == mode,
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = { viewModel.setHandedness(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("handedness_${mode.name.lowercase()}")
                            )
                        }
                    }

                    HardwareTickSlider(
                        label = "MOUSE TRACKPAD SENSITIVITY",
                        valueLabel = "${"%.2f".format(profile.mouseSensitivity)}x",
                        value = profile.mouseSensitivity,
                        valueRange = 0.6f..3.0f,
                        onValueChange = { viewModel.setMouseSensitivity(it) }
                    )

                    SectionEyebrow(index = "02", title = "STICK CURVE & DSP")

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        ResponseCurve.entries.forEach { curve ->
                            HardwareSegmentTab(
                                label = curve.displayName,
                                selected = profile.responseCurve == curve,
                                onClick = { viewModel.updateActiveProfile { it.copy(responseCurve = curve) } }
                            )
                        }
                    }

                    ResponseCurveCanvas(
                        curve = profile.responseCurve,
                        deadzone = profile.stickDeadzone,
                        outerDeadzone = profile.outerDeadzone,
                        exponent = profile.curveExponent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(vp.curveHeight)
                    )

                    HardwareTickSlider(
                        label = "INNER DEADZONE",
                        valueLabel = "${(profile.stickDeadzone * 100).roundToInt()}%",
                        value = profile.stickDeadzone,
                        valueRange = 0.02f..0.28f,
                        onValueChange = { dz -> viewModel.updateActiveProfile { it.copy(stickDeadzone = dz) } }
                    )

                    HardwareTickSlider(
                        label = "GYRO SENSITIVITY",
                        valueLabel = "${"%.2f".format(profile.gyroSensitivity)}x",
                        value = profile.gyroSensitivity,
                        valueRange = 0.25f..3.0f,
                        onValueChange = { s -> viewModel.updateActiveProfile { it.copy(gyroSensitivity = s) } }
                    )

                    HardwareTickSlider(
                        label = "1€ SMOOTHING β",
                        valueLabel = "${"%.3f".format(profile.oneEuroBeta)}",
                        value = profile.oneEuroBeta,
                        valueRange = 0.005f..0.15f,
                        onValueChange = { b -> viewModel.updateActiveProfile { it.copy(oneEuroBeta = b) } }
                    )

                    if (selectedControl != null) {
                        HardwareTickSlider(
                            label = "NODE SCALE (${selectedControl.label})",
                            valueLabel = "${(selectedControl.scale * 100).roundToInt()}%",
                            value = selectedControl.scale,
                            valueRange = 0.7f..1.4f,
                            onValueChange = { sc ->
                                viewModel.updateControlPlacement(selectedControl.id, selectedControl.xFraction, selectedControl.yFraction, scale = sc)
                            }
                        )
                        HardwareTickSlider(
                            label = "NODE OPACITY (${selectedControl.label})",
                            valueLabel = "${(selectedControl.opacity * 100).roundToInt()}%",
                            value = selectedControl.opacity,
                            valueRange = 0.35f..1.0f,
                            onValueChange = { op ->
                                viewModel.updateControlPlacement(selectedControl.id, selectedControl.xFraction, selectedControl.yFraction, opacity = op)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        HardwareSegmentTab(
                            label = "CUSTOM COORDS",
                            selected = profile.useCustomPlacements,
                            onClick = { viewModel.updateActiveProfile { it.copy(useCustomPlacements = !it.useCustomPlacements) } },
                            modifier = Modifier.testTag("toggle_custom_coords")
                        )
                        HardwareSegmentTab(
                            label = "FLOAT STICKS",
                            selected = profile.floatingSticks,
                            onClick = { viewModel.updateActiveProfile { it.copy(floatingSticks = !it.floatingSticks) } }
                        )
                        HardwareSegmentTab(
                            label = "INV L-Y",
                            selected = profile.invertLeftY,
                            onClick = { viewModel.updateActiveProfile { it.copy(invertLeftY = !it.invertLeftY) } }
                        )
                        HardwareSegmentTab(
                            label = "INV R-Y",
                            selected = profile.invertRightY,
                            onClick = { viewModel.updateActiveProfile { it.copy(invertRightY = !it.invertRightY) } }
                        )
                    }

                    SectionEyebrow(index = "03", title = "GYRO, STEERING & INVERSION")

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        GyroActivationMode.entries.forEach { mode ->
                            HardwareSegmentTab(
                                label = mode.displayName,
                                selected = profile.gyroActivationMode == mode,
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = { viewModel.updateActiveProfile { it.copy(gyroActivationMode = mode) } }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        HardwareSegmentTab(
                            label = "INV GYRO PITCH",
                            selected = profile.invertGyroPitch,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = { viewModel.updateActiveProfile { it.copy(invertGyroPitch = !it.invertGyroPitch) } },
                            modifier = Modifier.testTag("toggle_invert_gyro_pitch")
                        )
                        HardwareSegmentTab(
                            label = "INV GYRO YAW",
                            selected = profile.invertGyroYaw,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = { viewModel.updateActiveProfile { it.copy(invertGyroYaw = !it.invertGyroYaw) } },
                            modifier = Modifier.testTag("toggle_invert_gyro_yaw")
                        )
                        HardwareSegmentTab(
                            label = "INV GYRO ROLL",
                            selected = profile.invertGyroRoll,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = { viewModel.updateActiveProfile { it.copy(invertGyroRoll = !it.invertGyroRoll) } },
                            modifier = Modifier.testTag("toggle_invert_gyro_roll")
                        )
                        HardwareSegmentTab(
                            label = "INV TILT STEER",
                            selected = profile.invertTiltSteering,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = { viewModel.updateActiveProfile { it.copy(invertTiltSteering = !it.invertTiltSteering) } },
                            modifier = Modifier.testTag("toggle_invert_tilt_steer")
                        )
                    }

                    HardwareTickSlider(
                        label = "TILT STEERING LOCK ANGLE",
                        valueLabel = "${profile.tiltSteeringMaxDeg.roundToInt()}°",
                        value = profile.tiltSteeringMaxDeg,
                        valueRange = 20f..75f,
                        onValueChange = { deg -> viewModel.updateActiveProfile { it.copy(tiltSteeringMaxDeg = deg) } }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HardwareSegmentTab(
                            label = "RE-CENTER ZERO (0°)",
                            selected = false,
                            accent = MaterialTheme.colorScheme.primary,
                            onClick = { viewModel.recenterGyroHorizon() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_recenter_gyro_button")
                        )
                        HardwareSegmentTab(
                            label = "1.5s FULL RE-CAL",
                            selected = false,
                            accent = ext.readyStatus,
                            onClick = { viewModel.runGyroCalibration() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_full_recal_button")
                        )
                    }

                    SectionEyebrow(index = "04", title = "PADDLE & KEY REMAPPER")

                    val targets = tech.ttox.c0nx0le.model.LayoutProfile.remappableTargets
                    fun nextRemap(current: Int): Int {
                        val idx = targets.indexOfFirst { it.first == current }
                        return targets[(idx + 1) % targets.size].first
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        HardwareSegmentTab(
                            label = "L4 → ${tech.ttox.c0nx0le.model.LayoutProfile.labelForButtonFlag(profile.paddleL4Mapping)}",
                            selected = profile.paddleL4Mapping != tech.ttox.c0nx0le.model.ControllerButtons.L4_PADDLE,
                            onClick = { viewModel.updateActiveProfile { it.copy(paddleL4Mapping = nextRemap(it.paddleL4Mapping)) } },
                            modifier = Modifier.testTag("remap_l4_button")
                        )
                        HardwareSegmentTab(
                            label = "R4 → ${tech.ttox.c0nx0le.model.LayoutProfile.labelForButtonFlag(profile.paddleR4Mapping)}",
                            selected = profile.paddleR4Mapping != tech.ttox.c0nx0le.model.ControllerButtons.R4_PADDLE,
                            onClick = { viewModel.updateActiveProfile { it.copy(paddleR4Mapping = nextRemap(it.paddleR4Mapping)) } },
                            modifier = Modifier.testTag("remap_r4_button")
                        )
                        HardwareSegmentTab(
                            label = "VOL+ → ${tech.ttox.c0nx0le.model.LayoutProfile.labelForButtonFlag(profile.volumeUpMapping)}",
                            selected = profile.volumeUpMapping != tech.ttox.c0nx0le.model.ControllerButtons.L1,
                            onClick = { viewModel.updateActiveProfile { it.copy(volumeUpMapping = nextRemap(it.volumeUpMapping)) } },
                            modifier = Modifier.testTag("remap_vol_up_button")
                        )
                        HardwareSegmentTab(
                            label = "VOL- → ${tech.ttox.c0nx0le.model.LayoutProfile.labelForButtonFlag(profile.volumeDownMapping)}",
                            selected = profile.volumeDownMapping != tech.ttox.c0nx0le.model.ControllerButtons.R1,
                            onClick = { viewModel.updateActiveProfile { it.copy(volumeDownMapping = nextRemap(it.volumeDownMapping)) } },
                            modifier = Modifier.testTag("remap_vol_down_button")
                        )
                    }

                    SectionEyebrow(index = "05", title = "CUSTOM MACRO & TURBO BUILDER")

                    var draftSteps by remember { mutableStateOf(listOf(tech.ttox.c0nx0le.model.ControllerButtons.SOUTH)) }
                    var draftTurbo by remember { mutableStateOf(false) }
                    var draftDelayMs by remember { mutableStateOf(45f) }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        targets.take(8).forEach { (flag, lbl) ->
                            HardwareSegmentTab(
                                label = "+ $lbl",
                                selected = draftSteps.contains(flag),
                                onClick = {
                                    draftSteps = if (draftSteps.size >= 4) listOf(flag) else draftSteps + flag
                                }
                            )
                        }
                    }

                    val stepSummary = draftSteps.joinToString(" → ") { tech.ttox.c0nx0le.model.LayoutProfile.labelForButtonFlag(it) }
                    Text(
                        text = "SEQUENCE: $stepSummary",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    HardwareTickSlider(
                        label = if (draftTurbo) "TURBO RATE" else "STEP DELAY",
                        valueLabel = if (draftTurbo) "${(1000f / draftDelayMs.coerceAtLeast(33f)).roundToInt()} Hz" else "${draftDelayMs.roundToInt()} ms",
                        value = draftDelayMs,
                        valueRange = 33f..200f,
                        onValueChange = { draftDelayMs = it }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HardwareSegmentTab(
                            label = if (draftTurbo) "MODE: TURBO" else "MODE: COMBO",
                            selected = draftTurbo,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = { draftTurbo = !draftTurbo }
                        )
                        HardwareSegmentTab(
                            label = "CLEAR",
                            selected = false,
                            onClick = { draftSteps = listOf(tech.ttox.c0nx0le.model.ControllerButtons.SOUTH) }
                        )
                        HardwareSegmentTab(
                            label = "SAVE MACRO",
                            selected = true,
                            accent = ext.readyStatus,
                            onClick = {
                                val hz = (1000f / draftDelayMs.coerceAtLeast(33f)).roundToInt().coerceIn(2, 30)
                                val title = if (draftTurbo) "Turbo ${tech.ttox.c0nx0le.model.LayoutProfile.labelForButtonFlag(draftSteps.first())} (${hz}Hz)"
                                else stepSummary.take(18)
                                viewModel.addCustomMacro(title, draftSteps, draftDelayMs.roundToInt(), draftTurbo, hz)
                            },
                            modifier = Modifier.testTag("save_custom_macro_button")
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        profile.macros.forEach { macro ->
                            HardwareSegmentTab(
                                label = "▶ ${macro.name}",
                                selected = false,
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = { viewModel.triggerMacro(macro) }
                            )
                            HardwareSegmentTab(
                                label = "×",
                                selected = false,
                                accent = MaterialTheme.colorScheme.error,
                                onClick = { viewModel.deleteMacro(macro.id) }
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

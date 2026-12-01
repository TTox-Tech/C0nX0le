/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — 02 // Fluid Responsive CAD Blueprint Layout Studio & Tabbed Tuning Workbench
 */
package tech.ttox.c0nx0le.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tech.ttox.c0nx0le.model.ControllerButtons
import tech.ttox.c0nx0le.model.GyroActivationMode
import tech.ttox.c0nx0le.model.HandednessMode
import tech.ttox.c0nx0le.model.LayoutProfile
import tech.ttox.c0nx0le.model.ResponseCurve
import tech.ttox.c0nx0le.ui.components.AutoResizeText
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

private enum class StudioInspectorTab(val title: String) {
    ERGONOMICS("ERGONOMICS"),
    CURVES("CURVES"),
    GYRO("GYRO & TILT"),
    REMAP("REMAP & MACROS")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LayoutStudioScreen(viewModel: C0nX0leViewModel) {
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val ext = LocalC0nX0leColors.current

    var selectedControlId by remember(profile.id) {
        mutableStateOf(profile.placements.firstOrNull()?.id ?: "left_stick")
    }
    var isDraggingNode by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(StudioInspectorTab.ERGONOMICS) }
    val selectedControl = profile.placements.firstOrNull { it.id == selectedControlId }

    var draftSteps by remember { mutableStateOf(listOf(ControllerButtons.SOUTH)) }
    var draftTurbo by remember { mutableStateOf(false) }
    var draftDelayMs by remember { mutableStateOf(45f) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportActiveProfile(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importProfileFromUri(uri) }

    CarbonChassisBackdrop(textureAlpha = 0.14f) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val vp = rememberAdaptiveViewport(maxWidth, maxHeight)
            val primaryColor = MaterialTheme.colorScheme.primary

            val profileAndActionsBar: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HardwareSegmentTab(
                            label = "EXPORT JSON",
                            selected = false,
                            onClick = { exportLauncher.launch("${profile.id}_c0nx0le.json") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_json_button")
                        )
                        HardwareSegmentTab(
                            label = "IMPORT",
                            selected = false,
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_json_button")
                        )
                        HardwareSegmentTab(
                            label = "RESET",
                            selected = false,
                            accent = MaterialTheme.colorScheme.secondary,
                            onClick = { viewModel.resetPlacementsToDefault() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reset_layout_button")
                        )
                    }
                }
            }

            val cadDraftingCanvas: @Composable (Modifier) -> Unit = { canvasModifier ->
                val cadShape = RoundedCornerShape(14.dp)
                BoxWithConstraints(
                    modifier = canvasModifier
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
                        for (i in 1..11) {
                            val x = size.width * (i / 12f)
                            drawLine(if (i == 6) centerLine else gridLine, Offset(x, 14f), Offset(x, size.height), if (i == 6) 1.5f else 0.8f)
                        }
                        for (j in 1..5) {
                            val y = size.height * (j / 6f)
                            drawLine(if (j == 3) centerLine else gridLine, Offset(14f, y), Offset(size.width, y), if (j == 3) 1.5f else 0.8f)
                        }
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
                        if (selectedControl != null) {
                            val sx = selectedControl.xFraction * size.width
                            val sy = selectedControl.yFraction * size.height
                            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            val guideColor = primaryColor.copy(alpha = if (isDraggingNode) 0.72f else 0.30f)
                            drawLine(guideColor, Offset(sx, 0f), Offset(sx, size.height), 1.2f, pathEffect = dash)
                            drawLine(guideColor, Offset(0f, sy), Offset(size.width, sy), 1.2f, pathEffect = dash)
                        }
                    }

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
                        val chipW = (maxWidth * 0.16f).coerceIn(54.dp, 108.dp) * placement.scale
                        val chipH = (maxHeight * 0.15f).coerceIn(30.dp, 48.dp) * placement.scale
                        val chipWPx = with(density) { chipW.toPx() }
                        val chipHPx = with(density) { chipH.toPx() }
                        val offsetX = (displayX * boxW - chipWPx / 2f).roundToInt()
                        val offsetY = (placement.yFraction * boxH - chipHPx / 2f).roundToInt()

                        val nodeShape = RoundedCornerShape(8.dp)
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(offsetX, offsetY) }
                                .size(width = chipW, height = chipH)
                                .clip(nodeShape)
                                .background(
                                    if (isSel) primaryColor.copy(alpha = 0.24f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    width = if (isSel) 1.6.dp else 1.dp,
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
                            AutoResizeText(
                                text = placement.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSel) primaryColor else MaterialTheme.colorScheme.onSurface,
                                minFontSize = 8.sp
                            )
                        }
                    }
                }
            }

            val inspectorPanel: @Composable (Modifier) -> Unit = { panelModifier ->
                EsportsSurfaceCard(modifier = panelModifier) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (vp.useTwoPane) Modifier.fillMaxHeight().verticalScroll(rememberScrollState()) else Modifier)
                            .padding(vp.cardPad),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudioInspectorTab.entries.forEach { tab ->
                                HardwareSegmentTab(
                                    label = tab.title,
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    modifier = Modifier.testTag("studio_tab_${tab.name.lowercase()}")
                                )
                            }
                        }

                        when (activeTab) {
                            StudioInspectorTab.ERGONOMICS -> {
                                SectionEyebrow(index = "01", title = "ERGONOMICS & HANDEDNESS")

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HandednessMode.entries.forEach { mode ->
                                        HardwareSegmentTab(
                                            label = mode.displayName,
                                            selected = profile.handedness == mode,
                                            accent = MaterialTheme.colorScheme.secondary,
                                            onClick = { viewModel.setHandedness(mode) },
                                            minHeight = 48.dp,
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

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            }

                            StudioInspectorTab.CURVES -> {
                                SectionEyebrow(index = "02", title = "STICK CURVE & DSP")

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    label = "1€ SMOOTHING β",
                                    valueLabel = "${"%.3f".format(profile.oneEuroBeta)}",
                                    value = profile.oneEuroBeta,
                                    valueRange = 0.005f..0.15f,
                                    onValueChange = { b -> viewModel.updateActiveProfile { it.copy(oneEuroBeta = b) } }
                                )
                            }

                            StudioInspectorTab.GYRO -> {
                                SectionEyebrow(index = "03", title = "GYRO, STEERING & INVERSION")

                                HardwareTickSlider(
                                    label = "GYRO SENSITIVITY",
                                    valueLabel = "${"%.2f".format(profile.gyroSensitivity)}x",
                                    value = profile.gyroSensitivity,
                                    valueRange = 0.25f..3.0f,
                                    onValueChange = { s -> viewModel.updateActiveProfile { it.copy(gyroSensitivity = s) } }
                                )

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HardwareSegmentTab(
                                        label = "RE-CENTER ZERO (0°)",
                                        selected = false,
                                        accent = MaterialTheme.colorScheme.primary,
                                        onClick = { viewModel.recenterGyroHorizon() },
                                        minHeight = 48.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("studio_recenter_gyro_button")
                                    )
                                    HardwareSegmentTab(
                                        label = "1.5s FULL RE-CAL",
                                        selected = false,
                                        accent = ext.readyStatus,
                                        onClick = { viewModel.runGyroCalibration() },
                                        minHeight = 48.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("studio_full_recal_button")
                                    )
                                }
                            }

                            StudioInspectorTab.REMAP -> {
                                SectionEyebrow(index = "04", title = "PADDLE & KEY REMAPPER")

                                val targets = LayoutProfile.remappableTargets
                                fun nextRemap(current: Int): Int {
                                    val idx = targets.indexOfFirst { it.first == current }
                                    return targets[(idx + 1) % targets.size].first
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HardwareSegmentTab(
                                        label = "L4 → ${LayoutProfile.labelForButtonFlag(profile.paddleL4Mapping)}",
                                        selected = profile.paddleL4Mapping != ControllerButtons.L4_PADDLE,
                                        onClick = { viewModel.updateActiveProfile { it.copy(paddleL4Mapping = nextRemap(it.paddleL4Mapping)) } },
                                        modifier = Modifier.testTag("remap_l4_button")
                                    )
                                    HardwareSegmentTab(
                                        label = "R4 → ${LayoutProfile.labelForButtonFlag(profile.paddleR4Mapping)}",
                                        selected = profile.paddleR4Mapping != ControllerButtons.R4_PADDLE,
                                        onClick = { viewModel.updateActiveProfile { it.copy(paddleR4Mapping = nextRemap(it.paddleR4Mapping)) } },
                                        modifier = Modifier.testTag("remap_r4_button")
                                    )
                                    HardwareSegmentTab(
                                        label = "VOL+ → ${LayoutProfile.labelForButtonFlag(profile.volumeUpMapping)}",
                                        selected = profile.volumeUpMapping != ControllerButtons.L1,
                                        onClick = { viewModel.updateActiveProfile { it.copy(volumeUpMapping = nextRemap(it.volumeUpMapping)) } },
                                        modifier = Modifier.testTag("remap_vol_up_button")
                                    )
                                    HardwareSegmentTab(
                                        label = "VOL- → ${LayoutProfile.labelForButtonFlag(profile.volumeDownMapping)}",
                                        selected = profile.volumeDownMapping != ControllerButtons.R1,
                                        onClick = { viewModel.updateActiveProfile { it.copy(volumeDownMapping = nextRemap(it.volumeDownMapping)) } },
                                        modifier = Modifier.testTag("remap_vol_down_button")
                                    )
                                }

                                SectionEyebrow(index = "05", title = "CUSTOM MACRO & TURBO BUILDER")

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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

                                val stepSummary = draftSteps.joinToString(" → ") { LayoutProfile.labelForButtonFlag(it) }
                                Text(
                                    text = "SEQUENCE: $stepSummary",
                                    style = MaterialTheme.typography.labelMedium,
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HardwareSegmentTab(
                                        label = if (draftTurbo) "TURBO" else "COMBO",
                                        selected = draftTurbo,
                                        accent = MaterialTheme.colorScheme.secondary,
                                        onClick = { draftTurbo = !draftTurbo },
                                        modifier = Modifier.weight(1f)
                                    )
                                    HardwareSegmentTab(
                                        label = "CLEAR",
                                        selected = false,
                                        onClick = { draftSteps = listOf(ControllerButtons.SOUTH) },
                                        modifier = Modifier.weight(0.8f)
                                    )
                                    HardwareSegmentTab(
                                        label = "SAVE MACRO",
                                        selected = true,
                                        accent = ext.readyStatus,
                                        onClick = {
                                            val hz = (1000f / draftDelayMs.coerceAtLeast(33f)).roundToInt().coerceIn(2, 30)
                                            val title = if (draftTurbo) "Turbo ${LayoutProfile.labelForButtonFlag(draftSteps.first())} (${hz}Hz)"
                                            else stepSummary.take(18)
                                            viewModel.addCustomMacro(title, draftSteps, draftDelayMs.roundToInt(), draftTurbo, hz)
                                        },
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .testTag("save_custom_macro_button")
                                    )
                                }

                                if (profile.macros.isNotEmpty()) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        profile.macros.forEach { macro ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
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
            }

            if (vp.useTwoPane) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = vp.screenPadH, vertical = vp.screenPadV),
                    horizontalArrangement = Arrangement.spacedBy(vp.paneGap)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        profileAndActionsBar()
                        cadDraftingCanvas(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                    inspectorPanel(
                        Modifier
                            .weight(0.45f)
                            .fillMaxHeight()
                    )
                }
            } else {
                // Spacious Portrait / Compact flow: aspect-locked 16:9 CAD table on top + tabbed inspector below
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = vp.maxReadableContentWidth)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = vp.screenPadH, vertical = vp.screenPadV),
                        verticalArrangement = Arrangement.spacedBy(vp.sectionGap)
                    ) {
                        profileAndActionsBar()
                        cadDraftingCanvas(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                        inspectorPanel(Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

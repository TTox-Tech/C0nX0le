/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Percentage-Proportional Sculpted CNC Landscape Hardware Gamepad Surface
 */
package tech.ttox.c0nx0le.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import tech.ttox.c0nx0le.engine.FFittsHitboxCalculator
import tech.ttox.c0nx0le.engine.TactileSignature
import tech.ttox.c0nx0le.model.ControllerButtons
import tech.ttox.c0nx0le.model.ControllerSkin
import tech.ttox.c0nx0le.model.EmulationTarget
import tech.ttox.c0nx0le.model.HandednessMode
import tech.ttox.c0nx0le.ui.components.C0nX0leMonogramIcon
import tech.ttox.c0nx0le.ui.components.CarbonChassisBackdrop
import tech.ttox.c0nx0le.ui.components.EsportsSurfaceCard
import tech.ttox.c0nx0le.ui.components.GyroAttitudeCanvas
import tech.ttox.c0nx0le.ui.components.HardwareSegmentTab
import tech.ttox.c0nx0le.ui.components.SectionEyebrow
import tech.ttox.c0nx0le.ui.theme.LocalC0nX0leColors
import tech.ttox.c0nx0le.ui.theme.proportionalSp
import tech.ttox.c0nx0le.ui.theme.rememberAdaptiveViewport
import tech.ttox.c0nx0le.viewmodel.C0nX0leViewModel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class FaceGlyphType { NORTH, EAST, SOUTH, WEST }

@Composable
fun PlaySurfaceScreen(
    viewModel: C0nX0leViewModel,
    onOpenHub: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenSensorLab: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val report by viewModel.deviceReport.collectAsStateWithLifecycle()
    val oledShift by viewModel.oledShiftOffset.collectAsStateWithLifecycle()
    val gyroPaused by viewModel.gyroRatchetPaused.collectAsStateWithLifecycle()
    val stickyL by viewModel.stickyLeftTriggerLatched.collectAsStateWithLifecycle()
    val stickyR by viewModel.stickyRightTriggerLatched.collectAsStateWithLifecycle()
    val desktopMode by viewModel.desktopMouseMode.collectAsStateWithLifecycle()
    val liveSensors by viewModel.sensorReadings.collectAsStateWithLifecycle()
    val ext = LocalC0nX0leColors.current

    val isLeftHanded = profile.handedness == HandednessMode.LEFT_HANDED
    val anyGyroInverted = profile.invertGyroPitch || profile.invertGyroYaw || profile.invertGyroRoll || profile.invertTiltSteering
    var quickDrawerOpen by remember { mutableStateOf(false) }

    fun placementFor(id: String) = profile.placements.firstOrNull { it.id == id }

    var bootStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        delay(550L)
        bootStep = 1
        delay(650L)
        bootStep = 2
        delay(650L)
        bootStep = 3
    }

    DisposableEffect(Unit) {
        viewModel.setPlaySurfaceActive(true)
        onDispose { viewModel.setPlaySurfaceActive(false) }
    }

    val isPsStyle = profile.skin == ControllerSkin.PLAYSTATION_PULSE ||
        profile.emulationTarget == EmulationTarget.DUALSENSE_PS
    val isActivelyPlaying = snapshot.buttonsMask != 0 ||
        abs(snapshot.leftX) > 0.08f || abs(snapshot.leftY) > 0.08f ||
        abs(snapshot.rightX) > 0.08f || abs(snapshot.rightY) > 0.08f ||
        snapshot.leftTrigger > 0.08f || snapshot.rightTrigger > 0.08f

    val chromeAlpha by animateFloatAsState(
        targetValue = if (isActivelyPlaying && !quickDrawerOpen) 0.48f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "chrome_quiet"
    )
    val adaptiveAlpha = if (profile.ambientAutoContrast) 0.94f else 1.0f

    CarbonChassisBackdrop(textureAlpha = 0.28f) {
        val accent = MaterialTheme.colorScheme.primary
        val rim = ext.bezelHairline

        // Cached CNC Unibody Controller Faceplate Contour + Grip Bevels + Micro-Screw Accents
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val topY = h * 0.14f
                    val botY = h * 0.92f
                    val bodyPath = Path().apply {
                        moveTo(w * 0.03f, topY + h * 0.06f)
                        quadraticTo(w * 0.22f, topY - h * 0.03f, w * 0.50f, topY + h * 0.01f)
                        quadraticTo(w * 0.78f, topY - h * 0.03f, w * 0.97f, topY + h * 0.06f)
                        lineTo(w * 0.98f, botY - h * 0.05f)
                        quadraticTo(w * 0.85f, botY + h * 0.04f, w * 0.65f, h * 0.83f)
                        lineTo(w * 0.35f, h * 0.83f)
                        quadraticTo(w * 0.15f, botY + h * 0.04f, w * 0.02f, botY - h * 0.05f)
                        close()
                    }
                    val chassisFill = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF151A24).copy(alpha = if (ext.isOledStealth) 0.0f else 0.48f),
                            Color(0xFF0A0D13).copy(alpha = if (ext.isOledStealth) 0.0f else 0.72f)
                        )
                    )
                    val bevelStroke = Brush.horizontalGradient(
                        colors = listOf(
                            rim.copy(alpha = 0.75f),
                            accent.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.18f),
                            accent.copy(alpha = 0.28f),
                            rim.copy(alpha = 0.75f)
                        )
                    )
                    val screwRadius = (minOf(w, h) * 0.008f).coerceIn(3f, 6f)
                    val screws = listOf(
                        Offset(w * 0.365f, h * 0.20f),
                        Offset(w * 0.635f, h * 0.20f),
                        Offset(w * 0.375f, h * 0.79f),
                        Offset(w * 0.625f, h * 0.79f)
                    )
                    onDrawBehind {
                        if (!ext.isOledStealth) {
                            drawPath(bodyPath, brush = chassisFill)
                        }
                        drawPath(bodyPath, brush = bevelStroke, style = Stroke(width = 1.8f))
                        // Subtle ergonomic micro-knurled palm grip ribs along outer left & right handles
                        if (!ext.isOledStealth) {
                            for (i in 0..7) {
                                val gy = h * (0.42f + i * 0.055f)
                                drawLine(
                                    color = rim.copy(alpha = 0.45f),
                                    start = Offset(w * 0.032f, gy),
                                    end = Offset(w * 0.056f, gy + h * 0.015f),
                                    strokeWidth = 1.3f,
                                    cap = StrokeCap.Round
                                )
                                drawLine(
                                    color = rim.copy(alpha = 0.45f),
                                    start = Offset(w * 0.968f, gy),
                                    end = Offset(w * 0.944f, gy + h * 0.015f),
                                    strokeWidth = 1.3f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        drawLine(
                            color = rim.copy(alpha = 0.55f),
                            start = Offset(w * 0.36f, h * 0.83f),
                            end = Offset(w * 0.64f, h * 0.83f),
                            strokeWidth = 1.4f
                        )
                        screws.forEach { pt ->
                            drawCircle(Color(0xFF07090D), radius = screwRadius, center = pt)
                            drawCircle(rim.copy(alpha = 0.8f), radius = screwRadius, center = pt, style = Stroke(1f))
                            val d = screwRadius * 0.45f
                            drawLine(rim, pt + Offset(-d, -d), pt + Offset(d, d), 1f)
                        }
                    }
                }
        )

        // Respect physical display cutout (camera punch-hole) without wasting immersive gesture margins
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.displayCutout)
                .offset { IntOffset(oledShift.first.roundToInt(), oledShift.second.roundToInt()) }
                .alpha(adaptiveAlpha)
        ) {
            val vp = rememberAdaptiveViewport(maxWidth, maxHeight)
            val deckW = (maxWidth - vp.screenPadH * 2f).coerceAtLeast(320.dp)
            val deckH = (maxHeight - vp.screenPadV * 2f).coerceAtLeast(220.dp)
            val deck = rememberAdaptiveViewport(deckW, deckH)
            val density = LocalDensity.current

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = vp.screenPadH, vertical = vp.screenPadV),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // ── TOP SHOULDER DECK (13.8% H): [L2 16.5% | L1 10.5%]  [UTILITY STRIP]  [R1 10.5% | R2 16.5%] ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(deck.topBarHeight),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(deck.shoulderGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val lTrigP = placementFor("l_trigger")
                        val rTrigP = placementFor("r_trigger")
                        ContouredShoulderTrigger(
                            label = if (desktopMode) "SCR↑" else if (isPsStyle) "L2" else "LT",
                            value = snapshot.leftTrigger,
                            latched = stickyL,
                            isLeft = true,
                            width = deck.triggerWidth,
                            height = deck.topBarHeight,
                            modifier = Modifier
                                .alpha(lTrigP?.opacity ?: 1f)
                                .testTag("trigger_l2"),
                            onValueChanged = { v, slope, wall ->
                                if (desktopMode && slope) {
                                    viewModel.sendDesktopMouse(0, 0, 0, wheel = 2)
                                } else {
                                    viewModel.setAnalogTrigger(isLeft = true, value = v, crossedSlope = slope, crossedWall = wall)
                                }
                            }
                        )
                        AnodizedBumperBlade(
                            label = if (desktopMode) "L-CLK" else if (isPsStyle) "L1" else "LB",
                            pressed = (snapshot.buttonsMask and ControllerButtons.L1) != 0,
                            isLeft = true,
                            width = deck.bumperWidth,
                            height = deck.topBarHeight,
                            modifier = Modifier
                                .alpha(lTrigP?.opacity ?: 1f)
                                .testTag("bumper_l1"),
                            onPress = { down ->
                                if (desktopMode) {
                                    viewModel.sendDesktopMouse(if (down) 0x01 else 0x00, 0, 0)
                                } else {
                                    viewModel.setButtonState(ControllerButtons.L1, down, TactileSignature.MECHANICAL_MICROSWITCH, leftSide = true)
                                }
                            }
                        )
                    }

                    // Sleek Dynamic-Capsule Auto-Quiet CNC Hardware Utility Strip
                    val deckTextSp = deck.topBarHeight.proportionalSp(0.23f, minSp = 8.5f, maxSp = 12.5f)
                    val capsuleShape = RoundedCornerShape(50)
                    Row(
                        modifier = Modifier
                            .alpha(chromeAlpha)
                            .height(deck.topBarHeight * 0.90f)
                            .clip(capsuleShape)
                            .background(Brush.verticalGradient(listOf(Color(0xFF19202D).copy(alpha = 0.94f), Color(0xFF0C1018).copy(alpha = 0.94f))))
                            .border(0.9.dp, if (desktopMode) MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f) else ext.bezelHairline, capsuleShape)
                            .padding(horizontal = deck.pctW(0.009f).coerceIn(5.dp, 12.dp)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(deck.pctW(0.004f).coerceIn(2.dp, 6.dp))
                    ) {
                        UtilityHardwareIconKey(Icons.Default.Hub, "Hub", deck.utilityIconSize, onOpenHub, Modifier.testTag("nav_hub"))
                        UtilityHardwareIconKey(Icons.Default.Tune, "Studio", deck.utilityIconSize, onOpenStudio, Modifier.testTag("nav_studio"))

                        Row(
                            modifier = Modifier
                                .height(deck.utilityIconSize * 0.88f)
                                .clip(RoundedCornerShape(50))
                                .background(ext.recessedWell)
                                .border(0.8.dp, if (quickDrawerOpen) accent else ext.bezelHairline, RoundedCornerShape(50))
                                .clickable { quickDrawerOpen = !quickDrawerOpen }
                                .padding(horizontal = deck.pctW(0.010f).coerceIn(6.dp, 12.dp))
                                .testTag("telemetry_pill_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((deck.topBarHeight * 0.14f).coerceIn(5.dp, 8.dp))
                                    .clip(CircleShape)
                                    .background(if (telemetry.connected) ext.readyStatus else accent)
                            )
                            Text(
                                text = "DECK",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = deckTextSp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Toggle Quick Deck",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size((deck.topBarHeight * 0.32f).coerceIn(11.dp, 16.dp))
                            )
                        }

                        // 1-Tap PAD <-> FULL GLASS MOUSE Mode Switch
                        Box(
                            modifier = Modifier
                                .height(deck.utilityIconSize * 0.88f)
                                .clip(RoundedCornerShape(50))
                                .background(if (desktopMode) MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f) else ext.recessedWell)
                                .border(
                                    0.8.dp,
                                    if (desktopMode) MaterialTheme.colorScheme.secondary else ext.bezelHairline,
                                    RoundedCornerShape(50)
                                )
                                .clickable { viewModel.toggleDesktopMouseMode() }
                                .padding(horizontal = deck.pctW(0.009f).coerceIn(6.dp, 11.dp))
                                .testTag("desktop_mode_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (desktopMode) "MOUSE" else "PAD",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = deckTextSp),
                                fontWeight = FontWeight.Bold,
                                color = if (desktopMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }

                        // 1-Tap Right-Handed / Left-Handed Ergonomics Pill
                        Box(
                            modifier = Modifier
                                .height(deck.utilityIconSize * 0.88f)
                                .clip(RoundedCornerShape(50))
                                .background(if (isLeftHanded) accent.copy(alpha = 0.22f) else ext.recessedWell)
                                .border(0.8.dp, if (isLeftHanded) accent else ext.bezelHairline, RoundedCornerShape(50))
                                .clickable { viewModel.toggleHandedness() }
                                .padding(horizontal = deck.pctW(0.007f).coerceIn(5.dp, 9.dp))
                                .testTag("handedness_quick_pill"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isLeftHanded) "L-H" else "R-H",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = deckTextSp),
                                fontWeight = FontWeight.Bold,
                                color = if (isLeftHanded) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }

                        UtilityHardwareIconKey(Icons.Default.Sensors, "Sensor Lab", deck.utilityIconSize, onOpenSensorLab, Modifier.testTag("nav_lab"))
                        UtilityHardwareIconKey(Icons.Default.Info, "About TTox.Tech", deck.utilityIconSize, onOpenAbout, Modifier.testTag("nav_about"))
                    }

                    Row(
                        modifier = Modifier.fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(deck.shoulderGap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val rTrigP = placementFor("r_trigger")
                        AnodizedBumperBlade(
                            label = if (desktopMode) "R-CLK" else if (isPsStyle) "R1" else "RB",
                            pressed = (snapshot.buttonsMask and ControllerButtons.R1) != 0,
                            isLeft = false,
                            width = deck.bumperWidth,
                            height = deck.topBarHeight,
                            modifier = Modifier
                                .alpha(rTrigP?.opacity ?: 1f)
                                .testTag("bumper_r1"),
                            onPress = { down ->
                                if (desktopMode) {
                                    viewModel.sendDesktopMouse(if (down) 0x02 else 0x00, 0, 0)
                                } else {
                                    viewModel.setButtonState(ControllerButtons.R1, down, TactileSignature.MECHANICAL_MICROSWITCH, leftSide = false)
                                }
                            }
                        )
                        ContouredShoulderTrigger(
                            label = if (desktopMode) "SCR↓" else if (isPsStyle) "R2" else "RT",
                            value = snapshot.rightTrigger,
                            latched = stickyR,
                            isLeft = false,
                            width = deck.triggerWidth,
                            height = deck.topBarHeight,
                            modifier = Modifier
                                .alpha(rTrigP?.opacity ?: 1f)
                                .testTag("trigger_r2"),
                            onValueChanged = { v, slope, wall ->
                                if (desktopMode && slope) {
                                    viewModel.sendDesktopMouse(0, 0, 0, wheel = -2)
                                } else {
                                    viewModel.setAnalogTrigger(isLeft = false, value = v, crossedSlope = slope, crossedWall = wall)
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(deck.topRowGap))

                // ── MAIN ERGONOMIC LANDSCAPE FACEPLATE (84.8% H): Respects Layout Studio custom placements + scale + opacity ──
                val lsP = placementFor("left_stick")
                val rsP = placementFor("right_stick")
                val dpP = placementFor("dpad")
                val fcP = placementFor("face_cluster")
                val tpP = placementFor("touchpad")
                val pdP = placementFor("paddles")

                val leftStickSize = (deck.stickDiameter * (lsP?.scale ?: 1f)).coerceIn(88.dp, deck.mainDeckHeight * 0.78f)
                val rightStickSize = (deck.stickDiameter * (rsP?.scale ?: 1f)).coerceIn(88.dp, deck.mainDeckHeight * 0.78f)
                val dpadSize = (deck.dpadDiameter * (dpP?.scale ?: 1f)).coerceIn(84.dp, deck.mainDeckHeight * 0.72f)
                val faceSize = (deck.faceClusterDiameter * (fcP?.scale ?: 1f)).coerceIn(96.dp, deck.mainDeckHeight * 0.80f)

                val l4ShortLabel = if (profile.paddleL4Mapping == ControllerButtons.L4_PADDLE) "L4"
                else "L4·${tech.ttox.c0nx0le.model.LayoutProfile.labelForButtonFlag(profile.paddleL4Mapping).take(3)}"
                val r4ShortLabel = if (profile.paddleR4Mapping == ControllerButtons.R4_PADDLE) "R4"
                else "R4·${tech.ttox.c0nx0le.model.LayoutProfile.labelForButtonFlag(profile.paddleR4Mapping).take(3)}"

                val oledStatusText = when {
                    liveSensors.calibratingGyro -> "ZEROING IMU ${(liveSensors.gyroCalibrationProgress * 100).toInt()}%"
                    desktopMode -> "TRACKPAD ${"%.1f".format(profile.mouseSensitivity)}x • ${profile.handedness.shortCode}"
                    bootStep == 0 -> "IMU 200Hz // READY"
                    bootStep == 1 -> "${report.hapticTier.label.uppercase().take(15)} // OK"
                    bootStep == 2 -> "48 FEATURES • ${report.compatibilityScorePercent}% HW"
                    telemetry.connected -> {
                        val rttPart = if (telemetry.rttMs > 0f) " ${"%.1f".format(telemetry.rttMs)}ms" else ""
                        val tag = buildString {
                            if (isLeftHanded) append(" LH")
                            if (anyGyroInverted) append(" INV")
                        }
                        "${telemetry.activeTransport.shortCode}$rttPart • ${telemetry.pollingHz}Hz$tag"
                    }
                    else -> {
                        val tag = buildString {
                            if (isLeftHanded) append(" • LH")
                            if (anyGyroInverted) append(" • INV")
                        }
                        "C0nX0le • ${profile.skin.badge}$tag"
                    }
                }

                if (desktopMode) {
                    // ── EXPANDED FULL-SURFACE GLASS TRACKPAD DECK (~74% W × 85% H!) ──
                    ExpandedDesktopTrackpadDeck(
                        deck = deck,
                        handedness = profile.handedness,
                        mouseSensitivity = profile.mouseSensitivity,
                        connected = telemetry.connected,
                        telemetryLabel = if (telemetry.connected) "${telemetry.activeTransport.shortCode} • ${telemetry.pollingHz}Hz" else "STANDBY",
                        onMouseDelta = { dx, dy -> viewModel.sendDesktopMouse(0, dx, dy) },
                        onMouseButton = { mask -> viewModel.sendDesktopMouse(mask, 0, 0) },
                        onMouseScroll = { wheel -> viewModel.sendDesktopMouse(0, 0, 0, wheel = wheel) },
                        onKeyTap = { mod, code, lbl -> viewModel.sendDesktopKeyTap(mod, code, lbl) },
                        onSelectSensitivity = { viewModel.setMouseSensitivity(it) },
                        onToggleHandedness = { viewModel.toggleHandedness() },
                        onExitMouseMode = { viewModel.toggleDesktopMouseMode() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(deck.mainDeckHeight)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(deck.mainDeckHeight)
                    ) {
                        val fullWPx = with(density) { deckW.toPx() }
                        val fullHPx = with(density) { deck.mainDeckHeight.toPx() }
                        val wingWPx = with(density) { deck.wingWidth.toPx() }

                        // Ergonomic wing coordinates with full Right-Handed vs Left-Handed (Southpaw) mirror
                        val defaultUpperOuterX = wingWPx * deck.upperOuterXFraction
                        val defaultUpperOuterY = fullHPx * deck.upperOuterYFraction
                        val defaultLowerInnerX = wingWPx * deck.lowerInnerXFraction
                        val defaultLowerInnerY = fullHPx * deck.lowerInnerYFraction
                        val rightWingOffsetX = with(density) { (deck.wingWidth + deck.centerBayWidth).toPx() }

                        val stdLStick = if (isPsStyle) defaultLowerInnerX to defaultLowerInnerY else defaultUpperOuterX to defaultUpperOuterY
                        val stdDpad = if (isPsStyle) defaultUpperOuterX to defaultUpperOuterY else defaultLowerInnerX to defaultLowerInnerY
                        val stdRStick = (rightWingOffsetX + wingWPx * (1f - deck.lowerInnerXFraction)) to (fullHPx * deck.lowerInnerYFraction)
                        val stdFace = (rightWingOffsetX + wingWPx * (1f - deck.upperOuterXFraction)) to (fullHPx * deck.upperOuterYFraction)

                        fun mirrorIfLeftHanded(pt: Pair<Float, Float>): Pair<Float, Float> =
                            if (isLeftHanded) (fullWPx - pt.first) to pt.second else pt

                        fun resolveCenter(p: tech.ttox.c0nx0le.model.ControlPlacement?, fallback: Pair<Float, Float>): Pair<Float, Float> {
                            return if (profile.useCustomPlacements && p != null) {
                                (p.xFraction * fullWPx) to (((p.yFraction - 0.14f) / 0.86f).coerceIn(0.14f, 0.86f) * fullHPx)
                            } else mirrorIfLeftHanded(fallback)
                        }

                        val (lStickCx, lStickCy) = resolveCenter(lsP, stdLStick)
                        val (dpadCx, dpadCy) = resolveCenter(dpP, stdDpad)
                        val (rStickCx, rStickCy) = resolveCenter(rsP, stdRStick)
                        val (faceCx, faceCy) = resolveCenter(fcP, stdFace)

                        val lStickPx = with(density) { leftStickSize.toPx() }
                        val dpadPx = with(density) { dpadSize.toPx() }
                        val rStickPx = with(density) { rightStickSize.toPx() }
                        val facePx = with(density) { faceSize.toPx() }

                        // ── CENTER CONSOLE BAY ──
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(deck.centerBayWidth)
                                .fillMaxHeight()
                                .padding(horizontal = (deck.centerBayWidth * 0.03f).coerceIn(3.dp, 8.dp)),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            RecessedOledTouchpad(
                                oledTelemetryText = oledStatusText,
                                connected = telemetry.connected,
                                desktopMode = false,
                                touchX = snapshot.touchpadX,
                                touchY = snapshot.touchpadY,
                                active = snapshot.touchpadActive,
                                padHeight = deck.touchpadHeight,
                                onOledTap = { quickDrawerOpen = !quickDrawerOpen },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(deck.touchpadHeight)
                                    .alpha(tpP?.opacity ?: 1f)
                                    .testTag("center_touchpad"),
                                onTouch = { x, y, active, click -> viewModel.setTouchpad(x, y, active, click) }
                            )

                            // Center Medallion Row: [VIEW] (C0 Gyro Core) [MENU]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy((deck.centerBayWidth * 0.035f).coerceIn(4.dp, 10.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MachinedSystemPill(
                                    label = if (isPsStyle) "CRT" else "VIEW",
                                    pressed = (snapshot.buttonsMask and ControllerButtons.SELECT) != 0,
                                    pillHeight = deck.systemPillHeight,
                                    modifier = Modifier.weight(1f),
                                    onPress = { viewModel.setButtonState(ControllerButtons.SELECT, it, TactileSignature.MECHANICAL_MICROSWITCH) }
                                )

                                LiveGyroCoreMedallion(
                                    viewModel = viewModel,
                                    jewelSize = deck.medallionDiameter,
                                    inverted = anyGyroInverted,
                                    invertPitch = profile.invertGyroPitch,
                                    invertRoll = profile.invertTiltSteering || profile.invertGyroRoll,
                                    onPress = { down ->
                                        viewModel.setButtonState(ControllerButtons.GUIDE, down, TactileSignature.HEAVY_PADDLE_DETENT)
                                    }
                                )

                                MachinedSystemPill(
                                    label = if (isPsStyle) "OPT" else "MENU",
                                    pressed = (snapshot.buttonsMask and ControllerButtons.START) != 0,
                                    pillHeight = deck.systemPillHeight,
                                    modifier = Modifier.weight(1f),
                                    onPress = { viewModel.setButtonState(ControllerButtons.START, it, TactileSignature.MECHANICAL_MICROSWITCH) }
                                )
                            }

                            // Bottom Bay Row: Remappable Titanium Paddles + Quick GYR Toggle + Instant 0° Re-Center
                            val gyroSp = deck.paddleRowHeight.proportionalSp(0.26f, minSp = 8f, maxSp = 12f)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(deck.paddleRowHeight)
                                    .alpha(pdP?.opacity ?: 1f),
                                horizontalArrangement = Arrangement.spacedBy((deck.centerBayWidth * 0.024f).coerceIn(3.dp, 6.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AngledTitaniumPaddle(
                                    label = l4ShortLabel,
                                    active = (snapshot.buttonsMask and profile.paddleL4Mapping) != 0,
                                    isLeft = true,
                                    paddleHeight = deck.paddleRowHeight,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("paddle_l4"),
                                    onPress = { viewModel.setPaddlePressed(isLeft = true, pressed = it) }
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(0.62f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(
                                            when {
                                                !gyroPaused && anyGyroInverted -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
                                                !gyroPaused && profile.gyroEnabled -> accent.copy(alpha = 0.16f)
                                                else -> ext.recessedWell
                                            }
                                        )
                                        .border(
                                            0.9.dp,
                                            when {
                                                !gyroPaused && anyGyroInverted -> MaterialTheme.colorScheme.secondary
                                                !gyroPaused && profile.gyroEnabled -> accent.copy(alpha = 0.75f)
                                                else -> ext.bezelHairline
                                            },
                                            RoundedCornerShape(7.dp)
                                        )
                                        .clickable { viewModel.toggleGyroRatchetPause() }
                                        .testTag("gyro_ratchet_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (gyroPaused) "OFF" else if (anyGyroInverted) "INV" else "GYR",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = gyroSp),
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            !gyroPaused && anyGyroInverted -> MaterialTheme.colorScheme.secondary
                                            !gyroPaused && profile.gyroEnabled -> accent
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(0.54f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (liveSensors.horizonZeroed) ext.readyStatus.copy(alpha = 0.14f) else ext.recessedWell)
                                        .border(0.9.dp, if (liveSensors.horizonZeroed) ext.readyStatus.copy(alpha = 0.7f) else ext.bezelHairline, RoundedCornerShape(7.dp))
                                        .clickable { viewModel.recenterGyroHorizon() }
                                        .testTag("quick_recenter_gyro_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "0°",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = gyroSp),
                                        fontWeight = FontWeight.Bold,
                                        color = if (liveSensors.horizonZeroed) ext.readyStatus else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }

                                AngledTitaniumPaddle(
                                    label = r4ShortLabel,
                                    active = (snapshot.buttonsMask and profile.paddleR4Mapping) != 0,
                                    isLeft = false,
                                    paddleHeight = deck.paddleRowHeight,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .testTag("paddle_r4"),
                                    onPress = { viewModel.setPaddlePressed(isLeft = false, pressed = it) }
                                )
                            }
                        }

                        // ── LEFT THUMBSTICK + L3 MICRO-CLICK ──
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (lStickCx - lStickPx / 2f).coerceIn(0f, (fullWPx - lStickPx).coerceAtLeast(0f)).roundToInt(),
                                        (lStickCy - lStickPx / 2f).coerceIn(0f, (fullHPx - lStickPx).coerceAtLeast(0f)).roundToInt()
                                    )
                                }
                                .size(leftStickSize)
                                .alpha(lsP?.opacity ?: 1f)
                        ) {
                            SculptedAnodizedThumbstick(
                                collarLegend = if (profile.tiltSteeringEnabled) {
                                    if (profile.invertTiltSteering) "TILT·INV" else "TILT"
                                } else "L",
                                axisX = snapshot.leftX,
                                axisY = snapshot.leftY,
                                floating = profile.floatingSticks,
                                ffittsEnabled = profile.ffittsHitExpansion,
                                deadzone = profile.stickDeadzone,
                                stickDiameter = leftStickSize,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("left_floating_stick"),
                                onStickMoved = { x, y, rim -> viewModel.setLeftStick(x, y, rim) },
                                onDoubleTapClick = { viewModel.pulseStickClick(isLeft = true) }
                            )
                            StickClickMicroButton(
                                label = "L3",
                                pressed = (snapshot.buttonsMask and ControllerButtons.L3) != 0,
                                modifier = Modifier
                                    .align(if (isLeftHanded) Alignment.BottomEnd else Alignment.BottomStart)
                                    .testTag("btn_l3"),
                                onPress = { viewModel.setButtonState(ControllerButtons.L3, it, TactileSignature.MECHANICAL_MICROSWITCH, leftSide = true) }
                            )
                        }

                        // ── UNIFIED CNC D-PAD ──
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (dpadCx - dpadPx / 2f).coerceIn(0f, (fullWPx - dpadPx).coerceAtLeast(0f)).roundToInt(),
                                        (dpadCy - dpadPx / 2f).coerceIn(0f, (fullHPx - dpadPx).coerceAtLeast(0f)).roundToInt()
                                    )
                                }
                                .size(dpadSize)
                                .alpha(dpP?.opacity ?: 1f)
                        ) {
                            SculptedUnifiedDPad(
                                buttonsMask = snapshot.buttonsMask,
                                isPsSplitStyle = isPsStyle,
                                dpadSize = dpadSize,
                                onDirectionChanged = { flag, down ->
                                    viewModel.setButtonState(flag, down, TactileSignature.MECHANICAL_MICROSWITCH, leftSide = true)
                                }
                            )
                        }

                        // ── RIGHT THUMBSTICK + R3 MICRO-CLICK ──
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (rStickCx - rStickPx / 2f).coerceIn(0f, (fullWPx - rStickPx).coerceAtLeast(0f)).roundToInt(),
                                        (rStickCy - rStickPx / 2f).coerceIn(0f, (fullHPx - rStickPx).coerceAtLeast(0f)).roundToInt()
                                    )
                                }
                                .size(rightStickSize)
                                .alpha(rsP?.opacity ?: 1f)
                        ) {
                            SculptedAnodizedThumbstick(
                                collarLegend = if (profile.flickStickEnabled) "FLICK" else "R",
                                axisX = snapshot.rightX,
                                axisY = snapshot.rightY,
                                floating = profile.floatingSticks,
                                ffittsEnabled = profile.ffittsHitExpansion,
                                deadzone = profile.stickDeadzone,
                                stickDiameter = rightStickSize,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("right_floating_stick"),
                                onStickMoved = { x, y, rim ->
                                    val touched = hypot(x.toDouble(), y.toDouble()) > 0.01
                                    viewModel.setRightStick(x, y, touched, rim)
                                },
                                onDoubleTapClick = { viewModel.pulseStickClick(isLeft = false) }
                            )
                            StickClickMicroButton(
                                label = "R3",
                                pressed = (snapshot.buttonsMask and ControllerButtons.R3) != 0,
                                modifier = Modifier
                                    .align(if (isLeftHanded) Alignment.BottomStart else Alignment.BottomEnd)
                                    .testTag("btn_r3"),
                                onPress = { viewModel.setButtonState(ControllerButtons.R3, it, TactileSignature.MECHANICAL_MICROSWITCH, leftSide = false) }
                            )
                        }

                        // ── FACE JEWEL CLUSTER (ABXY / △ ○ ✕ □) ──
                        Box(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (faceCx - facePx / 2f).coerceIn(0f, (fullWPx - facePx).coerceAtLeast(0f)).roundToInt(),
                                        (faceCy - facePx / 2f).coerceIn(0f, (fullHPx - facePx).coerceAtLeast(0f)).roundToInt()
                                    )
                                }
                                .size(faceSize)
                                .alpha(fcP?.opacity ?: 1f)
                        ) {
                            DoubleShotJewelCluster(
                                isPsStyle = isPsStyle,
                                buttonsMask = snapshot.buttonsMask,
                                clusterSize = faceSize,
                                onButtonChanged = { flag, down ->
                                    viewModel.setButtonState(flag, down, TactileSignature.SOFT_DOME_FACE, leftSide = false)
                                }
                            )
                        }
                    }
                }
            }

            // ── SPRING SLIDE-DOWN FROSTED OBSIDIAN TACTICAL COMMAND DECK (Proportional Overlay Width) ──
            AnimatedVisibility(
                visible = quickDrawerOpen,
                enter = slideInVertically(spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f)) { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(
                        top = vp.screenPadV + deck.topBarHeight + 6.dp,
                        start = vp.pctW(0.06f),
                        end = vp.pctW(0.06f)
                    )
            ) {
                EsportsSurfaceCard(
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vp.cardPad),
                        verticalArrangement = Arrangement.spacedBy(vp.sectionGap)
                    ) {
                        SectionEyebrow(
                            index = "00",
                            title = "TACTICAL COMMAND DECK • ${profile.name.uppercase()}",
                            trailing = {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HardwareSegmentTab("RE-CENTER 0°", liveSensors.horizonZeroed, { viewModel.recenterGyroHorizon() })
                                    HardwareSegmentTab("1.5s RE-CAL", liveSensors.gyroCalibrated, { viewModel.runGyroCalibration() })
                                    HardwareSegmentTab(
                                        label = if (telemetry.connected) "DISCONNECT" else "QUICK LINK",
                                        selected = telemetry.connected,
                                        accent = if (telemetry.connected) MaterialTheme.colorScheme.error else ext.readyStatus,
                                        onClick = { viewModel.toggleConnection() }
                                    )
                                    HardwareSegmentTab("CLOSE", false, { quickDrawerOpen = false })
                                }
                            }
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ControllerSkin.entries.forEach { skin ->
                                HardwareSegmentTab(
                                    label = skin.displayName,
                                    selected = profile.skin == skin,
                                    onClick = { viewModel.switchSkin(skin) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HardwareSegmentTab(
                                label = if (isLeftHanded) "LEFT-HANDED" else "RIGHT-HANDED",
                                selected = isLeftHanded,
                                accent = MaterialTheme.colorScheme.secondary,
                                onClick = { viewModel.toggleHandedness() }
                            )
                            HardwareSegmentTab("DESKTOP MOUSE", desktopMode, {
                                viewModel.toggleDesktopMouseMode()
                            }, accent = MaterialTheme.colorScheme.secondary)
                            HardwareSegmentTab("TILT STEER", profile.tiltSteeringEnabled, {
                                viewModel.updateActiveProfile { it.copy(tiltSteeringEnabled = !it.tiltSteeringEnabled) }
                            })
                            HardwareSegmentTab("INV TILT STEER", profile.invertTiltSteering, {
                                viewModel.updateActiveProfile { it.copy(invertTiltSteering = !it.invertTiltSteering) }
                            }, accent = MaterialTheme.colorScheme.secondary)
                            HardwareSegmentTab("INV GYRO YAW", profile.invertGyroYaw, {
                                viewModel.updateActiveProfile { it.copy(invertGyroYaw = !it.invertGyroYaw) }
                            }, accent = MaterialTheme.colorScheme.secondary)
                            HardwareSegmentTab("INV GYRO PITCH", profile.invertGyroPitch, {
                                viewModel.updateActiveProfile { it.copy(invertGyroPitch = !it.invertGyroPitch) }
                            }, accent = MaterialTheme.colorScheme.secondary)
                            HardwareSegmentTab("INV GYRO ROLL", profile.invertGyroRoll, {
                                viewModel.updateActiveProfile { it.copy(invertGyroRoll = !it.invertGyroRoll) }
                            }, accent = MaterialTheme.colorScheme.secondary)
                            HardwareSegmentTab("FLICK STICK", profile.flickStickEnabled, {
                                viewModel.updateActiveProfile { it.copy(flickStickEnabled = !it.flickStickEnabled) }
                            })
                            HardwareSegmentTab("INV L-Y", profile.invertLeftY, {
                                viewModel.updateActiveProfile { it.copy(invertLeftY = !it.invertLeftY) }
                            })
                            HardwareSegmentTab("INV R-Y", profile.invertRightY, {
                                viewModel.updateActiveProfile { it.copy(invertRightY = !it.invertRightY) }
                            })
                            HardwareSegmentTab("REAR-TAP L4/R4", profile.rearTapPaddlesEnabled, {
                                viewModel.updateActiveProfile { it.copy(rearTapPaddlesEnabled = !it.rearTapPaddlesEnabled) }
                            })
                            HardwareSegmentTab("STICKY A11Y", profile.stickyTriggerLatchA11y, {
                                viewModel.updateActiveProfile { it.copy(stickyTriggerLatchA11y = !it.stickyTriggerLatchA11y) }
                            })
                            HardwareSegmentTab("VOL = L1/R1", profile.volumeKeysAsBumpers, {
                                viewModel.updateActiveProfile { it.copy(volumeKeysAsBumpers = !it.volumeKeysAsBumpers) }
                            })
                        }

                        if (profile.macros.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("MACROS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                profile.macros.forEach { macro ->
                                    HardwareSegmentTab(
                                        label = macro.name,
                                        selected = false,
                                        accent = MaterialTheme.colorScheme.secondary,
                                        onClick = { viewModel.triggerMacro(macro) },
                                        modifier = Modifier.testTag("macro_pill_${macro.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (profile.proximityHoverEnabled) {
            ProximityLockOverlay(viewModel = viewModel)
        }
    }
}

@Composable
private fun UtilityHardwareIconKey(
    icon: ImageVector,
    contentDescription: String,
    keySize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(keySize)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size((keySize * 0.52f).coerceIn(14.dp, 22.dp))
        )
    }
}

@Composable
private fun StickClickMicroButton(
    label: String,
    pressed: Boolean,
    modifier: Modifier = Modifier,
    onPress: (Boolean) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val ext = LocalC0nX0leColors.current
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(shape)
            .background(if (pressed) primary.copy(alpha = 0.34f) else Color(0xFF0E131D).copy(alpha = 0.92f))
            .border(1.1.dp, if (pressed) primary else ext.bezelHairline, shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onPress(true)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) {
                            onPress(false)
                            break
                        }
                        ch.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (pressed) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SculptedAnodizedThumbstick(
    collarLegend: String,
    axisX: Float,
    axisY: Float,
    floating: Boolean,
    ffittsEnabled: Boolean,
    deadzone: Float,
    stickDiameter: Dp,
    modifier: Modifier = Modifier,
    onStickMoved: (x: Float, y: Float, crossedRim: Boolean) -> Unit,
    onDoubleTapClick: () -> Unit = {}
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val ext = LocalC0nX0leColors.current
    var anchorOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }
    var atRim by remember { mutableStateOf(false) }
    var lastTapMs by remember { mutableStateOf(0L) }
    val legendSp = stickDiameter.proportionalSp(0.072f, minSp = 7.5f, maxSp = 12f)

    Box(
        modifier = modifier
            .pointerInput(floating, ffittsEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val nowMs = System.currentTimeMillis()
                    if (nowMs - lastTapMs in 40L..260L) {
                        onDoubleTapClick()
                        lastTapMs = 0L
                    } else {
                        lastTapMs = nowMs
                    }
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = (minOf(size.width, size.height) / 2f) * 0.78f
                    val origin = if (floating) {
                        val delta = down.position - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = dist.coerceAtMost(maxR * 0.42f)
                        if (dist > 0.01f) center + Offset(delta.x / dist * clamped, delta.y / dist * clamped) else center
                    } else center
                    anchorOffset = origin - center
                    active = true
                    atRim = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            active = false
                            atRim = false
                            anchorOffset = Offset.Zero
                            onStickMoved(0f, 0f, false)
                            break
                        }
                        val effectiveR = FFittsHitboxCalculator.effectiveHitRadiusPx(maxR, 18f, ffittsEnabled)
                        val dx = (change.position.x - origin.x) / effectiveR
                        val dy = (change.position.y - origin.y) / effectiveR
                        val mag = hypot(dx, dy)
                        val cx = if (mag > 1f) dx / mag else dx
                        val cy = if (mag > 1f) dy / mag else dy
                        val nowRim = mag >= 0.96f
                        val crossed = nowRim && !atRim
                        atRim = nowRim
                        onStickMoved(cx, cy, crossed)
                        change.consume()
                    }
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseCenter = Offset(size.width / 2f, size.height / 2f) + anchorOffset
            val outerR = size.minDimension * 0.46f
            val mag = hypot(axisX, axisY).coerceIn(0f, 1f)
            val collarStroke = (size.minDimension * 0.022f).coerceIn(2f, 4.5f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF030407), Color(0xFF0E121B), Color(0xFF1A202E)),
                    center = baseCenter,
                    radius = outerR
                ),
                radius = outerR,
                center = baseCenter
            )

            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF475569), Color(0xFF1E2534), Color(0xFF334155)),
                    start = baseCenter - Offset(outerR, outerR),
                    end = baseCenter + Offset(outerR, outerR)
                ),
                radius = outerR,
                center = baseCenter,
                style = Stroke(width = collarStroke)
            )

            for (i in 0 until 8) {
                val a = i * (PI / 4.0)
                val inner = outerR * 0.84f
                val outer = outerR * 0.94f
                drawLine(
                    color = ext.bezelHairline.copy(alpha = 0.85f),
                    start = Offset(baseCenter.x + (cos(a) * inner).toFloat(), baseCenter.y + (sin(a) * inner).toFloat()),
                    end = Offset(baseCenter.x + (cos(a) * outer).toFloat(), baseCenter.y + (sin(a) * outer).toFloat()),
                    strokeWidth = (size.minDimension * 0.011f).coerceIn(1.2f, 2.5f)
                )
            }

            if (active && mag > deadzone) {
                val angleDeg = Math.toDegrees(atan2(axisY.toDouble(), axisX.toDouble())).toFloat()
                val arcColor = if (atRim) tertiary else primary
                drawArc(
                    color = arcColor.copy(alpha = (0.35f + mag * 0.65f).coerceIn(0f, 1f)),
                    startAngle = angleDeg - 38f,
                    sweepAngle = 76f,
                    useCenter = false,
                    topLeft = Offset(baseCenter.x - outerR, baseCenter.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = if (atRim) collarStroke * 1.4f else collarStroke, cap = StrokeCap.Round)
                )
            }

            val thumbCenter = Offset(
                baseCenter.x + axisX * outerR * 0.52f,
                baseCenter.y + axisY * outerR * 0.52f
            )
            if (mag > 0.04f) {
                drawLine(
                    brush = Brush.linearGradient(listOf(Color(0xFF0A0D13), Color(0xFF3A4459)), baseCenter, thumbCenter),
                    start = baseCenter,
                    end = thumbCenter,
                    strokeWidth = outerR * 0.24f,
                    cap = StrokeCap.Round
                )
            }

            val capR = outerR * 0.48f
            val shadowShift = Offset(-axisX * capR * 0.14f + 1.5f, -axisY * capR * 0.14f + capR * 0.18f)
            drawCircle(
                color = Color.Black.copy(alpha = 0.72f),
                radius = capR * 1.04f,
                center = thumbCenter + shadowShift
            )

            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF333D52), Color(0xFF141923), Color(0xFF0B0E14)),
                    start = thumbCenter - Offset(capR, capR),
                    end = thumbCenter + Offset(capR, capR)
                ),
                radius = capR,
                center = thumbCenter
            )

            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = capR * 0.90f,
                center = thumbCenter,
                style = Stroke(width = (capR * 0.045f).coerceIn(1.2f, 2.4f))
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = capR * 0.81f,
                center = thumbCenter,
                style = Stroke(width = (capR * 0.042f).coerceIn(1.1f, 2.2f))
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0A0D14), Color(0xFF1B2231), Color(0xFF283246)),
                    center = thumbCenter + Offset(0f, capR * 0.16f),
                    radius = capR * 0.74f
                ),
                radius = capR * 0.73f,
                center = thumbCenter
            )

            drawCircle(
                color = when {
                    atRim -> tertiary
                    active -> primary.copy(alpha = 0.85f)
                    else -> Color.White.copy(alpha = 0.12f)
                },
                radius = capR * 0.96f,
                center = thumbCenter,
                style = Stroke(width = if (active) collarStroke * 0.75f else collarStroke * 0.38f)
            )
        }

        Text(
            text = collarLegend,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = legendSp),
            fontWeight = FontWeight.Bold,
            color = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.padding(bottom = (stickDiameter * 0.01f).coerceAtLeast(1.dp)),
            maxLines = 1
        )
    }
}

@Composable
private fun ContouredShoulderTrigger(
    label: String,
    value: Float,
    latched: Boolean,
    isLeft: Boolean,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    onValueChanged: (value: Float, crossedSlope: Boolean, crossedWall: Boolean) -> Unit
) {
    var prevVal by remember { mutableFloatStateOf(0f) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val ext = LocalC0nX0leColors.current

    val outerCorner = (height * 0.36f).coerceIn(12.dp, 22.dp)
    val shape = if (isLeft) {
        RoundedCornerShape(topStart = outerCorner, topEnd = 6.dp, bottomEnd = 10.dp, bottomStart = 6.dp)
    } else {
        RoundedCornerShape(topStart = 6.dp, topEnd = outerCorner, bottomEnd = 6.dp, bottomStart = 10.dp)
    }
    val wallSnapped = latched || value >= 0.82f
    val labelSp = height.proportionalSp(0.30f, minSp = 10f, maxSp = 16f)
    val pctSp = height.proportionalSp(0.22f, minSp = 8.5f, maxSp = 13f)

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF1D2432), Color(0xFF0C1018))))
            .border(
                width = if (wallSnapped) 1.5.dp else 1.dp,
                color = when {
                    wallSnapped -> secondary
                    value > 0.08f -> primary.copy(alpha = 0.85f)
                    else -> ext.bezelHairline
                },
                shape = shape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val v0 = (down.position.y / size.height.coerceAtLeast(1)).coerceIn(0.25f, 1f)
                    onValueChanged(v0, v0 >= 0.35f, v0 >= 0.82f)
                    prevVal = v0
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) {
                            onValueChanged(0f, false, false)
                            prevVal = 0f
                            break
                        }
                        val v = (ch.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val slope = prevVal < 0.35f && v >= 0.35f
                        val wall = prevVal < 0.82f && v >= 0.82f
                        onValueChanged(v, slope, wall)
                        prevVal = v
                        ch.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = Color.White.copy(alpha = 0.16f),
                start = Offset(size.width * 0.09f, 1.5f),
                end = Offset(size.width * 0.91f, 1.5f),
                strokeWidth = 1.4f
            )
            val padX = size.width * 0.09f
            val railW = size.width - padX * 2f
            val railH = (size.height * 0.10f).coerceIn(3.5f, 6f)
            val railY = size.height - railH - size.height * 0.11f
            drawRoundRect(
                color = Color(0xFF06080B),
                topLeft = Offset(padX, railY),
                size = Size(railW, railH),
                cornerRadius = CornerRadius(railH / 2f, railH / 2f)
            )
            if (value > 0.01f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        if (wallSnapped) listOf(primary, secondary, tertiary) else listOf(primary.copy(alpha = 0.7f), primary)
                    ),
                    topLeft = Offset(padX, railY),
                    size = Size(railW * value.coerceIn(0f, 1f), railH),
                    cornerRadius = CornerRadius(railH / 2f, railH / 2f)
                )
            }
            val wallX = padX + railW * 0.82f
            drawLine(
                color = if (wallSnapped) secondary else Color.White.copy(alpha = 0.35f),
                start = Offset(wallX, railY - 2f),
                end = Offset(wallX, railY + railH + 2f),
                strokeWidth = 1.6f
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = (width * 0.09f).coerceIn(7.dp, 14.dp))
                .padding(bottom = height * 0.14f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = labelSp),
                color = if (wallSnapped) secondary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = if (latched) "HOLD" else "${(value * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = pctSp),
                color = if (value > 0.08f) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AnodizedBumperBlade(
    label: String,
    pressed: Boolean,
    isLeft: Boolean,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    onPress: (Boolean) -> Unit
) {
    val ext = LocalC0nX0leColors.current
    val primary = MaterialTheme.colorScheme.primary
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 1400f, dampingRatio = 0.72f),
        label = "bumper_scale"
    )
    val shape = if (isLeft) {
        RoundedCornerShape(topStart = 6.dp, topEnd = 10.dp, bottomEnd = 10.dp, bottomStart = 6.dp)
    } else {
        RoundedCornerShape(topStart = 10.dp, topEnd = 6.dp, bottomEnd = 6.dp, bottomStart = 10.dp)
    }
    val labelSp = height.proportionalSp(0.30f, minSp = 10f, maxSp = 16f)

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = if (pressed) 2.5f else 0f
            }
            .clip(shape)
            .background(
                if (pressed) Brush.verticalGradient(listOf(primary.copy(alpha = 0.34f), Color(0xFF0E141F)))
                else Brush.verticalGradient(listOf(Color(0xFF1A202D), Color(0xFF0D1119)))
            )
            .border(1.dp, if (pressed) primary else ext.bezelHairline, shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onPress(true)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) {
                            onPress(false)
                            break
                        }
                        ch.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = labelSp),
            color = if (pressed) primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun DoubleShotJewelCluster(
    isPsStyle: Boolean,
    buttonsMask: Int,
    clusterSize: Dp,
    onButtonChanged: (flag: Int, down: Boolean) -> Unit
) {
    val ext = LocalC0nX0leColors.current
    // Pure percentage proportions inside the circular jewel diamond (never clips!)
    val capSize = clusterSize * 0.34f
    val diamondOffset = clusterSize * 0.305f

    Box(
        modifier = Modifier.size(clusterSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.485f
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF06080C).copy(alpha = 0.85f), Color(0xFF0D111A).copy(alpha = 0.55f))),
                radius = r
            )
            drawCircle(ext.bezelHairline.copy(alpha = 0.7f), radius = r, style = Stroke(1.3f))
        }

        // Exact radial percentage placement for all 4 face jewels (North, West, East, South)
        DoubleShotJewelCap(
            type = FaceGlyphType.NORTH,
            isPsStyle = isPsStyle,
            accent = ext.faceNorth,
            pressed = (buttonsMask and ControllerButtons.NORTH) != 0,
            capSize = capSize,
            modifier = Modifier
                .offset(y = -diamondOffset)
                .testTag("btn_north")
        ) { onButtonChanged(ControllerButtons.NORTH, it) }

        DoubleShotJewelCap(
            type = FaceGlyphType.WEST,
            isPsStyle = isPsStyle,
            accent = ext.faceWest,
            pressed = (buttonsMask and ControllerButtons.WEST) != 0,
            capSize = capSize,
            modifier = Modifier
                .offset(x = -diamondOffset)
                .testTag("btn_west")
        ) { onButtonChanged(ControllerButtons.WEST, it) }

        DoubleShotJewelCap(
            type = FaceGlyphType.EAST,
            isPsStyle = isPsStyle,
            accent = ext.faceEast,
            pressed = (buttonsMask and ControllerButtons.EAST) != 0,
            capSize = capSize,
            modifier = Modifier
                .offset(x = diamondOffset)
                .testTag("btn_east")
        ) { onButtonChanged(ControllerButtons.EAST, it) }

        DoubleShotJewelCap(
            type = FaceGlyphType.SOUTH,
            isPsStyle = isPsStyle,
            accent = ext.faceSouth,
            pressed = (buttonsMask and ControllerButtons.SOUTH) != 0,
            capSize = capSize,
            modifier = Modifier
                .offset(y = diamondOffset)
                .testTag("btn_south")
        ) { onButtonChanged(ControllerButtons.SOUTH, it) }
    }
}

@Composable
private fun DoubleShotJewelCap(
    type: FaceGlyphType,
    isPsStyle: Boolean,
    accent: Color,
    pressed: Boolean,
    capSize: Dp,
    modifier: Modifier = Modifier,
    onPress: (Boolean) -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(stiffness = 1500f, dampingRatio = 0.70f),
        label = "jewel_scale"
    )
    val xboxLetter = when (type) {
        FaceGlyphType.NORTH -> "Y"
        FaceGlyphType.EAST -> "B"
        FaceGlyphType.SOUTH -> "A"
        FaceGlyphType.WEST -> "X"
    }
    val glyphSp = capSize.proportionalSp(0.42f, minSp = 13f, maxSp = 24f)

    Box(
        modifier = modifier
            .size(capSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = if (pressed) 3f else 0f
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onPress(true)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) {
                            onPress(false)
                            break
                        }
                        ch.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f - 2f
            val c = Offset(size.width / 2f, size.height / 2f)

            if (!pressed) {
                drawCircle(Color.Black.copy(alpha = 0.75f), radius = r, center = c + Offset(0f, r * 0.14f))
            } else {
                drawCircle(
                    brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.48f), Color.Transparent), c, r * 1.3f),
                    radius = r * 1.25f,
                    center = c
                )
            }

            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF475569), Color(0xFF141821)),
                    start = c - Offset(r, r),
                    end = c + Offset(r, r)
                ),
                radius = r,
                center = c
            )

            val domeR = r * 0.87f
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = if (pressed) listOf(accent.copy(alpha = 0.36f), Color(0xFF0A0D14))
                    else listOf(Color(0xFF232B3B), Color(0xFF0B0E16))
                ),
                radius = domeR,
                center = c
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = if (pressed) 0.14f else 0.24f), Color.Transparent),
                    center = c - Offset(0f, domeR * 0.52f),
                    radius = domeR * 0.65f
                ),
                radius = domeR * 0.85f,
                center = c
            )

            drawCircle(
                color = if (pressed) accent else accent.copy(alpha = 0.55f),
                radius = domeR,
                center = c,
                style = Stroke(width = if (pressed) 2.2f else 1.3f)
            )

            if (isPsStyle) {
                val gR = domeR * 0.42f
                val glyphColor = if (pressed) Color.White else accent
                val sw = (size.minDimension * 0.058f).coerceIn(2.0f, 3.8f)
                when (type) {
                    FaceGlyphType.NORTH -> {
                        val tri = Path().apply {
                            moveTo(c.x, c.y - gR * 1.05f)
                            lineTo(c.x + gR * 0.98f, c.y + gR * 0.78f)
                            lineTo(c.x - gR * 0.98f, c.y + gR * 0.78f)
                            close()
                        }
                        drawPath(tri, glyphColor, style = Stroke(sw, join = StrokeJoin.Round))
                    }
                    FaceGlyphType.EAST -> {
                        drawCircle(glyphColor, radius = gR * 0.92f, center = c, style = Stroke(sw))
                    }
                    FaceGlyphType.WEST -> {
                        val side = gR * 1.65f
                        drawRoundRect(
                            color = glyphColor,
                            topLeft = Offset(c.x - side / 2f, c.y - side / 2f),
                            size = Size(side, side),
                            cornerRadius = CornerRadius(2f, 2f),
                            style = Stroke(sw)
                        )
                    }
                    FaceGlyphType.SOUTH -> {
                        val d = gR * 0.82f
                        drawLine(glyphColor, Offset(c.x - d, c.y - d), Offset(c.x + d, c.y + d), sw, StrokeCap.Round)
                        drawLine(glyphColor, Offset(c.x + d, c.y - d), Offset(c.x - d, c.y + d), sw, StrokeCap.Round)
                    }
                }
            }
        }

        if (!isPsStyle) {
            Text(
                text = xboxLetter,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = glyphSp),
                fontWeight = FontWeight.Bold,
                color = if (pressed) Color.White else accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SculptedUnifiedDPad(
    buttonsMask: Int,
    isPsSplitStyle: Boolean,
    dpadSize: Dp,
    onDirectionChanged: (flag: Int, down: Boolean) -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val ext = LocalC0nX0leColors.current

    val up = (buttonsMask and ControllerButtons.DPAD_UP) != 0
    val down = (buttonsMask and ControllerButtons.DPAD_DOWN) != 0
    val left = (buttonsMask and ControllerButtons.DPAD_LEFT) != 0
    val right = (buttonsMask and ControllerButtons.DPAD_RIGHT) != 0
    val anyPressed = up || down || left || right

    val scale by animateFloatAsState(
        targetValue = if (anyPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 1400f, dampingRatio = 0.72f),
        label = "dpad_scale"
    )

    fun updateFromPoint(pos: Offset, w: Float, h: Float) {
        val cx = w / 2f
        val cy = h / 2f
        val dx = (pos.x - cx) / (w * 0.45f)
        val dy = (pos.y - cy) / (h * 0.45f)
        val mag = hypot(dx, dy)
        if (mag < 0.18f) {
            onDirectionChanged(ControllerButtons.DPAD_UP, false)
            onDirectionChanged(ControllerButtons.DPAD_DOWN, false)
            onDirectionChanged(ControllerButtons.DPAD_LEFT, false)
            onDirectionChanged(ControllerButtons.DPAD_RIGHT, false)
            return
        }
        val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
        val wantRight = angle in -67.5..67.5
        val wantDown = angle in 22.5..157.5
        val wantLeft = angle >= 112.5 || angle <= -112.5
        val wantUp = angle in -157.5..-22.5
        onDirectionChanged(ControllerButtons.DPAD_UP, wantUp)
        onDirectionChanged(ControllerButtons.DPAD_DOWN, wantDown)
        onDirectionChanged(ControllerButtons.DPAD_LEFT, wantLeft)
        onDirectionChanged(ControllerButtons.DPAD_RIGHT, wantRight)
    }

    Box(
        modifier = Modifier
            .size(dpadSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val first = awaitFirstDown(requireUnconsumed = false)
                    updateFromPoint(first.position, size.width.toFloat(), size.height.toFloat())
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == first.id } ?: break
                        if (!ch.pressed) {
                            onDirectionChanged(ControllerButtons.DPAD_UP, false)
                            onDirectionChanged(ControllerButtons.DPAD_DOWN, false)
                            onDirectionChanged(ControllerButtons.DPAD_LEFT, false)
                            onDirectionChanged(ControllerButtons.DPAD_RIGHT, false)
                            break
                        }
                        updateFromPoint(ch.position, size.width.toFloat(), size.height.toFloat())
                        ch.consume()
                    }
                }
            }
            .testTag("unified_dpad"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.47f

            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF040508), Color(0xFF101520)), c, outerR),
                radius = outerR,
                center = c
            )
            drawCircle(ext.bezelHairline.copy(alpha = 0.8f), radius = outerR, center = c, style = Stroke(1.6f))

            if (!isPsSplitStyle) {
                val dishPath = Path().apply {
                    for (i in 0 until 8) {
                        val a = (i * 45.0 + 22.5) * PI / 180.0
                        val px = c.x + (cos(a) * outerR * 0.86f).toFloat()
                        val py = c.y + (sin(a) * outerR * 0.86f).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(
                    dishPath,
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF283142).copy(alpha = 0.65f), Color(0xFF0D111A).copy(alpha = 0.8f))
                    )
                )
                drawPath(dishPath, color = Color.White.copy(alpha = 0.12f), style = Stroke(1.2f))
            }

            val armHalfW = size.minDimension * 0.145f
            val armLen = size.minDimension * 0.41f
            val crossPath = Path().apply {
                moveTo(c.x - armHalfW, c.y - armLen)
                lineTo(c.x + armHalfW, c.y - armLen)
                lineTo(c.x + armHalfW, c.y - armHalfW)
                lineTo(c.x + armLen, c.y - armHalfW)
                lineTo(c.x + armLen, c.y + armHalfW)
                lineTo(c.x + armHalfW, c.y + armHalfW)
                lineTo(c.x + armHalfW, c.y + armLen)
                lineTo(c.x - armHalfW, c.y + armLen)
                lineTo(c.x - armHalfW, c.y + armHalfW)
                lineTo(c.x - armLen, c.y + armHalfW)
                lineTo(c.x - armLen, c.y - armHalfW)
                lineTo(c.x - armHalfW, c.y - armHalfW)
                close()
            }

            drawPath(crossPath, color = Color.Black.copy(alpha = 0.6f))
            drawPath(
                crossPath,
                brush = Brush.verticalGradient(listOf(Color(0xFF2B3548), Color(0xFF131823)))
            )
            drawPath(
                crossPath,
                color = if (anyPressed) primary.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.16f),
                style = Stroke(1.5f, join = StrokeJoin.Round)
            )

            fun drawChevron(centerPt: Offset, rotDeg: Float, activeDir: Boolean) {
                val col = if (activeDir) primary else Color(0xFF7A879E)
                val sz = size.minDimension * 0.055f
                if (activeDir) {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(primary.copy(alpha = 0.42f), Color.Transparent), centerPt, sz * 2.8f),
                        radius = sz * 2.8f,
                        center = centerPt
                    )
                }
                val rad = rotDeg * PI / 180.0
                val cosA = cos(rad).toFloat()
                val sinA = sin(rad).toFloat()
                fun rot(x: Float, y: Float) = Offset(centerPt.x + x * cosA - y * sinA, centerPt.y + x * sinA + y * cosA)
                val p1 = rot(-sz, sz * 0.55f)
                val p2 = rot(0f, -sz * 0.65f)
                val p3 = rot(sz, sz * 0.55f)
                val chev = Path().apply {
                    moveTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                }
                drawPath(chev, col, style = Stroke(width = if (activeDir) 2.6f else 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            val chevDist = armLen * 0.68f
            drawChevron(Offset(c.x, c.y - chevDist), 0f, up)
            drawChevron(Offset(c.x + chevDist, c.y), 90f, right)
            drawChevron(Offset(c.x, c.y + chevDist), 180f, down)
            drawChevron(Offset(c.x - chevDist, c.y), 270f, left)

            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFF07090D), Color(0xFF1F2636)), c, armHalfW * 0.65f),
                radius = armHalfW * 0.62f,
                center = c
            )
        }
    }
}

@Composable
private fun RecessedOledTouchpad(
    oledTelemetryText: String,
    connected: Boolean,
    desktopMode: Boolean,
    touchX: Float,
    touchY: Float,
    active: Boolean,
    padHeight: Dp,
    onOledTap: () -> Unit,
    modifier: Modifier = Modifier,
    onTouch: (x: Float, y: Float, active: Boolean, clicked: Boolean) -> Unit,
    onDesktopMouseDelta: (dx: Int, dy: Int) -> Unit = { _, _ -> },
    onDesktopTapClick: () -> Unit = {}
) {
    val primary = if (desktopMode) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val ext = LocalC0nX0leColors.current
    val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
    val oledSp = padHeight.proportionalSp(0.115f, minSp = 8f, maxSp = 12f)

    Column(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF141924), Color(0xFF090C12))))
            .border(1.dp, if (active || desktopMode) primary else ext.bezelHairline, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height((padHeight * 0.27f).coerceIn(18.dp, 28.dp))
                .background(Color(0xFF05070A))
                .clickable(onClick = onOledTap)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (connected) ext.readyStatus else primary)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = oledTelemetryText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = oledSp),
                color = if (desktopMode) primary else if (connected) ext.readyStatus else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(desktopMode) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downTime = System.currentTimeMillis()
                        var prevPos = down.position
                        var totalMoved = 0f
                        val nx0 = (down.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val ny0 = (down.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onTouch(nx0, ny0, true, !desktopMode)
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            val nx = (ch.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            val ny = (ch.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            if (!ch.pressed) {
                                onTouch(nx, ny, false, false)
                                if (desktopMode && totalMoved < 14f && (System.currentTimeMillis() - downTime) < 220L) {
                                    onDesktopTapClick()
                                }
                                break
                            }
                            if (desktopMode) {
                                val rawDx = ch.position.x - prevPos.x
                                val rawDy = ch.position.y - prevPos.y
                                totalMoved += hypot(rawDx, rawDy)
                                val scaledDx = (rawDx * 1.45f).roundToInt().coerceIn(-127, 127)
                                val scaledDy = (rawDy * 1.45f).roundToInt().coerceIn(-127, 127)
                                if (scaledDx != 0 || scaledDy != 0) {
                                    onDesktopMouseDelta(scaledDx, scaledDy)
                                }
                                prevPos = ch.position
                            }
                            onTouch(nx, ny, true, false)
                            ch.consume()
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val focusX = if (active) touchX * size.width else size.width * 0.5f
                drawLine(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            ((focusX / size.width) - 0.25f).coerceIn(0.05f, 0.45f) to primary.copy(alpha = 0.35f),
                            (focusX / size.width).coerceIn(0.15f, 0.85f) to primary,
                            ((focusX / size.width) + 0.25f).coerceIn(0.55f, 0.95f) to primary.copy(alpha = 0.35f),
                            1.0f to Color.Transparent
                        )
                    ),
                    start = Offset(4f, 1.5f),
                    end = Offset(size.width - 4f, 1.5f),
                    strokeWidth = if (active) 4f else 2.4f,
                    cap = StrokeCap.Round
                )

                val cols = 10
                val rows = 3
                for (r in 1..rows) {
                    for (c in 1..cols) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = 1.2f,
                            center = Offset(size.width * c / (cols + 1), size.height * r / (rows + 1))
                        )
                    }
                }

                if (active) {
                    val pt = Offset(touchX * size.width, touchY * size.height)
                    val glowR = (size.minDimension * 0.36f).coerceIn(18f, 34f)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(primary.copy(alpha = 0.55f), Color.Transparent), pt, glowR),
                        radius = glowR,
                        center = pt
                    )
                    drawCircle(Color.White, radius = 3.2f, center = pt)
                }
            }
        }
    }
}

@Composable
private fun MachinedSystemPill(
    label: String,
    pressed: Boolean,
    pillHeight: Dp,
    modifier: Modifier = Modifier,
    onPress: (Boolean) -> Unit
) {
    val ext = LocalC0nX0leColors.current
    val primary = MaterialTheme.colorScheme.primary
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = 1400f, dampingRatio = 0.72f),
        label = "sys_scale"
    )
    val shape = RoundedCornerShape(50)
    val textSp = pillHeight.proportionalSp(0.32f, minSp = 8f, maxSp = 12f)

    Box(
        modifier = modifier
            .height(pillHeight)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(if (pressed) primary.copy(alpha = 0.28f) else Color(0xFF121722))
            .border(1.dp, if (pressed) primary else ext.bezelHairline, shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onPress(true)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) {
                            onPress(false)
                            break
                        }
                        ch.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = textSp),
            color = if (pressed) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun AngledTitaniumPaddle(
    label: String,
    active: Boolean,
    isLeft: Boolean,
    paddleHeight: Dp,
    modifier: Modifier = Modifier,
    onPress: (Boolean) -> Unit
) {
    val ext = LocalC0nX0leColors.current
    val secondary = MaterialTheme.colorScheme.secondary
    val scale by animateFloatAsState(
        targetValue = if (active) 0.94f else 1f,
        animationSpec = spring(stiffness = 1400f, dampingRatio = 0.72f),
        label = "paddle_scale"
    )
    val outerR = (paddleHeight * 0.34f).coerceIn(9.dp, 16.dp)
    val shape = if (isLeft) {
        RoundedCornerShape(topStart = outerR, bottomEnd = outerR, topEnd = 4.dp, bottomStart = 4.dp)
    } else {
        RoundedCornerShape(topEnd = outerR, bottomStart = outerR, topStart = 4.dp, bottomEnd = 4.dp)
    }
    val textSp = paddleHeight.proportionalSp(0.32f, minSp = 9.5f, maxSp = 14.5f)

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(
                if (active) Brush.verticalGradient(listOf(secondary.copy(alpha = 0.30f), Color(0xFF141923)))
                else Brush.verticalGradient(listOf(Color(0xFF1A202D), Color(0xFF0C1018)))
            )
            .border(1.dp, if (active) secondary else ext.bezelHairline, shape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onPress(true)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) {
                            onPress(false)
                            break
                        }
                        ch.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = textSp),
            fontWeight = FontWeight.Bold,
            color = if (active) secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun LiveGyroCoreMedallion(
    viewModel: C0nX0leViewModel,
    jewelSize: Dp,
    inverted: Boolean = false,
    invertPitch: Boolean = false,
    invertRoll: Boolean = false,
    onPress: (Boolean) -> Unit
) {
    val sensors by viewModel.sensorReadings.collectAsStateWithLifecycle()
    val primary = if (inverted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(jewelSize)
            .clip(CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    onPress(true)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) {
                            onPress(false)
                            break
                        }
                        ch.consume()
                    }
                }
            }
            .testTag("guide_jewel_button"),
        contentAlignment = Alignment.Center
    ) {
        GyroAttitudeCanvas(
            pitchDeg = if (invertPitch) -sensors.pitchDeg else sensors.pitchDeg,
            rollDeg = if (invertRoll) -sensors.rollDeg else sensors.rollDeg,
            inverted = inverted,
            modifier = Modifier.fillMaxSize()
        )
        C0nX0leMonogramIcon(
            tint = primary,
            modifier = Modifier.size(jewelSize * 0.44f)
        )
    }
}

@Composable
private fun ProximityLockOverlay(viewModel: C0nX0leViewModel) {
    val sensors by viewModel.sensorReadings.collectAsStateWithLifecycle()
    if (sensors.proximityNear) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("PROXIMITY POCKET-LOCK ACTIVE", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text("Uncover top proximity sensor to resume gameplay", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

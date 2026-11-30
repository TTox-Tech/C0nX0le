/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Expanded Full-Surface Etched-Glass Desktop Trackpad & Shortcut Deck
 */
package tech.ttox.c0nx0le.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import tech.ttox.c0nx0le.model.HandednessMode
import tech.ttox.c0nx0le.transport.BluetoothHidGamepadSpec
import tech.ttox.c0nx0le.ui.theme.AdaptiveViewportSpec
import tech.ttox.c0nx0le.ui.theme.LocalC0nX0leColors
import tech.ttox.c0nx0le.ui.theme.proportionalSp
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Full-width ergonomic etched-glass PC trackpad mode.
 * Expands the mouse surface to ~74% of the landscape deck with:
 * - Dominant-hand vertical scroll strip (Right edge for Right-Handed, Left edge for Left-Handed)
 * - 1-finger tap = Left Click, 2-finger tap = Right Click, 2-finger vertical drag = Smooth Scroll
 * - Subtle pointer acceleration scaled by [mouseSensitivity]
 * - Dedicated tactile L-CLK / M-CLK / R-CLK glass bar & PC shortcut dock
 */
@Composable
fun ExpandedDesktopTrackpadDeck(
    deck: AdaptiveViewportSpec,
    handedness: HandednessMode,
    mouseSensitivity: Float,
    connected: Boolean,
    telemetryLabel: String,
    onMouseDelta: (dx: Int, dy: Int) -> Unit,
    onMouseButton: (buttonsMask: Int) -> Unit,
    onMouseScroll: (wheel: Int) -> Unit,
    onKeyTap: (modifierMask: Int, keycode: Int, label: String) -> Unit,
    onSelectSensitivity: (Float) -> Unit,
    onToggleHandedness: () -> Unit,
    onExitMouseMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalC0nX0leColors.current
    val accent = MaterialTheme.colorScheme.secondary
    val primary = MaterialTheme.colorScheme.primary
    val isLeftHanded = handedness == HandednessMode.LEFT_HANDED

    var fingerX by remember { mutableFloatStateOf(0.5f) }
    var fingerY by remember { mutableFloatStateOf(0.5f) }
    var touching by remember { mutableStateOf(false) }
    var activeFingerCount by remember { mutableIntStateOf(0) }
    var lastDeltaText by remember { mutableStateOf("READY • 1-TAP L-CLK • 2-TAP R-CLK") }
    var leftBtnDown by remember { mutableStateOf(false) }
    var midBtnDown by remember { mutableStateOf(false) }
    var rightBtnDown by remember { mutableStateOf(false) }
    var scrollGlowY by remember { mutableFloatStateOf(0.5f) }
    var scrollActive by remember { mutableStateOf(false) }

    fun currentButtonsMask(): Int =
        (if (leftBtnDown) 0x01 else 0) or
            (if (rightBtnDown) 0x02 else 0) or
            (if (midBtnDown) 0x04 else 0)

    val padLabelSp = deck.mainDeckHeight.proportionalSp(0.036f, minSp = 9f, maxSp = 13f)
    val btnLabelSp = deck.paddleRowHeight.proportionalSp(0.30f, minSp = 9.5f, maxSp = 14f)
    val sideStripWidth = (deck.width * 0.088f).coerceIn(48.dp, 76.dp)
    val shortcutRailWidth = (deck.width * 0.145f).coerceIn(82.dp, 128.dp)

    val scrollRail: @Composable () -> Unit = {
        val railShape = RoundedCornerShape(12.dp)
        Box(
            modifier = Modifier
                .width(sideStripWidth)
                .fillMaxHeight()
                .clip(railShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF151B27), Color(0xFF0A0D14))))
                .border(1.dp, if (scrollActive) accent else ext.bezelHairline, railShape)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        scrollActive = true
                        var accumY = 0f
                        var prevY = down.position.y
                        scrollGlowY = (down.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                scrollActive = false
                                break
                            }
                            val dy = ch.position.y - prevY
                            prevY = ch.position.y
                            scrollGlowY = (ch.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            accumY += dy
                            val stepPx = 18f
                            if (abs(accumY) >= stepPx) {
                                val wheelTicks = (-accumY / stepPx).roundToInt().coerceIn(-6, 6)
                                if (wheelTicks != 0) {
                                    onMouseScroll(wheelTicks)
                                    lastDeltaText = if (wheelTicks > 0) "SCROLL UP +$wheelTicks" else "SCROLL DOWN $wheelTicks"
                                }
                                accumY %= stepPx
                            }
                            ch.consume()
                        }
                    }
                }
                .testTag("desktop_scroll_strip"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val ticks = 16
                for (i in 1..ticks) {
                    val ty = size.height * (i / (ticks + 1f))
                    val dist = abs((ty / size.height) - scrollGlowY)
                    val hot = scrollActive && dist < 0.14f
                    val halfW = if (i % 4 == 0) size.width * 0.28f else size.width * 0.16f
                    drawLine(
                        color = if (hot) accent else ext.bezelHairline.copy(alpha = 0.85f),
                        start = Offset(cx - halfW, ty),
                        end = Offset(cx + halfW, ty),
                        strokeWidth = if (hot) 2.4f else 1.2f,
                        cap = StrokeCap.Round
                    )
                }
                if (scrollActive) {
                    val py = scrollGlowY * size.height
                    drawCircle(
                        brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent), Offset(cx, py), size.width * 0.65f),
                        radius = size.width * 0.65f,
                        center = Offset(cx, py)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("▲", style = MaterialTheme.typography.labelSmall, color = if (scrollActive) accent else MaterialTheme.colorScheme.onSurfaceVariant)
                Text("SCR", style = MaterialTheme.typography.labelSmall.copy(fontSize = padLabelSp * 0.88f), fontWeight = FontWeight.Bold, color = if (scrollActive) accent else MaterialTheme.colorScheme.onSurfaceVariant)
                Text("▼", style = MaterialTheme.typography.labelSmall, color = if (scrollActive) accent else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    val shortcutDock: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .width(shortcutRailWidth)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Sensitivity preset selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                listOf("0.9x" to 0.95f, "1.5x" to 1.55f, "2.3x" to 2.30f).forEach { (lbl, sens) ->
                    val sel = abs(mouseSensitivity - sens) < 0.25f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (sel) accent.copy(alpha = 0.22f) else ext.recessedWell)
                            .border(0.9.dp, if (sel) accent else ext.bezelHairline, RoundedCornerShape(6.dp))
                            .clickable { onSelectSensitivity(sens) }
                            .testTag("mouse_sens_${lbl.replace(".", "_")}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = padLabelSp * 0.84f),
                            fontWeight = FontWeight.Bold,
                            color = if (sel) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            // Ergonomic Handedness switch right inside trackpad dock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(primary.copy(alpha = 0.14f))
                    .border(0.9.dp, primary.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleHandedness)
                    .testTag("desktop_handedness_toggle"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isLeftHanded) "HAND: LEFT" else "HAND: RIGHT",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = padLabelSp * 0.86f),
                    fontWeight = FontWeight.Bold,
                    color = primary,
                    maxLines = 1
                )
            }

            // PC Shortcut Buttons
            val keys = listOf(
                Triple("ESC", 0, BluetoothHidGamepadSpec.HID_KEY_ESC),
                Triple("ENTER", 0, BluetoothHidGamepadSpec.HID_KEY_ENTER),
                Triple("ALT+TAB", BluetoothHidGamepadSpec.HID_MOD_LEFT_ALT, BluetoothHidGamepadSpec.HID_KEY_TAB),
                Triple("WIN", BluetoothHidGamepadSpec.HID_MOD_LEFT_GUI, 0),
                Triple("F11", 0, BluetoothHidGamepadSpec.HID_KEY_F11)
            )
            keys.forEach { (lbl, mod, code) ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF1A202D), Color(0xFF0C1018))))
                        .border(0.9.dp, ext.bezelHairline, RoundedCornerShape(7.dp))
                        .clickable { onKeyTap(mod, code, lbl) }
                        .testTag("desktop_key_${lbl.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = padLabelSp * 0.90f),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.dp, accent, RoundedCornerShape(7.dp))
                    .clickable(onClick = onExitMouseMode)
                    .testTag("exit_desktop_mouse_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "GAMEPAD",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = padLabelSp * 0.90f),
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1
                )
            }
        }
    }

    val centerGlassTrackpad: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Massive Etched-Glass Capacitive Trackpad (~80% height of main deck!)
            val padShape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(padShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF141A26), Color(0xFF080B10))))
                    .border(1.3.dp, if (touching) accent else ext.bezelHairline, padShape)
                    .testTag("expanded_desktop_trackpad")
            ) {
                // Sleek Top OLED Status Bar inside Trackpad
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .background(Color(0xFF05070B))
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (connected) ext.readyStatus else accent)
                        )
                        Text(
                            text = "PRECISION TRACKPAD • $telemetryLabel",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = padLabelSp * 0.86f),
                            fontWeight = FontWeight.Bold,
                            color = if (connected) ext.readyStatus else accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = lastDeltaText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = padLabelSp * 0.82f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                // Multi-touch Capacitive Surface
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .pointerInput(mouseSensitivity) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                val downTime = System.currentTimeMillis()
                                var maxFingers = 1
                                var prevCentroid = firstDown.position
                                var totalMoved = 0f
                                var scrollAccumY = 0f

                                touching = true
                                activeFingerCount = 1
                                fingerX = (firstDown.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                fingerY = (firstDown.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)

                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val pressed = ev.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) {
                                        touching = false
                                        activeFingerCount = 0
                                        val elapsed = System.currentTimeMillis() - downTime
                                        if (totalMoved < 16f && elapsed < 240L) {
                                            if (maxFingers >= 2) {
                                                onMouseButton(0x02)
                                                onMouseButton(0x00)
                                                lastDeltaText = "2-FINGER RIGHT CLICK"
                                            } else {
                                                onMouseButton(0x01)
                                                onMouseButton(0x00)
                                                lastDeltaText = "TAP LEFT CLICK"
                                            }
                                        }
                                        break
                                    }

                                    val count = pressed.size
                                    if (count > maxFingers) maxFingers = count
                                    activeFingerCount = count

                                    var sumX = 0f
                                    var sumY = 0f
                                    pressed.forEach {
                                        sumX += it.position.x
                                        sumY += it.position.y
                                        it.consume()
                                    }
                                    val centroid = Offset(sumX / count, sumY / count)
                                    val rawDx = centroid.x - prevCentroid.x
                                    val rawDy = centroid.y - prevCentroid.y
                                    prevCentroid = centroid

                                    fingerX = (centroid.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    fingerY = (centroid.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)

                                    val dist = hypot(rawDx, rawDy)
                                    totalMoved += dist

                                    if (count >= 2) {
                                        // 2-finger smooth vertical scroll
                                        scrollAccumY += rawDy
                                        if (abs(scrollAccumY) >= 16f) {
                                            val ticks = (-scrollAccumY / 16f).roundToInt().coerceIn(-5, 5)
                                            if (ticks != 0) {
                                                onMouseScroll(ticks)
                                                lastDeltaText = "2F SCROLL ${if (ticks > 0) "↑" else "↓"}"
                                            }
                                            scrollAccumY %= 16f
                                        }
                                    } else if (dist > 0.2f) {
                                        // Subtle velocity acceleration curve for surgical micro-aim + fast screen sweeps
                                        val accel = (1f + (dist / 28f).coerceAtMost(0.85f)) * mouseSensitivity
                                        val dx = (rawDx * accel).roundToInt().coerceIn(-127, 127)
                                        val dy = (rawDy * accel).roundToInt().coerceIn(-127, 127)
                                        if (dx != 0 || dy != 0) {
                                            onMouseDelta(dx, dy)
                                            lastDeltaText = "ΔX %+3d  ΔY %+3d".format(dx, dy)
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Top dynamic light-bar tracking cursor X
                        val fx = fingerX * size.width
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    ((fx / size.width) - 0.22f).coerceIn(0.05f, 0.45f) to accent.copy(alpha = 0.35f),
                                    (fx / size.width).coerceIn(0.12f, 0.88f) to accent,
                                    ((fx / size.width) + 0.22f).coerceIn(0.55f, 0.95f) to accent.copy(alpha = 0.35f),
                                    1.0f to Color.Transparent
                                )
                            ),
                            start = Offset(8f, 1.5f),
                            end = Offset(size.width - 8f, 1.5f),
                            strokeWidth = if (touching) 3.5f else 2f,
                            cap = StrokeCap.Round
                        )

                        // Precision etched capacitive matrix dots
                        val cols = 18
                        val rows = 7
                        for (r in 1..rows) {
                            for (c in 1..cols) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.055f),
                                    radius = 1.3f,
                                    center = Offset(size.width * c / (cols + 1), size.height * r / (rows + 1))
                                )
                            }
                        }

                        // Subtle corner calibration brackets
                        val pad = 14f
                        val brk = 14f
                        val brkCol = ext.bezelHairline.copy(alpha = 0.8f)
                        drawLine(brkCol, Offset(pad, pad), Offset(pad + brk, pad), 1.4f)
                        drawLine(brkCol, Offset(pad, pad), Offset(pad, pad + brk), 1.4f)
                        drawLine(brkCol, Offset(size.width - pad, pad), Offset(size.width - pad - brk, pad), 1.4f)
                        drawLine(brkCol, Offset(size.width - pad, pad), Offset(size.width - pad, pad + brk), 1.4f)
                        drawLine(brkCol, Offset(pad, size.height - pad), Offset(pad + brk, size.height - pad), 1.4f)
                        drawLine(brkCol, Offset(pad, size.height - pad), Offset(pad, size.height - pad - brk), 1.4f)
                        drawLine(brkCol, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - brk, size.height - pad), 1.4f)
                        drawLine(brkCol, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - brk), 1.4f)

                        if (touching) {
                            val pt = Offset(fingerX * size.width, fingerY * size.height)
                            val auraR = (size.minDimension * 0.22f).coerceIn(28f, 56f)
                            drawLine(accent.copy(alpha = 0.14f), Offset(pt.x, 0f), Offset(pt.x, size.height), 1f)
                            drawLine(accent.copy(alpha = 0.14f), Offset(0f, pt.y), Offset(size.width, pt.y), 1f)
                            drawCircle(
                                brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent), pt, auraR),
                                radius = auraR,
                                center = pt
                            )
                            drawCircle(accent, radius = auraR * 0.34f, center = pt, style = Stroke(1.6f))
                            drawCircle(Color.White, radius = 3.5f, center = pt)
                        }
                    }

                    if (!touching) {
                        Text(
                            text = if (activeFingerCount == 0) "SLIDE TO MOVE  •  1-TAP L-CLICK  •  2-TAP R-CLICK  •  2-FINGER SCROLL" else "",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = padLabelSp * 0.84f),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            // Dedicated Tactile Glass Mouse Click Bar (Left / Middle / Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((deck.paddleRowHeight * 1.15f).coerceIn(38.dp, 54.dp)),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TrackpadMouseKey(
                    label = "LEFT CLICK",
                    pressed = leftBtnDown,
                    accent = primary,
                    fontSize = btnLabelSp,
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                        .testTag("trackpad_left_click"),
                    onPress = { down ->
                        leftBtnDown = down
                        onMouseButton(currentButtonsMask())
                    }
                )
                TrackpadMouseKey(
                    label = "MID",
                    pressed = midBtnDown,
                    accent = accent,
                    fontSize = btnLabelSp,
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .testTag("trackpad_mid_click"),
                    onPress = { down ->
                        midBtnDown = down
                        onMouseButton(currentButtonsMask())
                    }
                )
                TrackpadMouseKey(
                    label = "RIGHT CLICK",
                    pressed = rightBtnDown,
                    accent = accent,
                    fontSize = btnLabelSp,
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight()
                        .testTag("trackpad_right_click"),
                    onPress = { down ->
                        rightBtnDown = down
                        onMouseButton(currentButtonsMask())
                    }
                )
            }
        }
    }

    // Ergonomic Handedness Mirror:
    // Right-Handed -> [Shortcuts Left] [HUGE GLASS TRACKPAD] [Scroll Strip Right]
    // Left-Handed  -> [Scroll Strip Left] [HUGE GLASS TRACKPAD] [Shortcuts Right]
    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isLeftHanded) {
            scrollRail()
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) { centerGlassTrackpad() }
            shortcutDock()
        } else {
            shortcutDock()
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) { centerGlassTrackpad() }
            scrollRail()
        }
    }
}

@Composable
private fun TrackpadMouseKey(
    label: String,
    pressed: Boolean,
    accent: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
    onPress: (Boolean) -> Unit
) {
    val ext = LocalC0nX0leColors.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 1500f, dampingRatio = 0.72f),
        label = "mouse_btn_scale"
    )
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(
                if (pressed) Brush.verticalGradient(listOf(accent.copy(alpha = 0.34f), Color(0xFF0E141F)))
                else Brush.verticalGradient(listOf(Color(0xFF1C2332), Color(0xFF0D1119)))
            )
            .border(1.1.dp, if (pressed) accent else ext.bezelHairline, shape)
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
            style = MaterialTheme.typography.labelLarge.copy(fontSize = fontSize),
            fontWeight = FontWeight.Bold,
            color = if (pressed) accent else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

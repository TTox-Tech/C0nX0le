/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — CNC Machined Industrial Hardware UI Kit, Instrument Controls & Oscilloscope Canvases
 */
package tech.ttox.c0nx0le.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.ttox.c0nx0le.R
import tech.ttox.c0nx0le.engine.StickCurveMath
import tech.ttox.c0nx0le.model.FeatureDescriptor
import tech.ttox.c0nx0le.model.FeatureEligibility
import tech.ttox.c0nx0le.model.ResponseCurve
import tech.ttox.c0nx0le.model.RuntimePermissionType
import tech.ttox.c0nx0le.ui.theme.LocalC0nX0leColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed forged-carbon & brushed-titanium studio hardware backdrop.
 * Automatically drops to true #000000 black in OLED_STEALTH mode for zero burn-in.
 */
@Composable
fun CarbonChassisBackdrop(
    modifier: Modifier = Modifier,
    textureAlpha: Float = 0.24f,
    content: @Composable BoxScope.() -> Unit
) {
    val bg = MaterialTheme.colorScheme.background
    val ext = LocalC0nX0leColors.current
    val glow = ext.chassisGlow
    val effectiveTextureAlpha = if (ext.isOledStealth || ext.isHighContrast) 0f else textureAlpha

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
    ) {
        if (effectiveTextureAlpha > 0f) {
            Image(
                painter = painterResource(id = R.drawable.img_chassis_carbon),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(effectiveTextureAlpha)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val topSpotlight = Brush.radialGradient(
                        colors = listOf(
                            glow.copy(alpha = if (ext.isOledStealth) 0.03f else 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, -size.height * 0.1f),
                        radius = size.maxDimension * 0.55f
                    )
                    val edgeVignette = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.maxDimension * 0.68f
                    )
                    onDrawBehind {
                        drawRect(brush = topSpotlight)
                        if (!ext.isOledStealth) {
                            drawRect(brush = edgeVignette)
                        }
                    }
                }
        ) {
            content()
        }
    }
}

/**
 * Fluid auto-sizing text that gracefully steps down font size within safe bounds
 * before rendering whenever a headline, metric, or label nears its container edge.
 */
@Composable
fun AutoResizeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    minFontSize: TextUnit = 10.sp
) {
    val baseSize = if (style.fontSize != TextUnit.Unspecified) style.fontSize else 14.sp
    var scaledFontSize by remember(text, baseSize, maxLines) { mutableStateOf(baseSize) }
    var readyToDraw by remember(text, baseSize, maxLines) { mutableStateOf(false) }

    Text(
        text = text,
        modifier = modifier.drawWithContent {
            if (readyToDraw) drawContent()
        },
        style = style.copy(
            fontSize = scaledFontSize,
            lineHeight = scaledFontSize * 1.25f,
            fontWeight = fontWeight ?: style.fontWeight
        ),
        color = color,
        textAlign = textAlign,
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if ((result.didOverflowWidth || result.didOverflowHeight) && scaledFontSize > minFontSize) {
                val nextSize = (scaledFontSize.value * 0.92f).coerceAtLeast(minFontSize.value).sp
                if (nextSize < scaledFontSize) {
                    scaledFontSize = nextSize
                } else {
                    readyToDraw = true
                }
            } else {
                readyToDraw = true
            }
        }
    )
}

/**
 * CNC Matte Titanium Instrument Deck — restrained neutral surface with 1dp tungsten hairline
 * and subtle 1px top specular catch-light (zero neon clutter).
 */
@Composable
fun EsportsSurfaceCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    content: @Composable () -> Unit
) {
    val ext = LocalC0nX0leColors.current
    val shape = RoundedCornerShape(14.dp)
    val topSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    val botSurface = MaterialTheme.colorScheme.surfaceContainerLow
    val borderColor = accentColor?.copy(alpha = 0.45f) ?: ext.bezelHairline
    val specular = accentColor?.copy(alpha = 0.42f) ?: ext.specularTop

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topSurface, botSurface)))
            .border(1.dp, borderColor, shape)
            .drawBehind {
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, specular, Color.Transparent)
                    ),
                    start = Offset(16f, 1f),
                    end = Offset(size.width - 16f, 1f),
                    strokeWidth = 1.5f
                )
            }
    ) {
        content()
    }
}

/**
 * Architectural technical eyebrow header ("01 // LINK DECK") with fine hairline divider.
 */
@Composable
fun SectionEyebrow(
    index: String,
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val ext = LocalC0nX0leColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = index,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "//",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline
        )
        AutoResizeText(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            minFontSize = 10.sp
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(ext.bezelHairline)
        )
        if (trailing != null) {
            trailing()
        }
    }
}

/**
 * Custom C0nX0le vector hardware monogram emblem (used in rail, guide core, and passport).
 */
@Composable
fun C0nX0leMonogramIcon(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = minOf(w, h) * 0.14f
        val strokeW = (minOf(w, h) * 0.085f).coerceAtLeast(2f)

        // Precision octagonal outer frame
        val cut = minOf(w, h) * 0.22f
        val hex = Path().apply {
            moveTo(pad + cut, pad)
            lineTo(w - pad - cut, pad)
            lineTo(w - pad, pad + cut)
            lineTo(w - pad, h - pad - cut)
            lineTo(w - pad - cut, h - pad)
            lineTo(pad + cut, h - pad)
            lineTo(pad, h - pad - cut)
            lineTo(pad, pad + cut)
            close()
        }
        drawPath(hex, color = tint.copy(alpha = 0.24f), style = Stroke(strokeW * 0.8f))

        // Inner X-Axis Precision Crosshair Core
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.22f
        drawLine(tint, Offset(cx - r, cy - r), Offset(cx + r, cy + r), strokeW, StrokeCap.Square)
        drawLine(tint, Offset(cx + r, cy - r), Offset(cx - r, cy + r), strokeW, StrokeCap.Square)
        drawCircle(color = Color.White, radius = strokeW * 0.55f, center = Offset(cx, cy))
    }
}

/**
 * Recessed Machined Segment Pill — calm dark tungsten inactive state, crisp bevel active highlight,
 * and generous >= 44dp accessible mobile touch comfort.
 */
@Composable
fun HardwareSegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    minHeight: Dp = 44.dp
) {
    val ext = LocalC0nX0leColors.current
    val shape = RoundedCornerShape(10.dp)
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.18f) else ext.recessedWell,
        label = "seg_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.88f) else ext.bezelHairline,
        label = "seg_border"
    )

    Row(
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .background(bgColor)
            .border(width = if (selected) 1.2.dp else 0.9.dp, color = borderColor, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(6.dp))
        }
        AutoResizeText(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            minFontSize = 9.5.sp
        )
    }
}

/**
 * Minimal Hardware LED Status Badge with glowing diode pip.
 */
@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(7.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = 0.14f))
            .border(0.9.dp, color.copy(alpha = 0.45f), shape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Recessed Obsidian Monospace Terminal Input Well with accessible 56dp mobile touch height
 * and live focus accent border.
 */
@Composable
fun HardwareTerminalField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    val ext = LocalC0nX0leColors.current
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) MaterialTheme.colorScheme.primary else ext.bezelHairline,
        label = "field_border"
    )
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(ext.recessedWell)
            .border(if (isFocused) 1.3.dp else 1.dp, borderColor, shape)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            ),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused }
        )
    }
}

/**
 * Precision Tick-Marked Telemetry Slider with recessed track, generous 44dp touch strip, and tabular readout.
 */
@Composable
fun HardwareTickSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalC0nX0leColors.current
    val primary = MaterialTheme.colorScheme.primary
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AutoResizeText(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minFontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(valueLabel, style = MaterialTheme.typography.labelLarge, color = primary, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .pointerInput(valueRange) {
                    detectTapGestures { offset ->
                        val nextFrac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + nextFrac * span)
                    }
                }
                .pointerInput(valueRange) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val nextFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + nextFrac * span)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackY = size.height / 2f
                val trackH = 5f
                // Recessed channel
                drawRoundRect(
                    color = ext.recessedWell,
                    topLeft = Offset(0f, trackY - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = ext.bezelHairline,
                    topLeft = Offset(0f, trackY - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(1f)
                )
                // Calibration ticks
                for (i in 0..10) {
                    val tx = size.width * (i / 10f)
                    val tickH = if (i % 5 == 0) 6f else 3f
                    drawLine(
                        color = ext.bezelHairline,
                        start = Offset(tx, trackY + 6f),
                        end = Offset(tx, trackY + 6f + tickH),
                        strokeWidth = 1f
                    )
                }
                // Active filled beam
                val thumbX = (frac * size.width).coerceIn(6f, size.width - 6f)
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(0f, trackY - trackH / 2f),
                    size = Size(thumbX, trackH),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                // Machined metallic thumb notch
                drawRoundRect(
                    color = Color(0xFF1F2737),
                    topLeft = Offset(thumbX - 6f, trackY - 9f),
                    size = Size(12f, 18f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(thumbX - 6f, trackY - 9f),
                    size = Size(12f, 18f),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(1.6f)
                )
                drawLine(
                    color = Color.White,
                    start = Offset(thumbX, trackY - 5f),
                    end = Offset(thumbX, trackY + 5f),
                    strokeWidth = 1.5f
                )
            }
        }
    }
}

/**
 * Slim CNC Anodized Toggle Switch (replaces chunky default Material Switch).
 */
@Composable
fun HardwareSlimSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val ext = LocalC0nX0leColors.current
    val primary = MaterialTheme.colorScheme.primary
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f),
        label = "switch_thumb"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) primary.copy(alpha = 0.28f) else ext.recessedWell,
        label = "switch_track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) primary else ext.bezelHairline,
        label = "switch_border"
    )

    Box(
        modifier = modifier
            .size(width = 40.dp, height = 22.dp)
            .alpha(if (enabled) 1f else 0.35f)
            .clip(RoundedCornerShape(11.dp))
            .background(trackColor)
            .border(1.dp, borderColor, RoundedCornerShape(11.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(16.dp)
                .clip(CircleShape)
                .background(if (checked) primary else Color(0xFF56637A))
        )
    }
}

/**
 * Segmented Circular Hardware Readiness Gauge for Command Hub.
 */
@Composable
fun CircularReadinessGauge(
    scorePercent: Int,
    modifier: Modifier = Modifier
) {
    val ext = LocalC0nX0leColors.current
    val primary = MaterialTheme.colorScheme.primary
    val clamped = scorePercent.coerceIn(0, 100)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val segments = 24
            val activeSegs = ((clamped / 100f) * segments).toInt()
            val stroke = 6.dp.toPx()
            val pad = stroke / 2f + 2f
            val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
            val sweepStep = 360f / segments
            for (i in 0 until segments) {
                val startDeg = -90f + i * sweepStep + 2.5f
                val color = if (i < activeSegs) primary else ext.bezelHairline
                drawArc(
                    color = color,
                    startAngle = startDeg,
                    sweepAngle = sweepStep - 5f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Butt)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped%",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "HW SCORE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Executive Scannable Hardware Feature Row with LED compatibility diode.
 */
@Composable
fun FeatureCompatibilityCard(
    feature: FeatureDescriptor,
    isEnabled: Boolean,
    onToggle: ((Boolean) -> Unit)? = null,
    onRequestPermission: ((RuntimePermissionType) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalC0nX0leColors.current
    val isUnsupported = feature.eligibility is FeatureEligibility.HardwareUnsupported
    val shape = RoundedCornerShape(8.dp)

    val (statusColor, statusLabel) = when (val e = feature.eligibility) {
        FeatureEligibility.Supported -> ext.readyStatus to "READY"
        is FeatureEligibility.DegradedFallback -> ext.fallbackStatus to "FALLBACK"
        is FeatureEligibility.PermissionRequired -> MaterialTheme.colorScheme.primary to "OPT-IN"
        is FeatureEligibility.HardwareUnsupported -> MaterialTheme.colorScheme.onSurfaceVariant to "NOT COMPATIBLE"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isUnsupported) 0.56f else 1f)
            .clip(shape)
            .background(if (isUnsupported) ext.unsupportedSurface else MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = 0.9.dp,
                color = if (isUnsupported) ext.bezelHairline.copy(alpha = 0.6f) else ext.bezelHairline,
                shape = shape
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("feature_card_${feature.key}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left LED compatibility diode column
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Text(
                text = "%02d".format(feature.number),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = feature.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (feature.isExperimental) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = "Experimental",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(12.dp)
                    )
                }
                StatusPill(text = statusLabel, color = statusColor)
            }

            Text(
                text = feature.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            when (val e = feature.eligibility) {
                is FeatureEligibility.HardwareUnsupported -> {
                    Text(
                        text = "${e.missingHardware} — ${e.userMessage}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.9f)
                    )
                }
                is FeatureEligibility.DegradedFallback -> {
                    Text(
                        text = "${e.fallbackLabel}: ${e.detailMessage}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.fallbackStatus
                    )
                }
                is FeatureEligibility.PermissionRequired -> {
                    Text(
                        text = e.rationale,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                FeatureEligibility.Supported -> Unit
            }
        }

        when (val e = feature.eligibility) {
            is FeatureEligibility.HardwareUnsupported -> {
                HardwareSlimSwitch(checked = false, onCheckedChange = {}, enabled = false)
            }
            is FeatureEligibility.PermissionRequired -> {
                HardwareSegmentTab(
                    label = "GRANT",
                    selected = true,
                    onClick = { onRequestPermission?.invoke(e.permissionType) },
                    modifier = Modifier.testTag("grant_perm_${feature.key}")
                )
            }
            else -> {
                if (onToggle != null) {
                    HardwareSlimSwitch(
                        checked = isEnabled,
                        onCheckedChange = onToggle,
                        modifier = Modifier.testTag("toggle_${feature.key}")
                    )
                }
            }
        }
    }
}

@Composable
fun ProminentDisclosureDialog(
    permissionType: RuntimePermissionType,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val (title, body) = when (permissionType) {
        RuntimePermissionType.BLUETOOTH_HID ->
            stringResource(R.string.disclosure_bluetooth_title) to stringResource(R.string.disclosure_bluetooth_body)
        RuntimePermissionType.MICROPHONE_LOCAL ->
            stringResource(R.string.disclosure_mic_title) to stringResource(R.string.disclosure_mic_body)
        RuntimePermissionType.CAMERA_LOCAL ->
            stringResource(R.string.disclosure_camera_title) to stringResource(R.string.disclosure_camera_body)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("disclosure_confirm_button")
            ) {
                Text("Allow & Continue")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("disclosure_cancel_button")
            ) {
                Text("Not Now")
            }
        }
    )
}

/**
 * Hardware Phosphor-Graticule Dual-Trace Oscilloscope with cubic smoothing.
 */
@Composable
fun TelemetrySparklineCanvas(
    primarySeries: List<Float>,
    secondarySeries: List<Float>,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalC0nX0leColors.current
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ext.recessedWell)
            .border(1.dp, ext.bezelHairline, RoundedCornerShape(8.dp))
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // Phosphor oscilloscope graticule grid
        for (c in 1..7) {
            val gx = w * (c / 8f)
            drawLine(ext.bezelHairline.copy(alpha = 0.55f), Offset(gx, 0f), Offset(gx, h), 1f)
        }
        for (r in 1..3) {
            val gy = h * (r / 4f)
            drawLine(
                color = if (r == 2) ext.bezelHairline else ext.bezelHairline.copy(alpha = 0.45f),
                start = Offset(0f, gy),
                end = Offset(w, gy),
                strokeWidth = if (r == 2) 1.4f else 1f
            )
        }

        fun drawSmoothTrace(samples: List<Float>, color: Color, strokeWidth: Float) {
            if (samples.size < 2) return
            val path = Path()
            val stepX = w / (samples.size - 1).coerceAtLeast(1)
            val points = samples.mapIndexed { idx, v ->
                Offset(idx * stepX, (midY - (v.coerceIn(-4f, 4f) / 4f) * (h * 0.42f)))
            }
            path.moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val cx = (prev.x + curr.x) / 2f
                path.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
            }
            drawPath(path, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        drawSmoothTrace(secondarySeries, secondaryColor.copy(alpha = 0.42f), 1.6f)
        drawSmoothTrace(primarySeries, primaryColor, 2.5f)
    }
}

@Composable
fun ResponseCurveCanvas(
    curve: ResponseCurve,
    deadzone: Float,
    outerDeadzone: Float,
    exponent: Float,
    modifier: Modifier = Modifier
) {
    val ext = LocalC0nX0leColors.current
    val accent = MaterialTheme.colorScheme.primary
    val deadzoneTint = MaterialTheme.colorScheme.error.copy(alpha = 0.16f)

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ext.recessedWell)
            .border(1.dp, ext.bezelHairline, RoundedCornerShape(8.dp))
    ) {
        val w = size.width
        val h = size.height
        val pad = 10f
        val plotW = w - pad * 2f
        val plotH = h - pad * 2f

        for (i in 1..3) {
            val gx = pad + plotW * (i / 4f)
            val gy = pad + plotH * (i / 4f)
            drawLine(ext.bezelHairline.copy(alpha = 0.6f), Offset(gx, pad), Offset(gx, h - pad), 1f)
            drawLine(ext.bezelHairline.copy(alpha = 0.6f), Offset(pad, gy), Offset(w - pad, gy), 1f)
        }

        val dzWidth = plotW * deadzone.coerceIn(0f, 0.35f)
        drawRect(deadzoneTint, topLeft = Offset(pad, pad), size = Size(dzWidth, plotH))

        drawLine(
            color = ext.bezelHairline,
            start = Offset(pad, h - pad),
            end = Offset(w - pad, pad),
            strokeWidth = 1.2f
        )

        val path = Path()
        val steps = 48
        for (i in 0..steps) {
            val xIn = i / steps.toFloat()
            val (yOut, _) = StickCurveMath.shapeAxis(xIn, 0f, deadzone, outerDeadzone, curve, exponent)
            val px = pad + xIn * plotW
            val py = h - pad - yOut.coerceIn(0f, 1f) * plotH
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path, color = accent, style = Stroke(width = 2.6f, cap = StrokeCap.Round))
    }
}

@Composable
fun GyroAttitudeCanvas(
    pitchDeg: Float,
    rollDeg: Float,
    modifier: Modifier = Modifier,
    inverted: Boolean = false
) {
    val ext = LocalC0nX0leColors.current
    val accent = if (inverted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f - 3f
        val c = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF171E2C), Color(0xFF06080D)), c, r),
            radius = r,
            center = c
        )
        drawCircle(
            color = if (inverted) accent.copy(alpha = 0.65f) else ext.bezelHairline,
            radius = r,
            center = c,
            style = Stroke(1.6f)
        )
        // Outer degree ticks every 30°
        for (k in 0 until 12) {
            val a = k * (Math.PI / 6.0)
            val major = k % 3 == 0
            val innerFrac = if (major) 0.78f else 0.88f
            drawLine(
                color = if (major) accent.copy(alpha = 0.55f) else ext.bezelHairline.copy(alpha = 0.8f),
                start = Offset(c.x + (cos(a) * (r * innerFrac)).toFloat(), c.y + (sin(a) * (r * innerFrac)).toFloat()),
                end = Offset(c.x + (cos(a) * r).toFloat(), c.y + (sin(a) * r).toFloat()),
                strokeWidth = if (major) 1.7f else 1.0f
            )
        }

        val rad = Math.toRadians(rollDeg.toDouble())
        val pitchShift = (pitchDeg / 60f).coerceIn(-0.6f, 0.6f) * r * 0.52f
        val dx = (cos(rad) * r * 0.72f).toFloat()
        val dy = (sin(rad) * r * 0.72f).toFloat()
        // Subtle pitch ladder bars
        val perpX = (-sin(rad) * r * 0.22f).toFloat()
        val perpY = (cos(rad) * r * 0.22f).toFloat()
        drawLine(
            color = accent.copy(alpha = 0.28f),
            start = Offset(c.x - dx * 0.42f + perpX, c.y - dy * 0.42f + perpY + pitchShift),
            end = Offset(c.x + dx * 0.42f + perpX, c.y + dy * 0.42f + perpY + pitchShift),
            strokeWidth = 1.2f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent.copy(alpha = 0.28f),
            start = Offset(c.x - dx * 0.42f - perpX, c.y - dy * 0.42f - perpY + pitchShift),
            end = Offset(c.x + dx * 0.42f - perpX, c.y + dy * 0.42f - perpY + pitchShift),
            strokeWidth = 1.2f,
            cap = StrokeCap.Round
        )
        // Primary horizon bar
        drawLine(
            color = accent.copy(alpha = 0.92f),
            start = Offset(c.x - dx, c.y - dy + pitchShift),
            end = Offset(c.x + dx, c.y + dy + pitchShift),
            strokeWidth = 2.0f,
            cap = StrokeCap.Round
        )
        drawCircle(accent, radius = 2.5f, center = c)
    }
}

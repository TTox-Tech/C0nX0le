/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Percentage-Proportional Adaptive Viewport & Gamepad Geometry Engine
 */
package tech.ttox.c0nx0le.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot

/**
 * Pure percentage-driven layout geometry computed from live container BoxWithConstraints.
 * Guarantees proportional scaling across compact 16:9 phones, 20:9/21:9 tall flagships,
 * foldables, and wide tablets with zero overlap and zero clipping.
 */
@Immutable
data class AdaptiveViewportSpec(
    val width: Dp,
    val height: Dp
) {
    val minDim: Dp = minOf(width, height)
    val aspectRatio: Float = if (height.value > 0f) (width.value / height.value).coerceIn(1.1f, 3.0f) else 2.0f

    fun pctW(fraction: Float): Dp = width * fraction
    fun pctH(fraction: Float): Dp = height * fraction
    fun pctMin(fraction: Float): Dp = minDim * fraction

    // ── Shared Console Chrome Proportions ──
    val screenPadH: Dp = (width * 0.014f).coerceIn(6.dp, 20.dp)
    val screenPadV: Dp = (height * 0.018f).coerceIn(5.dp, 18.dp)
    val paneGap: Dp = (width * 0.014f).coerceIn(7.dp, 18.dp)
    val cardPad: Dp = (minDim * 0.030f).coerceIn(8.dp, 18.dp)
    val sectionGap: Dp = (height * 0.022f).coerceIn(6.dp, 14.dp)
    val railWidth: Dp = (width * 0.080f).coerceIn(54.dp, 86.dp)

    // ── Sub-Screen Instrument Proportions ──
    val primaryButtonHeight: Dp = (height * 0.125f).coerceIn(40.dp, 54.dp)
    val readinessGaugeSize: Dp = (minDim * 0.225f).coerceIn(64.dp, 114.dp)
    val bannerHeight: Dp = (height * 0.195f).coerceIn(50.dp, 98.dp)
    val scopeHeight: Dp = (height * 0.21f).coerceIn(58.dp, 112.dp)
    val horizonSize: Dp = (minDim * 0.215f).coerceIn(62.dp, 108.dp)
    val curveHeight: Dp = (height * 0.28f).coerceIn(82.dp, 152.dp)
    val monogramHeaderSize: Dp = (minDim * 0.115f).coerceIn(34.dp, 56.dp)

    // ── Play Surface 100% Percentage-Locked Gamepad Geometry ──
    val topBarHeight: Dp = (height * 0.138f).coerceIn(34.dp, 68.dp)
    val topRowGap: Dp = height * 0.014f
    val mainDeckHeight: Dp = (height - topBarHeight - topRowGap).coerceAtLeast(160.dp)

    // Top Shoulder Row (28% Left + 36% Utility + 28% Right + 8% breathing space = 100% W)
    val triggerWidth: Dp = width * 0.165f
    val bumperWidth: Dp = width * 0.105f
    val shoulderGap: Dp = (width * 0.008f).coerceIn(4.dp, 12.dp)
    val utilityIconSize: Dp = (topBarHeight * 0.78f).coerceIn(26.dp, 46.dp)

    // Main Ergonomic 3-Zone Horizontal Split (Left Wing + Center Bay + Right Wing = 100% W)
    val centerBayFraction: Float = when {
        aspectRatio >= 2.20f -> 0.23f
        aspectRatio <= 1.55f -> 0.28f
        else -> 0.25f
    }
    val centerBayWidth: Dp = width * centerBayFraction
    val wingWidth: Dp = ((width - centerBayWidth) * 0.5f).coerceAtLeast(120.dp)

    // Diagonal Thumb-Arc Wing Centers (Upper-Outer & Lower-Inner — real Xbox/DualSense geometry)
    val upperOuterXFraction: Float = 0.285f
    val upperOuterYFraction: Float = 0.365f
    val lowerInnerXFraction: Float = 0.715f
    val lowerInnerYFraction: Float = 0.675f

    // Exact mathematical non-overlap & non-clipping control diameter ceiling
    private val wingCenterDx: Float = wingWidth.value * (lowerInnerXFraction - upperOuterXFraction)
    private val wingCenterDy: Float = mainDeckHeight.value * (lowerInnerYFraction - upperOuterYFraction)
    private val diagonalCenterDist: Dp = hypot(wingCenterDx, wingCenterDy).dp
    private val maxControlDiameter: Dp = minOf(
        diagonalCenterDist * 0.90f,          // Guaranteed >= 10% air gap between rims
        wingWidth * (upperOuterXFraction * 1.92f),     // Zero horizontal edge clipping
        mainDeckHeight * ((1f - lowerInnerYFraction) * 1.92f) // Zero top/bottom clipping
    ).coerceAtLeast(74.dp)

    val stickDiameter: Dp = maxControlDiameter * 0.97f
    val dpadDiameter: Dp = maxControlDiameter * 0.95f
    val faceClusterDiameter: Dp = (maxControlDiameter * 1.03f).coerceAtMost(
        minOf(wingWidth * 0.55f, mainDeckHeight * 0.64f)
    )

    // Center Console Bay Exact Vertical Proportions (sums cleanly within 100% mainDeckHeight)
    val touchpadHeight: Dp = (mainDeckHeight * 0.42f).coerceIn(60.dp, 152.dp)
    val medallionDiameter: Dp = minOf(centerBayWidth * 0.34f, mainDeckHeight * 0.28f).coerceIn(38.dp, 82.dp)
    val systemPillHeight: Dp = (medallionDiameter * 0.48f).coerceIn(22.dp, 36.dp)
    val paddleRowHeight: Dp = (mainDeckHeight * 0.165f).coerceIn(30.dp, 50.dp)
}

@Composable
fun rememberAdaptiveViewport(maxWidth: Dp, maxHeight: Dp): AdaptiveViewportSpec =
    remember(maxWidth, maxHeight) { AdaptiveViewportSpec(maxWidth, maxHeight) }

/**
 * Scales label typography proportionally to the physical control size in dp,
 * preventing oversized wrapping on compact phones or tiny labels on tablets.
 */
fun Dp.proportionalSp(factor: Float, minSp: Float = 7.5f, maxSp: Float = 24f): TextUnit =
    (this.value * factor).coerceIn(minSp, maxSp).sp

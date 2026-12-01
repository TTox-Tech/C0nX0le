/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — Fluid Responsive Window-Class & Percentage-Proportional Viewport Engine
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
 * Material 3 canonical window width breakpoints for fluid mobile, foldable, and tablet adaptation.
 */
enum class WindowWidthClass {
    COMPACT,   // < 600dp (Portrait phones & narrow split-screen)
    MEDIUM,    // 600dp..839dp (Landscape phones & inner foldable displays)
    EXPANDED   // >= 840dp (Large tablets, Chromebooks & wide landscape phones)
}

/**
 * Unified fluid layout geometry computed directly from live container BoxWithConstraints.
 * Drives both Gold-Standard Material 3 responsive menus (Portrait + Landscape) and
 * the 100% percentage-locked CNC Landscape Gamepad / Desktop Trackpad cockpit.
 */
@Immutable
data class AdaptiveViewportSpec(
    val width: Dp,
    val height: Dp
) {
    val minDim: Dp = minOf(width, height)
    val isPortrait: Boolean = height >= width
    val widthClass: WindowWidthClass = when {
        width < 600.dp -> WindowWidthClass.COMPACT
        width < 840.dp -> WindowWidthClass.MEDIUM
        else -> WindowWidthClass.EXPANDED
    }

    /** Compact/Portrait uses bottom NavigationBar; Medium/Expanded landscape uses left NavigationRail. */
    val useBottomBar: Boolean = widthClass == WindowWidthClass.COMPACT || isPortrait
    /** Two-pane side-by-side layout activates only when width comfortably supports dual columns. */
    val useTwoPane: Boolean = width >= 660.dp && !isPortrait
    val maxReadableContentWidth: Dp = 720.dp

    val aspectRatio: Float = if (height.value > 0f) (width.value / height.value).coerceIn(0.45f, 3.0f) else 2.0f

    fun pctW(fraction: Float): Dp = width * fraction
    fun pctH(fraction: Float): Dp = height * fraction
    fun pctMin(fraction: Float): Dp = minDim * fraction

    // ── Gold-Standard Material 3 Fluid Menu Proportions (8dp Grid) ──
    val screenPadH: Dp = when (widthClass) {
        WindowWidthClass.COMPACT -> 16.dp
        WindowWidthClass.MEDIUM -> 16.dp
        WindowWidthClass.EXPANDED -> 22.dp
    }
    val screenPadV: Dp = when (widthClass) {
        WindowWidthClass.COMPACT -> 14.dp
        WindowWidthClass.MEDIUM -> 12.dp
        WindowWidthClass.EXPANDED -> 16.dp
    }
    val paneGap: Dp = when (widthClass) {
        WindowWidthClass.COMPACT -> 14.dp
        WindowWidthClass.MEDIUM -> 14.dp
        WindowWidthClass.EXPANDED -> 18.dp
    }
    val cardPad: Dp = when (widthClass) {
        WindowWidthClass.COMPACT -> 16.dp
        WindowWidthClass.MEDIUM -> 14.dp
        WindowWidthClass.EXPANDED -> 18.dp
    }
    val sectionGap: Dp = when (widthClass) {
        WindowWidthClass.COMPACT -> 14.dp
        WindowWidthClass.MEDIUM -> 12.dp
        WindowWidthClass.EXPANDED -> 16.dp
    }
    val railWidth: Dp = (width * 0.088f).coerceIn(68.dp, 88.dp)

    // ── Sub-Screen Instrument Proportions (Accessible >= 48dp Primary Controls) ──
    val primaryButtonHeight: Dp = if (isPortrait) 52.dp else 48.dp
    val readinessGaugeSize: Dp = if (isPortrait) 96.dp else (minDim * 0.24f).coerceIn(72.dp, 114.dp)
    val bannerHeight: Dp = if (isPortrait) 156.dp else (height * 0.24f).coerceIn(88.dp, 136.dp)
    val scopeHeight: Dp = if (isPortrait) 104.dp else (height * 0.23f).coerceIn(72.dp, 118.dp)
    val horizonSize: Dp = if (isPortrait) 96.dp else (minDim * 0.23f).coerceIn(72.dp, 112.dp)
    val curveHeight: Dp = if (isPortrait) 148.dp else (height * 0.30f).coerceIn(96.dp, 156.dp)
    val monogramHeaderSize: Dp = if (isPortrait) 48.dp else (minDim * 0.12f).coerceIn(38.dp, 56.dp)

    // ── Play Surface 100% Percentage-Locked Landscape Gamepad Geometry (Unchanged) ──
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
        diagonalCenterDist * 0.90f,
        wingWidth * (upperOuterXFraction * 1.92f),
        mainDeckHeight * ((1f - lowerInnerYFraction) * 1.92f)
    ).coerceAtLeast(74.dp)

    val stickDiameter: Dp = maxControlDiameter * 0.97f
    val dpadDiameter: Dp = maxControlDiameter * 0.95f
    val faceClusterDiameter: Dp = (maxControlDiameter * 1.03f).coerceAtMost(
        minOf(wingWidth * 0.55f, mainDeckHeight * 0.64f)
    )

    // Center Console Bay Exact Vertical Proportions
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

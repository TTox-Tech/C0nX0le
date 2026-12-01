/*
 * Copyright (c) TTox.Tech — https://www.ttox.tech | contact@ttox.tech
 * C0nX0le — CNC Stealth Industrial Theme System (4-Tier Obsidian-Titanium & Tabular Monospace)
 */
package tech.ttox.c0nx0le.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tech.ttox.c0nx0le.R
import tech.ttox.c0nx0le.model.ControllerSkin

val ChakraPetchFamily = FontFamily(
    Font(R.font.chakra_petch, FontWeight.Normal),
    Font(R.font.chakra_petch, FontWeight.Medium),
    Font(R.font.chakra_petch, FontWeight.SemiBold),
    Font(R.font.chakra_petch, FontWeight.Bold)
)

val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

data class C0nX0leExtendedColors(
    val chassisGlow: Color,
    val bezelHairline: Color,
    val specularTop: Color,
    val recessedWell: Color,
    val readyStatus: Color,
    val fallbackStatus: Color,
    val unsupportedSurface: Color,
    val faceSouth: Color,
    val faceEast: Color,
    val faceWest: Color,
    val faceNorth: Color,
    val isOledStealth: Boolean = false,
    val isHighContrast: Boolean = false
)

val LocalC0nX0leColors = staticCompositionLocalOf {
    C0nX0leExtendedColors(
        chassisGlow = Color(0xFFB5F45A),
        bezelHairline = Color(0xFF2A332D),
        specularTop = Color(0x28FFFFFF),
        recessedWell = Color(0xFF0B0E0C),
        readyStatus = Color(0xFFB5F45A),
        fallbackStatus = Color(0xFFF5A623),
        unsupportedSurface = Color(0xFF151A17),
        faceSouth = Color(0xFF2CE64B),
        faceEast = Color(0xFFFF3B5C),
        faceWest = Color(0xFF2E9BFF),
        faceNorth = Color(0xFFFFB020)
    )
}

// C0nX0le brand scheme (default skin): Graphite ground, Volt as the single accent, Chalk type, Alloy secondary type.
// Tier 0 (Recess): #0B0E0C -> Tier 1 (Deck): #111512 -> Tier 2 (Graphite): #141815 -> Tier 3 (Chassis): #26312B
private val TacticalCarbonScheme = darkColorScheme(
    primary = Color(0xFFB5F45A),
    onPrimary = Color(0xFF141815),
    primaryContainer = Color(0xFF26381A),
    onPrimaryContainer = Color(0xFFDDFBB0),
    secondary = Color(0xFFF5A623),
    onSecondary = Color(0xFF241600),
    secondaryContainer = Color(0xFF332308),
    onSecondaryContainer = Color(0xFFFFDFA8),
    tertiary = Color(0xFFFF4567),
    onTertiary = Color(0xFF2A0009),
    tertiaryContainer = Color(0xFF3B1019),
    onTertiaryContainer = Color(0xFFFFB8C6),
    background = Color(0xFF0B0E0C),
    onBackground = Color(0xFFEDF0E6),
    surface = Color(0xFF111512),
    onSurface = Color(0xFFEDF0E6),
    surfaceVariant = Color(0xFF1C231F),
    onSurfaceVariant = Color(0xFFA8B3A2),
    surfaceContainerLowest = Color(0xFF0B0E0C),
    surfaceContainerLow = Color(0xFF111512),
    surfaceContainer = Color(0xFF141815),
    surfaceContainerHigh = Color(0xFF1A201C),
    surfaceContainerHighest = Color(0xFF26312B),
    outline = Color(0xFF2F3A33),
    outlineVariant = Color(0xFF212923),
    error = Color(0xFFFF4D6D),
    onError = Color(0xFF2A000A)
)

private val XboxVelocityScheme = darkColorScheme(
    primary = Color(0xFF22E554),
    onPrimary = Color(0xFF002109),
    primaryContainer = Color(0xFF0C3116),
    onPrimaryContainer = Color(0xFFB8FFC7),
    secondary = Color(0xFFA3E635),
    onSecondary = Color(0xFF182600),
    secondaryContainer = Color(0xFF24340A),
    onSecondaryContainer = Color(0xFFE0FFA6),
    tertiary = Color(0xFFFF6347),
    onTertiary = Color(0xFF2B0800),
    tertiaryContainer = Color(0xFF42170E),
    onTertiaryContainer = Color(0xFFFFC5BA),
    background = Color(0xFF060A07),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF0C120E),
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = Color(0xFF152019),
    onSurfaceVariant = Color(0xFF89A996),
    surfaceContainerLowest = Color(0xFF060A07),
    surfaceContainerLow = Color(0xFF0C120E),
    surfaceContainer = Color(0xFF101813),
    surfaceContainerHigh = Color(0xFF152019),
    surfaceContainerHighest = Color(0xFF1C2B22),
    outline = Color(0xFF284231),
    outlineVariant = Color(0xFF19291F),
    error = Color(0xFFFF5A47),
    onError = Color(0xFF2B0700)
)

private val PlayStationPulseScheme = darkColorScheme(
    primary = Color(0xFF3399FF),
    onPrimary = Color(0xFF001A36),
    primaryContainer = Color(0xFF0B2748),
    onPrimaryContainer = Color(0xFFC7E4FF),
    secondary = Color(0xFFE879F9),
    onSecondary = Color(0xFF2C0333),
    secondaryContainer = Color(0xFF3E1047),
    onSecondaryContainer = Color(0xFFFAD4FF),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF001F2D),
    tertiaryContainer = Color(0xFF0B2E3E),
    onTertiaryContainer = Color(0xFFC2ECFF),
    background = Color(0xFF060911),
    onBackground = Color(0xFFF0F7FF),
    surface = Color(0xFF0C111C),
    onSurface = Color(0xFFF0F7FF),
    surfaceVariant = Color(0xFF161F33),
    onSurfaceVariant = Color(0xFF8CA2C4),
    surfaceContainerLowest = Color(0xFF060911),
    surfaceContainerLow = Color(0xFF0C111C),
    surfaceContainer = Color(0xFF101726),
    surfaceContainerHigh = Color(0xFF161F33),
    surfaceContainerHighest = Color(0xFF1E2A42),
    outline = Color(0xFF2A3B5E),
    outlineVariant = Color(0xFF1A253D),
    error = Color(0xFFFF5C8A),
    onError = Color(0xFF2B0010)
)

private val OledStealthScheme = darkColorScheme(
    primary = Color(0xFF00C2D9),
    onPrimary = Color(0xFF00181C),
    primaryContainer = Color(0xFF071F24),
    onPrimaryContainer = Color(0xFF8BEAF5),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0B1018),
    secondaryContainer = Color(0xFF15181F),
    onSecondaryContainer = Color(0xFFD8E1EC),
    tertiary = Color(0xFFE11D48),
    onTertiary = Color(0xFF240009),
    tertiaryContainer = Color(0xFF2E0812),
    onTertiaryContainer = Color(0xFFFFA8BA),
    background = Color(0xFF000000),
    onBackground = Color(0xFFD1DAE5),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFD1DAE5),
    surfaceVariant = Color(0xFF0E0F13),
    onSurfaceVariant = Color(0xFF7B8494),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF040406),
    surfaceContainer = Color(0xFF08080B),
    surfaceContainerHigh = Color(0xFF0E0E13),
    surfaceContainerHighest = Color(0xFF15151C),
    outline = Color(0xFF22232D),
    outlineVariant = Color(0xFF14141B),
    error = Color(0xFFE11D48),
    onError = Color(0xFF240009)
)

private val HighContrastA11yScheme = darkColorScheme(
    primary = Color(0xFFFFD600),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF3A3000),
    onPrimaryContainer = Color(0xFFFFF3A3),
    secondary = Color(0xFF00E5FF),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF00373E),
    onSecondaryContainer = Color(0xFFB5F8FF),
    tertiary = Color(0xFFFF7043),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF47190B),
    onTertiaryContainer = Color(0xFFFFCCBC),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF080808),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF1E1E1E),
    onSurfaceVariant = Color(0xFFE6E6E6),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0D0D0D),
    surfaceContainer = Color(0xFF141414),
    surfaceContainerHigh = Color(0xFF1E1E1E),
    surfaceContainerHighest = Color(0xFF2A2A2A),
    outline = Color(0xFFFFFFFF),
    outlineVariant = Color(0xFF757575),
    error = Color(0xFFFF5252),
    onError = Color(0xFF000000)
)

val C0nX0leTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = ChakraPetchFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.6.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = ChakraPetchFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.5.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = ChakraPetchFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.4.sp
    ),
    titleLarge = TextStyle(
        fontFamily = ChakraPetchFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.35.sp
    ),
    titleMedium = TextStyle(
        fontFamily = ChakraPetchFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.3.sp
    ),
    titleSmall = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        lineHeight = 17.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 15.5.sp
    ),
    labelLarge = TextStyle(
        fontFamily = ChakraPetchFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.9.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.45.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 9.5.sp,
        lineHeight = 12.5.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    )
)

val C0nX0leShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun C0nX0leTheme(
    skin: ControllerSkin = ControllerSkin.TACTICAL_CARBON,
    content: @Composable () -> Unit
) {
    val scheme: ColorScheme = when (skin) {
        ControllerSkin.TACTICAL_CARBON -> TacticalCarbonScheme
        ControllerSkin.XBOX_VELOCITY -> XboxVelocityScheme
        ControllerSkin.PLAYSTATION_PULSE -> PlayStationPulseScheme
        ControllerSkin.OLED_STEALTH -> OledStealthScheme
        ControllerSkin.HIGH_CONTRAST_A11Y -> HighContrastA11yScheme
    }

    val extended = when (skin) {
        ControllerSkin.TACTICAL_CARBON -> C0nX0leExtendedColors(
            chassisGlow = Color(0xFFB5F45A),
            bezelHairline = Color(0xFF2A332D),
            specularTop = Color(0x26FFFFFF),
            recessedWell = Color(0xFF0B0E0C),
            readyStatus = Color(0xFFB5F45A),
            fallbackStatus = Color(0xFFF5A623),
            unsupportedSurface = Color(0xFF151A17),
            faceSouth = Color(0xFF2CE64B),
            faceEast = Color(0xFFFF3B5C),
            faceWest = Color(0xFF2E9BFF),
            faceNorth = Color(0xFFFFB020)
        )
        ControllerSkin.XBOX_VELOCITY -> C0nX0leExtendedColors(
            chassisGlow = Color(0xFF22E554),
            bezelHairline = Color(0xFF213628),
            specularTop = Color(0x24FFFFFF),
            recessedWell = Color(0xFF060A07),
            readyStatus = Color(0xFF22E554),
            fallbackStatus = Color(0xFFFFC107),
            unsupportedSurface = Color(0xFF0E1510),
            faceSouth = Color(0xFF22E554),
            faceEast = Color(0xFFFF4D4D),
            faceWest = Color(0xFF2E9BFF),
            faceNorth = Color(0xFFFFD600)
        )
        ControllerSkin.PLAYSTATION_PULSE -> C0nX0leExtendedColors(
            chassisGlow = Color(0xFF3399FF),
            bezelHairline = Color(0xFF233252),
            specularTop = Color(0x26FFFFFF),
            recessedWell = Color(0xFF060911),
            readyStatus = Color(0xFF38BDF8),
            fallbackStatus = Color(0xFFE879F9),
            unsupportedSurface = Color(0xFF0E1422),
            faceSouth = Color(0xFF60A5FA),
            faceEast = Color(0xFFFF5C8A),
            faceWest = Color(0xFFE879F9),
            faceNorth = Color(0xFF34D399)
        )
        ControllerSkin.OLED_STEALTH -> C0nX0leExtendedColors(
            chassisGlow = Color(0xFF00C2D9),
            bezelHairline = Color(0xFF1D1E27),
            specularTop = Color(0x18FFFFFF),
            recessedWell = Color(0xFF000000),
            readyStatus = Color(0xFF22C55E),
            fallbackStatus = Color(0xFFEAB308),
            unsupportedSurface = Color(0xFF08080B),
            faceSouth = Color(0xFF22C55E),
            faceEast = Color(0xFFE11D48),
            faceWest = Color(0xFF3B82F6),
            faceNorth = Color(0xFFEAB308),
            isOledStealth = true
        )
        ControllerSkin.HIGH_CONTRAST_A11Y -> C0nX0leExtendedColors(
            chassisGlow = Color(0xFFFFD600),
            bezelHairline = Color(0xFFFFFFFF),
            specularTop = Color(0x55FFFFFF),
            recessedWell = Color(0xFF000000),
            readyStatus = Color(0xFF00FF66),
            fallbackStatus = Color(0xFFFFD600),
            unsupportedSurface = Color(0xFF121212),
            faceSouth = Color(0xFF00FF66),
            faceEast = Color(0xFFFF5252),
            faceWest = Color(0xFF00E5FF),
            faceNorth = Color(0xFFFFD600),
            isHighContrast = true
        )
    }

    CompositionLocalProvider(LocalC0nX0leColors provides extended) {
        MaterialTheme(
            colorScheme = scheme,
            typography = C0nX0leTypography,
            shapes = C0nX0leShapes,
            content = content
        )
    }
}

package com.annonymous.gambartulis.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Unified neutral-dark camera utility palette.
 * Neutral charcoal surfaces let the live viewfinder and captured photos lead;
 * amber is reserved for active camera states and green/amber/red for GPS telemetry.
 */
object IFLabColors {
    // Pure black OLED canvas for viewfinder and full-bleed photo preview
    val CameraCanvas = Color(0xFF000000)
    val CameraChrome = Color(0xFF14161A)
    val CameraChromeBorder = Color(0x24FFFFFF)

    // Quiet IFLab brand identity tint (used sparingly, never on generic icon boxes)
    val BrandIndigo = Color(0xFF8CA6FF)
    val BrandIndigoMuted = Color(0xFF2B3866)

    // Semantic telemetry & camera state colors
    val CameraAmber = Color(0xFFFBBF24)
    val GpsLocked = Color(0xFF4ADE80)
    val GpsSearching = Color(0xFFF59E0B)
    val GpsError = Color(0xFFF87171)
}

object IFLabTextStyles {
    val MonoValue = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    )

    val MonoCompact = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
}

private val NeutralDarkColors = darkColorScheme(
    primary = Color(0xFFF4F5F7),
    onPrimary = Color(0xFF0D0E11),
    primaryContainer = Color(0xFF282C34),
    onPrimaryContainer = Color(0xFFF4F5F7),
    secondary = IFLabColors.BrandIndigo,
    onSecondary = Color(0xFF0E1B47),
    secondaryContainer = Color(0xFF1D243B),
    onSecondaryContainer = Color(0xFFDDE5FF),
    tertiary = IFLabColors.CameraAmber,
    onTertiary = Color(0xFF1F1600),
    tertiaryContainer = Color(0xFF33280B),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF090A0C),
    onBackground = Color(0xFFF4F5F7),
    surface = Color(0xFF101114),
    onSurface = Color(0xFFF4F5F7),
    surfaceVariant = Color(0xFF1C1E24),
    onSurfaceVariant = Color(0xFF9A9FA9),
    surfaceContainerLowest = Color(0xFF060708),
    surfaceContainerLow = Color(0xFF121418),
    surfaceContainer = Color(0xFF17191E),
    surfaceContainerHigh = Color(0xFF20232A),
    surfaceContainerHighest = Color(0xFF2A2E37),
    outline = Color(0xFF3E434F),
    outlineVariant = Color(0xFF242730),
    error = Color(0xFFF87171),
    onError = Color(0xFF3B0808),
    errorContainer = Color(0xFF471316),
    onErrorContainer = Color(0xFFFECACA)
)

private val IFLabTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun IFLabTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeutralDarkColors,
        typography = IFLabTypography,
        content = content
    )
}

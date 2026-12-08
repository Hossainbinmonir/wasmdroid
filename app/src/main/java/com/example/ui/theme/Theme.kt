package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object WasmdroidPalette {
    val GateBackground = Color(0xFF121316)
    val GateTrack = Color(0xFF252A32)
    val GateMutedText = Color(0xFF9EA5B0)
    val OlivePrimary = Color(0xFF4B6D34)
    val OliveBright = Color(0xFF5A823F)
    val OliveOnLight = Color(0xFF1A2215)
    val CloudflareOrange = Color(0xFFF38020)
    val CloudflareGold = Color(0xFFFAAE40)
    val CaptchaCardBg = Color(0xFFFAFAFA)
    val CaptchaCardBorder = Color(0xFFDADCE0)
    val CaptchaCardText = Color(0xFF202124)

    val WallpaperTopLeft = Color(0xFFCBD2F0)
    val WallpaperTopRight = Color(0xFFEED3C4)
    val WallpaperMid = Color(0xFFE0DDEE)
    val WallpaperBottomRight = Color(0xFFD2E4DC)
    val WallpaperBottomLeft = Color(0xFFD4DAF2)

    val DrawerSurface = Color(0xFFC8CADC)
    val DrawerSearchPill = Color(0xFFE2E4EE)
    val ClockSlate = Color(0xFF3E4468)
    val PhoneFrameBlue = Color(0xFF3E56C4)
    val NavBarIcon = Color(0xFF5B5F6B)
}

private val LightColorScheme = lightColorScheme(
    primary = WasmdroidPalette.OlivePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE7B8),
    onPrimaryContainer = Color(0xFF14210B),
    secondary = Color(0xFF495377),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBE1FF),
    onSecondaryContainer = Color(0xFF1D2646),
    background = WasmdroidPalette.GateBackground,
    onBackground = Color(0xFFEAECEF),
    surface = Color(0xFFF4F5FA),
    onSurface = Color(0xFF1A1C22),
    surfaceVariant = Color(0xFFE1E3EE),
    onSurfaceVariant = Color(0xFF464955),
    outline = Color(0xFF767A88)
)

private val DarkColorScheme = darkColorScheme(
    primary = WasmdroidPalette.OliveBright,
    onPrimary = Color(0xFF0E1807),
    primaryContainer = Color(0xFF344E23),
    onPrimaryContainer = Color(0xFFD4F0BE),
    secondary = Color(0xFFB5C4FF),
    onSecondary = Color(0xFF1B274C),
    background = WasmdroidPalette.GateBackground,
    onBackground = Color(0xFFEAECEF),
    surface = Color(0xFF1B1E24),
    onSurface = Color(0xFFEAECEF),
    surfaceVariant = Color(0xFF272B34),
    onSurfaceVariant = Color(0xFFB8BECB),
    outline = Color(0xFF4E5563)
)

val WasmdroidShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun WasmdroidTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = WasmdroidTypography,
        shapes = WasmdroidShapes,
        content = content
    )
}

package com.northfield.policyscope.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val Slate50 = Color(0xFFF8FAFC)
val Slate100 = Color(0xFFF1F5F9)
val Slate200 = Color(0xFFE2E8F0)
val Slate300 = Color(0xFFCBD5E1)
val Slate600 = Color(0xFF475569)
val Slate700 = Color(0xFF334155)
val Slate800 = Color(0xFF1E293B)
val Slate900 = Color(0xFF0F172A)
val Slate950 = Color(0xFF0B1120)

val Cobalt700 = Color(0xFF0369A1)
val Cobalt100 = Color(0xFFE0F2FE)
val Cobalt900 = Color(0xFF0C4A6E)
val Sky400 = Color(0xFF38BDF8)
val Sky950 = Color(0xFF082F49)

val UnderwriterBlue = Color(0xFF1E40AF)
val UnderwriterBlueSoft = Color(0xFFDBEAFE)
val UnderwriterBlueLight = Color(0xFF93C5FD)

val ExposureRed = Color(0xFFDC2626)
val ExposureRedContainer = Color(0xFFFEE2E2)
val ExposureRedDarkContainer = Color(0xFF7F1D1D)
val ExposureRedLight = Color(0xFFFCA5A5)

val SafeEmerald = Color(0xFF047857)
val SafeEmeraldContainer = Color(0xFFD1FAE5)
val SafeEmeraldLight = Color(0xFF34D399)
val WarningAmber = Color(0xFFB45309)
val WarningAmberLight = Color(0xFFFBBF24)

val PolicyScopeLightColorScheme = lightColorScheme(
    primary = Cobalt700,
    onPrimary = Color.White,
    primaryContainer = Cobalt100,
    onPrimaryContainer = Cobalt900,
    secondary = UnderwriterBlue,
    onSecondary = Color.White,
    secondaryContainer = UnderwriterBlueSoft,
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = SafeEmerald,
    onTertiary = Color.White,
    tertiaryContainer = SafeEmeraldContainer,
    onTertiaryContainer = Color(0xFF064E3B),
    background = Slate50,
    onBackground = Slate900,
    surface = Slate50,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Slate100,
    surfaceContainer = Slate200,
    outline = Slate300,
    outlineVariant = Slate200,
    error = ExposureRed,
    onError = Color.White,
    errorContainer = ExposureRedContainer,
    onErrorContainer = ExposureRedDarkContainer,
)

val PolicyScopeDarkColorScheme = darkColorScheme(
    primary = Sky400,
    onPrimary = Sky950,
    primaryContainer = Color(0xFF075985),
    onPrimaryContainer = Cobalt100,
    secondary = UnderwriterBlueLight,
    onSecondary = Slate900,
    secondaryContainer = Color(0xFF1E3A8A),
    onSecondaryContainer = UnderwriterBlueSoft,
    tertiary = SafeEmeraldLight,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF065F46),
    onTertiaryContainer = SafeEmeraldContainer,
    background = Slate900,
    onBackground = Slate50,
    surface = Slate900,
    onSurface = Slate50,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate300,
    surfaceContainerLowest = Slate950,
    surfaceContainerLow = Slate800,
    surfaceContainer = Slate700,
    outline = Slate700,
    outlineVariant = Slate800,
    error = ExposureRedLight,
    onError = Color(0xFF450A0A),
    errorContainer = ExposureRedDarkContainer,
    onErrorContainer = ExposureRedContainer,
)

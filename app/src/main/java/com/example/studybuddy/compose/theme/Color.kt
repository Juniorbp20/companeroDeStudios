package com.example.studybuddy.compose.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Paleta "Compañero": violeta, coral y ámbar (misma que res/values*/colors.xml).
val LightColors = lightColorScheme(
    primary = Color(0xFF7C3AED),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE4FF),
    onPrimaryContainer = Color(0xFF3B0F8C),
    secondary = Color(0xFFF43F5E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE1E7),
    onSecondaryContainer = Color(0xFF8A1030),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF1C7),
    onTertiaryContainer = Color(0xFF7A4300),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1C1433),
    surface = Color(0xFFFBF8FF),
    onSurface = Color(0xFF1C1433),
    surfaceVariant = Color(0xFFF2EDFA),
    onSurfaceVariant = Color(0xFF5B5270),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8F4FF),
    surfaceContainer = Color(0xFFF3EEFC),
    surfaceContainerHigh = Color(0xFFEDE7F8),
    surfaceContainerHighest = Color(0xFFE7E0F3),
    outline = Color(0xFFB9B0CC),
    outlineVariant = Color(0xFFD8CFE8),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE1E7),
    onErrorContainer = Color(0xFF8A1030)
)

val DarkColors = darkColorScheme(
    primary = Color(0xFFB794FF),
    onPrimary = Color(0xFF2A0770),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFEDE4FF),
    secondary = Color(0xFFFB7185),
    onSecondary = Color(0xFF4C0519),
    secondaryContainer = Color(0xFF881337),
    onSecondaryContainer = Color(0xFFFFE1E7),
    tertiary = Color(0xFFFCD34D),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFFF1C7),
    background = Color(0xFF120D20),
    onBackground = Color(0xFFF3EEFF),
    surface = Color(0xFF120D20),
    onSurface = Color(0xFFF3EEFF),
    surfaceVariant = Color(0xFF2B2345),
    onSurfaceVariant = Color(0xFFCFC6E4),
    surfaceContainerLowest = Color(0xFF0D0918),
    surfaceContainerLow = Color(0xFF1A1430),
    surfaceContainer = Color(0xFF1E1733),
    surfaceContainerHigh = Color(0xFF282040),
    surfaceContainerHighest = Color(0xFF332A4D),
    outline = Color(0xFF7A7096),
    outlineVariant = Color(0xFF4A4066),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF881337),
    onErrorContainer = Color(0xFFFFE1E7)
)

/** Colores propios de la gamificación y estados, que no existen en el esquema de Material. */
@Immutable
data class AppColors(
    val xp: Color,
    val streak: Color,
    val success: Color,
    val warning: Color,
    val info: Color,
    val heroStart: Color,
    val heroCenter: Color,
    val heroEnd: Color,
    val focusStart: Color,
    val focusEnd: Color,
    val priorityHigh: Color,
    val priorityMedium: Color,
    val priorityLow: Color,
    val successContainer: Color,
    val infoContainer: Color,
    val streakContainer: Color
)

val LightAppColors = AppColors(
    xp = Color(0xFFFBBF24), streak = Color(0xFFF97316), success = Color(0xFF10B981),
    warning = Color(0xFFF59E0B), info = Color(0xFF0EA5E9),
    heroStart = Color(0xFF7C3AED), heroCenter = Color(0xFFC026D3), heroEnd = Color(0xFFF43F5E),
    focusStart = Color(0xFF0EA5E9), focusEnd = Color(0xFF6366F1),
    priorityHigh = Color(0xFFF43F5E), priorityMedium = Color(0xFFF59E0B), priorityLow = Color(0xFF10B981),
    successContainer = Color(0xFFD1FAE5), infoContainer = Color(0xFFE0F2FE), streakContainer = Color(0xFFFFEAD5)
)

val DarkAppColors = LightAppColors.copy(
    success = Color(0xFF34D399), info = Color(0xFF38BDF8),
    successContainer = Color(0xFF0B3B2E), infoContainer = Color(0xFF0B3049), streakContainer = Color(0xFF4A2410)
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class SteadiThemeFamily(val displayName: String, val subtitle: String) {
    MONOCHROME("Nothing Mono", "Chalk paper & OLED obsidian with signal-red glyphs"),
    DYNAMIC("Wallpaper Dynamic", "Inherits your Android 12+ wallpaper palette"),
    AMBER("Retro Amber", "Warm low-fatigue CRT phosphor for gentle evenings"),
    SAGE("Phosphor Sage", "Calm slate-green paper & dark terminal charcoal"),
    BLUEPRINT("Blueprint Blue", "Drafting paper & midnight cobalt blueprint grid")
}

enum class SteadiDarkMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Immutable
data class SteadiExtendedColors(
    val emergencyRed: Color,
    val onEmergencyRed: Color,
    val dotInactive: Color,
    val dotActive: Color,
    val hairline: Color,
    val isDark: Boolean,
    val statusRest: Color,
    val statusBreath: Color,
    val statusStopped: Color,
    val statusExternal: Color
)

val LocalSteadiColors = staticCompositionLocalOf {
    SteadiExtendedColors(
        emergencyRed = SignalRed,
        onEmergencyRed = Color.White,
        dotInactive = MonoDarkBorder,
        dotActive = MonoDarkInk,
        hairline = MonoDarkBorder,
        isDark = true,
        statusRest = Color(0xFF7FA6C9),
        statusBreath = Color(0xFF73B796),
        statusStopped = Color(0xFFE09A48),
        statusExternal = Color(0xFFA98BE8)
    )
}

private val MonoLightScheme = lightColorScheme(
    primary = MonoLightInk,
    onPrimary = MonoLightSurface,
    primaryContainer = MonoLightSurfaceVariant,
    onPrimaryContainer = MonoLightInk,
    secondary = SignalRed,
    onSecondary = Color.White,
    secondaryContainer = SignalRedContainerLight,
    onSecondaryContainer = SignalRed,
    tertiary = Color(0xFF2D6A4F),
    onTertiary = Color.White,
    background = MonoLightBg,
    onBackground = MonoLightInk,
    surface = MonoLightSurface,
    onSurface = MonoLightInk,
    surfaceVariant = MonoLightSurfaceVariant,
    onSurfaceVariant = MonoLightMuted,
    outline = MonoLightBorder,
    outlineVariant = MonoLightBorder.copy(alpha = 0.65f),
    error = SignalRed,
    onError = Color.White,
    errorContainer = SignalRedContainerLight,
    onErrorContainer = SignalRed
)

private val MonoDarkScheme = darkColorScheme(
    primary = MonoDarkInk,
    onPrimary = MonoDarkBg,
    primaryContainer = MonoDarkSurfaceVariant,
    onPrimaryContainer = MonoDarkInk,
    secondary = SignalRedDark,
    onSecondary = Color.White,
    secondaryContainer = SignalRedContainerDark,
    onSecondaryContainer = SignalRedDark,
    tertiary = Color(0xFF6CC194),
    onTertiary = MonoDarkBg,
    background = MonoDarkBg,
    onBackground = MonoDarkInk,
    surface = MonoDarkSurface,
    onSurface = MonoDarkInk,
    surfaceVariant = MonoDarkSurfaceVariant,
    onSurfaceVariant = MonoDarkMuted,
    outline = MonoDarkBorder,
    outlineVariant = MonoDarkBorder.copy(alpha = 0.7f),
    error = SignalRedDark,
    onError = Color.White,
    errorContainer = SignalRedContainerDark,
    onErrorContainer = SignalRedDark
)

private val AmberLightScheme = lightColorScheme(
    primary = AmberAccentLight,
    onPrimary = Color.White,
    primaryContainer = AmberLightSurfaceVariant,
    onPrimaryContainer = AmberLightInk,
    secondary = SignalRed,
    onSecondary = Color.White,
    secondaryContainer = SignalRedContainerLight,
    onSecondaryContainer = SignalRed,
    tertiary = Color(0xFF4B7553),
    onTertiary = Color.White,
    background = AmberLightBg,
    onBackground = AmberLightInk,
    surface = AmberLightSurface,
    onSurface = AmberLightInk,
    surfaceVariant = AmberLightSurfaceVariant,
    onSurfaceVariant = AmberLightMuted,
    outline = AmberLightBorder,
    outlineVariant = AmberLightBorder.copy(alpha = 0.65f),
    error = SignalRed,
    onError = Color.White,
    errorContainer = SignalRedContainerLight,
    onErrorContainer = SignalRed
)

private val AmberDarkScheme = darkColorScheme(
    primary = AmberAccentDark,
    onPrimary = AmberDarkBg,
    primaryContainer = AmberDarkSurfaceVariant,
    onPrimaryContainer = AmberDarkInk,
    secondary = SignalRedDark,
    onSecondary = Color.White,
    secondaryContainer = SignalRedContainerDark,
    onSecondaryContainer = SignalRedDark,
    tertiary = Color(0xFF7CB889),
    onTertiary = AmberDarkBg,
    background = AmberDarkBg,
    onBackground = AmberDarkInk,
    surface = AmberDarkSurface,
    onSurface = AmberDarkInk,
    surfaceVariant = AmberDarkSurfaceVariant,
    onSurfaceVariant = AmberDarkMuted,
    outline = AmberDarkBorder,
    outlineVariant = AmberDarkBorder.copy(alpha = 0.7f),
    error = SignalRedDark,
    onError = Color.White,
    errorContainer = SignalRedContainerDark,
    onErrorContainer = SignalRedDark
)

private val SageLightScheme = lightColorScheme(
    primary = SageAccentLight,
    onPrimary = Color.White,
    primaryContainer = SageLightSurfaceVariant,
    onPrimaryContainer = SageLightInk,
    secondary = SignalRed,
    onSecondary = Color.White,
    secondaryContainer = SignalRedContainerLight,
    onSecondaryContainer = SignalRed,
    tertiary = Color(0xFF3E6F88),
    onTertiary = Color.White,
    background = SageLightBg,
    onBackground = SageLightInk,
    surface = SageLightSurface,
    onSurface = SageLightInk,
    surfaceVariant = SageLightSurfaceVariant,
    onSurfaceVariant = SageLightMuted,
    outline = SageLightBorder,
    outlineVariant = SageLightBorder.copy(alpha = 0.65f),
    error = SignalRed,
    onError = Color.White,
    errorContainer = SignalRedContainerLight,
    onErrorContainer = SignalRed
)

private val SageDarkScheme = darkColorScheme(
    primary = SageAccentDark,
    onPrimary = SageDarkBg,
    primaryContainer = SageDarkSurfaceVariant,
    onPrimaryContainer = SageDarkInk,
    secondary = SignalRedDark,
    onSecondary = Color.White,
    secondaryContainer = SignalRedContainerDark,
    onSecondaryContainer = SignalRedDark,
    tertiary = Color(0xFF72B1CF),
    onTertiary = SageDarkBg,
    background = SageDarkBg,
    onBackground = SageDarkInk,
    surface = SageDarkSurface,
    onSurface = SageDarkInk,
    surfaceVariant = SageDarkSurfaceVariant,
    onSurfaceVariant = SageDarkMuted,
    outline = SageDarkBorder,
    outlineVariant = SageDarkBorder.copy(alpha = 0.7f),
    error = SignalRedDark,
    onError = Color.White,
    errorContainer = SignalRedContainerDark,
    onErrorContainer = SignalRedDark
)

private val BlueprintLightScheme = lightColorScheme(
    primary = BlueprintAccentLight,
    onPrimary = Color.White,
    primaryContainer = BlueprintLightSurfaceVariant,
    onPrimaryContainer = BlueprintLightInk,
    secondary = SignalRed,
    onSecondary = Color.White,
    secondaryContainer = SignalRedContainerLight,
    onSecondaryContainer = SignalRed,
    tertiary = Color(0xFF2E7D8C),
    onTertiary = Color.White,
    background = BlueprintLightBg,
    onBackground = BlueprintLightInk,
    surface = BlueprintLightSurface,
    onSurface = BlueprintLightInk,
    surfaceVariant = BlueprintLightSurfaceVariant,
    onSurfaceVariant = BlueprintLightMuted,
    outline = BlueprintLightBorder,
    outlineVariant = BlueprintLightBorder.copy(alpha = 0.65f),
    error = SignalRed,
    onError = Color.White,
    errorContainer = SignalRedContainerLight,
    onErrorContainer = SignalRed
)

private val BlueprintDarkScheme = darkColorScheme(
    primary = BlueprintAccentDark,
    onPrimary = BlueprintDarkBg,
    primaryContainer = BlueprintDarkSurfaceVariant,
    onPrimaryContainer = BlueprintDarkInk,
    secondary = SignalRedDark,
    onSecondary = Color.White,
    secondaryContainer = SignalRedContainerDark,
    onSecondaryContainer = SignalRedDark,
    tertiary = Color(0xFF66C7D6),
    onTertiary = BlueprintDarkBg,
    background = BlueprintDarkBg,
    onBackground = BlueprintDarkInk,
    surface = BlueprintDarkSurface,
    onSurface = BlueprintDarkInk,
    surfaceVariant = BlueprintDarkSurfaceVariant,
    onSurfaceVariant = BlueprintDarkMuted,
    outline = BlueprintDarkBorder,
    outlineVariant = BlueprintDarkBorder.copy(alpha = 0.7f),
    error = SignalRedDark,
    onError = Color.White,
    errorContainer = SignalRedContainerDark,
    onErrorContainer = SignalRedDark
)

val SteadiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SteadiTheme(
    themeFamily: SteadiThemeFamily = SteadiThemeFamily.MONOCHROME,
    darkMode: SteadiDarkMode = SteadiDarkMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (darkMode) {
        SteadiDarkMode.SYSTEM -> isSystemInDarkTheme()
        SteadiDarkMode.LIGHT -> false
        SteadiDarkMode.DARK -> true
    }

    val colorScheme: ColorScheme = when (themeFamily) {
        SteadiThemeFamily.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val context = LocalContext.current
                if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (isDark) MonoDarkScheme else MonoLightScheme
            }
        }
        SteadiThemeFamily.MONOCHROME -> if (isDark) MonoDarkScheme else MonoLightScheme
        SteadiThemeFamily.AMBER -> if (isDark) AmberDarkScheme else AmberLightScheme
        SteadiThemeFamily.SAGE -> if (isDark) SageDarkScheme else SageLightScheme
        SteadiThemeFamily.BLUEPRINT -> if (isDark) BlueprintDarkScheme else BlueprintLightScheme
    }

    val extended = SteadiExtendedColors(
        emergencyRed = if (isDark) SignalRedDark else SignalRed,
        onEmergencyRed = Color.White,
        dotInactive = colorScheme.outline.copy(alpha = if (isDark) 0.55f else 0.7f),
        dotActive = colorScheme.primary,
        hairline = colorScheme.outline.copy(alpha = if (isDark) 0.75f else 0.85f),
        isDark = isDark,
        statusRest = if (isDark) Color(0xFF7CB2DE) else Color(0xFF396D98),
        statusBreath = if (isDark) Color(0xFF66C296) else Color(0xFF287852),
        statusStopped = if (isDark) Color(0xFFF0A24C) else Color(0xFFB36514),
        statusExternal = if (isDark) Color(0xFFB398EB) else Color(0xFF6948AD)
    )

    CompositionLocalProvider(LocalSteadiColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SteadiTypography,
            shapes = SteadiShapes,
            content = content
        )
    }
}

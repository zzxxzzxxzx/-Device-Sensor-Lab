package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

@Immutable
data class LabExtendedColors(
    val good: Color,
    val warning: Color,
    val critical: Color,
    val cardBorder: Color,
    val gridLine: Color,
    val chartLine: Color,
    val chartSecondary: Color,
    val axisX: Color,
    val axisY: Color,
    val axisZ: Color,
    val isDark: Boolean,
    val isAmoled: Boolean
)

val LocalLabColors = staticCompositionLocalOf {
    LabExtendedColors(
        good = StatusGoodDark,
        warning = StatusWarningDark,
        critical = StatusCriticalDark,
        cardBorder = DarkOutlineVariant,
        gridLine = DarkOutlineVariant,
        chartLine = ElectricCyan,
        chartSecondary = ElectricBlue,
        axisX = AxisXColor,
        axisY = AxisYColor,
        axisZ = AxisZColor,
        isDark = true,
        isAmoled = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E9FF),
    onPrimaryContainer = Color(0xFF001C3B),
    secondary = ElectricCyanDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDEFF7),
    onSecondaryContainer = Color(0xFF002029),
    tertiary = StatusGoodLight,
    onTertiary = Color.White,
    error = StatusCriticalLight,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFD8E3EE),
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF00242E),
    primaryContainer = Color(0xFF003B4D),
    onPrimaryContainer = Color(0xFFB3EEFF),
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF0C2D66),
    onSecondaryContainer = Color(0xFFCCDEFF),
    tertiary = StatusGoodDark,
    onTertiary = Color(0xFF052B0A),
    error = StatusCriticalDark,
    onError = Color(0xFF3E0003),
    errorContainer = Color(0xFF5D1114),
    onErrorContainer = Color(0xFFFFDAD6),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF0E1012),
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFF2E3640),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val AmoledColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF001F27),
    primaryContainer = Color(0xFF003545),
    onPrimaryContainer = Color(0xFFB3EEFF),
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF092554),
    onSecondaryContainer = Color(0xFFD0E1FF),
    tertiary = StatusGoodDark,
    onTertiary = Color(0xFF042608),
    error = StatusCriticalDark,
    onError = Color(0xFF3B0002),
    errorContainer = Color(0xFF4F0B0E),
    onErrorContainer = Color(0xFFFFDAD6),
    background = AmoledBackground,
    onBackground = AmoledOnSurface,
    surface = AmoledSurface,
    onSurface = AmoledOnSurface,
    surfaceVariant = AmoledSurfaceContainer,
    onSurfaceVariant = AmoledOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = AmoledSurfaceContainerLow,
    surfaceContainer = AmoledSurfaceContainer,
    surfaceContainerHigh = AmoledSurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFF242424),
    outline = AmoledOutline,
    outlineVariant = AmoledOutlineVariant
)

private val LabShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun isThemeDark(themeMode: ThemeMode): Boolean {
    return when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
}

@Composable
fun DeviceLabTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val useAmoled = themeMode == ThemeMode.AMOLED

    val colorScheme = when {
        useAmoled -> AmoledColorScheme
        useDark -> DarkColorScheme
        else -> LightColorScheme
    }

    val extendedColors = LabExtendedColors(
        good = if (useDark) StatusGoodDark else StatusGoodLight,
        warning = if (useDark) StatusWarningDark else StatusWarningLight,
        critical = if (useDark) StatusCriticalDark else StatusCriticalLight,
        cardBorder = when {
            useAmoled -> AmoledOutlineVariant
            useDark -> DarkOutlineVariant
            else -> LightOutlineVariant
        },
        gridLine = when {
            useAmoled -> Color(0xFF202020)
            useDark -> Color(0xFF28313B)
            else -> Color(0xFFDCE4EC)
        },
        chartLine = if (useDark) ElectricCyan else ElectricBlueDark,
        chartSecondary = if (useDark) ElectricBlue else ElectricCyanDark,
        axisX = if (useDark) AxisXColor else ElectricBlueDark,
        axisY = if (useDark) AxisYColor else StatusGoodLight,
        axisZ = if (useDark) AxisZColor else StatusWarningLight,
        isDark = useDark,
        isAmoled = useAmoled
    )

    CompositionLocalProvider(LocalLabColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DeviceLabTypography,
            shapes = LabShapes,
            content = content
        )
    }
}

package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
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

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Immutable
data class SubnetSemanticColors(
    val networkAccent: Color,
    val networkContainer: Color,
    val onNetworkContainer: Color,
    val hostAccent: Color,
    val hostContainer: Color,
    val onHostContainer: Color,
    val warningAccent: Color,
    val warningContainer: Color,
    val cardBorder: Color,
    val isDark: Boolean
)

val LocalSubnetColors = staticCompositionLocalOf {
    SubnetSemanticColors(
        networkAccent = NetworkBlueLight,
        networkContainer = NetworkBlueContainerLight,
        onNetworkContainer = OnNetworkBlueContainerLight,
        hostAccent = HostGreenLight,
        hostContainer = HostGreenContainerLight,
        onHostContainer = OnHostGreenContainerLight,
        warningAccent = WarningAmberLight,
        warningContainer = WarningAmberContainerLight,
        cardBorder = OutlineVariantLight,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE8EEF7),
    surfaceContainerHighest = Color(0xFFE2E8F0)
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    surfaceContainerLowest = Color(0xFF090E1A),
    surfaceContainerLow = Color(0xFF0F172A),
    surfaceContainer = Color(0xFF131C31),
    surfaceContainerHigh = Color(0xFF1B2640),
    surfaceContainerHighest = Color(0xFF243252)
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SubnetLabTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (isDark) {
        SubnetSemanticColors(
            networkAccent = NetworkBlueDark,
            networkContainer = NetworkBlueContainerDark,
            onNetworkContainer = OnNetworkBlueContainerDark,
            hostAccent = HostGreenDark,
            hostContainer = HostGreenContainerDark,
            onHostContainer = OnHostGreenContainerDark,
            warningAccent = WarningAmberDark,
            warningContainer = WarningAmberContainerDark,
            cardBorder = OutlineDark,
            isDark = true
        )
    } else {
        SubnetSemanticColors(
            networkAccent = NetworkBlueLight,
            networkContainer = NetworkBlueContainerLight,
            onNetworkContainer = OnNetworkBlueContainerLight,
            hostAccent = HostGreenLight,
            hostContainer = HostGreenContainerLight,
            onHostContainer = OnHostGreenContainerLight,
            warningAccent = WarningAmberLight,
            warningContainer = WarningAmberContainerLight,
            cardBorder = OutlineVariantLight,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalSubnetColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

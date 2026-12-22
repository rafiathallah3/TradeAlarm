package com.tradealarm.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.tradealarm.app.data.local.ThemeMode

data class TvExtendedColors(
    val isDark: Boolean,
    val chartBackground: Color,
    val gridLine: Color,
    val axisText: Color,
    val bullish: Color,
    val bullishContainer: Color,
    val bearish: Color,
    val bearishContainer: Color,
    val accentBlue: Color,
    val warningAmber: Color,
    val warningContainer: Color,
    val surfaceElevated: Color,
    val surfaceShoal: Color,
    val divider: Color
)

val LocalTvColors = staticCompositionLocalOf {
    TvExtendedColors(
        isDark = false,
        chartBackground = ChartPaperBackground,
        gridLine = Color(0xFFE5E4DC),
        axisText = ChartInkSecondary,
        bullish = FathomTeal,
        bullishContainer = FathomTealSoft,
        bearish = BuoyVermilion,
        bearishContainer = BuoyVermilionSoft,
        accentBlue = AdmiraltyNavy,
        warningAmber = BeaconAmber,
        warningContainer = BeaconAmberSoft,
        surfaceElevated = ChartPaperElevated,
        surfaceShoal = ChartShoalSurface,
        divider = ChartHairline
    )
}

private val LightColorScheme = lightColorScheme(
    primary = AdmiraltyNavy,
    onPrimary = Color(0xFFFAF9F5),
    primaryContainer = ChartShoalSurface,
    onPrimaryContainer = AdmiraltyNavy,
    secondary = FathomTeal,
    onSecondary = Color.White,
    secondaryContainer = FathomTealSoft,
    onSecondaryContainer = Color(0xFF074A3D),
    tertiary = BeaconAmber,
    onTertiary = Color.White,
    tertiaryContainer = BeaconAmberSoft,
    onTertiaryContainer = Color(0xFF6B3500),
    error = BuoyVermilion,
    onError = Color.White,
    errorContainer = BuoyVermilionSoft,
    onErrorContainer = Color(0xFF7D1B14),
    background = ChartPaperBackground,
    onBackground = ChartInkPrimary,
    surface = ChartPaperElevated,
    onSurface = ChartInkPrimary,
    surfaceVariant = ChartShoalSurface,
    onSurfaceVariant = ChartInkSecondary,
    outline = ChartHairline,
    outlineVariant = Color(0xFFE3E5E0)
)

private val DarkColorScheme = darkColorScheme(
    primary = NightWatchNavyAccent,
    onPrimary = Color(0xFF081B33),
    primaryContainer = NightWatchSurfaceVariant,
    onPrimaryContainer = NightWatchTextPrimary,
    secondary = NightWatchBullish,
    onSecondary = Color(0xFF04261F),
    error = NightWatchBearish,
    onError = Color.White,
    background = NightWatchBackground,
    onBackground = NightWatchTextPrimary,
    surface = NightWatchSurface,
    onSurface = NightWatchTextPrimary,
    surfaceVariant = NightWatchSurfaceVariant,
    onSurfaceVariant = NightWatchTextSecondary,
    outline = NightWatchDivider
)

@Composable
fun TradeAlarmTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val extended = if (isDark) {
        TvExtendedColors(
            isDark = true,
            chartBackground = NightWatchBackground,
            gridLine = Color(0xFF1D2C3A),
            axisText = NightWatchTextSecondary,
            bullish = NightWatchBullish,
            bullishContainer = Color(0xFF12362F),
            bearish = NightWatchBearish,
            bearishContainer = Color(0xFF3B1B1B),
            accentBlue = NightWatchNavyAccent,
            warningAmber = NightWatchAmber,
            warningContainer = Color(0xFF3A2A10),
            surfaceElevated = NightWatchSurface,
            surfaceShoal = NightWatchSurfaceVariant,
            divider = NightWatchDivider
        )
    } else {
        TvExtendedColors(
            isDark = false,
            chartBackground = ChartPaperBackground,
            gridLine = Color(0xFFE5E4DC),
            axisText = ChartInkSecondary,
            bullish = FathomTeal,
            bullishContainer = FathomTealSoft,
            bearish = BuoyVermilion,
            bearishContainer = BuoyVermilionSoft,
            accentBlue = AdmiraltyNavy,
            warningAmber = BeaconAmber,
            warningContainer = BeaconAmberSoft,
            surfaceElevated = ChartPaperElevated,
            surfaceShoal = ChartShoalSurface,
            divider = ChartHairline
        )
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalTvColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TradeAlarmTypography,
            content = content
        )
    }
}

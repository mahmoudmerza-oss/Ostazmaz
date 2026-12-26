package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class MarketColors(
    val bullish: Color,
    val bullishContainer: Color,
    val bearish: Color,
    val bearishContainer: Color,
    val goldAccent: Color,
    val goldBorder: Color,
    val cardElevated: Color,
    val textMuted: Color,
    val isDark: Boolean,
)

private val DarkMarketColors = MarketColors(
    bullish = MarketBullish,
    bullishContainer = MarketBullishContainerDark,
    bearish = MarketBearish,
    bearishContainer = MarketBearishContainerDark,
    goldAccent = GoldPrimary,
    goldBorder = GoldBorderDark,
    cardElevated = ObsidianSurfaceHigh,
    textMuted = ObsidianTextMuted,
    isDark = true,
)

private val LightMarketColors = MarketColors(
    bullish = Color(0xFF0E8F5B),
    bullishContainer = MarketBullishContainerLight,
    bearish = Color(0xFFC62828),
    bearishContainer = MarketBearishContainerLight,
    goldAccent = GoldPrimaryLight,
    goldBorder = Color(0xFFDDC99B),
    cardElevated = IvorySurfaceHigh,
    textMuted = IvoryTextMuted,
    isDark = false,
)

val LocalMarketColors = staticCompositionLocalOf { DarkMarketColors }

private val DarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = Color(0xFF1D1500),
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = GoldOnContainerDark,
    secondary = GoldBright,
    onSecondary = Color(0xFF211800),
    secondaryContainer = ObsidianSurfaceHigh,
    onSecondaryContainer = ObsidianTextPrimary,
    tertiary = MarketBullish,
    onTertiary = Color(0xFF002113),
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHighest,
    onSurfaceVariant = ObsidianTextSecondary,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF202833),
    error = MarketBearish,
    onError = Color.White,
    errorContainer = MarketBearishContainerDark,
    onErrorContainer = Color(0xFFFFB4AB),
)

private val LightColorScheme = lightColorScheme(
    primary = GoldPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = GoldOnContainerLight,
    secondary = GoldDeep,
    onSecondary = Color.White,
    secondaryContainer = IvorySurfaceHigh,
    onSecondaryContainer = IvoryTextPrimary,
    tertiary = Color(0xFF0E8F5B),
    onTertiary = Color.White,
    background = IvoryBg,
    onBackground = IvoryTextPrimary,
    surface = IvorySurface,
    onSurface = IvoryTextPrimary,
    surfaceVariant = IvorySurfaceHighest,
    onSurfaceVariant = IvoryTextSecondary,
    outline = IvoryOutline,
    outlineVariant = Color(0xFFE7DFCF),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = MarketBearishContainerLight,
    onErrorContainer = Color(0xFF5F0A0A),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DhahabMasrTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val marketColors = if (darkTheme) DarkMarketColors else LightMarketColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalMarketColors provides marketColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content,
        )
    }
}

object DhahabTheme {
    val market: MarketColors
        @Composable get() = LocalMarketColors.current
}

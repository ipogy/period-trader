package com.periodtrader.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val PeriodTraderColorScheme =
    darkColorScheme(
        primary = AmberGold,
        onPrimary = OnGoldDark,
        primaryContainer = GoldBg,
        onPrimaryContainer = GoldSoft,
        secondary = CyanAccent,
        onSecondary = OnGoldDark,
        secondaryContainer = CyanBg,
        onSecondaryContainer = CyanAccent,
        tertiary = EmeraldUp,
        onTertiary = TextPrimary,
        tertiaryContainer = TealBg,
        onTertiaryContainer = EmeraldUp,
        background = VoidBg,
        onBackground = TextPrimary,
        surface = SurfaceDark,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceAlt,
        onSurfaceVariant = TextSecondary,
        outline = BorderMuted,
        outlineVariant = BorderBright,
        error = RoseDown,
        onError = TextPrimary
    )

/** Applies the dark Cyber-Financial game theme and active up/down color convention. */
@Composable
fun PeriodTraderTheme(useJapanColors: Boolean = false, content: @Composable () -> Unit) {
    val palette = if (useJapanColors) JapanMarketColors else GlobalMarketColors
    CompositionLocalProvider(LocalMarketColors provides palette) {
        MaterialTheme(
            colorScheme = PeriodTraderColorScheme,
            typography = PeriodTraderTypography,
            content = content
        )
    }
}

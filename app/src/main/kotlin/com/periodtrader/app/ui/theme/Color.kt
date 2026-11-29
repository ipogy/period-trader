package com.periodtrader.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Cyber-Financial Game Palette
val VoidBg = Color(0xFF080E1C)
val SurfaceDark = Color(0xFF111A2E)
val SurfaceAlt = Color(0xFF16223B)
val SurfaceDeep = Color(0xFF0B1324)
val BorderMuted = Color(0xFF24324D)
val BorderBright = Color(0xFF3B527A)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFCBD5E1)
val TextMuted = Color(0xFF94A3B8)

val AmberGold = Color(0xFFF59E0B)
val GoldSoft = Color(0xFFFCD34D)
val GoldBg = Color(0xFF2D1E07)
val OnGoldDark = Color(0xFF0B1120)

val CyanAccent = Color(0xFF38BDF8)
val CyanBg = Color(0xFF082F49)

val EmeraldUp = Color(0xFF10B981)
val TealButton = Color(0xFF0F766E)
val TealBg = Color(0xFF062C28)

val RoseDown = Color(0xFFFB7185)
val RoseBg = Color(0xFF331020)

// Japan Market Convention (Red = Up, Calm Muted Sea-Green = Down)
val JapanUpRed = Color(0xFFFF4D6D)
val JapanUpBg = Color(0xFF3B0E1D)
val JapanDownGreen = Color(0xFF2E9E8F)
val JapanDownBg = Color(0xFF0E262B)

// Subtle Royal Violet Leverage Aura (replaces harsh warning popups)
val VioletDeep = Color(0xFF1E1B4B)
val VioletTop = Color(0xFF2E1065)
val VioletSub = Color(0xFF141236)
val VioletBorder = Color(0xFF818CF8)
val VioletSoft = Color(0xFFC4B5FD)
val VioletBorderDim = Color(0xFF4C468E)

// Material 3 compatibility aliases
val primaryDark = AmberGold
val primaryContainerDark = GoldBg
val secondaryDark = CyanAccent
val tertiaryDark = EmeraldUp

val primaryLight = AmberGold
val primaryContainerLight = GoldBg
val secondaryLight = CyanAccent
val tertiaryLight = EmeraldUp

@Immutable
data class MarketColorPalette(
    val isJapanConvention: Boolean,
    val upColor: Color,
    val upBg: Color,
    val downColor: Color,
    val downBg: Color
)

val GlobalMarketColors =
    MarketColorPalette(
        isJapanConvention = false,
        upColor = EmeraldUp,
        upBg = TealBg,
        downColor = RoseDown,
        downBg = RoseBg
    )

val JapanMarketColors =
    MarketColorPalette(
        isJapanConvention = true,
        upColor = JapanUpRed,
        upBg = JapanUpBg,
        downColor = JapanDownGreen,
        downBg = JapanDownBg
    )

val LocalMarketColors = staticCompositionLocalOf { GlobalMarketColors }

package com.periodtrader.app

import androidx.navigation3.runtime.NavKey
import com.periodtrader.app.domain.model.AssetClass
import kotlinx.serialization.Serializable

/** Screen 01: Title & 3 Ironman Save Slots. */
@Serializable
data object TitleRoute : NavKey

/** Screen 02: New Game Setup Step 1 - Time Mode, Era, Interval & Trading Rules. */
@Serializable
data object SetupRulesRoute : NavKey

/** Screen 03: New Game Setup Step 2 - Initial Capital & Surplus Cash Plan. */
@Serializable
data object SetupCapitalRoute : NavKey

/** Screen 04: Turn Command Room Hub. */
@Serializable
data object CommandRoomRoute : NavKey

/** Screen 05: Battlefield Daily Candlestick Chart (+ Inline Order Bottom Sheet 06). */
@Serializable
data class MarketChartRoute(val assetClass: AssetClass, val initialInstrumentId: String? = null) : NavKey

/** Screen 08: Irreversible Turn Reveal & Macro/World Event Inspection. */
@Serializable
data object TurnRevealRoute : NavKey

/** Screen 09: In-Game Portfolio Stats & Per-Asset Breakdown. */
@Serializable
data object PortfolioStatsRoute : NavKey

/** Screen 10: Final Completed/Retired Evaluation & PDF Report Export (no return to command). */
@Serializable
data object FinalResultRoute : NavKey

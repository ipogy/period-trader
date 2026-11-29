package com.periodtrader.app.ui.components

import androidx.compose.ui.graphics.Color

/** Callout annotation rendered cleanly above candlestick plots for World Events & US Macro releases. */
sealed class ChartCallout {
    abstract val barIndex: Int
    abstract val tagTitle: String
    abstract val badgeBody: String
    abstract val accentColor: Color
    abstract val bgColor: Color

    data class WorldCallout(
        override val barIndex: Int,
        override val tagTitle: String,
        override val badgeBody: String,
        override val accentColor: Color,
        override val bgColor: Color,
        val fullDetail: String
    ) : ChartCallout()

    data class MacroCallout(
        override val barIndex: Int,
        override val tagTitle: String,
        override val badgeBody: String,
        override val accentColor: Color,
        override val bgColor: Color
    ) : ChartCallout()
}

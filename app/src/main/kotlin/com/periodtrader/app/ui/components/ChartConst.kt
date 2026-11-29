package com.periodtrader.app.ui.components

import java.time.format.DateTimeFormatter

internal object ChartConst {
    val DATE_AXIS_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("M/dd")
    const val SMA_WINDOW = 25
    const val MIN_SMA_BARS = 5
    const val TAP_TOLERANCE_BARS = 6
    const val TEN_K_TO_MAN = 10.0
    const val PRICE_THOUSAND = 1000.0
    const val PAD_RATIO = 0.14
    const val EPS_PRICE = 1e-6
    const val CANDLE_HEIGHT_RATIO = 0.78f
    const val LINE_HEIGHT_RATIO = 0.90f
    const val VOL_AREA_TOP_RATIO = 0.82f
    const val VOL_AREA_HEIGHT_RATIO = 0.18f
    const val PLOT_CURTAIN_RATIO = 0.80f
    const val FINE_SCALE_SPAN = 12.0
    const val FX_DEC_CUTOFF = 1000.0
    const val ULTRA_SMALL_FX_CUTOFF = 20.0
    const val BODY_WIDTH_RATIO = 0.62f
    const val MIN_BODY_W = 2f
    const val MAX_BODY_W = 11f
    const val HALF = 0.5f
    const val GRID_TOP = 0.15f
    const val GRID_MID = 0.50f
    const val GRID_BOT = 0.85f
    const val GRID_ALPHA = 0.7f
    const val PRICE_LINE_ALPHA = 0.75f
    const val PRICE_STROKE = 1.4f
    const val DASH_ON = 8f
    const val DASH_OFF = 6f
    const val VOL_ALPHA = 0.48f
    const val VOL_OFFSET_RATIO = 0.45f
    const val VOL_WIDTH_RATIO = 0.9f
    const val WICK_STROKE = 1.6f
    const val BODY_CORNER_PX = 1.5f
    const val SMA_STROKE = 2.2f
    const val NAV_LINE_STROKE = 2.4f
    const val NAV_FILL_ALPHA = 0.30f
    const val CALLOUT_ALPHA = 0.85f
    const val CALLOUT_PAD = 4f
    const val CALLOUT_STROKE = 1.8f
    const val CALLOUT_RADIUS = 4.5f
    const val PIN_RADIUS = 5f
    const val PIN_PAD = 6f
    const val PIN_OFFSET_Y = 10f
    const val SPARK_SCALE = 0.8f
    const val SPARK_PAD = 0.1f
}

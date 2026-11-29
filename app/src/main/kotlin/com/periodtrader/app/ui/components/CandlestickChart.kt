package com.periodtrader.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.TradeExecutionRecord
import com.periodtrader.app.domain.model.UsMacroObservation
import com.periodtrader.app.domain.model.WorldEvent
import com.periodtrader.app.ui.state.ChartEventFilter
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.LocalMarketColors
import com.periodtrader.app.ui.theme.MarketColorPalette
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Interactive Daily Candlestick + SMA25 + Volume Histogram + Y/X Axes + World/Macro Callouts. */
@Composable
fun BattlefieldCandlestickChart(
    bars: List<DailyBar>,
    worldEvents: List<WorldEvent>,
    macroReleases: List<UsMacroObservation>,
    trades: List<TradeExecutionRecord>,
    filter: ChartEventFilter,
    showFutureCurtain: Boolean,
    isFxOrSmallScale: Boolean,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalMarketColors.current
    var selectedCallout by remember(bars, filter) { mutableStateOf<ChartCallout?>(null) }
    val callouts = remember(bars, worldEvents, macroReleases, filter, palette) {
        buildCallouts(bars, worldEvents, macroReleases, filter)
    }
    val tradePins = remember(bars, trades) { mapTradePins(bars, trades) }

    if (bars.isEmpty()) {
        EmptyChartBox(modifier)
        return
    }

    val minLow = bars.minOf { it.low }
    val maxHigh = bars.maxOf { it.high }
    val padSpan = max(ChartConst.EPS_PRICE, maxHigh - minLow) * ChartConst.PAD_RATIO
    val yMin = minLow - padSpan
    val yMax = maxHigh + padSpan
    val maxVol = max(1L, bars.maxOf { it.volume })
    val sma25 = remember(bars) { computeSma(bars, ChartConst.SMA_WINDOW) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (callouts.isNotEmpty()) {
            CalloutRow(callouts = callouts, selected = selectedCallout) { clicked ->
                selectedCallout = if (selectedCallout == clicked) null else clicked
            }
        }
        PlotWithYAxis(
            bars = bars,
            sma25 = sma25,
            callouts = callouts,
            tradePins = tradePins,
            palette = palette,
            yMin = yMin,
            yMax = yMax,
            maxVol = maxVol,
            showFutureCurtain = showFutureCurtain,
            isFxOrSmallScale = isFxOrSmallScale,
            currencySymbol = currencySymbol,
            onCalloutTap = { selectedCallout = it }
        )
        ChartXAxisDates(bars = bars)
        selectedCallout?.let { SelectedCalloutDetailBox(it) }
    }
}

@Composable
private fun CalloutRow(callouts: List<ChartCallout>, selected: ChartCallout?, onSelect: (ChartCallout) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        callouts.take(2).forEach { callout ->
            CalloutBadgeCard(callout, selected == callout, { onSelect(callout) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CalloutBadgeCard(
    callout: ChartCallout,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = callout.bgColor,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, callout.accentColor),
        modifier = modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
            Text(
                callout.tagTitle,
                color = callout.accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                callout.badgeBody,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlotWithYAxis(
    bars: List<DailyBar>,
    sma25: List<Double?>,
    callouts: List<ChartCallout>,
    tradePins: List<Pair<Int, Color>>,
    palette: MarketColorPalette,
    yMin: Double,
    yMax: Double,
    maxVol: Long,
    showFutureCurtain: Boolean,
    isFxOrSmallScale: Boolean,
    currencySymbol: String,
    onCalloutTap: (ChartCallout) -> Unit
) {
    val ySpan = yMax - yMin
    val isNavLineOnly = bars.all { it.open == it.close && it.volume == 0L }
    Row(modifier = Modifier.fillMaxWidth().height(198.dp)) {
        Box(modifier = Modifier.weight(1f).height(198.dp).clip(RoundedCornerShape(10.dp)).background(SurfaceDeep)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)
                    .pointerInput(bars, callouts) {
                        detectTapGestures { off ->
                            if (bars.isNotEmpty() && callouts.isNotEmpty()) {
                                val stepX = size.width / bars.size
                                val tapped = (off.x / stepX).toInt().coerceIn(0, bars.lastIndex)
                                val near = callouts.minByOrNull { abs(it.barIndex - tapped) }
                                if (near != null && abs(near.barIndex - tapped) <= ChartConst.TAP_TOLERANCE_BARS) {
                                    onCalloutTap(near)
                                }
                            }
                        }
                    }
            ) {
                renderChartCanvas(
                    bars, sma25, callouts, tradePins, palette, yMin, ySpan, maxVol, showFutureCurtain, isNavLineOnly
                )
            }
            if (showFutureCurtain) FutureCurtainOverlay(Modifier.align(Alignment.CenterEnd))
        }
        ChartYAxisColumn(
            yMax,
            bars.last().close,
            yMin,
            isFxOrSmallScale,
            currencySymbol,
            bottomPad = if (isNavLineOnly) 6.dp else 34.dp
        )
    }
}

@Composable
private fun FutureCurtainOverlay(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(end = 6.dp, top = 8.dp, bottom = 8.dp)
            .width(46.dp)
            .height(168.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF172236))
            .border(1.dp, Color(0xFF334155), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.VisibilityOff, "未踏の未来", tint = TextMuted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.height(4.dp))
            Text("未来", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("未踏", color = TextMuted, fontSize = 12.sp)
        }
    }
}

private fun DrawScope.renderChartCanvas(
    bars: List<DailyBar>,
    sma25: List<Double?>,
    callouts: List<ChartCallout>,
    tradePins: List<Pair<Int, Color>>,
    palette: MarketColorPalette,
    yMin: Double,
    ySpan: Double,
    maxVol: Long,
    showCurtain: Boolean,
    isNavLineOnly: Boolean
) {
    val candleAreaH = size.height * if (isNavLineOnly) ChartConst.LINE_HEIGHT_RATIO else ChartConst.CANDLE_HEIGHT_RATIO
    val volAreaTop = size.height * ChartConst.VOL_AREA_TOP_RATIO
    val volAreaH = size.height * ChartConst.VOL_AREA_HEIGHT_RATIO
    val plotW = size.width * if (showCurtain) ChartConst.PLOT_CURTAIN_RATIO else 1.0f
    val barSlotW = plotW / max(1, bars.size)
    val bodyW = (barSlotW * ChartConst.BODY_WIDTH_RATIO).coerceIn(ChartConst.MIN_BODY_W, ChartConst.MAX_BODY_W)
    fun yFor(p: Double): Float = candleAreaH * (1f - ((p - yMin) / ySpan).toFloat().coerceIn(0f, 1f))

    drawGridAndPriceLine(candleAreaH, plotW, yFor(bars.last().close))
    if (isNavLineOnly) {
        drawNavAreaLine(bars, barSlotW, candleAreaH, palette.upColor, ::yFor)
    } else {
        drawCandleBars(bars, barSlotW, bodyW, volAreaTop, volAreaH, maxVol, palette, ::yFor)
    }
    drawSmaPath(sma25, barSlotW, ::yFor)
    drawCalloutsAndPins(bars, callouts, tradePins, barSlotW, candleAreaH, ::yFor)
}

private fun DrawScope.drawNavAreaLine(
    bars: List<DailyBar>,
    barSlotW: Float,
    areaH: Float,
    lineCol: Color,
    yFor: (Double) -> Float
) {
    if (bars.isEmpty()) return
    val linePath = Path()
    val areaPath = Path()
    bars.forEachIndexed { idx, b ->
        val x = idx * barSlotW + barSlotW * ChartConst.HALF
        val y = yFor(b.close)
        if (idx == 0) {
            linePath.moveTo(x, y)
            areaPath.moveTo(x, areaH)
            areaPath.lineTo(x, y)
        } else {
            linePath.lineTo(x, y)
            areaPath.lineTo(x, y)
        }
    }
    val lastX = (bars.size - 1) * barSlotW + barSlotW * ChartConst.HALF
    areaPath.lineTo(lastX, areaH)
    areaPath.close()
    drawPath(
        areaPath,
        Brush.verticalGradient(listOf(lineCol.copy(alpha = ChartConst.NAV_FILL_ALPHA), Color.Transparent))
    )
    drawPath(linePath, lineCol, style = Stroke(width = ChartConst.NAV_LINE_STROKE, cap = StrokeCap.Round))
}

private fun DrawScope.drawCandleBars(
    bars: List<DailyBar>,
    barSlotW: Float,
    bodyW: Float,
    volAreaTop: Float,
    volAreaH: Float,
    maxVol: Long,
    palette: MarketColorPalette,
    yFor: (Double) -> Float
) {
    val corner = CornerRadius(ChartConst.BODY_CORNER_PX, ChartConst.BODY_CORNER_PX)
    bars.forEachIndexed { idx, bar ->
        val cx = idx * barSlotW + barSlotW * ChartConst.HALF
        val col = if (bar.close >= bar.open) palette.upColor else palette.downColor
        if (bar.volume > 0L) {
            val vh = (bar.volume.toFloat() / maxVol.toFloat()) * volAreaH
            drawRect(
                col.copy(alpha = ChartConst.VOL_ALPHA),
                Offset(
                    cx - bodyW * ChartConst.VOL_OFFSET_RATIO,
                    volAreaTop + (volAreaH - vh)
                ),
                Size(bodyW * ChartConst.VOL_WIDTH_RATIO, vh)
            )
        }
        drawLine(col, Offset(cx, yFor(bar.high)), Offset(cx, yFor(bar.low)), ChartConst.WICK_STROKE)
        val top = min(yFor(bar.open), yFor(bar.close))
        val bot = max(yFor(bar.open), yFor(bar.close))
        drawRoundRect(
            col,
            Offset(cx - bodyW * ChartConst.HALF, top),
            Size(bodyW, max(ChartConst.MIN_BODY_W, bot - top)),
            corner
        )
    }
}

private fun DrawScope.drawCalloutsAndPins(
    bars: List<DailyBar>,
    callouts: List<ChartCallout>,
    tradePins: List<Pair<Int, Color>>,
    barSlotW: Float,
    candleAreaH: Float,
    yFor: (Double) -> Float
) {
    callouts.forEach { c ->
        val cx = c.barIndex * barSlotW + barSlotW * ChartConst.HALF
        val dotY = yFor(bars[c.barIndex].high)
        val endY = max(ChartConst.CALLOUT_PAD, dotY - ChartConst.CALLOUT_PAD)
        drawLine(
            c.accentColor.copy(alpha = ChartConst.CALLOUT_ALPHA),
            Offset(cx, 0f),
            Offset(cx, endY),
            ChartConst.CALLOUT_STROKE
        )
        drawCircle(c.accentColor, ChartConst.CALLOUT_RADIUS, Offset(cx, dotY))
    }
    tradePins.forEach { (idx, col) ->
        val pinY = min(candleAreaH - ChartConst.PIN_PAD, yFor(bars[idx].low) + ChartConst.PIN_OFFSET_Y)
        drawCircle(col, ChartConst.PIN_RADIUS, Offset(idx * barSlotW + barSlotW * ChartConst.HALF, pinY))
    }
}

private fun DrawScope.drawGridAndPriceLine(candleAreaH: Float, plotW: Float, lastY: Float) {
    listOf(ChartConst.GRID_TOP, ChartConst.GRID_MID, ChartConst.GRID_BOT).forEach { f ->
        drawLine(
            BorderMuted.copy(alpha = ChartConst.GRID_ALPHA),
            Offset(0f, candleAreaH * f),
            Offset(
                plotW,
                candleAreaH * f
            ),
            1f
        )
    }
    drawLine(
        color = CyanAccent.copy(alpha = ChartConst.PRICE_LINE_ALPHA),
        start = Offset(0f, lastY),
        end = Offset(plotW, lastY),
        strokeWidth = ChartConst.PRICE_STROKE,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(ChartConst.DASH_ON, ChartConst.DASH_OFF), 0f)
    )
}

private fun DrawScope.drawSmaPath(sma25: List<Double?>, barSlotW: Float, yFor: (Double) -> Float) {
    val p = Path()
    var started = false
    sma25.forEachIndexed { idx, v ->
        if (v != null) {
            val pt = Offset(idx * barSlotW + barSlotW * ChartConst.HALF, yFor(v))
            if (!started) {
                p.moveTo(pt.x, pt.y)
                started = true
            } else {
                p.lineTo(pt.x, pt.y)
            }
        }
    }
    if (started) drawPath(p, AmberGold, style = Stroke(width = ChartConst.SMA_STROKE, cap = StrokeCap.Round))
}

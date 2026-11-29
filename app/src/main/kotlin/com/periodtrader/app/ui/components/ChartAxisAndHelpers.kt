package com.periodtrader.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.TradeExecutionRecord
import com.periodtrader.app.domain.model.UsMacroObservation
import com.periodtrader.app.domain.model.WorldEvent
import com.periodtrader.app.ui.state.ChartEventFilter
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.GoldBg
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.RoseBg
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TealBg
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
internal fun ChartYAxisColumn(
    yMax: Double,
    lastClose: Double,
    yMin: Double,
    smallScale: Boolean,
    symbol: String,
    bottomPad: Dp = 34.dp
) {
    val span = max(0.0, yMax - yMin)
    Column(
        modifier = Modifier.width(78.dp).fillMaxHeight().padding(start = 6.dp, top = 4.dp, bottom = bottomPad),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End
    ) {
        Text(
            formatPriceTick(yMax, smallScale, symbol, span),
            color = TextMuted,
            fontSize = 11.sp,
            fontFamily = MonoFontFamily,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible
        )
        Text(
            formatPriceTick(lastClose, smallScale, symbol, span),
            color = CyanAccent,
            fontSize = 11.sp,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible
        )
        Text(
            formatPriceTick(yMin, smallScale, symbol, span),
            color = TextMuted,
            fontSize = 11.sp,
            fontFamily = MonoFontFamily,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible
        )
    }
}

@Composable
internal fun ChartXAxisDates(bars: List<DailyBar>) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(end = 78.dp, start = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            bars.first().date.format(ChartConst.DATE_AXIS_FMT),
            color = TextMuted,
            fontSize = 12.sp,
            fontFamily = MonoFontFamily
        )
        Text(
            bars[bars.size / 2].date.format(ChartConst.DATE_AXIS_FMT),
            color = TextMuted,
            fontSize = 12.sp,
            fontFamily = MonoFontFamily
        )
        Text(
            bars.last().date.format(ChartConst.DATE_AXIS_FMT),
            color = TextPrimary,
            fontSize = 12.sp,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun SelectedCalloutDetailBox(sel: ChartCallout) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = sel.bgColor,
        border = BorderStroke(1.dp, sel.accentColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(sel.tagTitle, color = sel.accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(sel.badgeBody, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            if (sel is ChartCallout.WorldCallout) {
                Text(sel.fullDetail, color = TextSecondary, fontSize = 12.sp)
            }
        }
    }
}

@Composable
internal fun EmptyChartBox(modifier: Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
            .background(SurfaceDeep, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text("この期間の価格データはありません", color = TextMuted, fontSize = 13.sp)
    }
}

@Composable
fun MiniSparkline(bars: List<DailyBar>, lineColor: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        if (bars.size < 2) return@Canvas
        val minC = bars.minOf { it.close }
        val span = max(ChartConst.EPS_PRICE, bars.maxOf { it.close } - minC)
        val path = Path()
        bars.forEachIndexed { idx, b ->
            val x = (idx.toFloat() / (bars.size - 1)) * size.width
            val norm = ((b.close - minC) / span).toFloat()
            val y = size.height * (1f - norm * ChartConst.SPARK_SCALE - ChartConst.SPARK_PAD)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, lineColor, style = Stroke(width = ChartConst.SMA_STROKE, cap = StrokeCap.Round))
    }
}

internal fun buildCallouts(
    bars: List<DailyBar>,
    events: List<WorldEvent>,
    macroReleases: List<UsMacroObservation>,
    filter: ChartEventFilter
): List<ChartCallout> {
    if (bars.isEmpty()) return emptyList()
    val result = mutableListOf<ChartCallout>()
    if (filter == ChartEventFilter.ALL || filter == ChartEventFilter.WORLD) {
        events.forEach { ev ->
            val d = LocalDate.parse(ev.date)
            val idx = findClosestBarIndex(bars, d)
            if (idx >= 0) {
                val neg = ev.impact == "NEGATIVE"
                result.add(
                    ChartCallout.WorldCallout(
                        barIndex = idx,
                        tagTitle = "${d.format(ChartConst.DATE_AXIS_FMT)} 世界情勢",
                        badgeBody = ev.title,
                        accentColor = if (neg) RoseDown else AmberGold,
                        bgColor = if (neg) RoseBg else GoldBg,
                        fullDetail = ev.detail
                    )
                )
            }
        }
    }
    if (filter == ChartEventFilter.ALL || filter == ChartEventFilter.MACRO) {
        macroReleases.takeLast(2).forEach { m ->
            val nfpIdx = findClosestBarIndex(bars, m.nfpReleaseDate)
            if (nfpIdx >= 0) {
                val nfpStr = String.format(Locale.US, "%+.1f", m.nfpChangeThousands / ChartConst.TEN_K_TO_MAN)
                result.add(
                    ChartCallout.MacroCallout(
                        nfpIdx,
                        "${m.nfpReleaseDate.format(ChartConst.DATE_AXIS_FMT)} 米雇用",
                        "NFP ${nfpStr}万 (${m.unemploymentRatePct}%)",
                        AmberGold,
                        GoldBg
                    )
                )
            }
            val cpiIdx = findClosestBarIndex(bars, m.cpiReleaseDate)
            if (cpiIdx >= 0) {
                result.add(
                    ChartCallout.MacroCallout(
                        cpiIdx,
                        "${m.cpiReleaseDate.format(ChartConst.DATE_AXIS_FMT)} 米CPI",
                        "+${m.cpiYoyPct}% (前 ${m.cpiPrevYoyPct}%)",
                        CyanAccent,
                        TealBg
                    )
                )
            }
        }
    }
    return result.sortedByDescending { it.barIndex }.take(2).sortedBy { it.barIndex }
}

internal fun findClosestBarIndex(bars: List<DailyBar>, target: LocalDate): Int {
    if (bars.isEmpty() || target.isBefore(bars.first().date) || target.isAfter(bars.last().date)) return -1
    var bestIdx = 0
    var bestDist = Long.MAX_VALUE
    bars.forEachIndexed { i, b ->
        val dist = abs(b.date.toEpochDay() - target.toEpochDay())
        if (dist < bestDist) {
            bestDist = dist
            bestIdx = i
        }
    }
    return bestIdx
}

internal fun mapTradePins(bars: List<DailyBar>, trades: List<TradeExecutionRecord>): List<Pair<Int, Color>> =
    trades.mapNotNull { t ->
        val d = runCatching { LocalDate.parse(t.dateIso) }.getOrNull() ?: return@mapNotNull null
        val idx = findClosestBarIndex(bars, d)
        if (idx >= 0) idx to AmberGold else null
    }

internal fun computeSma(bars: List<DailyBar>, period: Int): List<Double?> {
    val out = arrayOfNulls<Double>(bars.size)
    var running = 0.0
    for (i in bars.indices) {
        running += bars[i].close
        if (i >= period) running -= bars[i - period].close
        val window = min(period, i + 1)
        if (window >= ChartConst.MIN_SMA_BARS) out[i] = running / window
    }
    return out.toList()
}

internal fun formatPriceTick(value: Double, smallScale: Boolean, symbol: String, ySpan: Double = 100.0): String = when {
    smallScale -> String.format(Locale.US, if (value < ChartConst.ULTRA_SMALL_FX_CUTOFF) "%.4f" else "%.2f", value)
    symbol == "¥" && (ySpan < ChartConst.FINE_SCALE_SPAN || value < ChartConst.PRICE_THOUSAND) ->
        "$symbol${String.format(Locale.US, "%.2f", value)}"
    symbol == "¥" -> "$symbol${NumberFormat.getNumberInstance(Locale.JAPAN).format(kotlin.math.round(value).toLong())}"
    symbol.isEmpty() && value < ChartConst.FX_DEC_CUTOFF -> String.format(Locale.US, "%.2f", value)
    value >= ChartConst.PRICE_THOUSAND -> "$symbol${kotlin.math.round(value).toInt()}"
    else -> "$symbol${String.format(Locale.US, "%.2f", value)}"
}

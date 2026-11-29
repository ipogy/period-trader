package com.periodtrader.app.ui.components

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.domain.model.TurnSnapshot
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.EmeraldUp
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextSecondary
import kotlin.math.max
import kotlin.math.roundToLong

private object EquityConst {
    const val YEN_PER_MAN = 10_000.0
    const val DATE_YM_LEN = 7
    val PRINCIPAL_SLATE = Color(0xFF64748B)
}

/** Color-line swatch legend matching the lines rendered in [EquityBenchmarkChart]. */
@Composable
fun BenchmarkLegendRow(modifier: Modifier = Modifier) {
    val entries = listOf(
        Triple("あなた", AmberGold, 3.dp),
        Triple("定額積立", EmeraldUp, 3.dp),
        Triple("累計元本", EquityConst.PRINCIPAL_SLATE, 2.dp)
    )
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        entries.forEach { (label, color, thickness) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.width(16.dp).height(thickness).background(color, RoundedCornerShape(2.dp)))
                Text(label, color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Equity comparison curve (Player vs DCA Benchmark vs Principal) with explicit Y/X axes. */
@Composable
fun EquityBenchmarkChart(history: List<TurnSnapshot>, modifier: Modifier = Modifier) {
    if (history.size < 2) {
        Text(
            text = "複数ターン進行後に比較グラフが表示されます",
            color = TextMuted,
            fontSize = 12.sp,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }
    val maxV = history.maxOf { maxOf(it.endingEquityJpy, it.dcaBenchmarkEquityJpy, it.cumulativePrincipalJpy) }
    val minV = history.minOf { minOf(it.endingEquityJpy, it.dcaBenchmarkEquityJpy, it.cumulativePrincipalJpy) }
    val span = max(1.0, maxV - minV)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        EquityChartPlotRow(history = history, minV = minV, maxV = maxV, span = span)
        EquityChartXAxisRow(history = history)
    }
}

@Composable
private fun EquityChartPlotRow(history: List<TurnSnapshot>, minV: Double, maxV: Double, span: Double) {
    Row(modifier = Modifier.fillMaxWidth().height(126.dp)) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(end = 6.dp, top = 6.dp, bottom = 6.dp)
        ) {
            listOf(0f, 0.5f, 1f).forEach { f ->
                drawLine(BorderMuted, Offset(0f, size.height * f), Offset(size.width, size.height * f), 1f)
            }
            plotEquityLine(history, minV, span, Color(0xFF64748B), 2.0f) { it.cumulativePrincipalJpy }
            plotEquityLine(history, minV, span, EmeraldUp, 2.4f) { it.dcaBenchmarkEquityJpy }
            plotEquityLine(history, minV, span, AmberGold, 3.2f) { it.endingEquityJpy }
        }
        Column(
            modifier = Modifier.width(74.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AxisValueLabel(formatManYen(maxV))
            AxisValueLabel(formatManYen(minV + span * 0.5))
            AxisValueLabel(formatManYen(minV))
        }
    }
}

@Composable
private fun AxisValueLabel(text: String) {
    Text(
        text = text,
        color = TextMuted,
        fontSize = 12.sp,
        fontFamily = MonoFontFamily,
        textAlign = TextAlign.End,
        maxLines = 1,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun EquityChartXAxisRow(history: List<TurnSnapshot>) {
    val firstYm = history.first().dateIso.take(EquityConst.DATE_YM_LEN)
    val lastYm = history.last().dateIso.take(EquityConst.DATE_YM_LEN)
    val useFullDate = firstYm == lastYm
    fun fmt(iso: String): String =
        if (useFullDate) iso.drop(5).replace('-', '/') else iso.take(EquityConst.DATE_YM_LEN).replace('-', '/')
    val startTxt = fmt(history.first().dateIso)
    val endTxt = fmt(history.last().dateIso)
    val midTxt = fmt(history[history.size / 2].dateIso)
    val showMid = history.size >= 3 && midTxt != startTxt && midTxt != endTxt

    Row(
        modifier = Modifier.fillMaxWidth().padding(end = 74.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(startTxt, color = TextMuted, fontSize = 12.sp, fontFamily = MonoFontFamily)
        if (showMid) Text(midTxt, color = TextMuted, fontSize = 12.sp, fontFamily = MonoFontFamily)
        Text(endTxt, color = AmberGold, fontSize = 12.sp, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
    }
}

private fun DrawScope.plotEquityLine(
    history: List<TurnSnapshot>,
    minV: Double,
    span: Double,
    lineCol: Color,
    widthPx: Float,
    selector: (TurnSnapshot) -> Double
) {
    val p = Path()
    history.forEachIndexed { idx, snap ->
        val x = (idx.toFloat() / (history.size - 1)) * size.width
        val norm = ((selector(snap) - minV) / span).toFloat().coerceIn(0f, 1f)
        val y = size.height * (1f - norm)
        if (idx == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    drawPath(p, color = lineCol, style = Stroke(width = widthPx, cap = StrokeCap.Round))
}

private fun formatManYen(jpy: Double): String = "¥${(jpy / EquityConst.YEN_PER_MAN).roundToLong()}万"

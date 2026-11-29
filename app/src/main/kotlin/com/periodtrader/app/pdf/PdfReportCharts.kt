package com.periodtrader.app.pdf

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TurnSnapshot
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.round

internal data class PdfAllocationSlice(val label: String, val weightPct: Double, val colorInt: Int)

private object PdfChartConst {
    const val AXIS_PAD = 52f
    const val TOP_PAD = 18f
    const val BOTTOM_PAD = 18f
    const val RIGHT_PAD = 8f
    const val GRID_STEPS = 4
    const val TICK_THREE_DIV = 3
    const val MIN_FOUR_TICKS = 4
    const val DASH_LEN = 4f
    const val DASH_GAP = 3f
    const val LINE_DASHED = 1.2f
    const val LINE_DCA = 1.7f
    const val LINE_USER = 2.3f
    const val LEGEND_OFFSET_Y = 12f
    const val LEGEND_BOX_W = 10f
    const val LEGEND_BOX_TOP = 6f
    const val LEGEND_BOX_BOT = 3f
    const val LEGEND_TEXT_DX = 13f
    const val LEGEND_ITEM_GAP = 18f
    const val TICK_DROP_Y = 11f
    const val ALLOC_MIN_SEG = 0.5f
    const val ALLOC_LEGEND_DY = 12f
    const val ALLOC_LEGEND_STEP_Y = 12f
    const val ALLOC_SWATCH_SIZE = 7f
    const val ALLOC_TEXT_DX = 10f
    const val ALLOC_ITEM_GAP = 10f
    const val ALLOC_END_GAP = 10f
    const val EMPTY_LABEL_DX = 12f
    val SLICE_COLORS = intArrayOf(
        0xFF1D4ED8.toInt(),
        0xFF0D9488.toInt(),
        0xFFD97706.toInt(),
        0xFF7C3AED.toInt(),
        0xFFBE123C.toInt()
    )
}

internal object PdfReportCharts {
    fun drawBenchmarkPerformanceChart(canvas: Canvas, state: SaveSlotState, numFmt: NumberFormat, topY: Float): Float {
        val left = PdfSpec.MARGIN_X
        val w = PdfSpec.CONTENT_W
        val h = PdfSpec.CHART_H
        canvas.drawRoundRect(
            left,
            topY,
            left + w,
            topY + h,
            PdfSpec.CARD_RADIUS,
            PdfSpec.CARD_RADIUS,
            PdfTypography.fill(PdfSpec.SURFACE_LIGHT)
        )
        canvas.drawRoundRect(
            left,
            topY,
            left + w,
            topY + h,
            PdfSpec.CARD_RADIUS,
            PdfSpec.CARD_RADIUS,
            PdfTypography.stroke(PdfSpec.BORDER_LIGHT, PdfSpec.RULE_MID)
        )
        drawChartLegend(canvas, left + PdfChartConst.AXIS_PAD, topY + PdfChartConst.LEGEND_OFFSET_Y)

        val hist = state.history
        val plotLeft = left + PdfChartConst.AXIS_PAD
        val plotTop = topY + PdfChartConst.TOP_PAD
        val plotW = w - PdfChartConst.AXIS_PAD - PdfChartConst.RIGHT_PAD
        val plotH = h - PdfChartConst.TOP_PAD - PdfChartConst.BOTTOM_PAD
        if (hist.size < 2) {
            canvas.drawText(
                "※ 複数ターン経過後に資産・ベンチマーク比較曲線が描画されます",
                plotLeft + PdfChartConst.EMPTY_LABEL_DX,
                plotTop + plotH * PdfSpec.HALF_FLOAT,
                PdfTypography.sans(PdfSpec.INK_MUTED, PdfSpec.FONT_BODY)
            )
            return topY + h + PdfSpec.SECTION_GAP
        }
        drawGridAndLines(canvas, hist, numFmt, left, plotLeft, plotTop, plotW, plotH)
        return topY + h + PdfSpec.SECTION_GAP
    }

    private fun drawChartLegend(canvas: Canvas, startX: Float, y: Float) {
        val items = listOf(
            PdfSpec.GOLD_BANNER to "あなた",
            PdfSpec.TEAL_TEXT to "定額積立(SPY)",
            PdfSpec.INDIGO_LINE to "一括投資(SPY)",
            PdfSpec.INK_MUTED to "累計元本"
        )
        var x = startX
        val labelPaint = PdfTypography.sans(PdfSpec.INK_BODY, PdfSpec.FONT_KPI_LBL, bold = true)
        items.forEach { (col, lbl) ->
            canvas.drawRect(
                x,
                y - PdfChartConst.LEGEND_BOX_TOP,
                x + PdfChartConst.LEGEND_BOX_W,
                y - PdfChartConst.LEGEND_BOX_BOT,
                PdfTypography.fill(col)
            )
            canvas.drawText(lbl, x + PdfChartConst.LEGEND_TEXT_DX, y - 2f, labelPaint)
            x += PdfChartConst.LEGEND_ITEM_GAP + labelPaint.measureText(lbl) + PdfChartConst.EMPTY_LABEL_DX
        }
    }

    private fun drawGridAndLines(
        canvas: Canvas,
        hist: List<TurnSnapshot>,
        numFmt: NumberFormat,
        cardLeft: Float,
        plotLeft: Float,
        plotTop: Float,
        plotW: Float,
        plotH: Float
    ) {
        val maxV = hist.maxOf {
            maxOf(
                it.endingEquityJpy,
                it.dcaBenchmarkEquityJpy,
                it.lumpSumBenchmarkEquityJpy,
                it.cumulativePrincipalJpy
            )
        }
        val minV = hist.minOf {
            minOf(
                it.endingEquityJpy,
                it.dcaBenchmarkEquityJpy,
                it.lumpSumBenchmarkEquityJpy,
                it.cumulativePrincipalJpy
            )
        }
        val span = max(1.0, maxV - minV)
        val gridPaint = PdfTypography.stroke(PdfSpec.BORDER_LIGHT, PdfSpec.RULE_MID)
        val axisPaint = PdfTypography.mono(PdfSpec.INK_MUTED, PdfSpec.FONT_KPI_LBL)
        for (i in 0..PdfChartConst.GRID_STEPS) {
            val frac = i.toFloat() / PdfChartConst.GRID_STEPS
            val py = plotTop + plotH - frac * plotH
            canvas.drawLine(plotLeft, py, plotLeft + plotW, py, gridPaint)
            val manVal = round((minV + span * frac) / PdfSpec.YEN_PER_MAN).toLong()
            PdfPrimitives.drawRightText(
                canvas,
                "${numFmt.format(manVal)}万",
                plotLeft - PdfSpec.PAD_XS,
                py + PdfSpec.PAD_XS,
                axisPaint
            )
        }
        drawAreaAndCurves(canvas, hist, minV, span, plotLeft, plotTop, plotW, plotH)
        drawXAxisTicks(
            canvas,
            hist,
            plotLeft,
            plotTop + plotH + PdfChartConst.TICK_DROP_Y,
            plotW,
            axisPaint,
            cardLeft
        )
    }

    private fun drawAreaAndCurves(
        canvas: Canvas,
        hist: List<TurnSnapshot>,
        minV: Double,
        span: Double,
        plotLeft: Float,
        plotTop: Float,
        plotW: Float,
        plotH: Float
    ) {
        val areaPath = Path()
        val linePath = Path()
        hist.forEachIndexed { idx, snap ->
            val x = plotLeft + (idx.toFloat() / (hist.size - 1)) * plotW
            val py = plotTop + plotH - (((snap.endingEquityJpy - minV) / span).toFloat()) * plotH
            if (idx == 0) {
                areaPath.moveTo(x, plotTop + plotH)
                areaPath.lineTo(x, py)
                linePath.moveTo(x, py)
            } else {
                areaPath.lineTo(x, py)
                linePath.lineTo(x, py)
            }
            if (idx == hist.lastIndex) {
                areaPath.lineTo(x, plotTop + plotH)
                areaPath.close()
            }
        }
        val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(PdfSpec.GOLD_WASH_ALPHA, PdfSpec.GOLD_R, PdfSpec.GOLD_G, PdfSpec.GOLD_B)
            style = Paint.Style.FILL
        }
        canvas.drawPath(areaPath, washPaint)
        drawLineSeries(canvas, hist, minV, span, plotLeft, plotTop, plotW, plotH, true, PdfSpec.INK_MUTED) {
            it.cumulativePrincipalJpy
        }
        drawLineSeries(canvas, hist, minV, span, plotLeft, plotTop, plotW, plotH, true, PdfSpec.INDIGO_LINE) {
            it.lumpSumBenchmarkEquityJpy
        }
        drawLineSeries(canvas, hist, minV, span, plotLeft, plotTop, plotW, plotH, false, PdfSpec.TEAL_TEXT) {
            it.dcaBenchmarkEquityJpy
        }
        canvas.drawPath(linePath, PdfTypography.stroke(PdfSpec.GOLD_BANNER, PdfChartConst.LINE_USER))
    }

    private fun drawLineSeries(
        canvas: Canvas,
        hist: List<TurnSnapshot>,
        minV: Double,
        span: Double,
        plotLeft: Float,
        plotTop: Float,
        plotW: Float,
        plotH: Float,
        dashed: Boolean,
        colorInt: Int,
        selector: (TurnSnapshot) -> Double
    ) {
        val p = Path()
        hist.forEachIndexed { idx, snap ->
            val x = plotLeft + (idx.toFloat() / (hist.size - 1)) * plotW
            val py = plotTop + plotH - (((selector(snap) - minV) / span).toFloat()) * plotH
            if (idx == 0) p.moveTo(x, py) else p.lineTo(x, py)
        }
        val paint = PdfTypography.stroke(
            colorInt,
            if (dashed) PdfChartConst.LINE_DASHED else PdfChartConst.LINE_DCA
        ).apply {
            if (dashed) {
                pathEffect = DashPathEffect(floatArrayOf(PdfChartConst.DASH_LEN, PdfChartConst.DASH_GAP), 0f)
            }
        }
        canvas.drawPath(p, paint)
    }

    private fun drawXAxisTicks(
        canvas: Canvas,
        hist: List<TurnSnapshot>,
        plotLeft: Float,
        y: Float,
        plotW: Float,
        axisPaint: Paint,
        cardLeft: Float
    ) {
        val tickIndices = if (hist.size >= PdfChartConst.MIN_FOUR_TICKS) {
            listOf(
                0,
                hist.lastIndex / PdfChartConst.TICK_THREE_DIV,
                (hist.lastIndex * 2) / PdfChartConst.TICK_THREE_DIV,
                hist.lastIndex
            ).distinct()
        } else {
            listOf(0, hist.lastIndex).distinct()
        }
        tickIndices.forEach { i ->
            val txt = hist[i].dateIso.replace('-', '/')
            val frac = i.toFloat() / max(1, hist.lastIndex)
            val x = (plotLeft + frac * plotW - axisPaint.measureText(txt) * frac)
                .coerceAtLeast(cardLeft + PdfSpec.PAD_XS)
            canvas.drawText(txt, x, y, axisPaint)
        }
    }

    fun drawAllocationStackedBar(canvas: Canvas, slices: List<PdfAllocationSlice>, topY: Float): Float {
        if (slices.isEmpty()) return topY
        val left = PdfSpec.MARGIN_X
        val barW = PdfSpec.CONTENT_W
        var curX = left
        slices.forEachIndexed { idx, s ->
            val segW = if (idx == slices.lastIndex) {
                (left + barW - curX).coerceAtLeast(0f)
            } else {
                (s.weightPct / PdfSpec.HUNDRED_PCT).toFloat() * barW
            }
            if (segW > PdfChartConst.ALLOC_MIN_SEG) {
                canvas.drawRect(curX, topY, curX + segW, topY + PdfSpec.BAR_H, PdfTypography.fill(s.colorInt))
                curX += segW
            }
        }
        canvas.drawRect(
            left,
            topY,
            left + barW,
            topY + PdfSpec.BAR_H,
            PdfTypography.stroke(PdfSpec.INK_PRIMARY, PdfSpec.RULE_MID)
        )
        var lx = left
        var ly = topY + PdfSpec.BAR_H + PdfChartConst.ALLOC_LEGEND_DY
        val lblPaint = PdfTypography.sans(PdfSpec.INK_BODY, PdfSpec.FONT_KPI_LBL)
        slices.forEach { s ->
            val txt = "${s.label} ${String.format(Locale.US, "%.1f%%", s.weightPct)}"
            val itemW = PdfChartConst.ALLOC_END_GAP + lblPaint.measureText(txt) + PdfChartConst.ALLOC_ITEM_GAP
            if (lx + itemW > left + barW) {
                lx = left
                ly += PdfChartConst.ALLOC_LEGEND_STEP_Y
            }
            canvas.drawRect(
                lx,
                ly - PdfChartConst.ALLOC_SWATCH_SIZE,
                lx + PdfChartConst.ALLOC_SWATCH_SIZE,
                ly,
                PdfTypography.fill(s.colorInt)
            )
            canvas.drawText(txt, lx + PdfChartConst.ALLOC_TEXT_DX, ly, lblPaint)
            lx += itemW
        }
        return ly + PdfChartConst.ALLOC_END_GAP
    }

    fun sliceColorAt(index: Int, isCash: Boolean): Int =
        if (isCash) PdfSpec.ALLOC_BAR_SLATE else PdfChartConst.SLICE_COLORS[index % PdfChartConst.SLICE_COLORS.size]
}

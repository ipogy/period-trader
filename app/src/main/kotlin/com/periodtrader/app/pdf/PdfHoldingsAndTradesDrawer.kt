package com.periodtrader.app.pdf

import android.graphics.Canvas
import com.periodtrader.app.domain.engine.MarketDataLookup
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.PositionLot
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TradeExecutionRecord
import com.periodtrader.app.domain.model.displayShortLabel
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

private object HoldingsPdfConst {
    const val HOLD_NEED_SPACE = 40f
    const val TRADE_NEED_SPACE = 48f
    const val HOLD_QTY_X = 145f
    const val HOLD_MARGIN_X = 330f
    const val HOLD_MV_X = 410f
    const val HOLD_PNL_X = 485f
    const val HOLD_NAME_MAX_W = 134f
    const val HOLD_QTY_MAX_W = 108f
    const val TR_NAME_X = 66f
    const val TR_ACT_X = 185f
    const val TR_QTY_X = 298f
    const val TR_GROSS_X = 382f
    const val TR_COST_X = 455f
    const val TR_NAME_MAX_W = 114f
    const val TR_QTY_MAX_W = 62f
    const val TOP_SLICE_COUNT = 4
    const val MIN_SLICE_PCT = 0.5
}

internal object PdfHoldingsAndTradesDrawer {
    fun drawHoldingsAndTradesSection(
        cursor: PdfPageCursor,
        state: SaveSlotState,
        totalEquity: Double,
        curDate: LocalDate,
        lookup: MarketDataLookup,
        numFmt: NumberFormat
    ) {
        var y = PdfPrimitives.drawSectionHeading(
            cursor.canvas,
            cursor.y,
            "04",
            "保有ポジション明細 (${state.currentDateIso}時点)"
        )
        val sortedLots = state.positions.values.map { lot ->
            lot to TradingSimulationEngine.computePositionMarketValueJpy(lot, curDate, lookup)
        }.sortedByDescending { it.second }
        val slices = buildAllocationSlices(sortedLots, state.cashJpy, totalEquity, lookup)
        y = PdfReportCharts.drawAllocationStackedBar(cursor.canvas, slices, y)
        cursor.y = y
        drawHoldingsBooktabsTable(cursor, sortedLots, state.cashJpy, totalEquity, lookup, numFmt)
        cursor.y += PdfSpec.SECTION_GAP
        drawTradesBooktabsTable(cursor, state.trades.reversed(), lookup, numFmt)
    }

    private fun drawHoldingsBooktabsTable(
        cursor: PdfPageCursor,
        lots: List<Pair<PositionLot, Double>>,
        cashJpy: Double,
        totalEquity: Double,
        lookup: MarketDataLookup,
        numFmt: NumberFormat
    ) {
        cursor.ensureSpace(HoldingsPdfConst.HOLD_NEED_SPACE)
        cursor.y = drawHoldingsHeader(cursor.canvas, cursor.y)
        if (lots.isEmpty()) {
            cursor.canvas.drawText(
                "現在保有ポジションはありません (現金比率 100.0%)",
                PdfSpec.MARGIN_X + PdfSpec.PAD_SM,
                cursor.y + PdfSpec.TEXT_ROW_DY,
                PdfTypography.sans(PdfSpec.INK_MUTED, PdfSpec.FONT_BODY)
            )
            cursor.y += PdfSpec.ROW_H
        } else {
            lots.forEachIndexed { idx, (lot, mv) ->
                cursor.ensureSpace(PdfSpec.ROW_H + PdfSpec.PAD_SM) { c ->
                    drawHoldingsHeader(c, PdfSpec.CONT_START_Y)
                }
                drawHoldingRow(cursor.canvas, cursor.y, idx, lot, mv, totalEquity, lookup, numFmt)
                cursor.y += PdfSpec.ROW_H
            }
        }
        if (cashJpy > 0.0) {
            drawCashSummaryRow(cursor, cashJpy, totalEquity, numFmt)
        }
        PdfPrimitives.drawBooktabsRule(cursor.canvas, cursor.y, heavy = true)
    }

    private fun drawCashSummaryRow(cursor: PdfPageCursor, cashJpy: Double, totalEquity: Double, numFmt: NumberFormat) {
        cursor.ensureSpace(PdfSpec.ROW_H + PdfSpec.PAD_SM)
        val cashW = if (totalEquity > 0.0) (cashJpy / totalEquity) * PdfSpec.HUNDRED_PCT else 0.0
        val ty = cursor.y + PdfSpec.TEXT_ROW_DY
        cursor.canvas.drawRect(
            PdfSpec.MARGIN_X,
            cursor.y,
            PdfSpec.MARGIN_X + PdfSpec.CONTENT_W,
            cursor.y + PdfSpec.ROW_H,
            PdfTypography.fill(PdfSpec.SURFACE_ALT)
        )
        cursor.canvas.drawText(
            "現金 JPY（待機余力）",
            PdfSpec.MARGIN_X + PdfSpec.PAD_SM,
            ty,
            PdfTypography.sans(PdfSpec.INK_PRIMARY, PdfSpec.FONT_TH, bold = true)
        )
        PdfPrimitives.drawRightText(
            cursor.canvas,
            PdfPrimitives.formatJpy(cashJpy, numFmt),
            PdfSpec.MARGIN_X + HoldingsPdfConst.HOLD_MV_X,
            ty,
            PdfTypography.mono(PdfSpec.INK_PRIMARY, PdfSpec.FONT_TH, bold = true)
        )
        PdfPrimitives.drawRightText(
            cursor.canvas,
            String.format(Locale.US, "%.1f%%", cashW),
            PdfSpec.MARGIN_X + PdfSpec.CONTENT_W - PdfSpec.PAD_SM,
            ty,
            PdfTypography.mono(PdfSpec.INK_MUTED, PdfSpec.FONT_TH)
        )
        cursor.y += PdfSpec.ROW_H
    }

    private fun drawHoldingsHeader(canvas: Canvas, y: Float): Float {
        PdfPrimitives.drawBooktabsRule(canvas, y, heavy = true)
        val p = PdfTypography.sans(PdfSpec.INK_PRIMARY, PdfSpec.FONT_TH, bold = true)
        val hy = y + PdfSpec.TEXT_ROW_DY
        canvas.drawText("銘柄", PdfSpec.MARGIN_X + PdfSpec.PAD_SM, hy, p)
        canvas.drawText("区分・数量", PdfSpec.MARGIN_X + HoldingsPdfConst.HOLD_QTY_X, hy, p)
        PdfPrimitives.drawRightText(canvas, "投下/証拠金", PdfSpec.MARGIN_X + HoldingsPdfConst.HOLD_MARGIN_X, hy, p)
        PdfPrimitives.drawRightText(canvas, "現在評価額", PdfSpec.MARGIN_X + HoldingsPdfConst.HOLD_MV_X, hy, p)
        PdfPrimitives.drawRightText(canvas, "含み損益", PdfSpec.MARGIN_X + HoldingsPdfConst.HOLD_PNL_X, hy, p)
        PdfPrimitives.drawRightText(canvas, "比率", PdfSpec.MARGIN_X + PdfSpec.CONTENT_W - PdfSpec.PAD_SM, hy, p)
        PdfPrimitives.drawBooktabsRule(canvas, y + PdfSpec.HEADER_LINE_DY, heavy = false)
        return y + PdfSpec.ROW_H + 1f
    }

    private fun drawZebraBackground(canvas: Canvas, y: Float, height: Float, idx: Int) {
        if (idx % 2 == 1) {
            canvas.drawRect(
                PdfSpec.MARGIN_X,
                y,
                PdfSpec.MARGIN_X + PdfSpec.CONTENT_W,
                y + height,
                PdfTypography.fill(PdfSpec.SURFACE_ALT)
            )
        }
    }

    private fun drawHoldingRow(
        canvas: Canvas,
        y: Float,
        idx: Int,
        lot: PositionLot,
        mv: Double,
        totalEquity: Double,
        lookup: MarketDataLookup,
        numFmt: NumberFormat
    ) {
        drawZebraBackground(canvas, y, PdfSpec.ROW_H, idx)
        val spec = lookup.getSpec(lot.instrumentId)
        val shortName = spec?.displayShortLabel() ?: lot.ticker
        val side = if (lot.isShort) "売" else "買"
        val levTag = if (lot.isLeveraged) " ${String.format(Locale.US, "%.1fx", lot.leverageUsed)}" else ""
        val qtyTxt = "$side ${numFmt.format(round(lot.quantity).toLong())}${spec?.unitLabel.orEmpty()}$levTag"
        val pnl = mv - lot.marginPostedJpy
        val weight = if (totalEquity > 0.0) (mv / totalEquity) * PdfSpec.HUNDRED_PCT else 0.0
        val ty = y + PdfSpec.TEXT_ROW_DY
        val bodyP = PdfTypography.sans(PdfSpec.INK_PRIMARY, PdfSpec.FONT_TH, bold = true)
        val mutedP = PdfTypography.sans(PdfSpec.INK_BODY, PdfSpec.FONT_SMALL)
        val monoP = PdfTypography.mono(PdfSpec.INK_PRIMARY, PdfSpec.FONT_TH)
        val pnlCol = if (pnl >= 0.0) PdfSpec.POSITIVE_GREEN else PdfSpec.NEGATIVE_CRIMSON
        canvas.drawText(
            PdfPrimitives.clipToWidth(shortName, bodyP, HoldingsPdfConst.HOLD_NAME_MAX_W),
            PdfSpec.MARGIN_X + PdfSpec.PAD_SM,
            ty,
            bodyP
        )
        canvas.drawText(
            PdfPrimitives.clipToWidth(qtyTxt, mutedP, HoldingsPdfConst.HOLD_QTY_MAX_W),
            PdfSpec.MARGIN_X + HoldingsPdfConst.HOLD_QTY_X,
            ty,
            mutedP
        )
        val marginStr = PdfPrimitives.formatJpy(lot.marginPostedJpy, numFmt)
        PdfPrimitives.drawRightText(canvas, marginStr, PdfSpec.MARGIN_X + HoldingsPdfConst.HOLD_MARGIN_X, ty, monoP)
        val mvStr = PdfPrimitives.formatJpy(mv, numFmt)
        PdfPrimitives.drawRightText(canvas, mvStr, PdfSpec.MARGIN_X + HoldingsPdfConst.HOLD_MV_X, ty, monoP)
        val pnlStr = PdfPrimitives.formatJpy(pnl, numFmt, true)
        PdfPrimitives.drawRightText(
            canvas,
            pnlStr,
            PdfSpec.MARGIN_X + HoldingsPdfConst.HOLD_PNL_X,
            ty,
            PdfTypography.mono(pnlCol, PdfSpec.FONT_TH, bold = true)
        )
        val wStr = String.format(Locale.US, "%.1f%%", weight)
        PdfPrimitives.drawRightText(canvas, wStr, PdfSpec.MARGIN_X + PdfSpec.CONTENT_W - PdfSpec.PAD_SM, ty, monoP)
    }

    private fun drawTradesBooktabsTable(
        cursor: PdfPageCursor,
        trades: List<TradeExecutionRecord>,
        lookup: MarketDataLookup,
        numFmt: NumberFormat
    ) {
        cursor.ensureSpace(HoldingsPdfConst.TRADE_NEED_SPACE)
        cursor.y = PdfPrimitives.drawSectionHeading(
            cursor.canvas,
            cursor.y,
            "05",
            "全約定取引履歴 (${trades.size}件)"
        )
        cursor.y = drawTradesHeader(cursor.canvas, cursor.y)
        if (trades.isEmpty()) {
            cursor.canvas.drawText(
                "取引約定履歴はありません",
                PdfSpec.MARGIN_X + PdfSpec.PAD_SM,
                cursor.y + PdfSpec.TEXT_ROW_DY,
                PdfTypography.sans(PdfSpec.INK_MUTED, PdfSpec.FONT_BODY)
            )
            cursor.y += PdfSpec.ROW_H
        } else {
            trades.forEachIndexed { idx, trade ->
                cursor.ensureSpace(PdfSpec.SMALL_ROW_H + PdfSpec.PAD_SM) { c ->
                    drawTradesHeader(c, PdfSpec.CONT_START_Y)
                }
                drawTradeRow(cursor.canvas, cursor.y, idx, trade, lookup, numFmt)
                cursor.y += PdfSpec.SMALL_ROW_H
            }
        }
        PdfPrimitives.drawBooktabsRule(cursor.canvas, cursor.y, heavy = true)
    }

    private fun drawTradesHeader(canvas: Canvas, y: Float): Float {
        PdfPrimitives.drawBooktabsRule(canvas, y, heavy = true)
        val p = PdfTypography.sans(PdfSpec.INK_PRIMARY, PdfSpec.FONT_SMALL, bold = true)
        val hy = y + PdfSpec.TEXT_SMALL_DY
        canvas.drawText("約定日", PdfSpec.MARGIN_X + PdfSpec.PAD_XS, hy, p)
        canvas.drawText("銘柄", PdfSpec.MARGIN_X + HoldingsPdfConst.TR_NAME_X, hy, p)
        canvas.drawText("区分", PdfSpec.MARGIN_X + HoldingsPdfConst.TR_ACT_X, hy, p)
        PdfPrimitives.drawRightText(canvas, "数量", PdfSpec.MARGIN_X + HoldingsPdfConst.TR_QTY_X, hy, p)
        PdfPrimitives.drawRightText(canvas, "約定代金", PdfSpec.MARGIN_X + HoldingsPdfConst.TR_GROSS_X, hy, p)
        PdfPrimitives.drawRightText(canvas, "手数料/税", PdfSpec.MARGIN_X + HoldingsPdfConst.TR_COST_X, hy, p)
        PdfPrimitives.drawRightText(canvas, "確定損益", PdfSpec.MARGIN_X + PdfSpec.CONTENT_W - PdfSpec.PAD_XS, hy, p)
        PdfPrimitives.drawBooktabsRule(canvas, y + PdfSpec.SMALL_HEADER_LINE_DY, heavy = false)
        return y + PdfSpec.SMALL_ROW_H + 1f
    }

    private fun resolveActionColor(action: OrderAction): Int = when (action) {
        OrderAction.STOP_OUT -> PdfSpec.NEGATIVE_CRIMSON
        OrderAction.BOND_REDEMPTION, OrderAction.SELL_HOLDING -> PdfSpec.GOLD_TEXT
        OrderAction.SHORT_SELL, OrderAction.DOTEN_REVERSE -> PdfSpec.INDIGO_LINE
        OrderAction.BUY -> PdfSpec.TEAL_TEXT
    }

    private fun drawTradeRow(
        canvas: Canvas,
        y: Float,
        idx: Int,
        t: TradeExecutionRecord,
        lookup: MarketDataLookup,
        numFmt: NumberFormat
    ) {
        drawZebraBackground(canvas, y, PdfSpec.SMALL_ROW_H, idx)
        val shortName = lookup.getSpec(t.instrumentId)?.displayShortLabel() ?: t.ticker
        val ty = y + PdfSpec.TEXT_SMALL_DY
        val dateP = PdfTypography.mono(PdfSpec.INK_MUTED, PdfSpec.FONT_KPI_LBL)
        val textP = PdfTypography.sans(PdfSpec.INK_PRIMARY, PdfSpec.FONT_SMALL)
        val actColor = resolveActionColor(t.action)
        val actLbl = if (t.leverage > 1.0 && t.action != OrderAction.STOP_OUT) {
            val levTxt = if (t.leverage == kotlin.math.floor(t.leverage)) {
                "${t.leverage.toInt()}x"
            } else {
                String.format(Locale.US, "%.1fx", t.leverage)
            }
            "${t.action.labelJa}$levTxt"
        } else {
            t.action.labelJa
        }
        val qtyTxt = "${numFmt.format(round(t.quantity).toLong())}${t.unitLabel}"
        val hasPnl = abs(t.realizedPnlJpy) >= PdfSpec.YEN_HALF_EPS
        val pnlTxt = if (!hasPnl) "-" else PdfPrimitives.formatJpy(t.realizedPnlJpy, numFmt, true)
        val pnlCol = when {
            !hasPnl -> PdfSpec.INK_MUTED
            t.realizedPnlJpy > 0.0 -> PdfSpec.POSITIVE_GREEN
            else -> PdfSpec.NEGATIVE_CRIMSON
        }
        canvas.drawText(t.dateIso.replace('-', '/'), PdfSpec.MARGIN_X + PdfSpec.PAD_XS, ty, dateP)
        canvas.drawText(
            PdfPrimitives.clipToWidth(shortName, textP, HoldingsPdfConst.TR_NAME_MAX_W),
            PdfSpec.MARGIN_X + HoldingsPdfConst.TR_NAME_X,
            ty,
            textP
        )
        canvas.drawText(
            actLbl,
            PdfSpec.MARGIN_X + HoldingsPdfConst.TR_ACT_X,
            ty,
            PdfTypography.sans(actColor, PdfSpec.FONT_SMALL, bold = true)
        )
        val clipQty = PdfPrimitives.clipToWidth(qtyTxt, dateP, HoldingsPdfConst.TR_QTY_MAX_W)
        PdfPrimitives.drawRightText(canvas, clipQty, PdfSpec.MARGIN_X + HoldingsPdfConst.TR_QTY_X, ty, dateP)
        val grossStr = PdfPrimitives.formatJpy(t.grossJpy, numFmt)
        PdfPrimitives.drawRightText(
            canvas,
            grossStr,
            PdfSpec.MARGIN_X + HoldingsPdfConst.TR_GROSS_X,
            ty,
            PdfTypography.mono(PdfSpec.INK_PRIMARY, PdfSpec.FONT_SMALL)
        )
        val costStr = PdfPrimitives.formatJpy(t.feeJpy + t.taxJpy, numFmt)
        PdfPrimitives.drawRightText(canvas, costStr, PdfSpec.MARGIN_X + HoldingsPdfConst.TR_COST_X, ty, dateP)
        val pnlPaint = PdfTypography.mono(pnlCol, PdfSpec.FONT_SMALL, bold = hasPnl)
        PdfPrimitives.drawRightText(canvas, pnlTxt, PdfSpec.MARGIN_X + PdfSpec.CONTENT_W - PdfSpec.PAD_XS, ty, pnlPaint)
    }

    private fun buildAllocationSlices(
        lots: List<Pair<PositionLot, Double>>,
        cashJpy: Double,
        totalEquity: Double,
        lookup: MarketDataLookup
    ): List<PdfAllocationSlice> {
        if (totalEquity <= 0.0) return emptyList()
        val out = mutableListOf<PdfAllocationSlice>()
        lots.take(HoldingsPdfConst.TOP_SLICE_COUNT).forEachIndexed { idx, (lot, mv) ->
            val pct = (max(0.0, mv) / totalEquity) * PdfSpec.HUNDRED_PCT
            if (pct >= HoldingsPdfConst.MIN_SLICE_PCT) {
                val lbl = lookup.getSpec(lot.instrumentId)?.displayShortLabel() ?: lot.ticker
                out += PdfAllocationSlice(lbl, pct, PdfReportCharts.sliceColorAt(idx, isCash = false))
            }
        }
        if (lots.size > HoldingsPdfConst.TOP_SLICE_COUNT) {
            val otherPct = (
                lots.drop(HoldingsPdfConst.TOP_SLICE_COUNT).sumOf { max(0.0, it.second) } / totalEquity
                ) * PdfSpec.HUNDRED_PCT
            if (otherPct >= HoldingsPdfConst.MIN_SLICE_PCT) {
                out += PdfAllocationSlice("その他銘柄", otherPct, PdfSpec.INK_MUTED)
            }
        }
        val cashPct = (max(0.0, cashJpy) / totalEquity) * PdfSpec.HUNDRED_PCT
        if (cashPct >= HoldingsPdfConst.MIN_SLICE_PCT) {
            out += PdfAllocationSlice("現金 JPY", cashPct, PdfReportCharts.sliceColorAt(0, isCash = true))
        }
        return out
    }
}

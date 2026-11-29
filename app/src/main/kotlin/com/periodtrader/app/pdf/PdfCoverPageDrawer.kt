package com.periodtrader.app.pdf

import android.graphics.Canvas
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TurnSnapshot
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

private object CoverConst {
    const val TITLE_Y = 28f
    const val SUBTITLE_Y = 49f
    const val RANK_TAG_Y = 24f
    const val RANK_VAL_Y = 49f
    const val KPI_LBL_DY = 13f
    const val KPI_VAL_DY = 30f
    const val KPI_SUB_DY = 42f
    const val KPI_PAD_X = 8f
    const val KPI_CLIP_PAD = 14f
    const val LEDGER_HEAD_DY = 3f
    const val LEDGER_HEAD_RULE_OFFSET = 10f
    const val LEDGER_RULE_Y_STEP = 8f
    const val CALLOUT_TEXT_DY = 15f
    const val CALLOUT_LINE_PAD = 16f
}

internal object PdfCoverPageDrawer {
    fun drawSummaryCoverPage(
        cursor: PdfPageCursor,
        state: SaveSlotState,
        totalEquity: Double,
        pureGain: Double,
        rankLabel: String,
        numFmt: NumberFormat
    ) {
        val canvas = cursor.canvas
        drawExecutiveBanner(canvas, state, rankLabel)
        var y = PdfSpec.BANNER_H + PdfSpec.SECTION_GAP
        y = drawKpiGrid(canvas, state, totalEquity, pureGain, numFmt, y)
        y = PdfPrimitives.drawSectionHeading(canvas, y, "01", "資産推移 & ベンチマーク比較")
        y = PdfReportCharts.drawBenchmarkPerformanceChart(canvas, state, numFmt, y)
        y = PdfPrimitives.drawSectionHeading(canvas, y, "02", "通算損益・コスト・税金 (20.315%) 明細")
        y = drawBooktabsLedgerTable(canvas, state, totalEquity, pureGain, numFmt, y)
        cursor.y = y
        drawAnalystCommentCallout(cursor, state)
    }

    private fun drawExecutiveBanner(canvas: Canvas, state: SaveSlotState, rankLabel: String) {
        canvas.drawRect(0f, 0f, PdfSpec.PAGE_W.toFloat(), PdfSpec.BANNER_H, PdfTypography.fill(PdfSpec.NAVY_BG))
        canvas.drawLine(
            0f,
            PdfSpec.BANNER_H,
            PdfSpec.PAGE_W.toFloat(),
            PdfSpec.BANNER_H,
            PdfTypography.stroke(PdfSpec.GOLD_BANNER, PdfSpec.RULE_BANNER)
        )
        val turnsDone = max(0, state.history.size - 1)
        canvas.drawText(
            "時限トレード 運用戦績報告書",
            PdfSpec.MARGIN_X,
            CoverConst.TITLE_Y,
            PdfTypography.serifBold(PdfSpec.WHITE, PdfSpec.FONT_TITLE)
        )
        canvas.drawText(
            "${state.title} ｜ 期間 ${state.config.startDateIso}〜${state.currentDateIso} (${turnsDone}期) ｜ " +
                "${state.config.interval.labelJa}・${state.config.ruleMode.numberTag}",
            PdfSpec.MARGIN_X,
            CoverConst.SUBTITLE_Y,
            PdfTypography.sans(PdfSpec.BANNER_SUB_TEXT, PdfSpec.FONT_SUB)
        )
        val rx = PdfSpec.MARGIN_X + PdfSpec.CONTENT_W - PdfSpec.RANK_BOX_W
        canvas.drawRoundRect(
            rx,
            PdfSpec.RANK_BOX_TOP,
            rx + PdfSpec.RANK_BOX_W,
            PdfSpec.RANK_BOX_BOTTOM,
            PdfSpec.RANK_BOX_RADIUS,
            PdfSpec.RANK_BOX_RADIUS,
            PdfTypography.fill(PdfSpec.GOLD_BANNER)
        )
        val tagP = PdfTypography.sans(PdfSpec.NAVY_BG, PdfSpec.FONT_RANK_TAG, bold = true)
        canvas.drawText(
            "RANK",
            rx + (PdfSpec.RANK_BOX_W - tagP.measureText("RANK")) * PdfSpec.HALF_FLOAT,
            CoverConst.RANK_TAG_Y,
            tagP
        )
        val valP = PdfTypography.mono(PdfSpec.NAVY_BG, PdfSpec.FONT_RANK, bold = true)
        canvas.drawText(
            rankLabel,
            rx + (PdfSpec.RANK_BOX_W - valP.measureText(rankLabel)) * PdfSpec.HALF_FLOAT,
            CoverConst.RANK_VAL_Y,
            valP
        )
    }

    private fun drawKpiGrid(
        canvas: Canvas,
        state: SaveSlotState,
        totalEquity: Double,
        pureGain: Double,
        numFmt: NumberFormat,
        topY: Float
    ): Float {
        val principal = max(1.0, state.cumulativePrincipalJpy)
        val roiPct = (pureGain / principal) * PdfSpec.HUNDRED_PCT
        val steps = state.history.drop(1)
        val winCount = steps.count { it.pureReturnJpy > 0.0 }
        val winRate = if (steps.isNotEmpty()) (winCount.toDouble() / steps.size) * PdfSpec.HUNDRED_PCT else 0.0
        val maxDd = computeMaxDrawdownPct(state.history)
        val dcaEq = state.history.lastOrNull()?.dcaBenchmarkEquityJpy ?: totalEquity
        val vsDca = totalEquity - dcaEq
        val pnlCol = when {
            abs(roiPct) < PdfSpec.NEUTRAL_PCT_EPS -> PdfSpec.INK_PRIMARY
            pureGain > 0.0 -> PdfSpec.POSITIVE_GREEN
            else -> PdfSpec.NEGATIVE_CRIMSON
        }
        val dcaCol = when {
            abs(vsDca) < PdfSpec.YEN_HALF_EPS -> PdfSpec.INK_PRIMARY
            vsDca > 0.0 -> PdfSpec.POSITIVE_GREEN
            else -> PdfSpec.NEGATIVE_CRIMSON
        }
        val ddLabel = if (maxDd < PdfSpec.NEUTRAL_PCT_EPS) {
            "最大DD 0.0%"
        } else {
            "最大DD -${String.format(Locale.US, "%.1f%%", maxDd)}"
        }
        val cards = listOf(
            Triple(
                "期末総資産評価額",
                PdfPrimitives.formatJpy(totalEquity, numFmt),
                "元本 ${PdfPrimitives.formatJpy(principal, numFmt)}"
            ),
            Triple(
                "純運用損益 (ROI)",
                PdfPrimitives.formatJpy(pureGain, numFmt, true),
                formatSignedPct(roiPct)
            ),
            Triple(
                "勝率・最大DD",
                "${String.format(Locale.US, "%.1f%%", winRate)} ($winCount/${steps.size}勝)",
                ddLabel
            ),
            Triple(
                "対 定額積立(SPY)",
                PdfPrimitives.formatJpy(vsDca, numFmt, true),
                "ベンチマーク超過差額"
            )
        )
        drawKpiCardsRow(canvas, cards, topY, pnlCol, dcaCol)
        return topY + PdfSpec.KPI_H + PdfSpec.SECTION_GAP + PdfSpec.PAD_XS
    }

    private fun drawKpiCardsRow(
        canvas: Canvas,
        cards: List<Triple<String, String, String>>,
        topY: Float,
        pnlCol: Int,
        dcaCol: Int
    ) {
        val cardW = (PdfSpec.CONTENT_W - PdfSpec.KPI_GAP * (PdfSpec.KPI_COLS - 1)) / PdfSpec.KPI_COLS
        cards.forEachIndexed { idx, (label, value, sub) ->
            val cx = PdfSpec.MARGIN_X + idx * (cardW + PdfSpec.KPI_GAP)
            canvas.drawRoundRect(
                cx,
                topY,
                cx + cardW,
                topY + PdfSpec.KPI_H,
                PdfSpec.CARD_RADIUS,
                PdfSpec.CARD_RADIUS,
                PdfTypography.fill(PdfSpec.SURFACE_LIGHT)
            )
            canvas.drawRoundRect(
                cx,
                topY,
                cx + cardW,
                topY + PdfSpec.KPI_H,
                PdfSpec.CARD_RADIUS,
                PdfSpec.CARD_RADIUS,
                PdfTypography.stroke(PdfSpec.BORDER_LIGHT, PdfSpec.RULE_MID)
            )
            canvas.drawText(
                label,
                cx + CoverConst.KPI_PAD_X,
                topY + CoverConst.KPI_LBL_DY,
                PdfTypography.sans(PdfSpec.INK_MUTED, PdfSpec.FONT_KPI_LBL, bold = true)
            )
            val valColor = when (idx) {
                PdfSpec.KPI_IDX_PNL -> pnlCol
                PdfSpec.KPI_IDX_DCA -> dcaCol
                else -> PdfSpec.INK_PRIMARY
            }
            val valPaint = PdfTypography.mono(valColor, PdfSpec.FONT_KPI_VAL, bold = true)
            val subPaint = PdfTypography.sans(PdfSpec.INK_MUTED, PdfSpec.FONT_KPI_LBL)
            canvas.drawText(
                PdfPrimitives.clipToWidth(value, valPaint, cardW - CoverConst.KPI_CLIP_PAD),
                cx + CoverConst.KPI_PAD_X,
                topY + CoverConst.KPI_VAL_DY,
                valPaint
            )
            canvas.drawText(
                PdfPrimitives.clipToWidth(sub, subPaint, cardW - CoverConst.KPI_CLIP_PAD),
                cx + CoverConst.KPI_PAD_X,
                topY + CoverConst.KPI_SUB_DY,
                subPaint
            )
        }
    }

    private fun drawBooktabsLedgerTable(
        canvas: Canvas,
        state: SaveSlotState,
        totalEquity: Double,
        pureGain: Double,
        numFmt: NumberFormat,
        startY: Float
    ): Float {
        var y = startY
        val rows = buildLedgerRows(state, totalEquity, pureGain, numFmt)
        PdfPrimitives.drawBooktabsRule(canvas, y - CoverConst.LEDGER_HEAD_RULE_OFFSET, heavy = true)
        val thP = PdfTypography.sans(PdfSpec.INK_PRIMARY, PdfSpec.FONT_TH, bold = true)
        canvas.drawText("勘定科目", PdfSpec.MARGIN_X + PdfSpec.PAD_SM, y + CoverConst.LEDGER_HEAD_DY, thP)
        PdfPrimitives.drawRightText(
            canvas,
            "累計金額 (円)",
            PdfSpec.MARGIN_X + PdfSpec.CONTENT_W - PdfSpec.PAD_SM,
            y + CoverConst.LEDGER_HEAD_DY,
            thP
        )
        y += CoverConst.LEDGER_RULE_Y_STEP
        PdfPrimitives.drawBooktabsRule(canvas, y, heavy = false)
        y = drawLedgerRows(canvas, rows, y)
        PdfPrimitives.drawBooktabsRule(canvas, y, heavy = true)
        return y + PdfSpec.SECTION_GAP
    }

    private fun buildLedgerRows(
        state: SaveSlotState,
        totalEquity: Double,
        pureGain: Double,
        numFmt: NumberFormat
    ): List<Triple<String, String, Double?>> {
        val settledCarry = state.totalRealizedGainJpy + state.totalIncomeJpy + state.totalSwapJpy -
            state.totalFeeJpy - state.totalTaxJpy
        val unrealCapital = pureGain - settledCarry
        return listOf(
            Triple(
                "確定キャピタルゲイン（売買確定）",
                PdfPrimitives.formatJpy(state.totalRealizedGainJpy, numFmt, true),
                state.totalRealizedGainJpy
            ),
            Triple(
                "評価損益（保有ポジション含み）",
                PdfPrimitives.formatJpy(unrealCapital, numFmt, true),
                unrealCapital
            ),
            Triple(
                "インカムゲイン（配当・分配・国債利払）",
                PdfPrimitives.formatJpy(state.totalIncomeJpy, numFmt, true),
                state.totalIncomeJpy
            ),
            Triple("FX スワップ損益合計", PdfPrimitives.formatJpy(state.totalSwapJpy, numFmt, true), state.totalSwapJpy),
            Triple(
                "売買手数料・為替スプレッド合計",
                "-${PdfPrimitives.formatJpy(state.totalFeeJpy, numFmt)}",
                -state.totalFeeJpy
            ),
            Triple(
                "譲渡益・配当源泉課税合計 (20.315%)",
                "-${PdfPrimitives.formatJpy(state.totalTaxJpy, numFmt)}",
                -state.totalTaxJpy
            ),
            Triple("期末 現金残高（待機余力）", PdfPrimitives.formatJpy(state.cashJpy, numFmt), null),
            Triple(
                "期末 総資産評価額（元本 ${PdfPrimitives.formatJpy(state.cumulativePrincipalJpy, numFmt)}）",
                PdfPrimitives.formatJpy(totalEquity, numFmt),
                pureGain
            )
        )
    }

    private fun drawLedgerRows(canvas: Canvas, rows: List<Triple<String, String, Double?>>, startY: Float): Float {
        var y = startY
        rows.forEachIndexed { idx, (label, amountStr, signedVal) ->
            val isSummary = idx == rows.lastIndex
            if (isSummary) PdfPrimitives.drawBooktabsRule(canvas, y, heavy = false)
            if (idx % 2 == 1 && !isSummary) {
                canvas.drawRect(
                    PdfSpec.MARGIN_X,
                    y,
                    PdfSpec.MARGIN_X + PdfSpec.CONTENT_W,
                    y + PdfSpec.ROW_H,
                    PdfTypography.fill(PdfSpec.SURFACE_ALT)
                )
            }
            val ty = y + PdfSpec.TEXT_ROW_DY
            canvas.drawText(
                label,
                PdfSpec.MARGIN_X + PdfSpec.PAD_SM,
                ty,
                PdfTypography.sans(PdfSpec.INK_PRIMARY, PdfSpec.FONT_BODY, bold = isSummary)
            )
            val valCol = when {
                signedVal == null -> PdfSpec.INK_PRIMARY
                abs(signedVal) < PdfSpec.YEN_HALF_EPS -> PdfSpec.INK_MUTED
                signedVal > 0.0 -> PdfSpec.POSITIVE_GREEN
                else -> PdfSpec.NEGATIVE_CRIMSON
            }
            PdfPrimitives.drawRightText(
                canvas,
                amountStr,
                PdfSpec.MARGIN_X + PdfSpec.CONTENT_W - PdfSpec.PAD_SM,
                ty,
                PdfTypography.mono(valCol, PdfSpec.FONT_BODY, bold = true)
            )
            y += PdfSpec.ROW_H
        }
        return y
    }

    private fun drawAnalystCommentCallout(cursor: PdfPageCursor, state: SaveSlotState) {
        val lastComm = state.history.lastOrNull { !it.analystExcerpt.isNullOrBlank() } ?: return
        val canvas = cursor.canvas
        val y = PdfPrimitives.drawSectionHeading(
            canvas,
            cursor.y,
            "03",
            "直近四半期アナリスト総括 (${lastComm.analystQuarterKey})"
        )
        val bodyPaint = PdfTypography.sans(PdfSpec.INK_BODY, PdfSpec.FONT_BODY)
        val lines = PdfPrimitives.wrapText(
            lastComm.analystExcerpt.orEmpty(),
            bodyPaint,
            PdfSpec.CONTENT_W - PdfSpec.CALLOUT_PAD_X
        )
        val boxH = (lines.size * PdfSpec.CALLOUT_LINE_H + CoverConst.CALLOUT_LINE_PAD)
            .coerceAtMost(PdfSpec.SAFE_BOTTOM_Y - y - PdfSpec.PAD_SM)
        if (boxH < PdfSpec.CALLOUT_MIN_H) return
        canvas.drawRoundRect(
            PdfSpec.MARGIN_X,
            y,
            PdfSpec.MARGIN_X + PdfSpec.CONTENT_W,
            y + boxH,
            PdfSpec.CARD_RADIUS,
            PdfSpec.CARD_RADIUS,
            PdfTypography.fill(PdfSpec.SURFACE_LIGHT)
        )
        canvas.drawRect(
            PdfSpec.MARGIN_X,
            y,
            PdfSpec.MARGIN_X + PdfSpec.CALLOUT_BAR_W,
            y + boxH,
            PdfTypography.fill(PdfSpec.NAVY_BG)
        )
        var ly = y + CoverConst.CALLOUT_TEXT_DY
        lines.forEach { ln ->
            if (ly < y + boxH - PdfSpec.PAD_XS) {
                canvas.drawText(ln, PdfSpec.MARGIN_X + PdfSpec.PAD_MD, ly, bodyPaint)
                ly += PdfSpec.CALLOUT_LINE_H
            }
        }
        cursor.y = y + boxH + PdfSpec.SECTION_GAP
    }

    private fun computeMaxDrawdownPct(history: List<TurnSnapshot>): Double {
        if (history.size < 2) return 0.0
        var peak = history.first().endingEquityJpy
        var maxDd = 0.0
        history.drop(1).forEach { snap ->
            if (peak > 0.0) {
                val dd = ((peak - snap.endingEquityJpy) / peak) * PdfSpec.HUNDRED_PCT
                if (dd > maxDd) maxDd = dd
            }
            if (snap.endingEquityJpy > peak) peak = snap.endingEquityJpy
        }
        return maxDd
    }

    private fun formatSignedPct(pct: Double): String {
        val sign = if (pct > 0.0) "+" else ""
        return "$sign${String.format(Locale.US, "%.1f", pct)}%"
    }
}

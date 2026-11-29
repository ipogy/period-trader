package com.periodtrader.app.ui.screens

import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.PositionLot
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.displayShortLabel
import com.periodtrader.app.ui.state.formatJpy
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

internal object HeatmapConst {
    const val PERCENT = 100.0
    const val HALF = 0.5
    const val MIN_SPLIT = 0.08f
    const val MAX_SPLIT = 0.92f
    const val NEUTRAL_PCT = 0.05
    const val MAX_RETURN_PCT = 25.0
    const val MIN_COLOR_STRENGTH = 0.22f
    const val TILE_STRONG_ALPHA = 0.78f
    const val CASH_BORDER_ALPHA = 0.6f
    const val ACCENT_LIGHT_BLEND = 0.35f
    const val MIN_WEIGHT_FLOOR_RATIO = 0.02
    const val MIN_WEIGHT_FLOOR_ABS = 1.0
    const val CASH_ID = "__JPY_CASH__"
}

data class HeatmapEntry(
    val id: String,
    val shortLabel: String,
    val fullNameJa: String,
    val subDetail: String,
    val marketValueJpy: Double,
    val marginCostJpy: Double,
    val pnlJpy: Double,
    val returnPct: Double,
    val weightPct: Double,
    val isCash: Boolean,
    val isLeveraged: Boolean
)

data class HeatmapRect(val leftRatio: Float, val topRatio: Float, val widthRatio: Float, val heightRatio: Float)

data class HeatmapTile(val entry: HeatmapEntry, val rect: HeatmapRect, val weightShare: Float)

internal fun buildHeatmapEntries(
    slot: SaveSlotState,
    totalEquityJpy: Double,
    curDate: LocalDate,
    marketRepo: MarketDataRepository,
    includeCash: Boolean
): List<HeatmapEntry> {
    val entries = mutableListOf<HeatmapEntry>()
    val denom = if (includeCash) {
        totalEquityJpy
    } else {
        slot.positions.values.sumOf { lot ->
            TradingSimulationEngine.computePositionMarketValueJpy(lot, curDate, marketRepo).coerceAtLeast(0.0)
        }
    }
    slot.positions.values.forEach { lot ->
        val spec = marketRepo.getSpec(lot.instrumentId)
        val shortLabel = spec?.displayShortLabel() ?: lot.ticker
        val mv = TradingSimulationEngine.computePositionMarketValueJpy(lot, curDate, marketRepo)
        val pnl = mv - lot.marginPostedJpy
        val retPct = if (lot.marginPostedJpy > 0.0) (pnl / lot.marginPostedJpy) * HeatmapConst.PERCENT else 0.0
        val weightPct = if (denom > 0.0) (mv.coerceAtLeast(0.0) / denom) * HeatmapConst.PERCENT else 0.0
        entries += HeatmapEntry(
            id = lot.instrumentId,
            shortLabel = shortLabel,
            fullNameJa = lot.instrumentNameJa,
            subDetail = formatLotSubDetail(lot, spec?.unitLabel.orEmpty()),
            marketValueJpy = mv,
            marginCostJpy = lot.marginPostedJpy,
            pnlJpy = pnl,
            returnPct = retPct,
            weightPct = weightPct,
            isCash = false,
            isLeveraged = lot.isLeveraged
        )
    }
    if ((includeCash || slot.positions.isEmpty()) && slot.cashJpy > 0.0) {
        val cashWeight = if (denom > 0.0) (slot.cashJpy / denom) * HeatmapConst.PERCENT else 0.0
        entries += HeatmapEntry(
            id = HeatmapConst.CASH_ID,
            shortLabel = "現金 JPY",
            fullNameJa = "日本円 現金残高（余力）",
            subDetail = "次ターン同時発注に使用可能",
            marketValueJpy = slot.cashJpy,
            marginCostJpy = slot.cashJpy,
            pnlJpy = 0.0,
            returnPct = 0.0,
            weightPct = cashWeight,
            isCash = true,
            isLeveraged = false
        )
    }
    return entries.sortedByDescending { it.marketValueJpy }
}

private fun formatLotSubDetail(lot: PositionLot, unitLabel: String): String {
    val sideTag = if (lot.isShort) "売" else "買"
    val qtyText = if (lot.quantity == lot.quantity.toLong().toDouble()) {
        String.format(Locale.US, "%,d", lot.quantity.toLong())
    } else {
        String.format(Locale.US, "%.2f", lot.quantity)
    }
    val levText = String.format(Locale.US, "%.1fx", lot.leverageUsed)
    return "$sideTag $qtyText$unitLabel ・実効レバ $levText\n投下資金 ${formatJpy(lot.marginPostedJpy)}"
}

/** Computes a balanced binary treemap whose areas reflect positive JPY market values cleanly. */
internal fun computeHeatmapTiles(
    entries: List<HeatmapEntry>,
    canvasWidth: Float,
    canvasHeight: Float
): List<HeatmapTile> {
    if (entries.isEmpty()) return emptyList()
    val maxPositive = entries.maxOf { it.marketValueJpy }.coerceAtLeast(HeatmapConst.MIN_WEIGHT_FLOOR_ABS)
    val floorWeight = maxPositive * HeatmapConst.MIN_WEIGHT_FLOOR_RATIO
    val weighted = entries
        .map { it to it.marketValueJpy.coerceAtLeast(floorWeight) }
        .sortedByDescending { it.second }
    val totalWeight = weighted.sumOf { it.second }.coerceAtLeast(HeatmapConst.MIN_WEIGHT_FLOOR_ABS)
    val result = mutableListOf<HeatmapTile>()
    splitTreemapRecursive(
        items = weighted,
        totalCanvasWeight = totalWeight,
        rect = HeatmapRect(0f, 0f, 1f, 1f),
        canvasWidth = canvasWidth.coerceAtLeast(1f),
        canvasHeight = canvasHeight.coerceAtLeast(1f),
        out = result
    )
    return result
}

private fun splitTreemapRecursive(
    items: List<Pair<HeatmapEntry, Double>>,
    totalCanvasWeight: Double,
    rect: HeatmapRect,
    canvasWidth: Float,
    canvasHeight: Float,
    out: MutableList<HeatmapTile>
) {
    if (items.size == 1) {
        val (entry, w) = items.first()
        out += HeatmapTile(entry, rect, (w / totalCanvasWeight).toFloat())
        return
    }
    val total = items.sumOf { it.second }.coerceAtLeast(HeatmapConst.MIN_WEIGHT_FLOOR_ABS)
    val splitIndex = findBalancedSplitIndex(items, total)
    val leftGroup = items.subList(0, splitIndex)
    val rightGroup = items.subList(splitIndex, items.size)
    val leftFraction = (leftGroup.sumOf { it.second } / total)
        .toFloat()
        .coerceIn(HeatmapConst.MIN_SPLIT, HeatmapConst.MAX_SPLIT)
    val splitHorizontally = rect.widthRatio * canvasWidth >= rect.heightRatio * canvasHeight
    val leftRect = if (splitHorizontally) {
        HeatmapRect(rect.leftRatio, rect.topRatio, rect.widthRatio * leftFraction, rect.heightRatio)
    } else {
        HeatmapRect(rect.leftRatio, rect.topRatio, rect.widthRatio, rect.heightRatio * leftFraction)
    }
    val rightRect = if (splitHorizontally) {
        HeatmapRect(
            rect.leftRatio + rect.widthRatio * leftFraction,
            rect.topRatio,
            rect.widthRatio * (1f - leftFraction),
            rect.heightRatio
        )
    } else {
        HeatmapRect(
            rect.leftRatio,
            rect.topRatio + rect.heightRatio * leftFraction,
            rect.widthRatio,
            rect.heightRatio * (1f - leftFraction)
        )
    }
    splitTreemapRecursive(leftGroup, totalCanvasWeight, leftRect, canvasWidth, canvasHeight, out)
    splitTreemapRecursive(rightGroup, totalCanvasWeight, rightRect, canvasWidth, canvasHeight, out)
}

private fun findBalancedSplitIndex(items: List<Pair<HeatmapEntry, Double>>, totalWeight: Double): Int {
    val half = totalWeight * HeatmapConst.HALF
    var running = 0.0
    var splitIndex = 1
    for (idx in 0 until items.lastIndex) {
        val nextRunning = running + items[idx].second
        if (nextRunning >= half) {
            val pickNext = abs(nextRunning - half) <= abs(running - half)
            splitIndex = if (pickNext) idx + 1 else idx.coerceAtLeast(1)
            break
        }
        running = nextRunning
        splitIndex = idx + 1
    }
    return splitIndex
}

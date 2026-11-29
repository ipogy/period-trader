package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.PositionLot
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TradeExecutionRecord
import com.periodtrader.app.domain.model.displayShortLabel
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.LeverageSurfaceCard
import com.periodtrader.app.ui.state.formatJpy
import com.periodtrader.app.ui.state.formatSignedPct
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.GoldBg
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.LocalMarketColors
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.RoseBg
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VioletBorder
import com.periodtrader.app.ui.theme.VioletSoft
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

private object PortfolioTabsConst {
    const val PERCENT = 100.0
    const val FX_SMALL_CUTOFF = 20.0
}

/** Tab 1 of Screen 09: Holdings breakdown by ticker + JPY cash reconciliation. */
@Composable
fun HoldingsListColumn(
    slot: SaveSlotState,
    totalEquityJpy: Double,
    curDate: LocalDate,
    marketRepo: MarketDataRepository
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceDark,
            border = BorderStroke(1.2.dp, BorderBright),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("現物・FX純資産・現金 合計", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    formatJpy(totalEquityJpy),
                    color = GoldSoft,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = MonoFontFamily
                )
            }
        }
        HoldingsViewSwitchContainer(
            slot = slot,
            totalEquityJpy = totalEquityJpy,
            curDate = curDate,
            marketRepo = marketRepo
        ) {
            if (slot.positions.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceDeep,
                    border = BorderStroke(1.dp, BorderMuted),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("現在保有中のポジションはありません。", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
                }
            } else {
                slot.positions.values.forEach { lot -> HoldingRowCard(lot, totalEquityJpy, curDate, marketRepo) }
            }
            CashBalanceCard(slot.cashJpy, totalEquityJpy)
        }
    }
}

@Composable
private fun CashBalanceCard(cashJpy: Double, totalEquityJpy: Double) {
    val weightPct = if (totalEquityJpy > 0.0) (cashJpy / totalEquityJpy) * PortfolioTabsConst.PERCENT else 0.0
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceDeep,
        border = BorderStroke(1.2.dp, CyanAccent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("日本円 現金残高（余力）", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("次回発注可能額・配当/利払受入後", color = TextMuted, fontSize = 12.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatJpy(cashJpy),
                    color = CyanAccent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = MonoFontFamily
                )
                Text(
                    "組入比 ${String.format(Locale.US, "%.1f", weightPct)}%",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontFamily = MonoFontFamily
                )
            }
        }
    }
}

@Composable
private fun HoldingRowCard(
    lot: PositionLot,
    totalEquityJpy: Double,
    curDate: LocalDate,
    marketRepo: MarketDataRepository
) {
    val rowContent = @Composable { HoldingRowInner(lot, totalEquityJpy, curDate, marketRepo) }
    if (lot.isLeveraged || lot.isShort) {
        LeverageSurfaceCard { rowContent() }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceDark,
            border = BorderStroke(1.2.dp, BorderMuted),
            modifier = Modifier.fillMaxWidth()
        ) { rowContent() }
    }
}

@Composable
private fun HoldingRowInner(
    lot: PositionLot,
    totalEquityJpy: Double,
    curDate: LocalDate,
    marketRepo: MarketDataRepository
) {
    val palette = LocalMarketColors.current
    val spec = marketRepo.getSpec(lot.instrumentId)
    val mv = TradingSimulationEngine.computePositionMarketValueJpy(lot, curDate, marketRepo)
    val pnlJpy = mv - lot.marginPostedJpy
    val retPct = (pnlJpy / lot.marginPostedJpy.coerceAtLeast(1.0)) * PortfolioTabsConst.PERCENT
    val weightStr = String.format(
        Locale.US,
        "%.1f",
        if (totalEquityJpy >
            0.0
        ) {
            (mv / totalEquityJpy) * PortfolioTabsConst.PERCENT
        } else {
            0.0
        }
    )
    val isSmallFx = lot.assetClass == AssetClass.FX && lot.avgEntryPriceNative < PortfolioTabsConst.FX_SMALL_CUTOFF
    val entryFmt = String.format(Locale.US, if (isSmallFx) "%.4f" else "%.2f", lot.avgEntryPriceNative)
    val isLevOrShort = lot.isLeveraged || lot.isShort
    val sideTag = if (lot.isShort) {
        "売建"
    } else if (lot.assetClass == AssetClass.FX) {
        "買建"
    } else {
        "保有"
    }
    val qtyStr =
        NumberFormat.getNumberInstance(Locale.JAPAN).format(lot.quantity.toLong()) + (spec?.unitLabel.orEmpty())
    val sub = if (isLevOrShort) {
        "レバ ${String.format(
            Locale.US,
            "%.1f",
            lot.leverageUsed
        )}x ｜ 建値 $entryFmt ｜ 証拠金 ${formatJpy(lot.marginPostedJpy)} ｜ 組入比 $weightStr%"
    } else {
        "平均取得 $entryFmt ｜ 組入比 $weightStr%"
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                "${spec?.displayShortLabel() ?: lot.ticker} ($sideTag $qtyStr)",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(sub, color = if (isLevOrShort) VioletSoft else TextMuted, fontSize = 11.sp)
        }
        HoldingMetricsRight(mv, pnlJpy, retPct, if (pnlJpy >= 0.0) palette.upColor else palette.downColor)
    }
}

@Composable
private fun HoldingMetricsRight(mv: Double, pnlJpy: Double, retPct: Double, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            formatJpy(mv),
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = MonoFontFamily
        )
        Text(
            "${formatJpy(pnlJpy, true)} (${formatSignedPct(retPct)})",
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = MonoFontFamily,
            maxLines = 1
        )
    }
}

/** Tab 2 of Screen 09: Executed trade log across turns. */
@Composable
fun TradesHistoryColumn(slot: SaveSlotState, marketRepo: MarketDataRepository? = null) {
    if (slot.trades.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceDeep,
            border = BorderStroke(1.dp, BorderMuted),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("まだ約定した売買履歴はありません。", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slot.trades.reversed().forEach { TradeHistoryRowCard(it, marketRepo) }
    }
}

@Composable
private fun TradeHistoryRowCard(t: TradeExecutionRecord, marketRepo: MarketDataRepository?) {
    if (t.leverage > 1.0 && t.action != OrderAction.STOP_OUT) {
        LeverageSurfaceCard { TradeHistoryRowInner(t, marketRepo) }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceDark,
            border = BorderStroke(1.dp, if (t.action == OrderAction.STOP_OUT) RoseDown else BorderMuted),
            modifier = Modifier.fillMaxWidth()
        ) {
            TradeHistoryRowInner(t, marketRepo)
        }
    }
}

@Composable
private fun TradeHistoryRowInner(t: TradeExecutionRecord, marketRepo: MarketDataRepository?) {
    val isLev = t.leverage > 1.0
    val isStop = t.action == OrderAction.STOP_OUT
    val style = resolveTradeRowPresentation(t)
    val qtyFormatted = NumberFormat.getNumberInstance(Locale.JAPAN).format(t.quantity.toLong())
    val shortLabel = marketRepo?.getSpec(t.instrumentId)?.displayShortLabel() ?: t.ticker
    val pnlLine = if (t.realizedPnlJpy != 0.0) " ｜ 確定損益 ${formatJpy(t.realizedPnlJpy, true)}" else ""

    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TradeHistoryMetaHeaderRow(t, shortLabel, style.badgeText, isLev, style.grossColor)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                t.instrumentNameJa,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Text(
                formatJpy(style.primaryAmount),
                color = style.grossColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MonoFontFamily
            )
        }
        Text(
            "数量 $qtyFormatted${t.unitLabel}$pnlLine",
            color = if (isStop) RoseDown else TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = MonoFontFamily
        )
        Text(
            "${style.amountNote} ｜ 手数料 ${formatJpy(t.feeJpy)} ｜ 課税 ${formatJpy(t.taxJpy)}",
            color = TextMuted,
            fontSize = 11.sp
        )
    }
}

private data class TradeRowStyle(
    val badgeText: String,
    val grossColor: androidx.compose.ui.graphics.Color,
    val primaryAmount: Double,
    val amountNote: String
)

private fun resolveTradeRowPresentation(t: TradeExecutionRecord): TradeRowStyle {
    val isLev = t.leverage > 1.0
    val isStop = t.action == OrderAction.STOP_OUT
    val badgeText = if (isLev) {
        "${t.action.labelJa} ${String.format(
            Locale.US,
            "%.1f",
            t.leverage
        )}x"
    } else {
        t.action.labelJa
    }
    val grossColor = when {
        isStop -> RoseDown
        isLev || t.action == OrderAction.BOND_REDEMPTION -> GoldSoft
        else -> CyanAccent
    }
    val primaryAmount = if (isLev && !isStop) t.grossJpy / t.leverage else t.grossJpy
    val amountNote = if (isLev && !isStop) {
        "約定 ${formatJpy(t.grossJpy)} ｜ 証拠金 ${formatJpy(primaryAmount)}"
    } else {
        "約定 ${formatJpy(t.grossJpy)}"
    }
    return TradeRowStyle(badgeText, grossColor, primaryAmount, amountNote)
}

@Composable
private fun TradeHistoryMetaHeaderRow(
    t: TradeExecutionRecord,
    shortLabel: String,
    badgeText: String,
    isLev: Boolean,
    grossColor: androidx.compose.ui.graphics.Color
) {
    val bg = when {
        t.action == OrderAction.STOP_OUT -> RoseBg
        isLev || t.action == OrderAction.BOND_REDEMPTION -> GoldBg
        else -> SurfaceDeep
    }
    val borderCol = when {
        t.action == OrderAction.STOP_OUT -> RoseDown
        isLev -> VioletBorder
        else -> BorderMuted
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "${t.dateIso.replace('-', '/')} ｜ $shortLabel",
            color = TextSecondary,
            fontSize = 12.sp,
            fontFamily = MonoFontFamily
        )
        GamePillBadge(text = badgeText, bgColor = bg, fgColor = grossColor, borderColor = borderCol)
    }
}

package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.domain.engine.RankGrade
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.pdf.PdfExportResult
import com.periodtrader.app.ui.components.BenchmarkLegendRow
import com.periodtrader.app.ui.components.EquityBenchmarkChart
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.GameTopAppBar
import com.periodtrader.app.ui.components.PrimaryTealButton
import com.periodtrader.app.ui.components.SelectablePillButton
import com.periodtrader.app.ui.components.StickyFooterContainer
import com.periodtrader.app.ui.state.formatJpy
import com.periodtrader.app.ui.state.formatSignedPct
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.EmeraldUp
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.LocalMarketColors
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.OnGoldDark
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.TealBg
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VioletBorder
import com.periodtrader.app.ui.theme.VioletSoft
import com.periodtrader.app.ui.theme.VoidBg
import java.time.LocalDate

private object StatsScreenConst {
    const val PERCENT = 100.0
    const val MIN_SEGMENT_WEIGHT = 0.01f
    val CASH_SLATE = Color(0xFF64748B)
}

/** Screen 09: In-Game Portfolio Stats, Allocation Balance & Mid-Game PDF Save. */
@Composable
fun PortfolioStatsScreen(
    slot: SaveSlotState,
    marketRepo: MarketDataRepository,
    rank: RankGrade,
    totalEquityJpy: Double,
    pdfResult: PdfExportResult?,
    onBack: () -> Unit,
    onOpenPause: () -> Unit,
    onDownloadPdf: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val curDate = LocalDate.parse(slot.currentDateIso)

    Scaffold(
        containerColor = VoidBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { PortfolioStatsTopSection(slot, rank, selectedTab, { selectedTab = it }, onBack, onOpenPause) },
        bottomBar = { PortfolioPdfFooter(pdfResult, onDownloadPdf) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> StatsOverviewTabContent(slot, totalEquityJpy, curDate, marketRepo)
                1 -> HoldingsListColumn(slot, totalEquityJpy, curDate, marketRepo)
                else -> TradesHistoryColumn(slot, marketRepo)
            }
        }
    }
}

@Composable
private fun PortfolioStatsTopSection(
    slot: SaveSlotState,
    rank: RankGrade,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onBack: () -> Unit,
    onOpenPause: () -> Unit
) {
    val isCompact = LocalConfiguration.current.screenWidthDp <= 360
    Column(modifier = Modifier.background(VoidBg)) {
        GameTopAppBar(
            title = if (isCompact) "戦績・保有" else "戦績・保有詳細",
            subtitle = "TURN ${slot.currentTurn}・${slot.currentDateIso.replace('-', '/')}",
            onBack = onBack,
            onPause = onOpenPause,
            rightBadge = { GamePillBadge("RANK ${rank.label}", AmberGold, OnGoldDark, icon = Icons.Filled.Star) }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 8.dp)
        ) {
            SelectablePillButton("総評・内訳", selectedTab == 0, {
                onSelectTab(0)
            }, Modifier.weight(0.86f), TealBg, EmeraldUp, EmeraldUp)
            SelectablePillButton("保有銘柄別 (${slot.positions.size})", selectedTab == 1, {
                onSelectTab(1)
            }, Modifier.weight(1.18f), TealBg, EmeraldUp, EmeraldUp)
            SelectablePillButton("売買履歴 (${slot.trades.size})", selectedTab == 2, {
                onSelectTab(2)
            }, Modifier.weight(0.96f), TealBg, EmeraldUp, EmeraldUp)
        }
    }
}

@Composable
private fun PortfolioPdfFooter(pdfResult: PdfExportResult?, onDownloadPdf: () -> Unit) {
    StickyFooterContainer {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            pdfResult?.let { res ->
                Text("保存完了: ${res.displayPath}", color = EmeraldUp, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            PrimaryTealButton("中間戦績レポート (PDF) を保存", Icons.Filled.Download, onClick = onDownloadPdf)
        }
    }
}

@Composable
private fun StatsOverviewTabContent(
    slot: SaveSlotState,
    totalEquityJpy: Double,
    curDate: LocalDate,
    marketRepo: MarketDataRepository
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BenchmarkSummaryCard(slot, totalEquityJpy)
        SeparatedCostTaxCard(slot, totalEquityJpy)
        PortfolioAllocationCard(slot, totalEquityJpy, curDate, marketRepo)
    }
}

@Composable
private fun BenchmarkSummaryCard(slot: SaveSlotState, totalEquityJpy: Double) {
    val palette = LocalMarketColors.current
    val principal = slot.cumulativePrincipalJpy
    val dcaDiff = totalEquityJpy - (slot.history.lastOrNull()?.dcaBenchmarkEquityJpy ?: totalEquityJpy)
    val cumPnl = totalEquityJpy - principal
    val cumPct = if (principal > 0.0) (cumPnl / principal) * StatsScreenConst.PERCENT else 0.0
    val pnlCol = if (cumPnl >= 0.0) palette.upColor else palette.downColor
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = BorderStroke(1.5.dp, AmberGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BenchmarkSummaryHeader(totalEquityJpy, principal, cumPnl, cumPct, pnlCol)
            Text(
                "対定額積立ベンチマーク ${formatJpy(dcaDiff, true)}",
                color = GoldSoft,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            BenchmarkLegendRow()
            EquityBenchmarkChart(history = slot.history)
        }
    }
}

@Composable
private fun BenchmarkSummaryHeader(
    totalEquityJpy: Double,
    principal: Double,
    cumPnl: Double,
    cumPct: Double,
    pnlCol: Color
) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.Bottom) {
        Column(modifier = Modifier.weight(1f)) {
            Text("総評価額", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(
                formatJpy(totalEquityJpy),
                color = TextPrimary,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = MonoFontFamily,
                maxLines = 1,
                softWrap = false
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "累計元本 ${formatJpy(principal)}",
                color = TextSecondary,
                fontSize = 11.5.sp,
                fontFamily = MonoFontFamily,
                maxLines = 1,
                softWrap = false
            )
            Text(
                "${formatJpy(cumPnl, true)} (${formatSignedPct(cumPct)})",
                color = pnlCol,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MonoFontFamily,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun SeparatedCostTaxCard(slot: SaveSlotState, totalEquityJpy: Double) {
    val palette = LocalMarketColors.current
    val capitalPlusUnreal =
        (totalEquityJpy - slot.cumulativePrincipalJpy) - slot.totalIncomeJpy - slot.totalSwapJpy + slot.totalFeeJpy +
            slot.totalTaxJpy
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(1.2.dp, BorderMuted),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("累積コスト・インカム・税(20.315%) 完全内訳", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            LedgerRow(
                "キャピタルゲイン（確定+評価）",
                formatJpy(capitalPlusUnreal, true),
                if (capitalPlusUnreal >=
                    0
                ) {
                    palette.upColor
                } else {
                    palette.downColor
                }
            )
            LedgerRow("配当・投信分配金・既発国債利払", formatJpy(slot.totalIncomeJpy, true), palette.upColor)
            LedgerRow(
                "FXスワップ金利",
                formatJpy(slot.totalSwapJpy, true),
                if (slot.totalSwapJpy >=
                    0
                ) {
                    palette.upColor
                } else {
                    palette.downColor
                }
            )
            LedgerRow("売買手数料・為替スプレッド", "-${formatJpy(slot.totalFeeJpy)}", RoseDown)
            LedgerRow("譲渡益・配当課税 (20.315%)", "-${formatJpy(slot.totalTaxJpy)}", RoseDown)
        }
    }
}

@Composable
private fun PortfolioAllocationCard(
    slot: SaveSlotState,
    totalEquityJpy: Double,
    curDate: LocalDate,
    marketRepo: MarketDataRepository
) {
    val etfTotal = slot.positions.values.filter {
        it.assetClass == AssetClass.ETF
    }.sumOf { TradingSimulationEngine.computePositionMarketValueJpy(it, curDate, marketRepo) }
    val fundTotal = slot.positions.values.filter {
        it.assetClass == AssetClass.MUTUAL_FUND
    }.sumOf { TradingSimulationEngine.computePositionMarketValueJpy(it, curDate, marketRepo) }
    val bondFxTotal = slot.positions.values.filter {
        it.assetClass == AssetClass.BOND || it.assetClass == AssetClass.FX
    }.sumOf { TradingSimulationEngine.computePositionMarketValueJpy(it, curDate, marketRepo) }
    val segments = listOf(
        etfTotal to EmeraldUp,
        fundTotal to AmberGold,
        bondFxTotal to VioletBorder,
        slot.cashJpy to StatsScreenConst.CASH_SLATE
    )
    val safeSum = segments.sumOf { it.first.coerceAtLeast(0.0) }.coerceAtLeast(1.0)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(1.2.dp, BorderBright),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("総評価額の内訳バランス（合計一致）", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    formatJpy(totalEquityJpy),
                    color = GoldSoft,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = MonoFontFamily
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(999.dp)),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                segments.forEach { (value, color) ->
                    if (value > 0.0) {
                        Box(
                            modifier = Modifier.weight(
                                (value / safeSum).toFloat().coerceAtLeast(StatsScreenConst.MIN_SEGMENT_WEIGHT)
                            ).fillMaxHeight().background(color)
                        )
                    }
                }
            }
            LedgerRow("株式ETF ＋ 投資信託", formatJpy(etfTotal + fundTotal), TextPrimary)
            LedgerRow("既発国債 ＋ FX純資産（証拠金±損益）", formatJpy(bondFxTotal), VioletSoft)
            LedgerRow("日本円 現金残高（余力）", formatJpy(slot.cashJpy), CyanAccent)
        }
    }
}

@Composable
private fun LedgerRow(label: String, value: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextSecondary, fontSize = 12.sp)
        Text(value, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = MonoFontFamily)
    }
}

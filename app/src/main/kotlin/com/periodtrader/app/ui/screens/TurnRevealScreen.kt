package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.data.isSpecTradableOn
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TurnSnapshot
import com.periodtrader.app.domain.model.displayShortLabel
import com.periodtrader.app.ui.components.BattlefieldCandlestickChart
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.GameTopAppBar
import com.periodtrader.app.ui.components.PrimaryTealButton
import com.periodtrader.app.ui.components.SelectablePillButton
import com.periodtrader.app.ui.components.StickyFooterContainer
import com.periodtrader.app.ui.components.buildChartOverlayMeta
import com.periodtrader.app.ui.state.ChartEventFilter
import com.periodtrader.app.ui.state.formatJpy
import com.periodtrader.app.ui.state.formatSignedPct
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.GoldBg
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.LocalMarketColors
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.OnGoldDark
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VoidBg
import java.time.LocalDate

private object RevealConst {
    const val RECENT_TRADES_LIMIT = 6
    const val REVEAL_LOOKBACK_BARS = 45
    const val PERCENT_FACTOR = 100.0
}

/** Screen 08: Irreversible Turn Reveal chart, macro events, pure return & analyst report. */
@Composable
fun TurnRevealScreen(
    slot: SaveSlotState,
    selectedRevealId: String,
    marketRepo: MarketDataRepository,
    onSelectRevealInstrument: (String) -> Unit,
    onOpenPause: () -> Unit,
    onProceedCommand: () -> Unit
) {
    val latestTurn = slot.history.lastOrNull()
    val prevDateStr = latestTurn?.prevDateIso?.replace('-', '/') ?: slot.config.startDateIso.replace('-', '/')
    val endDateStr = latestTurn?.dateIso?.replace('-', '/') ?: slot.currentDateIso.replace('-', '/')
    val switchIds = remember(slot.currentDateIso, slot.positions.keys, slot.trades.size) {
        buildSwitchableSpecs(slot, marketRepo)
    }
    val activeSpec = switchIds.firstOrNull { it.id == selectedRevealId } ?: switchIds.firstOrNull()

    Scaffold(
        containerColor = VoidBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            RevealTopSection(
                prevDateStr = prevDateStr,
                endDateStr = endDateStr,
                turnNum = latestTurn?.turn ?: slot.currentTurn,
                winStreak = slot.winStreak,
                switchSpecs = switchIds,
                activeSpecId = activeSpec?.id,
                onSelectInstrument = onSelectRevealInstrument,
                onOpenPause = onOpenPause
            )
        },
        bottomBar = {
            StickyFooterContainer {
                PrimaryTealButton(
                    text = "$endDateStr の司令室へ進む",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    onClick = onProceedCommand
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeSpec != null) RevealChartCard(slot, activeSpec, marketRepo)
            if (latestTurn != null) {
                RevealPureReturnCard(latestTurn)
                latestTurn.analystExcerpt?.let { RevealAnalystCard(latestTurn.analystQuarterKey, it) }
            }
        }
    }
}

@Composable
private fun RevealTopSection(
    prevDateStr: String,
    endDateStr: String,
    turnNum: Int,
    winStreak: Int,
    switchSpecs: List<InstrumentSpec>,
    activeSpecId: String?,
    onSelectInstrument: (String) -> Unit,
    onOpenPause: () -> Unit
) {
    val palette = LocalMarketColors.current
    Column(modifier = Modifier.background(VoidBg)) {
        GameTopAppBar(
            title = "$prevDateStr → $endDateStr",
            subtitle = "TURN $turnNum 期間決済・新規開示チャート",
            titleColor = GoldSoft,
            onPause = onOpenPause,
            rightBadge = {
                if (winStreak >= 1) GamePillBadge("${winStreak}期連続+", AmberGold, OnGoldDark, icon = Icons.Filled.Bolt)
            }
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(switchSpecs, key = { it.id }) { spec ->
                SelectablePillButton(
                    text = spec.displayShortLabel(),
                    selected = activeSpecId == spec.id,
                    onClick = { onSelectInstrument(spec.id) },
                    selectedBg = palette.upBg,
                    selectedFg = palette.upColor,
                    selectedBorder = palette.upColor
                )
            }
        }
    }
}

@Composable
private fun RevealChartCard(slot: SaveSlotState, spec: InstrumentSpec, marketRepo: MarketDataRepository) {
    val palette = LocalMarketColors.current
    val bars = remember(spec.id, slot.currentDateIso) {
        marketRepo.getDailyBarsForChart(
            spec.id,
            LocalDate.parse(slot.currentDateIso),
            RevealConst.REVEAL_LOOKBACK_BARS
        )
    }
    val overlay = remember(spec.id, bars) { buildChartOverlayMeta(spec, bars, marketRepo) }
    val periodBase = if (bars.size >= 2) bars.first().close else bars.lastOrNull()?.close ?: 1.0
    val periodEnd = bars.lastOrNull()?.close ?: periodBase
    val periodPct = if (periodBase > 0.0) ((periodEnd - periodBase) / periodBase) * RevealConst.PERCENT_FACTOR else 0.0

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = BorderStroke(1.5.dp, palette.upColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RevealChartHeaderRow(spec, periodPct)
            BattlefieldCandlestickChart(
                bars,
                overlay.events,
                overlay.macros,
                slot.trades.filter { it.instrumentId == spec.id },
                ChartEventFilter.ALL,
                false,
                overlay.isSmallFx,
                overlay.ccySymbol
            )
        }
    }
}

@Composable
private fun RevealChartHeaderRow(spec: InstrumentSpec, periodPct: Double) {
    val palette = LocalMarketColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "${spec.displayShortLabel()} 新規開示チャート（期間値動き）",
            color = palette.upColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(
            formatSignedPct(periodPct),
            color = if (periodPct >= 0.0) palette.upColor else palette.downColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = MonoFontFamily,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RevealPureReturnCard(latestTurn: TurnSnapshot) {
    val palette = LocalMarketColors.current
    val baseEq = latestTurn.startingEquityJpy.coerceAtLeast(1.0)
    val pureRetPct = (latestTurn.pureReturnJpy / baseEq) * RevealConst.PERCENT_FACTOR
    val gainCol = if (latestTurn.pureReturnJpy >= 0.0) palette.upColor else palette.downColor
    val gainBg = if (latestTurn.pureReturnJpy >= 0.0) palette.upBg else palette.downBg

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, gainCol),
        modifier = Modifier.fillMaxWidth().clip(
            RoundedCornerShape(16.dp)
        ).background(Brush.linearGradient(listOf(gainBg, SurfaceDark)))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "今期の純運用損益（元本除く）",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                latestTurn.newlyUnlockedAchievements.firstOrNull()?.let { ach ->
                    GamePillBadge(ach, GoldBg, GoldSoft, AmberGold, Icons.Filled.Star)
                }
            }
            Text(
                "${formatJpy(latestTurn.pureReturnJpy, true)}  (${formatSignedPct(pureRetPct)})",
                color = gainCol,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = MonoFontFamily
            )
            RevealPureBreakdownBox(latestTurn)
        }
    }
}

@Composable
private fun RevealPureBreakdownBox(latestTurn: TurnSnapshot) {
    val costTax = latestTurn.taxDeltaJpy + latestTurn.feeDeltaJpy
    val incStr = formatJpy(latestTurn.incomeDeltaJpy, true)
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SurfaceDeep).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "キャピタル ${formatJpy(latestTurn.capitalGainDeltaJpy, true)} / 利払配当 $incStr",
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f).padding(end = 6.dp)
            )
            val taxTxt = "税等 -${formatJpy(costTax)}"
            Text(taxTxt, color = RoseDown, fontSize = 12.sp, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
        }
        if (latestTurn.swapDeltaJpy != 0.0) {
            val swapColor = if (latestTurn.swapDeltaJpy >= 0.0) CyanAccent else RoseDown
            val swapTxt = formatJpy(latestTurn.swapDeltaJpy, true)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("FXスワップ損益", color = TextSecondary, fontSize = 12.sp)
                Text(
                    swapTxt,
                    color = swapColor,
                    fontSize = 12.sp,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("余剰資金の追加投入（元本増）", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            val depTxt = formatJpy(latestTurn.depositJpy, true)
            Text(
                depTxt,
                color = CyanAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MonoFontFamily
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "前期末 ${formatJpy(latestTurn.startingEquityJpy)} → 期末総資産",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            val eqTxt = formatJpy(latestTurn.endingEquityJpy)
            Text(
                eqTxt,
                color = GoldSoft,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = MonoFontFamily
            )
        }
    }
}

@Composable
private fun RevealAnalystCard(quarterKey: String?, excerpt: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(1.2.dp, BorderBright),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    Icons.Filled.Description,
                    contentDescription = null,
                    tint = GoldSoft,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    "四半期末アナリスト解説（$quarterKey）",
                    color = GoldSoft,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text("「$excerpt」", color = TextSecondary, fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

private fun buildSwitchableSpecs(slot: SaveSlotState, marketRepo: MarketDataRepository): List<InstrumentSpec> {
    val curDate = LocalDate.parse(slot.currentDateIso)
    return (
        slot.positions.keys +
            slot.trades.takeLast(RevealConst.RECENT_TRADES_LIMIT).map { it.instrumentId } +
            listOf("SPY", "USDJPY", "FUND_ALLC")
        )
        .distinct()
        .mapNotNull { marketRepo.getSpec(it) }
        .filter {
            slot.positions.containsKey(it.id) ||
                isSpecTradableOn(it, curDate, marketRepo)
        }
}

package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.data.getLatestMacroUpTo
import com.periodtrader.app.domain.engine.OrderEstimatorEngine
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TradeExecutionRecord
import com.periodtrader.app.domain.model.UsMacroObservation
import com.periodtrader.app.domain.model.displayShortLabel
import com.periodtrader.app.ui.components.BattlefieldCandlestickChart
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.GameTopAppBar
import com.periodtrader.app.ui.components.SelectablePillButton
import com.periodtrader.app.ui.components.StickyFooterContainer
import com.periodtrader.app.ui.components.battlefieldTitleFor
import com.periodtrader.app.ui.components.buildChartOverlayMeta
import com.periodtrader.app.ui.components.buildQuoteSubline
import com.periodtrader.app.ui.components.formatMainQuotePrice
import com.periodtrader.app.ui.components.shortTabLabelFor
import com.periodtrader.app.ui.state.ChartEventFilter
import com.periodtrader.app.ui.state.GameUiState
import com.periodtrader.app.ui.state.formatJpy
import com.periodtrader.app.ui.state.formatSignedPct
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.LocalMarketColors
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceAlt
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TealBg
import com.periodtrader.app.ui.theme.TealButton
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VioletBorder
import com.periodtrader.app.ui.theme.VioletDeep
import com.periodtrader.app.ui.theme.VoidBg
import java.time.LocalDate
import java.util.Locale

private object MarketChartConst {
    const val CHART_LOOKBACK_BARS = 72
    const val SMA_WINDOW = 25
    const val MIN_SCROLL_HINT_ITEMS = 3
    const val PERCENT_FACTOR = 100.0
    const val NFP_TO_MAN_DIVISOR = 10.0
}

/** Screen 05: Battlefield Daily Candlestick Chart + Screen 06: Inline Material 3 Order Bottom Sheet. */
@Composable
fun MarketChartScreen(
    uiState: GameUiState,
    slot: SaveSlotState,
    marketRepo: MarketDataRepository,
    isSpecTradable: (InstrumentSpec, LocalDate) -> Boolean,
    isRealtimeLocked: Boolean,
    minLotFor: (InstrumentSpec) -> Double,
    onBack: () -> Unit,
    onOpenPause: () -> Unit,
    onSelectAssetClass: (AssetClass) -> Unit,
    onSelectInstrument: (String) -> Unit,
    onSelectFilter: (ChartEventFilter) -> Unit,
    onOpenOrder: (InstrumentSpec, OrderAction) -> Unit,
    onUpdateOrderQty: (Double) -> Unit,
    onRatioPreset: (Double) -> Unit,
    onUpdateLeverage: (Double) -> Unit,
    onDismissOrderSheet: () -> Unit,
    onConfirmOrderSheet: () -> Unit
) {
    val curDate = remember(slot.currentDateIso) { LocalDate.parse(slot.currentDateIso) }
    val specs = remember(uiState.allSpecs, uiState.selectedBattlefield, curDate, uiState.liveSyncVersion) {
        uiState.allSpecs.filter { it.assetClass == uiState.selectedBattlefield && isSpecTradable(it, curDate) }
    }
    val selectedSpec = specs.firstOrNull { it.id == uiState.selectedInstrumentId } ?: specs.firstOrNull()

    Scaffold(
        containerColor = VoidBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            BattlefieldTopBarSection(
                uiState,
                slot.currentDateIso,
                specs,
                selectedSpec,
                onBack,
                onOpenPause,
                onSelectAssetClass,
                onSelectInstrument
            )
        },
        bottomBar = {
            if (selectedSpec != null) {
                BattlefieldBottomActions(slot, selectedSpec, curDate, isSpecTradable, isRealtimeLocked, onOpenOrder)
            }
        }
    ) { innerPadding ->
        val mod = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        if (selectedSpec == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 24.dp), Alignment.Center) {
                val msg = "この時点（${slot.currentDateIso.replace('-', '/')}）で取引可能な" +
                    "${uiState.selectedBattlefield.displayNameJa}はありません"
                Text(msg, color = TextMuted, textAlign = TextAlign.Center)
            }
        } else {
            val tradableNow = isSpecTradable(selectedSpec, curDate)
            val filterOnClick = onSelectFilter
            BattlefieldMainBody(uiState, slot, selectedSpec, curDate, marketRepo, tradableNow, filterOnClick, mod)
        }
    }

    uiState.orderSheet?.let { sheetDraft ->
        OrderBottomSheetHost(
            slot,
            sheetDraft,
            minLotFor(sheetDraft.spec),
            onDismissOrderSheet,
            onUpdateOrderQty,
            onRatioPreset,
            onUpdateLeverage,
            onConfirmOrderSheet
        )
    }
}

@Composable
private fun BattlefieldTopBarSection(
    uiState: GameUiState,
    slotDateIso: String,
    specs: List<InstrumentSpec>,
    selectedSpec: InstrumentSpec?,
    onBack: () -> Unit,
    onOpenPause: () -> Unit,
    onSelectAssetClass: (AssetClass) -> Unit,
    onSelectInstrument: (String) -> Unit
) {
    val palette = LocalMarketColors.current
    val isCompact = LocalConfiguration.current.screenWidthDp <= 360
    val topTitle = battlefieldTitleFor(uiState.selectedBattlefield, isCompact)
    Column(modifier = Modifier.background(VoidBg)) {
        GameTopAppBar(
            title = topTitle,
            onBack = onBack,
            onPause = onOpenPause,
            rightBadge = { GamePillBadge(slotDateIso.replace('-', '/'), SurfaceDark, GoldSoft, BorderBright) }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 6.dp)
        ) {
            AssetClass.entries.forEach { ac ->
                SelectablePillButton(
                    text = shortTabLabelFor(ac),
                    selected = uiState.selectedBattlefield == ac,
                    onClick = { onSelectAssetClass(ac) },
                    modifier = Modifier.weight(1f),
                    selectedBg = TealBg,
                    selectedFg = palette.upColor,
                    selectedBorder = palette.upColor
                )
            }
        }
        BattlefieldInstrumentStrip(specs, selectedSpec, onSelectInstrument)
    }
}

@Composable
private fun BattlefieldInstrumentStrip(
    specs: List<InstrumentSpec>,
    selectedSpec: InstrumentSpec?,
    onSelectInstrument: (String) -> Unit
) {
    val showHint = specs.size > MarketChartConst.MIN_SCROLL_HINT_ITEMS
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LazyRow(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 14.dp, end = if (showHint) 4.dp else 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(specs, key = { it.id }) { item ->
                SelectablePillButton(
                    text = item.displayShortLabel(),
                    selected = selectedSpec?.id == item.id,
                    onClick = { onSelectInstrument(item.id) }
                )
            }
        }
        if (showHint) {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                modifier = Modifier.padding(start = 2.dp, end = 8.dp).size(18.dp),
                tint = CyanAccent
            )
        }
    }
}

@Composable
private fun BattlefieldBottomActions(
    slot: SaveSlotState,
    selectedSpec: InstrumentSpec,
    curDate: LocalDate,
    isSpecTradable: (InstrumentSpec, LocalDate) -> Boolean,
    isRealtimeLocked: Boolean,
    onOpenOrder: (InstrumentSpec, OrderAction) -> Unit
) {
    val existingLot = slot.positions[selectedSpec.id]
    val allowed = OrderEstimatorEngine.allowedActionsFor(slot.config.ruleMode, selectedSpec, existingLot)
    val tradable = isSpecTradable(selectedSpec, curDate) && !isRealtimeLocked
    val buttons = listOf(
        Triple("買い", OrderAction.BUY, TealButton to TealButton),
        Triple("売決済", OrderAction.SELL_HOLDING, SurfaceAlt to BorderBright),
        Triple("空売り", OrderAction.SHORT_SELL, SurfaceAlt to BorderBright),
        Triple("ドテン", OrderAction.DOTEN_REVERSE, VioletDeep to VioletBorder)
    )
    val isSpotOnlyAsset =
        selectedSpec.assetClass == AssetClass.BOND || selectedSpec.assetClass == AssetClass.MUTUAL_FUND
    val ruleNotice = if (isSpotOnlyAsset) {
        "現物取引専用（レバレッジ・空売り対象外）"
    } else {
        "適用中：${slot.config.ruleMode.numberTag} ${slot.config.ruleMode.titleJa}"
    }
    StickyFooterContainer {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = ruleNotice,
                color = TextMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                buttons.forEach { (label, action, colors) ->
                    ActionChipButton(
                        label = label,
                        enabled = tradable && allowed.contains(action),
                        bgColor = colors.first,
                        borderColor = colors.second,
                        onClick = { onOpenOrder(selectedSpec, action) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BattlefieldMainBody(
    uiState: GameUiState,
    slot: SaveSlotState,
    selectedSpec: InstrumentSpec,
    curDate: LocalDate,
    marketRepo: MarketDataRepository,
    tradable: Boolean,
    onSelectFilter: (ChartEventFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val bars = remember(selectedSpec.id, curDate, uiState.liveSyncVersion, uiState.allSpecs.size) {
        marketRepo.getDailyBarsForChart(selectedSpec.id, curDate, MarketChartConst.CHART_LOOKBACK_BARS)
    }
    val latestMacro = remember(curDate, uiState.allSpecs.size) { marketRepo.getLatestMacroUpTo(curDate) }
    val existingLot = slot.positions[selectedSpec.id]
    val queuedForSym = slot.queuedOrders.firstOrNull { it.instrumentId == selectedSpec.id }
    val symTrades = remember(selectedSpec.id, slot.trades.size) {
        slot.trades.filter { it.instrumentId == selectedSpec.id }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(
            rememberScrollState()
        ).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        InstrumentQuoteSummaryCard(selectedSpec, curDate, marketRepo, bars, tradable)
        ChartMainCard(
            selectedSpec,
            slot,
            bars,
            marketRepo,
            symTrades,
            uiState.chartEventFilter,
            latestMacro,
            onSelectFilter
        )
        PositionStatusCard(selectedSpec, slot, existingLot, queuedForSym, curDate, marketRepo)
    }
}

@Composable
private fun ChartMainCard(
    spec: InstrumentSpec,
    slot: SaveSlotState,
    bars: List<DailyBar>,
    marketRepo: MarketDataRepository,
    trades: List<TradeExecutionRecord>,
    filter: ChartEventFilter,
    latestMacro: UsMacroObservation?,
    onSelectFilter: (ChartEventFilter) -> Unit
) {
    val overlay = remember(spec.id, bars) { buildChartOverlayMeta(spec, bars, marketRepo) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = BorderStroke(1.5.dp, BorderMuted),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ChartCardHeaderRow(spec, filter, onSelectFilter)
            BattlefieldCandlestickChart(
                bars,
                overlay.events,
                overlay.macros,
                trades,
                filter,
                slot.currentDateIso < slot.config.endDateIso,
                overlay.isSmallFx,
                overlay.ccySymbol
            )
            NextSignalRibbon(spec, bars, latestMacro)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChartCardHeaderRow(
    spec: InstrumentSpec,
    filter: ChartEventFilter,
    onSelectFilter: (ChartEventFilter) -> Unit
) {
    val palette = LocalMarketColors.current
    val isNarrow = LocalConfiguration.current.screenWidthDp <= 345
    val chartTitle = when (spec.assetClass) {
        AssetClass.ETF -> "日足・SMA25・出来高"
        AssetClass.MUTUAL_FUND -> "基準価額・SMA25"
        AssetClass.BOND, AssetClass.FX -> "日足・SMA25"
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = chartTitle,
            color = TextPrimary,
            fontSize = if (isNarrow) 12.sp else 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterVertically)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 4.dp else 6.dp)) {
            ChartEventFilter.entries.forEach { flt ->
                SelectablePillButton(
                    text = flt.labelJa,
                    selected = filter == flt,
                    onClick = { onSelectFilter(flt) },
                    selectedBg = TealBg,
                    selectedFg = palette.upColor,
                    selectedBorder = palette.upColor
                )
            }
        }
    }
}

@Composable
private fun NextSignalRibbon(spec: InstrumentSpec, bars: List<DailyBar>, latestMacro: UsMacroObservation?) {
    val smaTail = bars.takeLast(MarketChartConst.SMA_WINDOW)
    val lastClose = bars.lastOrNull()?.close ?: 0.0
    val sma25 = if (smaTail.isNotEmpty()) smaTail.map { it.close }.average() else 0.0
    val smaPct = if (sma25 > 0.0) ((lastClose - sma25) / sma25) * MarketChartConst.PERCENT_FACTOR else 0.0
    val isJgb = spec.assetClass == AssetClass.BOND && spec.yieldCurveSource == "JGB"
    val macroText = when {
        isJgb -> "国内国債指標：表面${spec.couponRatePct}% ｜ JGBイールド連動"
        latestMacro != null -> {
            val manStr = String.format(
                Locale.US,
                "%+.1f",
                latestMacro.nfpChangeThousands / MarketChartConst.NFP_TO_MAN_DIVISOR
            )
            val mm = latestMacro.cpiReleaseDate.monthValue
            val dd = latestMacro.cpiReleaseDate.dayOfMonth
            "直近指標 $mm/$dd：米CPI+${latestMacro.cpiYoyPct}% NFP${manStr}万"
        }
        else -> "直近マクロ指標：CPI・雇用統計データ集計中"
    }
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(SurfaceDeep).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = macroText,
            color = CyanAccent,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(
            text = "SMA25比 ${formatSignedPct(smaPct)}",
            color = GoldSoft,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = MonoFontFamily
        )
    }
}

@Composable
private fun InstrumentQuoteSummaryCard(
    spec: InstrumentSpec,
    curDate: LocalDate,
    marketRepo: MarketDataRepository,
    bars: List<DailyBar>,
    tradable: Boolean
) {
    val palette = LocalMarketColors.current
    val nativeQuote = TradingSimulationEngine.getQuoteNative(spec, curDate, marketRepo)
    val unitJpy = TradingSimulationEngine.nativePriceToJpy(spec.id, curDate, marketRepo)
    val prevClose = if (bars.size >= 2) bars[bars.size - 2].close else bars.lastOrNull()?.close ?: nativeQuote
    val chgPct = if (prevClose > 0.0 && nativeQuote > 0.0) {
        ((nativeQuote - prevClose) / prevClose) * MarketChartConst.PERCENT_FACTOR
    } else {
        0.0
    }
    val chgColor = if (chgPct >= 0.0) palette.upColor else palette.downColor
    val titleLabel = when (spec.assetClass) {
        AssetClass.ETF -> "${spec.nameJa} (${spec.ticker})"
        AssetClass.MUTUAL_FUND -> "${spec.displayShortLabel()} (${spec.nameJa})"
        AssetClass.BOND, AssetClass.FX -> spec.nameJa
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(1.2.dp, BorderMuted),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            QuoteCardHeaderRow(titleLabel, formatMainQuotePrice(spec, nativeQuote))
            if (!tradable) {
                Text("現在日付($curDate)では設定・償還対象外のため売買不可", color = RoseDown, fontSize = 12.sp)
            } else {
                val conversionLabel = if (spec.assetClass == AssetClass.MUTUAL_FUND) {
                    "1万口基準価額 ${formatJpy(nativeQuote)}（1口 ${String.format(Locale.US, "%.2f", unitJpy)}円）"
                } else {
                    "1${spec.unitLabel} 換算 ${formatJpy(unitJpy)}"
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(conversionLabel, color = TextSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(
                        formatSignedPct(chgPct),
                        color = chgColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MonoFontFamily
                    )
                }
                Text(buildQuoteSubline(spec, curDate, marketRepo), color = CyanAccent, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun QuoteCardHeaderRow(titleStr: String, quoteStr: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            titleStr,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(
            quoteStr,
            color = TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = MonoFontFamily
        )
    }
}

@Composable
private fun ActionChipButton(
    label: String,
    enabled: Boolean,
    bgColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
        border = BorderStroke(1.2.dp, if (enabled) borderColor else BorderMuted),
        colors = ButtonDefaults.buttonColors(
            containerColor = bgColor,
            contentColor = TextPrimary,
            disabledContainerColor = SurfaceDeep,
            disabledContentColor = Color(0xFF475569)
        )
    ) { Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
}

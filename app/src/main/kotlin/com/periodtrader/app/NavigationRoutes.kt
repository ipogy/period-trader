package com.periodtrader.app

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.periodtrader.app.data.getLatestMacroUpTo
import com.periodtrader.app.domain.engine.BondPricingEngine
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.displayShortLabel
import com.periodtrader.app.notifications.PeriodTraderNotificationHelper
import com.periodtrader.app.ui.components.RuleOverviewModal
import com.periodtrader.app.ui.screens.CommandRoomScreen
import com.periodtrader.app.ui.screens.FinalResultScreen
import com.periodtrader.app.ui.screens.MarketChartScreen
import com.periodtrader.app.ui.screens.PauseOverlayDialog
import com.periodtrader.app.ui.screens.PortfolioStatsScreen
import com.periodtrader.app.ui.screens.SlotOverwritePickerDialog
import com.periodtrader.app.ui.screens.TurnRevealScreen
import com.periodtrader.app.ui.state.BattlefieldTileModel
import com.periodtrader.app.ui.state.GameAction
import com.periodtrader.app.ui.state.GameUiState
import com.periodtrader.app.ui.state.GameViewModel
import com.periodtrader.app.ui.state.formatSignedPct
import java.time.LocalDate
import java.util.Locale

private object NavConst {
    const val NFP_MAN_DIVISOR = 10.0
    const val SPARKLINE_LOOKBACK = 14
    const val PERCENT_FACTOR = 100.0
}

@Composable
internal fun CommandRoomRouteEntry(
    slot: SaveSlotState,
    uiState: GameUiState,
    viewModel: GameViewModel,
    backStack: NavBackStack<NavKey>
) {
    val curDate = remember(slot.currentDateIso) { LocalDate.parse(slot.currentDateIso) }
    val ctx = LocalContext.current
    var notifPermitted by remember { mutableStateOf(PeriodTraderNotificationHelper.hasNotificationPermission(ctx)) }
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifPermitted = granted && PeriodTraderNotificationHelper.hasNotificationPermission(ctx)
        val bannerMsg = if (notifPermitted) "解禁日通知を有効にしました" else "通知権限が拒否されました"
        viewModel.onAction(GameAction.ShowStatusMessage(bannerMsg))
    }
    val totalEquityJpy = remember(slot, uiState.allSpecs, uiState.liveSyncVersion) {
        viewModel.currentEquityJpy(slot)
    }
    val rank = remember(slot, uiState.allSpecs, uiState.liveSyncVersion) { viewModel.currentRank(slot) }
    val rumorHeadline = remember(curDate, uiState.allSpecs) { buildRumorHeadline(viewModel, curDate) }
    val battlefieldTiles = remember(slot, uiState.allSpecs, uiState.liveSyncVersion) {
        buildBattlefieldTiles(slot, uiState.allSpecs, viewModel, curDate)
    }
    CommandRoomScreen(
        slot = slot,
        totalEquityJpy = totalEquityJpy,
        rank = rank,
        rumorHeadline = rumorHeadline,
        battlefieldTiles = battlefieldTiles,
        isRealtimeLocked = viewModel.isRealtimeLocked(slot),
        remainingLockDays = viewModel.remainingRealtimeDays(slot),
        showCommitConfirmDialog = uiState.showCommitConfirmDialog,
        onOpenStats = { backStack.add(PortfolioStatsRoute) },
        onOpenPause = { viewModel.onAction(GameAction.SetPauseVisible(true)) },
        onOpenBattlefield = { ac ->
            viewModel.onAction(GameAction.SelectBattlefield(ac))
            backStack.add(MarketChartRoute(ac))
        },
        onEditQueuedOrder = { ordId ->
            viewModel.onAction(GameAction.OpenOrderSheetEdit(ordId))
            backStack.add(MarketChartRoute(uiState.selectedBattlefield))
        },
        onRemoveQueuedOrder = { viewModel.onAction(GameAction.RemoveQueuedOrder(it)) },
        onRequestCommitTurn = { viewModel.onAction(GameAction.SetShowCommitConfirm(true)) },
        onDismissCommitDialog = { viewModel.onAction(GameAction.SetShowCommitConfirm(false)) },
        onConfirmCommitTurn = {
            viewModel.onAction(
                GameAction.CommitTurn { didAdvanceTurn, isCompleted ->
                    when {
                        isCompleted -> resetStackTo(backStack, FinalResultRoute)
                        didAdvanceTurn -> backStack.add(TurnRevealRoute)
                    }
                }
            )
        },
        hasNotificationPermission = notifPermitted,
        onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifPermitted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    )
}

@Composable
internal fun MarketChartRouteEntry(
    slot: SaveSlotState,
    uiState: GameUiState,
    viewModel: GameViewModel,
    backStack: NavBackStack<NavKey>
) {
    MarketChartScreen(
        uiState = uiState,
        slot = slot,
        marketRepo = viewModel.marketRepo,
        isSpecTradable = { spec, d -> viewModel.isSpecTradableOn(spec, d) },
        isRealtimeLocked = viewModel.isRealtimeLocked(slot),
        minLotFor = { viewModel.minLotFor(it) },
        onBack = { backStack.removeLastOrNull() },
        onOpenPause = { viewModel.onAction(GameAction.SetPauseVisible(true)) },
        onSelectAssetClass = { viewModel.onAction(GameAction.SelectBattlefield(it)) },
        onSelectInstrument = { viewModel.onAction(GameAction.SelectInstrument(it)) },
        onSelectFilter = { viewModel.onAction(GameAction.SelectChartFilter(it)) },
        onOpenOrder = { spec, act -> viewModel.onAction(GameAction.OpenOrderSheet(spec, act)) },
        onUpdateOrderQty = { viewModel.onAction(GameAction.UpdateOrderQty(it)) },
        onRatioPreset = { viewModel.onAction(GameAction.ApplyOrderRatio(it)) },
        onUpdateLeverage = { viewModel.onAction(GameAction.UpdateOrderLeverage(it)) },
        onDismissOrderSheet = { viewModel.onAction(GameAction.DismissOrderSheet) },
        onConfirmOrderSheet = { viewModel.onAction(GameAction.ConfirmAddOrder) }
    )
}

@Composable
internal fun TurnRevealRouteEntry(
    slot: SaveSlotState,
    uiState: GameUiState,
    viewModel: GameViewModel,
    backStack: NavBackStack<NavKey>
) {
    TurnRevealScreen(
        slot = slot,
        selectedRevealId = uiState.revealInstrumentId,
        marketRepo = viewModel.marketRepo,
        onSelectRevealInstrument = { viewModel.onAction(GameAction.SelectRevealInstrument(it)) },
        onOpenPause = { viewModel.onAction(GameAction.SetPauseVisible(true)) },
        onProceedCommand = { resetStackTo(backStack, CommandRoomRoute) }
    )
}

@Composable
internal fun PortfolioStatsRouteEntry(
    slot: SaveSlotState,
    uiState: GameUiState,
    viewModel: GameViewModel,
    backStack: NavBackStack<NavKey>,
    context: Context
) {
    val rank = remember(slot, uiState.allSpecs, uiState.liveSyncVersion) { viewModel.currentRank(slot) }
    val totalEquityJpy = remember(slot, uiState.allSpecs, uiState.liveSyncVersion) {
        viewModel.currentEquityJpy(slot)
    }
    PortfolioStatsScreen(
        slot = slot,
        marketRepo = viewModel.marketRepo,
        rank = rank,
        totalEquityJpy = totalEquityJpy,
        pdfResult = uiState.pdfResult,
        onBack = { backStack.removeLastOrNull() },
        onOpenPause = { viewModel.onAction(GameAction.SetPauseVisible(true)) },
        onDownloadPdf = { viewModel.onAction(GameAction.ExportPdf(context)) }
    )
}

@Composable
internal fun FinalResultRouteEntry(
    slot: SaveSlotState,
    uiState: GameUiState,
    viewModel: GameViewModel,
    backStack: NavBackStack<NavKey>,
    context: Context,
    onSelectNewSlotIndex: (Int?) -> Unit
) {
    var showSlotOverwritePicker by remember { mutableStateOf(false) }
    val rank = remember(slot, uiState.allSpecs, uiState.liveSyncVersion) { viewModel.currentRank(slot) }
    val totalEquityJpy = remember(slot, uiState.allSpecs, uiState.liveSyncVersion) {
        viewModel.currentEquityJpy(slot)
    }

    FinalResultScreen(
        slot = slot,
        rank = rank,
        totalEquityJpy = totalEquityJpy,
        pdfResult = uiState.pdfResult,
        onDownloadPdf = { viewModel.onAction(GameAction.ExportPdf(context)) },
        onReturnToTitle = { resetStackTo(backStack) },
        onReplayNewGame = {
            val emptyIdx = uiState.slots.indexOfFirst { it == null }
            if (emptyIdx >= 0) {
                onSelectNewSlotIndex(emptyIdx)
                viewModel.onAction(GameAction.PrepareNewGame(emptyIdx))
                resetStackTo(backStack, SetupRulesRoute)
            } else {
                showSlotOverwritePicker = true
            }
        }
    )

    if (showSlotOverwritePicker) {
        SlotOverwritePickerDialog(
            slots = uiState.slots,
            onSelectSlot = { idx ->
                showSlotOverwritePicker = false
                onSelectNewSlotIndex(idx)
                viewModel.onAction(GameAction.PrepareNewGame(idx))
                resetStackTo(backStack, SetupRulesRoute)
            },
            onDismiss = { showSlotOverwritePicker = false }
        )
    }
}

@Composable
internal fun PauseAndRuleOverlaysHost(uiState: GameUiState, viewModel: GameViewModel, backStack: NavBackStack<NavKey>) {
    val activeSlot = uiState.activeSlot ?: return
    if (uiState.showPauseMenu) {
        PauseOverlayDialog(
            slot = activeSlot,
            preferences = uiState.preferences,
            onResume = { viewModel.onAction(GameAction.SetPauseVisible(false)) },
            onSaveAndSuspendToTitle = { viewModel.onAction(GameAction.SuspendToTitle { resetStackTo(backStack) }) },
            onToggleSound = { viewModel.onAction(GameAction.ToggleSound) },
            onToggleColorScheme = { viewModel.onAction(GameAction.ToggleJapanColors) },
            onOpenRulesOverview = { viewModel.onAction(GameAction.SetRuleOverviewVisible(true)) },
            onRetireToFinalResult = {
                viewModel.onAction(GameAction.RetireGame { resetStackTo(backStack, FinalResultRoute) })
            }
        )
    }
    if (uiState.showRuleOverviewDialog) {
        RuleOverviewModal(
            config = activeSlot.config,
            onDismiss = { viewModel.onAction(GameAction.SetRuleOverviewVisible(false)) }
        )
    }
}

internal fun resetStackTo(backStack: NavBackStack<NavKey>, destination: NavKey? = null) {
    backStack.clear()
    backStack.add(TitleRoute)
    destination?.let { backStack.add(it) }
}

private fun buildRumorHeadline(viewModel: GameViewModel, curDate: LocalDate): String {
    val m = viewModel.marketRepo.getLatestMacroUpTo(curDate)
    return if (m != null) {
        val nfp = String.format(Locale.US, "%+.1f", m.nfpChangeThousands / NavConst.NFP_MAN_DIVISOR)
        "相場の兆候：米CPI +${m.cpiYoyPct}%・NFP ${nfp}万人・失業率 ${m.unemploymentRatePct}%"
    } else {
        "市場データ同期完了・4つの戦場から戦略を立案"
    }
}

private fun buildBattlefieldTiles(
    slot: SaveSlotState,
    allSpecs: List<InstrumentSpec>,
    viewModel: GameViewModel,
    curDate: LocalDate
): List<BattlefieldTileModel> = AssetClass.entries.map { ac ->
    val classSpecs = allSpecs.filter { it.assetClass == ac }
    val held = slot.positions.values.count { it.assetClass == ac }
    val queued = slot.queuedOrders.count { q -> classSpecs.any { it.id == q.instrumentId } }
    val lead = classSpecs.firstOrNull { viewModel.isSpecTradableOn(it, curDate) }
    val bars = lead?.let { viewModel.marketRepo.getDailyBarsForChart(it.id, curDate, NavConst.SPARKLINE_LOOKBACK) }
        ?: emptyList()
    val headPct = if (bars.size >= 2 && bars.first().close > 0) {
        ((bars.last().close - bars.first().close) / bars.first().close) * NavConst.PERCENT_FACTOR
    } else {
        0.0
    }
    BattlefieldTileModel(
        assetClass = ac,
        heldCount = held,
        queuedCount = queued,
        headlineText = buildTileMetricText(ac, lead, bars.lastOrNull()?.close, headPct, viewModel, curDate),
        isPositive = lead != null && headPct >= 0.0,
        sparkBars = bars
    )
}

private fun buildTileMetricText(
    ac: AssetClass,
    lead: InstrumentSpec?,
    lastClose: Double?,
    headPct: Double,
    viewModel: GameViewModel,
    curDate: LocalDate
): String = if (lead == null) {
    "この時代は設定前"
} else {
    when (ac) {
        AssetClass.BOND -> {
            val c = if (lead.yieldCurveSource == "JGB") {
                viewModel.marketRepo.getJgbCurveOnOrBefore(curDate)
            } else {
                viewModel.marketRepo.getUsTreasuryCurveOnOrBefore(curDate)
            }
            val bv = BondPricingEngine.priceBond(lead, curDate, c)
            "YTM ${String.format(Locale.US, "%.2f", bv.yieldToMaturityPct)}%"
        }
        AssetClass.FX -> "${lead.ticker} ${String.format(Locale.US, "%.2f", lastClose ?: 0.0)}"
        AssetClass.MUTUAL_FUND -> "${lead.displayShortLabel()} ${formatSignedPct(headPct)}"
        AssetClass.ETF -> "${lead.ticker} ${formatSignedPct(headPct)}"
    }
}

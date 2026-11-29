package com.periodtrader.app.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.periodtrader.app.audio.NoOpPeriodTraderFeedback
import com.periodtrader.app.audio.PeriodTraderFeedback
import com.periodtrader.app.data.IronmanSaveRepository
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.data.isSpecTradableOn
import com.periodtrader.app.domain.engine.OrderEstimate
import com.periodtrader.app.domain.engine.RankGrade
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.AppPreferences
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.notifications.NoOpPeriodTraderNotifier
import com.periodtrader.app.notifications.PeriodTraderNotifier
import com.periodtrader.app.pdf.PdfExportResult
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.round
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ChartEventFilter(val labelJa: String) {
    ALL("全て"),
    WORLD("世界"),
    MACRO("指標")
}

data class OrderSheetDraft(
    val spec: InstrumentSpec,
    val action: OrderAction,
    val quantity: Double,
    val leverage: Double,
    val estimate: OrderEstimate,
    val postOrderRemainingCashJpy: Double,
    val selectedRatioFraction: Double? = null
)

data class GameUiState(
    val isReady: Boolean = false,
    val slots: List<SaveSlotState?> = List(IronmanSaveRepository.MAX_SLOTS) { null },
    val preferences: AppPreferences = AppPreferences(),
    val setupDraft: GameSetupConfig = defaultSetupConfig(),
    val pendingSlotOverwriteChooser: Boolean = false,
    val activeSlot: SaveSlotState? = null,
    val allSpecs: List<InstrumentSpec> = emptyList(),
    val selectedBattlefield: AssetClass = AssetClass.ETF,
    val selectedInstrumentId: String = "SPY",
    val chartEventFilter: ChartEventFilter = ChartEventFilter.ALL,
    val revealInstrumentId: String = "SPY",
    val orderSheet: OrderSheetDraft? = null,
    val showPauseMenu: Boolean = false,
    val showTitleSettingsDialog: Boolean = false,
    val showTutorialDialog: Boolean = false,
    val showCommitConfirmDialog: Boolean = false,
    val showRuleOverviewDialog: Boolean = false,
    val isSyncingLive: Boolean = false,
    val openingSlotIndex: Int? = null,
    val liveSyncVersion: Int = 0,
    val pdfResult: PdfExportResult? = null,
    val statusBannerMessage: String? = null
)

/** Single coordinated ViewModel exposing UI state and processing [GameAction] intents cleanly. */
class GameViewModel(
    val marketRepo: MarketDataRepository,
    private val saveRepo: IronmanSaveRepository,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val notifier: PeriodTraderNotifier = NoOpPeriodTraderNotifier,
    private val feedback: PeriodTraderFeedback = NoOpPeriodTraderFeedback
) : ViewModel() {
    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val dispatcher = GameActionDispatcher(
        uiState = _uiState,
        marketRepo = marketRepo,
        saveRepo = saveRepo,
        scope = viewModelScope,
        clockMillis = clockMillis,
        isRealtimeLocked = ::isRealtimeLocked,
        notifier = notifier,
        feedback = feedback,
        isSpecTradableOn = ::isSpecTradableOn
    )

    init {
        viewModelScope.launch {
            saveRepo.loadAll()
            _uiState.update {
                it.copy(
                    isReady = true,
                    showTutorialDialog = !saveRepo.preferences.value.hasCompletedTutorial
                )
            }
        }
        viewModelScope.launch {
            if (!marketRepo.isLoaded) {
                delay(STARTUP_ASSET_DEFER_MS)
                marketRepo.ensureLoaded()
            }
            _uiState.update {
                it.copy(allSpecs = marketRepo.getAllSpecs(), liveSyncVersion = it.liveSyncVersion + 1)
            }
        }
        viewModelScope.launch {
            saveRepo.slots.collect { s ->
                _uiState.update { it.copy(slots = s) }
                notifier.onSlotsUpdated(s, uiState.value.preferences.dailyReminderEnabled)
            }
        }
        viewModelScope.launch {
            saveRepo.preferences.collect { p ->
                _uiState.update { it.copy(preferences = p) }
                notifier.onSlotsUpdated(uiState.value.slots, p.dailyReminderEnabled)
            }
        }
    }

    fun onAction(action: GameAction) = dispatcher.dispatch(action)

    fun isSpecTradableOn(spec: InstrumentSpec, date: LocalDate): Boolean = isSpecTradableOn(spec, date, marketRepo)

    fun isRealtimeLocked(slot: SaveSlotState): Boolean {
        val unlockMs = slot.nextRealUnlockEpochMs
        return slot.config.timeMode == TimeProgressionMode.REALTIME_SYNC && unlockMs != null && clockMillis() < unlockMs
    }

    fun remainingRealtimeDays(slot: SaveSlotState): Int {
        val unlockMs = slot.nextRealUnlockEpochMs ?: return 0
        return ((max(0L, unlockMs - clockMillis()) + MS_PER_DAY - 1) / MS_PER_DAY).toInt()
    }

    fun currentEquityJpy(slot: SaveSlotState): Double = if (marketRepo.isLoaded) {
        TradingSimulationEngine.computeTotalEquityJpy(slot, LocalDate.parse(slot.currentDateIso), marketRepo)
    } else {
        slot.history.lastOrNull()?.endingEquityJpy ?: slot.cashJpy
    }

    fun currentRank(slot: SaveSlotState): RankGrade =
        TradingSimulationEngine.computeRank(slot, LocalDate.parse(slot.currentDateIso), marketRepo)

    fun minLotFor(spec: InstrumentSpec): Double = OrderSheetCalculator.minLotFor(spec)

    companion object {
        private const val STARTUP_ASSET_DEFER_MS = 180L
        private const val MS_PER_DAY = 86_400_000L
        const val RATIO_25 = 0.25
        const val RATIO_50 = 0.50
        const val RATIO_75 = 0.75
        const val RATIO_100 = 1.0

        fun factory(
            marketRepo: MarketDataRepository,
            saveRepo: IronmanSaveRepository,
            notifier: PeriodTraderNotifier = NoOpPeriodTraderNotifier,
            feedback: PeriodTraderFeedback = NoOpPeriodTraderFeedback
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                GameViewModel(marketRepo, saveRepo, notifier = notifier, feedback = feedback) as T
        }
    }
}

fun formatJpy(amount: Double, showSign: Boolean = false): String {
    val rounded = round(amount).toLong()
    val absStr = NumberFormat.getNumberInstance(Locale.JAPAN).format(kotlin.math.abs(rounded))
    return when {
        rounded < 0 -> "-¥$absStr"
        showSign && rounded > 0 -> "+¥$absStr"
        else -> "¥$absStr"
    }
}

fun formatSignedPct(pct: Double): String {
    val sign = if (pct > 0.0) "+" else ""
    return "$sign${String.format(Locale.US, "%.1f", pct)}%"
}

fun newStepId(): String = UUID.randomUUID().toString()

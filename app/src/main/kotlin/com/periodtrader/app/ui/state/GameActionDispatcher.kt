package com.periodtrader.app.ui.state

import com.periodtrader.app.audio.PeriodTraderFeedback
import com.periodtrader.app.audio.SoundCue
import com.periodtrader.app.data.IronmanSaveRepository
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.notifications.PeriodTraderNotifier
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Routes UI intents into focused setup, order, and session executors. */
internal class GameActionDispatcher(
    private val uiState: MutableStateFlow<GameUiState>,
    marketRepo: MarketDataRepository,
    saveRepo: IronmanSaveRepository,
    scope: CoroutineScope,
    clockMillis: () -> Long,
    isRealtimeLocked: (SaveSlotState) -> Boolean,
    notifier: PeriodTraderNotifier,
    private val feedback: PeriodTraderFeedback,
    private val isSpecTradableOn: (InstrumentSpec, LocalDate) -> Boolean
) {
    private val playCue: (SoundCue) -> Unit = { cue ->
        feedback.play(cue, uiState.value.preferences.soundAndHapticsEnabled)
    }
    private val sessionExec = GameSessionExecutor(uiState, marketRepo, saveRepo, scope, clockMillis, notifier, feedback)
    private val orderExec = GameOrderExecutor(
        uiState,
        marketRepo,
        saveRepo,
        scope,
        clockMillis,
        isRealtimeLocked,
        notifier,
        playCue
    ) { sessionExec.syncLiveQuietly() }

    fun dispatch(action: GameAction) {
        when (action) {
            is GameAction.SelectTimeMode, is GameAction.SelectScenario, is GameAction.UpdateCustomDateRange,
            is GameAction.SelectInterval, is GameAction.SelectRuleMode, is GameAction.SetLeverageEnabled,
            is GameAction.UpdateInitialCapital, is GameAction.SetSurplusEnabled, is GameAction.SaveSurplusStep,
            is GameAction.DeleteSurplusStep -> {
                playCue(SoundCue.TAP)
                uiState.update { it.copy(setupDraft = SetupDraftReducer.reduce(it.setupDraft, action)) }
            }
            is GameAction.PrepareNewGame, is GameAction.StartNewGame, is GameAction.ResumeSlot,
            is GameAction.DeleteSlot -> dispatchSlotAction(action)
            is GameAction.OpenOrderSheet, is GameAction.OpenOrderSheetEdit, is GameAction.UpdateOrderQty,
            is GameAction.ApplyOrderRatio, is GameAction.UpdateOrderLeverage, GameAction.DismissOrderSheet,
            GameAction.ConfirmAddOrder, is GameAction.RemoveQueuedOrder -> dispatchOrderAction(action)
            is GameAction.SelectBattlefield, is GameAction.SelectInstrument, is GameAction.SelectRevealInstrument,
            is GameAction.SelectChartFilter, is GameAction.SetShowCommitConfirm, is GameAction.CommitTurn,
            is GameAction.ShowStatusMessage, GameAction.ClearBanner -> dispatchNavigationAction(action)
            else -> dispatchSessionSettingsAction(action)
        }
    }

    private fun dispatchSlotAction(action: GameAction) {
        when (action) {
            is GameAction.PrepareNewGame -> {
                playCue(SoundCue.TAP)
                sessionExec.prepareNewGame(action.slotIndex)
            }
            is GameAction.StartNewGame -> sessionExec.launchNewSlot(action.slotIndex, action.onStarted)
            is GameAction.ResumeSlot -> sessionExec.resumeSlot(action.slotIndex, action.onResumed)
            is GameAction.DeleteSlot -> sessionExec.deleteSlot(action.slotIndex)
            else -> Unit
        }
    }

    private fun dispatchOrderAction(action: GameAction) {
        when (action) {
            is GameAction.OpenOrderSheet -> {
                playCue(SoundCue.TAP)
                orderExec.openOrderSheet(action.spec, action.action)
            }
            is GameAction.OpenOrderSheetEdit -> {
                playCue(SoundCue.TAP)
                orderExec.openEditOrder(action.orderId)
            }
            is GameAction.UpdateOrderQty -> orderExec.updateDraftQty(action.quantity)
            is GameAction.ApplyOrderRatio -> {
                playCue(SoundCue.TAP)
                orderExec.applyRatioPreset(action.fraction)
            }
            is GameAction.UpdateOrderLeverage -> orderExec.updateOrderLeverage(action.leverage)
            GameAction.DismissOrderSheet -> {
                playCue(SoundCue.TAP)
                uiState.update { it.copy(orderSheet = null) }
            }
            GameAction.ConfirmAddOrder -> orderExec.commitOrderToQueue()
            is GameAction.RemoveQueuedOrder -> orderExec.removeQueueItem(action.orderId)
            else -> Unit
        }
    }

    private fun dispatchNavigationAction(action: GameAction) {
        when (action) {
            is GameAction.SelectBattlefield -> {
                playCue(SoundCue.TAP)
                switchBattlefield(action.assetClass)
            }
            is GameAction.SelectInstrument -> {
                playCue(SoundCue.TAP)
                uiState.update { it.copy(selectedInstrumentId = action.instrumentId) }
            }
            is GameAction.SelectRevealInstrument -> {
                playCue(SoundCue.TAP)
                uiState.update { it.copy(revealInstrumentId = action.instrumentId) }
            }
            is GameAction.SelectChartFilter -> {
                playCue(SoundCue.TAP)
                uiState.update { it.copy(chartEventFilter = action.filter) }
            }
            is GameAction.SetShowCommitConfirm -> {
                playCue(SoundCue.TAP)
                uiState.update { it.copy(showCommitConfirmDialog = action.show) }
            }
            is GameAction.CommitTurn -> orderExec.advanceTurnCommit(action.onResult)
            is GameAction.ShowStatusMessage -> uiState.update { it.copy(statusBannerMessage = action.message) }
            GameAction.ClearBanner -> uiState.update { it.copy(statusBannerMessage = null) }
            GameAction.PlayTap -> playCue(SoundCue.TAP)
            else -> Unit
        }
    }

    private fun dispatchSessionSettingsAction(action: GameAction) {
        when (action) {
            is GameAction.SetPauseVisible -> {
                playCue(SoundCue.TAP)
                uiState.update { it.copy(showPauseMenu = action.show) }
            }
            is GameAction.SetTitleSettingsVisible -> {
                playCue(SoundCue.TAP)
                uiState.update { it.copy(showTitleSettingsDialog = action.show) }
            }
            is GameAction.SetTutorialVisible -> {
                playCue(SoundCue.TAP)
                uiState.update {
                    it.copy(showTitleSettingsDialog = false, showTutorialDialog = action.show)
                }
            }
            GameAction.CompleteTutorial -> {
                playCue(SoundCue.TAP)
                sessionExec.completeTutorial()
            }
            is GameAction.SetRuleOverviewVisible -> {
                playCue(SoundCue.TAP)
                uiState.update { it.copy(showRuleOverviewDialog = action.show) }
            }
            is GameAction.SuspendToTitle -> sessionExec.suspendActiveSlot(action.onDone)
            is GameAction.RetireGame -> sessionExec.finalizeActiveSlot(action.onFinalized)
            GameAction.ToggleSound ->
                sessionExec.togglePreference { it.copy(soundAndHapticsEnabled = !it.soundAndHapticsEnabled) }
            GameAction.ToggleJapanColors ->
                sessionExec.togglePreference { it.copy(useJapanColorScheme = !it.useJapanColorScheme) }
            GameAction.ToggleDailyReminder ->
                sessionExec.togglePreference { it.copy(dailyReminderEnabled = !it.dailyReminderEnabled) }
            is GameAction.ExportPdf -> sessionExec.exportPdf(action.context)
            else -> Unit
        }
    }

    private fun switchBattlefield(assetClass: AssetClass) {
        val slot = uiState.value.activeSlot ?: return
        val curDate = LocalDate.parse(slot.currentDateIso)
        val candidates = uiState.value.allSpecs.filter { it.assetClass == assetClass }
        val firstValid = candidates.firstOrNull { isSpecTradableOn(it, curDate) }
        uiState.update {
            it.copy(
                selectedBattlefield = assetClass,
                selectedInstrumentId = firstValid?.id ?: "",
                orderSheet = null
            )
        }
    }
}

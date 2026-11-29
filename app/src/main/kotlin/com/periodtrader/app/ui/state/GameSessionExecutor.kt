package com.periodtrader.app.ui.state

import android.content.Context
import com.periodtrader.app.audio.PeriodTraderFeedback
import com.periodtrader.app.audio.SoundCue
import com.periodtrader.app.data.IronmanSaveRepository
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.data.syncRecentLiveQuotes
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.AppPreferences
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.notifications.PeriodTraderNotifier
import com.periodtrader.app.pdf.ReportPdfGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Handles save slot lifecycle, pause/retire persistence, preferences, live sync, and PDF export. */
internal class GameSessionExecutor(
    private val uiState: MutableStateFlow<GameUiState>,
    private val marketRepo: MarketDataRepository,
    private val saveRepo: IronmanSaveRepository,
    private val scope: CoroutineScope,
    private val clockMillis: () -> Long,
    private val notifier: PeriodTraderNotifier,
    private val feedback: PeriodTraderFeedback
) {
    private fun cue(c: SoundCue) = feedback.play(c, uiState.value.preferences.soundAndHapticsEnabled)
    fun prepareNewGame(slotIndex: Int?) {
        uiState.update {
            it.copy(
                setupDraft = defaultSetupConfig(),
                pendingSlotOverwriteChooser = slotIndex == null && saveRepo.firstEmptySlotIndex() < 0
            )
        }
    }

    fun launchNewSlot(slotIndex: Int?, onStarted: (SaveSlotState) -> Unit) {
        if (uiState.value.openingSlotIndex != null) return
        uiState.update { it.copy(openingSlotIndex = slotIndex ?: -1) }
        scope.launch {
            val started = try {
                marketRepo.ensureLoaded()
                val chosenSlot = slotIndex ?: saveRepo.firstEmptySlotIndex().takeIf { it >= 0 } ?: 0
                val draft = uiState.value.setupDraft
                val newState = TradingSimulationEngine.createNewSaveSlot(chosenSlot, draft, marketRepo, clockMillis())
                saveRepo.saveSlot(newState)
                uiState.update {
                    it.copy(
                        activeSlot = newState,
                        allSpecs = marketRepo.getAllSpecs(),
                        selectedBattlefield = AssetClass.ETF,
                        selectedInstrumentId = "SPY",
                        revealInstrumentId = "SPY",
                        orderSheet = null,
                        showPauseMenu = false,
                        pdfResult = null,
                        pendingSlotOverwriteChooser = false,
                        openingSlotIndex = null
                    )
                }
                newState
            } finally {
                uiState.update { it.copy(openingSlotIndex = null) }
            }
            onStarted(started)
            cue(SoundCue.QUEUE_ORDER)
            if (started.config.timeMode == TimeProgressionMode.REALTIME_SYNC) {
                scope.launch { syncLiveQuietly() }
            }
        }
    }

    fun resumeSlot(slotIndex: Int, onResumed: (Boolean) -> Unit) {
        if (uiState.value.openingSlotIndex != null) return
        val slot = uiState.value.slots.getOrNull(slotIndex) ?: return
        uiState.update { it.copy(openingSlotIndex = slotIndex) }
        scope.launch {
            try {
                marketRepo.ensureLoaded()
                uiState.update {
                    it.copy(
                        activeSlot = slot,
                        allSpecs = marketRepo.getAllSpecs(),
                        selectedBattlefield = AssetClass.ETF,
                        selectedInstrumentId = "SPY",
                        revealInstrumentId = slot.positions.keys.firstOrNull() ?: "SPY",
                        orderSheet = null,
                        showPauseMenu = false,
                        pdfResult = null,
                        openingSlotIndex = null
                    )
                }
            } finally {
                uiState.update { it.copy(openingSlotIndex = null) }
            }
            onResumed(slot.isCompleted)
            cue(SoundCue.TAP)
            if (slot.config.timeMode == TimeProgressionMode.REALTIME_SYNC && !slot.isCompleted) {
                scope.launch { syncLiveQuietly() }
            }
        }
    }

    fun deleteSlot(slotIndex: Int) {
        cue(SoundCue.ALERT)
        scope.launch { saveRepo.deleteSlot(slotIndex) }
    }

    fun suspendActiveSlot(onDone: () -> Unit) {
        val slot = uiState.value.activeSlot ?: return
        cue(SoundCue.TAP)
        scope.launch {
            val saved = slot.copy(updatedAtEpochMs = clockMillis())
            saveRepo.saveSlot(saved)
            uiState.update { it.copy(showPauseMenu = false, activeSlot = saved) }
            onDone()
        }
    }

    fun finalizeActiveSlot(onFinalized: () -> Unit) {
        val slot = uiState.value.activeSlot ?: return
        cue(SoundCue.ALERT)
        scope.launch {
            val done = slot.copy(
                isCompleted = true,
                retiredEarly = true,
                updatedAtEpochMs = clockMillis(),
                queuedOrders = emptyList()
            )
            saveRepo.saveSlot(done)
            uiState.update { it.copy(showPauseMenu = false, activeSlot = done, pdfResult = null) }
            onFinalized()
        }
    }

    fun togglePreference(transform: (AppPreferences) -> AppPreferences) {
        val next = transform(uiState.value.preferences)
        if (!uiState.value.preferences.soundAndHapticsEnabled && next.soundAndHapticsEnabled) {
            feedback.play(SoundCue.QUEUE_ORDER, enabled = true)
        } else if (next.soundAndHapticsEnabled) {
            feedback.play(SoundCue.TAP, enabled = true)
        }
        scope.launch { saveRepo.savePreferences(next) }
    }

    fun completeTutorial() {
        uiState.update { it.copy(showTutorialDialog = false) }
        if (!uiState.value.preferences.hasCompletedTutorial) {
            scope.launch {
                saveRepo.savePreferences(uiState.value.preferences.copy(hasCompletedTutorial = true))
            }
        }
    }

    fun exportPdf(context: Context) {
        val slot = uiState.value.activeSlot ?: return
        val res = ReportPdfGenerator.exportReport(context, slot, marketRepo)
        uiState.update { it.copy(pdfResult = res) }
        cue(SoundCue.CELEBRATION)
        notifier.onPdfSaved(res)
    }

    suspend fun syncLiveQuietly() {
        uiState.update { it.copy(isSyncingLive = true) }
        val updated = runCatching { marketRepo.syncRecentLiveQuotes() }.getOrDefault(0)
        uiState.update {
            it.copy(
                isSyncingLive = false,
                liveSyncVersion = if (updated > 0) it.liveSyncVersion + 1 else it.liveSyncVersion
            )
        }
    }
}

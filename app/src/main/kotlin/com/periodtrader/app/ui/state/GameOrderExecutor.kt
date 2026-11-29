package com.periodtrader.app.ui.state

import com.periodtrader.app.audio.SoundCue
import com.periodtrader.app.data.IronmanSaveRepository
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.domain.engine.OrderEstimatorEngine
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.domain.model.displayShortLabel
import com.periodtrader.app.notifications.PeriodTraderNotifier
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Handles order bottom-sheet calculations, simultaneous order queuing, and turn commits. */
internal class GameOrderExecutor(
    private val uiState: MutableStateFlow<GameUiState>,
    private val marketRepo: MarketDataRepository,
    private val saveRepo: IronmanSaveRepository,
    private val scope: CoroutineScope,
    private val clockMillis: () -> Long,
    private val isRealtimeLocked: (SaveSlotState) -> Boolean,
    private val notifier: PeriodTraderNotifier,
    private val playCue: (SoundCue) -> Unit,
    private val syncLive: suspend () -> Unit
) {
    fun openOrderSheet(spec: InstrumentSpec, action: OrderAction) {
        val slot = uiState.value.activeSlot ?: return
        val sheet = OrderSheetCalculator.openForAction(slot, spec, action, marketRepo)
        uiState.update { it.copy(orderSheet = sheet) }
    }

    fun openEditOrder(orderId: String) {
        val slot = uiState.value.activeSlot ?: return
        val ord = slot.queuedOrders.firstOrNull { it.id == orderId }
        val spec = ord?.let { marketRepo.getSpec(it.instrumentId) } ?: return
        val sheet = OrderSheetCalculator.recalculate(slot, spec, ord.action, ord.quantity, ord.leverage, marketRepo)
        uiState.update {
            it.copy(selectedBattlefield = spec.assetClass, selectedInstrumentId = spec.id, orderSheet = sheet)
        }
    }

    fun updateDraftQty(newQty: Double) {
        val slot = uiState.value.activeSlot ?: return
        val draft = uiState.value.orderSheet ?: return
        val step = OrderSheetCalculator.minLotFor(draft.spec)
        val maxHeld = if (draft.action == OrderAction.SELL_HOLDING) {
            slot.positions[draft.spec.id]?.quantity ?: Double.MAX_VALUE
        } else {
            Double.MAX_VALUE
        }
        val clamped = max(step, min(maxHeld, newQty))
        val sheet = OrderSheetCalculator.recalculate(
            slot,
            draft.spec,
            draft.action,
            clamped,
            draft.leverage,
            marketRepo
        )
        uiState.update { it.copy(orderSheet = sheet) }
    }

    fun applyRatioPreset(fraction: Double) {
        val slot = uiState.value.activeSlot ?: return
        val draft = uiState.value.orderSheet ?: return
        val sheet = OrderSheetCalculator.applyRatio(slot, draft, fraction, marketRepo)
        uiState.update { it.copy(orderSheet = sheet) }
    }

    fun updateOrderLeverage(leverage: Double) {
        val slot = uiState.value.activeSlot ?: return
        val draft = uiState.value.orderSheet ?: return
        val sheet = OrderSheetCalculator.recalculate(
            slot,
            draft.spec,
            draft.action,
            draft.quantity,
            leverage,
            marketRepo
        )
        uiState.update { it.copy(orderSheet = sheet) }
    }

    fun commitOrderToQueue() {
        val slot = uiState.value.activeSlot ?: return
        val draft = uiState.value.orderSheet ?: return
        val updated = OrderEstimatorEngine.addOrReplaceQueuedOrder(
            slot,
            draft.spec,
            draft.action,
            draft.quantity,
            draft.leverage,
            marketRepo
        ).copy(updatedAtEpochMs = clockMillis())
        uiState.update {
            it.copy(
                activeSlot = updated,
                orderSheet = null,
                statusBannerMessage = "${draft.spec.displayShortLabel()} を同時発注キューへ予約しました"
            )
        }
        playCue(SoundCue.QUEUE_ORDER)
        scope.launch { saveRepo.saveSlot(updated) }
    }

    fun removeQueueItem(orderId: String) {
        val slot = uiState.value.activeSlot ?: return
        val updated = TradingSimulationEngine.removeQueuedOrder(slot, orderId).copy(updatedAtEpochMs = clockMillis())
        uiState.update { it.copy(activeSlot = updated) }
        playCue(SoundCue.TAP)
        scope.launch { saveRepo.saveSlot(updated) }
    }

    fun advanceTurnCommit(onResult: (Boolean, Boolean) -> Unit) {
        val slot = uiState.value.activeSlot ?: return
        if (slot.remainingBuyingPowerAfterQueue() < 0.0 || isRealtimeLocked(slot)) return
        scope.launch {
            if (slot.config.timeMode == TimeProgressionMode.REALTIME_SYNC && slot.nextRealUnlockEpochMs == null) {
                executeRealtimeInitialWait(slot, onResult)
            } else {
                executeTurnAdvance(slot, onResult)
            }
        }
    }

    private suspend fun executeRealtimeInitialWait(slot: SaveSlotState, onResult: (Boolean, Boolean) -> Unit) {
        val heldState = TradingSimulationEngine.advanceTurn(slot, marketRepo, clockMillis())
        saveRepo.saveSlot(heldState)
        val totalEq = TradingSimulationEngine.computeTotalEquityJpy(
            heldState,
            LocalDate.parse(heldState.currentDateIso),
            marketRepo
        )
        uiState.update {
            it.copy(
                activeSlot = heldState,
                showCommitConfirmDialog = false,
                pdfResult = null,
                statusBannerMessage = "初期注文を約定し、リアルタイム待機（${slot.config.interval.labelJa}）を開始しました"
            )
        }
        playCue(SoundCue.QUEUE_ORDER)
        notifier.onRealtimeWaitStarted(heldState, totalEq)
        onResult(false, false)
    }

    private suspend fun executeTurnAdvance(slot: SaveSlotState, onResult: (Boolean, Boolean) -> Unit) {
        var canProceed = true
        if (slot.config.timeMode == TimeProgressionMode.REALTIME_SYNC) {
            syncLive()
            val curDate = LocalDate.parse(slot.currentDateIso)
            val targetEnd = TradingSimulationEngine.findNearestPriorBusinessDate(
                LocalDate.parse(slot.nextTurnDateIso),
                marketRepo
            ) ?: curDate
            if (!targetEnd.isAfter(curDate)) {
                uiState.update {
                    it.copy(
                        showCommitConfirmDialog = false,
                        statusBannerMessage = "最新市場データが未反映のため進行を保留しました（通信状態をご確認ください）"
                    )
                }
                playCue(SoundCue.ALERT)
                canProceed = false
            }
        }
        if (canProceed) {
            val next = TradingSimulationEngine.advanceTurn(slot, marketRepo, clockMillis())
            saveRepo.saveSlot(next)
            val focus = next.positions.keys.firstOrNull() ?: next.trades.lastOrNull()?.instrumentId ?: "SPY"
            uiState.update {
                it.copy(
                    activeSlot = next,
                    showCommitConfirmDialog = false,
                    revealInstrumentId = focus,
                    pdfResult = null,
                    statusBannerMessage = null
                )
            }
            playCue(resolveAdvanceSoundCue(next))
            onResult(true, next.isCompleted)
        }
    }

    private fun resolveAdvanceSoundCue(next: SaveSlotState): SoundCue {
        val lastSnap = next.history.lastOrNull()
        val hadStopOut = lastSnap != null &&
            next.trades.any {
                it.turn == lastSnap.turn && it.action == OrderAction.STOP_OUT
            }
        return when {
            hadStopOut -> SoundCue.ALERT
            next.isCompleted && (lastSnap?.endingEquityJpy ?: 0.0) >= next.cumulativePrincipalJpy ->
                SoundCue.CELEBRATION
            (lastSnap?.pureReturnJpy ?: 0.0) >= 0.0 -> SoundCue.PROFIT_CHIME
            else -> SoundCue.LOSS_PULSE
        }
    }
}

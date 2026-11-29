package com.periodtrader.app.ui.state

import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.domain.engine.OrderEstimatorEngine
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.ScenarioPreset
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.domain.model.TradingRuleMode
import java.time.LocalDate
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

internal object SetupDraftReducer {
    private const val CAPITAL_MIN = 100_000.0
    private const val CAPITAL_MAX = 100_000_000.0
    private const val REPLAY_TEN_YEARS = 10L
    private const val DATE_YM_LEN = 7

    fun reduce(draft: GameSetupConfig, action: GameAction): GameSetupConfig = when (action) {
        is GameAction.SelectTimeMode -> applyTimeMode(draft, action.mode)
        is GameAction.SelectScenario -> applyScenario(draft, action)
        is GameAction.UpdateCustomDateRange -> applyCustomRange(draft, action.startIso, action.endIso)
        is GameAction.SelectInterval -> draft.copy(
            interval = action.interval,
            surplusSteps = rescaleDefaultStepsForInterval(draft.surplusSteps, action.interval)
        )
        is GameAction.SelectRuleMode -> draft.copy(
            ruleMode = action.rule,
            leverageEnabled = if (action.rule == TradingRuleMode.MARGIN_FX_FULL) draft.leverageEnabled else false
        )
        is GameAction.SetLeverageEnabled -> draft.copy(
            leverageEnabled = draft.ruleMode == TradingRuleMode.MARGIN_FX_FULL && action.enabled
        )
        else -> reduceCapitalOrStep(draft, action)
    }

    private fun applyScenario(draft: GameSetupConfig, action: GameAction.SelectScenario): GameSetupConfig = draft.copy(
        timeMode = TimeProgressionMode.HISTORICAL_REPLAY,
        scenarioPreset = action.preset,
        scenarioTitle = action.preset.labelJa,
        startDateIso = action.preset.defaultStartDate,
        endDateIso = action.preset.defaultEndDate
    )

    private fun reduceCapitalOrStep(draft: GameSetupConfig, action: GameAction): GameSetupConfig = when (action) {
        is GameAction.UpdateInitialCapital -> draft.copy(
            initialCapitalJpy = action.amountJpy.coerceIn(CAPITAL_MIN, CAPITAL_MAX)
        )
        is GameAction.SetSurplusEnabled -> draft.copy(surplusPlanEnabled = action.enabled)
        is GameAction.SaveSurplusStep -> {
            val list = draft.surplusSteps.toMutableList()
            val idx = list.indexOfFirst { it.id == action.step.id }
            if (idx >= 0) list[idx] = action.step else list.add(action.step)
            draft.copy(surplusSteps = list, surplusPlanEnabled = true)
        }
        is GameAction.DeleteSurplusStep -> draft.copy(
            surplusSteps = draft.surplusSteps.filterNot { it.id == action.stepId }
        )
        else -> draft
    }

    private fun applyTimeMode(draft: GameSetupConfig, mode: TimeProgressionMode): GameSetupConfig =
        if (mode == TimeProgressionMode.REALTIME_SYNC) {
            val today = LocalDate.now()
            draft.copy(
                timeMode = mode,
                scenarioPreset = ScenarioPreset.REALTIME,
                scenarioTitle = "リアルタイム実戦",
                startDateIso = today.toString(),
                endDateIso = today.plusYears(REPLAY_TEN_YEARS).toString()
            )
        } else {
            val preset = if (draft.scenarioPreset == ScenarioPreset.REALTIME) {
                ScenarioPreset.COVID_AI_2020
            } else {
                draft.scenarioPreset
            }
            draft.copy(
                timeMode = mode,
                scenarioPreset = preset,
                scenarioTitle = preset.labelJa,
                startDateIso = preset.defaultStartDate,
                endDateIso = preset.defaultEndDate
            )
        }

    private fun applyCustomRange(draft: GameSetupConfig, startIso: String, endIso: String): GameSetupConfig {
        val s = runCatching { LocalDate.parse(startIso) }.getOrNull()
        val e = runCatching { LocalDate.parse(endIso) }.getOrNull()
        return if (s != null && e != null && e.isAfter(s)) {
            draft.copy(
                scenarioPreset = ScenarioPreset.CUSTOM,
                scenarioTitle = "自由指定 (${startIso.take(DATE_YM_LEN)}〜)",
                startDateIso = s.toString(),
                endDateIso = e.toString()
            )
        } else {
            draft
        }
    }
}

internal object OrderSheetCalculator {
    private const val FX_MIN_QTY = 1000.0
    private const val STOCK_MIN_QTY = 1.0
    private const val PERCENT_QUARTER = 0.25
    private const val FEE_BUFFER_RATE = 0.995
    private const val MAX_FEE_STEP_DOWN = 4

    fun minLotFor(spec: InstrumentSpec): Double = if (spec.assetClass == AssetClass.FX) FX_MIN_QTY else STOCK_MIN_QTY

    fun openForAction(
        slot: SaveSlotState,
        spec: InstrumentSpec,
        action: OrderAction,
        marketRepo: MarketDataRepository
    ): OrderSheetDraft {
        val existing = slot.positions[spec.id]
        val existingOrder = slot.queuedOrders.firstOrNull { it.instrumentId == spec.id && it.action == action }
        val maxLev = OrderEstimatorEngine.maxAllowedLeverage(slot.config, spec)
        val initLev = (
            existingOrder?.leverage
                ?: if (maxLev > 1.0 && action != OrderAction.SELL_HOLDING) min(2.0, maxLev) else 1.0
            )
            .coerceIn(1.0, maxLev)
        val initQty = when {
            existingOrder != null -> existingOrder.quantity
            action == OrderAction.SELL_HOLDING -> existing?.quantity ?: minLotFor(spec)
            else -> defaultQuarterQty(slot, spec, action, initLev, marketRepo)
        }
        val initRatio = if (existingOrder == null && action != OrderAction.SELL_HOLDING) {
            GameViewModel.RATIO_25
        } else {
            null
        }
        return recalculate(slot, spec, action, initQty, initLev, marketRepo, initRatio)
    }

    fun applyRatio(
        slot: SaveSlotState,
        draft: OrderSheetDraft,
        fraction: Double,
        marketRepo: MarketDataRepository
    ): OrderSheetDraft {
        val step = minLotFor(draft.spec)
        var nextQty = if (draft.action == OrderAction.SELL_HOLDING) {
            val held = slot.positions[draft.spec.id]?.quantity ?: 0.0
            max(step, floor((held * fraction) / step) * step)
        } else {
            val avail = availableBuyingPower(slot, draft.spec, draft.action, marketRepo) * fraction * FEE_BUFFER_RATE
            val date = LocalDate.parse(slot.currentDateIso)
            val unitJpy = max(1.0, TradingSimulationEngine.nativePriceToJpy(draft.spec.id, date, marketRepo))
            max(step, floor((avail * draft.leverage) / unitJpy / step) * step)
        }
        if (draft.action != OrderAction.SELL_HOLDING) {
            var guard = 0
            while (nextQty > step && guard < MAX_FEE_STEP_DOWN) {
                val testDraft =
                    recalculate(slot, draft.spec, draft.action, nextQty, draft.leverage, marketRepo, fraction)
                if (testDraft.postOrderRemainingCashJpy >= 0.0) return testDraft
                nextQty -= step
                guard++
            }
        }
        return recalculate(slot, draft.spec, draft.action, nextQty, draft.leverage, marketRepo, fraction)
    }

    fun recalculate(
        slot: SaveSlotState,
        spec: InstrumentSpec,
        action: OrderAction,
        qty: Double,
        lev: Double,
        marketRepo: MarketDataRepository,
        selectedRatio: Double? = null
    ): OrderSheetDraft {
        val maxLev = OrderEstimatorEngine.maxAllowedLeverage(slot.config, spec)
        val clampedLev = lev.coerceIn(1.0, maxLev)
        val est = OrderEstimatorEngine.estimateOrder(slot, spec, action, qty, clampedLev, marketRepo)
        val otherRes = slot.queuedOrders.filterNot { it.instrumentId == spec.id }
            .sumOf { it.estimatedMarginRequiredJpy + it.estimatedFeeJpy }
        val cost = if (action == OrderAction.SELL_HOLDING) est.estimatedFeeJpy else est.netCashDeltaRequiredJpy
        return OrderSheetDraft(
            spec = spec,
            action = action,
            quantity = qty,
            leverage = clampedLev,
            estimate = est,
            postOrderRemainingCashJpy = slot.cashJpy - otherRes - cost,
            selectedRatioFraction = selectedRatio
        )
    }

    private fun availableBuyingPower(
        slot: SaveSlotState,
        spec: InstrumentSpec,
        action: OrderAction,
        marketRepo: MarketDataRepository
    ): Double {
        val otherRes = slot.queuedOrders.filterNot { it.instrumentId == spec.id }
            .sumOf { it.estimatedMarginRequiredJpy + it.estimatedFeeJpy }
        val base = slot.cashJpy - otherRes
        if (action != OrderAction.DOTEN_REVERSE) return max(0.0, base)
        val closeEst = OrderEstimatorEngine.estimateOrder(slot, spec, action, 0.0, 1.0, marketRepo)
        return max(0.0, base + closeEst.closeProceedsJpy)
    }

    private fun defaultQuarterQty(
        slot: SaveSlotState,
        spec: InstrumentSpec,
        action: OrderAction,
        lev: Double,
        marketRepo: MarketDataRepository
    ): Double {
        val date = LocalDate.parse(slot.currentDateIso)
        val unitJpy = max(1.0, TradingSimulationEngine.nativePriceToJpy(spec.id, date, marketRepo))
        val avail = availableBuyingPower(slot, spec, action, marketRepo) * PERCENT_QUARTER * FEE_BUFFER_RATE * lev
        val step = minLotFor(spec)
        return max(step, floor(avail / unitJpy / step) * step)
    }
}

internal object SetupForecastCalculator {
    private const val MAX_SAFETY_TURNS = 400

    fun estimateTurnCount(config: GameSetupConfig): Int {
        val start = runCatching { LocalDate.parse(config.startDateIso) }.getOrNull()
        val end = runCatching { LocalDate.parse(config.endDateIso) }.getOrNull()
        var turns = 0
        if (start != null && end != null && end.isAfter(start)) {
            var cursor: LocalDate = start
            while (cursor.isBefore(end) && turns < MAX_SAFETY_TURNS) {
                cursor = TradingSimulationEngine.computeNextTargetDate(cursor, config)
                turns++
            }
        }
        return turns
    }

    fun forecastTotalPrincipalJpy(config: GameSetupConfig): Double {
        val turns = estimateTurnCount(config)
        if (!config.surplusPlanEnabled || turns <= 0) return config.initialCapitalJpy
        var total = config.initialCapitalJpy
        for (turn in 1..turns) {
            total += TradingSimulationEngine.calculateDepositForTurn(config, turn)
        }
        return total
    }
}

package com.periodtrader.app.domain.engine

import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.PositionLot
import com.periodtrader.app.domain.model.QuarterlyCommentary
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TurnSnapshot
import com.periodtrader.app.domain.model.YieldCurvePoint
import java.time.LocalDate
import kotlin.math.max

/** Unified market snapshot lookup contract used by the simulation engine. */
interface MarketDataLookup {
    fun getSpec(instrumentId: String): InstrumentSpec?
    fun getAllSpecs(): List<InstrumentSpec>
    fun getBarOnOrBefore(instrumentId: String, date: LocalDate): DailyBar?
    fun getDividendsBetween(instrumentId: String, fromExclusive: LocalDate, toInclusive: LocalDate): Double
    fun getJgbCurveOnOrBefore(date: LocalDate): YieldCurvePoint?
    fun getUsTreasuryCurveOnOrBefore(date: LocalDate): YieldCurvePoint?
    fun getUsdJpyRateOnOrBefore(date: LocalDate): Double
    fun getQuarterlyCommentary(quarterKey: String): QuarterlyCommentary?
}

/** Pre-order estimation breakdown shown inside the inline order sheet before adding to queue. */
data class OrderEstimate(
    val grossJpy: Double,
    val marginRequiredJpy: Double,
    val estimatedFeeJpy: Double,
    val netCashDeltaRequiredJpy: Double,
    val entersLeverageTerritory: Boolean,
    val liquidationPriceNative: Double?,
    val estimatedDailySwapJpy: Double,
    val maintenanceMarginPct: Double? = null,
    val closeProceedsJpy: Double = 0.0
)

enum class RankGrade(val label: String) {
    S("S"),
    A("A"),
    B("B"),
    C("C"),
    D("D")
}

/** Public facade coordinating portfolio creation, quoting, estimation, and irreversible turn commits. */
object TradingSimulationEngine {
    const val TAX_RATE_JAPAN = 0.20315
    const val MAX_STOCK_LEVERAGE = 3.3
    const val MAX_FX_LEVERAGE = 25.0
    private const val RANK_S_THRESHOLD = 0.35
    private const val RANK_A_THRESHOLD = 0.15
    private const val RANK_B_THRESHOLD = 0.0
    private const val RANK_C_THRESHOLD = -0.10
    private const val MONTHS_PER_QUARTER = 3L
    private const val MS_PER_DAY = 86_400_000L

    fun createNewSaveSlot(
        slotIndex: Int,
        config: GameSetupConfig,
        lookup: MarketDataLookup,
        nowMillis: Long
    ): SaveSlotState {
        val rawStart = LocalDate.parse(config.startDateIso)
        val tradeDate = findNearestPriorBusinessDate(rawStart, lookup) ?: rawStart
        val spyStartJpy = nativePriceToJpy("SPY", tradeDate, lookup)
        val units = if (spyStartJpy > 0.0) config.initialCapitalJpy / spyStartJpy else 0.0
        val initSnap = TurnSnapshot(
            turn = 0,
            prevDateIso = tradeDate.toString(),
            dateIso = tradeDate.toString(),
            startingEquityJpy = config.initialCapitalJpy,
            endingEquityJpy = config.initialCapitalJpy,
            cumulativePrincipalJpy = config.initialCapitalJpy,
            dcaBenchmarkEquityJpy = config.initialCapitalJpy,
            lumpSumBenchmarkEquityJpy = config.initialCapitalJpy,
            pureReturnJpy = 0.0,
            depositJpy = 0.0,
            capitalGainDeltaJpy = 0.0,
            incomeDeltaJpy = 0.0,
            swapDeltaJpy = 0.0,
            feeDeltaJpy = 0.0,
            taxDeltaJpy = 0.0,
            endingCashJpy = config.initialCapitalJpy
        )
        return SaveSlotState(
            slotIndex = slotIndex,
            title = config.scenarioTitle,
            updatedAtEpochMs = nowMillis,
            config = config.copy(startDateIso = tradeDate.toString()),
            currentTurn = 1,
            currentDateIso = tradeDate.toString(),
            nextTurnDateIso = computeNextTargetDate(tradeDate, config).toString(),
            nextRealUnlockEpochMs = null,
            cashJpy = config.initialCapitalJpy,
            cumulativePrincipalJpy = config.initialCapitalJpy,
            dcaSharesSpy = units,
            lumpSumUnitsSpy = units,
            history = listOf(initSnap),
            athEquityJpy = config.initialCapitalJpy
        )
    }

    fun findNearestPriorBusinessDate(targetDate: LocalDate, lookup: MarketDataLookup): LocalDate? =
        lookup.getBarOnOrBefore("SPY", targetDate)?.date ?: lookup.getBarOnOrBefore("USDJPY", targetDate)?.date

    fun computeNextTargetDate(currentDate: LocalDate, config: GameSetupConfig): LocalDate =
        when (config.interval.name) {
            "TWO_WEEKS" -> currentDate.plusWeeks(2)
            "ONE_MONTH" -> currentDate.plusMonths(1)
            else -> currentDate.plusMonths(MONTHS_PER_QUARTER)
        }

    fun getQuoteNative(spec: InstrumentSpec, date: LocalDate, lookup: MarketDataLookup): Double =
        if (spec.assetClass == AssetClass.BOND) {
            val curve = if (spec.yieldCurveSource == "JGB") {
                lookup.getJgbCurveOnOrBefore(date)
            } else {
                lookup.getUsTreasuryCurveOnOrBefore(date)
            }
            BondPricingEngine.priceBond(spec, date, curve).dirtyPricePerFaceUnit
        } else {
            lookup.getBarOnOrBefore(spec.id, date)?.close ?: 0.0
        }

    fun nativePriceToJpy(instrumentId: String, date: LocalDate, lookup: MarketDataLookup): Double {
        val spec = lookup.getSpec(instrumentId) ?: return 0.0
        return OrderEstimatorEngine.unitValueJpy(spec, getQuoteNative(spec, date, lookup), date, lookup)
    }

    fun removeQueuedOrder(state: SaveSlotState, orderId: String): SaveSlotState =
        state.copy(queuedOrders = state.queuedOrders.filterNot { it.id == orderId })

    fun advanceTurn(state: SaveSlotState, lookup: MarketDataLookup, nowMillis: Long): SaveSlotState =
        if (state.config.timeMode.name == "REALTIME_SYNC" && state.nextRealUnlockEpochMs == null) {
            TurnExecutionProcessor.startRealtimeInitialHold(state, lookup, nowMillis)
        } else {
            TurnExecutionProcessor.advanceTurn(state, lookup, nowMillis)
        }

    fun calculateDepositForTurn(config: GameSetupConfig, turn: Int): Double {
        if (!config.surplusPlanEnabled) return 0.0
        return config.surplusSteps.sumOf { step ->
            if (step.isOneTimeBonus) {
                if (step.targetTurn == turn) step.monthlyAmountJpy else 0.0
            } else if (turn in step.fromTurn..(step.toTurn ?: Int.MAX_VALUE)) {
                step.monthlyAmountJpy * config.interval.approxMonths
            } else {
                0.0
            }
        }
    }

    fun computePositionMarketValueJpy(lot: PositionLot, date: LocalDate, lookup: MarketDataLookup): Double {
        val spec = lookup.getSpec(lot.instrumentId)
        val out = if (spec == null) {
            lot.marginPostedJpy
        } else {
            val currentUnitJpy = nativePriceToJpy(spec.id, date, lookup)
            if (!lot.isLeveraged && !lot.isShort) {
                lot.quantity * currentUnitJpy
            } else {
                val entryUnitJpy = OrderEstimatorEngine.unitValueJpyForEntry(
                    spec,
                    lot.avgEntryPriceNative,
                    lot.avgEntryFxRate
                )
                val unreal = if (lot.isShort) {
                    (entryUnitJpy - currentUnitJpy) * lot.quantity
                } else {
                    (currentUnitJpy - entryUnitJpy) * lot.quantity
                }
                max(0.0, lot.marginPostedJpy + unreal)
            }
        }
        return out
    }

    fun computeTotalEquityJpy(state: SaveSlotState, date: LocalDate, lookup: MarketDataLookup): Double =
        state.cashJpy + state.positions.values.sumOf { computePositionMarketValueJpy(it, date, lookup) }

    fun computeRank(state: SaveSlotState, date: LocalDate, lookup: MarketDataLookup): RankGrade {
        val eq = computeTotalEquityJpy(state, date, lookup)
        val roi = (eq - state.cumulativePrincipalJpy) / max(1.0, state.cumulativePrincipalJpy)
        return when {
            roi >= RANK_S_THRESHOLD -> RankGrade.S
            roi >= RANK_A_THRESHOLD -> RankGrade.A
            roi >= RANK_B_THRESHOLD -> RankGrade.B
            roi >= RANK_C_THRESHOLD -> RankGrade.C
            else -> RankGrade.D
        }
    }
}

package com.periodtrader.app.domain.engine

import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.PositionLot
import com.periodtrader.app.domain.model.QueuedOrder
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TradeExecutionRecord
import com.periodtrader.app.domain.model.TurnSnapshot
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private object TurnConst {
    const val CLOSE_EPSILON = 0.0001
    const val STREAK_THRESHOLD_3 = 3
    const val STREAK_THRESHOLD_5 = 5
    const val MULTI_CLASS_COUNT = 3
    const val MONTHS_PER_QUARTER = 3
    const val MS_PER_DAY = 86_400_000L
    const val FX_MIN_LOT = 1000.0
    const val STOCK_MIN_LOT = 1.0
    const val PRIORITY_SELL = 0
    const val PRIORITY_DOTEN = 1
    const val PRIORITY_OPEN = 2
}

internal class MutableTurnLedger(state: SaveSlotState) {
    var cashJpy: Double = state.cashJpy
    val positions: MutableMap<String, PositionLot> = state.positions.toMutableMap()
    val newTrades: MutableList<TradeExecutionRecord> = state.trades.toMutableList()
    var feesJpy: Double = 0.0
    var realizedGainJpy: Double = 0.0
    var incomeJpy: Double = 0.0
    var swapJpy: Double = 0.0
    var taxJpy: Double = 0.0
}

/** Handles turn settlement: queued executions, carry/dividends/coupons, stop-outs, deposits, and benchmarks. */
internal object TurnExecutionProcessor {
    fun advanceTurn(state: SaveSlotState, lookup: MarketDataLookup, nowMillis: Long): SaveSlotState {
        val currentDate = LocalDate.parse(state.currentDateIso)
        val rawEnd = LocalDate.parse(state.nextTurnDateIso)
        val endDate = TradingSimulationEngine.findNearestPriorBusinessDate(rawEnd, lookup) ?: rawEnd
        val turnDays = max(1L, ChronoUnit.DAYS.between(currentDate, endDate))
        val preEquity = TradingSimulationEngine.computeTotalEquityJpy(state, currentDate, lookup)
        val ledger = MutableTurnLedger(state)

        executeQueuedOrders(state.currentTurn, currentDate, state.queuedOrders, lookup, ledger)
        PeriodCarrySettler.settleHoldingsOverPeriod(state.currentTurn, currentDate, endDate, turnDays, lookup, ledger)
        PeriodCarrySettler.checkMarginStopOuts(state.currentTurn, endDate, lookup, ledger)

        val deposit = TradingSimulationEngine.calculateDepositForTurn(state.config, state.currentTurn)
        ledger.cashJpy += deposit
        val newPrincipal = state.cumulativePrincipalJpy + deposit
        val spyEndJpy = max(1.0, TradingSimulationEngine.nativePriceToJpy("SPY", endDate, lookup))
        val newDcaShares = state.dcaSharesSpy + if (deposit > 0.0) deposit / spyEndJpy else 0.0
        val updatedState = state.copy(
            cashJpy = ledger.cashJpy,
            positions = ledger.positions,
            cumulativePrincipalJpy = newPrincipal
        )
        val postEq = TradingSimulationEngine.computeTotalEquityJpy(updatedState, endDate, lookup)
        val addedPrincipal = newPrincipal - state.config.initialCapitalJpy
        val snapshot = buildSnapshot(
            state = state,
            currentDate = currentDate,
            endDate = endDate,
            preEq = preEquity,
            postEq = postEq,
            deposit = deposit,
            newPrincipal = newPrincipal,
            dcaEq = newDcaShares * spyEndJpy,
            lumpEq = state.lumpSumUnitsSpy * spyEndJpy + addedPrincipal,
            ledger = ledger,
            lookup = lookup
        )
        return finalizeAdvanceCopy(state, updatedState, endDate, newDcaShares, postEq, snapshot, ledger, nowMillis)
    }

    fun startRealtimeInitialHold(state: SaveSlotState, lookup: MarketDataLookup, nowMillis: Long): SaveSlotState {
        val tradeDate = LocalDate.parse(state.currentDateIso)
        val ledger = MutableTurnLedger(state)
        executeQueuedOrders(state.currentTurn, tradeDate, state.queuedOrders, lookup, ledger)
        val unlockMs = nowMillis + state.config.interval.daysPerTurn * TurnConst.MS_PER_DAY
        return state.copy(
            updatedAtEpochMs = nowMillis,
            nextRealUnlockEpochMs = unlockMs,
            cashJpy = ledger.cashJpy,
            positions = ledger.positions,
            queuedOrders = emptyList(),
            trades = ledger.newTrades,
            totalRealizedGainJpy = state.totalRealizedGainJpy + ledger.realizedGainJpy,
            totalFeeJpy = state.totalFeeJpy + ledger.feesJpy,
            totalTaxJpy = state.totalTaxJpy + ledger.taxJpy
        )
    }

    private fun executeQueuedOrders(
        turn: Int,
        tradeDate: LocalDate,
        queued: List<QueuedOrder>,
        lookup: MarketDataLookup,
        ledger: MutableTurnLedger
    ) {
        queued
            .sortedBy {
                when (it.action) {
                    OrderAction.SELL_HOLDING -> TurnConst.PRIORITY_SELL
                    OrderAction.DOTEN_REVERSE -> TurnConst.PRIORITY_DOTEN
                    else -> TurnConst.PRIORITY_OPEN
                }
            }
            .forEach { order -> executeOrder(turn, tradeDate, order, lookup, ledger) }
    }

    private fun finalizeAdvanceCopy(
        prevState: SaveSlotState,
        updatedState: SaveSlotState,
        endDate: LocalDate,
        newDcaShares: Double,
        postEq: Double,
        snapshot: TurnSnapshot,
        ledger: MutableTurnLedger,
        nowMillis: Long
    ): SaveSlotState {
        val winStreak = if (snapshot.pureReturnJpy > 0.0) prevState.winStreak + 1 else 0
        val nextAfter = TradingSimulationEngine.computeNextTargetDate(endDate, prevState.config)
        val isDone = prevState.config.timeMode.name == "HISTORICAL_REPLAY" &&
            !endDate.isBefore(LocalDate.parse(prevState.config.endDateIso))
        return updatedState.copy(
            updatedAtEpochMs = nowMillis,
            currentTurn = prevState.currentTurn + 1,
            currentDateIso = endDate.toString(),
            nextTurnDateIso = nextAfter.toString(),
            nextRealUnlockEpochMs = if (prevState.config.timeMode.name == "REALTIME_SYNC") {
                nowMillis + prevState.config.interval.daysPerTurn * TurnConst.MS_PER_DAY
            } else {
                null
            },
            dcaSharesSpy = newDcaShares,
            queuedOrders = emptyList(),
            history = prevState.history + snapshot,
            trades = ledger.newTrades,
            totalRealizedGainJpy = prevState.totalRealizedGainJpy + ledger.realizedGainJpy,
            totalIncomeJpy = prevState.totalIncomeJpy + ledger.incomeJpy,
            totalSwapJpy = prevState.totalSwapJpy + ledger.swapJpy,
            totalFeeJpy = prevState.totalFeeJpy + ledger.feesJpy,
            totalTaxJpy = prevState.totalTaxJpy + ledger.taxJpy,
            winStreak = winStreak,
            athEquityJpy = max(prevState.athEquityJpy, postEq),
            unlockedAchievements = (prevState.unlockedAchievements + snapshot.newlyUnlockedAchievements).distinct(),
            isCompleted = isDone
        )
    }

    private fun executeOrder(
        turn: Int,
        tradeDate: LocalDate,
        order: QueuedOrder,
        lookup: MarketDataLookup,
        ledger: MutableTurnLedger
    ) {
        val spec = lookup.getSpec(order.instrumentId) ?: return
        val priceNative = TradingSimulationEngine.getQuoteNative(spec, tradeDate, lookup)
        if (priceNative <= 0.0) return
        val unitJpy = OrderEstimatorEngine.unitValueJpy(spec, priceNative, tradeDate, lookup)
        val fx = OrderEstimatorEngine.fxRateToJpy(spec.currency, tradeDate, lookup)
        val grossJpy = order.quantity * unitJpy
        val fee = OrderEstimatorEngine.calculateFeeJpy(spec, grossJpy, order.quantity)

        when (order.action) {
            OrderAction.BUY -> applyBuy(turn, tradeDate, spec, order, priceNative, fx, grossJpy, fee, ledger)
            OrderAction.SELL_HOLDING -> applySell(turn, tradeDate, spec, order, priceNative, fx, unitJpy, fee, ledger)
            OrderAction.SHORT_SELL -> applyShort(turn, tradeDate, spec, order, priceNative, fx, grossJpy, fee, ledger)
            OrderAction.DOTEN_REVERSE -> applyDoten(
                turn,
                tradeDate,
                spec,
                order,
                priceNative,
                fx,
                unitJpy,
                grossJpy,
                fee,
                ledger
            )
            OrderAction.STOP_OUT, OrderAction.BOND_REDEMPTION -> Unit
        }
    }

    private fun applyBuy(
        turn: Int,
        date: LocalDate,
        spec: InstrumentSpec,
        order: QueuedOrder,
        priceNative: Double,
        fx: Double,
        grossJpy: Double,
        fee: Double,
        ledger: MutableTurnLedger
    ) {
        val existing = ledger.positions[spec.id]
        val addedMargin = if (order.leverage > 1.0) grossJpy / order.leverage else grossJpy
        if (ledger.cashJpy < addedMargin + fee) return

        ledger.cashJpy -= (addedMargin + fee)
        ledger.feesJpy += fee
        val prevLot = existing?.takeIf { !it.isShort && it.quantity > 0.0 }
        val prevLongQty = prevLot?.quantity ?: 0.0
        val newQty = prevLongQty + order.quantity
        val avgEntry = if (prevLot != null) {
            (prevLot.avgEntryPriceNative * prevLongQty + priceNative * order.quantity) / newQty
        } else {
            priceNative
        }
        val avgFx = if (prevLot != null && avgEntry > 0.0) {
            val prevTotal = prevLot.avgEntryPriceNative * prevLot.avgEntryFxRate * prevLongQty
            val addTotal = priceNative * fx * order.quantity
            (prevTotal + addTotal) / (newQty * avgEntry)
        } else {
            fx
        }
        ledger.positions[spec.id] = PositionLot(
            instrumentId = spec.id,
            instrumentNameJa = spec.nameJa,
            ticker = spec.ticker,
            assetClass = spec.assetClass,
            currency = spec.currency,
            quantity = newQty,
            isShort = false,
            avgEntryPriceNative = avgEntry,
            avgEntryFxRate = avgFx,
            marginPostedJpy = (existing?.marginPostedJpy ?: 0.0) + addedMargin,
            leverageUsed = max(existing?.leverageUsed ?: 1.0, order.leverage),
            isLeveraged = (existing?.isLeveraged == true) || order.leverage > 1.0
        )
        recordTrade(
            ledger,
            turn,
            date,
            spec,
            OrderAction.BUY,
            order.quantity,
            priceNative,
            fx,
            grossJpy,
            fee,
            0.0,
            0.0,
            order.leverage
        )
    }

    private fun applySell(
        turn: Int,
        date: LocalDate,
        spec: InstrumentSpec,
        order: QueuedOrder,
        priceNative: Double,
        fx: Double,
        exitUnitJpy: Double,
        fee: Double,
        ledger: MutableTurnLedger
    ) {
        val existing = ledger.positions[spec.id] ?: return
        if (existing.quantity <= 0.0) return
        val closeQty = min(existing.quantity, order.quantity)
        val fraction = closeQty / existing.quantity
        val entryUnitJpy = OrderEstimatorEngine.unitValueJpyForEntry(
            spec,
            existing.avgEntryPriceNative,
            existing.avgEntryFxRate
        )
        val rawPnl = if (existing.isShort) {
            (entryUnitJpy - exitUnitJpy) * closeQty
        } else {
            (exitUnitJpy - entryUnitJpy) *
                closeQty
        }
        val netGain = rawPnl - fee
        val tax = if (netGain > 0.0) netGain * TradingSimulationEngine.TAX_RATE_JAPAN else 0.0
        val releasedMargin = existing.marginPostedJpy * fraction

        ledger.cashJpy += releasedMargin + netGain - tax
        ledger.feesJpy += fee
        ledger.realizedGainJpy += rawPnl
        ledger.taxJpy += tax

        val remQty = existing.quantity - closeQty
        if (remQty <= TurnConst.CLOSE_EPSILON) {
            ledger.positions.remove(spec.id)
        } else {
            ledger.positions[spec.id] = existing.copy(
                quantity = remQty,
                marginPostedJpy = existing.marginPostedJpy - releasedMargin
            )
        }
        recordTrade(
            ledger, turn, date, spec, OrderAction.SELL_HOLDING, closeQty,
            priceNative, fx, closeQty * exitUnitJpy, fee, rawPnl, tax, existing.leverageUsed
        )
    }

    private fun applyShort(
        turn: Int,
        date: LocalDate,
        spec: InstrumentSpec,
        order: QueuedOrder,
        priceNative: Double,
        fx: Double,
        grossJpy: Double,
        fee: Double,
        ledger: MutableTurnLedger
    ) {
        val marginNeed = grossJpy / order.leverage
        if (ledger.cashJpy < marginNeed + fee) return
        val existing = ledger.positions[spec.id]
        val prevQty = if (existing?.isShort == true) existing.quantity else 0.0
        val totalQty = prevQty + order.quantity
        val weighted = if (existing?.isShort == true && totalQty > 0.0) {
            (existing.avgEntryPriceNative * prevQty + priceNative * order.quantity) / totalQty
        } else {
            priceNative
        }
        val avgFx = if (existing?.isShort == true && totalQty > 0.0 && weighted > 0.0) {
            val prevTotal = existing.avgEntryPriceNative * existing.avgEntryFxRate * prevQty
            val addTotal = priceNative * fx * order.quantity
            (prevTotal + addTotal) / (totalQty * weighted)
        } else {
            fx
        }
        ledger.cashJpy -= (marginNeed + fee)
        ledger.feesJpy += fee
        ledger.positions[spec.id] = PositionLot(
            instrumentId = spec.id,
            instrumentNameJa = spec.nameJa,
            ticker = spec.ticker,
            assetClass = spec.assetClass,
            currency = spec.currency,
            quantity = totalQty,
            isShort = true,
            avgEntryPriceNative = weighted,
            avgEntryFxRate = avgFx,
            marginPostedJpy = (existing?.marginPostedJpy ?: 0.0) + marginNeed,
            leverageUsed = order.leverage,
            isLeveraged = true
        )
        recordTrade(
            ledger,
            turn,
            date,
            spec,
            OrderAction.SHORT_SELL,
            order.quantity,
            priceNative,
            fx,
            grossJpy,
            fee,
            0.0,
            0.0,
            order.leverage
        )
    }

    private fun applyDoten(
        turn: Int,
        date: LocalDate,
        spec: InstrumentSpec,
        order: QueuedOrder,
        priceNative: Double,
        fx: Double,
        unitJpy: Double,
        grossJpy: Double,
        fee: Double,
        ledger: MutableTurnLedger
    ) {
        val existing = ledger.positions[spec.id]
        val targetShort = existing?.isShort != true
        if (existing != null && existing.quantity > 0.0) {
            val closeOrd = order.copy(action = OrderAction.SELL_HOLDING, quantity = existing.quantity)
            val closeFee = OrderEstimatorEngine.calculateFeeJpy(spec, existing.quantity * unitJpy, existing.quantity)
            applySell(turn, date, spec, closeOrd, priceNative, fx, unitJpy, closeFee, ledger)
        }
        val minLot = if (spec.assetClass == AssetClass.FX) TurnConst.FX_MIN_LOT else TurnConst.STOCK_MIN_LOT
        var execQty = order.quantity
        var execGross = grossJpy
        var execFee = fee
        var openMargin = execGross / order.leverage
        if (ledger.cashJpy < openMargin + execFee && unitJpy > 0.0) {
            val maxByCash = floor((max(0.0, ledger.cashJpy - execFee) * order.leverage) / unitJpy / minLot) * minLot
            if (maxByCash < minLot) return
            execQty = maxByCash
            execGross = execQty * unitJpy
            execFee = OrderEstimatorEngine.calculateFeeJpy(spec, execGross, execQty)
            openMargin = execGross / order.leverage
            if (ledger.cashJpy < openMargin + execFee) return
        }
        ledger.cashJpy -= (openMargin + execFee)
        ledger.feesJpy += execFee
        ledger.positions[spec.id] = PositionLot(
            instrumentId = spec.id,
            instrumentNameJa = spec.nameJa,
            ticker = spec.ticker,
            assetClass = spec.assetClass,
            currency = spec.currency,
            quantity = execQty,
            isShort = targetShort,
            avgEntryPriceNative = priceNative,
            avgEntryFxRate = fx,
            marginPostedJpy = openMargin,
            leverageUsed = order.leverage,
            isLeveraged = targetShort || order.leverage > 1.0
        )
        recordTrade(
            ledger, turn, date, spec, OrderAction.DOTEN_REVERSE, execQty,
            priceNative, fx, execGross, execFee, 0.0, 0.0, order.leverage
        )
    }

    private fun buildSnapshot(
        state: SaveSlotState,
        currentDate: LocalDate,
        endDate: LocalDate,
        preEq: Double,
        postEq: Double,
        deposit: Double,
        newPrincipal: Double,
        dcaEq: Double,
        lumpEq: Double,
        ledger: MutableTurnLedger,
        lookup: MarketDataLookup
    ): TurnSnapshot {
        val pureReturn = postEq - preEq - deposit
        val capitalDelta = pureReturn - ledger.incomeJpy - ledger.swapJpy + ledger.feesJpy + ledger.taxJpy
        val streak = if (pureReturn > 0.0) state.winStreak + 1 else 0
        val newAchievements = evaluateAchievements(state, ledger.positions.values.toList(), pureReturn, streak, postEq)
        val adjEnd = endDate.plusDays(2)
        val qIdx = (adjEnd.monthValue - 1) / TurnConst.MONTHS_PER_QUARTER
        val completedEnd = LocalDate.of(adjEnd.year, qIdx * TurnConst.MONTHS_PER_QUARTER + 1, 1).minusDays(1)
        val qNum = ((completedEnd.monthValue - 1) / TurnConst.MONTHS_PER_QUARTER) + 1
        val qKey = "${completedEnd.year}-Q$qNum"
        val alreadyShown = state.history.any { it.analystQuarterKey == qKey && it.analystExcerpt != null }

        return TurnSnapshot(
            turn = state.currentTurn,
            prevDateIso = currentDate.toString(),
            dateIso = endDate.toString(),
            startingEquityJpy = preEq,
            endingEquityJpy = postEq,
            cumulativePrincipalJpy = newPrincipal,
            dcaBenchmarkEquityJpy = dcaEq,
            lumpSumBenchmarkEquityJpy = lumpEq,
            pureReturnJpy = pureReturn,
            depositJpy = deposit,
            capitalGainDeltaJpy = capitalDelta,
            incomeDeltaJpy = ledger.incomeJpy,
            swapDeltaJpy = ledger.swapJpy,
            feeDeltaJpy = ledger.feesJpy,
            taxDeltaJpy = ledger.taxJpy,
            endingCashJpy = ledger.cashJpy,
            analystQuarterKey = qKey,
            analystExcerpt = if (alreadyShown) null else lookup.getQuarterlyCommentary(qKey)?.excerpt,
            newlyUnlockedAchievements = newAchievements
        )
    }

    internal fun recordTrade(
        ledger: MutableTurnLedger,
        turn: Int,
        date: LocalDate,
        spec: InstrumentSpec,
        action: OrderAction,
        qty: Double,
        priceNative: Double,
        fx: Double,
        grossJpy: Double,
        feeJpy: Double,
        realizedPnl: Double,
        taxJpy: Double,
        lev: Double
    ) {
        ledger.newTrades.add(
            TradeExecutionRecord(
                id = UUID.randomUUID().toString(),
                turn = turn,
                dateIso = date.toString(),
                instrumentId = spec.id,
                ticker = spec.ticker,
                instrumentNameJa = spec.nameJa,
                action = action,
                quantity = qty,
                priceNative = priceNative,
                fxRateToJpy = fx,
                grossJpy = grossJpy,
                feeJpy = feeJpy,
                realizedPnlJpy = realizedPnl,
                taxJpy = taxJpy,
                leverage = lev,
                unitLabel = spec.unitLabel
            )
        )
    }
}

private fun evaluateAchievements(
    state: SaveSlotState,
    held: List<PositionLot>,
    pureReturn: Double,
    streak: Int,
    postEq: Double
): List<String> {
    val checks = listOf(
        "初陣勝利" to (pureReturn > 0.0 && state.currentTurn >= 1),
        "3期連続プラス" to (streak >= TurnConst.STREAK_THRESHOLD_3),
        "5期連続の達人" to (streak >= TurnConst.STREAK_THRESHOLD_5),
        "既発債ハンター" to held.any { it.assetClass == AssetClass.BOND },
        "マルチ戦場指揮官" to (held.map { it.assetClass }.distinct().size >= TurnConst.MULTI_CLASS_COUNT),
        "資産倍増" to (postEq >= state.config.initialCapitalJpy * 2.0)
    )
    return checks.filter { (lbl, ok) -> ok && !state.unlockedAchievements.contains(lbl) }.map { it.first }
}

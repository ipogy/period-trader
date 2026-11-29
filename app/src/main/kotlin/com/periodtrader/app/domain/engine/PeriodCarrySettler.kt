package com.periodtrader.app.domain.engine

import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.PositionLot
import java.time.LocalDate
import kotlin.math.max

private object CarryConst {
    const val PERCENT_DIVISOR = 100.0
    const val SEMI_ANNUAL_DIV = 2.0
    const val FX_LOT_DIVISOR = 10000.0
    const val FX_STOPOUT_FLOOR = 0.04
    const val STOCK_STOPOUT_FLOOR = 0.20
    const val FULL_RATE_LEVERAGE = 1.0
}

/** Handles dividends, mutual fund distributions, sovereign bond coupons/maturities, FX swaps, and stop-outs. */
internal object PeriodCarrySettler {
    fun settleHoldingsOverPeriod(
        turn: Int,
        startDate: LocalDate,
        endDate: LocalDate,
        turnDays: Long,
        lookup: MarketDataLookup,
        ledger: MutableTurnLedger
    ) {
        val matured = mutableListOf<String>()
        ledger.positions.forEach { (id, lot) ->
            val spec = lookup.getSpec(id) ?: return@forEach
            val fxEnd = OrderEstimatorEngine.fxRateToJpy(spec.currency, endDate, lookup)
            when (spec.assetClass) {
                AssetClass.ETF, AssetClass.MUTUAL_FUND ->
                    settleDividend(spec, lot, startDate, endDate, fxEnd, lookup, ledger)
                AssetClass.BOND ->
                    if (settleBond(turn, spec, lot, startDate, endDate, fxEnd, ledger)) matured.add(id)
                AssetClass.FX -> settleFxSwap(spec, lot, turnDays, ledger)
            }
        }
        matured.forEach { ledger.positions.remove(it) }
    }

    fun checkMarginStopOuts(turn: Int, endDate: LocalDate, lookup: MarketDataLookup, ledger: MutableTurnLedger) {
        val stopEntries = ledger.positions.values.mapNotNull { lot ->
            if (!lot.isLeveraged && !lot.isShort) return@mapNotNull null
            val spec = lookup.getSpec(lot.instrumentId) ?: return@mapNotNull null
            val markJpy = TradingSimulationEngine.nativePriceToJpy(spec.id, endDate, lookup)
            val entryJpy = OrderEstimatorEngine.unitValueJpyForEntry(spec, lot.avgEntryPriceNative, lot.avgEntryFxRate)
            val unreal = if (lot.isShort) (entryJpy - markJpy) * lot.quantity else (markJpy - entryJpy) * lot.quantity
            val floorRate = if (lot.assetClass == AssetClass.FX) {
                CarryConst.FX_STOPOUT_FLOOR
            } else {
                CarryConst.STOCK_STOPOUT_FLOOR
            }
            val stopFloorJpy = (entryJpy * lot.quantity) * floorRate
            if (lot.marginPostedJpy + unreal <= stopFloorJpy) {
                lot.instrumentId to max(0.0, lot.marginPostedJpy + unreal)
            } else {
                null
            }
        }
        stopEntries.forEach { (id, residualCash) ->
            val rem = ledger.positions.remove(id)
            val spec = lookup.getSpec(id)
            if (rem != null && spec != null) {
                val realized = residualCash - rem.marginPostedJpy
                val exitNative = TradingSimulationEngine.getQuoteNative(spec, endDate, lookup)
                val fx = OrderEstimatorEngine.fxRateToJpy(spec.currency, endDate, lookup)
                val exitUnitJpy = TradingSimulationEngine.nativePriceToJpy(spec.id, endDate, lookup)
                ledger.cashJpy += residualCash
                ledger.realizedGainJpy += realized
                TurnExecutionProcessor.recordTrade(
                    ledger = ledger,
                    turn = turn,
                    date = endDate,
                    spec = spec,
                    action = OrderAction.STOP_OUT,
                    qty = rem.quantity,
                    priceNative = exitNative,
                    fx = fx,
                    grossJpy = rem.quantity * exitUnitJpy,
                    feeJpy = 0.0,
                    realizedPnl = realized,
                    taxJpy = 0.0,
                    lev = rem.leverageUsed
                )
            }
        }
    }

    private fun settleDividend(
        spec: InstrumentSpec,
        lot: PositionLot,
        startDate: LocalDate,
        endDate: LocalDate,
        fxEnd: Double,
        lookup: MarketDataLookup,
        ledger: MutableTurnLedger
    ) {
        val divPerUnit = lookup.getDividendsBetween(spec.id, startDate, endDate)
        if (divPerUnit <= 0.0) return
        val mult = if (spec.assetClass == AssetClass.MUTUAL_FUND) 1.0 / spec.navMultiplier else 1.0
        val signedDiv = lot.quantity * mult * divPerUnit * fxEnd * if (lot.isShort) -1.0 else 1.0
        val tax = if (signedDiv > 0.0) signedDiv * TradingSimulationEngine.TAX_RATE_JAPAN else 0.0
        ledger.cashJpy += signedDiv - tax
        ledger.incomeJpy += signedDiv
        ledger.taxJpy += tax
    }

    private fun settleBond(
        turn: Int,
        spec: InstrumentSpec,
        lot: PositionLot,
        startDate: LocalDate,
        endDate: LocalDate,
        fxEnd: Double,
        ledger: MutableTurnLedger
    ): Boolean {
        val coupons = BondPricingEngine.countCouponPaymentsInPeriod(spec, startDate, endDate)
        if (coupons > 0) {
            val cpnJpy = coupons * (spec.couponRatePct / CarryConst.PERCENT_DIVISOR / CarryConst.SEMI_ANNUAL_DIV) *
                spec.faceUnitValue * lot.quantity * fxEnd
            val tax = cpnJpy * TradingSimulationEngine.TAX_RATE_JAPAN
            ledger.cashJpy += cpnJpy - tax
            ledger.incomeJpy += cpnJpy
            ledger.taxJpy += tax
        }
        val maturity = spec.maturityDate?.let { LocalDate.parse(it) }
        val matured = maturity != null && !endDate.isBefore(maturity)
        if (matured) {
            val redeemJpy = lot.quantity * spec.faceUnitValue * fxEnd
            val costJpy = lot.quantity *
                OrderEstimatorEngine.unitValueJpyForEntry(spec, lot.avgEntryPriceNative, lot.avgEntryFxRate)
            val pnl = redeemJpy - costJpy
            val tax = if (pnl > 0.0) pnl * TradingSimulationEngine.TAX_RATE_JAPAN else 0.0
            ledger.cashJpy += redeemJpy - tax
            ledger.realizedGainJpy += pnl
            ledger.taxJpy += tax
            TurnExecutionProcessor.recordTrade(
                ledger = ledger,
                turn = turn,
                date = endDate,
                spec = spec,
                action = OrderAction.BOND_REDEMPTION,
                qty = lot.quantity,
                priceNative = spec.faceUnitValue,
                fx = fxEnd,
                grossJpy = redeemJpy,
                feeJpy = 0.0,
                realizedPnl = pnl,
                taxJpy = tax,
                lev = CarryConst.FULL_RATE_LEVERAGE
            )
        }
        return matured
    }

    private fun settleFxSwap(spec: InstrumentSpec, lot: PositionLot, turnDays: Long, ledger: MutableTurnLedger) {
        val rate = if (lot.isShort) spec.swapShortJpyPer10kDay else spec.swapLongJpyPer10kDay
        val swapJpy = (lot.quantity / CarryConst.FX_LOT_DIVISOR) * rate * turnDays.toDouble()
        val tax = if (swapJpy > 0.0) swapJpy * TradingSimulationEngine.TAX_RATE_JAPAN else 0.0
        ledger.cashJpy += swapJpy - tax
        ledger.swapJpy += swapJpy
        ledger.taxJpy += tax
    }
}

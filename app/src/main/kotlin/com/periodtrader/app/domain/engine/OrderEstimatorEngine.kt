package com.periodtrader.app.domain.engine

import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.PositionLot
import com.periodtrader.app.domain.model.QueuedOrder
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TradingRuleMode
import java.time.LocalDate
import java.util.UUID
import kotlin.math.max

/** Handles rule validation, pre-trade estimation, fees, and queue mutations. */
object OrderEstimatorEngine {
    private const val PERCENT_DIVISOR = 100.0
    private const val STOCK_FEE_RATE = 0.00055
    private const val STOCK_MIN_FEE_JPY = 55.0
    private const val STOCK_MAX_FEE_JPY = 1100.0
    private const val BOND_SPREAD_RATE = 0.0020
    private const val FX_PIP_YEN = 0.01
    private const val FX_HALF = 0.5
    private const val FX_LOT_DIVISOR = 10000.0
    private const val MIN_LIQ_FLOOR = 0.05
    private const val FX_STATUTORY_FLOOR = 0.04
    private const val STOCK_MAINT_FLOOR = 0.20
    private const val MIN_STOPOUT_CUSHION = 0.01

    fun allowedActionsFor(
        ruleMode: TradingRuleMode,
        spec: InstrumentSpec,
        existingPosition: PositionLot?
    ): Set<OrderAction> {
        val hasLong = existingPosition != null && !existingPosition.isShort && existingPosition.quantity > 0.0
        val hasAny = existingPosition != null && existingPosition.quantity > 0.0
        val supportsShort = spec.assetClass == AssetClass.ETF || spec.assetClass == AssetClass.FX

        return when (ruleMode) {
            TradingRuleMode.SPOT_SELL_HELD_ONLY -> {
                if (hasLong) setOf(OrderAction.BUY, OrderAction.SELL_HOLDING) else setOf(OrderAction.BUY)
            }
            TradingRuleMode.ACCUMULATE_BUY_ONLY -> setOf(OrderAction.BUY)
            TradingRuleMode.MARGIN_FX_FULL -> {
                buildSet {
                    add(OrderAction.BUY)
                    if (hasAny) add(OrderAction.SELL_HOLDING)
                    if (supportsShort) {
                        add(OrderAction.SHORT_SELL)
                        if (hasAny) add(OrderAction.DOTEN_REVERSE)
                    }
                }
            }
        }
    }

    fun maxAllowedLeverage(config: GameSetupConfig, spec: InstrumentSpec): Double {
        if (!config.effectiveLeverageAllowed) return 1.0
        return when (spec.assetClass) {
            AssetClass.FX -> TradingSimulationEngine.MAX_FX_LEVERAGE
            AssetClass.ETF -> TradingSimulationEngine.MAX_STOCK_LEVERAGE
            AssetClass.BOND, AssetClass.MUTUAL_FUND -> 1.0
        }
    }

    fun estimateOrder(
        state: SaveSlotState,
        spec: InstrumentSpec,
        action: OrderAction,
        quantity: Double,
        requestedLeverage: Double,
        lookup: MarketDataLookup
    ): OrderEstimate {
        val date = LocalDate.parse(state.currentDateIso)
        val priceNative = TradingSimulationEngine.getQuoteNative(spec, date, lookup)
        val unitJpy = unitValueJpy(spec, priceNative, date, lookup)
        val effLev = requestedLeverage.coerceIn(1.0, maxAllowedLeverage(state.config, spec))
        val existing = state.positions[spec.id]
        val openNotional = max(0.0, quantity * unitJpy)
        val closeQty = if (action == OrderAction.DOTEN_REVERSE && existing != null) existing.quantity else 0.0
        val grossJpy = openNotional + (closeQty * unitJpy)
        val openFee = calculateFeeJpy(spec, openNotional, quantity)
        val closeFee = if (closeQty > 0.0) calculateFeeJpy(spec, closeQty * unitJpy, closeQty) else 0.0
        val feeJpy = openFee + closeFee
        val marginReq = if (action == OrderAction.SELL_HOLDING) 0.0 else openNotional / effLev
        val entersLev = effLev > 1.0 ||
            action == OrderAction.SHORT_SELL ||
            (action == OrderAction.DOTEN_REVERSE && (existing == null || !existing.isShort))
        val floor = if (spec.assetClass == AssetClass.FX) FX_STATUTORY_FLOOR else STOCK_MAINT_FLOOR
        val maintPct = if (entersLev && action != OrderAction.SELL_HOLDING) {
            ((1.0 / effLev) / floor) * PERCENT_DIVISOR
        } else {
            null
        }
        val (netCash, closeProceeds) = computeNetCashDelta(
            action,
            spec,
            marginReq,
            openFee,
            closeFee,
            unitJpy,
            existing
        )
        val liqPrice =
            computeLiquidationPrice(entersLev, spec.assetClass == AssetClass.FX, priceNative, effLev, action, existing)
        val dailySwap = computeDailySwap(spec, quantity, action, existing)

        return OrderEstimate(
            grossJpy = grossJpy,
            marginRequiredJpy = marginReq,
            estimatedFeeJpy = feeJpy,
            netCashDeltaRequiredJpy = netCash,
            entersLeverageTerritory = entersLev,
            liquidationPriceNative = liqPrice,
            estimatedDailySwapJpy = dailySwap,
            maintenanceMarginPct = maintPct,
            closeProceedsJpy = closeProceeds
        )
    }

    fun calculateFeeJpy(spec: InstrumentSpec, grossJpy: Double, quantity: Double): Double {
        val isValid = grossJpy > 0.0 && quantity > 0.0
        return if (!isValid) {
            0.0
        } else {
            when (spec.assetClass) {
                AssetClass.ETF -> (grossJpy * STOCK_FEE_RATE).coerceIn(STOCK_MIN_FEE_JPY, STOCK_MAX_FEE_JPY)
                AssetClass.BOND -> grossJpy * BOND_SPREAD_RATE
                AssetClass.MUTUAL_FUND -> 0.0
                AssetClass.FX -> max(1.0, quantity * spec.spreadPips * FX_PIP_YEN * FX_HALF)
            }
        }
    }

    fun unitValueJpy(spec: InstrumentSpec, priceNative: Double, date: LocalDate, lookup: MarketDataLookup): Double =
        unitValueJpyForEntry(spec, priceNative, fxRateToJpy(spec.currency, date, lookup))

    fun unitValueJpyForEntry(spec: InstrumentSpec, entryNative: Double, entryFx: Double): Double =
        when (spec.assetClass) {
            AssetClass.ETF -> entryNative * entryFx
            AssetClass.MUTUAL_FUND -> (entryNative / spec.navMultiplier) * entryFx
            AssetClass.BOND -> (entryNative / PERCENT_DIVISOR) * spec.faceUnitValue * entryFx
            AssetClass.FX -> if (spec.currency == "JPY") entryNative else entryNative * entryFx
        }

    fun fxRateToJpy(currency: String, date: LocalDate, lookup: MarketDataLookup): Double =
        if (currency == "JPY") 1.0 else lookup.getUsdJpyRateOnOrBefore(date)

    fun addOrReplaceQueuedOrder(
        state: SaveSlotState,
        spec: InstrumentSpec,
        action: OrderAction,
        quantity: Double,
        leverage: Double,
        lookup: MarketDataLookup
    ): SaveSlotState {
        if (quantity <= 0.0) return state
        val date = LocalDate.parse(state.currentDateIso)
        val priceNative = TradingSimulationEngine.getQuoteNative(spec, date, lookup)
        val fx = fxRateToJpy(spec.currency, date, lookup)
        val est = estimateOrder(state, spec, action, quantity, leverage, lookup)
        val reservedMargin =
            if (action == OrderAction.SELL_HOLDING) 0.0 else est.netCashDeltaRequiredJpy - est.estimatedFeeJpy

        val newOrder = QueuedOrder(
            id = UUID.randomUUID().toString(),
            instrumentId = spec.id,
            instrumentNameJa = spec.nameJa,
            ticker = spec.ticker,
            action = action,
            quantity = quantity,
            leverage = leverage.coerceIn(1.0, maxAllowedLeverage(state.config, spec)),
            limitPriceNative = priceNative,
            fxRateToJpy = fx,
            estimatedGrossJpy = est.grossJpy,
            estimatedMarginRequiredJpy = reservedMargin,
            estimatedFeeJpy = est.estimatedFeeJpy,
            entersLeverageTerritory = est.entersLeverageTerritory,
            unitLabel = spec.unitLabel
        )
        return state.copy(queuedOrders = state.queuedOrders.filterNot { it.instrumentId == spec.id } + newOrder)
    }

    private fun computeNetCashDelta(
        action: OrderAction,
        spec: InstrumentSpec,
        marginRequired: Double,
        openFeeJpy: Double,
        closeFeeJpy: Double,
        exitUnitJpy: Double,
        existing: PositionLot?
    ): Pair<Double, Double> = when (action) {
        OrderAction.SELL_HOLDING -> openFeeJpy to 0.0
        OrderAction.BUY, OrderAction.SHORT_SELL -> (marginRequired + openFeeJpy) to 0.0
        OrderAction.DOTEN_REVERSE -> {
            val closeProceeds = if (existing != null && existing.quantity > 0.0) {
                val entryU = unitValueJpyForEntry(spec, existing.avgEntryPriceNative, existing.avgEntryFxRate)
                val pnl = if (existing.isShort) {
                    (entryU - exitUnitJpy) * existing.quantity
                } else {
                    (exitUnitJpy - entryU) * existing.quantity
                }
                val netGain = pnl - closeFeeJpy
                val tax = if (netGain > 0.0) netGain * TradingSimulationEngine.TAX_RATE_JAPAN else 0.0
                existing.marginPostedJpy + netGain - tax
            } else {
                0.0
            }
            ((marginRequired + openFeeJpy) - closeProceeds) to closeProceeds
        }
        OrderAction.STOP_OUT, OrderAction.BOND_REDEMPTION -> 0.0 to 0.0
    }

    private fun computeLiquidationPrice(
        entersLev: Boolean,
        isFx: Boolean,
        priceNative: Double,
        effLev: Double,
        action: OrderAction,
        existing: PositionLot?
    ): Double? {
        if (!entersLev || priceNative <= 0.0) return null
        val floor = if (isFx) FX_STATUTORY_FLOOR else STOCK_MAINT_FLOOR
        val cushion = max(MIN_STOPOUT_CUSHION, (1.0 / effLev) - floor)
        val isShortTarget = action == OrderAction.SHORT_SELL ||
            (action == OrderAction.DOTEN_REVERSE && existing?.isShort != true)
        return if (isShortTarget) {
            priceNative * (1.0 + cushion)
        } else {
            priceNative * max(MIN_LIQ_FLOOR, 1.0 - cushion)
        }
    }

    private fun computeDailySwap(
        spec: InstrumentSpec,
        quantity: Double,
        action: OrderAction,
        existing: PositionLot?
    ): Double {
        if (spec.assetClass != AssetClass.FX) return 0.0
        val lots = quantity / FX_LOT_DIVISOR
        val isShort = action == OrderAction.SHORT_SELL ||
            (action == OrderAction.DOTEN_REVERSE && existing?.isShort != true)
        return lots * if (isShort) spec.swapShortJpyPer10kDay else spec.swapLongJpyPer10kDay
    }
}

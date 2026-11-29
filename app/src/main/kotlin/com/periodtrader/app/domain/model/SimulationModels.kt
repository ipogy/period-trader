package com.periodtrader.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class OrderAction(val labelJa: String) {
    BUY("買"),
    SELL_HOLDING("売決済"),
    SHORT_SELL("空売"),
    DOTEN_REVERSE("ドテン"),
    STOP_OUT("追証決済"),
    BOND_REDEMPTION("満期償還")
}

@Serializable
data class QueuedOrder(
    val id: String,
    val instrumentId: String,
    val instrumentNameJa: String,
    val ticker: String,
    val action: OrderAction,
    val quantity: Double,
    val leverage: Double,
    val limitPriceNative: Double,
    val fxRateToJpy: Double,
    val estimatedGrossJpy: Double,
    val estimatedMarginRequiredJpy: Double,
    val estimatedFeeJpy: Double,
    val entersLeverageTerritory: Boolean,
    val unitLabel: String = ""
)

@Serializable
data class PositionLot(
    val instrumentId: String,
    val instrumentNameJa: String,
    val ticker: String,
    val assetClass: AssetClass,
    val currency: String,
    val quantity: Double,
    val isShort: Boolean,
    val avgEntryPriceNative: Double,
    val avgEntryFxRate: Double,
    val marginPostedJpy: Double,
    val leverageUsed: Double,
    val isLeveraged: Boolean,
    val cumulativeIncomeJpy: Double = 0.0,
    val cumulativeSwapJpy: Double = 0.0
)

@Serializable
data class TradeExecutionRecord(
    val id: String,
    val turn: Int,
    val dateIso: String,
    val instrumentId: String,
    val ticker: String,
    val instrumentNameJa: String,
    val action: OrderAction,
    val quantity: Double,
    val priceNative: Double,
    val fxRateToJpy: Double,
    val grossJpy: Double,
    val feeJpy: Double,
    val realizedPnlJpy: Double,
    val taxJpy: Double,
    val leverage: Double,
    val unitLabel: String = ""
)

@Serializable
data class TurnSnapshot(
    val turn: Int,
    val prevDateIso: String,
    val dateIso: String,
    val startingEquityJpy: Double,
    val endingEquityJpy: Double,
    val cumulativePrincipalJpy: Double,
    val dcaBenchmarkEquityJpy: Double,
    val lumpSumBenchmarkEquityJpy: Double,
    val pureReturnJpy: Double,
    val depositJpy: Double,
    val capitalGainDeltaJpy: Double,
    val incomeDeltaJpy: Double,
    val swapDeltaJpy: Double,
    val feeDeltaJpy: Double,
    val taxDeltaJpy: Double,
    val endingCashJpy: Double,
    val analystQuarterKey: String? = null,
    val analystExcerpt: String? = null,
    val newlyUnlockedAchievements: List<String> = emptyList()
)

/** Complete Ironman save slot snapshot persisted atomically to disk. */
@Serializable
data class SaveSlotState(
    val slotIndex: Int,
    val title: String,
    val updatedAtEpochMs: Long,
    val config: GameSetupConfig,
    val currentTurn: Int,
    val currentDateIso: String,
    val nextTurnDateIso: String,
    val nextRealUnlockEpochMs: Long? = null,
    val cashJpy: Double,
    val cumulativePrincipalJpy: Double,
    val dcaSharesSpy: Double = 0.0,
    val lumpSumUnitsSpy: Double = 0.0,
    val positions: Map<String, PositionLot> = emptyMap(),
    val queuedOrders: List<QueuedOrder> = emptyList(),
    val history: List<TurnSnapshot> = emptyList(),
    val trades: List<TradeExecutionRecord> = emptyList(),
    val totalRealizedGainJpy: Double = 0.0,
    val totalIncomeJpy: Double = 0.0,
    val totalSwapJpy: Double = 0.0,
    val totalFeeJpy: Double = 0.0,
    val totalTaxJpy: Double = 0.0,
    val winStreak: Int = 0,
    val athEquityJpy: Double = 0.0,
    val unlockedAchievements: List<String> = emptyList(),
    val isCompleted: Boolean = false,
    val retiredEarly: Boolean = false
) {
    fun remainingBuyingPowerAfterQueue(): Double {
        val reserved = queuedOrders.sumOf { it.estimatedMarginRequiredJpy + it.estimatedFeeJpy }
        return cashJpy - reserved
    }
}

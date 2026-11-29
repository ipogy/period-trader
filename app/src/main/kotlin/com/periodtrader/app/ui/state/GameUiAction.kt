package com.periodtrader.app.ui.state

import android.content.Context
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.ScenarioPreset
import com.periodtrader.app.domain.model.SurplusPlanStep
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.domain.model.TradeInterval
import com.periodtrader.app.domain.model.TradingRuleMode

/** UI model for one of the 4 battlefield entry tiles inside Command Room. */
data class BattlefieldTileModel(
    val assetClass: AssetClass,
    val heldCount: Int,
    val queuedCount: Int,
    val headlineText: String,
    val isPositive: Boolean,
    val sparkBars: List<DailyBar>
)

/** Sealed MVI intent hierarchy keeping GameViewModel compact and single-entry. */
sealed interface GameAction {
    data class SelectTimeMode(val mode: TimeProgressionMode) : GameAction
    data class SelectScenario(val preset: ScenarioPreset) : GameAction
    data class UpdateCustomDateRange(val startIso: String, val endIso: String) : GameAction
    data class SelectInterval(val interval: TradeInterval) : GameAction
    data class SelectRuleMode(val rule: TradingRuleMode) : GameAction
    data class SetLeverageEnabled(val enabled: Boolean) : GameAction
    data class UpdateInitialCapital(val amountJpy: Double) : GameAction
    data class SetSurplusEnabled(val enabled: Boolean) : GameAction
    data class SaveSurplusStep(val step: SurplusPlanStep) : GameAction
    data class DeleteSurplusStep(val stepId: String) : GameAction
    data class PrepareNewGame(val slotIndex: Int?) : GameAction
    data class StartNewGame(val slotIndex: Int?, val onStarted: (SaveSlotState) -> Unit) : GameAction
    data class ResumeSlot(val slotIndex: Int, val onResumed: (Boolean) -> Unit) : GameAction
    data class DeleteSlot(val slotIndex: Int) : GameAction
    data class SelectBattlefield(val assetClass: AssetClass) : GameAction
    data class SelectInstrument(val instrumentId: String) : GameAction
    data class SelectRevealInstrument(val instrumentId: String) : GameAction
    data class SelectChartFilter(val filter: ChartEventFilter) : GameAction
    data class OpenOrderSheet(val spec: InstrumentSpec, val action: OrderAction) : GameAction
    data class OpenOrderSheetEdit(val orderId: String) : GameAction
    data class UpdateOrderQty(val quantity: Double) : GameAction
    data class ApplyOrderRatio(val fraction: Double) : GameAction
    data class UpdateOrderLeverage(val leverage: Double) : GameAction
    data object DismissOrderSheet : GameAction
    data object ConfirmAddOrder : GameAction
    data class RemoveQueuedOrder(val orderId: String) : GameAction
    data class SetShowCommitConfirm(val show: Boolean) : GameAction
    data class CommitTurn(val onResult: (didAdvanceTurn: Boolean, isCompleted: Boolean) -> Unit) : GameAction
    data class SetPauseVisible(val show: Boolean) : GameAction
    data class SetTitleSettingsVisible(val show: Boolean) : GameAction
    data class SetTutorialVisible(val show: Boolean) : GameAction
    data object CompleteTutorial : GameAction
    data class SetRuleOverviewVisible(val show: Boolean) : GameAction
    data class SuspendToTitle(val onDone: () -> Unit) : GameAction
    data class RetireGame(val onFinalized: () -> Unit) : GameAction
    data object ToggleSound : GameAction
    data object ToggleJapanColors : GameAction
    data object ToggleDailyReminder : GameAction
    data class ExportPdf(val context: Context) : GameAction
    data class ShowStatusMessage(val message: String) : GameAction
    data object ClearBanner : GameAction
    data object PlayTap : GameAction
}

fun defaultSetupConfig(): GameSetupConfig = GameSetupConfig(
    scenarioTitle = "2020年 コロナ〜AI相場編",
    timeMode = TimeProgressionMode.HISTORICAL_REPLAY,
    scenarioPreset = ScenarioPreset.COVID_AI_2020,
    startDateIso = ScenarioPreset.COVID_AI_2020.defaultStartDate,
    endDateIso = ScenarioPreset.COVID_AI_2020.defaultEndDate,
    interval = TradeInterval.ONE_MONTH,
    ruleMode = TradingRuleMode.SPOT_SELL_HELD_ONLY,
    leverageEnabled = false,
    initialCapitalJpy = SetupDefaults.DEFAULT_CAP_JPY,
    surplusPlanEnabled = true,
    surplusSteps =
    listOf(
        SurplusPlanStep(
            id = "step_base",
            fromTurn = 1,
            toTurn = SetupDefaults.STEP1_END_TURN,
            monthlyAmountJpy = SetupDefaults.STEP1_MONTHLY_JPY,
            labelJa = "1〜12カ月目（基本積立）"
        ),
        SurplusPlanStep(
            id = "step_raise",
            fromTurn = SetupDefaults.STEP2_START_TURN,
            toTurn = null,
            monthlyAmountJpy = SetupDefaults.STEP2_MONTHLY_JPY,
            labelJa = "13カ月目以降（昇給増額）"
        ),
        SurplusPlanStep(
            id = "step_bonus",
            fromTurn = SetupDefaults.BONUS_TURN,
            toTurn = SetupDefaults.BONUS_TURN,
            monthlyAmountJpy = SetupDefaults.BONUS_AMOUNT_JPY,
            isOneTimeBonus = true,
            targetTurn = SetupDefaults.BONUS_TURN,
            labelJa = "24カ月目（ボーナス臨時投入）"
        )
    )
)

fun rescaleDefaultStepsForInterval(steps: List<SurplusPlanStep>, interval: TradeInterval): List<SurplusPlanStep> {
    val t12 = kotlin.math.max(1, kotlin.math.round(SetupDefaults.MONTHS_12 / interval.approxMonths).toInt())
    val t24 = kotlin.math.max(t12 + 1, kotlin.math.round(SetupDefaults.MONTHS_24 / interval.approxMonths).toInt())
    return steps.map { step ->
        when (step.id) {
            "step_base" -> step.copy(fromTurn = 1, toTurn = t12, labelJa = "1〜12カ月目（第1〜${t12}T）")
            "step_raise" -> step.copy(fromTurn = t12 + 1, toTurn = null, labelJa = "13カ月目以降（第${t12 + 1}T〜）")
            "step_bonus" -> step.copy(
                fromTurn = t24,
                toTurn = t24,
                targetTurn = t24,
                labelJa = "24カ月目（第${t24}T ボーナス）"
            )
            else -> step
        }
    }
}

private object SetupDefaults {
    const val DEFAULT_CAP_JPY = 1_000_000.0
    const val STEP1_END_TURN = 12
    const val STEP2_START_TURN = 13
    const val STEP1_MONTHLY_JPY = 50_000.0
    const val STEP2_MONTHLY_JPY = 80_000.0
    const val BONUS_TURN = 24
    const val BONUS_AMOUNT_JPY = 500_000.0
    const val MONTHS_12 = 12.0
    const val MONTHS_24 = 24.0
}

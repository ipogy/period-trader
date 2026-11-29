package com.periodtrader.app.domain.model

import kotlinx.serialization.Serializable

private object IntervalConst {
    const val MONTHS_HALF = 0.5
    const val MONTHS_THREE = 3.0
    const val DAYS_TWO_WEEKS = 14L
    const val DAYS_ONE_MONTH = 30L
    const val DAYS_THREE_MONTHS = 91L
}

@Serializable
enum class TimeProgressionMode(val labelJa: String) {
    HISTORICAL_REPLAY("歴史リプレイ"),
    REALTIME_SYNC("リアルタイム実戦")
}

@Serializable
enum class ScenarioPreset(
    val labelJa: String,
    val yearTag: String,
    val defaultStartDate: String,
    val defaultEndDate: String
) {
    LEHMAN_2008("リーマンショック〜", "2008", "2008-03-03", "2018-12-28"),
    COVID_AI_2020("コロナ〜AI相場", "2020", "2020-03-02", "2026-11-20"),
    CUSTOM("自由指定", "任意", "2015-01-05", "2025-12-30"),
    REALTIME("リアルタイム実戦", "LIVE", "2026-11-27", "2036-11-27")
}

@Serializable
enum class TradeInterval(val labelJa: String, val approxMonths: Double, val daysPerTurn: Long) {
    TWO_WEEKS("2週間", IntervalConst.MONTHS_HALF, IntervalConst.DAYS_TWO_WEEKS),
    ONE_MONTH("1カ月", 1.0, IntervalConst.DAYS_ONE_MONTH),
    THREE_MONTHS("3カ月", IntervalConst.MONTHS_THREE, IntervalConst.DAYS_THREE_MONTHS)
}

@Serializable
enum class TradingRuleMode(val numberTag: String, val titleJa: String, val descriptionJa: String) {
    SPOT_SELL_HELD_ONLY(
        "①",
        "現物ルール（買のみ・保有分から売却可）",
        "エントリーは買いのみ。空売り・信用取引不可。"
    ),
    ACCUMULATE_BUY_ONLY(
        "②",
        "ガチホ買い増し限定（売却不可）",
        "エントリーは買い増しのみ。期間終了まで途中売却不可。"
    ),
    MARGIN_FX_FULL(
        "③",
        "信用・FXルール（空売り・ドテン可）",
        "買い・売り両方、空売り、一括ドテン反転に対応。"
    )
}

/** Scheduled surplus cash contribution or bonus milestone step. */
@Serializable
data class SurplusPlanStep(
    val id: String,
    val fromTurn: Int,
    val toTurn: Int?,
    val monthlyAmountJpy: Double,
    val isOneTimeBonus: Boolean = false,
    val targetTurn: Int? = null,
    val labelJa: String
)

/** Immutable configuration locked when starting a new game run. */
@Serializable
data class GameSetupConfig(
    val scenarioTitle: String,
    val timeMode: TimeProgressionMode,
    val scenarioPreset: ScenarioPreset,
    val startDateIso: String,
    val endDateIso: String,
    val interval: TradeInterval,
    val ruleMode: TradingRuleMode,
    val leverageEnabled: Boolean,
    val initialCapitalJpy: Double,
    val surplusPlanEnabled: Boolean,
    val surplusSteps: List<SurplusPlanStep>
) {
    val effectiveLeverageAllowed: Boolean
        get() = ruleMode == TradingRuleMode.MARGIN_FX_FULL && leverageEnabled
}

/** Persistent user preferences toggled from the Pause menu, Title Settings, or first-launch tutorial. */
@Serializable
data class AppPreferences(
    val soundAndHapticsEnabled: Boolean = true,
    val useJapanColorScheme: Boolean = false,
    val hasCompletedTutorial: Boolean = false,
    val dailyReminderEnabled: Boolean = true
)

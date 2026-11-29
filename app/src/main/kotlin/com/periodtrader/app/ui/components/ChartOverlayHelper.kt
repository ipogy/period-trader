package com.periodtrader.app.ui.components

import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.data.getUsMacroReleasesBetween
import com.periodtrader.app.data.getWorldEventsBetween
import com.periodtrader.app.domain.engine.BondPricingEngine
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.UsMacroObservation
import com.periodtrader.app.domain.model.WorldEvent
import com.periodtrader.app.ui.state.formatJpy
import java.time.LocalDate
import java.util.Locale

private object OverlayConst {
    const val SMALL_FX_CUTOFF = 10.0
    const val FX_JPY_CUTOFF = 20.0
}

internal data class ChartOverlayMeta(
    val events: List<WorldEvent>,
    val macros: List<UsMacroObservation>,
    val ccySymbol: String,
    val isSmallFx: Boolean
)

internal fun buildChartOverlayMeta(
    spec: InstrumentSpec,
    bars: List<DailyBar>,
    marketRepo: MarketDataRepository
): ChartOverlayMeta {
    val firstDate = bars.firstOrNull()?.date
    val lastDate = bars.lastOrNull()?.date
    val events = if (firstDate != null && lastDate != null) {
        marketRepo.getWorldEventsBetween(firstDate, lastDate)
    } else {
        emptyList()
    }
    val macros = if (firstDate != null && lastDate != null && spec.yieldCurveSource != "JGB") {
        marketRepo.getUsMacroReleasesBetween(firstDate, lastDate)
    } else {
        emptyList()
    }
    val ccySymbol = when {
        spec.assetClass == AssetClass.FX -> ""
        spec.currency == "JPY" -> "¥"
        else -> "$"
    }
    val isSmallFx = spec.assetClass == AssetClass.FX &&
        (spec.currency == "USD" || (bars.lastOrNull()?.close ?: 0.0) < OverlayConst.SMALL_FX_CUTOFF)
    return ChartOverlayMeta(events, macros, ccySymbol, isSmallFx)
}

internal fun battlefieldTitleFor(ac: AssetClass, isCompact: Boolean): String = when (ac) {
    AssetClass.BOND -> if (isCompact) "国債 戦場" else "既発国債 戦場"
    AssetClass.MUTUAL_FUND -> if (isCompact) "投信 戦場" else "投資信託 戦場"
    AssetClass.ETF -> "株式 ETF 戦場"
    AssetClass.FX -> "為替 FX 戦場"
}

internal fun shortTabLabelFor(ac: AssetClass): String = when (ac) {
    AssetClass.ETF -> "ETF"
    AssetClass.BOND -> "国債"
    AssetClass.MUTUAL_FUND -> "投信"
    AssetClass.FX -> "FX"
}

internal fun formatMainQuotePrice(spec: InstrumentSpec, nativeQuote: Double): String = when (spec.assetClass) {
    AssetClass.BOND -> {
        val sym = if (spec.currency == "JPY") "¥" else "$"
        "$sym${String.format(Locale.US, "%.2f", nativeQuote)}"
    }
    AssetClass.FX -> {
        val fmt = if (nativeQuote >= OverlayConst.FX_JPY_CUTOFF) "%.2f" else "%.4f"
        String.format(Locale.US, fmt, nativeQuote)
    }
    AssetClass.MUTUAL_FUND -> formatJpy(nativeQuote)
    AssetClass.ETF -> if (spec.currency == "USD") {
        "$${String.format(Locale.US, "%.2f", nativeQuote)}"
    } else {
        formatJpy(nativeQuote)
    }
}

internal fun buildQuoteSubline(spec: InstrumentSpec, curDate: LocalDate, marketRepo: MarketDataRepository): String =
    when (spec.assetClass) {
        AssetClass.BOND -> {
            val curve = if (spec.yieldCurveSource == "JGB") {
                marketRepo.getJgbCurveOnOrBefore(curDate)
            } else {
                marketRepo.getUsTreasuryCurveOnOrBefore(curDate)
            }
            val bv = BondPricingEngine.priceBond(spec, curDate, curve)
            val ytmS = String.format(Locale.US, "%.2f", bv.yieldToMaturityPct)
            val remS = String.format(Locale.US, "%.1f", bv.remainingYears)
            val curSym = if (spec.currency == "JPY") "¥" else "$"
            val accS = String.format(Locale.US, "%.2f", bv.accruedInterestPerFaceUnit)
            "YTM $ytmS% ｜ 表面 ${spec.couponRatePct}% ｜ 残存 ${remS}年 ｜ 経過利子 $curSym$accS"
        }
        AssetClass.MUTUAL_FUND -> "信託報酬 ${spec.expenseRatioPct}% ｜ 基準価額 1万口あたり ｜ ノーロード"
        AssetClass.FX ->
            "スプレッド ${spec.spreadPips}pips ｜ 買スワップ " +
                "${spec.swapLongJpyPer10kDay.toInt()}円 / 売 ${spec.swapShortJpyPer10kDay.toInt()}円"
        AssetClass.ETF -> "セクター: ${spec.sectorJa} ｜ 目安配当 ${spec.divYieldHintPct}% ｜ 経費 ${spec.expenseRatioPct}%"
    }

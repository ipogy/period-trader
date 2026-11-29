package com.periodtrader.app.domain.model

import java.time.LocalDate
import kotlinx.serialization.Serializable

/** Extensible asset class taxonomy. New classes (CRYPTO, COMMODITY, STOCK) can be appended smoothly. */
@Serializable
enum class AssetClass(val displayNameJa: String, val subtitleJa: String) {
    ETF("株式 ETF", "日米インデックス・セクター"),
    BOND("既発国債", "日米流通市場・経過利子付"),
    MUTUAL_FUND("投資信託", "公募インデックス投信"),
    FX("為替 FX", "クロス円・メジャー通貨")
}

@Serializable
enum class AssetRegion {
    JP,
    US,
    FX,
    GLOBAL
}

/** Static & dynamic metadata for a tradeable financial instrument across any [AssetClass]. */
@Serializable
data class InstrumentSpec(
    val id: String,
    val ticker: String,
    val nameJa: String,
    val assetClass: AssetClass,
    val region: AssetRegion,
    val sectorJa: String,
    val currency: String,
    val unitLabel: String,
    val divYieldHintPct: Double = 0.0,
    val expenseRatioPct: Double = 0.0,
    val inceptionDate: String? = null,
    val latestDate: String? = null,
    val quoteFile: String? = null,
    val isin: String? = null,
    val navMultiplier: Double = 1.0,
    val swapLongJpyPer10kDay: Double = 0.0,
    val swapShortJpyPer10kDay: Double = 0.0,
    val spreadPips: Double = 0.0,
    val couponRatePct: Double = 0.0,
    val issueDate: String? = null,
    val maturityDate: String? = null,
    val faceUnitValue: Double = 100.0,
    val couponMonths: List<Int> = emptyList(),
    val yieldCurveSource: String? = null
)

/** Daily OHLCV bar plus per-unit cash distribution/dividend paid on ex-date. */
data class DailyBar(
    val date: LocalDate,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long,
    val dividendPerUnit: Double = 0.0
)

/** Pre-sorted primitive yield curve arrays to avoid per-row HashMap allocations at startup. */
class CurveArrays(val tenors: DoubleArray, val yields: DoubleArray)

/** Point on an official sovereign yield curve mapped from tenor in years to annual yield %. */
class YieldCurvePoint(
    val date: LocalDate,
    private var backedMap: Map<Double, Double>? = null,
    internal val fastArrays: CurveArrays? = null
) {
    val yieldsByTenorYears: Map<Double, Double>
        get() {
            var map = backedMap
            if (map == null) {
                map = if (fastArrays != null) {
                    buildMap(fastArrays.tenors.size) {
                        for (i in fastArrays.tenors.indices) put(fastArrays.tenors[i], fastArrays.yields[i])
                    }
                } else {
                    emptyMap()
                }
                backedMap = map
            }
            return map
        }
}

/** Clean secondary bond valuation snapshot computed from yield curves & day count. */
data class BondValuation(
    val cleanPricePerFaceUnit: Double,
    val accruedInterestPerFaceUnit: Double,
    val dirtyPricePerFaceUnit: Double,
    val yieldToMaturityPct: Double,
    val remainingYears: Double,
    val isMatured: Boolean
) {
    /** Conventional % of par quote display (e.g., 94.28 for UST or 99.12 for JGB). */
    val cleanPricePctOfPar: Double
        get() = cleanPricePerFaceUnit
}

/** Monthly US Bureau of Labor Statistics (NFP, Unemployment Rate, CPI-U YoY) observation. */
data class UsMacroObservation(
    val refMonth: String,
    val nfpReleaseDate: LocalDate,
    val nfpChangeThousands: Double,
    val unemploymentRatePct: Double,
    val cpiReleaseDate: LocalDate,
    val cpiYoyPct: Double,
    val cpiPrevYoyPct: Double
)

@Serializable
data class WorldEvent(val date: String, val title: String, val detail: String, val category: String, val impact: String)

@Serializable
data class QuarterlyCommentary(val quarter: String, val title: String, val excerpt: String)

private val SHORT_DISPLAY_LABELS = mapOf(
    "XLK" to "米IT株(XLK)",
    "QQQ" to "ナスダック(QQQ)",
    "SPY" to "米S&P500(SPY)",
    "XLV" to "米医薬株(XLV)",
    "XLE" to "米エネ株(XLE)",
    "XLU" to "米公益株(XLU)",
    "XLF" to "米金融株(XLF)",
    "XLRE" to "米REIT(XLRE)",
    "XLP" to "米生活必需(XLP)",
    "1306_T" to "日本TOPIX(1306)",
    "1615_T" to "日本銀行株(1615)",
    "1625_T" to "日本電機(1625)",
    "1343_T" to "日本REIT(1343)",
    "1621_T" to "日本医薬(1621)",
    "FUND_ALLC" to "オルカン",
    "FUND_SP500" to "S&P500投信",
    "FUND_TOPIX" to "TOPIX投信",
    "FUND_DEVBOND" to "先進国債投信",
    "FUND_8BAL" to "8資産均等",
    "FUND_EMAX_N225" to "日経225投信",
    "FUND_EMAX_DEV" to "先進国株投信",
    "JGB_10Y_290" to "日本10年債('17償還)",
    "JGB_10Y_310" to "日本10年債('20償還)",
    "JGB_10Y_340" to "日本10年債('25償還)",
    "JGB_10Y_360" to "日本10年債('30償還)",
    "JGB_10Y_372" to "日本10年債('33償還)",
    "JGB_20Y_180" to "日本20年債('42償還)",
    "UST_10Y_17" to "米国10年債('17償還)",
    "UST_10Y_18" to "米国10年債('18償還)",
    "UST_10Y_25" to "米国10年債('25償還)",
    "UST_10Y_30" to "米国10年債('30償還)",
    "UST_10Y_31" to "米国10年債('31償還)",
    "UST_10Y_33" to "米国10年債('33償還)",
    "UST_2Y_27" to "米国2年債('27償還)",
    "UST_20Y_43" to "米国20年債('43償還)"
)

/** Returns a concise human-readable chip/badge label for all asset classes. */
fun InstrumentSpec.displayShortLabel(): String = SHORT_DISPLAY_LABELS[id] ?: ticker

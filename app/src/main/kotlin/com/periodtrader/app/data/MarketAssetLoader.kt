package com.periodtrader.app.data

import android.content.res.AssetManager
import com.periodtrader.app.domain.engine.BondPricingEngine
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.QuarterlyCommentary
import com.periodtrader.app.domain.model.UsMacroObservation
import com.periodtrader.app.domain.model.WorldEvent
import com.periodtrader.app.domain.model.YieldCurvePoint
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json

internal class LoadedMarketDataset(
    val specs: List<InstrumentSpec>,
    val specsById: Map<String, InstrumentSpec>,
    val barsById: Map<String, EpochDateSeries<DailyBar>>,
    val jgbCurve: EpochDateSeries<YieldCurvePoint>,
    val ustCurve: EpochDateSeries<YieldCurvePoint>,
    val macroReleases: List<UsMacroObservation>,
    val worldEvents: List<WorldEvent>,
    val worldEventEpochDays: LongArray,
    val commentaryByQuarter: Map<String, QuarterlyCommentary>
)

internal object MarketAssetLoader {
    private const val ASSET_ROOT = "market_data"
    private const val DEFAULT_BOND_ISSUE_YEAR = 2007
    private const val EXPECTED_QUOTE_ROWS = 5120
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun loadFromAndroidAssets(am: AssetManager, cacheRoot: File?): LoadedMarketDataset = coroutineScope {
        val specs = json.decodeFromString<List<InstrumentSpec>>(
            am.open("$ASSET_ROOT/instruments_catalog.json").bufferedReader().use { it.readText() }
        )
        val quotesDeferred = async(Dispatchers.IO) { loadQuotesMapParallel(am, cacheRoot, specs) }
        val jgbDeferred = async(Dispatchers.IO) {
            am.open("$ASSET_ROOT/yields/jgb_yields.csv").use { MarketDataCsvParsers.parseJgbYields(it) }
        }
        val ustDeferred = async(Dispatchers.IO) {
            am.open("$ASSET_ROOT/yields/ust_yields.csv").use { MarketDataCsvParsers.parseUstYields(it) }
        }
        val macrosDeferred = async(Dispatchers.IO) {
            am.open("$ASSET_ROOT/macro/us_macro_monthly.csv").use { MarketDataCsvParsers.parseUsMacroCsv(it) }
        }
        val eventsDeferred = async(Dispatchers.IO) {
            val list = json.decodeFromString<List<WorldEvent>>(
                am.open("$ASSET_ROOT/macro/world_events.json").bufferedReader().use { it.readText() }
            )
            val epochs = LongArray(list.size) { i ->
                runCatching { LocalDate.parse(list[i].date).toEpochDay() }.getOrDefault(0L)
            }
            list to epochs
        }
        val commsDeferred = async(Dispatchers.IO) {
            val map = mutableMapOf<String, QuarterlyCommentary>()
            json.decodeFromString<List<QuarterlyCommentary>>(
                am.open("$ASSET_ROOT/macro/quarterly_commentary.json").bufferedReader().use { it.readText() }
            ).forEach { map[it.quarter] = it }
            map
        }
        val (events, eventEpochs) = eventsDeferred.await()
        LoadedMarketDataset(
            specs = specs,
            specsById = specs.associateBy { it.id },
            barsById = quotesDeferred.await(),
            jgbCurve = jgbDeferred.await(),
            ustCurve = ustDeferred.await(),
            macroReleases = macrosDeferred.await(),
            worldEvents = events,
            worldEventEpochDays = eventEpochs,
            commentaryByQuarter = commsDeferred.await()
        )
    }

    private suspend fun loadQuotesMapParallel(
        am: AssetManager,
        cacheRoot: File?,
        specs: List<InstrumentSpec>
    ): Map<String, EpochDateSeries<DailyBar>> = coroutineScope {
        val pairs = specs.mapNotNull { spec ->
            spec.quoteFile?.let { rel ->
                async(Dispatchers.IO) {
                    val builder = EpochDateSeries.builder<DailyBar>(EXPECTED_QUOTE_ROWS)
                    runCatching {
                        am.open("$ASSET_ROOT/$rel").use { MarketDataCsvParsers.parseQuoteCsvInto(it, builder) }
                    }
                    val overlay = cacheRoot?.let { File(it, rel) }
                    if (overlay != null && overlay.exists()) {
                        overlay.inputStream().use { MarketDataCsvParsers.parseQuoteCsvInto(it, builder) }
                    }
                    spec.id to builder.build()
                }
            }
        }.awaitAll()
        buildMap(pairs.size) { pairs.forEach { (id, series) -> put(id, series) } }
    }

    fun synthesizeBondBars(
        spec: InstrumentSpec,
        date: LocalDate,
        limit: Int,
        jgbCurve: EpochDateSeries<YieldCurvePoint>,
        ustCurve: EpochDateSeries<YieldCurvePoint>
    ): List<DailyBar> {
        val issueDate = spec.issueDate?.let { LocalDate.parse(it) } ?: LocalDate.of(DEFAULT_BOND_ISSUE_YEAR, 1, 1)
        val maturityDate = spec.maturityDate?.let { LocalDate.parse(it) }
        val isBeforeIssue = date.isBefore(issueDate)
        val isMaturedOrBeyond = maturityDate != null && !date.isBefore(maturityDate)
        val curveSeries = if (spec.yieldCurveSource == "JGB") jgbCurve else ustCurve
        if (curveSeries.isEmpty() || isBeforeIssue || isMaturedOrBeyond) return emptyList()

        val chosen = curveSeries.tailInRange(issueDate.toEpochDay(), date.toEpochDay(), limit)
        var prevClean = 0.0
        return chosen.map { point ->
            val clean = BondPricingEngine.priceBond(spec, point.date, point).cleanPricePerFaceUnit
            val open = if (prevClean > 0.0) prevClean else clean
            prevClean = clean
            DailyBar(point.date, open, maxOf(open, clean), minOf(open, clean), clean, 0L)
        }
    }
}

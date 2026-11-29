package com.periodtrader.app.data

import android.content.Context
import com.periodtrader.app.domain.engine.MarketDataLookup
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.QuarterlyCommentary
import com.periodtrader.app.domain.model.UsMacroObservation
import com.periodtrader.app.domain.model.WorldEvent
import com.periodtrader.app.domain.model.YieldCurvePoint
import java.io.File
import java.time.LocalDate
import java.util.TreeMap
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Repository providing bundled real market history and live HTTP incremental sync for Real-time Mode. */
class MarketDataRepository(
    private val context: Context? = null,
    internal val cacheRoot: File? = context?.filesDir?.let { File(it, "market_cache") }
) : MarketDataLookup {
    private val loadMutex = Mutex()

    @Volatile
    private var specsById: Map<String, InstrumentSpec> = emptyMap()

    @Volatile
    private var orderedSpecs: List<InstrumentSpec> = emptyList()
    internal val barsById = ConcurrentHashMap<String, EpochDateSeries<DailyBar>>()

    @Volatile
    private var jgbCurve: EpochDateSeries<YieldCurvePoint> = EpochDateSeries.empty()

    @Volatile
    private var ustCurve: EpochDateSeries<YieldCurvePoint> = EpochDateSeries.empty()

    @Volatile
    internal var macroReleases: List<UsMacroObservation> = emptyList()

    @Volatile
    internal var worldEvents: List<WorldEvent> = emptyList()

    @Volatile
    internal var worldEventEpochDays: LongArray = LongArray(0)

    @Volatile
    private var commentaryByQuarter: Map<String, QuarterlyCommentary> = emptyMap()

    @Volatile
    var isLoaded: Boolean = false
        private set

    suspend fun ensureLoaded() {
        if (isLoaded) return
        loadMutex.withLock {
            if (!isLoaded) {
                val am = context?.assets
                if (am != null) {
                    val loaded = withContext(Dispatchers.IO) { MarketAssetLoader.loadFromAndroidAssets(am, cacheRoot) }
                    orderedSpecs = loaded.specs
                    specsById = loaded.specsById
                    barsById.clear()
                    barsById.putAll(loaded.barsById)
                    jgbCurve = loaded.jgbCurve
                    ustCurve = loaded.ustCurve
                    macroReleases = loaded.macroReleases
                    worldEvents = loaded.worldEvents
                    worldEventEpochDays = loaded.worldEventEpochDays
                    commentaryByQuarter = loaded.commentaryByQuarter
                    isLoaded = true
                }
            }
        }
    }

    override fun getSpec(instrumentId: String): InstrumentSpec? = specsById[instrumentId]

    override fun getAllSpecs(): List<InstrumentSpec> = orderedSpecs

    override fun getBarOnOrBefore(instrumentId: String, date: LocalDate): DailyBar? =
        barsById[instrumentId]?.floorValue(date.toEpochDay())

    override fun getDividendsBetween(instrumentId: String, fromExclusive: LocalDate, toInclusive: LocalDate): Double {
        val fromEpoch = fromExclusive.toEpochDay() + 1L
        val toEpoch = toInclusive.toEpochDay()
        return barsById[instrumentId]?.range(fromEpoch, toEpoch)?.sumOf { it.dividendPerUnit } ?: 0.0
    }

    override fun getJgbCurveOnOrBefore(date: LocalDate): YieldCurvePoint? = jgbCurve.floorValue(date.toEpochDay())

    override fun getUsTreasuryCurveOnOrBefore(date: LocalDate): YieldCurvePoint? =
        ustCurve.floorValue(date.toEpochDay())

    override fun getUsdJpyRateOnOrBefore(date: LocalDate): Double =
        getBarOnOrBefore("USDJPY", date)?.close ?: DEFAULT_USD_JPY

    override fun getQuarterlyCommentary(quarterKey: String): QuarterlyCommentary? = commentaryByQuarter[quarterKey]

    fun getDailyBarsForChart(instrumentId: String, date: LocalDate, limit: Int): List<DailyBar> {
        val spec = specsById[instrumentId]
        return when {
            spec == null -> emptyList()
            spec.assetClass != AssetClass.BOND -> barsById[instrumentId]?.tailUpTo(date.toEpochDay(), limit).orEmpty()
            else -> MarketAssetLoader.synthesizeBondBars(spec, date, limit, jgbCurve, ustCurve)
        }
    }

    companion object {
        private const val DEFAULT_USD_JPY = 150.0

        fun createInMemoryForTest(
            specs: List<InstrumentSpec>,
            bars: Map<String, List<DailyBar>>,
            jgbCurves: List<YieldCurvePoint> = emptyList(),
            ustCurves: List<YieldCurvePoint> = emptyList(),
            macro: List<UsMacroObservation> = emptyList(),
            events: List<WorldEvent> = emptyList(),
            commentaries: List<QuarterlyCommentary> = emptyList()
        ): MarketDataRepository = MarketDataRepository(null, null).apply {
            orderedSpecs = specs
            specsById = specs.associateBy { it.id }
            bars.forEach { (id, list) ->
                val map = TreeMap<Long, DailyBar>()
                list.forEach { map[it.date.toEpochDay()] = it }
                barsById[id] = EpochDateSeries.fromTreeMap(map)
            }
            jgbCurve = EpochDateSeries.fromTreeMap(
                TreeMap<Long, YieldCurvePoint>().apply {
                    jgbCurves.forEach { put(it.date.toEpochDay(), it) }
                }
            )
            ustCurve = EpochDateSeries.fromTreeMap(
                TreeMap<Long, YieldCurvePoint>().apply {
                    ustCurves.forEach { put(it.date.toEpochDay(), it) }
                }
            )
            macroReleases = macro
            worldEvents = events
            worldEventEpochDays = LongArray(events.size) { i ->
                runCatching { LocalDate.parse(events[i].date).toEpochDay() }.getOrDefault(0L)
            }
            commentaryByQuarter = commentaries.associateBy { it.quarter }
            isLoaded = true
        }
    }
}

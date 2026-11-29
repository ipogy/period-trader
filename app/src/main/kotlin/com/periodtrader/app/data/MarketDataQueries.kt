package com.periodtrader.app.data

import com.periodtrader.app.domain.engine.MarketDataLookup
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.UsMacroObservation
import com.periodtrader.app.domain.model.WorldEvent
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

private object QueryConst {
    const val LIVE_SYNC_MAX_CONCURRENCY = 4
}

/** Queries world events / US macro releases and refreshes recent live quotes for Realtime mode. */
fun isSpecTradableOn(spec: InstrumentSpec, date: LocalDate, lookup: MarketDataLookup): Boolean {
    val incOk = spec.inceptionDate?.let { !date.isBefore(LocalDate.parse(it)) } ?: true
    val issOk = spec.issueDate?.let { !date.isBefore(LocalDate.parse(it)) } ?: true
    val matOk = spec.maturityDate?.let { date.isBefore(LocalDate.parse(it)) } ?: true
    return incOk && issOk && matOk && TradingSimulationEngine.getQuoteNative(spec, date, lookup) > 0.0
}

fun MarketDataRepository.getWorldEventsBetween(fromDate: LocalDate, toDate: LocalDate): List<WorldEvent> {
    val fromEpoch = fromDate.toEpochDay()
    val toEpoch = toDate.toEpochDay()
    val events = worldEvents
    val epochs = worldEventEpochDays
    val out = ArrayList<WorldEvent>()
    for (i in events.indices) {
        val ep = if (i < epochs.size) {
            epochs[i]
        } else {
            runCatching { LocalDate.parse(events[i].date).toEpochDay() }.getOrDefault(0L)
        }
        if (ep in fromEpoch..toEpoch) out.add(events[i])
    }
    return out
}

fun MarketDataRepository.getUsMacroReleasesBetween(fromDate: LocalDate, toDate: LocalDate): List<UsMacroObservation> =
    macroReleases.filter { obs ->
        (!obs.nfpReleaseDate.isBefore(fromDate) && !obs.nfpReleaseDate.isAfter(toDate)) ||
            (!obs.cpiReleaseDate.isBefore(fromDate) && !obs.cpiReleaseDate.isAfter(toDate))
    }

fun MarketDataRepository.getLatestMacroUpTo(date: LocalDate): UsMacroObservation? =
    macroReleases.lastOrNull { !it.cpiReleaseDate.isAfter(date) || !it.nfpReleaseDate.isAfter(date) }

suspend fun MarketDataRepository.syncRecentLiveQuotes(daysRange: String = "3mo"): Int = withContext(Dispatchers.IO) {
    ensureLoaded()
    val cacheQuotesDir = cacheRoot?.let { File(it, "quotes").apply { mkdirs() } }
    val specs = getAllSpecs().filter { it.assetClass == AssetClass.ETF || it.assetClass == AssetClass.FX }
    val gate = Semaphore(QueryConst.LIVE_SYNC_MAX_CONCURRENCY)
    val results = coroutineScope {
        specs.map { spec ->
            async(Dispatchers.IO) {
                gate.withPermit {
                    val bars = runCatching { YahooLiveClient.fetchYahooRecentBars(spec.ticker, daysRange) }.getOrNull()
                    if (!bars.isNullOrEmpty()) {
                        val updates = bars.map { it.date.toEpochDay() to it }
                        val prev = barsById[spec.id] ?: EpochDateSeries.empty()
                        barsById[spec.id] = prev.mergeWith(updates)
                        cacheQuotesDir?.let { MarketDataCsvParsers.writeBarsCsv(File(it, "${spec.id}.csv"), bars) }
                        1
                    } else {
                        0
                    }
                }
            }
        }.awaitAll()
    }
    results.sum()
}

package com.periodtrader.app.data

import com.periodtrader.app.domain.model.DailyBar
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

internal object YahooLiveClient {
    private const val YAHOO_BASE = "https://query1.finance.yahoo.com/v8/finance/chart/"
    private const val USER_AGENT = "Mozilla/5.0 PeriodTrader/1.0"
    private const val HTTP_TIMEOUT_MS = 5_000
    private val json = Json { ignoreUnknownKeys = true }

    fun fetchYahooRecentBars(ticker: String, range: String): List<DailyBar> {
        val encoded = URLEncoder.encode(ticker, "UTF-8")
        val conn = (
            URL(
                "$YAHOO_BASE$encoded?range=$range&interval=1d&events=div"
            ).openConnection() as HttpURLConnection
            )
            .apply {
                connectTimeout = HTTP_TIMEOUT_MS
                readTimeout = HTTP_TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
            }
        val body = if (conn.responseCode == HttpURLConnection.HTTP_OK) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else {
            null
        }
        return if (body != null) parseChartPayload(body) else emptyList()
    }

    private fun parseChartPayload(body: String): List<DailyBar> {
        val root = json.parseToJsonElement(body).jsonObject
        val result = root["chart"]?.jsonObject?.get("result")?.jsonArray?.firstOrNull()?.jsonObject
        val ts = result?.get("timestamp")?.jsonArray
        val quote = result?.get("indicators")?.jsonObject?.get("quote")?.jsonArray?.firstOrNull()?.jsonObject
        val closes = quote?.get("close")?.jsonArray
        if (ts == null || quote == null || closes == null) return emptyList()

        val divByDate = extractDividendMap(result)
        val opens = quote["open"]?.jsonArray
        val highs = quote["high"]?.jsonArray
        val lows = quote["low"]?.jsonArray
        val vols = quote["volume"]?.jsonArray

        return ts.indices.mapNotNull { i ->
            buildBarAt(i, ts, opens, highs, lows, closes, vols, divByDate)
        }
    }

    private fun extractDividendMap(result: JsonObject): Map<LocalDate, Double> {
        val map = mutableMapOf<LocalDate, Double>()
        val divsObj = result["events"]?.jsonObject?.get("dividends") as? JsonObject
        divsObj?.values?.forEach { elem ->
            val obj = elem.jsonObject
            val tsSec = obj["date"]?.jsonPrimitive?.longOrNull ?: return@forEach
            val amt = obj["amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            val d = Instant.ofEpochSecond(tsSec).atZone(ZoneOffset.UTC).toLocalDate()
            map[d] = (map[d] ?: 0.0) + amt
        }
        return map
    }

    private fun buildBarAt(
        idx: Int,
        ts: JsonArray,
        opens: JsonArray?,
        highs: JsonArray?,
        lows: JsonArray?,
        closes: JsonArray,
        vols: JsonArray?,
        divMap: Map<LocalDate, Double>
    ): DailyBar? {
        val c = closes.getOrNull(idx)?.jsonPrimitive?.doubleOrNull
        val tSec = ts.getOrNull(idx)?.jsonPrimitive?.longOrNull
        if (c == null || c <= 0.0 || tSec == null) return null
        val d = Instant.ofEpochSecond(tSec).atZone(ZoneOffset.UTC).toLocalDate()
        val o = opens?.getOrNull(idx)?.jsonPrimitive?.doubleOrNull ?: c
        val h = highs?.getOrNull(idx)?.jsonPrimitive?.doubleOrNull ?: maxOf(o, c)
        val l = lows?.getOrNull(idx)?.jsonPrimitive?.doubleOrNull ?: minOf(o, c)
        val v = vols?.getOrNull(idx)?.jsonPrimitive?.longOrNull ?: 0L
        return DailyBar(d, o, h, l, c, v, divMap[d] ?: 0.0)
    }
}

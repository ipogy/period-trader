package com.periodtrader.app.data

import com.periodtrader.app.domain.model.CurveArrays
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.UsMacroObservation
import com.periodtrader.app.domain.model.YieldCurvePoint
import java.io.BufferedReader
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.time.LocalDate

internal object MarketDataCsvParsers {
    private const val CSV_MACRO_MIN_COLS = 7
    private const val IO_BUFFER_BYTES = 32_768
    private const val EXPECTED_QUOTE_ROWS = 5120
    private const val IDX_NFP_DT = 1
    private const val IDX_NFP_CHG = 2
    private const val IDX_UNEMP = 3
    private const val IDX_CPI_DT = 4
    private const val IDX_CPI_YOY = 5
    private const val IDX_CPI_PREV = 6
    private val JGB_TENORS = doubleArrayOf(1.0, 2.0, 5.0, 10.0, 20.0, 30.0)
    private val UST_TENORS = doubleArrayOf(0.25, 1.0, 2.0, 5.0, 10.0, 20.0, 30.0)

    fun parseQuoteCsvInto(stream: InputStream, builder: EpochDateSeries.Builder<DailyBar>) {
        BufferedReader(InputStreamReader(stream, Charsets.UTF_8), IO_BUFFER_BYTES).use { reader ->
            reader.readLine()
            var line = reader.readLine()
            while (line != null) {
                parseQuoteRowFast(line)?.let { bar -> builder.add(bar.date.toEpochDay(), bar) }
                line = reader.readLine()
            }
        }
    }

    private fun parseQuoteRowFast(line: String): DailyBar? {
        val c0 = line.indexOf(',')
        val c1 = if (c0 > 0) line.indexOf(',', c0 + 1) else -1
        val c2 = if (c1 > 0) line.indexOf(',', c1 + 1) else -1
        val c3 = if (c2 > 0) line.indexOf(',', c2 + 1) else -1
        val c4 = if (c3 > 0) line.indexOf(',', c3 + 1) else -1
        val c5 = if (c4 > 0) line.indexOf(',', c4 + 1) else -1
        var out: DailyBar? = null
        if (c5 > 0) {
            val d = AsciiCsvReaders.parseIsoDateFast(line, c0)
            val o = AsciiCsvReaders.parseDoubleSlice(line, c0 + 1, c1)
            val c = AsciiCsvReaders.parseDoubleSlice(line, c3 + 1, c4)
            if (d != null && o != null && c != null) {
                out = DailyBar(
                    date = d,
                    open = o,
                    high = AsciiCsvReaders.parseDoubleSlice(line, c1 + 1, c2) ?: o,
                    low = AsciiCsvReaders.parseDoubleSlice(line, c2 + 1, c3) ?: o,
                    close = c,
                    volume = AsciiCsvReaders.parseLongSlice(line, c4 + 1, c5) ?: 0L,
                    dividendPerUnit = AsciiCsvReaders.parseDoubleSlice(line, c5 + 1, line.length) ?: 0.0
                )
            }
        }
        return out
    }

    fun writeBarsCsv(file: File, bars: List<DailyBar>) {
        file.bufferedWriter().use { w ->
            w.appendLine("date,o,h,l,c,v,div")
            bars.forEach { b ->
                w.appendLine("${b.date},${b.open},${b.high},${b.low},${b.close},${b.volume},${b.dividendPerUnit}")
            }
        }
    }

    fun parseJgbYields(stream: InputStream): EpochDateSeries<YieldCurvePoint> = parseYieldTableFast(stream, JGB_TENORS)

    fun parseUstYields(stream: InputStream): EpochDateSeries<YieldCurvePoint> = parseYieldTableFast(stream, UST_TENORS)

    private fun parseYieldTableFast(stream: InputStream, tenors: DoubleArray): EpochDateSeries<YieldCurvePoint> {
        val builder = EpochDateSeries.builder<YieldCurvePoint>(EXPECTED_QUOTE_ROWS)
        val scratchT = DoubleArray(tenors.size)
        val scratchY = DoubleArray(tenors.size)
        BufferedReader(InputStreamReader(stream, Charsets.UTF_8), IO_BUFFER_BYTES).use { reader ->
            reader.readLine()
            var line = reader.readLine()
            while (line != null) {
                parseYieldRowFast(line, tenors, scratchT, scratchY)?.let { pt ->
                    builder.add(pt.date.toEpochDay(), pt)
                }
                line = reader.readLine()
            }
        }
        return builder.build()
    }

    private fun parseYieldRowFast(
        line: String,
        tenors: DoubleArray,
        scratchT: DoubleArray,
        scratchY: DoubleArray
    ): YieldCurvePoint? {
        val firstComma = line.indexOf(',')
        val d = if (firstComma > 0) AsciiCsvReaders.parseIsoDateFast(line, firstComma) else null
        var result: YieldCurvePoint? = null
        if (d != null) {
            var count = 0
            var colStart = firstComma + 1
            val len = line.length
            for (i in tenors.indices) {
                if (colStart > len) break
                val nextComma = line.indexOf(',', colStart)
                val colEnd = if (nextComma >= 0) nextComma else len
                AsciiCsvReaders.parseDoubleSlice(line, colStart, colEnd)?.let { yVal ->
                    scratchT[count] = tenors[i]
                    scratchY[count] = yVal
                    count++
                }
                colStart = if (nextComma >= 0) nextComma + 1 else len + 1
            }
            if (count > 0) {
                result = YieldCurvePoint(d, fastArrays = CurveArrays(scratchT.copyOf(count), scratchY.copyOf(count)))
            }
        }
        return result
    }

    fun parseUsMacroCsv(stream: InputStream): List<UsMacroObservation> =
        BufferedReader(InputStreamReader(stream, Charsets.UTF_8), IO_BUFFER_BYTES).useLines { lines ->
            lines.drop(1).mapNotNull { parseMacroRow(it) }.toList()
        }

    private fun parseMacroRow(line: String): UsMacroObservation? {
        val p = line.split(',')
        var result: UsMacroObservation? = null
        if (p.size >= CSV_MACRO_MIN_COLS) {
            val nfpD = runCatching { LocalDate.parse(p[IDX_NFP_DT]) }.getOrNull()
            val cpiD = runCatching { LocalDate.parse(p[IDX_CPI_DT]) }.getOrNull()
            val rawNums = listOf(p[IDX_NFP_CHG], p[IDX_UNEMP], p[IDX_CPI_YOY], p[IDX_CPI_PREV])
            val nums = rawNums.mapNotNull { it.toDoubleOrNull() }
            if (nfpD != null && cpiD != null && nums.size == rawNums.size) {
                val iter = nums.iterator()
                result = UsMacroObservation(p[0], nfpD, iter.next(), iter.next(), cpiD, iter.next(), iter.next())
            }
        }
        return result
    }
}

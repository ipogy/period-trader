package com.periodtrader.app.data

import java.time.LocalDate

internal object AsciiCsvReaders {
    private const val ISO_DATE_LEN = 10
    private const val DASH_POS_1 = 4
    private const val DASH_POS_2 = 7
    private const val Y1_IDX = 0
    private const val Y2_IDX = 1
    private const val Y3_IDX = 2
    private const val Y4_IDX = 3
    private const val M1_IDX = 5
    private const val M2_IDX = 6
    private const val D1_IDX = 8
    private const val D2_IDX = 9
    private const val TEN = 10
    private const val HUNDRED = 100
    private const val THOUSAND = 1000
    private const val MIN_MONTH = 1
    private const val MAX_MONTH = 12
    private const val MIN_DAY = 1
    private const val MAX_DAY = 31
    private const val MAX_FAST_DIGITS = 15

    fun parseIsoDateFast(line: String, endIdx: Int): LocalDate? {
        val fastOk = endIdx == ISO_DATE_LEN &&
            line[DASH_POS_1] == '-' &&
            line[DASH_POS_2] == '-'
        return if (fastOk) {
            val y = digit4(line)
            val m = digit2(line, M1_IDX, M2_IDX)
            val d = digit2(line, D1_IDX, D2_IDX)
            if (y >= 0 && m in MIN_MONTH..MAX_MONTH && d in MIN_DAY..MAX_DAY) {
                runCatching { LocalDate.of(y, m, d) }.getOrNull()
            } else {
                null
            }
        } else if (endIdx > 0) {
            runCatching { LocalDate.parse(line.substring(0, endIdx).trim()) }.getOrNull()
        } else {
            null
        }
    }

    fun parseDoubleSlice(line: String, rawStart: Int, rawEnd: Int): Double? {
        val bounds = trimBounds(line, rawStart, rawEnd)
        val s = bounds.first
        val e = bounds.second
        if (s >= e) return null
        val parsed = tryFastDouble(line, s, e)
        return parsed ?: runCatching { line.substring(s, e).toDouble() }.getOrNull()
    }

    fun parseLongSlice(line: String, rawStart: Int, rawEnd: Int): Long? {
        val bounds = trimBounds(line, rawStart, rawEnd)
        var s = bounds.first
        val e = bounds.second
        var acc = 0L
        var valid = s < e
        val neg = valid && line[s] == '-'
        if (valid && (neg || line[s] == '+')) s++
        valid = valid && s < e
        while (valid && s < e) {
            val d = line[s++] - '0'
            if (d in 0 until TEN) acc = acc * TEN + d else valid = false
        }
        return if (valid) (if (neg) -acc else acc) else null
    }

    private fun trimBounds(line: String, rawStart: Int, rawEnd: Int): Pair<Int, Int> {
        var s = rawStart
        var e = rawEnd
        while (s < e && line[s] <= ' ') s++
        while (e > s && line[e - 1] <= ' ') e--
        return s to e
    }

    private fun tryFastDouble(line: String, start: Int, end: Int): Double? {
        var i = start
        val neg = line[i] == '-'
        if (neg || line[i] == '+') i++
        var digits = 0
        var dotSeen = false
        var mantissa = 0L
        var scale = 1.0
        var fastValid = i < end
        while (fastValid && i < end) {
            val ch = line[i++]
            when {
                ch in '0'..'9' -> {
                    digits++
                    if (digits > MAX_FAST_DIGITS) {
                        fastValid = false
                    } else {
                        mantissa = mantissa * TEN + (ch - '0')
                        if (dotSeen) scale *= TEN
                    }
                }
                ch == '.' && !dotSeen -> dotSeen = true
                else -> fastValid = false
            }
        }
        return if (fastValid && digits > 0) {
            val raw = mantissa.toDouble() / scale
            if (neg) -raw else raw
        } else {
            null
        }
    }

    private fun digit4(s: String): Int {
        val d0 = s[Y1_IDX] - '0'
        val d1 = s[Y2_IDX] - '0'
        val d2 = s[Y3_IDX] - '0'
        val d3 = s[Y4_IDX] - '0'
        val ok = d0 in 0 until TEN && d1 in 0 until TEN && d2 in 0 until TEN && d3 in 0 until TEN
        return if (ok) d0 * THOUSAND + d1 * HUNDRED + d2 * TEN + d3 else -1
    }

    private fun digit2(s: String, idx1: Int, idx2: Int): Int {
        val d0 = s[idx1] - '0'
        val d1 = s[idx2] - '0'
        return if (d0 in 0 until TEN && d1 in 0 until TEN) d0 * TEN + d1 else -1
    }
}

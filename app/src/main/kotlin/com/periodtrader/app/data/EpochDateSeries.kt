package com.periodtrader.app.data

import java.util.Arrays
import java.util.TreeMap
import kotlin.math.max

/**
 * Compact sorted-by-epochDay container enabling O(log N) floor/ceil binary search and
 * zero-copy bounded tail slices without TreeMap node overhead.
 */
internal class EpochDateSeries<T>(private val epochDays: LongArray, private val values: List<T>) {
    val size: Int
        get() = epochDays.size

    fun isEmpty(): Boolean = epochDays.isEmpty()

    fun floorValue(targetEpochDay: Long): T? {
        val idx = floorIndex(targetEpochDay)
        return if (idx >= 0) values[idx] else null
    }

    fun floorIndex(targetEpochDay: Long): Int {
        if (epochDays.isEmpty()) return -1
        val pos = Arrays.binarySearch(epochDays, targetEpochDay)
        return if (pos >= 0) pos else (-pos - 1) - 1
    }

    fun ceilIndex(targetEpochDay: Long): Int {
        if (epochDays.isEmpty()) return 0
        val pos = Arrays.binarySearch(epochDays, targetEpochDay)
        return if (pos >= 0) pos else -pos - 1
    }

    fun range(fromEpochInclusive: Long, toEpochInclusive: Long): List<T> {
        var result: List<T> = emptyList()
        if (epochDays.isNotEmpty() && fromEpochInclusive <= toEpochInclusive) {
            val start = ceilIndex(fromEpochInclusive)
            val end = floorIndex(toEpochInclusive)
            if (start <= end) {
                result = values.subList(start, end + 1)
            }
        }
        return result
    }

    fun tailUpTo(toEpochInclusive: Long, limit: Int): List<T> {
        var result: List<T> = emptyList()
        if (epochDays.isNotEmpty() && limit > 0) {
            val end = floorIndex(toEpochInclusive)
            if (end >= 0) {
                val start = max(0, end - limit + 1)
                result = values.subList(start, end + 1).toList()
            }
        }
        return result
    }

    fun tailInRange(fromEpochInclusive: Long, toEpochInclusive: Long, limit: Int): List<T> {
        var result: List<T> = emptyList()
        if (epochDays.isNotEmpty() && limit > 0 && fromEpochInclusive <= toEpochInclusive) {
            val startBound = ceilIndex(fromEpochInclusive)
            val end = floorIndex(toEpochInclusive)
            if (startBound <= end) {
                val start = max(startBound, end - limit + 1)
                result = values.subList(start, end + 1).toList()
            }
        }
        return result
    }

    fun mergeWith(updates: List<Pair<Long, T>>): EpochDateSeries<T> {
        if (updates.isEmpty()) return this
        val merged = TreeMap<Long, T>()
        for (i in epochDays.indices) merged[epochDays[i]] = values[i]
        updates.forEach { (epoch, value) -> merged[epoch] = value }
        return fromTreeMap(merged)
    }

    companion object {
        private const val INITIAL_CAP = 128

        fun <T> empty(): EpochDateSeries<T> = EpochDateSeries(LongArray(0), emptyList())

        fun <T> fromTreeMap(map: TreeMap<Long, T>): EpochDateSeries<T> {
            val epochs = LongArray(map.size)
            val list = ArrayList<T>(map.size)
            var idx = 0
            map.forEach { (k, v) ->
                epochs[idx++] = k
                list.add(v)
            }
            return EpochDateSeries(epochs, list)
        }

        fun <T> builder(expectedCapacity: Int = INITIAL_CAP): Builder<T> = Builder(expectedCapacity)
    }

    class Builder<T>(expectedCapacity: Int) {
        private var epochs = LongArray(max(2, expectedCapacity))
        private val list = ArrayList<T>(max(2, expectedCapacity))
        private var count = 0
        private var prevEpoch = Long.MIN_VALUE
        private var isSortedUnique = true

        fun add(epochDay: Long, value: T) {
            if (epochDay <= prevEpoch) isSortedUnique = false
            prevEpoch = epochDay
            if (count == epochs.size) epochs = epochs.copyOf(epochs.size * 2)
            epochs[count++] = epochDay
            list.add(value)
        }

        fun build(): EpochDateSeries<T> = when {
            count == 0 -> empty()
            isSortedUnique -> EpochDateSeries(epochs.copyOf(count), list)
            else -> {
                val ordered = TreeMap<Long, T>()
                for (i in 0 until count) ordered[epochs[i]] = list[i]
                fromTreeMap(ordered)
            }
        }
    }
}

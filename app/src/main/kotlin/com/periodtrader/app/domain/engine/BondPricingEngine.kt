package com.periodtrader.app.domain.engine

import com.periodtrader.app.domain.model.BondValuation
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.YieldCurvePoint
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.pow

/**
 * Secondary-market sovereign bond valuation engine powered by official MOF JGB & US Treasury yield curves.
 * Prices outstanding bonds dynamically via semi-annual cash-flow discounting and accrued interest calculation.
 */
object BondPricingEngine {
    private const val PERCENT_DIVISOR = 100.0
    private const val PAR_PRICE = 100.0
    private const val DAYS_PER_YEAR = 365.25
    private const val COUPONS_PER_YEAR = 2.0
    private const val MONTHS_PER_COUPON = 6L
    private const val DEFAULT_TENOR_YEARS = 10L
    private const val MIN_REMAINING_YEARS = 0.02
    private const val DEFAULT_YIELD_PCT = 2.0
    private const val MIN_SEMI_RATE_FLOOR = -0.95

    /** Interpolates the sovereign yield curve (%) for a given maturity in years. */
    fun interpolateYieldPct(curve: YieldCurvePoint?, remainingYears: Double): Double {
        val arrays = curve?.fastArrays
        if (arrays != null && arrays.tenors.isNotEmpty()) {
            return interpolateFastArrays(arrays.tenors, arrays.yields, remainingYears)
        }
        val sorted = curve?.yieldsByTenorYears?.entries?.sortedBy { it.key }.orEmpty()
        var resolved = DEFAULT_YIELD_PCT
        if (sorted.isNotEmpty()) {
            resolved =
                when {
                    remainingYears <= sorted.first().key -> sorted.first().value
                    remainingYears >= sorted.last().key -> sorted.last().value
                    else -> interpolateSegment(sorted, remainingYears)
                }
        }
        return resolved
    }

    private fun interpolateFastArrays(tenors: DoubleArray, yields: DoubleArray, targetYear: Double): Double {
        val n = tenors.size
        var out = yields[n - 1]
        if (targetYear <= tenors[0]) {
            out = yields[0]
        } else if (targetYear < tenors[n - 1]) {
            for (i in 0 until n - 1) {
                val leftT = tenors[i]
                val rightT = tenors[i + 1]
                if (targetYear <= rightT && rightT > leftT) {
                    val weight = (targetYear - leftT) / (rightT - leftT)
                    out = yields[i] + weight * (yields[i + 1] - yields[i])
                    break
                }
            }
        }
        return out
    }

    private fun interpolateSegment(sorted: List<Map.Entry<Double, Double>>, targetYear: Double): Double {
        var out = sorted.last().value
        for (i in 0 until sorted.size - 1) {
            val left = sorted[i]
            val right = sorted[i + 1]
            if (targetYear in left.key..right.key && right.key > left.key) {
                val weight = (targetYear - left.key) / (right.key - left.key)
                out = left.value + weight * (right.value - left.value)
                break
            }
        }
        return out
    }

    /**
     * Computes clean price (% of par), accrued interest (% of par), dirty price (% of par),
     * and YTM (%) on [valuationDate] using the nearest prior sovereign yield curve.
     */
    fun priceBond(spec: InstrumentSpec, valuationDate: LocalDate, curve: YieldCurvePoint?): BondValuation {
        val maturity = spec.maturityDate?.let { LocalDate.parse(it) } ?: valuationDate.plusYears(1)
        if (!valuationDate.isBefore(maturity)) {
            return BondValuation(
                cleanPricePerFaceUnit = PAR_PRICE,
                accruedInterestPerFaceUnit = 0.0,
                dirtyPricePerFaceUnit = PAR_PRICE,
                yieldToMaturityPct = 0.0,
                remainingYears = 0.0,
                isMatured = true
            )
        }

        val daysRemaining = ChronoUnit.DAYS.between(valuationDate, maturity).toDouble()
        val remainingYears = max(MIN_REMAINING_YEARS, daysRemaining / DAYS_PER_YEAR)
        val ytmPct = interpolateYieldPct(curve, remainingYears)
        val semiCouponPct = spec.couponRatePct / COUPONS_PER_YEAR

        var couponDatesCount = 0
        var cursor = maturity
        while (cursor.isAfter(valuationDate)) {
            couponDatesCount += 1
            cursor = cursor.minusMonths(MONTHS_PER_COUPON)
        }
        val nextCouponDate = cursor.plusMonths(MONTHS_PER_COUPON)
        val periodDays = max(1L, ChronoUnit.DAYS.between(cursor, nextCouponDate)).toDouble()
        val accruedDays = max(0L, ChronoUnit.DAYS.between(cursor, valuationDate)).toDouble()
        val fracSincePrev = (accruedDays / periodDays).coerceIn(0.0, 1.0)

        val dirtyPv =
            discountCashFlows(
                couponCount = couponDatesCount,
                fracToNext = 1.0 - fracSincePrev,
                semiRate = ytmPct / PERCENT_DIVISOR / COUPONS_PER_YEAR,
                semiCouponPct = semiCouponPct
            )
        val accrued = semiCouponPct * fracSincePrev
        val clean = (dirtyPv - accrued).coerceAtLeast(1.0)
        return BondValuation(
            cleanPricePerFaceUnit = clean,
            accruedInterestPerFaceUnit = accrued,
            dirtyPricePerFaceUnit = clean + accrued,
            yieldToMaturityPct = ytmPct,
            remainingYears = remainingYears,
            isMatured = false
        )
    }

    private fun discountCashFlows(
        couponCount: Int,
        fracToNext: Double,
        semiRate: Double,
        semiCouponPct: Double
    ): Double {
        val effectiveSemiRate = if (semiRate > MIN_SEMI_RATE_FLOOR) semiRate else 0.0
        var pv = 0.0
        for (k in 0 until couponCount) {
            val factor = (1.0 + effectiveSemiRate).pow(fracToNext + k.toDouble())
            pv += semiCouponPct / factor
            if (k == couponCount - 1) {
                pv += PAR_PRICE / factor
            }
        }
        return pv
    }

    /** Counts semi-annual coupon payment dates falling strictly in (startDate, endDate] up to maturity. */
    fun countCouponPaymentsInPeriod(spec: InstrumentSpec, startDate: LocalDate, endDate: LocalDate): Int {
        val maturity = spec.maturityDate?.let { LocalDate.parse(it) }
        var count = 0
        if (maturity != null) {
            val issue = spec.issueDate?.let { LocalDate.parse(it) } ?: maturity.minusYears(DEFAULT_TENOR_YEARS)
            val effectiveEnd = if (endDate.isAfter(maturity)) maturity else endDate
            if (effectiveEnd.isAfter(startDate)) {
                var cursor: LocalDate = maturity
                while (cursor.isAfter(startDate) && !cursor.isBefore(issue)) {
                    if (!cursor.isAfter(effectiveEnd)) {
                        count += 1
                    }
                    cursor = cursor.minusMonths(MONTHS_PER_COUPON)
                }
            }
        }
        return count
    }
}

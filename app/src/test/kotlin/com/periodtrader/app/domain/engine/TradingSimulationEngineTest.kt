package com.periodtrader.app.domain.engine

import com.periodtrader.app.data.IronmanSaveRepository
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.AssetRegion
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.PositionLot
import com.periodtrader.app.domain.model.QuarterlyCommentary
import com.periodtrader.app.domain.model.ScenarioPreset
import com.periodtrader.app.domain.model.SurplusPlanStep
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.domain.model.TradeInterval
import com.periodtrader.app.domain.model.TradingRuleMode
import com.periodtrader.app.domain.model.YieldCurvePoint
import com.periodtrader.app.ui.state.SetupForecastCalculator
import java.nio.file.Files
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TradingSimulationEngineTest {
    private fun sampleSpecs(): List<InstrumentSpec> = listOf(
        InstrumentSpec("SPY", "SPY", "SPDR S&P 500 ETF", AssetClass.ETF, AssetRegion.US, "指数", "USD", "株"),
        InstrumentSpec(
            id = "USDJPY",
            ticker = "USD/JPY",
            nameJa = "米ドル/円",
            assetClass = AssetClass.FX,
            region = AssetRegion.FX,
            sectorJa = "為替",
            currency = "JPY",
            unitLabel = "通貨",
            swapLongJpyPer10kDay = 150.0,
            swapShortJpyPer10kDay = -180.0,
            spreadPips = 0.4
        ),
        InstrumentSpec(
            id = "UST_10Y_33",
            ticker = "UST 10Y",
            nameJa = "米国10年既発国債",
            assetClass = AssetClass.BOND,
            region = AssetRegion.US,
            sectorJa = "米国国債",
            currency = "USD",
            unitLabel = "枚($100)",
            couponRatePct = 4.0,
            issueDate = "2023-05-15",
            maturityDate = "2033-05-15",
            faceUnitValue = 100.0,
            couponMonths = listOf(5, 11),
            yieldCurveSource = "UST"
        )
    )

    private fun sampleRepo(): MarketDataRepository {
        val dStart = LocalDate.of(2023, 6, 30)
        val dEnd = LocalDate.of(2023, 9, 29)
        val spyBars = listOf(
            DailyBar(dStart, 400.0, 405.0, 398.0, 400.0, 1000L, 0.0),
            DailyBar(LocalDate.of(2023, 9, 22), 418.0, 421.0, 416.0, 420.0, 1200L, 1.5),
            DailyBar(dEnd, 420.0, 442.0, 419.0, 440.0, 1300L, 0.0)
        )
        val fxBars = listOf(
            DailyBar(dStart, 140.0, 141.0, 139.0, 140.0, 0L, 0.0),
            DailyBar(dEnd, 140.0, 146.0, 140.0, 145.0, 0L, 0.0)
        )
        val ustCurves = listOf(
            YieldCurvePoint(dStart, mapOf(2.0 to 4.8, 10.0 to 3.8, 20.0 to 4.1)),
            YieldCurvePoint(dEnd, mapOf(2.0 to 5.0, 10.0 to 4.5, 20.0 to 4.8))
        )
        return MarketDataRepository.createInMemoryForTest(
            specs = sampleSpecs(),
            bars = mapOf("SPY" to spyBars, "USDJPY" to fxBars),
            ustCurves = ustCurves,
            commentaries = listOf(QuarterlyCommentary("2023-Q3", "Q3 Report", "Test Analyst Excerpt"))
        )
    }

    @Test
    fun bondPricing_yieldIncreaseLowersCleanPriceAndAccumulatesAccrued() {
        val repo = sampleRepo()
        val bond = repo.getSpec("UST_10Y_33")!!
        val valLowYield = BondPricingEngine.priceBond(
            bond,
            LocalDate.of(2023, 6, 30),
            repo.getUsTreasuryCurveOnOrBefore(LocalDate.of(2023, 6, 30))
        )
        val valHighYield = BondPricingEngine.priceBond(
            bond,
            LocalDate.of(2023, 9, 29),
            repo.getUsTreasuryCurveOnOrBefore(LocalDate.of(2023, 9, 29))
        )
        assertTrue(valLowYield.cleanPricePerFaceUnit > valHighYield.cleanPricePerFaceUnit)
        assertTrue(valHighYield.accruedInterestPerFaceUnit > valLowYield.accruedInterestPerFaceUnit)
    }

    @Test
    fun holidayFallback_selectsNearestPriorFriday() {
        val repo = sampleRepo()
        val sunday = LocalDate.of(2023, 7, 2)
        val resolved = TradingSimulationEngine.findNearestPriorBusinessDate(sunday, repo)
        assertEquals(LocalDate.of(2023, 6, 30), resolved)
    }

    @Test
    fun tradingRules_enforcesRule1AndRule2AndRule3Permissions() {
        val repo = sampleRepo()
        val spy = repo.getSpec("SPY")!!
        val r1NoPos = OrderEstimatorEngine.allowedActionsFor(TradingRuleMode.SPOT_SELL_HELD_ONLY, spy, null)
        assertEquals(setOf(OrderAction.BUY), r1NoPos)

        val r2Any = OrderEstimatorEngine.allowedActionsFor(TradingRuleMode.ACCUMULATE_BUY_ONLY, spy, null)
        assertEquals(setOf(OrderAction.BUY), r2Any)

        val r3NoPos = OrderEstimatorEngine.allowedActionsFor(TradingRuleMode.MARGIN_FX_FULL, spy, null)
        assertTrue(r3NoPos.contains(OrderAction.BUY))
        assertTrue(r3NoPos.contains(OrderAction.SHORT_SELL))
        assertFalse(r3NoPos.contains(OrderAction.SELL_HOLDING))

        val cfgNoLev = baseConfig(TradingRuleMode.SPOT_SELL_HELD_ONLY, lev = true)
        assertFalse(cfgNoLev.effectiveLeverageAllowed)
        assertEquals(1.0, OrderEstimatorEngine.maxAllowedLeverage(cfgNoLev, repo.getSpec("USDJPY")!!), 0.001)
    }

    @Test
    fun advanceTurn_separatesSurplusDepositFromPureInvestmentProfitAndPersists() = runTest {
        val repo = sampleRepo()
        val cfg = baseConfig(TradingRuleMode.MARGIN_FX_FULL, lev = true).copy(
            interval = TradeInterval.THREE_MONTHS,
            initialCapitalJpy = 1_000_000.0,
            surplusPlanEnabled = true,
            surplusSteps = listOf(
                SurplusPlanStep("s1", 1, null, 20_000.0, labelJa = "月2万円")
            )
        )
        var slot = TradingSimulationEngine.createNewSaveSlot(0, cfg, repo, 1000L)
        val spy = repo.getSpec("SPY")!!
        // Queue 5 shares of SPY at $400 * 140 = 280,000 JPY (no leverage)
        slot = OrderEstimatorEngine.addOrReplaceQueuedOrder(slot, spy, OrderAction.BUY, 5.0, 1.0, repo)
        val after = TradingSimulationEngine.advanceTurn(slot, repo, 2000L)

        // 3-month turn applies 3 * 20,000 = 60,000 deposit
        val snap = after.history.last()
        assertEquals(60_000.0, snap.depositJpy, 1.0)
        assertEquals(1_060_000.0, after.cumulativePrincipalJpy, 1.0)
        // Pure return strictly excludes 60,000 deposit
        assertEquals(snap.endingEquityJpy - snap.startingEquityJpy - snap.depositJpy, snap.pureReturnJpy, 0.5)
        // Dividends collected in period and taxed at 20.315%
        assertTrue(snap.incomeDeltaJpy > 0.0)
        assertTrue(snap.taxDeltaJpy > 0.0)
        assertEquals("2023-Q3", snap.analystQuarterKey)

        // Verify atomic Ironman disk persistence
        val tmpDir = Files.createTempDirectory("pt_save_test").toFile()
        val saveRepo = IronmanSaveRepository(tmpDir)
        saveRepo.saveSlot(after)
        saveRepo.loadAll()
        assertEquals(after.currentTurn, saveRepo.slots.value[0]?.currentTurn)
        assertEquals(after.cashJpy, saveRepo.slots.value[0]?.cashJpy ?: 0.0, 0.01)
    }

    @Test
    fun fxDotenOrder_sumsCloseAndOpenFeesAndReportsMaintenanceMargin() {
        val repo = sampleRepo()
        val usdjpy = repo.getSpec("USDJPY")!!
        val cfg = baseConfig(TradingRuleMode.MARGIN_FX_FULL, lev = true).copy(initialCapitalJpy = 1_500_000.0)
        val slot = TradingSimulationEngine.createNewSaveSlot(0, cfg, repo, 1000L).copy(
            currentDateIso = "2023-09-29",
            cashJpy = 1_220_000.0,
            positions = mapOf(
                "USDJPY" to PositionLot(
                    instrumentId = "USDJPY",
                    instrumentNameJa = "米ドル/円",
                    ticker = "USD/JPY",
                    assetClass = AssetClass.FX,
                    currency = "JPY",
                    quantity = 10_000.0,
                    isShort = false,
                    avgEntryPriceNative = 140.0,
                    avgEntryFxRate = 1.0,
                    marginPostedJpy = 280_000.0,
                    leverageUsed = 5.0,
                    isLeveraged = true
                )
            )
        )
        val est = OrderEstimatorEngine.estimateOrder(slot, usdjpy, OrderAction.DOTEN_REVERSE, 20_000.0, 5.0, repo)
        assertEquals(4_350_000.0, est.grossJpy, 0.1)
        assertEquals(60.0, est.estimatedFeeJpy, 0.01)
        assertEquals(580_000.0, est.marginRequiredJpy, 0.1)
        // closeProceeds = 280,000 + (50,000 - 20) * (1 - 0.20315) = 319,826.563
        // netCashDelta = 580,000 + 40 - 319,826.563 = 260,213.437
        assertEquals(319_826.56, est.closeProceedsJpy, 0.1)
        assertEquals(260_213.44, est.netCashDeltaRequiredJpy, 0.1)
        assertEquals(500.0, est.maintenanceMarginPct ?: 0.0, 0.1)
        assertEquals(168.2, est.liquidationPriceNative ?: 0.0, 0.01)
        assertTrue(est.entersLeverageTerritory)
    }

    @Test
    fun setupForecastCalculator_forecastsTurnsAndCumulativePrincipalWithSurplus() {
        val cfg = baseConfig(TradingRuleMode.SPOT_SELL_HELD_ONLY, lev = false).copy(
            startDateIso = "2023-01-04",
            endDateIso = "2023-07-04",
            interval = TradeInterval.THREE_MONTHS,
            initialCapitalJpy = 1_000_000.0,
            surplusPlanEnabled = true,
            surplusSteps = listOf(SurplusPlanStep("s1", 1, null, 30_000.0, labelJa = "月3万円"))
        )
        val turns = SetupForecastCalculator.estimateTurnCount(cfg)
        val total = SetupForecastCalculator.forecastTotalPrincipalJpy(cfg)
        assertEquals(2, turns)
        assertEquals(1_180_000.0, total, 0.1)
    }

    @Test
    fun realtimeSlot_unlocksTurn1ThenLocksAndTracksLumpSumAndNoSpoiler() {
        val repo = sampleRepo()
        val rtCfg = baseConfig(TradingRuleMode.SPOT_SELL_HELD_ONLY, lev = false).copy(
            timeMode = TimeProgressionMode.REALTIME_SYNC,
            interval = TradeInterval.ONE_MONTH
        )
        val slot = TradingSimulationEngine.createNewSaveSlot(0, rtCfg, repo, 1_000_000L)
        assertEquals(null, slot.nextRealUnlockEpochMs)

        val d1 = LocalDate.of(2023, 6, 30)
        val d2 = LocalDate.of(2023, 7, 31)
        val histCfg = baseConfig(TradingRuleMode.MARGIN_FX_FULL, lev = true).copy(
            startDateIso = d1.toString(),
            endDateIso = "2024-06-30",
            interval = TradeInterval.THREE_MONTHS,
            surplusPlanEnabled = true,
            surplusSteps = listOf(SurplusPlanStep("s1", 1, null, 20_000.0, labelJa = "積立"))
        )
        val histRepo = MarketDataRepository.createInMemoryForTest(
            specs = sampleSpecs(),
            bars = mapOf(
                "SPY" to listOf(
                    DailyBar(d1, 400.0, 402.0, 399.0, 400.0, 1000L),
                    DailyBar(d2, 410.0, 412.0, 409.0, 410.0, 1000L)
                ),
                "USDJPY" to listOf(
                    DailyBar(d1, 140.0, 140.0, 140.0, 140.0, 0L),
                    DailyBar(d2, 140.0, 140.0, 140.0, 140.0, 0L)
                )
            ),
            commentaries = listOf(
                QuarterlyCommentary("2023-Q2", "Q2", "Q2 Passed"),
                QuarterlyCommentary("2023-Q3", "Q3", "Future Spoiler")
            )
        )
        val t1Slot = TradingSimulationEngine.createNewSaveSlot(
            0,
            histCfg,
            histRepo,
            1000L
        ).copy(nextTurnDateIso = d2.toString())
        val after1 = TradingSimulationEngine.advanceTurn(t1Slot, histRepo, 2000L)
        assertEquals("2023-Q2", after1.history.last().analystQuarterKey)
    }

    @Test
    fun dotenWithLoss_deductsRealizedLossInEstimateAndStopOutMatchesFloor() {
        val repo = sampleRepo()
        val usdjpy = repo.getSpec("USDJPY")!!
        val cfg = baseConfig(TradingRuleMode.MARGIN_FX_FULL, lev = true).copy(initialCapitalJpy = 1_500_000.0)
        // Bought 10,000 USDJPY at 150, now at 145 -> -50,000 unrealized loss on 300,000 margin
        val slot = TradingSimulationEngine.createNewSaveSlot(0, cfg, repo, 1000L).copy(
            currentDateIso = "2023-09-29",
            cashJpy = 1_000_000.0,
            positions = mapOf(
                "USDJPY" to PositionLot(
                    instrumentId = "USDJPY",
                    instrumentNameJa = "米ドル/円",
                    ticker = "USD/JPY",
                    assetClass = AssetClass.FX,
                    currency = "JPY",
                    quantity = 10_000.0,
                    isShort = false,
                    avgEntryPriceNative = 150.0,
                    avgEntryFxRate = 1.0,
                    marginPostedJpy = 300_000.0,
                    leverageUsed = 5.0,
                    isLeveraged = true
                )
            )
        )
        val est = OrderEstimatorEngine.estimateOrder(slot, usdjpy, OrderAction.DOTEN_REVERSE, 20_000.0, 5.0, repo)
        // closeProceeds = 300,000 - 50,000 - 20(fee) = 249,980; openMargin(580,000)+openFee(40)-249,980 = 330,060
        assertEquals(249_980.0, est.closeProceedsJpy, 1.0)
        assertEquals(330_060.0, est.netCashDeltaRequiredJpy, 1.0)

        // Verify stop-out triggers when marginPosted + unreal drops to 4% floor of entry notional (60,000)
        val nearStopLot = slot.positions.getValue("USDJPY").copy(marginPostedJpy = 100_000.0)
        val ledger = MutableTurnLedger(slot.copy(positions = mapOf("USDJPY" to nearStopLot)))
        PeriodCarrySettler.checkMarginStopOuts(1, LocalDate.of(2023, 9, 29), repo, ledger)
        assertTrue(ledger.positions.isEmpty())
        assertTrue(ledger.newTrades.any { it.action == OrderAction.STOP_OUT && it.realizedPnlJpy < 0.0 })
    }

    @Test
    fun realtimeSlot_initialHoldExecutesOrdersWithoutDaySkipOrDeposit() {
        val repo = sampleRepo()
        val rtCfg = baseConfig(TradingRuleMode.SPOT_SELL_HELD_ONLY, lev = false).copy(
            timeMode = TimeProgressionMode.REALTIME_SYNC,
            interval = TradeInterval.ONE_MONTH,
            surplusPlanEnabled = true,
            surplusSteps = listOf(SurplusPlanStep("s1", 1, null, 50_000.0, labelJa = "月5万"))
        )
        val start = TradingSimulationEngine.createNewSaveSlot(0, rtCfg, repo, 1_000_000L)
        val spy = repo.getSpec("SPY")!!
        val withOrder = OrderEstimatorEngine.addOrReplaceQueuedOrder(start, spy, OrderAction.BUY, 5.0, 1.0, repo)

        val held = TradingSimulationEngine.advanceTurn(withOrder, repo, 2_000_000L)
        assertEquals(1, held.currentTurn)
        assertEquals(1_000_000.0, held.cumulativePrincipalJpy, 0.1)
        assertEquals(2_000_000L + 30L * 86_400_000L, held.nextRealUnlockEpochMs)
        assertTrue(held.queuedOrders.isEmpty())
        assertTrue(held.positions.containsKey("SPY"))
        assertEquals(1, held.trades.size)
    }

    private fun baseConfig(rule: TradingRuleMode, lev: Boolean): GameSetupConfig = GameSetupConfig(
        scenarioTitle = "テスト相場",
        timeMode = TimeProgressionMode.HISTORICAL_REPLAY,
        scenarioPreset = ScenarioPreset.COVID_AI_2020,
        startDateIso = "2023-06-30",
        endDateIso = "2026-11-20",
        interval = TradeInterval.THREE_MONTHS,
        ruleMode = rule,
        leverageEnabled = lev,
        initialCapitalJpy = 1_000_000.0,
        surplusPlanEnabled = false,
        surplusSteps = emptyList()
    )
}

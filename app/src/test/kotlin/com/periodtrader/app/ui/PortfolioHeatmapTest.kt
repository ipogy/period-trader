package com.periodtrader.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.domain.engine.RankGrade
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.AssetRegion
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.PositionLot
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.ScenarioPreset
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.domain.model.TradeInterval
import com.periodtrader.app.domain.model.TradingRuleMode
import com.periodtrader.app.ui.screens.HeatmapEntry
import com.periodtrader.app.ui.screens.HeatmapTile
import com.periodtrader.app.ui.screens.PortfolioStatsScreen
import com.periodtrader.app.ui.screens.computeHeatmapTiles
import com.periodtrader.app.ui.theme.PeriodTraderTheme
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class PortfolioHeatmapTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun computeHeatmapTiles_partitionsCanvasWithoutOverlapAndRespectsWeightProportions() {
        val entries = listOf(
            sampleEntry("SPY", "米S&P500(SPY)", mv = 600_000.0, weightPct = 60.0),
            sampleEntry("USDJPY", "USD/JPY", mv = 250_000.0, weightPct = 25.0),
            sampleEntry("__JPY_CASH__", "現金 JPY", mv = 150_000.0, weightPct = 15.0, isCash = true)
        )
        val tiles = computeHeatmapTiles(entries, canvasWidth = 360f, canvasHeight = 310f)

        assertEquals(3, tiles.size)
        val areaSum = tiles.sumOf { (it.rect.widthRatio * it.rect.heightRatio).toDouble() }
        assertEquals(1.0, areaSum, 1e-4)

        tiles.forEach { tile ->
            assertTrue(tile.rect.leftRatio >= -1e-4f)
            assertTrue(tile.rect.topRatio >= -1e-4f)
            assertTrue(tile.rect.leftRatio + tile.rect.widthRatio <= 1.0001f)
            assertTrue(tile.rect.topRatio + tile.rect.heightRatio <= 1.0001f)
        }
        assertNoOverlap(tiles)

        val spyArea = tiles.first { it.entry.id == "SPY" }.let { it.rect.widthRatio * it.rect.heightRatio }
        val fxArea = tiles.first { it.entry.id == "USDJPY" }.let { it.rect.widthRatio * it.rect.heightRatio }
        val cashArea = tiles.first { it.entry.id == "__JPY_CASH__" }.let { it.rect.widthRatio * it.rect.heightRatio }
        assertEquals(0.60f, spyArea, 0.01f)
        assertEquals(0.25f, fxArea, 0.01f)
        assertEquals(0.15f, cashArea, 0.01f)
    }

    @Test
    fun portfolioStats_switchesHoldingsBetweenListAndHeatmapAndSelectsTile() {
        val (repo, slot) = createHeatmapTestFixture()

        composeTestRule.setContent {
            PeriodTraderTheme(useJapanColors = true) {
                PortfolioStatsScreen(
                    slot = slot,
                    marketRepo = repo,
                    rank = RankGrade.A,
                    totalEquityJpy = 1_400_000.0,
                    pdfResult = null,
                    onBack = {},
                    onOpenPause = {},
                    onDownloadPdf = {}
                )
            }
        }

        composeTestRule.onNodeWithText("保有銘柄別 (2)").performClick()
        composeTestRule.onNodeWithText("リスト表示").assertIsDisplayed()
        composeTestRule.onNodeWithText("ヒートマップ").assertIsDisplayed()
        composeTestRule.onNodeWithText("日本円 現金残高（余力）").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithText("ヒートマップ").performScrollTo().performClick()
        composeTestRule.onNodeWithContentDescription("資産配分ヒートマップ").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("米S&P500(SPY)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("USD/JPY").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("現金 JPY").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithText("USD/JPY").performScrollTo().performClick()
        composeTestRule.onNodeWithText("USD/JPY · 米ドル/円").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithText("現金を含む ✓").performScrollTo().performClick()
        composeTestRule.onNodeWithText("保有銘柄のみ").assertIsDisplayed()
        composeTestRule.onNodeWithText("現金 JPY").assertDoesNotExist()
        composeTestRule.onNodeWithText("USD/JPY · 米ドル/円").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithText("リスト表示").performScrollTo().performClick()
        composeTestRule.onNodeWithText("日本円 現金残高（余力）").performScrollTo().assertIsDisplayed()
    }

    private fun createHeatmapTestFixture(): Pair<MarketDataRepository, SaveSlotState> {
        val curDate = LocalDate.of(2023, 9, 29)
        val specs = listOf(
            InstrumentSpec("SPY", "SPY", "SPDR S&P 500 ETF", AssetClass.ETF, AssetRegion.US, "指数", "USD", "株"),
            InstrumentSpec("USDJPY", "USD/JPY", "米ドル/円", AssetClass.FX, AssetRegion.FX, "為替", "JPY", "通貨")
        )
        val bars = mapOf(
            "SPY" to listOf(DailyBar(curDate, 435.0, 442.0, 434.0, 440.0, 1000L, 0.0)),
            "USDJPY" to listOf(DailyBar(curDate, 146.0, 147.0, 144.0, 145.0, 0L, 0.0))
        )
        val slot = SaveSlotState(
            slotIndex = 0,
            title = "ヒートマップ検証",
            updatedAtEpochMs = 1_700_000_000_000L,
            config = GameSetupConfig(
                scenarioTitle = "カスタム",
                timeMode = TimeProgressionMode.HISTORICAL_REPLAY,
                scenarioPreset = ScenarioPreset.COVID_AI_2020,
                startDateIso = "2023-06-30",
                endDateIso = "2026-11-20",
                interval = TradeInterval.ONE_MONTH,
                ruleMode = TradingRuleMode.MARGIN_FX_FULL,
                leverageEnabled = true,
                initialCapitalJpy = 1_400_000.0,
                surplusPlanEnabled = false,
                surplusSteps = emptyList()
            ),
            currentTurn = 4,
            currentDateIso = curDate.toString(),
            nextTurnDateIso = "2023-10-31",
            cashJpy = 240_000.0,
            cumulativePrincipalJpy = 1_400_000.0,
            positions = createTestPositionMap()
        )
        return MarketDataRepository.createInMemoryForTest(specs, bars) to slot
    }

    private fun createTestPositionMap(): Map<String, PositionLot> {
        val spyLot = PositionLot(
            instrumentId = "SPY",
            instrumentNameJa = "SPDR S&P 500 ETF",
            ticker = "SPY",
            assetClass = AssetClass.ETF,
            currency = "USD",
            quantity = 10.0,
            isShort = false,
            avgEntryPriceNative = 400.0,
            avgEntryFxRate = 140.0,
            marginPostedJpy = 560_000.0,
            leverageUsed = 1.0,
            isLeveraged = false
        )
        val fxLot = PositionLot(
            instrumentId = "USDJPY",
            instrumentNameJa = "米ドル/円",
            ticker = "USD/JPY",
            assetClass = AssetClass.FX,
            currency = "JPY",
            quantity = 20_000.0,
            isShort = false,
            avgEntryPriceNative = 150.0,
            avgEntryFxRate = 150.0,
            marginPostedJpy = 600_000.0,
            leverageUsed = 5.0,
            isLeveraged = true
        )
        return linkedMapOf("SPY" to spyLot, "USDJPY" to fxLot)
    }

    private fun sampleEntry(id: String, shortLabel: String, mv: Double, weightPct: Double, isCash: Boolean = false) =
        HeatmapEntry(
            id = id,
            shortLabel = shortLabel,
            fullNameJa = shortLabel,
            subDetail = "",
            marketValueJpy = mv,
            marginCostJpy = mv,
            pnlJpy = 0.0,
            returnPct = 0.0,
            weightPct = weightPct,
            isCash = isCash,
            isLeveraged = false
        )

    private fun assertNoOverlap(tiles: List<HeatmapTile>) {
        for (i in tiles.indices) {
            for (j in i + 1 until tiles.size) {
                val a = tiles[i].rect
                val b = tiles[j].rect
                val overlapW = min(a.leftRatio + a.widthRatio, b.leftRatio + b.widthRatio) -
                    max(a.leftRatio, b.leftRatio)
                val overlapH = min(a.topRatio + a.heightRatio, b.topRatio + b.heightRatio) -
                    max(a.topRatio, b.topRatio)
                assertTrue(overlapW <= 1e-4f || overlapH <= 1e-4f)
            }
        }
    }
}

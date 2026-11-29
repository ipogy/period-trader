package com.periodtrader.app.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.AssetRegion
import com.periodtrader.app.domain.model.DailyBar
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.PositionLot
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.ScenarioPreset
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.domain.model.TradeExecutionRecord
import com.periodtrader.app.domain.model.TradeInterval
import com.periodtrader.app.domain.model.TradingRuleMode
import com.periodtrader.app.domain.model.TurnSnapshot
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ReportPdfGeneratorTest {
    @Test
    fun renderToSink_rendersMultiPageBooktabsPdfWithShortLabelsAndStopOutTrades() {
        val d0 = LocalDate.of(2020, 3, 2)
        val d1 = LocalDate.of(2020, 4, 2)
        val repo = createPdfFixtureRepo(d0, d1)
        val slot = createPdfFixtureSlot(d0, d1)
        val bitmaps = mutableListOf<Bitmap>()
        val bitmapSink = object : PdfDocumentSink {
            override fun beginPage(width: Int, height: Int, pageNum: Int): Canvas {
                val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                bitmaps += bmp
                return Canvas(bmp)
            }

            override fun endPage() = Unit
        }

        val pageCount = ReportPdfGenerator.renderToSink(slot, repo, bitmapSink)
        assertTrue(pageCount >= 2)
        assertEquals(pageCount, bitmaps.size)
        val p = PdfTypography.sans(PdfSpec.INK_BODY, PdfSpec.FONT_BODY)
        val wrapped = PdfPrimitives.wrapText("テスト用の長い日本語文章です。改行幅に従って分割されます。", p, 120f)
        assertTrue(wrapped.isNotEmpty())
        bitmaps.forEach { it.recycle() }
    }

    private fun createPdfFixtureRepo(d0: LocalDate, d1: LocalDate): MarketDataRepository =
        MarketDataRepository.createInMemoryForTest(
            specs = listOf(
                InstrumentSpec(
                    "FUND_ALLC",
                    "0331418A",
                    "eMAXIS Slim 全世界株式",
                    AssetClass.MUTUAL_FUND,
                    AssetRegion.GLOBAL,
                    "全世界",
                    "JPY",
                    "口"
                ),
                InstrumentSpec("XLK", "XLK", "米国テクノロジー株 ETF", AssetClass.ETF, AssetRegion.US, "情報技術", "USD", "株")
            ),
            bars = mapOf(
                "FUND_ALLC" to listOf(
                    DailyBar(d0, 11_000.0, 11_000.0, 11_000.0, 11_000.0, 0L),
                    DailyBar(d1, 10_200.0, 10_200.0, 10_200.0, 10_200.0, 0L)
                ),
                "XLK" to listOf(
                    DailyBar(d0, 80.0, 82.0, 79.0, 80.0, 1000L),
                    DailyBar(d1, 68.0, 70.0, 67.0, 68.0, 1200L)
                ),
                "USDJPY" to listOf(
                    DailyBar(d0, 108.0, 108.0, 108.0, 108.0, 0L),
                    DailyBar(d1, 107.0, 107.0, 107.0, 107.0, 0L)
                )
            )
        )

    private fun createPdfFixtureSlot(d0: LocalDate, d1: LocalDate): SaveSlotState = SaveSlotState(
        slotIndex = 0,
        title = "PDF刷新テスト",
        updatedAtEpochMs = 1_700_000_000_000L,
        config = GameSetupConfig(
            scenarioTitle = "コロナ〜AI相場",
            timeMode = TimeProgressionMode.HISTORICAL_REPLAY,
            scenarioPreset = ScenarioPreset.COVID_AI_2020,
            startDateIso = d0.toString(),
            endDateIso = "2026-11-20",
            interval = TradeInterval.ONE_MONTH,
            ruleMode = TradingRuleMode.MARGIN_FX_FULL,
            leverageEnabled = true,
            initialCapitalJpy = 1_000_000.0,
            surplusPlanEnabled = false,
            surplusSteps = emptyList()
        ),
        currentTurn = 2,
        currentDateIso = d1.toString(),
        nextTurnDateIso = "2020-05-01",
        cashJpy = 400_000.0,
        cumulativePrincipalJpy = 1_000_000.0,
        positions = mapOf(
            "FUND_ALLC" to PositionLot(
                instrumentId = "FUND_ALLC",
                instrumentNameJa = "eMAXIS Slim 全世界株式",
                ticker = "0331418A",
                assetClass = AssetClass.MUTUAL_FUND,
                currency = "JPY",
                quantity = 200_000.0,
                isShort = false,
                avgEntryPriceNative = 11_000.0,
                avgEntryFxRate = 1.0,
                marginPostedJpy = 220_000.0,
                leverageUsed = 1.0,
                isLeveraged = false
            )
        ),
        history = createSampleHistory(d0, d1),
        trades = createSampleTrades(d0, d1),
        totalRealizedGainJpy = -113_985.0,
        totalFeeJpy = 185.0
    )

    private fun createSampleHistory(d0: LocalDate, d1: LocalDate): List<TurnSnapshot> = listOf(
        TurnSnapshot(
            turn = 0,
            prevDateIso = d0.toString(),
            dateIso = d0.toString(),
            startingEquityJpy = 1_000_000.0,
            endingEquityJpy = 1_000_000.0,
            cumulativePrincipalJpy = 1_000_000.0,
            dcaBenchmarkEquityJpy = 1_000_000.0,
            lumpSumBenchmarkEquityJpy = 1_000_000.0,
            pureReturnJpy = 0.0,
            depositJpy = 0.0,
            capitalGainDeltaJpy = 0.0,
            incomeDeltaJpy = 0.0,
            swapDeltaJpy = 0.0,
            feeDeltaJpy = 0.0,
            taxDeltaJpy = 0.0,
            endingCashJpy = 1_000_000.0
        ),
        TurnSnapshot(
            turn = 1,
            prevDateIso = d0.toString(),
            dateIso = d1.toString(),
            startingEquityJpy = 1_000_000.0,
            endingEquityJpy = 886_015.0,
            cumulativePrincipalJpy = 1_000_000.0,
            dcaBenchmarkEquityJpy = 910_000.0,
            lumpSumBenchmarkEquityJpy = 910_000.0,
            pureReturnJpy = -113_985.0,
            depositJpy = 0.0,
            capitalGainDeltaJpy = -113_800.0,
            incomeDeltaJpy = 0.0,
            swapDeltaJpy = 0.0,
            feeDeltaJpy = 185.0,
            taxDeltaJpy = 0.0,
            endingCashJpy = 400_000.0,
            analystQuarterKey = "2020-Q1",
            analystExcerpt = "世界的な移動制限により急変動しましたが、大規模な流動性供給で下支えされました。"
        )
    )

    private fun createSampleTrades(d0: LocalDate, d1: LocalDate): List<TradeExecutionRecord> = listOf(
        TradeExecutionRecord(
            id = "t1",
            turn = 1,
            dateIso = d0.toString(),
            instrumentId = "FUND_ALLC",
            ticker = "0331418A",
            instrumentNameJa = "eMAXIS Slim 全世界株式",
            action = OrderAction.BUY,
            quantity = 200_000.0,
            priceNative = 11_000.0,
            fxRateToJpy = 1.0,
            grossJpy = 220_000.0,
            feeJpy = 0.0,
            realizedPnlJpy = 0.0,
            taxJpy = 0.0,
            leverage = 1.0,
            unitLabel = "口"
        ),
        TradeExecutionRecord(
            id = "t2",
            turn = 1,
            dateIso = d1.toString(),
            instrumentId = "XLK",
            ticker = "XLK",
            instrumentNameJa = "米国テクノロジー株 ETF",
            action = OrderAction.STOP_OUT,
            quantity = 98.0,
            priceNative = 68.0,
            fxRateToJpy = 107.0,
            grossJpy = 713_048.0,
            feeJpy = 0.0,
            realizedPnlJpy = -113_985.0,
            taxJpy = 0.0,
            leverage = 3.3,
            unitLabel = "株"
        )
    )
}

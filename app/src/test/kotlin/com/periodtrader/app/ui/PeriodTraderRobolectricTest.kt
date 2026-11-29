package com.periodtrader.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.periodtrader.app.data.IronmanSaveRepository
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.data.getUsMacroReleasesBetween
import com.periodtrader.app.data.isSpecTradableOn
import com.periodtrader.app.domain.engine.RankGrade
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.AssetRegion
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.QueuedOrder
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.ScenarioPreset
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.domain.model.TradeInterval
import com.periodtrader.app.domain.model.TradingRuleMode
import com.periodtrader.app.domain.model.TurnSnapshot
import com.periodtrader.app.ui.screens.CommandRoomScreen
import com.periodtrader.app.ui.screens.CustomDateRangeDialog
import com.periodtrader.app.ui.screens.FinalResultScreen
import com.periodtrader.app.ui.screens.FirstLaunchTutorialDialog
import com.periodtrader.app.ui.screens.PortfolioStatsScreen
import com.periodtrader.app.ui.screens.TitleScreen
import com.periodtrader.app.ui.screens.TitleSettingsDialog
import com.periodtrader.app.ui.state.BattlefieldTileModel
import com.periodtrader.app.ui.state.GameAction
import com.periodtrader.app.ui.state.GameUiState
import com.periodtrader.app.ui.state.GameViewModel
import com.periodtrader.app.ui.theme.PeriodTraderTheme
import java.nio.file.Files
import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class PeriodTraderRobolectricTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleSlot(): SaveSlotState = SaveSlotState(
        slotIndex = 0,
        title = "2020年 コロナ〜AI相場編",
        updatedAtEpochMs = 1_700_000_000_000L,
        config =
        GameSetupConfig(
            scenarioTitle = "2020年 コロナ〜AI相場編",
            timeMode = TimeProgressionMode.HISTORICAL_REPLAY,
            scenarioPreset = ScenarioPreset.COVID_AI_2020,
            startDateIso = "2020-03-02",
            endDateIso = "2026-11-20",
            interval = TradeInterval.ONE_MONTH,
            ruleMode = TradingRuleMode.MARGIN_FX_FULL,
            leverageEnabled = true,
            initialCapitalJpy = 1_000_000.0,
            surplusPlanEnabled = false,
            surplusSteps = emptyList()
        ),
        currentTurn = 42,
        currentDateIso = "2023-06-30",
        nextTurnDateIso = "2023-07-31",
        cashJpy = 920_200.0,
        cumulativePrincipalJpy = 1_000_000.0,
        queuedOrders =
        listOf(
            QueuedOrder(
                id = "q1",
                instrumentId = "USDJPY",
                instrumentNameJa = "米ドル/円",
                ticker = "USD/JPY",
                action = OrderAction.DOTEN_REVERSE,
                quantity = 20_000.0,
                leverage = 5.0,
                limitPriceNative = 144.3,
                fxRateToJpy = 1.0,
                estimatedGrossJpy = 2_886_000.0,
                estimatedMarginRequiredJpy = 508_000.0,
                estimatedFeeJpy = 200.0,
                entersLeverageTerritory = true
            )
        )
    )

    @Test
    fun titleScreen_displaysHeroAndSlots() {
        val state = GameUiState(isReady = true, slots = listOf(sampleSlot(), null, null))
        composeTestRule.setContent {
            PeriodTraderTheme {
                TitleScreen(
                    uiState = state,
                    slotEquityProvider = { 1_240_000.0 },
                    isRealtimeLocked = { false },
                    remainingLockDays = { 0 },
                    onStartNewSetup = {},
                    onResumeSlot = {},
                    onDeleteSlot = {}
                )
            }
        }
        composeTestRule.onNodeWithText("時限トレード").assertIsDisplayed()
        composeTestRule.onNodeWithText("2020年 コロナ〜AI相場編").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("スロット 2：空き枠（新規データを保存）").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("あたらしく相場に挑む（新規ゲーム）").assertIsDisplayed()
    }

    @Test
    fun commandRoom_displaysReconciledCashAndBattlefields() {
        val slot = sampleSlot()
        val tiles =
            AssetClass.entries.map { ac ->
                BattlefieldTileModel(ac, 0, if (ac == AssetClass.FX) 1 else 0, "+3.2%", true, emptyList())
            }
        composeTestRule.setContent {
            PeriodTraderTheme {
                CommandRoomScreen(
                    slot = slot,
                    totalEquityJpy = 1_240_000.0,
                    rank = RankGrade.A,
                    rumorHeadline = "テスト相場ヘッドライン",
                    battlefieldTiles = tiles,
                    isRealtimeLocked = false,
                    remainingLockDays = 0,
                    showCommitConfirmDialog = false,
                    onOpenStats = {},
                    onOpenPause = {},
                    onOpenBattlefield = {},
                    onEditQueuedOrder = {},
                    onRemoveQueuedOrder = {},
                    onRequestCommitTurn = {},
                    onDismissCommitDialog = {},
                    onConfirmCommitTurn = {}
                )
            }
        }
        composeTestRule.onNodeWithText("TURN 42").assertIsDisplayed()
        composeTestRule.onNodeWithText("¥412,000").assertIsDisplayed()
        composeTestRule.onNodeWithText("1件を一括確定して時間を進める").assertIsDisplayed()
    }

    @Test
    fun commandRoom_withNoOrders_displaysAdvanceWithoutTradingButton() {
        val slot = sampleSlot().copy(queuedOrders = emptyList())
        val tiles = AssetClass.entries.map { BattlefieldTileModel(it, 0, 0, "+0.0%", true, emptyList()) }
        composeTestRule.setContent {
            PeriodTraderTheme {
                CommandRoomScreen(
                    slot = slot,
                    totalEquityJpy = 1_000_000.0,
                    rank = RankGrade.B,
                    rumorHeadline = "見送り相場テスト",
                    battlefieldTiles = tiles,
                    isRealtimeLocked = false,
                    remainingLockDays = 0,
                    showCommitConfirmDialog = false,
                    onOpenStats = {},
                    onOpenPause = {},
                    onOpenBattlefield = {},
                    onEditQueuedOrder = {},
                    onRemoveQueuedOrder = {},
                    onRequestCommitTurn = {},
                    onDismissCommitDialog = {},
                    onConfirmCommitTurn = {}
                )
            }
        }
        composeTestRule.onNodeWithText("今ターンの同時発注キュー (0件)").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("売買せず次のターンへ進む").assertIsDisplayed()
    }

    @Test
    fun portfolioStats_displaysOverviewAndHoldingsCashReconciliation() {
        val repo = MarketDataRepository.createInMemoryForTest(emptyList(), emptyMap())
        val slot = sampleSlot().copy(queuedOrders = emptyList())
        composeTestRule.setContent {
            PeriodTraderTheme {
                PortfolioStatsScreen(
                    slot = slot,
                    marketRepo = repo,
                    rank = RankGrade.A,
                    totalEquityJpy = 920_200.0,
                    pdfResult = null,
                    onBack = {},
                    onOpenPause = {},
                    onDownloadPdf = {}
                )
            }
        }
        composeTestRule.onNodeWithText("総評価額の内訳バランス（合計一致）").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("保有銘柄別 (0)").performClick()
        composeTestRule.onNodeWithText("日本円 現金残高（余力）").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun finalResult_excludesDepositsFromMaxDrawdownAndShowsTurnWinRate() {
        val t0 = TurnSnapshot(
            0, "2020-03-02", "2020-03-02", 1_000_000.0, 1_000_000.0, 1_000_000.0,
            1_000_000.0, 1_000_000.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1_000_000.0
        )
        val t1 = TurnSnapshot(
            1, "2020-03-02", "2020-04-02", 1_000_000.0, 950_000.0, 1_050_000.0,
            980_000.0, 980_000.0, -100_000.0, 50_000.0, -100_000.0, 0.0, 0.0, 0.0, 0.0, 950_000.0
        )
        val slot = sampleSlot().copy(
            queuedOrders = emptyList(),
            isCompleted = true,
            retiredEarly = true,
            cumulativePrincipalJpy = 1_050_000.0,
            history = listOf(t0, t1)
        )
        composeTestRule.setContent {
            PeriodTraderTheme {
                FinalResultScreen(
                    slot = slot,
                    rank = RankGrade.C,
                    totalEquityJpy = 950_000.0,
                    pdfResult = null,
                    onDownloadPdf = {},
                    onReturnToTitle = {},
                    onReplayNewGame = {}
                )
            }
        }
        composeTestRule.onNodeWithText("最大DD -10.0%").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("ターン勝率").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun bundledAssets_loadAllRealMarketDatasetsCleanly() = runTest {
        val repo = MarketDataRepository(RuntimeEnvironment.getApplication())
        repo.ensureLoaded()
        assertTrue(repo.getAllSpecs().size >= 38)
        assertTrue(repo.getDailyBarsForChart("SPY", LocalDate.of(2023, 6, 30), 30).size == 30)
        assertTrue(repo.getDailyBarsForChart("UST_10Y_33", LocalDate.of(2024, 6, 28), 30).isNotEmpty())
        assertTrue(repo.getDailyBarsForChart("FUND_ALLC", LocalDate.of(2024, 6, 28), 30).isNotEmpty())
        assertTrue(repo.getUsMacroReleasesBetween(LocalDate.of(2023, 1, 1), LocalDate.of(2023, 12, 31)).isNotEmpty())
        assertTrue(repo.getUsdJpyRateOnOrBefore(LocalDate.of(2024, 1, 5)) > 100.0)
    }

    @Test
    fun allBundledBondsAndConcurrentLoad_neverCrashAcrossHistoricalOrMaturedDates() = runTest {
        val repo = MarketDataRepository(RuntimeEnvironment.getApplication())
        coroutineScope {
            (1..5).map { async { repo.ensureLoaded() } }.awaitAll()
        }
        val bondSpecs = repo.getAllSpecs().filter { it.assetClass == AssetClass.BOND }
        assertTrue(bondSpecs.size >= 14)
        val dates = listOf(
            LocalDate.of(2007, 1, 4),
            LocalDate.of(2008, 1, 4),
            LocalDate.of(2020, 3, 2),
            LocalDate.of(2023, 6, 30),
            LocalDate.of(2026, 11, 25)
        )
        for (spec in bondSpecs) {
            for (d in dates) {
                val bars = repo.getDailyBarsForChart(spec.id, d, 72)
                assertTrue(bars.size <= 72)
                val tradable = isSpecTradableOn(spec, d, repo)
                assertTrue(if (tradable) bars.isNotEmpty() else bars.isEmpty())
            }
        }
        val activeDates = dates.drop(1)
        for (d in activeDates) {
            assertTrue(
                bondSpecs.any {
                    it.region == AssetRegion.US && isSpecTradableOn(it, d, repo)
                }
            )
            assertTrue(
                bondSpecs.any {
                    it.region == AssetRegion.JP && isSpecTradableOn(it, d, repo)
                }
            )
        }
    }

    @Test
    fun titleScreen_whenOpeningSlot_displaysResumingIndicator() {
        val state = GameUiState(isReady = true, openingSlotIndex = 0, slots = listOf(sampleSlot(), null, null))
        composeTestRule.setContent {
            PeriodTraderTheme {
                TitleScreen(
                    uiState = state,
                    slotEquityProvider = { 1_240_000.0 },
                    isRealtimeLocked = { false },
                    remainingLockDays = { 0 },
                    onStartNewSetup = {},
                    onResumeSlot = {},
                    onDeleteSlot = {}
                )
            }
        }
        composeTestRule.onNodeWithText("再開中...").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun titleSettingsAndTutorial_renderInteractiveFlows() {
        var showSettings by mutableStateOf(false)
        var showTutorial by mutableStateOf(false)
        var tutorialFinished = false
        val state = GameUiState(isReady = true, slots = listOf(null, null, null))
        composeTestRule.setContent {
            PeriodTraderTheme {
                TitleScreen(
                    uiState = state,
                    slotEquityProvider = { 0.0 },
                    isRealtimeLocked = { false },
                    remainingLockDays = { 0 },
                    onStartNewSetup = {},
                    onResumeSlot = {},
                    onDeleteSlot = {},
                    onOpenSettings = { showSettings = true }
                )
                if (showSettings) {
                    TitleSettingsDialog(
                        preferences = state.preferences,
                        onToggleSound = {},
                        onToggleColorScheme = {},
                        onReplayTutorial = {
                            showSettings = false
                            showTutorial = true
                        },
                        onDismiss = { showSettings = false }
                    )
                }
                if (showTutorial) {
                    FirstLaunchTutorialDialog(
                        onFinishTutorial = {
                            showTutorial = false
                            tutorialFinished = true
                        }
                    )
                }
            }
        }
        composeTestRule.onNodeWithContentDescription("設定").performClick()
        composeTestRule.onNodeWithText("環境設定・ガイド").assertIsDisplayed()
        composeTestRule.onNodeWithText("チュートリアルをもう一度見る").performScrollTo().performClick()
        composeTestRule.onNodeWithText("STEP 1 / 4").assertIsDisplayed()
        composeTestRule.onNodeWithText("次へ").performClick()
        composeTestRule.onNodeWithText("STEP 2 / 4").assertIsDisplayed()
        composeTestRule.onNodeWithText("次へ").performClick()
        composeTestRule.onNodeWithText("STEP 3 / 4").assertIsDisplayed()
        composeTestRule.onNodeWithText("次へ").performClick()
        composeTestRule.onNodeWithText("STEP 4 / 4").assertIsDisplayed()
        composeTestRule.onNodeWithText("トレードを始める！").performClick()
        assertTrue(tutorialFinished)
    }

    @Test
    fun tutorialPersistence_showsOnlyOnFirstLaunch() {
        val dir = Files.createTempDirectory("pt_tut_test").toFile()
        val marketRepo = MarketDataRepository.createInMemoryForTest(emptyList(), emptyMap())
        val vm1 = GameViewModel(marketRepo, IronmanSaveRepository(dir))
        awaitLooperCondition { vm1.uiState.value.isReady }
        assertTrue(vm1.uiState.value.showTutorialDialog)
        vm1.onAction(GameAction.CompleteTutorial)
        awaitLooperCondition {
            !vm1.uiState.value.showTutorialDialog && vm1.uiState.value.preferences.hasCompletedTutorial
        }

        val vm2 = GameViewModel(marketRepo, IronmanSaveRepository(dir))
        awaitLooperCondition { vm2.uiState.value.isReady }
        assertFalse(vm2.uiState.value.showTutorialDialog)
        assertTrue(vm2.uiState.value.preferences.hasCompletedTutorial)
    }

    private fun awaitLooperCondition(predicate: () -> Boolean) {
        var tries = 0
        while (!predicate() && tries < 150) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(20L)
            tries++
        }
        assertTrue("Condition timed out", predicate())
    }

    @Test
    fun customDateRangeDialog_showsCalendarSelectorsAndReturnsSelectedDates() {
        var confirmedPair: Pair<String, String>? = null
        composeTestRule.setContent {
            PeriodTraderTheme {
                CustomDateRangeDialog(
                    initialStart = "2015-01-05",
                    initialEnd = "2025-12-30",
                    onConfirm = { s, e -> confirmedPair = s to e },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("カレンダーで期間を指定").assertIsDisplayed()
        composeTestRule.onNodeWithText("開始日").assertIsDisplayed()
        composeTestRule.onNodeWithText("終了日").assertIsDisplayed()
        composeTestRule.onNodeWithText("2012アベノミクス").performClick()
        composeTestRule.onNodeWithText("決定").performClick()
        assertTrue(confirmedPair == ("2012-11-01" to "2020-12-30"))
    }
}

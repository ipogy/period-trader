package com.periodtrader.app

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.periodtrader.app.notifications.PeriodTraderNotificationHelper
import com.periodtrader.app.ui.screens.FirstLaunchTutorialDialog
import com.periodtrader.app.ui.screens.SetupCapitalScreen
import com.periodtrader.app.ui.screens.SetupRulesScreen
import com.periodtrader.app.ui.screens.TitleScreen
import com.periodtrader.app.ui.screens.TitleSettingsDialog
import com.periodtrader.app.ui.state.GameAction
import com.periodtrader.app.ui.state.GameUiState
import com.periodtrader.app.ui.state.GameViewModel
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.PeriodTraderTheme
import com.periodtrader.app.ui.theme.SurfaceAlt
import com.periodtrader.app.ui.theme.TextPrimary
import kotlinx.coroutines.withTimeoutOrNull

/** Root Navigation 3 coordinator wiring all 10 screens, pause overlay, snackbar, and active theme. */
@Composable
fun PeriodTraderNavigation(
    app: PeriodTraderApplication,
    launchSlotIndex: Int = -1,
    onConsumeLaunchSlot: () -> Unit = {},
    viewModel: GameViewModel = viewModel(
        factory = GameViewModel.factory(app.marketRepository, app.saveRepository, app.notifier, app.feedback)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(TitleRoute)
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var targetNewSlotIndex by remember { mutableStateOf<Int?>(null) }

    NavigationEffectsHost(backStack, uiState, launchSlotIndex, onConsumeLaunchSlot, viewModel, snackbarHostState)

    PeriodTraderTheme(useJapanColors = uiState.preferences.useJapanColorScheme) {
        Box(modifier = Modifier.fillMaxSize()) {
            PeriodTraderNavHost(
                backStack = backStack,
                uiState = uiState,
                viewModel = viewModel,
                context = context,
                targetNewSlotIndex = targetNewSlotIndex,
                onSelectNewSlotIndex = { targetNewSlotIndex = it }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 120.dp, start = 16.dp, end = 16.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SurfaceAlt,
                    contentColor = TextPrimary,
                    actionColor = GoldSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(horizontal = 4.dp).clickable { data.dismiss() }
                )
            }
        }
        PauseAndRuleOverlaysHost(uiState = uiState, viewModel = viewModel, backStack = backStack)
    }
}

@Composable
private fun NavigationEffectsHost(
    backStack: NavBackStack<NavKey>,
    uiState: GameUiState,
    launchSlotIndex: Int,
    onConsumeLaunchSlot: () -> Unit,
    viewModel: GameViewModel,
    snackbarHostState: SnackbarHostState
) {
    LaunchedEffect(launchSlotIndex, uiState.isReady) {
        if (uiState.isReady && launchSlotIndex >= 0) {
            onConsumeLaunchSlot()
            viewModel.onAction(
                GameAction.ResumeSlot(launchSlotIndex) { isCompleted ->
                    resetStackTo(backStack, if (isCompleted) FinalResultRoute else CommandRoomRoute)
                }
            )
        }
    }
    val currentRoute = backStack.lastOrNull()
    LaunchedEffect(currentRoute) {
        snackbarHostState.currentSnackbarData?.dismiss()
        if (uiState.statusBannerMessage != null) viewModel.onAction(GameAction.ClearBanner)
    }
    LaunchedEffect(uiState.statusBannerMessage) {
        uiState.statusBannerMessage?.let { msg ->
            withTimeoutOrNull(2200L) {
                snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Indefinite)
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            viewModel.onAction(GameAction.ClearBanner)
        }
    }
}

@Composable
private fun PeriodTraderNavHost(
    backStack: NavBackStack<NavKey>,
    uiState: GameUiState,
    viewModel: GameViewModel,
    context: Context,
    targetNewSlotIndex: Int?,
    onSelectNewSlotIndex: (Int?) -> Unit
) {
    NavDisplay(
        backStack = backStack,
        onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<TitleRoute> { TitleRouteEntry(uiState, viewModel, backStack, onSelectNewSlotIndex) }
            entry<SetupRulesRoute> { SetupRulesRouteEntry(uiState, viewModel, backStack) }
            entry<SetupCapitalRoute> { SetupCapitalRouteEntry(uiState, viewModel, backStack, targetNewSlotIndex) }
            entry<CommandRoomRoute> {
                uiState.activeSlot?.let { CommandRoomRouteEntry(it, uiState, viewModel, backStack) }
            }
            entry<MarketChartRoute> {
                uiState.activeSlot?.let { MarketChartRouteEntry(it, uiState, viewModel, backStack) }
            }
            entry<TurnRevealRoute> {
                uiState.activeSlot?.let { TurnRevealRouteEntry(it, uiState, viewModel, backStack) }
            }
            entry<PortfolioStatsRoute> {
                uiState.activeSlot?.let { PortfolioStatsRouteEntry(it, uiState, viewModel, backStack, context) }
            }
            entry<FinalResultRoute> {
                uiState.activeSlot?.let {
                    FinalResultRouteEntry(it, uiState, viewModel, backStack, context, onSelectNewSlotIndex)
                }
            }
        }
    )
}

@Composable
private fun TitleRouteEntry(
    uiState: GameUiState,
    viewModel: GameViewModel,
    backStack: NavBackStack<NavKey>,
    onSelectNewSlotIndex: (Int?) -> Unit
) {
    TitleScreen(
        uiState = uiState,
        slotEquityProvider = { viewModel.currentEquityJpy(it) },
        isRealtimeLocked = { viewModel.isRealtimeLocked(it) },
        remainingLockDays = { viewModel.remainingRealtimeDays(it) },
        onStartNewSetup = { slotIdx ->
            onSelectNewSlotIndex(slotIdx)
            viewModel.onAction(GameAction.PrepareNewGame(slotIdx))
            backStack.add(SetupRulesRoute)
        },
        onResumeSlot = { slotIdx ->
            viewModel.onAction(
                GameAction.ResumeSlot(slotIdx) { isCompleted ->
                    if (backStack.lastOrNull() == TitleRoute) {
                        backStack.add(if (isCompleted) FinalResultRoute else CommandRoomRoute)
                    }
                }
            )
        },
        onDeleteSlot = { viewModel.onAction(GameAction.DeleteSlot(it)) },
        onOpenSettings = { viewModel.onAction(GameAction.SetTitleSettingsVisible(true)) }
    )

    if (uiState.showTitleSettingsDialog) {
        TitleSettingsDialogHost(uiState, viewModel)
    }

    if (uiState.showTutorialDialog) {
        FirstLaunchTutorialDialog(
            onFinishTutorial = { viewModel.onAction(GameAction.CompleteTutorial) },
            onStepTap = { viewModel.onAction(GameAction.PlayTap) }
        )
    }
}

@Composable
private fun TitleSettingsDialogHost(uiState: GameUiState, viewModel: GameViewModel) {
    val ctx = LocalContext.current
    var notifEnabled by remember { mutableStateOf(PeriodTraderNotificationHelper.hasNotificationPermission(ctx)) }
    var notifFeedback by remember { mutableStateOf<String?>(null) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifEnabled = granted && PeriodTraderNotificationHelper.hasNotificationPermission(ctx)
        notifFeedback = if (notifEnabled && PeriodTraderNotificationHelper.postTestNotification(ctx)) {
            "テスト通知を送信しました（通知欄を確認）"
        } else {
            "通知権限が拒否されました（端末設定から変更可）"
        }
    }
    TitleSettingsDialog(
        preferences = uiState.preferences,
        onToggleSound = { viewModel.onAction(GameAction.ToggleSound) },
        onToggleColorScheme = { viewModel.onAction(GameAction.ToggleJapanColors) },
        onReplayTutorial = { viewModel.onAction(GameAction.SetTutorialVisible(true)) },
        onToggleDailyReminder = { viewModel.onAction(GameAction.ToggleDailyReminder) },
        notificationsEnabled = notifEnabled,
        notificationFeedback = notifFeedback,
        onTestNotification = {
            if (PeriodTraderNotificationHelper.hasNotificationPermission(ctx)) {
                notifEnabled = true
                PeriodTraderNotificationHelper.postTestNotification(ctx)
                notifFeedback = "テスト通知を送信しました（通知欄を確認）"
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                notifFeedback = "端末設定でアプリの通知がオフになっています"
            }
        },
        onDismiss = { viewModel.onAction(GameAction.SetTitleSettingsVisible(false)) }
    )
}

@Composable
private fun SetupRulesRouteEntry(uiState: GameUiState, viewModel: GameViewModel, backStack: NavBackStack<NavKey>) {
    SetupRulesScreen(
        draft = uiState.setupDraft,
        onBack = { backStack.removeLastOrNull() },
        onSelectTimeMode = { viewModel.onAction(GameAction.SelectTimeMode(it)) },
        onSelectScenario = { viewModel.onAction(GameAction.SelectScenario(it)) },
        onUpdateCustomDates = { s, e -> viewModel.onAction(GameAction.UpdateCustomDateRange(s, e)) },
        onSelectInterval = { viewModel.onAction(GameAction.SelectInterval(it)) },
        onSelectRule = { viewModel.onAction(GameAction.SelectRuleMode(it)) },
        onToggleLeverage = { viewModel.onAction(GameAction.SetLeverageEnabled(it)) },
        onNextCapital = {
            viewModel.onAction(GameAction.PlayTap)
            backStack.add(SetupCapitalRoute)
        }
    )
}

@Composable
private fun SetupCapitalRouteEntry(
    uiState: GameUiState,
    viewModel: GameViewModel,
    backStack: NavBackStack<NavKey>,
    targetNewSlotIndex: Int?
) {
    SetupCapitalScreen(
        draft = uiState.setupDraft,
        onBack = { backStack.removeLastOrNull() },
        onUpdateCapital = { viewModel.onAction(GameAction.UpdateInitialCapital(it)) },
        onToggleSurplusEnabled = { viewModel.onAction(GameAction.SetSurplusEnabled(it)) },
        onSaveSurplusStep = { viewModel.onAction(GameAction.SaveSurplusStep(it)) },
        onDeleteSurplusStep = { viewModel.onAction(GameAction.DeleteSurplusStep(it)) },
        onLaunchGame = {
            viewModel.onAction(
                GameAction.StartNewGame(targetNewSlotIndex) { resetStackTo(backStack, CommandRoomRoute) }
            )
        }
    )
}

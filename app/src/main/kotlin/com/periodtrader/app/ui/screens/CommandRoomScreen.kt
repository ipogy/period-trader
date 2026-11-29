package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.domain.engine.RankGrade
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.PrimaryGoldButton
import com.periodtrader.app.ui.components.StickyFooterContainer
import com.periodtrader.app.ui.state.BattlefieldTileModel
import com.periodtrader.app.ui.state.formatJpy
import com.periodtrader.app.ui.state.formatSignedPct
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.CyanBg
import com.periodtrader.app.ui.theme.GoldBg
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.LocalMarketColors
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VoidBg
import kotlin.math.abs

/** Screen 04: Turn Command Room Hub with HUD, 4 Battlefields, Reconciled Cash, and Simultaneous Order Queue. */
@Composable
fun CommandRoomScreen(
    slot: SaveSlotState,
    totalEquityJpy: Double,
    rank: RankGrade,
    rumorHeadline: String,
    battlefieldTiles: List<BattlefieldTileModel>,
    isRealtimeLocked: Boolean,
    remainingLockDays: Int,
    showCommitConfirmDialog: Boolean,
    onOpenStats: () -> Unit,
    onOpenPause: () -> Unit,
    onOpenBattlefield: (AssetClass) -> Unit,
    onEditQueuedOrder: (String) -> Unit,
    onRemoveQueuedOrder: (String) -> Unit,
    onRequestCommitTurn: () -> Unit,
    onDismissCommitDialog: () -> Unit,
    onConfirmCommitTurn: () -> Unit,
    hasNotificationPermission: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {}
) {
    val reservedTotal = slot.queuedOrders.sumOf { it.estimatedMarginRequiredJpy + it.estimatedFeeJpy }
    val remainingAfterQueue = slot.remainingBuyingPowerAfterQueue()

    val isInitialRealtimeStart =
        slot.config.timeMode == TimeProgressionMode.REALTIME_SYNC && slot.nextRealUnlockEpochMs == null

    Scaffold(
        containerColor = VoidBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { CommandHudTopBar(slot, onOpenStats, onOpenPause) },
        bottomBar = {
            CommandCommitFooter(
                queuedCount = slot.queuedOrders.size,
                isRealtimeLocked = isRealtimeLocked,
                isInitialRealtimeStart = isInitialRealtimeStart,
                remainingLockDays = remainingLockDays,
                hasShortage = remainingAfterQueue < 0.0,
                hasNotificationPermission = hasNotificationPermission,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onRequestCommitTurn = onRequestCommitTurn
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CommandHeroEquityCard(slot, totalEquityJpy, rank, reservedTotal, remainingAfterQueue, rumorHeadline)
            BattlefieldsGridSection(battlefieldTiles, onOpenBattlefield)
            QueueSectionList(slot.queuedOrders, reservedTotal, onEditQueuedOrder, onRemoveQueuedOrder)
        }
    }

    if (showCommitConfirmDialog) {
        CommitTurnConfirmHost(slot, reservedTotal, onConfirmCommitTurn, onDismissCommitDialog)
    }
}

@Composable
private fun CommandHudTopBar(slot: SaveSlotState, onOpenStats: () -> Unit, onOpenPause: () -> Unit) {
    val widthDp = LocalConfiguration.current.screenWidthDp
    val isNarrow = widthDp <= 350
    val isCompact = widthDp <= 380
    val levLabel = if (slot.config.effectiveLeverageAllowed) "レバあり" else "現物"
    val dateTxt = slot.currentDateIso.replace('-', '/')
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(VoidBg)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "TURN ${slot.currentTurn}",
                    color = GoldSoft,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = MonoFontFamily,
                    softWrap = false
                )
                if (!isNarrow) {
                    Text(
                        dateTxt,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MonoFontFamily,
                        softWrap = false
                    )
                }
            }
            val subTxt = if (isNarrow) {
                "$dateTxt・${slot.config.interval.labelJa}"
            } else {
                "${slot.config.interval.labelJa}周期・${slot.config.ruleMode.numberTag}$levLabel"
            }
            Text(subTxt, color = if (isNarrow) TextSecondary else TextMuted, fontSize = 11.5.sp, maxLines = 1)
        }
        CommandHudActionButtons(isNarrow, isCompact, onOpenStats, onOpenPause)
    }
}

@Composable
private fun CommandCommitFooter(
    queuedCount: Int,
    isRealtimeLocked: Boolean,
    isInitialRealtimeStart: Boolean,
    remainingLockDays: Int,
    hasShortage: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onRequestCommitTurn: () -> Unit
) {
    val ctaLabel = when {
        isRealtimeLocked -> "解禁待ち (${remainingLockDays}日後)"
        isInitialRealtimeStart && queuedCount == 0 -> "注文なしで実戦待機を開始"
        isInitialRealtimeStart -> "${queuedCount}件を即約定して実戦待機"
        queuedCount == 0 -> "売買せず次のターンへ進む"
        else -> "${queuedCount}件を一括確定して時間を進める"
    }
    StickyFooterContainer {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (isRealtimeLocked && !hasNotificationPermission) {
                RealtimeUnlockNotifyChip(onRequestNotificationPermission)
            }
            CommandFooterWarningText(isRealtimeLocked, hasShortage, remainingLockDays)
            PrimaryGoldButton(
                text = ctaLabel,
                icon = if (isRealtimeLocked) Icons.Filled.Lock else Icons.Filled.PlayArrow,
                enabled = !hasShortage && !isRealtimeLocked,
                onClick = onRequestCommitTurn
            )
        }
    }
}

@Composable
private fun CommandFooterWarningText(isRealtimeLocked: Boolean, hasShortage: Boolean, remainingLockDays: Int) {
    val warnMsg = when {
        hasShortage -> "予約計が注文前余力を超過しています（削除または数量調整してください）"
        isRealtimeLocked -> "リアルタイム次回解禁まで残り $remainingLockDays 日です（閲覧のみ可）"
        else -> null
    }
    if (warnMsg != null) {
        Text(
            text = warnMsg,
            color = if (hasShortage) RoseDown else TextMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun RealtimeUnlockNotifyChip(onRequestNotificationPermission: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(GoldBg)
            .border(1.dp, AmberGold, RoundedCornerShape(10.dp))
            .clickable(onClick = onRequestNotificationPermission)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Filled.Notifications, null, tint = GoldSoft, modifier = Modifier.size(14.dp))
        Text(
            text = "解禁日時に通知欄へお知らせ（タップで通知ON）",
            color = GoldSoft,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CommandHeroEquityCard(
    slot: SaveSlotState,
    totalEquityJpy: Double,
    rank: RankGrade,
    reservedTotal: Double,
    remainingAfterQueue: Double,
    rumorHeadline: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, BorderBright),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(
            Brush.linearGradient(listOf(Color(0xFF172554), SurfaceDark, Color(0xFF042F2E)))
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val isRealAth = slot.history.size > 1 &&
                totalEquityJpy >= slot.athEquityJpy &&
                totalEquityJpy > slot.cumulativePrincipalJpy
            CommandHeroBadgeRow(slot.winStreak, isRealAth, rank)
            CommandHeroValueRow(slot.cumulativePrincipalJpy, totalEquityJpy)
            CommandCashTelemetryRow(slot.cashJpy, slot.queuedOrders.size, reservedTotal, remainingAfterQueue)
            CommandRumorTickerRow(rumorHeadline)
        }
    }
}

@Composable
private fun CommandHeroBadgeRow(winStreak: Int, isAth: Boolean, rank: RankGrade) {
    val palette = LocalMarketColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (winStreak >= 1) GamePillBadge("${winStreak}期連続+", GoldBg, GoldSoft, AmberGold, Icons.Filled.Bolt)
            if (isAth) {
                GamePillBadge(
                    "自己ベスト",
                    palette.upBg,
                    palette.upColor,
                    palette.upColor,
                    Icons.AutoMirrored.Filled.TrendingUp
                )
            }
        }
        GamePillBadge("RANK ${rank.label}", CyanBg, CyanAccent, CyanAccent, Icons.Filled.Star)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommandHeroValueRow(principalJpy: Double, totalEquityJpy: Double) {
    val palette = LocalMarketColors.current
    val pureGain = totalEquityJpy - principalJpy
    val roiPct = if (principalJpy > 0.0) (pureGain / principalJpy) * 100.0 else 0.0
    val pnlColor = when {
        abs(roiPct) < 0.05 -> TextSecondary
        pureGain >= 0.0 -> palette.upColor
        else -> palette.downColor
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Text("総資産評価額", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(
                formatJpy(totalEquityJpy),
                color = TextPrimary,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = MonoFontFamily
            )
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f, fill = false)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("元本 ${formatJpy(principalJpy)}", color = TextMuted, fontSize = 12.sp, softWrap = false)
                Text("｜純損益", color = TextMuted, fontSize = 12.sp, softWrap = false)
            }
            Text(
                "${formatJpy(pureGain, true)} (${formatSignedPct(roiPct)})",
                color = pnlColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MonoFontFamily
            )
        }
    }
}

@Composable
private fun CommandCashTelemetryRow(
    cashJpy: Double,
    queuedCount: Int,
    reservedTotal: Double,
    remainingAfterQueue: Double
) {
    val widthDp = LocalConfiguration.current.screenWidthDp
    val isNarrow = widthDp <= 345
    val isCompact = widthDp <= 380
    val valSize = when {
        isNarrow -> 11.5.sp
        isCompact -> 12.5.sp
        else -> 13.sp
    }
    val remColor = if (remainingAfterQueue < 0.0) RoseDown else CyanAccent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceDeep)
            .border(1.dp, BorderMuted, RoundedCornerShape(10.dp))
            .padding(horizontal = if (isNarrow) 8.dp else 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TelemetryMetricCell(
            if (isCompact) "注文前" else "注文前余力",
            formatJpy(cashJpy),
            TextMuted,
            TextSecondary,
            valSize,
            Alignment.Start,
            Modifier.weight(1f)
        )
        TelemetryMetricCell(
            if (isCompact) "予約($queuedCount)" else "予約計($queuedCount・手数料込)",
            if (reservedTotal > 0) "-${formatJpy(reservedTotal)}" else "¥0",
            TextMuted,
            GoldSoft,
            valSize,
            Alignment.CenterHorizontally,
            Modifier.weight(1f)
        )
        TelemetryMetricCell(
            if (isCompact) "残余力" else "注文後 残余力",
            formatJpy(remainingAfterQueue),
            remColor,
            remColor,
            if (isNarrow) 12.sp else 13.5.sp,
            Alignment.End,
            Modifier.weight(1f)
        )
    }
}

@Composable
private fun CommandRumorTickerRow(headline: String) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(
            RoundedCornerShape(8.dp)
        ).background(Color(0xFF101D36)).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ShowChart,
            contentDescription = null,
            tint = GoldSoft,
            modifier = Modifier.size(14.dp)
        )
        Text(headline, color = TextSecondary, fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BattlefieldsGridSection(tiles: List<BattlefieldTileModel>, onOpenBattlefield: (AssetClass) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { tile ->
                    BattlefieldTileCard(tile, { onOpenBattlefield(tile.assetClass) }, Modifier.weight(1f))
                }
            }
        }
    }
}

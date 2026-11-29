package com.periodtrader.app.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.R
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.PrimaryGoldButton
import com.periodtrader.app.ui.components.StickyFooterContainer
import com.periodtrader.app.ui.state.GameUiState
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
import com.periodtrader.app.ui.theme.SurfaceAlt
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VioletSoft
import com.periodtrader.app.ui.theme.VoidBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private object TitleConst {
    const val LARGE_FONT_SCALE = 1.15f
}

private val SlotTimeFmt = SimpleDateFormat("MM/dd HH:mm", Locale.JAPAN)

/** Screen 01: Title Hero Banner + 3 Ironman Save Slots + New Challenge CTA. */
@Composable
fun TitleScreen(
    uiState: GameUiState,
    slotEquityProvider: (SaveSlotState) -> Double,
    isRealtimeLocked: (SaveSlotState) -> Boolean,
    remainingLockDays: (SaveSlotState) -> Int,
    onStartNewSetup: (targetSlotIndex: Int?) -> Unit,
    onResumeSlot: (slotIndex: Int) -> Unit,
    onDeleteSlot: (slotIndex: Int) -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    var pendingDeleteIdx by remember { mutableStateOf<Int?>(null) }
    var showOverwritePicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = VoidBg,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
        bottomBar = {
            TitleNewChallengeFooter(
                slots = uiState.slots,
                onEmptySlot = onStartNewSetup,
                onRequestOverwrite = { showOverwritePicker = true }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            TitleScreenBody(
                uiState = uiState,
                slotEquityProvider = slotEquityProvider,
                isRealtimeLocked = isRealtimeLocked,
                remainingLockDays = remainingLockDays,
                onStartNewSetup = onStartNewSetup,
                onResumeSlot = onResumeSlot,
                onRequestDelete = { pendingDeleteIdx = it },
                onOpenSettings = onOpenSettings,
                modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
            )
            val topScrim = Brush.verticalGradient(0f to VoidBg, 0.78f to VoidBg, 1f to Color.Transparent)
            Box(
                Modifier.fillMaxWidth().align(
                    Alignment.TopCenter
                ).background(topScrim).statusBarsPadding().height(10.dp)
            )
        }
    }

    pendingDeleteIdx?.let { delIdx ->
        DeleteSlotConfirmHost(
            slot = uiState.slots.getOrNull(delIdx),
            slotIndex = delIdx,
            onDeleteSlot = {
                onDeleteSlot(delIdx)
                pendingDeleteIdx = null
            },
            onDismiss = { pendingDeleteIdx = null }
        )
    }

    if (showOverwritePicker) {
        SlotOverwritePickerDialog(
            slots = uiState.slots,
            onSelectSlot = { idx ->
                showOverwritePicker = false
                onStartNewSetup(idx)
            },
            onDismiss = { showOverwritePicker = false }
        )
    }
}

@Composable
private fun TitleNewChallengeFooter(
    slots: List<SaveSlotState?>,
    onEmptySlot: (Int) -> Unit,
    onRequestOverwrite: () -> Unit
) {
    val isLargeFont = LocalConfiguration.current.fontScale > TitleConst.LARGE_FONT_SCALE
    StickyFooterContainer {
        PrimaryGoldButton(
            text = if (isLargeFont) "あたらしく相場に挑む" else "あたらしく相場に挑む（新規ゲーム）",
            icon = Icons.Filled.Bolt,
            onClick = {
                val emptyIdx = slots.indexOfFirst { it == null }
                if (emptyIdx >= 0) onEmptySlot(emptyIdx) else onRequestOverwrite()
            }
        )
    }
}

@Composable
private fun TitleScreenBody(
    uiState: GameUiState,
    slotEquityProvider: (SaveSlotState) -> Double,
    isRealtimeLocked: (SaveSlotState) -> Boolean,
    remainingLockDays: (SaveSlotState) -> Int,
    onStartNewSetup: (Int) -> Unit,
    onResumeSlot: (Int) -> Unit,
    onRequestDelete: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TitleHeroBanner(onOpenSettings = onOpenSettings)
        if (!uiState.isReady) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AmberGold)
            }
        } else {
            TitleSaveSlotList(
                slots = uiState.slots,
                openingSlotIndex = uiState.openingSlotIndex,
                specsCount = uiState.allSpecs.size,
                liveSyncVersion = uiState.liveSyncVersion,
                slotEquityProvider = slotEquityProvider,
                isRealtimeLocked = isRealtimeLocked,
                remainingLockDays = remainingLockDays,
                onStartNewSetup = onStartNewSetup,
                onResumeSlot = onResumeSlot,
                onRequestDelete = onRequestDelete
            )
        }
    }
}

@Composable
private fun TitleSaveSlotList(
    slots: List<SaveSlotState?>,
    openingSlotIndex: Int?,
    specsCount: Int,
    liveSyncVersion: Int,
    slotEquityProvider: (SaveSlotState) -> Double,
    isRealtimeLocked: (SaveSlotState) -> Boolean,
    remainingLockDays: (SaveSlotState) -> Int,
    onStartNewSetup: (Int) -> Unit,
    onResumeSlot: (Int) -> Unit,
    onRequestDelete: (Int) -> Unit
) {
    val usedCount = slots.count { it != null }
    val busy = openingSlotIndex != null
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "セーブデータ（3枠）",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Text(
                text = "使用中 $usedCount / ${slots.size} 枠",
                color = CyanAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
        slots.forEachIndexed { idx, slot ->
            if (slot != null) {
                val eq = remember(slot, specsCount, liveSyncVersion) { slotEquityProvider(slot) }
                OccupiedSaveSlotCard(
                    slot = slot,
                    totalEquityJpy = eq,
                    locked = isRealtimeLocked(slot),
                    lockDaysRemaining = remainingLockDays(slot),
                    isOpening = openingSlotIndex == idx,
                    enabled = !busy,
                    onOpen = { onResumeSlot(idx) },
                    onRequestDelete = { onRequestDelete(idx) }
                )
            } else {
                EmptySaveSlotCard(slotNumber = idx + 1, onClick = { if (!busy) onStartNewSetup(idx) })
            }
        }
    }
}

@Composable
private fun TitleHeroBanner(onOpenSettings: () -> Unit) {
    val cfg = LocalConfiguration.current
    val isLandscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE || cfg.screenHeightDp < 520
    Box(modifier = Modifier.fillMaxWidth().height(if (isLandscape) 82.dp else 232.dp)) {
        Image(
            painter = painterResource(id = R.drawable.arena_hero),
            contentDescription = "時限トレード アリーナ背景",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(Color(0xF0080E1C), Color(0xAE080E1C), Color(0x30080E1C)))
            )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isLandscape) 48.dp else 92.dp)
                .align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, VoidBg)))
        )
        TitleHeroTextOverlay(isLandscape)
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 8.dp, end = 12.dp)
                .size(48.dp)
                .border(1.dp, BorderBright, RoundedCornerShape(12.dp)),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = SurfaceDark.copy(alpha = 0.85f),
                contentColor = GoldSoft
            )
        ) {
            Icon(Icons.Filled.Settings, contentDescription = "設定")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TitleHeroTextOverlay(compact: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(
            start = 18.dp,
            end = if (compact) 68.dp else 18.dp,
            top = if (compact) 8.dp else 14.dp,
            bottom = if (compact) 8.dp else 14.dp
        ),
        verticalArrangement = Arrangement.Bottom
    ) {
        if (!compact) {
            GamePillBadge(
                text = "鉄人セーブ・過去巻き戻し不可",
                bgColor = Color(0xFF1B1206),
                fgColor = GoldSoft,
                borderColor = AmberGold,
                icon = Icons.Filled.Shield
            )
            Spacer(Modifier.height(6.dp))
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "時限トレード",
                color = TextPrimary,
                fontSize = if (compact) 22.sp else 26.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            GamePillBadge("2週・1月・3月", CyanBg, CyanAccent, CyanAccent)
        }
        if (!compact) {
            Text(
                text = "PERIOD TRADER  -  NO UNDO STRATEGY",
                color = CyanAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "決めた周期まで動けない。中断は自由、だが過去の決断には戻れない。",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun OccupiedSaveSlotCard(
    slot: SaveSlotState,
    totalEquityJpy: Double,
    locked: Boolean,
    lockDaysRemaining: Int,
    isOpening: Boolean = false,
    enabled: Boolean = true,
    onOpen: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val borderCol = when {
        isOpening -> CyanAccent
        slot.retiredEarly -> Color(0xFF64748B)
        slot.isCompleted -> AmberGold
        locked -> Color(0xFF475569)
        else -> BorderBright
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = BorderStroke(1.5.dp, borderCol),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onOpen)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OccupiedSlotHeader(slot, locked, lockDaysRemaining, isOpening)
            OccupiedSlotFooter(slot, totalEquityJpy, locked, onRequestDelete)
        }
    }
}

@Composable
private fun OccupiedSlotHeader(
    slot: SaveSlotState,
    locked: Boolean,
    lockDaysRemaining: Int,
    isOpening: Boolean = false
) {
    val updatedStr = SlotTimeFmt.format(Date(slot.updatedAtEpochMs))
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            slot.title,
            color = TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "TURN ${slot.currentTurn}・$updatedStr",
                color = TextMuted,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            when {
                isOpening -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CyanAccent)
                    GamePillBadge("再開中...", CyanBg, CyanAccent, CyanAccent)
                }
                slot.retiredEarly -> GamePillBadge(
                    "リタイア",
                    SurfaceAlt,
                    TextSecondary,
                    Color(0xFF64748B),
                    Icons.Filled.Flag
                )
                slot.isCompleted -> GamePillBadge("完走済", GoldBg, GoldSoft, AmberGold)
                locked -> GamePillBadge("待機・${lockDaysRemaining}日後", GoldBg, GoldSoft, AmberGold, Icons.Filled.Lock)
                else -> GamePillBadge("再開可", CyanBg, CyanAccent, CyanAccent, Icons.Filled.PlayArrow)
            }
        }
    }
}

@Composable
private fun OccupiedSlotFooter(
    slot: SaveSlotState,
    totalEquityJpy: Double,
    locked: Boolean,
    onRequestDelete: () -> Unit
) {
    val palette = LocalMarketColors.current
    val principal = slot.cumulativePrincipalJpy.coerceAtLeast(1.0)
    val roiPct = ((totalEquityJpy - principal) / principal) * 100.0
    val retColor = when {
        abs(roiPct) < 0.05 -> TextSecondary
        roiPct > 0.0 -> palette.upColor
        else -> palette.downColor
    }
    val levTxt = if (slot.config.effectiveLeverageAllowed) "レバ可" else "現物"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    formatJpy(totalEquityJpy),
                    color = if (locked) TextSecondary else TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = MonoFontFamily,
                    maxLines = 1
                )
                Text(
                    formatSignedPct(roiPct),
                    color = retColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = MonoFontFamily,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                "${slot.config.interval.labelJa}・${slot.config.ruleMode.numberTag}$levTxt",
                color = if (slot.config.effectiveLeverageAllowed) VioletSoft else TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onRequestDelete,
            modifier = Modifier.size(48.dp).border(1.dp, BorderMuted, RoundedCornerShape(12.dp)),
            colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceDeep, contentColor = RoseDown)
        ) {
            Icon(Icons.Filled.Delete, contentDescription = "セーブ削除")
        }
    }
}

@Composable
private fun EmptySaveSlotCard(slotNumber: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceDeep)
            .border(1.2.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
            Text(
                "スロット $slotNumber：空き枠（新規データを保存）",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2
            )
        }
        Text("空き", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, softWrap = false)
    }
}

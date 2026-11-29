package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.periodtrader.app.BuildConfig
import com.periodtrader.app.domain.model.AppPreferences
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.PrimaryTealButton
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.CyanBg
import com.periodtrader.app.ui.theme.EmeraldUp
import com.periodtrader.app.ui.theme.GoldBg
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.JapanUpRed
import com.periodtrader.app.ui.theme.OnGoldDark
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TealBg
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary

private data class TutorialPage(
    val badge: String,
    val title: String,
    val body: String,
    val icon: ImageVector,
    val accent: Color,
    val badgeBg: Color
)

private val TUTORIAL_PAGES = listOf(
    TutorialPage(
        badge = "STEP 1 / 4",
        title = "決めた周期まで動けない\n「時限トレード」",
        body = "売買周期（2週間・1カ月・3カ月）を決め、ターンを確定すると次の周期まで操作できません。" +
            "過去へ巻き戻せない鉄人セーブ仕様のもと、1手先を読んで資産を築きましょう。",
        icon = Icons.Filled.Shield,
        accent = GoldSoft,
        badgeBg = GoldBg
    ),
    TutorialPage(
        badge = "STEP 2 / 4",
        title = "日足チャートと\n世界情勢・米指標を読め",
        body = "株式ETF・既発国債・投資信託・為替FXの4つの戦場を用意。日足・SMA25に加えて" +
            "世界情勢イベントや米国CPI・雇用統計がチャート上の吹き出しで確認できます。",
        icon = Icons.AutoMirrored.Filled.ShowChart,
        accent = CyanAccent,
        badgeBg = CyanBg
    ),
    TutorialPage(
        badge = "STEP 3 / 4",
        title = "同時発注キューに積んで\nターン進行",
        body = "各戦場のチャート画面から「買い・売決済・空売り・ドテン」を予約して司令室のキューへ積み、" +
            "一括確定すると実在マーケットデータに沿って期間が一気に進みます。",
        icon = Icons.Filled.Bolt,
        accent = EmeraldUp,
        badgeBg = TealBg
    ),
    TutorialPage(
        badge = "STEP 4 / 4",
        title = "中断・再開＆設定は\n右上からいつでも",
        body = "最大3枠のセーブデータでいつでも中断・再開が可能です。成績はPDFレポートで保存でき、" +
            "画面右上の歯車ボタンからカラー方式・効果音・チュートリアルをいつでも調整できます。",
        icon = Icons.Filled.Description,
        accent = CyanAccent,
        badgeBg = CyanBg
    )
)

@Composable
internal fun PreferenceSoundRow(enabled: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .border(1.dp, BorderMuted, RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = null,
                tint = CyanAccent,
                modifier = Modifier.size(18.dp)
            )
            Text("効果音・バイブ演出", color = TextPrimary, fontSize = 14.sp)
        }
        Switch(
            checked = enabled,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldUp)
        )
    }
}

@Composable
internal fun PreferenceColorSchemeRow(useJapanColors: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .border(1.dp, BorderMuted, RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.TrendingUp,
                contentDescription = null,
                tint = CyanAccent,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text("相場カラー設定", color = TextPrimary, fontSize = 14.sp)
                Text("ローソク・騰落の配色切替", color = TextMuted, fontSize = 12.sp)
            }
        }
        if (useJapanColors) {
            GamePillBadge("日本 赤↑/緑↓", Color(0xFF3B0E1D), JapanUpRed, JapanUpRed)
        } else {
            GamePillBadge("国際 緑↑/赤↓", TealBg, EmeraldUp, EmeraldUp)
        }
    }
}

@Composable
internal fun TitleSettingsDialog(
    preferences: AppPreferences,
    onToggleSound: () -> Unit,
    onToggleColorScheme: () -> Unit,
    onReplayTutorial: () -> Unit,
    onDismiss: () -> Unit,
    onToggleDailyReminder: () -> Unit = {},
    notificationsEnabled: Boolean = false,
    notificationFeedback: String? = null,
    onTestNotification: () -> Unit = {}
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD6050914))
                .safeDrawingPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            TitleSettingsSurface(
                preferences = preferences,
                onToggleSound = onToggleSound,
                onToggleColorScheme = onToggleColorScheme,
                onReplayTutorial = onReplayTutorial,
                onToggleDailyReminder = onToggleDailyReminder,
                notificationsEnabled = notificationsEnabled,
                notificationFeedback = notificationFeedback,
                onTestNotification = onTestNotification,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun TitleSettingsSurface(
    preferences: AppPreferences,
    onToggleSound: () -> Unit,
    onToggleColorScheme: () -> Unit,
    onReplayTutorial: () -> Unit,
    onToggleDailyReminder: () -> Unit,
    notificationsEnabled: Boolean,
    notificationFeedback: String?,
    onTestNotification: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceDark,
        border = BorderStroke(1.5.dp, BorderBright),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Settings, null, tint = GoldSoft, modifier = Modifier.size(20.dp))
                    Text("環境設定・ガイド", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "閉じる", tint = TextSecondary)
                }
            }
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PreferenceSoundRow(preferences.soundAndHapticsEnabled, onToggleSound)
                PreferenceColorSchemeRow(preferences.useJapanColorScheme, onToggleColorScheme)
                PreferenceNotificationRow(
                    dailyReminderEnabled = preferences.dailyReminderEnabled,
                    notificationsEnabled = notificationsEnabled,
                    notificationFeedback = notificationFeedback,
                    onToggleDailyReminder = onToggleDailyReminder,
                    onTestNotification = onTestNotification
                )
                TutorialReplayRow(onReplayTutorial)
                Text(
                    text = "時限トレード v${BuildConfig.VERSION_NAME} ｜ 収録相場 2007/01〜2026/11",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
            PrimaryTealButton("閉じる", onClick = onDismiss)
        }
    }
}

@Composable
private fun PreferenceNotificationRow(
    dailyReminderEnabled: Boolean,
    notificationsEnabled: Boolean,
    notificationFeedback: String?,
    onToggleDailyReminder: () -> Unit,
    onTestNotification: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .border(1.dp, BorderMuted, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleDailyReminder),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Notifications, null, tint = GoldSoft, modifier = Modifier.size(18.dp))
                Column {
                    Text("解禁・20時通知", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = notificationFeedback ?: "PDF保存・解禁時に通知＆直接開く",
                        color = TextMuted,
                        fontSize = 11.5.sp
                    )
                }
            }
            Switch(
                checked = dailyReminderEnabled,
                onCheckedChange = { onToggleDailyReminder() },
                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldUp)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onTestNotification),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "通知テスト送信",
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            if (notificationsEnabled) {
                GamePillBadge("テスト送信", TealBg, EmeraldUp, EmeraldUp)
            } else {
                GamePillBadge("通知を許可", GoldBg, GoldSoft, AmberGold)
            }
        }
    }
}

@Composable
private fun TutorialReplayRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .border(1.dp, BorderMuted, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = GoldSoft,
                modifier = Modifier.size(18.dp)
            )
            Text("チュートリアルをもう一度見る", color = TextPrimary, fontSize = 14.sp)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextSecondary)
    }
}

@Composable
internal fun FirstLaunchTutorialDialog(onFinishTutorial: () -> Unit, onStepTap: () -> Unit = {}) {
    var pageIdx by remember { mutableIntStateOf(0) }
    val page = TUTORIAL_PAGES[pageIdx]
    Dialog(
        onDismissRequest = onFinishTutorial,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xDB050914))
                .safeDrawingPadding()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceDark,
                border = BorderStroke(1.5.dp, page.accent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    TutorialStepBody(page, pageIdx, onSkip = onFinishTutorial)
                    TutorialFooterButtons(
                        pageIdx = pageIdx,
                        lastIdx = TUTORIAL_PAGES.lastIndex,
                        onPrev = {
                            if (pageIdx > 0) {
                                onStepTap()
                                pageIdx -= 1
                            }
                        },
                        onNext = {
                            if (pageIdx < TUTORIAL_PAGES.lastIndex) {
                                onStepTap()
                                pageIdx += 1
                            } else {
                                onFinishTutorial()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TutorialStepBody(page: TutorialPage, pageIdx: Int, onSkip: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        GamePillBadge(page.badge, page.badgeBg, page.accent, page.accent, icon = page.icon)
        TextButton(onClick = onSkip) { Text("スキップ", color = TextMuted, fontSize = 12.sp) }
    }
    Text(page.title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
    Text(page.body, color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TUTORIAL_PAGES.indices.forEach { i ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .height(8.dp)
                    .size(if (i == pageIdx) 20.dp else 8.dp, 8.dp)
                    .clip(CircleShape)
                    .background(if (i == pageIdx) page.accent else BorderMuted)
            )
        }
    }
}

@Composable
private fun TutorialFooterButtons(pageIdx: Int, lastIdx: Int, onPrev: () -> Unit, onNext: () -> Unit) {
    val isNarrow = LocalConfiguration.current.screenWidthDp <= 345
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (pageIdx > 0) {
            OutlinedButton(
                onClick = onPrev,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                border = BorderStroke(1.2.dp, BorderMuted),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
            ) { Text("戻る", fontSize = if (isNarrow) 12.5.sp else 14.sp, fontWeight = FontWeight.Bold) }
        }
        Button(
            onClick = onNext,
            modifier = Modifier.weight(if (pageIdx > 0) 1.6f else 1f).heightIn(min = 48.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = OnGoldDark)
        ) {
            Text(
                if (pageIdx == lastIdx) "トレードを始める！" else "次へ",
                fontSize = if (isNarrow) 12.5.sp else 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.periodtrader.app.domain.model.AppPreferences
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.ui.components.ConfirmDialog
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.PrimaryGoldButton
import com.periodtrader.app.ui.components.PrimaryTealButton
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.EmeraldUp
import com.periodtrader.app.ui.theme.RoseBg
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TealBg
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary

/** Screen 07: Edge-to-Edge Pause, Suspend-Save & Environment Settings Overlay. */
@Composable
fun PauseOverlayDialog(
    slot: SaveSlotState,
    preferences: AppPreferences,
    onResume: () -> Unit,
    onSaveAndSuspendToTitle: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleColorScheme: () -> Unit,
    onOpenRulesOverview: () -> Unit,
    onRetireToFinalResult: () -> Unit
) {
    var confirmRetire by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onResume,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                Color(0xD6050914)
            ).safeDrawingPadding().padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            PauseModalSurface(
                slot = slot,
                preferences = preferences,
                onResume = onResume,
                onSaveAndSuspendToTitle = onSaveAndSuspendToTitle,
                onToggleSound = onToggleSound,
                onToggleColorScheme = onToggleColorScheme,
                onOpenRulesOverview = onOpenRulesOverview,
                onRequestRetire = { confirmRetire = true }
            )
        }
    }

    if (confirmRetire) {
        ConfirmDialog(
            title = "このゲームをリタイアしますか？",
            message = "終了確定すると司令室には戻れません。現在の記録で最終戦績レポートを作成します。",
            confirmText = "終了して最終戦績へ",
            isDestructive = true,
            onConfirm = {
                confirmRetire = false
                onRetireToFinalResult()
            },
            onDismiss = { confirmRetire = false }
        )
    }
}

@Composable
private fun PauseModalSurface(
    slot: SaveSlotState,
    preferences: AppPreferences,
    onResume: () -> Unit,
    onSaveAndSuspendToTitle: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleColorScheme: () -> Unit,
    onOpenRulesOverview: () -> Unit,
    onRequestRetire: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceDark,
        border = BorderStroke(1.5.dp, BorderBright),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PauseHeaderSection(slot)
            PrimaryTealButton("ゲームを再開", Icons.Filled.PlayArrow, onClick = onResume)
            PrimaryGoldButton("中断保存してタイトルへ", Icons.Filled.Bookmark, onClick = onSaveAndSuspendToTitle)
            PreferenceSoundRow(preferences.soundAndHapticsEnabled, onToggleSound)
            PreferenceColorSchemeRow(preferences.useJapanColorScheme, onToggleColorScheme)
            PauseRulesOverviewRow(onOpenRulesOverview)
            PauseRetireButton(onRequestRetire)
        }
    }
}

@Composable
private fun PauseHeaderSection(slot: SaveSlotState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.Pause, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
            Text(
                text = "ポーズ・中断",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TURN ${slot.currentTurn} (${slot.currentDateIso})・巻戻し不可",
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            GamePillBadge("自動保存済", TealBg, EmeraldUp, EmeraldUp, Icons.Filled.CheckCircle)
        }
    }
}

@Composable
private fun PauseRulesOverviewRow(onOpenRulesOverview: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .border(1.dp, BorderMuted, RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenRulesOverview)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.Tune, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
            Text("現在のルール・増額プラン確認", color = TextPrimary, fontSize = 14.sp)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextSecondary)
    }
}

@Composable
private fun PauseRetireButton(onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RoseBg, contentColor = RoseDown),
        border = BorderStroke(1.2.dp, RoseDown)
    ) {
        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(6.dp))
        Text(
            text = "リタイアして最終戦績へ",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

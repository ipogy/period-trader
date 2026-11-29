package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.SurplusPlanStep
import com.periodtrader.app.domain.model.TradeInterval
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.GameTopAppBar
import com.periodtrader.app.ui.components.PrimaryGoldButton
import com.periodtrader.app.ui.components.SelectablePillButton
import com.periodtrader.app.ui.components.StickyFooterContainer
import com.periodtrader.app.ui.state.SetupForecastCalculator
import com.periodtrader.app.ui.state.formatJpy
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.EmeraldUp
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceAlt
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TealBg
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VoidBg
import java.text.NumberFormat
import java.util.Locale

/** Screen 03: New Game Setup Step 2 - Initial Capital Input & Scheduled Surplus Cash Injections. */
@Composable
fun SetupCapitalScreen(
    draft: GameSetupConfig,
    onBack: () -> Unit,
    onUpdateCapital: (Double) -> Unit,
    onToggleSurplusEnabled: (Boolean) -> Unit,
    onSaveSurplusStep: (SurplusPlanStep) -> Unit,
    onDeleteSurplusStep: (String) -> Unit,
    onLaunchGame: () -> Unit
) {
    var showCapDialog by remember { mutableStateOf(false) }
    var editingStep by remember { mutableStateOf<SurplusPlanStep?>(null) }
    var showNewStepDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = VoidBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            val isCompact = LocalConfiguration.current.screenWidthDp <= 360
            GameTopAppBar(
                title = if (isCompact) "軍資金・増額設定" else "軍資金と増額プラン",
                onBack = onBack,
                rightBadge = { GamePillBadge("STEP 2 / 2", SurfaceDark, CyanAccent, BorderBright) }
            )
        },
        bottomBar = {
            StickyFooterContainer {
                PrimaryGoldButton("この資金ルールで相場へ出撃する", Icons.Filled.Lock, onClick = onLaunchGame)
            }
        }
    ) { innerPadding ->
        SetupCapitalBody(
            draft = draft,
            modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
            onEditCapital = { showCapDialog = true },
            onUpdateCapital = onUpdateCapital,
            onToggleSurplusEnabled = onToggleSurplusEnabled,
            onAddStep = { showNewStepDialog = true },
            onEditStep = { editingStep = it },
            onDeleteSurplusStep = onDeleteSurplusStep
        )
    }

    SetupCapitalDialogHosts(
        draftCapital = draft.initialCapitalJpy,
        interval = draft.interval,
        showCapDialog = showCapDialog,
        showNewStepDialog = showNewStepDialog,
        editingStep = editingStep,
        onUpdateCapital = {
            onUpdateCapital(it)
            showCapDialog = false
        },
        onDismissCap = { showCapDialog = false },
        onSaveStep = { step ->
            onSaveSurplusStep(step)
            editingStep = null
            showNewStepDialog = false
        },
        onDismissStep = {
            editingStep = null
            showNewStepDialog = false
        }
    )
}

@Composable
private fun SetupCapitalBody(
    draft: GameSetupConfig,
    modifier: Modifier,
    onEditCapital: () -> Unit,
    onUpdateCapital: (Double) -> Unit,
    onToggleSurplusEnabled: (Boolean) -> Unit,
    onAddStep: () -> Unit,
    onEditStep: (SurplusPlanStep) -> Unit,
    onDeleteSurplusStep: (String) -> Unit
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        InitialCapitalCard(draft.initialCapitalJpy, onEdit = onEditCapital, onSelectPreset = onUpdateCapital)
        SurplusPlanCard(draft, onToggleSurplusEnabled, onAddStep, onEditStep, onDeleteSurplusStep)
        EngineFeaturesSummaryCard()
    }
}

@Composable
private fun SetupCapitalDialogHosts(
    draftCapital: Double,
    interval: TradeInterval,
    showCapDialog: Boolean,
    showNewStepDialog: Boolean,
    editingStep: SurplusPlanStep?,
    onUpdateCapital: (Double) -> Unit,
    onDismissCap: () -> Unit,
    onSaveStep: (SurplusPlanStep) -> Unit,
    onDismissStep: () -> Unit
) {
    if (showCapDialog) {
        CapitalEditDialog(draftCapital, onConfirm = onUpdateCapital, onDismiss = onDismissCap)
    }
    if (showNewStepDialog || editingStep != null) {
        SurplusStepDialog(initial = editingStep, interval = interval, onSave = onSaveStep, onDismiss = onDismissStep)
    }
}

@Composable
private fun InitialCapitalCard(capitalJpy: Double, onEdit: () -> Unit, onSelectPreset: (Double) -> Unit) {
    val formatted = NumberFormat.getNumberInstance(Locale.JAPAN).format(capitalJpy.toLong())
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = BorderStroke(1.5.dp, BorderMuted),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "初期軍資金（日本円・手入力可）",
                    color = TextSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text("10万〜1億円", color = TextMuted, fontSize = 12.sp, softWrap = false)
            }
            CapitalDisplayBox(formatted = formatted, onEdit = onEdit)
            CapitalPresetRow(selectedCapital = capitalJpy, onSelectPreset = onSelectPreset)
        }
    }
}

@Composable
private fun CapitalDisplayBox(formatted: String, onEdit: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .border(1.5.dp, CyanAccent, RoundedCornerShape(12.dp))
            .clickable(onClick = onEdit)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("¥", color = TextMuted, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = MonoFontFamily)
            Text(
                formatted,
                color = GoldSoft,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = MonoFontFamily
            )
        }
        IconButton(
            onClick = onEdit,
            modifier = Modifier.size(48.dp).border(1.dp, BorderMuted, RoundedCornerShape(10.dp)),
            colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceDark, contentColor = CyanAccent)
        ) {
            Icon(Icons.Filled.Edit, contentDescription = "初期金額編集")
        }
    }
}

@Composable
private fun CapitalPresetRow(selectedCapital: Double, onSelectPreset: (Double) -> Unit) {
    val isNarrow = LocalConfiguration.current.screenWidthDp <= 360
    val presets = listOf(
        500_000.0 to (if (isNarrow) "50万" else "¥50万"),
        1_000_000.0 to (if (isNarrow) "100万" else "¥100万"),
        3_000_000.0 to (if (isNarrow) "300万" else "¥300万"),
        10_000_000.0 to (if (isNarrow) "1000万" else "¥1000万")
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 5.dp else 8.dp)
    ) {
        presets.forEach { (amt, lbl) ->
            SelectablePillButton(lbl, selectedCapital == amt, { onSelectPreset(amt) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SurplusPlanCard(
    draft: GameSetupConfig,
    onToggleSurplusEnabled: (Boolean) -> Unit,
    onAddStep: () -> Unit,
    onEditStep: (SurplusPlanStep) -> Unit,
    onDeleteStep: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = BorderStroke(1.5.dp, BorderMuted),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val forecastJpy = SetupForecastCalculator.forecastTotalPrincipalJpy(draft)
            val isNarrow = LocalConfiguration.current.screenWidthDp <= 360
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "余剰資金 増額プラン",
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "総投入 ${formatJpy(forecastJpy)}",
                    color = GoldSoft,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = MonoFontFamily,
                    softWrap = false
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectablePillButton(if (isNarrow) "増額あり" else "増額プランあり", draft.surplusPlanEnabled, {
                    onToggleSurplusEnabled(true)
                }, Modifier.weight(1f), TealBg, EmeraldUp, EmeraldUp)
                SelectablePillButton(if (isNarrow) "増額なし" else "増額なし(初期のみ)", !draft.surplusPlanEnabled, {
                    onToggleSurplusEnabled(false)
                }, Modifier.weight(1f), SurfaceAlt, TextPrimary, CyanAccent)
            }
            if (draft.surplusPlanEnabled) {
                SurplusStepsListSection(draft.interval, draft.surplusSteps, onEditStep, onDeleteStep, onAddStep)
            } else {
                Text(
                    "初期軍資金のみで運用します（途中の追加入金は行われません）。",
                    color = TextMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SurplusStepsListSection(
    interval: TradeInterval,
    steps: List<SurplusPlanStep>,
    onEditStep: (SurplusPlanStep) -> Unit,
    onDeleteStep: (String) -> Unit,
    onAddStep: () -> Unit
) {
    Text(
        "${interval.labelJa}周期換算で投入（同月の定期積立とボーナスは合算）",
        color = CyanAccent,
        fontSize = 12.sp
    )
    steps.forEach { step ->
        SurplusStepRow(step, interval, onEdit = { onEditStep(step) }, onDelete = { onDeleteStep(step.id) })
    }
    Button(
        onClick = onAddStep,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SurfaceAlt, contentColor = CyanAccent),
        border = BorderStroke(1.dp, BorderBright)
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(" 増額段階・臨時投入を追加する", fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EngineFeaturesSummaryCard() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TealBg,
        border = BorderStroke(1.dp, EmeraldUp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldUp,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    "実戦コスト・インカム計算エンジン：全項目有効",
                    color = EmeraldUp,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "株式配当・投信分配金・既発国債半年利払・経過利子・FXスワップ・" +
                    "売買手数料/スプレッド・税20.315%をターン決済時に厳密計算",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun SurplusStepRow(step: SurplusPlanStep, interval: TradeInterval, onEdit: () -> Unit, onDelete: () -> Unit) {
    val amtTxt = when {
        step.isOneTimeBonus -> "+${formatJpy(step.monthlyAmountJpy)}（単発）"
        interval == TradeInterval.ONE_MONTH -> "+${formatJpy(step.monthlyAmountJpy)} / 月"
        else -> {
            val perTurn = formatJpy(step.monthlyAmountJpy * interval.approxMonths)
            "+$perTurn / ${interval.labelJa}（月換算 ${formatJpy(step.monthlyAmountJpy)}）"
        }
    }
    val timingStr = if (step.isOneTimeBonus) {
        val t = step.targetTurn ?: step.fromTurn
        val m = String.format(Locale.US, "%.1f", t * interval.approxMonths).removeSuffix(".0")
        "第${t}ターン（約${m}カ月目）"
    } else {
        val m1 = String.format(Locale.US, "%.1f", step.fromTurn * interval.approxMonths).removeSuffix(".0")
        val toT = step.toTurn
        if (toT != null) {
            val m2 = String.format(Locale.US, "%.1f", toT * interval.approxMonths).removeSuffix(".0")
            "第${step.fromTurn}〜${toT}T（約$m1〜${m2}カ月目）"
        } else {
            "第${step.fromTurn}T以降（約${m1}カ月目〜）"
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .border(1.dp, BorderMuted, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
            Text(step.labelJa, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(timingStr, color = TextMuted, fontSize = 11.sp)
            Text(
                amtTxt,
                color = if (step.isOneTimeBonus) GoldSoft else EmeraldUp,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MonoFontFamily
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(48.dp).border(1.dp, BorderMuted, RoundedCornerShape(10.dp)),
                colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceDark, contentColor = CyanAccent)
            ) { Icon(Icons.Filled.Edit, contentDescription = "編集") }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp).border(1.dp, BorderMuted, RoundedCornerShape(10.dp)),
                colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceDark, contentColor = RoseDown)
            ) { Icon(Icons.Filled.Delete, contentDescription = "削除") }
        }
    }
}

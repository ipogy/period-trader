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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.domain.model.GameSetupConfig
import com.periodtrader.app.domain.model.ScenarioPreset
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.domain.model.TradeInterval
import com.periodtrader.app.domain.model.TradingRuleMode
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.GameTopAppBar
import com.periodtrader.app.ui.components.LeverageSurfaceCard
import com.periodtrader.app.ui.components.PrimaryTealButton
import com.periodtrader.app.ui.components.SelectablePillButton
import com.periodtrader.app.ui.components.StickyFooterContainer
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.EmeraldUp
import com.periodtrader.app.ui.theme.GoldBg
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.OnGoldDark
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TealBg
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VioletBorderDim
import com.periodtrader.app.ui.theme.VioletSub
import com.periodtrader.app.ui.theme.VoidBg

/** Screen 02: New Game Setup Step 1 (Time Mode, Scenario/Custom Date Range, Interval, Rules ①②③ + Leverage). */
@Composable
fun SetupRulesScreen(
    draft: GameSetupConfig,
    onBack: () -> Unit,
    onSelectTimeMode: (TimeProgressionMode) -> Unit,
    onSelectScenario: (ScenarioPreset) -> Unit,
    onUpdateCustomDates: (startIso: String, endIso: String) -> Unit,
    onSelectInterval: (TradeInterval) -> Unit,
    onSelectRule: (TradingRuleMode) -> Unit,
    onToggleLeverage: (Boolean) -> Unit,
    onNextCapital: () -> Unit
) {
    var showDateDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = VoidBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            GameTopAppBar(
                title = "舞台とルール設定",
                onBack = onBack,
                rightBadge = { GamePillBadge("STEP 1 / 2", SurfaceDark, CyanAccent, BorderBright) }
            )
        },
        bottomBar = { SetupRulesFooter(onNextCapital = onNextCapital) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TimeModeSelectorSection(draft.timeMode, onSelectTimeMode)
            ScenarioPickerSection(draft, onSelectScenario, onOpenCustomDates = { showDateDialog = true })
            IntervalSelectorSection(draft.interval, onSelectInterval)
            RulesSelectorSection(draft, onSelectRule, onToggleLeverage)
        }
    }

    if (showDateDialog) {
        CustomDateRangeDialog(
            initialStart = draft.startDateIso,
            initialEnd = draft.endDateIso,
            onConfirm = { s, e ->
                onUpdateCustomDates(s, e)
                showDateDialog = false
            },
            onDismiss = { showDateDialog = false }
        )
    }
}

@Composable
private fun SetupRulesFooter(onNextCapital: () -> Unit) {
    StickyFooterContainer {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "設定したルールは開始後に変更できません",
                color = TextMuted,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth()
            )
            PrimaryTealButton(
                text = "次へ：軍資金と増額プランを組む",
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                onClick = onNextCapital
            )
        }
    }
}

@Composable
private fun TimeModeSelectorSection(
    selectedMode: TimeProgressionMode,
    onSelectTimeMode: (TimeProgressionMode) -> Unit
) {
    Text("時間進行モード（歴史 / リアルタイム）", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TimeModeButton(
            label = "歴史リプレイ",
            selected = selectedMode == TimeProgressionMode.HISTORICAL_REPLAY,
            icon = Icons.Filled.History,
            accent = EmeraldUp,
            bg = TealBg,
            onClick = { onSelectTimeMode(TimeProgressionMode.HISTORICAL_REPLAY) },
            modifier = Modifier.weight(1f)
        )
        TimeModeButton(
            label = "リアルタイム",
            selected = selectedMode == TimeProgressionMode.REALTIME_SYNC,
            icon = Icons.Filled.Public,
            accent = CyanAccent,
            bg = TealBg,
            onClick = { onSelectTimeMode(TimeProgressionMode.REALTIME_SYNC) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ScenarioPickerSection(
    draft: GameSetupConfig,
    onSelectScenario: (ScenarioPreset) -> Unit,
    onOpenCustomDates: () -> Unit
) {
    if (draft.timeMode == TimeProgressionMode.REALTIME_SYNC) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceDark,
            border = BorderStroke(1.dp, CyanAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "リアルタイム実戦：現在日(${draft.startDateIso})で初回注文後、" +
                    "設定周期ごとに次ターン解禁（年代選択は無効）。",
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(12.dp)
            )
        }
        return
    }
    Text("開始年代・期間指定", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EraChipCard("2008", "リーマン", draft.scenarioPreset == ScenarioPreset.LEHMAN_2008, {
            onSelectScenario(ScenarioPreset.LEHMAN_2008)
        }, Modifier.weight(1f))
        EraChipCard("2020", "コロナ〜AI", draft.scenarioPreset == ScenarioPreset.COVID_AI_2020, {
            onSelectScenario(ScenarioPreset.COVID_AI_2020)
        }, Modifier.weight(1f))
        EraChipCard(
            "自由指定",
            "任意日付",
            draft.scenarioPreset == ScenarioPreset.CUSTOM,
            onOpenCustomDates,
            Modifier.weight(1f)
        )
    }
    SelectedDateRangeBanner(draft.startDateIso, draft.endDateIso, onOpenCustomDates)
}

@Composable
private fun SelectedDateRangeBanner(startDateIso: String, endDateIso: String, onOpenCustomDates: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .border(1.2.dp, BorderMuted, RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenCustomDates)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Filled.CalendarToday,
                contentDescription = null,
                tint = CyanAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "${startDateIso.replace('-', '/')} 〜 ${endDateIso.replace('-', '/')}",
                color = TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = MonoFontFamily,
                maxLines = 1
            )
        }
        Text("期間変更", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, softWrap = false)
    }
}

@Composable
private fun IntervalSelectorSection(selected: TradeInterval, onSelectInterval: (TradeInterval) -> Unit) {
    Text("売買周期（2週間 / 1カ月 / 3カ月）", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TradeInterval.entries.forEach { iv ->
            SelectablePillButton(iv.labelJa, selected == iv, { onSelectInterval(iv) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun RulesSelectorSection(
    draft: GameSetupConfig,
    onSelectRule: (TradingRuleMode) -> Unit,
    onToggleLeverage: (Boolean) -> Unit
) {
    Text("取引ルール（①・②・③）", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    RuleRowCard("① 現物ルール（買のみ・保有分から売却可）", "レバ不可", draft.ruleMode == TradingRuleMode.SPOT_SELL_HELD_ONLY) {
        onSelectRule(TradingRuleMode.SPOT_SELL_HELD_ONLY)
    }
    RuleRowCard("② ガチホ買い増し限定（売却不可）", "レバ不可", draft.ruleMode == TradingRuleMode.ACCUMULATE_BUY_ONLY) {
        onSelectRule(TradingRuleMode.ACCUMULATE_BUY_ONLY)
    }
    if (draft.ruleMode == TradingRuleMode.MARGIN_FX_FULL) {
        RuleMarginSelectedCard(draft.leverageEnabled, onToggleLeverage)
    } else {
        RuleRowCard("③ 信用・FXルール（空売り・ドテン可）", "レバ選択可", false) {
            onSelectRule(TradingRuleMode.MARGIN_FX_FULL)
        }
    }
}

@Composable
private fun RuleMarginSelectedCard(leverageEnabled: Boolean, onToggleLeverage: (Boolean) -> Unit) {
    LeverageSurfaceCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "③ 信用・FXルール（空売り・ドテン可）",
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                GamePillBadge("選択中", AmberGold, OnGoldDark)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VioletSub)
                    .border(1.2.dp, VioletBorderDim, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("③専用オプション：レバレッジ", color = GoldSoft, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("株信用 最大3.3x ／ FX 最大25x・追証ライン100%", color = TextSecondary, fontSize = 12.sp)
                }
                SelectablePillButton(
                    text = if (leverageEnabled) "あり" else "なし",
                    selected = leverageEnabled,
                    onClick = { onToggleLeverage(!leverageEnabled) },
                    selectedBg = AmberGold,
                    selectedFg = OnGoldDark
                )
            }
        }
    }
}

@Composable
private fun TimeModeButton(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    accent: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) bg else SurfaceDark)
            .border(1.5.dp, if (selected) accent else BorderMuted, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text(
            " $label",
            color = if (selected) TextPrimary else TextSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EraChipCard(
    topText: String,
    bottomText: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) GoldBg else SurfaceDark)
            .border(1.5.dp, if (selected) AmberGold else BorderMuted, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(topText, color = if (selected) GoldSoft else CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(bottomText, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RuleRowCard(title: String, rightLabel: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) TealBg else SurfaceDark)
            .border(1.4.dp, if (selected) EmeraldUp else BorderMuted, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(rightLabel, color = if (selected) EmeraldUp else TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

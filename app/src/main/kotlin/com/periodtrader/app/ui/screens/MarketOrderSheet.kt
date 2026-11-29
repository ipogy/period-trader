package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.data.MarketDataRepository
import com.periodtrader.app.domain.engine.OrderEstimatorEngine
import com.periodtrader.app.domain.engine.TradingSimulationEngine
import com.periodtrader.app.domain.model.AssetClass
import com.periodtrader.app.domain.model.InstrumentSpec
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.PositionLot
import com.periodtrader.app.domain.model.QueuedOrder
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.displayShortLabel
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.LeverageSurfaceCard
import com.periodtrader.app.ui.components.PrimaryTealButton
import com.periodtrader.app.ui.components.SelectablePillButton
import com.periodtrader.app.ui.state.GameViewModel
import com.periodtrader.app.ui.state.OrderSheetDraft
import com.periodtrader.app.ui.state.formatJpy
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.EmeraldUp
import com.periodtrader.app.ui.theme.GoldBg
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.LocalMarketColors
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.OnGoldDark
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TealBg
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import com.periodtrader.app.ui.theme.VioletBorder
import com.periodtrader.app.ui.theme.VioletBorderDim
import com.periodtrader.app.ui.theme.VioletDeep
import com.periodtrader.app.ui.theme.VioletSoft
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private object OrderSheetConst {
    const val HIGH_LEVERAGE_THRESHOLD = 20.0
    const val LEV_MATCH_TOLERANCE = 0.25
    const val RATIO_TOLERANCE = 0.01
    const val FX_JPY_PAIR_CUTOFF = 20.0
    const val FX_PRESET_LOW = 5.0
    const val FX_PRESET_MID = 10.0
    const val FX_PRESET_MAX = 25.0
    const val ETF_PRESET_MID = 2.0
    const val ETF_PRESET_MAX = 3.3
    const val TENTHS_MULTIPLIER = 10f
}

@Composable
internal fun PositionStatusCard(
    spec: InstrumentSpec,
    slot: SaveSlotState,
    existingLot: PositionLot?,
    queuedForSym: QueuedOrder?,
    curDate: LocalDate,
    marketRepo: MarketDataRepository
) {
    val palette = LocalMarketColors.current
    val ruleTag = if (spec.assetClass == AssetClass.BOND || spec.assetClass == AssetClass.MUTUAL_FUND) {
        "現物"
    } else {
        "${slot.config.ruleMode.numberTag}対応"
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(1.2.dp, BorderMuted),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${spec.displayShortLabel()} 保有・予約状況",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                GamePillBadge(ruleTag, VioletDeep, VioletSoft, VioletBorder)
            }
            if (existingLot != null) {
                val mv = TradingSimulationEngine.computePositionMarketValueJpy(existingLot, curDate, marketRepo)
                val side = if (existingLot.isShort) "売建" else "保有"
                Text(
                    "$side ${existingLot.quantity.toInt()} ${spec.unitLabel} ｜ 評価 ${formatJpy(mv)}",
                    color = palette.upColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text("現在ポジション：なし", color = TextMuted, fontSize = 12.sp)
            }
            val queueText = if (queuedForSym != null) {
                val reqStr = formatJpy(queuedForSym.estimatedMarginRequiredJpy)
                val qtyStr = "${queuedForSym.quantity.toInt()}${spec.unitLabel}"
                "今ターン予約済：${queuedForSym.action.labelJa} $qtyStr ($reqStr)"
            } else {
                "待機予約：なし（下のボタンからチャート上で即注文）"
            }
            Text(queueText, color = if (queuedForSym != null) GoldSoft else CyanAccent, fontSize = 12.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OrderBottomSheetHost(
    slot: SaveSlotState,
    draft: OrderSheetDraft,
    stepLot: Double,
    onDismiss: () -> Unit,
    onQtyChange: (Double) -> Unit,
    onRatioClick: (Double) -> Unit,
    onLeverageChange: (Double) -> Unit,
    onConfirmAdd: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color(0x8F04070F),
        containerColor = SurfaceDark,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        InlineOrderSheetContent(
            slot,
            draft,
            stepLot,
            onDismiss,
            onQtyChange,
            onRatioClick,
            onLeverageChange,
            onConfirmAdd
        )
    }
}

@Composable
private fun InlineOrderSheetContent(
    slot: SaveSlotState,
    draft: OrderSheetDraft,
    stepLot: Double,
    onClose: () -> Unit,
    onQtyChange: (Double) -> Unit,
    onRatioClick: (Double) -> Unit,
    onLeverageChange: (Double) -> Unit,
    onConfirmAdd: () -> Unit
) {
    val maxLev = OrderEstimatorEngine.maxAllowedLeverage(slot.config, draft.spec)
    val shortage = draft.postOrderRemainingCashJpy < 0.0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OrderSheetHeader(slot, draft, onClose)
            OrderQtyControlRow(draft.quantity, stepLot, draft.spec.unitLabel, onQtyChange)
            OrderRatioRow(draft.action, draft.selectedRatioFraction, onRatioClick)
            if (maxLev > 1.0 && draft.action != OrderAction.SELL_HOLDING) {
                OrderLeverageCard(draft, maxLev, onLeverageChange)
            }
            OrderEstimateCard(draft, shortage)
        }
        HorizontalDivider(color = BorderMuted, thickness = 1.dp)
        Box(modifier = Modifier.fillMaxWidth().background(SurfaceDark).padding(horizontal = 16.dp, vertical = 10.dp)) {
            PrimaryTealButton(
                text = if (shortage) "余力不足（数量を調整）" else "同時発注キューに追加",
                icon = Icons.Filled.Add,
                enabled = !shortage,
                onClick = onConfirmAdd
            )
        }
    }
}

@Composable
private fun OrderSheetHeader(slot: SaveSlotState, draft: OrderSheetDraft, onClose: () -> Unit) {
    val existing = slot.positions[draft.spec.id]
    val subText = if (draft.action == OrderAction.DOTEN_REVERSE && existing != null) {
        val closeSide = if (existing.isShort) "売" else "買"
        val openSide = if (existing.isShort) "新規買" else "新規売"
        "保有$closeSide${existing.quantity.toInt()}決済→$openSide ｜ ${draft.spec.nameJa}"
    } else {
        draft.spec.nameJa
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "${draft.spec.displayShortLabel()} ${draft.action.labelJa}",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(subText, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(48.dp).border(1.dp, BorderMuted, RoundedCornerShape(12.dp)),
            colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceDeep, contentColor = TextSecondary)
        ) { Icon(Icons.Filled.Close, contentDescription = "閉じる") }
    }
}

@Composable
private fun OrderQtyControlRow(quantity: Double, stepLot: Double, unitLabel: String, onQtyChange: (Double) -> Unit) {
    var rawText by remember(quantity.toInt()) { mutableStateOf(quantity.toInt().toString()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .border(1.2.dp, BorderBright, RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = { onQtyChange(quantity - stepLot) },
            modifier = Modifier.size(48.dp).border(1.dp, BorderMuted, RoundedCornerShape(10.dp)),
            colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceDark, contentColor = TextPrimary)
        ) { Icon(Icons.Filled.Remove, contentDescription = "減らす") }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BasicTextField(
                value = rawText,
                onValueChange = { txt ->
                    val clean = txt.filter { it.isDigit() }.take(8)
                    rawText = clean
                    clean.toDoubleOrNull()?.takeIf { it >= stepLot }?.let(onQtyChange)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                cursorBrush = SolidColor(CyanAccent),
                textStyle = TextStyle(
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = MonoFontFamily,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.widthIn(min = 60.dp, max = 140.dp)
            )
            Text(unitLabel, color = TextMuted, fontSize = 13.sp)
        }
        IconButton(
            onClick = { onQtyChange(quantity + stepLot) },
            modifier = Modifier.size(48.dp).border(1.dp, BorderMuted, RoundedCornerShape(10.dp)),
            colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceDark, contentColor = TextPrimary)
        ) { Icon(Icons.Filled.Add, contentDescription = "増やす") }
    }
}

@Composable
private fun OrderRatioRow(action: OrderAction, selectedRatio: Double?, onRatioClick: (Double) -> Unit) {
    val isSell = action == OrderAction.SELL_HOLDING
    val ratios = listOf(
        GameViewModel.RATIO_25 to "25%",
        GameViewModel.RATIO_50 to "50%",
        GameViewModel.RATIO_75 to "75%",
        GameViewModel.RATIO_100 to if (isSell) "全量" else "MAX"
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ratios.forEach { (frac, lbl) ->
            val isSel = selectedRatio != null && abs(selectedRatio - frac) < OrderSheetConst.RATIO_TOLERANCE
            SelectablePillButton(
                text = lbl,
                selected = isSel,
                onClick = { onRatioClick(frac) },
                modifier = Modifier.weight(1f),
                selectedBg = TealBg,
                selectedFg = EmeraldUp,
                selectedBorder = EmeraldUp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderLeverageCard(draft: OrderSheetDraft, maxLev: Double, onLeverageChange: (Double) -> Unit) {
    val levFmt = String.format(Locale.US, "%.1f", draft.leverage)
    val maxLevTxt = if (maxLev == maxLev.toLong().toDouble()) {
        "${maxLev.toInt()}x"
    } else {
        "${String.format(Locale.US, "%.1f", maxLev)}x"
    }
    val maintTxt = draft.estimate.maintenanceMarginPct?.let { "・維持${it.toInt()}%" }.orEmpty()
    val oneXLabel = if (draft.action == OrderAction.BUY && draft.spec.assetClass != AssetClass.FX) {
        "1x現物"
    } else {
        "1x等倍"
    }
    LeverageSurfaceCard {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "証拠金倍率 (最大 $maxLevTxt)",
                    color = VioletSoft,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                GamePillBadge("実効${levFmt}x$maintTxt", GoldBg, GoldSoft, AmberGold, Icons.Filled.Bolt)
            }
            Slider(
                value = draft.leverage.toFloat(),
                onValueChange = { raw ->
                    val snapped = if (maxLev >= OrderSheetConst.HIGH_LEVERAGE_THRESHOLD) {
                        raw.roundToInt().toDouble()
                    } else {
                        (
                            (raw * OrderSheetConst.TENTHS_MULTIPLIER).roundToInt() /
                                OrderSheetConst.TENTHS_MULTIPLIER.toDouble()
                            )
                            .coerceIn(1.0, maxLev)
                    }
                    onLeverageChange(snapped)
                },
                valueRange = 1f..maxLev.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = AmberGold,
                    activeTrackColor = AmberGold,
                    inactiveTrackColor = VioletBorderDim
                )
            )
            LeveragePresetChipsRow(draft, maxLev, oneXLabel, onLeverageChange)
            leverageSafetyHint(draft)?.let { Text(it, color = TextSecondary, fontSize = 12.sp) }
        }
    }
}

@Composable
private fun LeveragePresetChipsRow(
    draft: OrderSheetDraft,
    maxLev: Double,
    oneXLabel: String,
    onLeverageChange: (Double) -> Unit
) {
    val presetLevs = if (maxLev >= OrderSheetConst.HIGH_LEVERAGE_THRESHOLD) {
        listOf(1.0, OrderSheetConst.FX_PRESET_LOW, OrderSheetConst.FX_PRESET_MID, OrderSheetConst.FX_PRESET_MAX)
    } else {
        listOf(1.0, OrderSheetConst.ETF_PRESET_MID, OrderSheetConst.ETF_PRESET_MAX)
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        presetLevs.forEach { lv ->
            val lbl = when {
                lv == 1.0 -> oneXLabel
                lv == lv.toLong().toDouble() -> "${lv.toInt()}x"
                else -> "${String.format(Locale.US, "%.1f", lv)}x"
            }
            SelectablePillButton(
                text = lbl,
                selected = abs(draft.leverage - lv) < OrderSheetConst.LEV_MATCH_TOLERANCE,
                onClick = { onLeverageChange(lv) },
                modifier = Modifier.weight(1f),
                selectedBg = AmberGold,
                selectedFg = OnGoldDark
            )
        }
    }
}

@Composable
private fun OrderEstimateCard(draft: OrderSheetDraft, shortage: Boolean) {
    val grossLabel = if (draft.action == OrderAction.DOTEN_REVERSE) "概算約定(反対決済+新規)" else "概算約定代金"
    val netCost = if (draft.action == OrderAction.SELL_HOLDING) {
        draft.estimate.estimatedFeeJpy
    } else {
        draft.estimate.netCashDeltaRequiredJpy
    }
    val preCash = draft.postOrderRemainingCashJpy + netCost
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .border(1.dp, BorderMuted, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        EstimateRow(grossLabel, formatJpy(draft.estimate.grossJpy), TextPrimary)
        if (draft.action == OrderAction.DOTEN_REVERSE) {
            EstimateRow("旧建玉 決済精算(税・手数料後)", formatJpy(draft.estimate.closeProceedsJpy, true), CyanAccent)
        }
        EstimateRow("新規 必要資金/証拠金", formatJpy(draft.estimate.marginRequiredJpy), GoldSoft)
        EstimateRow("スプレッド・取引手数料", "-${formatJpy(draft.estimate.estimatedFeeJpy)}", RoseDown)
        EstimateRow(
            "注文前 ${formatJpy(preCash)} → 残余力",
            formatJpy(draft.postOrderRemainingCashJpy),
            if (shortage) RoseDown else EmeraldUp
        )
    }
}

@Composable
private fun EstimateRow(label: String, value: String, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextMuted, fontSize = 12.sp)
        Text(value, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = MonoFontFamily)
    }
}

private fun leverageSafetyHint(draft: OrderSheetDraft): String? = buildList {
    draft.estimate.liquidationPriceNative?.let { liq ->
        val fmt = if (draft.spec.assetClass == AssetClass.FX && liq < OrderSheetConst.FX_JPY_PAIR_CUTOFF) {
            "%.4f"
        } else {
            "%.2f"
        }
        val tag = if (draft.spec.assetClass == AssetClass.FX) " (対4%維持100%)" else " (対20%維持100%)"
        add("ロスカット目安 ${String.format(Locale.US, fmt, liq)}$tag")
    }
    if (draft.spec.assetClass == AssetClass.FX) {
        add("スワップ ${formatJpy(draft.estimate.estimatedDailySwapJpy, true)}/日")
    }
}.joinToString(" ｜ ").ifEmpty { null }

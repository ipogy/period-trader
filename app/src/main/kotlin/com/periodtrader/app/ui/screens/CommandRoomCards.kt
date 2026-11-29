package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.domain.model.OrderAction
import com.periodtrader.app.domain.model.QueuedOrder
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.ui.components.ConfirmDialog
import com.periodtrader.app.ui.components.GamePillBadge
import com.periodtrader.app.ui.components.LeverageSurfaceCard
import com.periodtrader.app.ui.components.MiniSparkline
import com.periodtrader.app.ui.state.BattlefieldTileModel
import com.periodtrader.app.ui.state.formatJpy
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderBright
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.CyanBg
import com.periodtrader.app.ui.theme.GoldBg
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.LocalMarketColors
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.RoseBg
import com.periodtrader.app.ui.theme.RoseDown
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun CommandHudActionButtons(
    isNarrow: Boolean,
    isCompact: Boolean,
    onOpenStats: () -> Unit,
    onOpenPause: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onOpenStats,
            modifier = Modifier.height(48.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 6.dp),
            border = BorderStroke(1.2.dp, AmberGold),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceDark, contentColor = GoldSoft)
        ) {
            Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("戦績・保有", fontSize = if (isNarrow) 12.sp else 13.sp, fontWeight = FontWeight.Bold, softWrap = false)
        }
        IconButton(
            onClick = onOpenPause,
            modifier = Modifier.size(48.dp).border(1.dp, BorderBright, RoundedCornerShape(12.dp)),
            colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceDark, contentColor = GoldSoft)
        ) { Icon(Icons.Filled.Pause, contentDescription = "ポーズ") }
    }
}

@Composable
internal fun TelemetryMetricCell(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    valueSize: TextUnit,
    alignment: Alignment.Horizontal,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(label, color = labelColor, fontSize = 11.sp, maxLines = 1)
        Text(
            value,
            color = valueColor,
            fontSize = valueSize,
            fontWeight = FontWeight.Bold,
            fontFamily = MonoFontFamily,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
internal fun BattlefieldTileCard(tile: BattlefieldTileModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalMarketColors.current
    val sparkColor = if (tile.isPositive) palette.upColor else palette.downColor
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(1.2.dp, BorderBright),
        modifier = modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tile.assetClass.displayNameJa, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.Filled.ChevronRight, null, tint = CyanAccent, modifier = Modifier.size(16.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("保有 ${tile.heldCount}", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    if (tile.queuedCount > 0) GamePillBadge("予約${tile.queuedCount}", GoldBg, GoldSoft, AmberGold)
                }
                MiniSparkline(tile.sparkBars, sparkColor, Modifier.width(38.dp).height(18.dp))
            }
            Text(
                text = tile.headlineText,
                color = sparkColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MonoFontFamily,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun QueueSectionList(
    queuedOrders: List<QueuedOrder>,
    reservedTotal: Double,
    onEditQueuedOrder: (String) -> Unit,
    onRemoveQueuedOrder: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "今ターンの同時発注キュー (${queuedOrders.size}件)",
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            "拘束計 ${formatJpy(reservedTotal)}",
            color = GoldSoft,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = MonoFontFamily
        )
    }
    if (queuedOrders.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceDeep,
            border = BorderStroke(1.dp, BorderMuted),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "注文キューは空です。上の4戦場タイルから銘柄を選んで同時発注できます。",
                color = TextMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(14.dp)
            )
        }
    } else {
        queuedOrders.forEach { order ->
            QueuedOrderRowCard(order, onEdit = {
                onEditQueuedOrder(order.id)
            }, onDelete = { onRemoveQueuedOrder(order.id) })
        }
    }
}

@Composable
internal fun CommitTurnConfirmHost(
    slot: SaveSlotState,
    reservedTotal: Double,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isInitialRealtime =
        slot.config.timeMode == TimeProgressionMode.REALTIME_SYNC && slot.nextRealUnlockEpochMs == null
    val titleTxt = if (isInitialRealtime) {
        "リアルタイム実戦（TURN 1）を開始しますか？"
    } else {
        "ターン ${slot.currentTurn} を確定しますか？"
    }
    val summaryMsg = when {
        isInitialRealtime && slot.queuedOrders.isEmpty() ->
            "注文なしで、次回解禁（${slot.nextTurnDateIso}頃）まで実時間待機を開始します。" +
                "この時点でターン進行や増額入金は発生しません。"
        isInitialRealtime ->
            "${slot.queuedOrders.size}件の注文（計 ${formatJpy(reservedTotal)}）を現在価格（${slot.currentDateIso}）で" +
                "即約定し、次回解禁（${slot.nextTurnDateIso}頃）まで待機します。この時点でターン進行や増額入金は発生しません。"
        slot.queuedOrders.isEmpty() ->
            "売買は行わず、${slot.nextTurnDateIso}（または直前営業日）まで時間を進めます。確定するとこのターンには戻れません。"
        else ->
            "${slot.queuedOrders.size}件の注文（計 ${formatJpy(reservedTotal)}）を同時執行し、" +
                "${slot.nextTurnDateIso} へ進みます。確定後は取り消せません。"
    }
    ConfirmDialog(
        title = titleTxt,
        message = summaryMsg,
        confirmText = if (isInitialRealtime) "約定して待機開始" else "確定して時間を進める",
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}

@Composable
private fun QueuedOrderRowCard(order: QueuedOrder, onEdit: () -> Unit, onDelete: () -> Unit) {
    val rowContent = @Composable { QueuedOrderRowInner(order, onEdit, onDelete) }
    if (order.entersLeverageTerritory) {
        LeverageSurfaceCard { rowContent() }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceDark,
            border = BorderStroke(1.2.dp, BorderMuted),
            modifier = Modifier.fillMaxWidth()
        ) { rowContent() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QueuedOrderRowInner(order: QueuedOrder, onEdit: () -> Unit, onDelete: () -> Unit) {
    val palette = LocalMarketColors.current
    val totalRow = order.estimatedMarginRequiredJpy + order.estimatedFeeJpy
    val qtyFormatted = NumberFormat.getNumberInstance(Locale.JAPAN).format(order.quantity.toLong())
    val amtTxt = when {
        totalRow < 0.0 -> "余力回復 +${formatJpy(-totalRow)}"
        order.entersLeverageTerritory -> "証拠金+手数料 ${formatJpy(totalRow)}"
        else -> "${formatJpy(totalRow)} (手数料込)"
    }
    val actionColors = when (order.action) {
        OrderAction.SELL_HOLDING -> GoldBg to GoldSoft
        OrderAction.SHORT_SELL, OrderAction.DOTEN_REVERSE -> RoseBg to RoseDown
        else -> CyanBg to CyanAccent
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                order.instrumentNameJa,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GamePillBadge(
                    text = "${order.action.labelJa} $qtyFormatted${order.unitLabel}",
                    bgColor = actionColors.first,
                    fgColor = actionColors.second,
                    borderColor = actionColors.second
                )
                if (order.entersLeverageTerritory) {
                    GamePillBadge(
                        "${String.format(Locale.US, "%.1f", order.leverage)}x",
                        GoldBg,
                        GoldSoft,
                        AmberGold,
                        Icons.Filled.Bolt
                    )
                }
            }
            Text(
                amtTxt,
                color = if (order.entersLeverageTerritory) GoldSoft else palette.upColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MonoFontFamily,
                maxLines = 1
            )
        }
        QueuedOrderRowActions(onEdit, onDelete)
    }
}

@Composable
private fun QueuedOrderRowActions(onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(
            onClick = onEdit,
            modifier = Modifier.size(48.dp).border(1.dp, BorderMuted, RoundedCornerShape(10.dp)),
            colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceDeep, contentColor = CyanAccent)
        ) { Icon(Icons.Filled.Edit, contentDescription = "注文編集") }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(48.dp).border(1.dp, BorderMuted, RoundedCornerShape(10.dp)),
            colors = IconButtonDefaults.iconButtonColors(containerColor = SurfaceDeep, contentColor = RoseDown)
        ) { Icon(Icons.Filled.Delete, contentDescription = "注文削除") }
    }
}

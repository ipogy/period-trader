package com.periodtrader.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.domain.model.SurplusPlanStep
import com.periodtrader.app.domain.model.TradeInterval
import com.periodtrader.app.ui.components.SelectablePillButton
import com.periodtrader.app.ui.state.newStepId
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.OnGoldDark
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import java.util.Locale

private object CapitalConst {
    const val MIN_STEP_AMOUNT_JPY = 1_000.0
    const val DEFAULT_STEP_AMOUNT_JPY = 10_000.0
}

@Composable
internal fun CapitalEditDialog(initialYen: Double, onConfirm: (Double) -> Unit, onDismiss: () -> Unit) {
    var input by remember { mutableStateOf(initialYen.toLong().toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = TextPrimary,
        title = { Text("初期軍資金を入力 (円)", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.filter { ch -> ch.isDigit() } },
                label = { Text("100,000 〜 100,000,000 円") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = GoldSoft,
                    unfocusedTextColor = TextPrimary,
                    focusedBorderColor = AmberGold,
                    unfocusedBorderColor = BorderMuted
                )
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(input.toDoubleOrNull() ?: initialYen) },
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = OnGoldDark)
            ) { Text("確定", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル", color = CyanAccent) } }
    )
}

@Composable
internal fun SurplusStepDialog(
    initial: SurplusPlanStep?,
    interval: TradeInterval,
    onSave: (SurplusPlanStep) -> Unit,
    onDismiss: () -> Unit
) {
    var isBonus by remember { mutableStateOf(initial?.isOneTimeBonus ?: false) }
    var fromTurnStr by remember { mutableStateOf((initial?.targetTurn ?: initial?.fromTurn ?: 1).toString()) }
    var toTurnStr by remember { mutableStateOf(initial?.toTurn?.toString().orEmpty()) }
    var amountStr by remember { mutableStateOf((initial?.monthlyAmountJpy?.toLong() ?: 50_000L).toString()) }
    var labelStr by remember { mutableStateOf(initial?.labelJa ?: "追加積立ステップ") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = TextPrimary,
        title = { Text("増額・臨時投入の設定", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            SurplusStepDialogFields(
                isBonus = isBonus,
                interval = interval,
                labelStr = labelStr,
                fromTurnStr = fromTurnStr,
                toTurnStr = toTurnStr,
                amountStr = amountStr,
                onBonusChange = { isBonus = it },
                onLabelChange = { labelStr = it },
                onTurnChange = { fromTurnStr = it },
                onToTurnChange = { toTurnStr = it },
                onAmountChange = { amountStr = it }
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(buildSurplusStep(initial, isBonus, fromTurnStr, toTurnStr, amountStr, labelStr)) },
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = OnGoldDark)
            ) { Text("保存", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル", color = CyanAccent) } }
    )
}

@Composable
private fun SurplusStepDialogFields(
    isBonus: Boolean,
    interval: TradeInterval,
    labelStr: String,
    fromTurnStr: String,
    toTurnStr: String,
    amountStr: String,
    onBonusChange: (Boolean) -> Unit,
    onLabelChange: (String) -> Unit,
    onTurnChange: (String) -> Unit,
    onToTurnChange: (String) -> Unit,
    onAmountChange: (String) -> Unit
) {
    val tfColors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary)
    val tNum = fromTurnStr.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val approxMonth = String.format(Locale.US, "%.1f", tNum * interval.approxMonths).removeSuffix(".0")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectablePillButton("継続積立", !isBonus, { onBonusChange(false) }, Modifier.weight(1f))
            SelectablePillButton("単発ボーナス", isBonus, { onBonusChange(true) }, Modifier.weight(1f))
        }
        OutlinedTextField(value = labelStr, onValueChange = onLabelChange, label = {
            Text("ラベル名")
        }, singleLine = true, colors = tfColors)
        OutlinedTextField(
            value = fromTurnStr,
            onValueChange = { onTurnChange(it.filter { c -> c.isDigit() }) },
            label = { Text(if (isBonus) "投入ターン番号" else "開始ターン番号") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = tfColors
        )
        if (!isBonus) {
            OutlinedTextField(
                value = toTurnStr,
                onValueChange = { onToTurnChange(it.filter { c -> c.isDigit() }) },
                label = { Text("終了ターン番号 (空欄=最後まで)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = tfColors
            )
        }
        Text("${interval.labelJa}周期換算：第${tNum}ターン ≒ 約${approxMonth}カ月目", color = TextSecondary, fontSize = 12.sp)
        OutlinedTextField(
            value = amountStr,
            onValueChange = { onAmountChange(it.filter { c -> c.isDigit() }) },
            label = { Text(if (isBonus) "臨時投入額 (円)" else "月額換算 (円/月)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = tfColors
        )
        if (isBonus) Text("同月の定期ステップ積立と自動合算して投入されます", color = CyanAccent, fontSize = 12.sp)
    }
}

private fun buildSurplusStep(
    initial: SurplusPlanStep?,
    isBonus: Boolean,
    fromTurnStr: String,
    toTurnStr: String,
    amountStr: String,
    labelStr: String
): SurplusPlanStep {
    val t = fromTurnStr.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val toT = toTurnStr.toIntOrNull()?.coerceAtLeast(t)
    val amt = amountStr.toDoubleOrNull()?.coerceAtLeast(CapitalConst.MIN_STEP_AMOUNT_JPY)
        ?: CapitalConst.DEFAULT_STEP_AMOUNT_JPY
    return SurplusPlanStep(
        id = initial?.id ?: newStepId(),
        fromTurn = t,
        toTurn = if (isBonus) t else toT,
        monthlyAmountJpy = amt,
        isOneTimeBonus = isBonus,
        targetTurn = if (isBonus) t else null,
        labelJa = labelStr.ifBlank { "増額設定" }
    )
}

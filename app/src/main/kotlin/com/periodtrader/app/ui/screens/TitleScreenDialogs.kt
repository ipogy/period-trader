package com.periodtrader.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.ui.components.ConfirmDialog
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary

@Composable
internal fun DeleteSlotConfirmHost(
    slot: SaveSlotState?,
    slotIndex: Int,
    onDeleteSlot: () -> Unit,
    onDismiss: () -> Unit
) {
    val slotName = slot?.title ?: "スロット${slotIndex + 1}"
    ConfirmDialog(
        title = "セーブデータを削除しますか？",
        message = "「$slotName」を削除すると復元できません。本当によろしいですか？",
        confirmText = "削除する",
        isDestructive = true,
        onConfirm = onDeleteSlot,
        onDismiss = onDismiss
    )
}

@Composable
internal fun SlotOverwritePickerDialog(
    slots: List<SaveSlotState?>,
    onSelectSlot: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("上書きするスロットを選択", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("3つのセーブ枠がすべて使用中です。新しく上書きするスロットを選んでください。", fontSize = 13.sp)
                slots.forEachIndexed { idx, s ->
                    val statusTag = when {
                        s == null -> "空き枠"
                        s.retiredEarly -> "リタイア"
                        s.isCompleted -> "完走済"
                        else -> "進行中"
                    }
                    Button(
                        onClick = { onSelectSlot(idx) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceDeep, contentColor = TextPrimary),
                        border = BorderStroke(1.dp, BorderMuted)
                    ) {
                        Text(
                            text = "枠${idx + 1}: ${s?.title ?: "空き"} ($statusTag・TURN ${s?.currentTurn ?: 0})",
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル", color = CyanAccent) } }
    )
}

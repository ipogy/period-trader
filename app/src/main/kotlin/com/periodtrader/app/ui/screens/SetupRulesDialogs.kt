package com.periodtrader.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodtrader.app.ui.components.SelectablePillButton
import com.periodtrader.app.ui.theme.AmberGold
import com.periodtrader.app.ui.theme.BorderMuted
import com.periodtrader.app.ui.theme.CyanAccent
import com.periodtrader.app.ui.theme.GoldSoft
import com.periodtrader.app.ui.theme.MonoFontFamily
import com.periodtrader.app.ui.theme.OnGoldDark
import com.periodtrader.app.ui.theme.SurfaceDark
import com.periodtrader.app.ui.theme.SurfaceDeep
import com.periodtrader.app.ui.theme.TextMuted
import com.periodtrader.app.ui.theme.TextPrimary
import com.periodtrader.app.ui.theme.TextSecondary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private object SetupRulesConst {
    const val EARLIEST_START_YEAR = 2007
    const val EARLIEST_START_MONTH = 1
    const val EARLIEST_START_DAY = 3
    const val LATEST_END_YEAR = 2026
    const val LATEST_END_MONTH = 11
    const val LATEST_END_DAY = 25
    const val DISABLED_ALPHA = 0.35f
    val DISPLAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy年 M月 d日 (E)", Locale.JAPAN)
}

private enum class DatePickerTarget { START, END }

private object HistoricalSelectableDates : SelectableDates {
    val earliestDate: LocalDate = LocalDate.of(
        SetupRulesConst.EARLIEST_START_YEAR,
        SetupRulesConst.EARLIEST_START_MONTH,
        SetupRulesConst.EARLIEST_START_DAY
    )
    val latestDate: LocalDate = LocalDate.of(
        SetupRulesConst.LATEST_END_YEAR,
        SetupRulesConst.LATEST_END_MONTH,
        SetupRulesConst.LATEST_END_DAY
    )
    private val minEpochMs = earliestDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    private val maxEpochMs = latestDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis in minEpochMs..maxEpochMs

    override fun isSelectableYear(year: Int): Boolean =
        year in SetupRulesConst.EARLIEST_START_YEAR..SetupRulesConst.LATEST_END_YEAR
}

@Composable
internal fun CustomDateRangeDialog(
    initialStart: String,
    initialEnd: String,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val earliest = HistoricalSelectableDates.earliestDate
    val latest = HistoricalSelectableDates.latestDate
    var startDate by remember { mutableStateOf(runCatching { LocalDate.parse(initialStart) }.getOrElse { earliest }) }
    var endDate by remember { mutableStateOf(runCatching { LocalDate.parse(initialEnd) }.getOrElse { latest }) }
    var activePicker by remember { mutableStateOf<DatePickerTarget?>(null) }
    var errMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("カレンダーで期間を指定", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PresetRangeChipsRow(startDate) { s, e ->
                    startDate = s
                    endDate = e
                    errMsg = null
                }
                CalendarDateButtonCard("開始日", startDate) { activePicker = DatePickerTarget.START }
                CalendarDateButtonCard("終了日", endDate) { activePicker = DatePickerTarget.END }
                errMsg?.let { Text(it, color = GoldSoft, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = validateRangeDates(startDate, endDate, earliest, latest)
                    if (err == null) onConfirm(startDate.toString(), endDate.toString()) else errMsg = err
                },
                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = OnGoldDark)
            ) { Text("決定", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル", color = CyanAccent) } }
    )

    activePicker?.let { target ->
        CalendarPickerModal(
            title = if (target == DatePickerTarget.START) "開始日を選択" else "終了日を選択",
            initialDate = if (target == DatePickerTarget.START) startDate else endDate,
            onPicked = { picked ->
                if (target == DatePickerTarget.START) startDate = picked else endDate = picked
                errMsg = null
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )
    }
}

@Composable
private fun PresetRangeChipsRow(startDate: LocalDate, onPreset: (LocalDate, LocalDate) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SelectablePillButton(
            text = "2012アベノミクス",
            selected = startDate.year == 2012,
            onClick = { onPreset(LocalDate.of(2012, 11, 1), LocalDate.of(2020, 12, 30)) },
            modifier = Modifier.weight(1f)
        )
        SelectablePillButton(
            text = "2022インフレ急落",
            selected = startDate.year == 2022,
            onClick = { onPreset(LocalDate.of(2022, 1, 4), LocalDate.of(2026, 11, 20)) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CalendarDateButtonCard(label: String, date: LocalDate, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDeep)
            .border(1.2.dp, BorderMuted, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(
                date.format(SetupRulesConst.DISPLAY_FMT),
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MonoFontFamily
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                Icons.Filled.CalendarMonth,
                contentDescription = null,
                tint = CyanAccent,
                modifier = Modifier.size(18.dp)
            )
            Text("変更", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarPickerModal(
    title: String,
    initialDate: LocalDate,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initMs = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initMs,
        initialDisplayedMonthMillis = initMs,
        yearRange = SetupRulesConst.EARLIEST_START_YEAR..SetupRulesConst.LATEST_END_YEAR,
        selectableDates = HistoricalSelectableDates
    )
    val pickerColors = DatePickerDefaults.colors(
        containerColor = SurfaceDark,
        titleContentColor = GoldSoft,
        headlineContentColor = TextPrimary,
        weekdayContentColor = CyanAccent,
        subheadContentColor = TextSecondary,
        navigationContentColor = TextPrimary,
        yearContentColor = TextSecondary,
        currentYearContentColor = CyanAccent,
        selectedYearContentColor = OnGoldDark,
        selectedYearContainerColor = AmberGold,
        dayContentColor = TextPrimary,
        disabledDayContentColor = TextMuted.copy(alpha = SetupRulesConst.DISABLED_ALPHA),
        selectedDayContentColor = OnGoldDark,
        selectedDayContainerColor = AmberGold,
        todayContentColor = CyanAccent,
        todayDateBorderColor = CyanAccent
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = pickerColors,
        confirmButton = {
            TextButton(
                onClick = {
                    val ms = state.selectedDateMillis ?: initMs
                    onPicked(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                }
            ) { Text("OK", color = GoldSoft, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル", color = CyanAccent) } }
    ) {
        DatePicker(
            state = state,
            colors = pickerColors,
            title = { Text(title, modifier = Modifier.padding(start = 24.dp, top = 16.dp), color = GoldSoft) }
        )
    }
}

private fun validateRangeDates(s: LocalDate, e: LocalDate, earliest: LocalDate, latest: LocalDate): String? = when {
    s.isBefore(earliest) -> "開始日は 2007-01-03 以降にしてください"
    !s.isBefore(latest) -> "開始日は 2026-11-24 以前を指定してください"
    e.isAfter(latest) -> "終了日は収録上限 (2026-11-25) 以前を指定してください"
    !e.isAfter(s) -> "終了日は開始日より後にしてください"
    else -> null
}

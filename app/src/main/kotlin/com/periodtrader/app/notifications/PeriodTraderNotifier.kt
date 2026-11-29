package com.periodtrader.app.notifications

import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.pdf.PdfExportResult

/** Decoupled notification hook allowing pure JVM/Robolectric tests without Android system side effects. */
interface PeriodTraderNotifier {
    fun onPdfSaved(result: PdfExportResult)

    fun onRealtimeWaitStarted(slot: SaveSlotState, totalEquityJpy: Double)

    fun onSlotsUpdated(slots: List<SaveSlotState?>, dailyReminderEnabled: Boolean)
}

/** Default no-op notifier used by unit tests when an Android application instance is not wired. */
object NoOpPeriodTraderNotifier : PeriodTraderNotifier {
    override fun onPdfSaved(result: PdfExportResult) = Unit

    override fun onRealtimeWaitStarted(slot: SaveSlotState, totalEquityJpy: Double) = Unit

    override fun onSlotsUpdated(slots: List<SaveSlotState?>, dailyReminderEnabled: Boolean) = Unit
}

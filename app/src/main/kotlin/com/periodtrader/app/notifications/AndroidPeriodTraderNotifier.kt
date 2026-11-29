package com.periodtrader.app.notifications

import android.content.Context
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.pdf.PdfExportResult

/** Production Android implementation coordinating notifications and scheduled alarms. */
class AndroidPeriodTraderNotifier(private val appContext: Context) : PeriodTraderNotifier {
    override fun onPdfSaved(result: PdfExportResult) {
        PeriodTraderNotificationHelper.postPdfSavedNotification(appContext, result)
    }

    override fun onRealtimeWaitStarted(slot: SaveSlotState, totalEquityJpy: Double) {
        PeriodTraderNotificationHelper.postRealtimeWaitStartedNotification(appContext, slot, totalEquityJpy)
    }

    override fun onSlotsUpdated(slots: List<SaveSlotState?>, dailyReminderEnabled: Boolean) {
        RealtimeUnlockScheduler.syncNotifications(appContext, slots, dailyReminderEnabled)
    }
}

package com.periodtrader.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.periodtrader.app.data.IronmanSaveRepository
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TimeProgressionMode
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Handles scheduled Realtime Sync unlock alerts and daily active-portfolio reminder notifications. */
class RealtimeUnlockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = IronmanSaveRepository(File(context.filesDir, "ironman_saves"))
                repo.loadAll()
                val now = System.currentTimeMillis()
                if (intent.action == RealtimeUnlockScheduler.ACTION_DAILY_REMINDER) {
                    handleDailyReminder(context, repo, now)
                } else {
                    val slotIdx = intent.getIntExtra(RealtimeUnlockScheduler.EXTRA_SLOT_INDEX, -1)
                    handleRealtimeUnlock(context, repo.slots.value.getOrNull(slotIdx), slotIdx, now)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleRealtimeUnlock(context: Context, slot: SaveSlotState?, slotIdx: Int, now: Long) {
        val unlockMs = slot?.nextRealUnlockEpochMs ?: return
        val stillValid = !slot.isCompleted &&
            slot.config.timeMode == TimeProgressionMode.REALTIME_SYNC &&
            now >= unlockMs
        if (stillValid) {
            PeriodTraderNotificationHelper.postRealtimeUnlockNotification(
                context = context,
                slotIndex = slotIdx,
                turn = slot.currentTurn,
                stageTitle = slot.config.scenarioTitle
            )
        }
    }

    private fun handleDailyReminder(context: Context, repo: IronmanSaveRepository, now: Long) {
        val prefs = repo.preferences.value
        val slots = repo.slots.value
        if (prefs.dailyReminderEnabled) {
            val active = slots.filterNotNull().filter { !it.isCompleted }
            val unlockedRt = active.firstOrNull { isUnlockedRealtime(it, now) }
            val target = unlockedRt ?: active.maxByOrNull { it.updatedAtEpochMs }
            if (target != null) {
                PeriodTraderNotificationHelper.postDailyReminderNotification(
                    context = context,
                    slot = target,
                    isRealtimeUnlocked = isUnlockedRealtime(target, now)
                )
            }
        }
        RealtimeUnlockScheduler.syncNotifications(context, slots, prefs.dailyReminderEnabled, now)
    }

    private fun isUnlockedRealtime(slot: SaveSlotState, now: Long): Boolean {
        val unlockMs = slot.nextRealUnlockEpochMs
        return slot.config.timeMode == TimeProgressionMode.REALTIME_SYNC && unlockMs != null && now >= unlockMs
    }
}

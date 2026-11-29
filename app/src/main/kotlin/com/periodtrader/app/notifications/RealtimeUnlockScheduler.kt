package com.periodtrader.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.periodtrader.app.data.IronmanSaveRepository
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TimeProgressionMode
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Synchronizes inexact AlarmManager reminders for Realtime unlock events and daily portfolio check-ins. */
object RealtimeUnlockScheduler {
    const val ACTION_REALTIME_UNLOCK = "com.periodtrader.app.ACTION_REALTIME_UNLOCK"
    const val ACTION_DAILY_REMINDER = "com.periodtrader.app.ACTION_DAILY_REMINDER"
    const val EXTRA_SLOT_INDEX = "extra_slot_index"
    private const val REQUEST_CODE_BASE = 4100
    private const val REQUEST_CODE_DAILY = 4200
    private const val REMINDER_HOUR = 20

    fun syncNotifications(
        context: Context,
        slots: List<SaveSlotState?>,
        dailyReminderEnabled: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        syncRealtimeUnlockAlarms(context, alarmManager, slots, nowMillis)
        syncDailyReminderAlarm(context, alarmManager, slots, dailyReminderEnabled, nowMillis)
    }

    fun computeNextDailyTriggerMs(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val nowZoned = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zone)
        val todayTarget = nowZoned.toLocalDate().atTime(LocalTime.of(REMINDER_HOUR, 0)).atZone(zone)
        val next = if (todayTarget.toInstant().toEpochMilli() > nowMillis) todayTarget else todayTarget.plusDays(1)
        return next.toInstant().toEpochMilli()
    }

    private fun syncRealtimeUnlockAlarms(
        context: Context,
        alarmManager: AlarmManager,
        slots: List<SaveSlotState?>,
        nowMillis: Long
    ) {
        for (slotIdx in 0 until IronmanSaveRepository.MAX_SLOTS) {
            val triggerMs = pendingUnlockEpochMs(slots.getOrNull(slotIdx), nowMillis)
            if (triggerMs != null) {
                val pi = buildUnlockIntent(context, slotIdx, PendingIntent.FLAG_UPDATE_CURRENT)
                if (pi != null) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
                }
            } else {
                cancelPendingIntent(alarmManager, buildUnlockIntent(context, slotIdx, PendingIntent.FLAG_NO_CREATE))
            }
        }
    }

    private fun syncDailyReminderAlarm(
        context: Context,
        alarmManager: AlarmManager,
        slots: List<SaveSlotState?>,
        dailyReminderEnabled: Boolean,
        nowMillis: Long
    ) {
        val hasActive = slots.any { it != null && !it.isCompleted }
        if (dailyReminderEnabled && hasActive) {
            val triggerMs = computeNextDailyTriggerMs(nowMillis)
            val pi = buildDailyIntent(context, PendingIntent.FLAG_UPDATE_CURRENT)
            if (pi != null) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
            }
        } else {
            cancelPendingIntent(alarmManager, buildDailyIntent(context, PendingIntent.FLAG_NO_CREATE))
        }
    }

    private fun pendingUnlockEpochMs(slot: SaveSlotState?, nowMillis: Long): Long? {
        val unlockMs = slot?.nextRealUnlockEpochMs ?: return null
        val isActiveRealtime = !slot.isCompleted && slot.config.timeMode == TimeProgressionMode.REALTIME_SYNC
        return unlockMs.takeIf { isActiveRealtime && it > nowMillis }
    }

    private fun cancelPendingIntent(alarmManager: AlarmManager, pi: PendingIntent?) {
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun buildUnlockIntent(context: Context, slotIndex: Int, flags: Int): PendingIntent? {
        val intent = Intent(context, RealtimeUnlockReceiver::class.java).apply {
            action = ACTION_REALTIME_UNLOCK
            putExtra(EXTRA_SLOT_INDEX, slotIndex)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_BASE + slotIndex,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildDailyIntent(context: Context, flags: Int): PendingIntent? {
        val intent = Intent(context, RealtimeUnlockReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_DAILY,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

package com.periodtrader.app.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import androidx.core.content.ContextCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.periodtrader.app.R
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.domain.model.TimeProgressionMode
import com.periodtrader.app.pdf.PdfExportResult
import com.periodtrader.app.ui.state.defaultSetupConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class PeriodTraderNotificationTest {
    @Test
    fun launcherAndNotificationDrawables_resolveAllVariants() {
        val ctx = RuntimeEnvironment.getApplication()
        assertNotNull(ContextCompat.getDrawable(ctx, R.drawable.ic_notification))
        assertNotNull(ContextCompat.getDrawable(ctx, R.drawable.ic_launcher_background))
        assertNotNull(ContextCompat.getDrawable(ctx, R.drawable.ic_launcher_foreground))
        assertNotNull(ContextCompat.getDrawable(ctx, R.drawable.ic_launcher_monochrome))
        assertNotNull(ContextCompat.getDrawable(ctx, R.mipmap.ic_launcher))
        assertNotNull(ContextCompat.getDrawable(ctx, R.mipmap.ic_launcher_round))
    }

    @Test
    fun notificationHelper_postsNotificationsWithBrandSmallAndLargeIcons() {
        val app: Application = RuntimeEnvironment.getApplication()
        assertFalse(PeriodTraderNotificationHelper.hasNotificationPermission(app))
        assertFalse(PeriodTraderNotificationHelper.postTestNotification(app))

        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        PeriodTraderNotificationHelper.ensureChannels(app)
        assertTrue(PeriodTraderNotificationHelper.hasNotificationPermission(app))

        val nm = app.getSystemService(NotificationManager::class.java)
        val shadowNm = Shadows.shadowOf(nm)
        assertNotNull(nm.getNotificationChannel(PeriodTraderNotificationHelper.CHANNEL_REALTIME_UNLOCK))
        assertNotNull(nm.getNotificationChannel(PeriodTraderNotificationHelper.CHANNEL_REPORT_EXPORT))

        assertTrue(PeriodTraderNotificationHelper.postTestNotification(app))
        assertTrue(
            PeriodTraderNotificationHelper.postPdfSavedNotification(
                app,
                PdfExportResult(
                    displayPath = "Downloads/PeriodTrader_Report_1.pdf",
                    fileName = "PeriodTrader_Report_1.pdf",
                    pageCount = 2,
                    contentUri = null
                )
            )
        )
        assertTrue(
            PeriodTraderNotificationHelper.postRealtimeWaitStartedNotification(
                app,
                createSampleRealtimeSlot(BASE_NOW_MS + ONE_DAY_MS),
                TEST_CAP_JPY
            )
        )

        val posted = shadowNm.allNotifications
        assertEquals(3, posted.size)
        posted.forEach { n ->
            assertEquals(R.drawable.ic_notification, n.smallIcon.resId)
            assertNotNull(n.getLargeIcon())
        }
    }

    @Test
    fun realtimeUnlockScheduler_syncsRealtimeUnlockAndDailyReminderAlarms() {
        val app: Application = RuntimeEnvironment.getApplication()
        val alarmManager = app.getSystemService(AlarmManager::class.java)
        val shadowAm = Shadows.shadowOf(alarmManager)

        val now = BASE_NOW_MS
        val futureUnlock = now + ONE_DAY_MS
        val activeSlot = createSampleRealtimeSlot(futureUnlock)

        RealtimeUnlockScheduler.syncNotifications(
            app,
            listOf(activeSlot, null, null),
            dailyReminderEnabled = true,
            nowMillis = now
        )
        assertEquals(2, shadowAm.scheduledAlarms.size)

        RealtimeUnlockScheduler.syncNotifications(
            app,
            listOf(activeSlot.copy(isCompleted = true), null, null),
            dailyReminderEnabled = false,
            nowMillis = now
        )
        assertNull(shadowAm.nextScheduledAlarm)
    }

    private fun createSampleRealtimeSlot(unlockMs: Long): SaveSlotState = SaveSlotState(
        slotIndex = 0,
        title = "テストリアルタイム",
        updatedAtEpochMs = BASE_NOW_MS,
        config = defaultSetupConfig().copy(
            scenarioTitle = "リアルタイム実戦",
            timeMode = TimeProgressionMode.REALTIME_SYNC
        ),
        currentTurn = 1,
        currentDateIso = "2026-11-25",
        nextTurnDateIso = "2026-12-25",
        cashJpy = TEST_CAP_JPY,
        cumulativePrincipalJpy = TEST_CAP_JPY,
        nextRealUnlockEpochMs = unlockMs
    )

    private companion object {
        const val BASE_NOW_MS = 1_795_750_000_000L
        const val ONE_DAY_MS = 86_400_000L
        const val TEST_CAP_JPY = 1_000_000.0
    }
}

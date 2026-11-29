package com.periodtrader.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.periodtrader.app.MainActivity
import com.periodtrader.app.R
import com.periodtrader.app.domain.model.SaveSlotState
import com.periodtrader.app.pdf.PdfExportResult
import com.periodtrader.app.ui.state.formatJpy

/** Manages notification channels and posts status-bar/drawer notifications using the brand small icon. */
object PeriodTraderNotificationHelper {
    const val CHANNEL_REALTIME_UNLOCK = "realtime_unlock"
    const val CHANNEL_REPORT_EXPORT = "report_export"
    const val EXTRA_OPEN_SLOT_INDEX = "extra_open_slot_index"
    private const val NOTIFICATION_ID_PDF = 2001
    private const val NOTIFICATION_ID_TEST = 2002
    private const val NOTIFICATION_ID_DAILY = 2003
    private const val NOTIFICATION_ID_UNLOCK_BASE = 2100
    private const val NOTIFICATION_ID_WAIT_BASE = 2200
    private const val LARGE_ICON_PX = 128
    private const val ADAPTIVE_CROP_INSET_PX = 32
    private const val LARGE_ICON_CORNER_RADIUS = 28f

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val unlockChannel = NotificationChannel(
            CHANNEL_REALTIME_UNLOCK,
            "取引解禁・リマインダー通知",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "リアルタイム待機開始・次回周期の解禁および毎日の相場振り返り通知を表示します"
        }
        val reportChannel = NotificationChannel(
            CHANNEL_REPORT_EXPORT,
            "戦績レポート・確認通知",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "戦績PDFレポートの保存完了やアイコン動作確認通知を表示します"
        }
        manager.createNotificationChannel(unlockChannel)
        manager.createNotificationChannel(reportChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!enabled) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun postPdfSavedNotification(context: Context, result: PdfExportResult): Boolean {
        if (result.pageCount <= 0) return false
        ensureChannels(context)
        return dispatchNotification(
            context = context,
            notificationId = NOTIFICATION_ID_PDF,
            channelId = CHANNEL_REPORT_EXPORT,
            title = "戦績レポートPDFを保存しました",
            body = "${result.fileName}（${result.pageCount}ページ・タップして表示）",
            contentIntent = createPdfViewIntent(context, result.contentUri)
        )
    }

    fun postRealtimeWaitStartedNotification(context: Context, slot: SaveSlotState, totalEquityJpy: Double): Boolean {
        ensureChannels(context)
        val slotNum = slot.slotIndex + 1
        val unlockDate = slot.nextTurnDateIso.replace('-', '/')
        val heldCount = slot.positions.size
        return dispatchNotification(
            context = context,
            notificationId = NOTIFICATION_ID_WAIT_BASE + slot.slotIndex,
            channelId = CHANNEL_REALTIME_UNLOCK,
            title = "待機開始（スロット$slotNum・解禁予定 $unlockDate）",
            body = "保有 ${heldCount}銘柄・総資産 ${formatJpy(totalEquityJpy)} ｜ タップしてポートフォリオ確認",
            contentIntent = createLaunchAppIntent(context, NOTIFICATION_ID_WAIT_BASE + slot.slotIndex, slot.slotIndex)
        )
    }

    fun postRealtimeUnlockNotification(context: Context, slotIndex: Int, turn: Int, stageTitle: String): Boolean {
        ensureChannels(context)
        val slotNum = slotIndex + 1
        val reqId = NOTIFICATION_ID_UNLOCK_BASE + slotIndex
        return dispatchNotification(
            context = context,
            notificationId = reqId,
            channelId = CHANNEL_REALTIME_UNLOCK,
            title = "【解禁】スロット$slotNum：TURN ${turn}の取引が可能になりました",
            body = "$stageTitle の待機期間が終了しました。最新の相場を確認して次の一手を打ちましょう。",
            contentIntent = createLaunchAppIntent(context, reqId, slotIndex)
        )
    }

    fun postDailyReminderNotification(context: Context, slot: SaveSlotState, isRealtimeUnlocked: Boolean): Boolean {
        ensureChannels(context)
        val slotNum = slot.slotIndex + 1
        val dateTxt = slot.currentDateIso.replace('-', '/')
        val title = if (isRealtimeUnlocked) {
            "【解禁済み】スロット$slotNum：次ターンの売買が可能です"
        } else {
            "時限トレード：中断中の相場を確認（TURN ${slot.currentTurn}）"
        }
        val body = "${slot.config.scenarioTitle}（$dateTxt）｜ タップして続きから再開できます。"
        return dispatchNotification(
            context = context,
            notificationId = NOTIFICATION_ID_DAILY,
            channelId = CHANNEL_REALTIME_UNLOCK,
            title = title,
            body = body,
            contentIntent = createLaunchAppIntent(context, NOTIFICATION_ID_DAILY, slot.slotIndex)
        )
    }

    fun postTestNotification(context: Context): Boolean {
        ensureChannels(context)
        return dispatchNotification(
            context = context,
            notificationId = NOTIFICATION_ID_TEST,
            channelId = CHANNEL_REPORT_EXPORT,
            title = "時限トレード：通知アイコン確認",
            body = "ステータスバーと通知欄にブランドアイコンが反映されています（PDF保存・解禁通知も同じアイコンで届きます）。",
            contentIntent = createLaunchAppIntent(context, NOTIFICATION_ID_TEST, -1)
        )
    }

    private fun dispatchNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
        contentIntent: PendingIntent
    ): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        val canNotify = NotificationManagerCompat.from(context).areNotificationsEnabled() && runtimeGranted
        if (!canNotify) return false

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.notification_accent))
            .setLargeIcon(renderLauncherIconBitmap(context))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        return true
    }

    private fun renderLauncherIconBitmap(context: Context): Bitmap? {
        val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher) ?: return null
        val bitmap = Bitmap.createBitmap(LARGE_ICON_PX, LARGE_ICON_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val clip = Path().apply {
            addRoundRect(
                RectF(0f, 0f, LARGE_ICON_PX.toFloat(), LARGE_ICON_PX.toFloat()),
                LARGE_ICON_CORNER_RADIUS,
                LARGE_ICON_CORNER_RADIUS,
                Path.Direction.CW
            )
        }
        canvas.clipPath(clip)
        drawable.setBounds(
            -ADAPTIVE_CROP_INSET_PX,
            -ADAPTIVE_CROP_INSET_PX,
            LARGE_ICON_PX + ADAPTIVE_CROP_INSET_PX,
            LARGE_ICON_PX + ADAPTIVE_CROP_INSET_PX
        )
        drawable.draw(canvas)
        return bitmap
    }

    private fun createLaunchAppIntent(context: Context, requestCode: Int, slotIndex: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (slotIndex >= 0) {
                putExtra(EXTRA_OPEN_SLOT_INDEX, slotIndex)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createPdfViewIntent(context: Context, contentUri: String?): PendingIntent {
        val uri = contentUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
        if (uri != null && uri.scheme == "content") {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            if (viewIntent.resolveActivity(context.packageManager) != null) {
                return PendingIntent.getActivity(
                    context,
                    NOTIFICATION_ID_PDF,
                    viewIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
        }
        return createLaunchAppIntent(context, NOTIFICATION_ID_PDF, -1)
    }
}

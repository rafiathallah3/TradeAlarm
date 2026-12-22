package com.tradealarm.app.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tradealarm.app.MainActivity
import com.tradealarm.app.R
import com.tradealarm.app.domain.TriggeredAlertEvent
import com.tradealarm.app.model.DeliveryMode
import com.tradealarm.app.model.TriggerReason
import com.tradealarm.app.ui.alarm.AlarmActivity
import com.tradealarm.app.util.PriceFormatter

object AlertNotifier {
    const val CHANNEL_MONITOR = "tradealarm_monitor_status"
    const val CHANNEL_TP_STANDARD = "tradealarm_tp_standard"
    const val CHANNEL_SL_STANDARD = "tradealarm_sl_standard"
    const val CHANNEL_LOUD_ALARM = "tradealarm_loud_alarm"

    const val MONITOR_NOTIFICATION_ID = 1001

    const val EXTRA_ALERT_ID = "extra_alert_id"
    const val EXTRA_SYMBOL = "extra_symbol"
    const val EXTRA_DISPLAY_NAME = "extra_display_name"
    const val EXTRA_REASON = "extra_reason"
    const val EXTRA_TRIGGER_PRICE = "extra_trigger_price"
    const val EXTRA_TARGET_PRICE = "extra_target_price"
    const val EXTRA_ENTRY_PRICE = "extra_entry_price"
    const val EXTRA_NOTE = "extra_note"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val monitorChannel = NotificationChannel(
            CHANNEL_MONITOR,
            "Live Price Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows when TradeAlarm is actively monitoring TP/SL alerts"
            setShowBadge(false)
        }

        val tpChannel = NotificationChannel(
            CHANNEL_TP_STANDARD,
            "Take-Profit Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Standard high-priority notifications when Take-Profit targets hit"
            enableVibration(true)
        }

        val slChannel = NotificationChannel(
            CHANNEL_SL_STANDARD,
            "Stop-Loss Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Standard high-priority notifications when Stop-Loss levels hit"
            enableVibration(true)
        }

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val loudAlarmChannel = NotificationChannel(
            CHANNEL_LOUD_ALARM,
            "Loud TP/SL Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen ringing alarms for urgent TP/SL hits"
            setSound(alarmSound, alarmAttrs)
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        manager.createNotificationChannels(
            listOf(monitorChannel, tpChannel, slChannel, loudAlarmChannel)
        )
    }

    fun buildMonitorNotification(context: Context, activeCount: Int, statusText: String): Notification {
        ensureChannels(context)
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, AlarmActionReceiver::class.java).apply {
                action = AlarmActionReceiver.ACTION_STOP_MONITOR
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle("TradeAlarm Live ($activeCount active)")
            .setContentText(statusText)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    fun notifyTriggered(context: Context, event: TriggeredAlertEvent) {
        ensureChannels(context)
        val notifId = ((event.alert.id.toInt() * 31) + event.reason.ordinal + 2000).coerceAtLeast(2000)
        val priceText = PriceFormatter.formatPrice(event.triggerPrice, event.alert.assetClass)
        val targetText = PriceFormatter.formatPrice(event.targetPrice, event.alert.assetClass)

        val title = "${event.reason.label}: ${event.alert.symbol}"
        val body = buildString {
            append("Hit $priceText (target $targetText)")
            if (event.alert.note.isNotBlank()) {
                append(" • ${event.alert.note}")
            }
        }

        val openChartIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_SYMBOL, event.alert.symbol)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (event.alert.deliveryMode == DeliveryMode.LOUD_ALARM) {
            val alarmIntent = Intent(context, AlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_ALERT_ID, event.alert.id)
                putExtra(EXTRA_SYMBOL, event.alert.symbol)
                putExtra(EXTRA_DISPLAY_NAME, event.alert.displayName)
                putExtra(EXTRA_REASON, event.reason.name)
                putExtra(EXTRA_TRIGGER_PRICE, event.triggerPrice)
                putExtra(EXTRA_TARGET_PRICE, event.targetPrice)
                putExtra(EXTRA_ENTRY_PRICE, event.alert.entryPrice ?: -1.0)
                putExtra(EXTRA_NOTE, event.alert.note)
                putExtra(EXTRA_NOTIFICATION_ID, notifId)
            }

            val fullScreenPi = PendingIntent.getActivity(
                context,
                notifId + 10000,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dismissPi = PendingIntent.getBroadcast(
                context,
                notifId + 20000,
                Intent(context, AlarmActionReceiver::class.java).apply {
                    action = AlarmActionReceiver.ACTION_DISMISS_ALARM
                    putExtra(EXTRA_NOTIFICATION_ID, notifId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val snoozePi = PendingIntent.getBroadcast(
                context,
                notifId + 30000,
                Intent(context, AlarmActionReceiver::class.java).apply {
                    action = AlarmActionReceiver.ACTION_SNOOZE_ALARM
                    putExtra(EXTRA_ALERT_ID, event.alert.id)
                    putExtra(EXTRA_NOTIFICATION_ID, notifId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            AlarmSoundPlayer.start(context)

            val notification = NotificationCompat.Builder(context, CHANNEL_LOUD_ALARM)
                .setSmallIcon(R.drawable.ic_stat_alarm)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setOngoing(true)
                .setFullScreenIntent(fullScreenPi, true)
                .setContentIntent(fullScreenPi)
                .addAction(0, "Dismiss", dismissPi)
                .addAction(0, "Snooze 5m", snoozePi)
                .build()

            if (canPostNotifications(context)) {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            }
            // Also launch AlarmActivity directly if app is in foreground or permitted
            runCatching { context.startActivity(alarmIntent) }
        } else {
            val channelId = if (event.reason == TriggerReason.STOP_LOSS || event.reason == TriggerReason.PRICE_BELOW) {
                CHANNEL_SL_STANDARD
            } else {
                CHANNEL_TP_STANDARD
            }

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_alarm)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(openChartIntent)
                .build()

            if (canPostNotifications(context)) {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            }
        }
    }

    fun cancelNotification(context: Context, notifId: Int) {
        if (notifId > 0) {
            NotificationManagerCompat.from(context).cancel(notifId)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}

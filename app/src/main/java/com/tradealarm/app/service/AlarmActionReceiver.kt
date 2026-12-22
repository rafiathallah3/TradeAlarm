package com.tradealarm.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tradealarm.app.TradeAlarmApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmActionReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_DISMISS_ALARM = "com.tradealarm.app.ACTION_DISMISS_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.tradealarm.app.ACTION_SNOOZE_ALARM"
        const val ACTION_STOP_MONITOR = "com.tradealarm.app.ACTION_STOP_MONITOR"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(AlertNotifier.EXTRA_NOTIFICATION_ID, -1)
        when (intent.action) {
            ACTION_DISMISS_ALARM -> {
                AlarmSoundPlayer.stop()
                AlertNotifier.cancelNotification(context, notifId)
            }
            ACTION_SNOOZE_ALARM -> {
                AlarmSoundPlayer.stop()
                AlertNotifier.cancelNotification(context, notifId)
                val alertId = intent.getLongExtra(AlertNotifier.EXTRA_ALERT_ID, -1L)
                if (alertId > 0) {
                    val app = context.applicationContext as? TradeAlarmApplication ?: return
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            app.container.alertRepository.snoozeAlert(alertId)
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }
            ACTION_STOP_MONITOR -> {
                val app = context.applicationContext as? TradeAlarmApplication
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        app?.container?.preferencesRepository?.setLiveMonitorEnabled(false)
                        PriceMonitorService.stop(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}

package com.tradealarm.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.tradealarm.app.TradeAlarmApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        PriceCheckWorker.schedule(context)
        val app = context.applicationContext as? TradeAlarmApplication ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = app.container.preferencesRepository.preferencesFlow.first()
                val active = app.container.alertRepository.getActiveAlertsSnapshot()
                if (prefs.liveMonitorEnabled && active.isNotEmpty()) {
                    PriceMonitorService.start(context)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

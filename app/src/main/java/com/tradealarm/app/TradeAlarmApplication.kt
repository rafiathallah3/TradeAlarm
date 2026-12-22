package com.tradealarm.app

import android.app.Application
import com.tradealarm.app.service.AlertNotifier
import com.tradealarm.app.service.PriceCheckWorker

class TradeAlarmApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AlertNotifier.ensureChannels(this)
        PriceCheckWorker.schedule(this)
    }
}

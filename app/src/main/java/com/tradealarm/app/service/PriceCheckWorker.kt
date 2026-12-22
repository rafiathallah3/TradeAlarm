package com.tradealarm.app.service

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tradealarm.app.TradeAlarmApplication
import com.tradealarm.app.domain.AlertEvaluator
import com.tradealarm.app.model.AlertHistoryItem
import java.util.concurrent.TimeUnit

class PriceCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? TradeAlarmApplication ?: return Result.success()
        val container = app.container
        val activeAlerts = container.alertRepository.getActiveAlertsSnapshot()
        if (activeAlerts.isEmpty()) return Result.success()

        val bySymbol = activeAlerts.groupBy { it.symbol }
        for ((symbol, alerts) in bySymbol) {
            val source = alerts.first().dataSource
            val quote = container.marketRepository.fetchLatestQuote(symbol, source) ?: continue
            for (alert in alerts) {
                val eval = AlertEvaluator.evaluate(alert, quote.price)
                if (eval.updatedAlert != alert) {
                    container.alertRepository.updateAlert(eval.updatedAlert)
                }
                for (event in eval.events) {
                    container.alertRepository.recordHistory(
                        AlertHistoryItem(
                            alertId = alert.id,
                            symbol = alert.symbol,
                            displayName = alert.displayName,
                            reason = event.reason,
                            triggerPrice = event.triggerPrice,
                            targetPrice = event.targetPrice,
                            entryPrice = alert.entryPrice,
                            deliveryMode = alert.deliveryMode,
                            note = alert.note,
                            triggeredAtMs = event.triggeredAtMs
                        )
                    )
                    AlertNotifier.notifyTriggered(applicationContext, event)
                }
            }
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "tradealarm_periodic_price_check"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<PriceCheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

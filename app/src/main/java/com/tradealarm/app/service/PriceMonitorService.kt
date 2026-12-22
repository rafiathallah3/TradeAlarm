package com.tradealarm.app.service

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.tradealarm.app.TradeAlarmApplication
import com.tradealarm.app.domain.AlertEvaluator
import com.tradealarm.app.model.AlertHistoryItem
import com.tradealarm.app.model.DataSource
import com.tradealarm.app.model.PriceAlert
import com.tradealarm.app.util.PriceFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PriceMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var binanceStreamJob: Job? = null
    private var pollingJob: Job? = null
    private var activeBinanceSymbols: Set<String> = emptySet()

    companion object {
        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _lastCheckMs = MutableStateFlow(0L)
        val lastCheckMs: StateFlow<Long> = _lastCheckMs.asStateFlow()

        fun start(context: Context) {
            val intent = Intent(context, PriceMonitorService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PriceMonitorService::class.java))
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        _isRunning.value = true
        AlertNotifier.ensureChannels(this)
        val notification = AlertNotifier.buildMonitorNotification(this, 0, "Starting live monitor...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                AlertNotifier.MONITOR_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(AlertNotifier.MONITOR_NOTIFICATION_ID, notification)
        }
        startMonitoringLoops()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    private fun startMonitoringLoops() {
        val container = (application as TradeAlarmApplication).container
        val alertRepo = container.alertRepository
        val marketRepo = container.marketRepository
        val prefsRepo = container.preferencesRepository

        serviceScope.launch {
            alertRepo.activeAlerts.collectLatest { alerts ->
                if (alerts.isEmpty()) {
                    updateMonitorNotification(0, "No active alerts — standing by")
                    binanceStreamJob?.cancel()
                    pollingJob?.cancel()
                    activeBinanceSymbols = emptySet()
                    return@collectLatest
                }

                updateMonitorNotification(alerts.size, "Monitoring ${alerts.map { it.symbol }.distinct().size} symbols")

                val binanceSyms = alerts
                    .filter { it.dataSource == DataSource.BINANCE }
                    .map { it.symbol.uppercase() }
                    .toSet()

                if (binanceSyms != activeBinanceSymbols) {
                    activeBinanceSymbols = binanceSyms
                    binanceStreamJob?.cancel()
                    if (binanceSyms.isNotEmpty()) {
                        binanceStreamJob = launchBinanceStream(binanceSyms.toList())
                    }
                }

                val pollTargets = alerts
                    .filter { it.dataSource != DataSource.BINANCE }
                    .distinctBy { it.symbol }

                pollingJob?.cancel()
                if (pollTargets.isNotEmpty()) {
                    pollingJob = launchPollingLoop(pollTargets, prefsRepo)
                }
            }
        }
    }

    private fun launchBinanceStream(symbols: List<String>): Job = serviceScope.launch {
        val container = (application as TradeAlarmApplication).container
        val marketRepo = container.marketRepository
        var backoffMs = 2_000L

        while (isActive) {
            try {
                marketRepo.observeBinanceStream(symbols)
                    .catch { /* handled by retry loop */ }
                    .collect { quote ->
                        backoffMs = 2_000L
                        marketRepo.publishLiveQuote(quote)
                        _lastCheckMs.value = System.currentTimeMillis()
                        evaluateSymbol(quote.symbol, quote.price)
                    }
            } catch (_: Throwable) {
                // Reconnect with backoff
            }
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
        }
    }

    private fun launchPollingLoop(
        targets: List<PriceAlert>,
        prefsRepo: com.tradealarm.app.data.local.UserPreferencesRepository
    ): Job = serviceScope.launch {
        val container = (application as TradeAlarmApplication).container
        val marketRepo = container.marketRepository

        while (isActive) {
            val intervalSec = prefsRepo.preferencesFlow.first().pollingIntervalSeconds
            for (target in targets) {
                if (!isActive) break
                val quote = marketRepo.fetchLatestQuote(target.symbol, target.dataSource)
                if (quote != null) {
                    _lastCheckMs.value = System.currentTimeMillis()
                    evaluateSymbol(target.symbol, quote.price)
                }
            }
            val activeCount = container.alertRepository.getActiveAlertsSnapshot().size
            updateMonitorNotification(
                activeCount,
                "Last check ${PriceFormatter.formatTimeShort(System.currentTimeMillis())}"
            )
            delay(intervalSec * 1000L)
        }
    }

    private suspend fun evaluateSymbol(symbol: String, currentPrice: Double) {
        val container = (application as TradeAlarmApplication).container
        val alertRepo = container.alertRepository
        val activeForSymbol = alertRepo.getActiveAlertsSnapshot()
            .filter { it.symbol.equals(symbol, ignoreCase = true) }

        for (alert in activeForSymbol) {
            val result = AlertEvaluator.evaluate(alert, currentPrice)
            if (result.updatedAlert != alert) {
                alertRepo.updateAlert(result.updatedAlert)
            }
            for (event in result.events) {
                alertRepo.recordHistory(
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
                AlertNotifier.notifyTriggered(this, event)
            }
        }
    }

    private fun updateMonitorNotification(activeCount: Int, statusText: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(
            AlertNotifier.MONITOR_NOTIFICATION_ID,
            AlertNotifier.buildMonitorNotification(this, activeCount, statusText)
        )
    }

    override fun onDestroy() {
        _isRunning.value = false
        serviceScope.cancel()
        super.onDestroy()
    }
}

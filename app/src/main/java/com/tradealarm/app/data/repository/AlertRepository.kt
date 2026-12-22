package com.tradealarm.app.data.repository

import com.tradealarm.app.data.local.AlertHistoryDao
import com.tradealarm.app.data.local.AlertHistoryEntity
import com.tradealarm.app.data.local.PriceAlertDao
import com.tradealarm.app.data.local.PriceAlertEntity
import com.tradealarm.app.model.AlertHistoryItem
import com.tradealarm.app.model.PriceAlert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AlertRepository(
    private val alertDao: PriceAlertDao,
    private val historyDao: AlertHistoryDao
) {
    val allAlerts: Flow<List<PriceAlert>> = alertDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    val activeAlerts: Flow<List<PriceAlert>> = alertDao.observeActive().map { list ->
        list.map { it.toModel() }
    }

    val history: Flow<List<AlertHistoryItem>> = historyDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    fun observeAlertsForSymbol(symbol: String): Flow<List<PriceAlert>> =
        alertDao.observeForSymbol(symbol).map { list -> list.map { it.toModel() } }

    suspend fun getActiveAlertsSnapshot(): List<PriceAlert> =
        alertDao.getActive().map { it.toModel() }

    suspend fun getById(id: Long): PriceAlert? =
        alertDao.getById(id)?.toModel()

    suspend fun saveAlert(alert: PriceAlert): Long =
        alertDao.upsert(PriceAlertEntity.fromModel(alert))

    suspend fun updateAlert(alert: PriceAlert) {
        alertDao.update(PriceAlertEntity.fromModel(alert))
    }

    suspend fun setAlertEnabled(id: Long, enabled: Boolean) {
        alertDao.setEnabled(id, enabled)
    }

    suspend fun snoozeAlert(id: Long, durationMs: Long = 5L * 60L * 1000L) {
        alertDao.snooze(id, System.currentTimeMillis() + durationMs)
    }

    suspend fun deleteAlert(id: Long) {
        alertDao.deleteById(id)
    }

    suspend fun recordHistory(item: AlertHistoryItem): Long =
        historyDao.insert(AlertHistoryEntity.fromModel(item))

    suspend fun clearHistory() {
        historyDao.clearAll()
    }
}

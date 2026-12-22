package com.tradealarm.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.tradealarm.app.model.AlertHistoryItem
import com.tradealarm.app.model.AlertKind
import com.tradealarm.app.model.AssetClass
import com.tradealarm.app.model.DataSource
import com.tradealarm.app.model.DeliveryMode
import com.tradealarm.app.model.PriceAlert
import com.tradealarm.app.model.PriceCondition
import com.tradealarm.app.model.TradeSide
import com.tradealarm.app.model.TriggerReason
import com.tradealarm.app.model.WatchlistItem

@Entity(tableName = "watchlist")
data class WatchlistEntity(
    @PrimaryKey val symbol: String,
    val displayName: String,
    val exchange: String,
    val assetClass: String,
    val dataSource: String,
    val lastPrice: Double = 0.0,
    val change: Double = 0.0,
    val changePercent: Double = 0.0,
    val sparklineCsv: String = "",
    val sortOrder: Int = 0
) {
    fun toModel(): WatchlistItem = WatchlistItem(
        symbol = symbol,
        displayName = displayName,
        exchange = exchange,
        assetClass = runCatching { AssetClass.valueOf(assetClass) }.getOrDefault(AssetClass.US_STOCK),
        dataSource = runCatching { DataSource.valueOf(dataSource) }.getOrDefault(DataSource.YAHOO),
        lastPrice = lastPrice,
        change = change,
        changePercent = changePercent,
        sparkline = sparklineCsv.split(",").mapNotNull { it.trim().toDoubleOrNull() },
        sortOrder = sortOrder
    )

    companion object {
        fun fromModel(item: WatchlistItem): WatchlistEntity = WatchlistEntity(
            symbol = item.symbol,
            displayName = item.displayName,
            exchange = item.exchange,
            assetClass = item.assetClass.name,
            dataSource = item.dataSource.name,
            lastPrice = item.lastPrice,
            change = item.change,
            changePercent = item.changePercent,
            sparklineCsv = item.sparkline.joinToString(","),
            sortOrder = item.sortOrder
        )
    }
}

@Entity(tableName = "price_alerts")
data class PriceAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val displayName: String,
    val assetClass: String,
    val dataSource: String,
    val kind: String,
    val side: String,
    val entryPrice: Double?,
    val takeProfitPrice: Double?,
    val stopLossPrice: Double?,
    val targetPrice: Double?,
    val priceCondition: String?,
    val ocoEnabled: Boolean,
    val tpTriggered: Boolean,
    val slTriggered: Boolean,
    val deliveryMode: String,
    val repeatEnabled: Boolean,
    val isEnabled: Boolean,
    val snoozedUntilMs: Long,
    val lastEvaluatedPrice: Double?,
    val note: String,
    val createdAtMs: Long
) {
    fun toModel(): PriceAlert = PriceAlert(
        id = id,
        symbol = symbol,
        displayName = displayName,
        assetClass = runCatching { AssetClass.valueOf(assetClass) }.getOrDefault(AssetClass.US_STOCK),
        dataSource = runCatching { DataSource.valueOf(dataSource) }.getOrDefault(DataSource.YAHOO),
        kind = runCatching { AlertKind.valueOf(kind) }.getOrDefault(AlertKind.TRADE_PLAN),
        side = runCatching { TradeSide.valueOf(side) }.getOrDefault(TradeSide.LONG),
        entryPrice = entryPrice,
        takeProfitPrice = takeProfitPrice,
        stopLossPrice = stopLossPrice,
        targetPrice = targetPrice,
        priceCondition = priceCondition?.let { runCatching { PriceCondition.valueOf(it) }.getOrNull() },
        ocoEnabled = ocoEnabled,
        tpTriggered = tpTriggered,
        slTriggered = slTriggered,
        deliveryMode = runCatching { DeliveryMode.valueOf(deliveryMode) }.getOrDefault(DeliveryMode.LOUD_ALARM),
        repeatEnabled = repeatEnabled,
        isEnabled = isEnabled,
        snoozedUntilMs = snoozedUntilMs,
        lastEvaluatedPrice = lastEvaluatedPrice,
        note = note,
        createdAtMs = createdAtMs
    )

    companion object {
        fun fromModel(alert: PriceAlert): PriceAlertEntity = PriceAlertEntity(
            id = alert.id,
            symbol = alert.symbol,
            displayName = alert.displayName,
            assetClass = alert.assetClass.name,
            dataSource = alert.dataSource.name,
            kind = alert.kind.name,
            side = alert.side.name,
            entryPrice = alert.entryPrice,
            takeProfitPrice = alert.takeProfitPrice,
            stopLossPrice = alert.stopLossPrice,
            targetPrice = alert.targetPrice,
            priceCondition = alert.priceCondition?.name,
            ocoEnabled = alert.ocoEnabled,
            tpTriggered = alert.tpTriggered,
            slTriggered = alert.slTriggered,
            deliveryMode = alert.deliveryMode.name,
            repeatEnabled = alert.repeatEnabled,
            isEnabled = alert.isEnabled,
            snoozedUntilMs = alert.snoozedUntilMs,
            lastEvaluatedPrice = alert.lastEvaluatedPrice,
            note = alert.note,
            createdAtMs = alert.createdAtMs
        )
    }
}

@Entity(tableName = "alert_history")
data class AlertHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val alertId: Long,
    val symbol: String,
    val displayName: String,
    val reason: String,
    val triggerPrice: Double,
    val targetPrice: Double,
    val entryPrice: Double?,
    val deliveryMode: String,
    val note: String,
    val triggeredAtMs: Long
) {
    fun toModel(): AlertHistoryItem = AlertHistoryItem(
        id = id,
        alertId = alertId,
        symbol = symbol,
        displayName = displayName,
        reason = runCatching { TriggerReason.valueOf(reason) }.getOrDefault(TriggerReason.TAKE_PROFIT),
        triggerPrice = triggerPrice,
        targetPrice = targetPrice,
        entryPrice = entryPrice,
        deliveryMode = runCatching { DeliveryMode.valueOf(deliveryMode) }.getOrDefault(DeliveryMode.LOUD_ALARM),
        note = note,
        triggeredAtMs = triggeredAtMs
    )

    companion object {
        fun fromModel(item: AlertHistoryItem): AlertHistoryEntity = AlertHistoryEntity(
            id = item.id,
            alertId = item.alertId,
            symbol = item.symbol,
            displayName = item.displayName,
            reason = item.reason.name,
            triggerPrice = item.triggerPrice,
            targetPrice = item.targetPrice,
            entryPrice = item.entryPrice,
            deliveryMode = item.deliveryMode.name,
            note = item.note,
            triggeredAtMs = item.triggeredAtMs
        )
    }
}

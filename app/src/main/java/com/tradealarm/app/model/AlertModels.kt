package com.tradealarm.app.model

enum class AlertKind(val label: String) {
    TRADE_PLAN("TP / SL Plan"),
    PRICE_LEVEL("Price Alert")
}

enum class TradeSide(val label: String) {
    LONG("LONG"),
    SHORT("SHORT")
}

enum class PriceCondition(val label: String) {
    CROSSES_ABOVE("Crosses Above"),
    CROSSES_BELOW("Crosses Below")
}

enum class DeliveryMode(val label: String) {
    NOTIFICATION("Standard Notification"),
    LOUD_ALARM("Loud Alarm")
}

enum class TriggerReason(val label: String) {
    TAKE_PROFIT("TP HIT"),
    STOP_LOSS("SL HIT"),
    PRICE_ABOVE("PRICE ABOVE"),
    PRICE_BELOW("PRICE BELOW")
}

data class PriceAlert(
    val id: Long = 0,
    val symbol: String,
    val displayName: String,
    val assetClass: AssetClass,
    val dataSource: DataSource,
    val kind: AlertKind,
    val side: TradeSide = TradeSide.LONG,
    val entryPrice: Double? = null,
    val takeProfitPrice: Double? = null,
    val stopLossPrice: Double? = null,
    val targetPrice: Double? = null,
    val priceCondition: PriceCondition? = null,
    val ocoEnabled: Boolean = true,
    val tpTriggered: Boolean = false,
    val slTriggered: Boolean = false,
    val deliveryMode: DeliveryMode = DeliveryMode.LOUD_ALARM,
    val repeatEnabled: Boolean = false,
    val isEnabled: Boolean = true,
    val snoozedUntilMs: Long = 0L,
    val lastEvaluatedPrice: Double? = null,
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
) {
    fun riskRewardRatio(): Double? {
        val entry = entryPrice ?: return null
        val tp = takeProfitPrice ?: return null
        val sl = stopLossPrice ?: return null
        val reward = kotlin.math.abs(tp - entry)
        val risk = kotlin.math.abs(entry - sl)
        if (risk <= 0.0) return null
        return reward / risk
    }
}

data class AlertHistoryItem(
    val id: Long = 0,
    val alertId: Long,
    val symbol: String,
    val displayName: String,
    val reason: TriggerReason,
    val triggerPrice: Double,
    val targetPrice: Double,
    val entryPrice: Double? = null,
    val deliveryMode: DeliveryMode,
    val note: String = "",
    val triggeredAtMs: Long = System.currentTimeMillis()
)

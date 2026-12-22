package com.tradealarm.app.domain

import com.tradealarm.app.model.AlertKind
import com.tradealarm.app.model.PriceAlert
import com.tradealarm.app.model.PriceCondition
import com.tradealarm.app.model.TradeSide
import com.tradealarm.app.model.TriggerReason

data class TriggeredAlertEvent(
    val alert: PriceAlert,
    val reason: TriggerReason,
    val triggerPrice: Double,
    val targetPrice: Double,
    val triggeredAtMs: Long
)

data class AlertEvaluationResult(
    val updatedAlert: PriceAlert,
    val events: List<TriggeredAlertEvent>
)

object AlertEvaluator {

    private const val REPEAT_COOLDOWN_MS = 5L * 60L * 1000L

    fun evaluate(
        alert: PriceAlert,
        currentPrice: Double,
        nowMs: Long = System.currentTimeMillis()
    ): AlertEvaluationResult {
        if (!alert.isEnabled || currentPrice <= 0.0) {
            return AlertEvaluationResult(alert, emptyList())
        }
        if (alert.snoozedUntilMs > nowMs) {
            return AlertEvaluationResult(alert.copy(lastEvaluatedPrice = currentPrice), emptyList())
        }

        return when (alert.kind) {
            AlertKind.TRADE_PLAN -> evaluateTradePlan(alert, currentPrice, nowMs)
            AlertKind.PRICE_LEVEL -> evaluatePriceLevel(alert, currentPrice, nowMs)
        }
    }

    private fun evaluateTradePlan(
        alert: PriceAlert,
        currentPrice: Double,
        nowMs: Long
    ): AlertEvaluationResult {
        val events = mutableListOf<TriggeredAlertEvent>()
        var tpHitNow = false
        var slHitNow = false

        val tp = alert.takeProfitPrice
        val sl = alert.stopLossPrice

        when (alert.side) {
            TradeSide.LONG -> {
                if (tp != null && !alert.tpTriggered && currentPrice >= tp) {
                    tpHitNow = true
                    events += TriggeredAlertEvent(alert, TriggerReason.TAKE_PROFIT, currentPrice, tp, nowMs)
                }
                if (sl != null && !alert.slTriggered && currentPrice <= sl) {
                    slHitNow = true
                    events += TriggeredAlertEvent(alert, TriggerReason.STOP_LOSS, currentPrice, sl, nowMs)
                }
            }
            TradeSide.SHORT -> {
                if (tp != null && !alert.tpTriggered && currentPrice <= tp) {
                    tpHitNow = true
                    events += TriggeredAlertEvent(alert, TriggerReason.TAKE_PROFIT, currentPrice, tp, nowMs)
                }
                if (sl != null && !alert.slTriggered && currentPrice >= sl) {
                    slHitNow = true
                    events += TriggeredAlertEvent(alert, TriggerReason.STOP_LOSS, currentPrice, sl, nowMs)
                }
            }
        }

        if (events.isEmpty()) {
            return AlertEvaluationResult(alert.copy(lastEvaluatedPrice = currentPrice), emptyList())
        }

        val newTpTriggered = alert.tpTriggered || tpHitNow
        val newSlTriggered = alert.slTriggered || slHitNow

        val allConfiguredLegsHit =
            (tp == null || newTpTriggered) && (sl == null || newSlTriggered)

        val shouldDisable = !alert.repeatEnabled && (alert.ocoEnabled || allConfiguredLegsHit)
        val nextSnooze = if (alert.repeatEnabled) nowMs + REPEAT_COOLDOWN_MS else 0L

        val updated = alert.copy(
            tpTriggered = if (alert.repeatEnabled) false else newTpTriggered,
            slTriggered = if (alert.repeatEnabled) false else newSlTriggered,
            isEnabled = !shouldDisable,
            snoozedUntilMs = nextSnooze,
            lastEvaluatedPrice = currentPrice
        )
        return AlertEvaluationResult(updated, events)
    }

    private fun evaluatePriceLevel(
        alert: PriceAlert,
        currentPrice: Double,
        nowMs: Long
    ): AlertEvaluationResult {
        val target = alert.targetPrice ?: return AlertEvaluationResult(alert, emptyList())
        val condition = alert.priceCondition ?: return AlertEvaluationResult(alert, emptyList())
        val prev = alert.lastEvaluatedPrice

        val triggered = when (condition) {
            PriceCondition.CROSSES_ABOVE -> {
                if (prev != null) prev < target && currentPrice >= target
                else currentPrice >= target
            }
            PriceCondition.CROSSES_BELOW -> {
                if (prev != null) prev > target && currentPrice <= target
                else currentPrice <= target
            }
        }

        if (!triggered) {
            return AlertEvaluationResult(alert.copy(lastEvaluatedPrice = currentPrice), emptyList())
        }

        val reason = if (condition == PriceCondition.CROSSES_ABOVE) {
            TriggerReason.PRICE_ABOVE
        } else {
            TriggerReason.PRICE_BELOW
        }

        val event = TriggeredAlertEvent(alert, reason, currentPrice, target, nowMs)
        val updated = alert.copy(
            isEnabled = alert.repeatEnabled,
            snoozedUntilMs = if (alert.repeatEnabled) nowMs + REPEAT_COOLDOWN_MS else 0L,
            lastEvaluatedPrice = currentPrice
        )
        return AlertEvaluationResult(updated, listOf(event))
    }
}

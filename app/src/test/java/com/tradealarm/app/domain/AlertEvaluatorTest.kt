package com.tradealarm.app.domain

import com.tradealarm.app.model.AlertKind
import com.tradealarm.app.model.AssetClass
import com.tradealarm.app.model.DataSource
import com.tradealarm.app.model.PriceAlert
import com.tradealarm.app.model.PriceCondition
import com.tradealarm.app.model.TradeSide
import com.tradealarm.app.model.TriggerReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertEvaluatorTest {

    private fun longPlan(
        tp: Double? = 110.0,
        sl: Double? = 95.0,
        oco: Boolean = true
    ) = PriceAlert(
        id = 1,
        symbol = "AAPL",
        displayName = "Apple Inc.",
        assetClass = AssetClass.US_STOCK,
        dataSource = DataSource.YAHOO,
        kind = AlertKind.TRADE_PLAN,
        side = TradeSide.LONG,
        entryPrice = 100.0,
        takeProfitPrice = tp,
        stopLossPrice = sl,
        ocoEnabled = oco
    )

    @Test
    fun `long trade plan triggers take profit and disables when OCO is enabled`() {
        val result = AlertEvaluator.evaluate(longPlan(oco = true), currentPrice = 110.5, nowMs = 1000L)
        assertEquals(1, result.events.size)
        assertEquals(TriggerReason.TAKE_PROFIT, result.events.first().reason)
        assertFalse(result.updatedAlert.isEnabled)
        assertTrue(result.updatedAlert.tpTriggered)
    }

    @Test
    fun `long trade plan triggers stop loss`() {
        val result = AlertEvaluator.evaluate(longPlan(oco = true), currentPrice = 94.9, nowMs = 1000L)
        assertEquals(1, result.events.size)
        assertEquals(TriggerReason.STOP_LOSS, result.events.first().reason)
        assertFalse(result.updatedAlert.isEnabled)
        assertTrue(result.updatedAlert.slTriggered)
    }

    @Test
    fun `short trade plan triggers TP when price drops below TP and SL when price rises above SL`() {
        val shortPlan = longPlan(tp = 90.0, sl = 105.0).copy(side = TradeSide.SHORT)
        val tpRes = AlertEvaluator.evaluate(shortPlan, currentPrice = 89.5, nowMs = 1000L)
        assertEquals(TriggerReason.TAKE_PROFIT, tpRes.events.first().reason)

        val slRes = AlertEvaluator.evaluate(shortPlan, currentPrice = 105.2, nowMs = 1000L)
        assertEquals(TriggerReason.STOP_LOSS, slRes.events.first().reason)
    }

    @Test
    fun `non-OCO plan stays enabled after one leg triggers`() {
        val result = AlertEvaluator.evaluate(longPlan(oco = false), currentPrice = 112.0, nowMs = 1000L)
        assertEquals(1, result.events.size)
        assertTrue(result.updatedAlert.isEnabled)
        assertTrue(result.updatedAlert.tpTriggered)
        assertFalse(result.updatedAlert.slTriggered)
    }

    @Test
    fun `standalone crosses above requires prior price below target`() {
        val alert = PriceAlert(
            id = 2,
            symbol = "BTCUSDT",
            displayName = "Bitcoin",
            assetClass = AssetClass.CRYPTO,
            dataSource = DataSource.BINANCE,
            kind = AlertKind.PRICE_LEVEL,
            targetPrice = 100_000.0,
            priceCondition = PriceCondition.CROSSES_ABOVE,
            lastEvaluatedPrice = 99_500.0
        )
        val noHit = AlertEvaluator.evaluate(alert, currentPrice = 99_900.0, nowMs = 1000L)
        assertTrue(noHit.events.isEmpty())

        val hit = AlertEvaluator.evaluate(noHit.updatedAlert, currentPrice = 100_100.0, nowMs = 2000L)
        assertEquals(1, hit.events.size)
        assertEquals(TriggerReason.PRICE_ABOVE, hit.events.first().reason)
        assertFalse(hit.updatedAlert.isEnabled)
    }

    @Test
    fun `snoozed alert does not trigger until snooze expires`() {
        val snoozed = longPlan().copy(snoozedUntilMs = 5000L)
        val res = AlertEvaluator.evaluate(snoozed, currentPrice = 120.0, nowMs = 3000L)
        assertTrue(res.events.isEmpty())
    }
}

package com.tradealarm.app.domain

import com.tradealarm.app.model.Candle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IndicatorCalculatorTest {

    private fun sampleCandles(closes: List<Double>): List<Candle> =
        closes.mapIndexed { idx, c ->
            Candle(
                timestampMs = idx * 60_000L,
                open = c,
                high = c + 1.0,
                low = c - 1.0,
                close = c,
                volume = 1000.0
            )
        }

    @Test
    fun `SMA computes exact rolling average`() {
        val candles = sampleCandles(listOf(10.0, 20.0, 30.0, 40.0, 50.0))
        val sma = IndicatorCalculator.calculateSma(candles, period = 3)
        assertNull(sma[0])
        assertNull(sma[1])
        assertEquals(20.0, sma[2]!!, 1e-6)
        assertEquals(30.0, sma[3]!!, 1e-6)
        assertEquals(40.0, sma[4]!!, 1e-6)
    }

    @Test
    fun `EMA seeds with SMA and updates smoothly`() {
        val candles = sampleCandles(listOf(10.0, 12.0, 14.0, 16.0, 18.0))
        val ema = IndicatorCalculator.calculateEma(candles, period = 3)
        assertNull(ema[1])
        assertEquals(12.0, ema[2]!!, 1e-6)
        assertEquals(14.0, ema[3]!!, 1e-6)
        assertEquals(16.0, ema[4]!!, 1e-6)
    }

    @Test
    fun `Bollinger bands upper is above middle and lower is below middle`() {
        val closes = (1..25).map { 100.0 + (it % 5) * 2.0 }
        val bb = IndicatorCalculator.calculateBollingerBands(sampleCandles(closes), period = 20)
        val last = closes.lastIndex
        assertNotNull(bb.upper[last])
        assertNotNull(bb.middle[last])
        assertNotNull(bb.lower[last])
        assertTrue(bb.upper[last]!! > bb.middle[last]!!)
        assertTrue(bb.lower[last]!! < bb.middle[last]!!)
    }

    @Test
    fun `RSI returns 100 for strictly rising series and stays within 0 to 100`() {
        val rising = sampleCandles((1..20).map { it.toDouble() * 5.0 })
        val rsi = IndicatorCalculator.calculateRsi(rising, period = 14)
        assertNull(rsi[13])
        assertEquals(100.0, rsi[14]!!, 1e-6)
        assertEquals(100.0, rsi[19]!!, 1e-6)
    }
}

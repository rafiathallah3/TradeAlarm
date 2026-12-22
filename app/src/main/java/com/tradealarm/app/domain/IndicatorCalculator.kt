package com.tradealarm.app.domain

import com.tradealarm.app.model.Candle
import kotlin.math.sqrt

data class BollingerBands(
    val upper: List<Double?>,
    val middle: List<Double?>,
    val lower: List<Double?>
)

object IndicatorCalculator {

    fun calculateSma(candles: List<Candle>, period: Int): List<Double?> {
        if (period <= 0 || candles.isEmpty()) return emptyList()
        val result = MutableList<Double?>(candles.size) { null }
        var rollingSum = 0.0
        for (i in candles.indices) {
            rollingSum += candles[i].close
            if (i >= period) {
                rollingSum -= candles[i - period].close
            }
            if (i >= period - 1) {
                result[i] = rollingSum / period
            }
        }
        return result
    }

    fun calculateEma(candles: List<Candle>, period: Int): List<Double?> {
        if (period <= 0 || candles.isEmpty()) return emptyList()
        val result = MutableList<Double?>(candles.size) { null }
        if (candles.size < period) return result

        var seedSum = 0.0
        for (i in 0 until period) {
            seedSum += candles[i].close
        }
        var ema = seedSum / period
        result[period - 1] = ema

        val multiplier = 2.0 / (period + 1.0)
        for (i in period until candles.size) {
            ema = (candles[i].close - ema) * multiplier + ema
            result[i] = ema
        }
        return result
    }

    fun calculateBollingerBands(
        candles: List<Candle>,
        period: Int = 20,
        stdDevMultiplier: Double = 2.0
    ): BollingerBands {
        val middle = calculateSma(candles, period)
        val upper = MutableList<Double?>(candles.size) { null }
        val lower = MutableList<Double?>(candles.size) { null }

        for (i in (period - 1) until candles.size) {
            val mean = middle[i] ?: continue
            var varianceSum = 0.0
            for (j in (i - period + 1)..i) {
                val diff = candles[j].close - mean
                varianceSum += diff * diff
            }
            val stdDev = sqrt(varianceSum / period)
            upper[i] = mean + stdDevMultiplier * stdDev
            lower[i] = mean - stdDevMultiplier * stdDev
        }
        return BollingerBands(upper = upper, middle = middle, lower = lower)
    }

    /**
     * Wilder's Relative Strength Index (matches TradingView RSI).
     */
    fun calculateRsi(candles: List<Candle>, period: Int = 14): List<Double?> {
        if (period <= 0 || candles.isEmpty()) return emptyList()
        val result = MutableList<Double?>(candles.size) { null }
        if (candles.size <= period) return result

        var gainSum = 0.0
        var lossSum = 0.0
        for (i in 1..period) {
            val delta = candles[i].close - candles[i - 1].close
            if (delta >= 0) gainSum += delta else lossSum -= delta
        }

        var avgGain = gainSum / period
        var avgLoss = lossSum / period
        result[period] = computeRsiValue(avgGain, avgLoss)

        for (i in (period + 1) until candles.size) {
            val delta = candles[i].close - candles[i - 1].close
            val gain = if (delta > 0) delta else 0.0
            val loss = if (delta < 0) -delta else 0.0
            avgGain = ((avgGain * (period - 1)) + gain) / period
            avgLoss = ((avgLoss * (period - 1)) + loss) / period
            result[i] = computeRsiValue(avgGain, avgLoss)
        }
        return result
    }

    private fun computeRsiValue(avgGain: Double, avgLoss: Double): Double {
        if (avgLoss == 0.0 && avgGain == 0.0) return 50.0
        if (avgLoss == 0.0) return 100.0
        val rs = avgGain / avgLoss
        return 100.0 - (100.0 / (1.0 + rs))
    }
}

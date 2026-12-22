package com.tradealarm.app.util

import com.tradealarm.app.model.AssetClass
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object PriceFormatter {
    private val fmt0 = DecimalFormat("#,##0")
    private val fmt2 = DecimalFormat("#,##0.00")
    private val fmt4 = DecimalFormat("0.0000")
    private val fmt6 = DecimalFormat("0.000000")

    fun formatPrice(price: Double, assetClass: AssetClass = AssetClass.US_STOCK): String {
        if (price == 0.0) return "--"
        return when {
            assetClass == AssetClass.IDX_STOCK -> fmt0.format(price)
            assetClass == AssetClass.FOREX_COMMODITY && abs(price) < 20.0 -> fmt4.format(price)
            abs(price) >= 1000.0 -> fmt2.format(price)
            abs(price) >= 1.0 -> fmt2.format(price)
            abs(price) >= 0.01 -> fmt4.format(price)
            else -> fmt6.format(price)
        }
    }

    fun formatSignedPercent(percent: Double): String {
        val sign = if (percent >= 0.0) "+" else ""
        return "$sign${String.format(Locale.US, "%.2f", percent)}%"
    }

    fun formatVolume(volume: Double): String = when {
        volume >= 1_000_000_000.0 -> String.format(Locale.US, "%.2fB", volume / 1_000_000_000.0)
        volume >= 1_000_000.0 -> String.format(Locale.US, "%.2fM", volume / 1_000_000.0)
        volume >= 1_000.0 -> String.format(Locale.US, "%.1fK", volume / 1_000.0)
        else -> String.format(Locale.US, "%.0f", volume)
    }

    fun formatTimeShort(timestampMs: Long, includeDate: Boolean = false): String {
        val pattern = if (includeDate) "dd MMM HH:mm" else "HH:mm"
        return SimpleDateFormat(pattern, Locale.US).format(Date(timestampMs))
    }

    fun formatDateShort(timestampMs: Long): String {
        return SimpleDateFormat("dd MMM", Locale.US).format(Date(timestampMs))
    }
}

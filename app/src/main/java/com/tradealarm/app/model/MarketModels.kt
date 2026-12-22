package com.tradealarm.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class AssetClass(val displayName: String) {
    CRYPTO("Crypto"),
    US_STOCK("US Stocks"),
    IDX_STOCK("IDX"),
    FOREX_COMMODITY("Forex & Gold"),
    INDEX("Indices")
}

@Serializable
enum class DataSource {
    BINANCE,
    YAHOO,
    TWELVE_DATA
}

enum class Timeframe(
    val label: String,
    val binanceInterval: String,
    val yahooInterval: String,
    val yahooRange: String,
    val twelveDataInterval: String
) {
    M1("1m", "1m", "1m", "1d", "1min"),
    M5("5m", "5m", "5m", "5d", "5min"),
    M15("15m", "15m", "15m", "5d", "15min"),
    H1("1H", "1h", "60m", "1mo", "1h"),
    H4("4H", "4h", "60m", "3mo", "4h"),
    D1("1D", "1d", "1d", "1y", "1day"),
    W1("1W", "1w", "1wk", "5y", "1week")
}

enum class ChartStyle(val label: String) {
    CANDLE("Candles"),
    LINE("Line"),
    AREA("Area")
}

@Serializable
data class Candle(
    val timestampMs: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double
)

data class Quote(
    val symbol: String,
    val price: Double,
    val change: Double,
    val changePercent: Double,
    val high24h: Double = price,
    val low24h: Double = price,
    val volume: Double = 0.0,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val isLiveStream: Boolean = false
)

data class WatchlistItem(
    val symbol: String,
    val displayName: String,
    val exchange: String,
    val assetClass: AssetClass,
    val dataSource: DataSource,
    val lastPrice: Double = 0.0,
    val change: Double = 0.0,
    val changePercent: Double = 0.0,
    val sparkline: List<Double> = emptyList(),
    val sortOrder: Int = 0
)

data class SymbolSearchResult(
    val symbol: String,
    val displayName: String,
    val exchange: String,
    val assetClass: AssetClass,
    val dataSource: DataSource
)

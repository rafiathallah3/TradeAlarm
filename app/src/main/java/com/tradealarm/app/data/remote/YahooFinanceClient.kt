package com.tradealarm.app.data.remote

import com.tradealarm.app.model.AssetClass
import com.tradealarm.app.model.Candle
import com.tradealarm.app.model.DataSource
import com.tradealarm.app.model.Quote
import com.tradealarm.app.model.SymbolSearchResult
import com.tradealarm.app.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

data class YahooChartPayload(
    val quote: Quote?,
    val candles: List<Candle>
)

class YahooFinanceClient(
    private val httpClient: OkHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val baseUrls: List<String> = listOf(
        "https://query1.finance.yahoo.com",
        "https://query2.finance.yahoo.com"
    )
) {
    private val userAgent = "Mozilla/5.0 (Linux; Android 15; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    suspend fun fetchChartAndQuote(symbol: String, timeframe: Timeframe): YahooChartPayload =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(symbol, "UTF-8")
            val path = "/v8/finance/chart/$encoded?interval=${timeframe.yahooInterval}&range=${timeframe.yahooRange}"
            val body = executeWithFallback(path) ?: return@withContext YahooChartPayload(null, emptyList())
            val parsed = parseChartResponse(symbol, body)
            if (timeframe == Timeframe.H4 && parsed.candles.isNotEmpty()) {
                parsed.copy(candles = aggregateCandles(parsed.candles, bucketMs = 4L * 60L * 60L * 1000L))
            } else {
                parsed
            }
        }

    suspend fun fetchQuickQuote(symbol: String): Quote? =
        fetchChartAndQuote(symbol, Timeframe.M15).quote

    suspend fun searchSymbols(query: String): List<SymbolSearchResult> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        val encoded = URLEncoder.encode(q, "UTF-8")
        val path = "/v1/finance/search?q=$encoded&quotesCount=15&newsCount=0"
        val body = executeWithFallback(path) ?: return@withContext emptyList()
        parseSearchResponse(body)
    }

    private fun executeWithFallback(path: String): String? {
        for (base in baseUrls) {
            val request = Request.Builder()
                .url("$base$path")
                .header("User-Agent", userAgent)
                .header("Accept", "application/json")
                .get()
                .build()
            val result = runCatching {
                httpClient.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull()
            if (!result.isNullOrBlank()) return result
        }
        return null
    }

    fun parseChartResponse(symbol: String, rawJson: String): YahooChartPayload {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val result = root["chart"]?.jsonObject
                ?.get("result")?.jsonArray
                ?.firstOrNull()?.jsonObject ?: return YahooChartPayload(null, emptyList())

            val meta = result["meta"]?.jsonObject
            val timestamps = result["timestamp"]?.jsonArray.orEmpty()
            val quoteObj = result["indicators"]?.jsonObject
                ?.get("quote")?.jsonArray
                ?.firstOrNull()?.jsonObject

            val opens = quoteObj?.get("open")?.jsonArray.orEmpty()
            val highs = quoteObj?.get("high")?.jsonArray.orEmpty()
            val lows = quoteObj?.get("low")?.jsonArray.orEmpty()
            val closes = quoteObj?.get("close")?.jsonArray.orEmpty()
            val volumes = quoteObj?.get("volume")?.jsonArray.orEmpty()

            val candles = buildList {
                for (i in timestamps.indices) {
                    val tsSec = timestamps[i].jsonPrimitive.longOrNull ?: continue
                    val o = opens.getOrNull(i)?.jsonPrimitive?.doubleOrNull ?: continue
                    val h = highs.getOrNull(i)?.jsonPrimitive?.doubleOrNull ?: continue
                    val l = lows.getOrNull(i)?.jsonPrimitive?.doubleOrNull ?: continue
                    val c = closes.getOrNull(i)?.jsonPrimitive?.doubleOrNull ?: continue
                    val v = volumes.getOrNull(i)?.jsonPrimitive?.doubleOrNull ?: 0.0
                    add(Candle(tsSec * 1000L, o, h, l, c, v))
                }
            }

            val price = meta?.get("regularMarketPrice")?.jsonPrimitive?.doubleOrNull
                ?: candles.lastOrNull()?.close
            val prevClose = meta?.get("chartPreviousClose")?.jsonPrimitive?.doubleOrNull
                ?: meta?.get("previousClose")?.jsonPrimitive?.doubleOrNull
                ?: candles.firstOrNull()?.open
                ?: price
            val high24 = meta?.get("regularMarketDayHigh")?.jsonPrimitive?.doubleOrNull
                ?: candles.maxOfOrNull { it.high }
                ?: price
            val low24 = meta?.get("regularMarketDayLow")?.jsonPrimitive?.doubleOrNull
                ?: candles.minOfOrNull { it.low }
                ?: price
            val vol = meta?.get("regularMarketVolume")?.jsonPrimitive?.doubleOrNull
                ?: candles.lastOrNull()?.volume
                ?: 0.0

            val quote = if (price != null && prevClose != null) {
                val chg = price - prevClose
                val pct = if (prevClose > 0.0) (chg / prevClose) * 100.0 else 0.0
                Quote(
                    symbol = symbol,
                    price = price,
                    change = chg,
                    changePercent = pct,
                    high24h = high24 ?: price,
                    low24h = low24 ?: price,
                    volume = vol,
                    updatedAtMs = System.currentTimeMillis()
                )
            } else null

            YahooChartPayload(quote, candles)
        }.getOrDefault(YahooChartPayload(null, emptyList()))
    }

    fun parseSearchResponse(rawJson: String): List<SymbolSearchResult> {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val quotes = root["quotes"]?.jsonArray ?: return emptyList()
            quotes.mapNotNull { el ->
                val obj = el.jsonObject
                val sym = obj["symbol"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val name = obj["shortname"]?.jsonPrimitive?.content
                    ?: obj["longname"]?.jsonPrimitive?.content
                    ?: sym
                val exch = obj["exchDisp"]?.jsonPrimitive?.content
                    ?: obj["exchange"]?.jsonPrimitive?.content
                    ?: "MARKET"
                val quoteType = obj["quoteType"]?.jsonPrimitive?.content ?: ""
                val assetClass = when {
                    sym.endsWith(".JK", ignoreCase = true) -> AssetClass.IDX_STOCK
                    quoteType.equals("CRYPTOCURRENCY", ignoreCase = true) -> AssetClass.CRYPTO
                    quoteType.equals("CURRENCY", ignoreCase = true) ||
                        quoteType.equals("FUTURE", ignoreCase = true) -> AssetClass.FOREX_COMMODITY
                    quoteType.equals("INDEX", ignoreCase = true) -> AssetClass.INDEX
                    else -> AssetClass.US_STOCK
                }
                SymbolSearchResult(
                    symbol = sym,
                    displayName = name,
                    exchange = exch,
                    assetClass = assetClass,
                    dataSource = DataSource.YAHOO
                )
            }
        }.getOrDefault(emptyList())
    }

    fun aggregateCandles(candles: List<Candle>, bucketMs: Long): List<Candle> {
        if (candles.isEmpty()) return emptyList()
        return candles.groupBy { it.timestampMs / bucketMs }
            .toSortedMap()
            .values
            .map { group ->
                Candle(
                    timestampMs = group.first().timestampMs,
                    open = group.first().open,
                    high = group.maxOf { it.high },
                    low = group.minOf { it.low },
                    close = group.last().close,
                    volume = group.sumOf { it.volume }
                )
            }
    }
}

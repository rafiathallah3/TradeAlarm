package com.tradealarm.app.data.remote

import com.tradealarm.app.model.AssetClass
import com.tradealarm.app.model.Candle
import com.tradealarm.app.model.DataSource
import com.tradealarm.app.model.Quote
import com.tradealarm.app.model.SymbolSearchResult
import com.tradealarm.app.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.net.URLEncoder

class BinanceApiClient(
    private val httpClient: OkHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val baseUrls: List<String> = listOf(
        "https://data-api.binance.vision",
        "https://api.binance.com"
    )
) {
    @Volatile
    private var cachedUsdtSymbols: List<SymbolSearchResult>? = null

    suspend fun fetchQuotes(symbols: List<String>): Map<String, Quote> = withContext(Dispatchers.IO) {
        if (symbols.isEmpty()) return@withContext emptyMap()
        val encoded = URLEncoder.encode(
            symbols.joinToString(prefix = "[", postfix = "]") { "\"${it.uppercase()}\"" },
            "UTF-8"
        )
        val body = executeWithFallback("/api/v3/ticker/24hr?symbols=$encoded") ?: return@withContext emptyMap()
        parseQuotesResponse(body)
    }

    suspend fun fetchCandles(symbol: String, timeframe: Timeframe, limit: Int = 200): List<Candle> =
        withContext(Dispatchers.IO) {
            val path = "/api/v3/klines?symbol=${symbol.uppercase()}&interval=${timeframe.binanceInterval}&limit=$limit"
            val body = executeWithFallback(path) ?: return@withContext emptyList()
            parseCandlesResponse(body)
        }

    suspend fun searchSymbols(query: String): List<SymbolSearchResult> = withContext(Dispatchers.IO) {
        val q = query.trim().uppercase()
        if (q.isEmpty()) return@withContext emptyList()
        val all = cachedUsdtSymbols ?: fetchUsdtExchangeSymbols().also {
            if (it.isNotEmpty()) cachedUsdtSymbols = it
        }
        all.filter { it.symbol.contains(q) || it.displayName.uppercase().contains(q) }
            .take(15)
    }

    private fun fetchUsdtExchangeSymbols(): List<SymbolSearchResult> {
        val body = executeWithFallback("/api/v3/exchangeInfo?permissions=SPOT") ?: return emptyList()
        return runCatching {
            val root = json.parseToJsonElement(body).jsonObject
            val symbolsArr = root["symbols"]?.jsonArray ?: return emptyList()
            symbolsArr.mapNotNull { el ->
                val obj = el.jsonObject
                val status = obj["status"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val quoteAsset = obj["quoteAsset"]?.jsonPrimitive?.content ?: return@mapNotNull null
                if (status != "TRADING" || quoteAsset != "USDT") return@mapNotNull null
                val sym = obj["symbol"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val base = obj["baseAsset"]?.jsonPrimitive?.content ?: sym
                SymbolSearchResult(
                    symbol = sym,
                    displayName = "$base / Tether",
                    exchange = "BINANCE",
                    assetClass = AssetClass.CRYPTO,
                    dataSource = DataSource.BINANCE
                )
            }
        }.getOrDefault(emptyList())
    }

    fun observeMiniTickers(symbols: List<String>): Flow<Quote> = callbackFlow {
        val normalized = symbols.map { it.lowercase() }.distinct()
        if (normalized.isEmpty()) {
            close()
            return@callbackFlow
        }
        val streams = normalized.joinToString("/") { "${it}@miniTicker" }
        val request = Request.Builder()
            .url("wss://stream.binance.com:9443/stream?streams=$streams")
            .build()

        val ws = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                parseMiniTickerFrame(text)?.let { trySend(it) }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                close(t)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                close()
            }
        })

        awaitClose {
            ws.close(1000, "closed")
        }
    }

    private fun executeWithFallback(path: String): String? {
        for (base in baseUrls) {
            val request = Request.Builder().url("$base$path").get().build()
            val result = runCatching {
                httpClient.newCall(request).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull()
            if (!result.isNullOrBlank()) return result
        }
        return null
    }

    fun parseQuotesResponse(rawJson: String): Map<String, Quote> {
        return runCatching {
            val arr = json.parseToJsonElement(rawJson).jsonArray
            val now = System.currentTimeMillis()
            arr.mapNotNull { el ->
                val obj = el.jsonObject
                val sym = obj["symbol"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val last = obj["lastPrice"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val change = obj["priceChange"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val changePct = obj["priceChangePercent"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val high = obj["highPrice"]?.jsonPrimitive?.doubleOrNull ?: last
                val low = obj["lowPrice"]?.jsonPrimitive?.doubleOrNull ?: last
                val vol = obj["volume"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                sym to Quote(
                    symbol = sym,
                    price = last,
                    change = change,
                    changePercent = changePct,
                    high24h = high,
                    low24h = low,
                    volume = vol,
                    updatedAtMs = now
                )
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    fun parseCandlesResponse(rawJson: String): List<Candle> {
        return runCatching {
            val arr = json.parseToJsonElement(rawJson).jsonArray
            arr.mapNotNull { row ->
                val k = row as? JsonArray ?: return@mapNotNull null
                if (k.size < 6) return@mapNotNull null
                Candle(
                    timestampMs = k[0].jsonPrimitive.longOrNull ?: return@mapNotNull null,
                    open = k[1].jsonPrimitive.doubleOrNull ?: return@mapNotNull null,
                    high = k[2].jsonPrimitive.doubleOrNull ?: return@mapNotNull null,
                    low = k[3].jsonPrimitive.doubleOrNull ?: return@mapNotNull null,
                    close = k[4].jsonPrimitive.doubleOrNull ?: return@mapNotNull null,
                    volume = k[5].jsonPrimitive.doubleOrNull ?: 0.0
                )
            }
        }.getOrDefault(emptyList())
    }

    fun parseMiniTickerFrame(rawJson: String): Quote? {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val data: JsonObject = root["data"]?.jsonObject ?: root
            val sym = data["s"]?.jsonPrimitive?.content ?: return null
            val close = data["c"]?.jsonPrimitive?.doubleOrNull ?: return null
            val open = data["o"]?.jsonPrimitive?.doubleOrNull ?: close
            val high = data["h"]?.jsonPrimitive?.doubleOrNull ?: close
            val low = data["l"]?.jsonPrimitive?.doubleOrNull ?: close
            val vol = data["v"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            val change = close - open
            val changePct = if (open > 0.0) (change / open) * 100.0 else 0.0
            Quote(
                symbol = sym,
                price = close,
                change = change,
                changePercent = changePct,
                high24h = high,
                low24h = low,
                volume = vol,
                updatedAtMs = System.currentTimeMillis(),
                isLiveStream = true
            )
        }.getOrNull()
    }
}

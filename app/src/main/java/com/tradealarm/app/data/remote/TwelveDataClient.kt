package com.tradealarm.app.data.remote

import com.tradealarm.app.model.Candle
import com.tradealarm.app.model.Quote
import com.tradealarm.app.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class TwelveDataClient(
    private val httpClient: OkHttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    suspend fun fetchCandles(symbol: String, timeframe: Timeframe, apiKey: String): List<Candle> =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) return@withContext emptyList()
            val normalized = normalizeSymbol(symbol)
            val url = "https://api.twelvedata.com/time_series?symbol=${URLEncoder.encode(normalized, "UTF-8")}" +
                "&interval=${timeframe.twelveDataInterval}&outputsize=150&apikey=${URLEncoder.encode(apiKey, "UTF-8")}"
            val body = execute(url) ?: return@withContext emptyList()
            parseTimeSeries(body)
        }

    suspend fun fetchQuote(symbol: String, apiKey: String): Quote? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext null
        val normalized = normalizeSymbol(symbol)
        val url = "https://api.twelvedata.com/quote?symbol=${URLEncoder.encode(normalized, "UTF-8")}&apikey=${URLEncoder.encode(apiKey, "UTF-8")}"
        val body = execute(url) ?: return@withContext null
        runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            val price = obj["close"]?.jsonPrimitive?.doubleOrNull ?: return@withContext null
            val chg = obj["change"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            val pct = obj["percent_change"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            val high = obj["high"]?.jsonPrimitive?.doubleOrNull ?: price
            val low = obj["low"]?.jsonPrimitive?.doubleOrNull ?: price
            val vol = obj["volume"]?.jsonPrimitive?.doubleOrNull ?: 0.0
            Quote(symbol, price, chg, pct, high, low, vol, System.currentTimeMillis())
        }.getOrNull()
    }

    private fun normalizeSymbol(symbol: String): String = when {
        symbol.endsWith("=X") -> symbol.removeSuffix("=X").chunked(3).joinToString("/")
        symbol == "GC=F" -> "XAU/USD"
        else -> symbol
    }

    private fun execute(url: String): String? = runCatching {
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    }.getOrNull()

    private fun parseTimeSeries(rawJson: String): List<Candle> {
        val dtFormatFull = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val dtFormatDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val values = root["values"]?.jsonArray ?: return emptyList()
            values.mapNotNull { el ->
                val obj = el.jsonObject
                val dt = obj["datetime"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val ts = runCatching { dtFormatFull.parse(dt)?.time }.getOrNull()
                    ?: runCatching { dtFormatDate.parse(dt)?.time }.getOrNull()
                    ?: return@mapNotNull null
                val o = obj["open"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val h = obj["high"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val l = obj["low"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val c = obj["close"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val v = obj["volume"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                Candle(ts, o, h, l, c, v)
            }.sortedBy { it.timestampMs }
        }.getOrDefault(emptyList())
    }
}

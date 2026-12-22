package com.tradealarm.app.data.remote

import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ApiParsersTest {

    private val client = OkHttpClient()

    @Test
    fun `BinanceApiClient parses quotes, candles, and miniTicker frame`() {
        val binance = BinanceApiClient(client)
        val quotesJson = """[{"symbol":"BTCUSDT","lastPrice":"95123.45","priceChange":"1200.0","priceChangePercent":"1.28","highPrice":"96000","lowPrice":"93000","volume":"12345"}]"""
        val quotes = binance.parseQuotesResponse(quotesJson)
        assertEquals(95123.45, quotes["BTCUSDT"]!!.price, 1e-6)

        val klinesJson = """[[1700000000000,"94000","95500","93500","95100","500.5"]]"""
        val candles = binance.parseCandlesResponse(klinesJson)
        assertEquals(1, candles.size)
        assertEquals(95100.0, candles.first().close, 1e-6)

        val wsFrame = """{"stream":"btcusdt@miniTicker","data":{"s":"BTCUSDT","c":"95400.0","o":"94000.0","h":"96000.0","l":"93500.0","v":"1000"}}"""
        val live = binance.parseMiniTickerFrame(wsFrame)
        assertNotNull(live)
        assertEquals(95400.0, live!!.price, 1e-6)
    }

    @Test
    fun `YahooFinanceClient parses chart response and aggregates 4H candles`() {
        val yahoo = YahooFinanceClient(client)
        val raw = """
            {
              "chart": {
                "result": [{
                  "meta": {
                    "regularMarketPrice": 225.5,
                    "chartPreviousClose": 220.0,
                    "regularMarketDayHigh": 227.0,
                    "regularMarketDayLow": 219.5,
                    "regularMarketVolume": 50000000
                  },
                  "timestamp": [1700000000, 1700003600],
                  "indicators": {
                    "quote": [{
                      "open": [220.0, 222.0],
                      "high": [224.0, 227.0],
                      "low": [219.5, 221.0],
                      "close": [222.0, 225.5],
                      "volume": [1000, 2000]
                    }]
                  }
                }]
              }
            }
        """.trimIndent()

        val payload = yahoo.parseChartResponse("AAPL", raw)
        assertNotNull(payload.quote)
        assertEquals(225.5, payload.quote!!.price, 1e-6)
        assertEquals(2, payload.candles.size)

        val aggregated = yahoo.aggregateCandles(payload.candles, 4L * 60L * 60L * 1000L)
        assertEquals(1, aggregated.size)
        assertEquals(220.0, aggregated.first().open, 1e-6)
        assertEquals(227.0, aggregated.first().high, 1e-6)
        assertEquals(219.5, aggregated.first().low, 1e-6)
        assertEquals(225.5, aggregated.first().close, 1e-6)
        assertEquals(3000.0, aggregated.first().volume, 1e-6)
    }
}

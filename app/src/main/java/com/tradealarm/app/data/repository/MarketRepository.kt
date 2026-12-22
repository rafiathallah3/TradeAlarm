package com.tradealarm.app.data.repository

import com.tradealarm.app.data.local.PopularSymbolsCatalog
import com.tradealarm.app.data.local.UserPreferencesRepository
import com.tradealarm.app.data.local.WatchlistDao
import com.tradealarm.app.data.local.WatchlistEntity
import com.tradealarm.app.data.remote.BinanceApiClient
import com.tradealarm.app.data.remote.TwelveDataClient
import com.tradealarm.app.data.remote.YahooFinanceClient
import com.tradealarm.app.model.Candle
import com.tradealarm.app.model.DataSource
import com.tradealarm.app.model.Quote
import com.tradealarm.app.model.SymbolSearchResult
import com.tradealarm.app.model.Timeframe
import com.tradealarm.app.model.WatchlistItem
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class MarketRepository(
    private val watchlistDao: WatchlistDao,
    private val binanceClient: BinanceApiClient,
    private val yahooClient: YahooFinanceClient,
    private val twelveDataClient: TwelveDataClient,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val _liveQuotes = MutableStateFlow<Map<String, Quote>>(emptyMap())
    val liveQuotes: StateFlow<Map<String, Quote>> = _liveQuotes.asStateFlow()

    val watchlist: Flow<List<WatchlistItem>> = watchlistDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    suspend fun getWatchlistSnapshot(): List<WatchlistItem> =
        watchlistDao.getAll().map { it.toModel() }

    suspend fun addToWatchlist(result: SymbolSearchResult) {
        val current = watchlistDao.getAll()
        if (current.any { it.symbol.equals(result.symbol, ignoreCase = true) }) return
        watchlistDao.upsert(
            WatchlistEntity(
                symbol = result.symbol,
                displayName = result.displayName,
                exchange = result.exchange,
                assetClass = result.assetClass.name,
                dataSource = result.dataSource.name,
                sortOrder = current.size
            )
        )
    }

    suspend fun removeFromWatchlist(symbol: String) {
        watchlistDao.deleteBySymbol(symbol)
    }

    fun publishLiveQuote(quote: Quote) {
        _liveQuotes.update { current -> current + (quote.symbol to quote) }
    }

    suspend fun refreshWatchlistQuotes(): Unit = coroutineScope {
        val items = watchlistDao.getAll()
        val binanceSymbols = items.filter { it.dataSource == DataSource.BINANCE.name }.map { it.symbol }
        val yahooItems = items.filter { it.dataSource != DataSource.BINANCE.name }
        val apiKey = preferencesRepository.preferencesFlow.first().twelveDataApiKey

        val binanceDeferred = async {
            val quotes = binanceClient.fetchQuotes(binanceSymbols)
            quotes.values.forEach { q ->
                publishLiveQuote(q)
                watchlistDao.updateQuote(q.symbol, q.price, q.change, q.changePercent)
            }
            // Also refresh mini-sparklines for binance symbols missing them
            binanceSymbols.forEach { sym ->
                val existing = items.find { it.symbol == sym }
                if (existing?.sparklineCsv.isNullOrBlank()) {
                    val candles = binanceClient.fetchCandles(sym, Timeframe.H1, limit = 24)
                    if (candles.isNotEmpty()) {
                        watchlistDao.updateSparkline(sym, candles.joinToString(",") { it.close.toString() })
                    }
                }
            }
        }

        val yahooDeferred = yahooItems.map { entity ->
            async {
                val payload = yahooClient.fetchChartAndQuote(entity.symbol, Timeframe.H1)
                val quote = payload.quote ?: if (apiKey.isNotBlank()) {
                    twelveDataClient.fetchQuote(entity.symbol, apiKey)
                } else null

                if (quote != null) {
                    publishLiveQuote(quote)
                    watchlistDao.updateQuote(entity.symbol, quote.price, quote.change, quote.changePercent)
                }
                if (payload.candles.isNotEmpty()) {
                    val spark = payload.candles.takeLast(24).joinToString(",") { it.close.toString() }
                    watchlistDao.updateSparkline(entity.symbol, spark)
                }
            }
        }

        binanceDeferred.await()
        yahooDeferred.awaitAll()
    }

    suspend fun fetchCandles(symbol: String, dataSource: DataSource, timeframe: Timeframe): Pair<Quote?, List<Candle>> {
        val apiKey = preferencesRepository.preferencesFlow.first().twelveDataApiKey
        return when (dataSource) {
            DataSource.BINANCE -> {
                val candles = binanceClient.fetchCandles(symbol, timeframe, limit = 200)
                val quote = binanceClient.fetchQuotes(listOf(symbol))[symbol]
                if (quote != null) publishLiveQuote(quote)
                quote to candles
            }
            DataSource.YAHOO, DataSource.TWELVE_DATA -> {
                val payload = yahooClient.fetchChartAndQuote(symbol, timeframe)
                if (payload.candles.isNotEmpty()) {
                    payload.quote?.let { publishLiveQuote(it) }
                    payload.quote to payload.candles
                } else if (apiKey.isNotBlank()) {
                    val tdCandles = twelveDataClient.fetchCandles(symbol, timeframe, apiKey)
                    val tdQuote = twelveDataClient.fetchQuote(symbol, apiKey)
                    tdQuote?.let { publishLiveQuote(it) }
                    tdQuote to tdCandles
                } else {
                    payload.quote to payload.candles
                }
            }
        }
    }

    suspend fun fetchLatestQuote(symbol: String, dataSource: DataSource): Quote? {
        val apiKey = preferencesRepository.preferencesFlow.first().twelveDataApiKey
        val quote = when (dataSource) {
            DataSource.BINANCE -> binanceClient.fetchQuotes(listOf(symbol))[symbol]
            DataSource.YAHOO, DataSource.TWELVE_DATA -> {
                yahooClient.fetchQuickQuote(symbol)
                    ?: if (apiKey.isNotBlank()) twelveDataClient.fetchQuote(symbol, apiKey) else null
            }
        }
        if (quote != null) {
            publishLiveQuote(quote)
            watchlistDao.updateQuote(symbol, quote.price, quote.change, quote.changePercent)
        }
        return quote
    }

    fun observeBinanceStream(symbols: List<String>): Flow<Quote> =
        binanceClient.observeMiniTickers(symbols)

    suspend fun searchSymbols(query: String): List<SymbolSearchResult> = coroutineScope {
        val localMatches = PopularSymbolsCatalog.searchLocal(query)
        val binanceDeferred = async { runCatching { binanceClient.searchSymbols(query) }.getOrDefault(emptyList()) }
        val yahooDeferred = async { runCatching { yahooClient.searchSymbols(query) }.getOrDefault(emptyList()) }
        (localMatches + yahooDeferred.await() + binanceDeferred.await())
            .distinctBy { it.symbol.uppercase() }
    }
}

package com.tradealarm.app.data.local

import com.tradealarm.app.model.AssetClass
import com.tradealarm.app.model.DataSource
import com.tradealarm.app.model.SymbolSearchResult

enum class SearchCategory(val label: String) {
    POPULAR("Popular"),
    US_STOCKS("US Stocks"),
    ETFS("ETFs"),
    CRYPTO("Crypto"),
    GOLD_FUTURES("Gold & Futures"),
    IDX("IDX")
}

data class CuratedSymbol(
    val result: SymbolSearchResult,
    val categories: Set<SearchCategory>,
    val aliases: List<String> = emptyList()
)

object PopularSymbolsCatalog {

    val entries: List<CuratedSymbol> = listOf(
        // ETFs & Major Indices
        CuratedSymbol(
            SymbolSearchResult("SPY", "SPDR S&P 500 ETF Trust", "NYSE Arca", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.ETFS),
            listOf("s&p 500", "sp500", "s&p500", "spx", "snp", "index")
        ),
        CuratedSymbol(
            SymbolSearchResult("^GSPC", "S&P 500 Index", "INDEX", AssetClass.INDEX, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.ETFS),
            listOf("s&p 500", "sp500", "s&p500", "spx", "snp")
        ),
        CuratedSymbol(
            SymbolSearchResult("QQQ", "Invesco QQQ Trust (Nasdaq-100)", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.ETFS),
            listOf("nasdaq", "nasdaq 100", "ndx", "tech etf")
        ),
        CuratedSymbol(
            SymbolSearchResult("VOO", "Vanguard S&P 500 ETF", "NYSE Arca", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.ETFS),
            listOf("s&p 500", "vanguard", "sp500")
        ),
        CuratedSymbol(
            SymbolSearchResult("VTI", "Vanguard Total Stock Market ETF", "NYSE Arca", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.ETFS),
            listOf("vanguard", "total market")
        ),
        CuratedSymbol(
            SymbolSearchResult("DIA", "SPDR Dow Jones Industrial Avg ETF", "NYSE Arca", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.ETFS),
            listOf("dow", "dow jones", "djia")
        ),
        CuratedSymbol(
            SymbolSearchResult("IWM", "iShares Russell 2000 ETF", "NYSE Arca", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.ETFS),
            listOf("russell", "small cap")
        ),
        CuratedSymbol(
            SymbolSearchResult("^IXIC", "Nasdaq Composite Index", "INDEX", AssetClass.INDEX, DataSource.YAHOO),
            setOf(SearchCategory.ETFS),
            listOf("nasdaq", "composite")
        ),
        CuratedSymbol(
            SymbolSearchResult("GLD", "SPDR Gold Shares ETF", "NYSE Arca", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.ETFS, SearchCategory.GOLD_FUTURES),
            listOf("gold", "xau", "emas")
        ),
        CuratedSymbol(
            SymbolSearchResult("SLV", "iShares Silver Trust ETF", "NYSE Arca", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.ETFS, SearchCategory.GOLD_FUTURES),
            listOf("silver", "xag", "perak")
        ),
        CuratedSymbol(
            SymbolSearchResult("ARKK", "ARK Innovation ETF", "NYSE Arca", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.ETFS),
            listOf("ark", "cathie wood")
        ),

        // Major US Stocks
        CuratedSymbol(
            SymbolSearchResult("AAPL", "Apple Inc.", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.US_STOCKS),
            listOf("apple", "iphone")
        ),
        CuratedSymbol(
            SymbolSearchResult("MSFT", "Microsoft Corporation", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.US_STOCKS),
            listOf("microsoft", "windows", "azure")
        ),
        CuratedSymbol(
            SymbolSearchResult("GOOG", "Alphabet Inc. (Google)", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.US_STOCKS),
            listOf("google", "alphabet", "googl")
        ),
        CuratedSymbol(
            SymbolSearchResult("NVDA", "NVIDIA Corporation", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.US_STOCKS),
            listOf("nvidia", "ai", "gpu")
        ),
        CuratedSymbol(
            SymbolSearchResult("AMD", "Advanced Micro Devices", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.US_STOCKS),
            listOf("amd", "ryzen", "radeon", "semiconductor")
        ),
        CuratedSymbol(
            SymbolSearchResult("TSLA", "Tesla, Inc.", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.US_STOCKS),
            listOf("tesla", "ev")
        ),
        CuratedSymbol(
            SymbolSearchResult("AMZN", "Amazon.com, Inc.", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.US_STOCKS),
            listOf("amazon", "aws")
        ),
        CuratedSymbol(
            SymbolSearchResult("META", "Meta Platforms, Inc.", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.US_STOCKS),
            listOf("meta", "facebook", "instagram")
        ),
        CuratedSymbol(
            SymbolSearchResult("GRAB", "Grab Holdings Limited", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.US_STOCKS),
            listOf("grab", "grabholdings", "sea")
        ),
        CuratedSymbol(
            SymbolSearchResult("SBUX", "Starbucks Corporation", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.US_STOCKS),
            listOf("starbucks", "coffee")
        ),
        CuratedSymbol(
            SymbolSearchResult("NFLX", "Netflix, Inc.", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.US_STOCKS),
            listOf("netflix")
        ),
        CuratedSymbol(
            SymbolSearchResult("PLTR", "Palantir Technologies", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.US_STOCKS),
            listOf("palantir")
        ),
        CuratedSymbol(
            SymbolSearchResult("COIN", "Coinbase Global, Inc.", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.US_STOCKS),
            listOf("coinbase")
        ),
        CuratedSymbol(
            SymbolSearchResult("JPM", "JPMorgan Chase & Co.", "NYSE", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.US_STOCKS),
            listOf("jpmorgan", "chase", "bank")
        ),
        CuratedSymbol(
            SymbolSearchResult("DIS", "The Walt Disney Company", "NYSE", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.US_STOCKS),
            listOf("disney")
        ),
        CuratedSymbol(
            SymbolSearchResult("INTC", "Intel Corporation", "NASDAQ", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.US_STOCKS),
            listOf("intel")
        ),
        CuratedSymbol(
            SymbolSearchResult("BABA", "Alibaba Group Holding", "NYSE", AssetClass.US_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.US_STOCKS),
            listOf("alibaba")
        ),

        // Gold, Commodities, Futures & Forex
        CuratedSymbol(
            SymbolSearchResult("GC=F", "Gold Futures (COMEX)", "COMEX", AssetClass.FOREX_COMMODITY, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.GOLD_FUTURES),
            listOf("gold", "xau", "xauusd", "emas", "bullion")
        ),
        CuratedSymbol(
            SymbolSearchResult("SI=F", "Silver Futures (COMEX)", "COMEX", AssetClass.FOREX_COMMODITY, DataSource.YAHOO),
            setOf(SearchCategory.GOLD_FUTURES),
            listOf("silver", "xag", "xagusd", "perak")
        ),
        CuratedSymbol(
            SymbolSearchResult("CL=F", "WTI Crude Oil Futures", "NYMEX", AssetClass.FOREX_COMMODITY, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.GOLD_FUTURES),
            listOf("oil", "crude", "wti", "minyak")
        ),
        CuratedSymbol(
            SymbolSearchResult("NG=F", "Natural Gas Futures", "NYMEX", AssetClass.FOREX_COMMODITY, DataSource.YAHOO),
            setOf(SearchCategory.GOLD_FUTURES),
            listOf("natural gas", "gas")
        ),
        CuratedSymbol(
            SymbolSearchResult("ES=F", "E-Mini S&P 500 Futures", "CME", AssetClass.INDEX, DataSource.YAHOO),
            setOf(SearchCategory.GOLD_FUTURES),
            listOf("s&p 500", "sp500", "emini", "futures")
        ),
        CuratedSymbol(
            SymbolSearchResult("NQ=F", "E-Mini Nasdaq-100 Futures", "CME", AssetClass.INDEX, DataSource.YAHOO),
            setOf(SearchCategory.GOLD_FUTURES),
            listOf("nasdaq", "nq", "futures")
        ),
        CuratedSymbol(
            SymbolSearchResult("EURUSD=X", "EUR / USD", "FOREX", AssetClass.FOREX_COMMODITY, DataSource.YAHOO),
            setOf(SearchCategory.GOLD_FUTURES),
            listOf("eur", "euro", "forex")
        ),
        CuratedSymbol(
            SymbolSearchResult("USDIDR=X", "USD / IDR", "FOREX", AssetClass.FOREX_COMMODITY, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.GOLD_FUTURES),
            listOf("idr", "rupiah", "forex")
        ),
        CuratedSymbol(
            SymbolSearchResult("GBPUSD=X", "GBP / USD", "FOREX", AssetClass.FOREX_COMMODITY, DataSource.YAHOO),
            setOf(SearchCategory.GOLD_FUTURES),
            listOf("gbp", "pound", "forex")
        ),
        CuratedSymbol(
            SymbolSearchResult("USDJPY=X", "USD / JPY", "FOREX", AssetClass.FOREX_COMMODITY, DataSource.YAHOO),
            setOf(SearchCategory.GOLD_FUTURES),
            listOf("jpy", "yen", "forex")
        ),

        // Major Crypto
        CuratedSymbol(
            SymbolSearchResult("BTCUSDT", "Bitcoin", "Binance", AssetClass.CRYPTO, DataSource.BINANCE),
            setOf(SearchCategory.POPULAR, SearchCategory.CRYPTO),
            listOf("btc", "bitcoin")
        ),
        CuratedSymbol(
            SymbolSearchResult("ETHUSDT", "Ethereum", "Binance", AssetClass.CRYPTO, DataSource.BINANCE),
            setOf(SearchCategory.POPULAR, SearchCategory.CRYPTO),
            listOf("eth", "ethereum")
        ),
        CuratedSymbol(
            SymbolSearchResult("SOLUSDT", "Solana", "Binance", AssetClass.CRYPTO, DataSource.BINANCE),
            setOf(SearchCategory.POPULAR, SearchCategory.CRYPTO),
            listOf("sol", "solana")
        ),
        CuratedSymbol(
            SymbolSearchResult("BNBUSDT", "BNB", "Binance", AssetClass.CRYPTO, DataSource.BINANCE),
            setOf(SearchCategory.CRYPTO),
            listOf("bnb", "binance")
        ),
        CuratedSymbol(
            SymbolSearchResult("XRPUSDT", "XRP", "Binance", AssetClass.CRYPTO, DataSource.BINANCE),
            setOf(SearchCategory.CRYPTO),
            listOf("xrp", "ripple")
        ),
        CuratedSymbol(
            SymbolSearchResult("DOGEUSDT", "Dogecoin", "Binance", AssetClass.CRYPTO, DataSource.BINANCE),
            setOf(SearchCategory.CRYPTO),
            listOf("doge", "dogecoin")
        ),

        // Major IDX (Indonesia)
        CuratedSymbol(
            SymbolSearchResult("BBCA.JK", "Bank Central Asia", "IDX", AssetClass.IDX_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.POPULAR, SearchCategory.IDX),
            listOf("bca", "bbca")
        ),
        CuratedSymbol(
            SymbolSearchResult("BBRI.JK", "Bank Rakyat Indonesia", "IDX", AssetClass.IDX_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.IDX),
            listOf("bri", "bbri")
        ),
        CuratedSymbol(
            SymbolSearchResult("BMRI.JK", "Bank Mandiri", "IDX", AssetClass.IDX_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.IDX),
            listOf("mandiri", "bmri")
        ),
        CuratedSymbol(
            SymbolSearchResult("TLKM.JK", "Telkom Indonesia", "IDX", AssetClass.IDX_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.IDX),
            listOf("telkom", "tlkm")
        ),
        CuratedSymbol(
            SymbolSearchResult("ASII.JK", "Astra International", "IDX", AssetClass.IDX_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.IDX),
            listOf("astra", "asii")
        ),
        CuratedSymbol(
            SymbolSearchResult("GOTO.JK", "GoTo Gojek Tokopedia", "IDX", AssetClass.IDX_STOCK, DataSource.YAHOO),
            setOf(SearchCategory.IDX),
            listOf("goto", "gojek", "tokopedia")
        )
    )

    fun byCategory(category: SearchCategory): List<SymbolSearchResult> =
        entries.filter { category in it.categories }.map { it.result }

    fun searchLocal(query: String): List<SymbolSearchResult> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return byCategory(SearchCategory.POPULAR)
        return entries
            .filter { entry ->
                entry.result.symbol.lowercase().contains(q) ||
                    entry.result.displayName.lowercase().contains(q) ||
                    entry.aliases.any { it.contains(q) || q.contains(it) }
            }
            .sortedByDescending { entry ->
                when {
                    entry.result.symbol.equals(q, ignoreCase = true) -> 3
                    entry.result.symbol.startsWith(q, ignoreCase = true) -> 2
                    entry.aliases.any { it.equals(q, ignoreCase = true) } -> 2
                    else -> 1
                }
            }
            .map { it.result }
    }
}

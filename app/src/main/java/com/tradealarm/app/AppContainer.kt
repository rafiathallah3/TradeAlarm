package com.tradealarm.app

import android.content.Context
import com.tradealarm.app.data.local.TradeAlarmDatabase
import com.tradealarm.app.data.local.UserPreferencesRepository
import com.tradealarm.app.data.remote.BinanceApiClient
import com.tradealarm.app.data.remote.TwelveDataClient
import com.tradealarm.app.data.remote.YahooFinanceClient
import com.tradealarm.app.data.repository.AlertRepository
import com.tradealarm.app.data.repository.MarketRepository
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    val database: TradeAlarmDatabase = TradeAlarmDatabase.getInstance(appContext)
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(appContext)

    val binanceApiClient: BinanceApiClient = BinanceApiClient(httpClient)
    val yahooFinanceClient: YahooFinanceClient = YahooFinanceClient(httpClient)
    val twelveDataClient: TwelveDataClient = TwelveDataClient(httpClient)

    val marketRepository: MarketRepository = MarketRepository(
        watchlistDao = database.watchlistDao(),
        binanceClient = binanceApiClient,
        yahooClient = yahooFinanceClient,
        twelveDataClient = twelveDataClient,
        preferencesRepository = preferencesRepository
    )

    val alertRepository: AlertRepository = AlertRepository(
        alertDao = database.priceAlertDao(),
        historyDao = database.alertHistoryDao()
    )
}

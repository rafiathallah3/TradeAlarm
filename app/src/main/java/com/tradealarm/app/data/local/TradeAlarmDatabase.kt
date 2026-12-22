package com.tradealarm.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tradealarm.app.model.AssetClass
import com.tradealarm.app.model.DataSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [WatchlistEntity::class, PriceAlertEntity::class, AlertHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TradeAlarmDatabase : RoomDatabase() {
    abstract fun watchlistDao(): WatchlistDao
    abstract fun priceAlertDao(): PriceAlertDao
    abstract fun alertHistoryDao(): AlertHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: TradeAlarmDatabase? = null

        fun getInstance(context: Context): TradeAlarmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): TradeAlarmDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                TradeAlarmDatabase::class.java,
                "tradealarm.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            INSTANCE?.watchlistDao()?.insertAllIgnore(defaultWatchlist())
                        }
                    }
                })
                .build()
        }

        fun defaultWatchlist(): List<WatchlistEntity> = listOf(
            WatchlistEntity("BTCUSDT", "Bitcoin / Tether", "BINANCE", AssetClass.CRYPTO.name, DataSource.BINANCE.name, sortOrder = 0),
            WatchlistEntity("ETHUSDT", "Ethereum / Tether", "BINANCE", AssetClass.CRYPTO.name, DataSource.BINANCE.name, sortOrder = 1),
            WatchlistEntity("SOLUSDT", "Solana / Tether", "BINANCE", AssetClass.CRYPTO.name, DataSource.BINANCE.name, sortOrder = 2),
            WatchlistEntity("AAPL", "Apple Inc.", "NASDAQ", AssetClass.US_STOCK.name, DataSource.YAHOO.name, sortOrder = 3),
            WatchlistEntity("NVDA", "NVIDIA Corp.", "NASDAQ", AssetClass.US_STOCK.name, DataSource.YAHOO.name, sortOrder = 4),
            WatchlistEntity("TSLA", "Tesla Inc.", "NASDAQ", AssetClass.US_STOCK.name, DataSource.YAHOO.name, sortOrder = 5),
            WatchlistEntity("BBCA.JK", "Bank Central Asia", "IDX", AssetClass.IDX_STOCK.name, DataSource.YAHOO.name, sortOrder = 6),
            WatchlistEntity("BBRI.JK", "Bank Rakyat Indonesia", "IDX", AssetClass.IDX_STOCK.name, DataSource.YAHOO.name, sortOrder = 7),
            WatchlistEntity("TLKM.JK", "Telkom Indonesia", "IDX", AssetClass.IDX_STOCK.name, DataSource.YAHOO.name, sortOrder = 8),
            WatchlistEntity("EURUSD=X", "EUR / USD", "FOREX", AssetClass.FOREX_COMMODITY.name, DataSource.YAHOO.name, sortOrder = 9),
            WatchlistEntity("GC=F", "Gold Futures (XAU)", "COMEX", AssetClass.FOREX_COMMODITY.name, DataSource.YAHOO.name, sortOrder = 10)
        )
    }
}

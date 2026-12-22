package com.tradealarm.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchlistDao {
    @Query("SELECT * FROM watchlist ORDER BY sortOrder ASC, symbol ASC")
    fun observeAll(): Flow<List<WatchlistEntity>>

    @Query("SELECT * FROM watchlist ORDER BY sortOrder ASC, symbol ASC")
    suspend fun getAll(): List<WatchlistEntity>

    @Query("SELECT * FROM watchlist WHERE symbol = :symbol LIMIT 1")
    suspend fun getBySymbol(symbol: String): WatchlistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: WatchlistEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<WatchlistEntity>)

    @Query("UPDATE watchlist SET lastPrice = :price, change = :change, changePercent = :changePercent WHERE symbol = :symbol")
    suspend fun updateQuote(symbol: String, price: Double, change: Double, changePercent: Double)

    @Query("UPDATE watchlist SET sparklineCsv = :sparklineCsv WHERE symbol = :symbol")
    suspend fun updateSparkline(symbol: String, sparklineCsv: String)

    @Query("DELETE FROM watchlist WHERE symbol = :symbol")
    suspend fun deleteBySymbol(symbol: String)
}

@Dao
interface PriceAlertDao {
    @Query("SELECT * FROM price_alerts ORDER BY isEnabled DESC, createdAtMs DESC")
    fun observeAll(): Flow<List<PriceAlertEntity>>

    @Query("SELECT * FROM price_alerts WHERE isEnabled = 1 ORDER BY createdAtMs DESC")
    fun observeActive(): Flow<List<PriceAlertEntity>>

    @Query("SELECT * FROM price_alerts WHERE isEnabled = 1")
    suspend fun getActive(): List<PriceAlertEntity>

    @Query("SELECT * FROM price_alerts WHERE symbol = :symbol ORDER BY isEnabled DESC, createdAtMs DESC")
    fun observeForSymbol(symbol: String): Flow<List<PriceAlertEntity>>

    @Query("SELECT * FROM price_alerts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PriceAlertEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alert: PriceAlertEntity): Long

    @Update
    suspend fun update(alert: PriceAlertEntity)

    @Query("UPDATE price_alerts SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE price_alerts SET snoozedUntilMs = :untilMs, isEnabled = 1, tpTriggered = 0, slTriggered = 0 WHERE id = :id")
    suspend fun snooze(id: Long, untilMs: Long)

    @Query("DELETE FROM price_alerts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface AlertHistoryDao {
    @Query("SELECT * FROM alert_history ORDER BY triggeredAtMs DESC LIMIT 200")
    fun observeAll(): Flow<List<AlertHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AlertHistoryEntity): Long

    @Query("DELETE FROM alert_history")
    suspend fun clearAll()
}

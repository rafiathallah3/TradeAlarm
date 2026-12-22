package com.tradealarm.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tradealarm.app.model.ChartStyle
import com.tradealarm.app.model.DeliveryMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tradealarm_prefs")

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val liveMonitorEnabled: Boolean = true,
    val pollingIntervalSeconds: Int = 15,
    val defaultDeliveryMode: DeliveryMode = DeliveryMode.LOUD_ALARM,
    val twelveDataApiKey: String = "",
    val chartStyle: ChartStyle = ChartStyle.CANDLE,
    val showVolume: Boolean = true,
    val showEma20: Boolean = true,
    val showEma50: Boolean = false,
    val showSma200: Boolean = false,
    val showBollinger: Boolean = false,
    val showRsi: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LIVE_MONITOR_ENABLED = booleanPreferencesKey("live_monitor_enabled")
        val POLLING_INTERVAL_SEC = intPreferencesKey("polling_interval_sec")
        val DEFAULT_DELIVERY_MODE = stringPreferencesKey("default_delivery_mode")
        val TWELVE_DATA_API_KEY = stringPreferencesKey("twelve_data_api_key")
        val CHART_STYLE = stringPreferencesKey("chart_style")
        val SHOW_VOLUME = booleanPreferencesKey("show_volume")
        val SHOW_EMA20 = booleanPreferencesKey("show_ema20")
        val SHOW_EMA50 = booleanPreferencesKey("show_ema50")
        val SHOW_SMA200 = booleanPreferencesKey("show_sma200")
        val SHOW_BOLLINGER = booleanPreferencesKey("show_bollinger")
        val SHOW_RSI = booleanPreferencesKey("show_rsi")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.LIGHT,
            liveMonitorEnabled = prefs[Keys.LIVE_MONITOR_ENABLED] ?: true,
            pollingIntervalSeconds = prefs[Keys.POLLING_INTERVAL_SEC] ?: 15,
            defaultDeliveryMode = prefs[Keys.DEFAULT_DELIVERY_MODE]?.let { runCatching { DeliveryMode.valueOf(it) }.getOrNull() } ?: DeliveryMode.LOUD_ALARM,
            twelveDataApiKey = prefs[Keys.TWELVE_DATA_API_KEY] ?: "",
            chartStyle = prefs[Keys.CHART_STYLE]?.let { runCatching { ChartStyle.valueOf(it) }.getOrNull() } ?: ChartStyle.CANDLE,
            showVolume = prefs[Keys.SHOW_VOLUME] ?: true,
            showEma20 = prefs[Keys.SHOW_EMA20] ?: true,
            showEma50 = prefs[Keys.SHOW_EMA50] ?: false,
            showSma200 = prefs[Keys.SHOW_SMA200] ?: false,
            showBollinger = prefs[Keys.SHOW_BOLLINGER] ?: false,
            showRsi = prefs[Keys.SHOW_RSI] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLiveMonitorEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LIVE_MONITOR_ENABLED] = enabled }
    }

    suspend fun setPollingIntervalSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.POLLING_INTERVAL_SEC] = seconds.coerceIn(10, 120) }
    }

    suspend fun setDefaultDeliveryMode(mode: DeliveryMode) {
        context.dataStore.edit { it[Keys.DEFAULT_DELIVERY_MODE] = mode.name }
    }

    suspend fun setTwelveDataApiKey(key: String) {
        context.dataStore.edit { it[Keys.TWELVE_DATA_API_KEY] = key.trim() }
    }

    suspend fun setChartStyle(style: ChartStyle) {
        context.dataStore.edit { it[Keys.CHART_STYLE] = style.name }
    }

    suspend fun toggleIndicator(
        volume: Boolean? = null,
        ema20: Boolean? = null,
        ema50: Boolean? = null,
        sma200: Boolean? = null,
        bollinger: Boolean? = null,
        rsi: Boolean? = null
    ) {
        context.dataStore.edit { prefs ->
            volume?.let { prefs[Keys.SHOW_VOLUME] = it }
            ema20?.let { prefs[Keys.SHOW_EMA20] = it }
            ema50?.let { prefs[Keys.SHOW_EMA50] = it }
            sma200?.let { prefs[Keys.SHOW_SMA200] = it }
            bollinger?.let { prefs[Keys.SHOW_BOLLINGER] = it }
            rsi?.let { prefs[Keys.SHOW_RSI] = it }
        }
    }
}

package com.tradealarm.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.tradealarm.app.ui.theme.AdmiraltyMotion
import com.tradealarm.app.ui.theme.rememberAnimationsEnabled
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.tradealarm.app.data.local.UserPreferences
import com.tradealarm.app.model.AssetClass
import com.tradealarm.app.model.DataSource
import com.tradealarm.app.model.WatchlistItem
import com.tradealarm.app.service.AlertNotifier
import com.tradealarm.app.service.PriceMonitorService
import com.tradealarm.app.ui.alerts.AlertsScreen
import com.tradealarm.app.ui.chart.ChartScreen
import com.tradealarm.app.ui.chart.DraggableLineKind
import com.tradealarm.app.ui.settings.SettingsScreen
import com.tradealarm.app.ui.theme.LocalTvColors
import com.tradealarm.app.ui.theme.TradeAlarmTheme
import com.tradealarm.app.ui.watchlist.WatchlistScreen
import kotlinx.coroutines.launch

private enum class MainTab(val label: String, val icon: ImageVector) {
    WATCHLIST("Watchlist", Icons.Default.FormatListBulleted),
    CHART("Chart", Icons.Default.ShowChart),
    ALERTS("Alerts", Icons.Default.NotificationsActive),
    SETTINGS("Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AlertNotifier.canPostNotifications(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val initialSymbol = intent?.getStringExtra(AlertNotifier.EXTRA_SYMBOL)
        val container = (application as TradeAlarmApplication).container

        setContent {
            val prefs by container.preferencesRepository.preferencesFlow
                .collectAsState(initial = UserPreferences())

            TradeAlarmTheme(themeMode = prefs.themeMode) {
                TradeAlarmApp(
                    container = container,
                    preferences = prefs,
                    initialSymbol = initialSymbol
                )
            }
        }
    }
}

@Composable
private fun TradeAlarmApp(
    container: AppContainer,
    preferences: UserPreferences,
    initialSymbol: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tvColors = LocalTvColors.current

    val watchlist by container.marketRepository.watchlist.collectAsState(initial = emptyList())
    val liveQuotes by container.marketRepository.liveQuotes.collectAsState()
    val allAlerts by container.alertRepository.allAlerts.collectAsState(initial = emptyList())
    val activeAlerts by container.alertRepository.activeAlerts.collectAsState(initial = emptyList())
    val history by container.alertRepository.history.collectAsState(initial = emptyList())
    val isMonitorRunning by PriceMonitorService.isRunning.collectAsState()

    var selectedTab by remember { mutableIntStateOf(if (initialSymbol != null) MainTab.CHART.ordinal else MainTab.WATCHLIST.ordinal) }
    var selectedSymbol by remember {
        mutableStateOf(
            WatchlistItem("BTCUSDT", "Bitcoin / Tether", "BINANCE", AssetClass.CRYPTO, DataSource.BINANCE)
        )
    }

    LaunchedEffect(watchlist, initialSymbol) {
        if (watchlist.isNotEmpty()) {
            val target = initialSymbol?.let { sym ->
                watchlist.find { it.symbol.equals(sym, ignoreCase = true) }
            }
            if (target != null) {
                selectedSymbol = target
            } else if (watchlist.none { it.symbol == selectedSymbol.symbol }) {
                selectedSymbol = watchlist.first()
            }
        }
    }

    // Automatically manage Foreground Service lifecycle based on user toggle + active alerts
    LaunchedEffect(preferences.liveMonitorEnabled, activeAlerts.size) {
        if (preferences.liveMonitorEnabled && activeAlerts.isNotEmpty() && !isMonitorRunning) {
            runCatching { PriceMonitorService.start(context) }
        } else if (!preferences.liveMonitorEnabled && isMonitorRunning) {
            PriceMonitorService.stop(context)
        }
    }

    val animationsEnabled = rememberAnimationsEnabled()
    val slideOffsetPx = with(LocalDensity.current) { 18.dp.roundToPx() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                HorizontalDivider(color = tvColors.divider, thickness = 1.dp)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    MainTab.entries.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = tvColors.surfaceShoal,
                                unselectedIconColor = tvColors.axisText,
                                unselectedTextColor = tvColors.axisText
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (!animationsEnabled) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val direction = if (targetState > initialState) 1 else -1
                        val spec = tween<Int>(
                            durationMillis = AdmiraltyMotion.TAB_DURATION_MS,
                            easing = FastOutSlowInEasing
                        )
                        (slideInHorizontally(tween(AdmiraltyMotion.TAB_DURATION_MS, easing = FastOutSlowInEasing)) {
                            direction * slideOffsetPx
                        } + fadeIn(tween(AdmiraltyMotion.TAB_DURATION_MS, easing = FastOutSlowInEasing)))
                            .togetherWith(
                                slideOutHorizontally(tween(AdmiraltyMotion.TAB_DURATION_MS, easing = FastOutSlowInEasing)) {
                                    -direction * slideOffsetPx
                                } + fadeOut(tween(AdmiraltyMotion.TAB_DURATION_MS / 2))
                            )
                    }
                },
                label = "mainTabTransition"
            ) { tabIndex ->
                when (MainTab.entries[tabIndex]) {
                MainTab.WATCHLIST -> WatchlistScreen(
                    watchlist = watchlist,
                    liveQuotes = liveQuotes,
                    activeAlerts = activeAlerts,
                    isMonitorRunning = isMonitorRunning,
                    onRefresh = { container.marketRepository.refreshWatchlistQuotes() },
                    onSymbolClick = { item ->
                        selectedSymbol = item
                        selectedTab = MainTab.CHART.ordinal
                    },
                    onSearchSymbols = { query -> container.marketRepository.searchSymbols(query) },
                    onAddSymbol = { result ->
                        scope.launch {
                            container.marketRepository.addToWatchlist(result)
                            container.marketRepository.refreshWatchlistQuotes()
                        }
                    }
                )

                MainTab.CHART -> ChartScreen(
                    selectedSymbol = selectedSymbol,
                    watchlist = watchlist,
                    liveQuote = liveQuotes[selectedSymbol.symbol],
                    symbolAlerts = allAlerts.filter { it.symbol.equals(selectedSymbol.symbol, ignoreCase = true) },
                    preferences = preferences,
                    onSelectSymbol = { selectedSymbol = it },
                    onFetchCandles = { item, tf ->
                        container.marketRepository.fetchCandles(item.symbol, item.dataSource, tf)
                    },
                    onChartStyleChange = { style ->
                        scope.launch { container.preferencesRepository.setChartStyle(style) }
                    },
                    onToggleIndicator = { vol, e20, e50, s200, bb, rsi ->
                        scope.launch {
                            container.preferencesRepository.toggleIndicator(vol, e20, e50, s200, bb, rsi)
                        }
                    },
                    onSaveAlert = { alert ->
                        scope.launch {
                            container.alertRepository.saveAlert(alert)
                            if (preferences.liveMonitorEnabled && !isMonitorRunning) {
                                runCatching { PriceMonitorService.start(context) }
                            }
                        }
                    },
                    onAlertPriceDragged = { alertId, kind, newPrice ->
                        scope.launch {
                            val existing = container.alertRepository.getById(alertId) ?: return@launch
                            val updated = when (kind) {
                                DraggableLineKind.TP -> existing.copy(takeProfitPrice = newPrice, tpTriggered = false)
                                DraggableLineKind.SL -> existing.copy(stopLossPrice = newPrice, slTriggered = false)
                                DraggableLineKind.TARGET -> existing.copy(targetPrice = newPrice)
                            }
                            container.alertRepository.updateAlert(updated)
                        }
                    }
                )

                MainTab.ALERTS -> AlertsScreen(
                    alerts = allAlerts,
                    history = history,
                    liveQuotes = liveQuotes,
                    onToggleEnabled = { id, enabled ->
                        scope.launch { container.alertRepository.setAlertEnabled(id, enabled) }
                    },
                    onDeleteAlert = { id ->
                        scope.launch { container.alertRepository.deleteAlert(id) }
                    },
                    onOpenChart = { symbol ->
                        watchlist.find { it.symbol.equals(symbol, ignoreCase = true) }?.let {
                            selectedSymbol = it
                        }
                        selectedTab = MainTab.CHART.ordinal
                    },
                    onClearHistory = {
                        scope.launch { container.alertRepository.clearHistory() }
                    }
                )

                MainTab.SETTINGS -> SettingsScreen(
                    preferences = preferences,
                    isMonitorRunning = isMonitorRunning,
                    onToggleLiveMonitor = { enabled ->
                        scope.launch {
                            container.preferencesRepository.setLiveMonitorEnabled(enabled)
                            if (enabled) runCatching { PriceMonitorService.start(context) }
                            else PriceMonitorService.stop(context)
                        }
                    },
                    onSelectPollingInterval = { sec ->
                        scope.launch { container.preferencesRepository.setPollingIntervalSeconds(sec) }
                    },
                    onSelectDefaultDelivery = { mode ->
                        scope.launch { container.preferencesRepository.setDefaultDeliveryMode(mode) }
                    },
                    onSelectTheme = { mode ->
                        scope.launch { container.preferencesRepository.setThemeMode(mode) }
                    },
                    onSaveApiKey = { key ->
                        scope.launch { container.preferencesRepository.setTwelveDataApiKey(key) }
                    }
                )
                }
            }
        }
    }
}

package com.tradealarm.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tradealarm.app.data.local.ThemeMode
import com.tradealarm.app.data.local.UserPreferences
import com.tradealarm.app.domain.TriggeredAlertEvent
import com.tradealarm.app.model.AlertKind
import com.tradealarm.app.model.AssetClass
import com.tradealarm.app.model.DataSource
import com.tradealarm.app.model.DeliveryMode
import com.tradealarm.app.model.PriceAlert
import com.tradealarm.app.model.TradeSide
import com.tradealarm.app.model.TriggerReason
import com.tradealarm.app.service.AlertNotifier
import com.tradealarm.app.ui.theme.LocalTvColors

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    isMonitorRunning: Boolean,
    onToggleLiveMonitor: (Boolean) -> Unit,
    onSelectPollingInterval: (Int) -> Unit,
    onSelectDefaultDelivery: (DeliveryMode) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSaveApiKey: (String) -> Unit
) {
    val tvColors = LocalTvColors.current
    val context = LocalContext.current
    var apiKeyInput by remember(preferences.twelveDataApiKey) { mutableStateOf(preferences.twelveDataApiKey) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Background Monitor Card
        SettingsCard(title = "Background TP/SL Monitor") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Live Foreground Service", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (isMonitorRunning) "Running (WebSocket + Stock Poller)" else "Paused (WorkManager 15m fallback only)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isMonitorRunning) tvColors.bullish else tvColors.axisText
                    )
                }
                Switch(checked = preferences.liveMonitorEnabled, onCheckedChange = onToggleLiveMonitor)
            }

            Spacer(Modifier.height(10.dp))
            Text("Stock / Forex Polling Interval", style = MaterialTheme.typography.labelMedium, color = tvColors.axisText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 15, 30, 60).forEach { sec ->
                    val selected = preferences.pollingIntervalSeconds == sec
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPollingInterval(sec) },
                        label = { Text("${sec}s") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        // Default Alert Mode & Testing Card
        SettingsCard(title = "Alert Delivery & Testing") {
            Text("Default Alert Mode", style = MaterialTheme.typography.labelMedium, color = tvColors.axisText)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeliveryMode.entries.forEach { mode ->
                    val selected = preferences.defaultDeliveryMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectDefaultDelivery(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val demo = PriceAlert(
                            id = 9991,
                            symbol = "AAPL",
                            displayName = "Apple Inc.",
                            assetClass = AssetClass.US_STOCK,
                            dataSource = DataSource.YAHOO,
                            kind = AlertKind.TRADE_PLAN,
                            side = TradeSide.LONG,
                            entryPrice = 220.0,
                            takeProfitPrice = 235.0,
                            deliveryMode = DeliveryMode.NOTIFICATION,
                            note = "Test standard TP notification"
                        )
                        AlertNotifier.notifyTriggered(
                            context,
                            TriggeredAlertEvent(demo, TriggerReason.TAKE_PROFIT, 235.40, 235.0, System.currentTimeMillis())
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Test Notification")
                }

                Button(
                    onClick = {
                        val demo = PriceAlert(
                            id = 9992,
                            symbol = "BTCUSDT",
                            displayName = "Bitcoin / Tether",
                            assetClass = AssetClass.CRYPTO,
                            dataSource = DataSource.BINANCE,
                            kind = AlertKind.TRADE_PLAN,
                            side = TradeSide.LONG,
                            entryPrice = 92000.0,
                            takeProfitPrice = 98500.0,
                            deliveryMode = DeliveryMode.LOUD_ALARM,
                            note = "Test Loud Alarm"
                        )
                        AlertNotifier.notifyTriggered(
                            context,
                            TriggeredAlertEvent(demo, TriggerReason.TAKE_PROFIT, 98540.0, 98500.0, System.currentTimeMillis())
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = tvColors.warningAmber),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Test Loud Alarm", color = Color.White)
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Notification Settings", style = MaterialTheme.typography.labelMedium)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                Uri.parse("package:${context.packageName}")
                            )
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Full-Screen Alarm", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Theme Card
        SettingsCard(title = "Appearance") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    val selected = preferences.themeMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTheme(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }

        // Optional Twelve Data Fallback API Key
        SettingsCard(title = "Market Data Fallback (Optional)") {
            Text(
                text = "Binance & Yahoo Finance work keyless out of the box. Optionally add a free Twelve Data API key as a stock/forex fallback.",
                style = MaterialTheme.typography.labelMedium,
                color = tvColors.axisText
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = { apiKeyInput = it },
                label = { Text("Twelve Data API Key") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onSaveApiKey(apiKeyInput) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Save API Key")
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    val tvColors = LocalTvColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tvColors.divider),
        shape = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

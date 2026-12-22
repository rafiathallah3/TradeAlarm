package com.tradealarm.app.ui.chart

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tradealarm.app.data.local.UserPreferences
import com.tradealarm.app.model.AlertKind
import com.tradealarm.app.model.Candle
import com.tradealarm.app.model.ChartStyle
import com.tradealarm.app.model.DeliveryMode
import com.tradealarm.app.model.PriceAlert
import com.tradealarm.app.model.PriceCondition
import com.tradealarm.app.model.Quote
import com.tradealarm.app.model.Timeframe
import com.tradealarm.app.model.TradeSide
import com.tradealarm.app.model.WatchlistItem
import androidx.compose.ui.draw.clip
import com.tradealarm.app.ui.components.AssetIcon
import com.tradealarm.app.ui.theme.LocalTvColors
import com.tradealarm.app.ui.theme.rememberPriceTickFlashColor
import com.tradealarm.app.util.PriceFormatter
import java.util.Locale

@Composable
fun ChartScreen(
    selectedSymbol: WatchlistItem,
    watchlist: List<WatchlistItem>,
    liveQuote: Quote?,
    symbolAlerts: List<PriceAlert>,
    preferences: UserPreferences,
    onSelectSymbol: (WatchlistItem) -> Unit,
    onFetchCandles: suspend (WatchlistItem, Timeframe) -> Pair<Quote?, List<Candle>>,
    onChartStyleChange: (ChartStyle) -> Unit,
    onToggleIndicator: (volume: Boolean?, ema20: Boolean?, ema50: Boolean?, sma200: Boolean?, bb: Boolean?, rsi: Boolean?) -> Unit,
    onSaveAlert: (PriceAlert) -> Unit,
    onAlertPriceDragged: (alertId: Long, kind: DraggableLineKind, newPrice: Double) -> Unit
) {
    val tvColors = LocalTvColors.current
    var timeframe by remember { mutableStateOf(Timeframe.H1) }
    var candles by remember { mutableStateOf<List<Candle>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showSymbolDropdown by remember { mutableStateOf(false) }
    var showAlertSheet by remember { mutableStateOf(false) }
    var pendingDrag by remember { mutableStateOf<PendingAlertDrag?>(null) }

    LaunchedEffect(selectedSymbol.symbol, timeframe) {
        candles = emptyList()
        pendingDrag = null
        isLoading = true
        val (_, fetched) = runCatching { onFetchCandles(selectedSymbol, timeframe) }
            .getOrDefault(null to emptyList())
        candles = fetched
        isLoading = false
    }

    val currentPrice = liveQuote?.price ?: candles.lastOrNull()?.close ?: selectedSymbol.lastPrice
    val changePct = liveQuote?.changePercent ?: selectedSymbol.changePercent
    val deltaColor = if (changePct >= 0.0) tvColors.bullish else tvColors.bearish

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(tvColors.chartBackground)
    ) {
        // Top TradingView Ticker Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Row(
                    modifier = Modifier
                        .clickable { showSymbolDropdown = true }
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssetIcon(
                        symbol = selectedSymbol.symbol,
                        assetClass = selectedSymbol.assetClass,
                        size = 34.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = selectedSymbol.symbol,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Switch symbol")
                        }
                        Text(
                            text = "${selectedSymbol.exchange} • ${selectedSymbol.assetClass.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tvColors.axisText
                        )
                    }
                }
                DropdownMenu(
                    expanded = showSymbolDropdown,
                    onDismissRequest = { showSymbolDropdown = false }
                ) {
                    watchlist.forEach { item ->
                        DropdownMenuItem(
                            leadingIcon = {
                                AssetIcon(
                                    symbol = item.symbol,
                                    assetClass = item.assetClass,
                                    size = 28.dp
                                )
                            },
                            text = { Text("${item.symbol}  (${item.displayName})") },
                            onClick = {
                                showSymbolDropdown = false
                                onSelectSymbol(item)
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            val chartPriceFlashBg by rememberPriceTickFlashColor(
                price = currentPrice,
                bullishTint = tvColors.bullishContainer,
                bearishTint = tvColors.bearishContainer
            )

            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(chartPriceFlashBg)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = PriceFormatter.formatPrice(currentPrice, selectedSymbol.assetClass),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = PriceFormatter.formatSignedPercent(changePct),
                    style = MaterialTheme.typography.labelSmall,
                    color = deltaColor,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.width(10.dp))

            Button(
                onClick = { showAlertSheet = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(Icons.Default.AddAlert, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("TP/SL", style = MaterialTheme.typography.labelMedium)
            }
        }

        // Timeframe & Indicator Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Timeframe.entries.forEach { tf ->
                val selected = tf == timeframe
                Box(
                    modifier = Modifier
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { timeframe = tf }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = tf.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else tvColors.axisText,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Chart Style cycle chip
            FilterChip(
                selected = true,
                onClick = {
                    val next = when (preferences.chartStyle) {
                        ChartStyle.CANDLE -> ChartStyle.LINE
                        ChartStyle.LINE -> ChartStyle.AREA
                        ChartStyle.AREA -> ChartStyle.CANDLE
                    }
                    onChartStyleChange(next)
                },
                label = { Text(preferences.chartStyle.label, style = MaterialTheme.typography.labelSmall) }
            )

            IndicatorChip("EMA20", preferences.showEma20) { onToggleIndicator(null, !preferences.showEma20, null, null, null, null) }
            IndicatorChip("EMA50", preferences.showEma50) { onToggleIndicator(null, null, !preferences.showEma50, null, null, null) }
            IndicatorChip("SMA200", preferences.showSma200) { onToggleIndicator(null, null, null, !preferences.showSma200, null, null) }
            IndicatorChip("BB", preferences.showBollinger) { onToggleIndicator(null, null, null, null, !preferences.showBollinger, null) }
            IndicatorChip("RSI", preferences.showRsi) { onToggleIndicator(null, null, null, null, null, !preferences.showRsi) }
            IndicatorChip("VOL", preferences.showVolume) { onToggleIndicator(!preferences.showVolume, null, null, null, null, null) }
        }

        HorizontalDivider(color = tvColors.divider, thickness = 1.dp)

        // Pure Compose Canvas Chart Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (isLoading) {
                EmptyChartLoadingGrid(
                    symbol = selectedSymbol.symbol,
                    timeframeLabel = timeframe.label,
                    showRsi = preferences.showRsi
                )
            } else if (candles.isEmpty()) {
                Text(
                    text = "No chart data available for ${selectedSymbol.symbol}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tvColors.axisText,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                TradingChartCanvas(
                    candles = candles,
                    assetClass = selectedSymbol.assetClass,
                    chartStyle = preferences.chartStyle,
                    indicators = ChartIndicatorConfig(
                        showVolume = preferences.showVolume,
                        showEma20 = preferences.showEma20,
                        showEma50 = preferences.showEma50,
                        showSma200 = preferences.showSma200,
                        showBollinger = preferences.showBollinger,
                        showRsi = preferences.showRsi
                    ),
                    alerts = symbolAlerts,
                    livePrice = currentPrice,
                    pendingDragPreview = pendingDrag,
                    onAlertDragCompleted = { pendingDrag = it }
                )
            }
        }

        // Bottom Active TP/SL Hint Bar
        val activeForSymbol = symbolAlerts.filter { it.isEnabled }
        HorizontalDivider(color = tvColors.divider, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (activeForSymbol.isEmpty()) {
                    "Tap + TP/SL to place targets • Pinch to zoom • Tap candle for OHLC"
                } else {
                    "${activeForSymbol.size} active alert(s) on ${selectedSymbol.symbol} • Drag TP/SL lines directly on chart"
                },
                style = MaterialTheme.typography.labelMedium,
                color = tvColors.axisText
            )
        }
    }

    if (showAlertSheet) {
        AlertEditorSheet(
            symbolItem = selectedSymbol,
            currentPrice = currentPrice,
            defaultDeliveryMode = preferences.defaultDeliveryMode,
            onDismiss = { showAlertSheet = false },
            onSave = { alert ->
                onSaveAlert(alert)
                showAlertSheet = false
            }
        )
    }

    pendingDrag?.let { drag ->
        val oldFormatted = PriceFormatter.formatPrice(drag.oldPrice, selectedSymbol.assetClass)
        val newFormatted = PriceFormatter.formatPrice(drag.newPrice, selectedSymbol.assetClass)
        val deltaPct = if (drag.oldPrice > 0.0) {
            ((drag.newPrice - drag.oldPrice) / drag.oldPrice) * 100.0
        } else 0.0
        val deltaLabel = PriceFormatter.formatSignedPercent(deltaPct)

        AlertDialog(
            onDismissRequest = { pendingDrag = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Update ${drag.label} Level?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = selectedSymbol.symbol,
                        style = MaterialTheme.typography.labelMedium,
                        color = tvColors.axisText
                    )
                    Text(
                        text = "$oldFormatted  →  $newFormatted ($deltaLabel)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAlertPriceDragged(drag.alertId, drag.kind, drag.newPrice)
                        pendingDrag = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDrag = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun IndicatorChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val tvColors = LocalTvColors.current
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = tvColors.surfaceShoal,
            selectedLabelColor = MaterialTheme.colorScheme.primary,
            containerColor = Color.Transparent,
            labelColor = tvColors.axisText
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = tvColors.divider,
            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertEditorSheet(
    symbolItem: WatchlistItem,
    currentPrice: Double,
    defaultDeliveryMode: DeliveryMode,
    onDismiss: () -> Unit,
    onSave: (PriceAlert) -> Unit
) {
    val tvColors = LocalTvColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var kind by remember { mutableStateOf(AlertKind.TRADE_PLAN) }
    var side by remember { mutableStateOf(TradeSide.LONG) }
    var entryText by remember { mutableStateOf(if (currentPrice > 0) String.format(Locale.US, "%.4f", currentPrice).trimEnd('0').trimEnd('.') else "") }
    var tpText by remember {
        mutableStateOf(
            if (currentPrice > 0) String.format(Locale.US, "%.4f", currentPrice * 1.05).trimEnd('0').trimEnd('.') else ""
        )
    }
    var slText by remember {
        mutableStateOf(
            if (currentPrice > 0) String.format(Locale.US, "%.4f", currentPrice * 0.97).trimEnd('0').trimEnd('.') else ""
        )
    }
    var targetText by remember { mutableStateOf(tpText) }
    var condition by remember { mutableStateOf(PriceCondition.CROSSES_ABOVE) }
    var ocoEnabled by remember { mutableStateOf(true) }
    var deliveryMode by remember { mutableStateOf(defaultDeliveryMode) }
    var note by remember { mutableStateOf("") }

    val entryVal = entryText.toDoubleOrNull()
    val tpVal = tpText.toDoubleOrNull()
    val slVal = slText.toDoubleOrNull()
    val rrRatio = if (entryVal != null && tpVal != null && slVal != null) {
        val risk = kotlin.math.abs(entryVal - slVal)
        if (risk > 0) kotlin.math.abs(tpVal - entryVal) / risk else null
    } else null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "New Alert • ${symbolItem.symbol}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (rrRatio != null && kind == AlertKind.TRADE_PLAN) {
                    Box(
                        modifier = Modifier
                            .background(tvColors.accentBlue.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "R:R 1:${String.format(Locale.US, "%.2f", rrRatio)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = tvColors.accentBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Kind Selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AlertKind.entries.forEach { k ->
                    FilterChip(
                        selected = kind == k,
                        onClick = { kind = k },
                        label = { Text(k.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (kind == AlertKind.TRADE_PLAN) {
                // LONG / SHORT Selector
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TradeSide.entries.forEach { s ->
                        val activeColor = if (s == TradeSide.LONG) tvColors.bullish else tvColors.bearish
                        FilterChip(
                            selected = side == s,
                            onClick = {
                                side = s
                                if (currentPrice > 0) {
                                    if (s == TradeSide.LONG) {
                                        tpText = String.format(Locale.US, "%.4f", currentPrice * 1.05).trimEnd('0').trimEnd('.')
                                        slText = String.format(Locale.US, "%.4f", currentPrice * 0.97).trimEnd('0').trimEnd('.')
                                    } else {
                                        tpText = String.format(Locale.US, "%.4f", currentPrice * 0.95).trimEnd('0').trimEnd('.')
                                        slText = String.format(Locale.US, "%.4f", currentPrice * 1.03).trimEnd('0').trimEnd('.')
                                    }
                                }
                            },
                            label = { Text(s.label, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = activeColor,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = entryText,
                    onValueChange = { entryText = it },
                    label = { Text("Entry Price (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tpText,
                        onValueChange = { tpText = it },
                        label = { Text("Take-Profit (TP)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = slText,
                        onValueChange = { slText = it },
                        label = { Text("Stop-Loss (SL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("OCO (One-Cancels-Other)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("Auto-disable pair once either TP or SL hits", style = MaterialTheme.typography.labelSmall, color = tvColors.axisText)
                    }
                    Switch(checked = ocoEnabled, onCheckedChange = { ocoEnabled = it })
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PriceCondition.entries.forEach { cond ->
                        FilterChip(
                            selected = condition == cond,
                            onClick = { condition = cond },
                            label = { Text(cond.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Target Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Delivery Mode (Standard Notification vs Loud Alarm)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DeliveryMode.entries.forEach { mode ->
                    FilterChip(
                        selected = deliveryMode == mode,
                        onClick = { deliveryMode = mode },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (mode == DeliveryMode.LOUD_ALARM) tvColors.warningAmber else tvColors.accentBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val alert = if (kind == AlertKind.TRADE_PLAN) {
                            if (tpVal == null && slVal == null) return@Button
                            PriceAlert(
                                symbol = symbolItem.symbol,
                                displayName = symbolItem.displayName,
                                assetClass = symbolItem.assetClass,
                                dataSource = symbolItem.dataSource,
                                kind = AlertKind.TRADE_PLAN,
                                side = side,
                                entryPrice = entryVal,
                                takeProfitPrice = tpVal,
                                stopLossPrice = slVal,
                                ocoEnabled = ocoEnabled,
                                deliveryMode = deliveryMode,
                                lastEvaluatedPrice = currentPrice.takeIf { it > 0.0 },
                                note = note.trim()
                            )
                        } else {
                            val target = targetText.toDoubleOrNull() ?: return@Button
                            PriceAlert(
                                symbol = symbolItem.symbol,
                                displayName = symbolItem.displayName,
                                assetClass = symbolItem.assetClass,
                                dataSource = symbolItem.dataSource,
                                kind = AlertKind.PRICE_LEVEL,
                                targetPrice = target,
                                priceCondition = condition,
                                deliveryMode = deliveryMode,
                                lastEvaluatedPrice = currentPrice.takeIf { it > 0.0 },
                                note = note.trim()
                            )
                        }
                        onSave(alert)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = tvColors.accentBlue)
                ) {
                    Text("Save Alert", color = Color.White)
                }
            }
        }
    }
}

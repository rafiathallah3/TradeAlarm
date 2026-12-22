package com.tradealarm.app.ui.alerts

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.tradealarm.app.ui.components.AssetIcon
import com.tradealarm.app.ui.theme.AdmiraltyMotion
import com.tradealarm.app.ui.theme.pressDetent
import com.tradealarm.app.ui.theme.rememberAnimationsEnabled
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tradealarm.app.model.AlertHistoryItem
import com.tradealarm.app.model.AlertKind
import com.tradealarm.app.model.DeliveryMode
import com.tradealarm.app.model.PriceAlert
import com.tradealarm.app.model.Quote
import com.tradealarm.app.model.TradeSide
import com.tradealarm.app.model.TriggerReason
import com.tradealarm.app.ui.theme.LocalTvColors
import com.tradealarm.app.ui.watchlist.DepthSoundingProximityBar
import com.tradealarm.app.util.PriceFormatter
import java.util.Locale

@Composable
fun AlertsScreen(
    alerts: List<PriceAlert>,
    history: List<AlertHistoryItem>,
    liveQuotes: Map<String, Quote>,
    onToggleEnabled: (Long, Boolean) -> Unit,
    onDeleteAlert: (Long) -> Unit,
    onOpenChart: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    val tvColors = LocalTvColors.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Alerts",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            )
            if (selectedTab == 1 && history.isNotEmpty()) {
                TextButton(onClick = onClearHistory) {
                    Text("Clear History", color = tvColors.bearish)
                }
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text("Active (${alerts.count { it.isEnabled }})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedTab == 0,
                    borderColor = tvColors.divider,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                )
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text("History (${history.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedTab == 1,
                    borderColor = tvColors.divider,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                )
            )
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = tvColors.divider, thickness = 1.dp)

        if (selectedTab == 0) {
            if (alerts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No TP/SL alerts armed yet.\nOpen any ticker chart and tap + TP/SL.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tvColors.axisText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Spacer(Modifier.height(4.dp)) }
                    items(alerts, key = { it.id }) { alert ->
                        AlertCard(
                            alert = alert,
                            livePrice = liveQuotes[alert.symbol]?.price ?: alert.lastEvaluatedPrice,
                            onToggle = { onToggleEnabled(alert.id, it) },
                            onDelete = { onDeleteAlert(alert.id) },
                            onOpenChart = { onOpenChart(alert.symbol) },
                            modifier = Modifier.animateItem()
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        } else {
            if (history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No triggered alerts recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tvColors.axisText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { Spacer(Modifier.height(4.dp)) }
                    items(history, key = { it.id }) { item ->
                        HistoryCard(
                            item = item,
                            onOpenChart = { onOpenChart(item.symbol) },
                            modifier = Modifier.animateItem()
                        )
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun AlertCard(
    alert: PriceAlert,
    livePrice: Double?,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onOpenChart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tvColors = LocalTvColors.current
    val animationsEnabled = rememberAnimationsEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val contentAlpha by animateFloatAsState(
        targetValue = if (alert.isEnabled) 1f else 0.58f,
        animationSpec = if (animationsEnabled) tween(AdmiraltyMotion.TAB_DURATION_MS) else tween(0),
        label = "alertCardAlpha"
    )
    val cardContainer by animateColorAsState(
        targetValue = if (alert.isEnabled) MaterialTheme.colorScheme.surface else tvColors.surfaceShoal,
        animationSpec = if (animationsEnabled) tween(AdmiraltyMotion.TAB_DURATION_MS) else tween(0),
        label = "alertCardBg"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = cardContainer),
        border = BorderStroke(1.dp, tvColors.divider),
        shape = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .pressDetent(interactionSource)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .alpha(contentAlpha)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssetIcon(
                    symbol = alert.symbol,
                    assetClass = alert.assetClass,
                    size = 32.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = alert.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(8.dp))
                val (badgeColor, badgeBg) = if (alert.kind == AlertKind.TRADE_PLAN) {
                    if (alert.side == TradeSide.LONG) tvColors.bullish to tvColors.bullishContainer
                    else tvColors.bearish to tvColors.bearishContainer
                } else {
                    MaterialTheme.colorScheme.primary to tvColors.surfaceShoal
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (alert.kind == AlertKind.TRADE_PLAN) alert.side.label else alert.priceCondition?.label ?: "ALERT",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = if (alert.deliveryMode == DeliveryMode.LOUD_ALARM) Icons.Default.Alarm else Icons.Default.Notifications,
                    contentDescription = alert.deliveryMode.label,
                    tint = if (alert.deliveryMode == DeliveryMode.LOUD_ALARM) tvColors.warningAmber else tvColors.axisText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.weight(1f))
                Switch(checked = alert.isEnabled, onCheckedChange = onToggle)
            }

            if (alert.kind == AlertKind.TRADE_PLAN) {
                Spacer(Modifier.height(8.dp))
                if (alert.stopLossPrice != null && alert.takeProfitPrice != null && livePrice != null) {
                    DepthSoundingProximityBar(
                        slPrice = alert.stopLossPrice,
                        tpPrice = alert.takeProfitPrice,
                        livePrice = livePrice,
                        assetClass = alert.assetClass
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Live ${PriceFormatter.formatPrice(livePrice, alert.assetClass)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        alert.stopLossPrice?.let { sl ->
                            Text(
                                text = "SL ${PriceFormatter.formatPrice(sl, alert.assetClass)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = tvColors.bearish,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        livePrice?.let { lp ->
                            Text(
                                text = "Live ${PriceFormatter.formatPrice(lp, alert.assetClass)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        alert.takeProfitPrice?.let { tp ->
                            Text(
                                text = "TP ${PriceFormatter.formatPrice(tp, alert.assetClass)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = tvColors.bullish,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Target: ${PriceFormatter.formatPrice(alert.targetPrice ?: 0.0, alert.assetClass)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = tvColors.divider.copy(alpha = 0.6f), thickness = 0.75.dp)
            Spacer(Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                val rr = alert.riskRewardRatio()
                if (rr != null) {
                    Text(
                        text = "R:R 1:${String.format(Locale.US, "%.2f", rr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                }
                if (alert.note.isNotBlank()) {
                    Text(
                        text = alert.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = tvColors.axisText,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                IconButton(onClick = onOpenChart) {
                    Icon(
                        Icons.Default.ShowChart,
                        contentDescription = "Open chart",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete alert",
                        tint = tvColors.bearish
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(
    item: AlertHistoryItem,
    onOpenChart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tvColors = LocalTvColors.current
    val (reasonColor, reasonBg) = when (item.reason) {
        TriggerReason.TAKE_PROFIT, TriggerReason.PRICE_ABOVE -> tvColors.bullish to tvColors.bullishContainer
        TriggerReason.STOP_LOSS, TriggerReason.PRICE_BELOW -> tvColors.bearish to tvColors.bearishContainer
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tvColors.divider),
        shape = RoundedCornerShape(10.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(reasonBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.reason.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = reasonColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Hit ${PriceFormatter.formatPrice(item.triggerPrice)} (target ${PriceFormatter.formatPrice(item.targetPrice)})",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = PriceFormatter.formatTimeShort(item.triggeredAtMs, includeDate = true),
                    style = MaterialTheme.typography.labelSmall,
                    color = tvColors.axisText
                )
            }
            IconButton(onClick = onOpenChart) {
                Icon(
                    Icons.Default.ShowChart,
                    contentDescription = "Open chart",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

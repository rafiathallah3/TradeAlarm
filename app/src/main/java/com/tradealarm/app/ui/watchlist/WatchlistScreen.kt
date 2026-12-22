package com.tradealarm.app.ui.watchlist

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.graphicsLayer
import com.tradealarm.app.ui.theme.AdmiraltyMotion
import com.tradealarm.app.ui.theme.pressDetent
import com.tradealarm.app.ui.theme.rememberAnimationsEnabled
import com.tradealarm.app.ui.theme.rememberPriceTickFlashColor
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tradealarm.app.data.local.PopularSymbolsCatalog
import com.tradealarm.app.data.local.SearchCategory
import com.tradealarm.app.model.AlertKind
import com.tradealarm.app.model.AssetClass
import com.tradealarm.app.model.PriceAlert
import com.tradealarm.app.model.Quote
import com.tradealarm.app.model.SymbolSearchResult
import com.tradealarm.app.model.WatchlistItem
import com.tradealarm.app.ui.components.AssetIcon
import com.tradealarm.app.ui.components.assetClassAccentColor
import com.tradealarm.app.ui.components.assetClassIcon
import com.tradealarm.app.ui.theme.LocalTvColors
import com.tradealarm.app.util.PriceFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistScreen(
    watchlist: List<WatchlistItem>,
    liveQuotes: Map<String, Quote>,
    activeAlerts: List<PriceAlert>,
    isMonitorRunning: Boolean,
    onRefresh: suspend () -> Unit,
    onSymbolClick: (WatchlistItem) -> Unit,
    onSearchSymbols: suspend (String) -> List<SymbolSearchResult>,
    onAddSymbol: (SymbolSearchResult) -> Unit
) {
    val tvColors = LocalTvColors.current
    val scope = rememberCoroutineScope()

    var selectedFilter by remember { mutableStateOf<AssetClass?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    var showSearchSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isRefreshing = true
        runCatching { onRefresh() }
        isRefreshing = false
    }

    val filtered = remember(watchlist, selectedFilter) {
        if (selectedFilter == null) watchlist
        else watchlist.filter { it.assetClass == selectedFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Admiralty Chart Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Watchlist",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isMonitorRunning) tvColors.bullishContainer else tvColors.surfaceShoal,
                    border = BorderStroke(
                        1.dp,
                        if (isMonitorRunning) tvColors.bullish.copy(alpha = 0.25f) else tvColors.divider
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val animationsEnabled = rememberAnimationsEnabled()
                        val pulseTransition = rememberInfiniteTransition(label = "liveMonitorPulse")
                        val pulseAlpha by pulseTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = if (isMonitorRunning && animationsEnabled) 0.4f else 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1100, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulseAlpha"
                        )
                        val pulseScale by pulseTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = if (isMonitorRunning && animationsEnabled) 1.25f else 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1100, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulseScale"
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .graphicsLayer {
                                    alpha = pulseAlpha
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                                .clip(CircleShape)
                                .background(if (isMonitorRunning) tvColors.bullish else tvColors.axisText)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isMonitorRunning) {
                                "LIVE MONITOR • ${activeAlerts.size} ARMED"
                            } else {
                                "MONITOR PAUSED • ${activeAlerts.size} ALERTS"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMonitorRunning) tvColors.bullish else tvColors.axisText
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    scope.launch {
                        isRefreshing = true
                        runCatching { onRefresh() }
                        isRefreshing = false
                    }
                }
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh quotes",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            IconButton(onClick = { showSearchSheet = true }) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add symbol",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Asset Class Filter Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedFilter == null,
                onClick = { selectedFilter = null },
                label = { Text("All") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedFilter == null,
                    borderColor = tvColors.divider,
                    selectedBorderColor = MaterialTheme.colorScheme.primary
                )
            )
            listOf(
                AssetClass.CRYPTO,
                AssetClass.US_STOCK,
                AssetClass.IDX_STOCK,
                AssetClass.FOREX_COMMODITY
            ).forEach { category ->
                val isSelected = selectedFilter == category
                val accent = assetClassAccentColor(category)
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedFilter = category },
                    leadingIcon = {
                        Icon(
                            imageVector = assetClassIcon(category),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else accent
                        )
                    },
                    label = { Text(category.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = accent.copy(alpha = 0.28f),
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = tvColors.divider, thickness = 1.dp)

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(filtered, key = { it.symbol }) { item ->
                val live = liveQuotes[item.symbol]
                val price = live?.price ?: item.lastPrice
                val pct = live?.changePercent ?: item.changePercent
                val symbolAlerts = activeAlerts.filter { it.symbol.equals(item.symbol, ignoreCase = true) }
                val primaryTradePlan = symbolAlerts.firstOrNull {
                    it.kind == AlertKind.TRADE_PLAN && it.stopLossPrice != null && it.takeProfitPrice != null
                }

                WatchlistRow(
                    item = item,
                    price = price,
                    changePercent = pct,
                    alertCount = symbolAlerts.size,
                    primaryTradePlan = primaryTradePlan,
                    onClick = { onSymbolClick(item) },
                    modifier = Modifier.animateItem()
                )
                HorizontalDivider(color = tvColors.divider.copy(alpha = 0.7f), thickness = 0.75.dp)
            }
        }
    }

    if (showSearchSheet) {
        val existingSymbols = remember(watchlist) {
            watchlist.map { it.symbol.uppercase() }.toSet()
        }
        SymbolSearchSheet(
            existingSymbols = existingSymbols,
            onDismiss = { showSearchSheet = false },
            onSearch = onSearchSymbols,
            onSelect = { result ->
                onAddSymbol(result)
            }
        )
    }
}

@Composable
private fun WatchlistRow(
    item: WatchlistItem,
    price: Double,
    changePercent: Double,
    alertCount: Int,
    primaryTradePlan: PriceAlert?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tvColors = LocalTvColors.current
    val isPositive = changePercent >= 0.0
    val deltaColor = if (isPositive) tvColors.bullish else tvColors.bearish
    val deltaContainer = if (isPositive) tvColors.bullishContainer else tvColors.bearishContainer
    val interactionSource = remember { MutableInteractionSource() }
    val priceFlashBg by rememberPriceTickFlashColor(
        price = price,
        bullishTint = tvColors.bullishContainer,
        bearishTint = tvColors.bearishContainer
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressDetent(interactionSource)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssetIcon(
                symbol = item.symbol,
                assetClass = item.assetClass,
                size = 40.dp
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (alertCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(tvColors.warningContainer)
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Active alerts",
                                tint = tvColors.warningAmber,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "$alertCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = tvColors.warningAmber
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${item.displayName} • ${item.exchange}",
                    style = MaterialTheme.typography.labelMedium,
                    color = tvColors.axisText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Mini Sparkline
            if (item.sparkline.size >= 2) {
                MiniSparkline(
                    points = item.sparkline,
                    color = deltaColor,
                    modifier = Modifier
                        .width(52.dp)
                        .height(24.dp)
                        .padding(horizontal = 6.dp)
                )
            }

            // Right-aligned Tabular Price & Signed % Pill
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(priceFlashBg)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = PriceFormatter.formatPrice(price, item.assetClass),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(deltaContainer)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = PriceFormatter.formatSignedPercent(changePercent),
                        style = MaterialTheme.typography.labelSmall,
                        color = deltaColor,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Signature Move: Inline Depth-Sounding Proximity Bar for armed TP/SL plans
        if (primaryTradePlan != null && price > 0.0) {
            val sl = primaryTradePlan.stopLossPrice!!
            val tp = primaryTradePlan.takeProfitPrice!!
            Spacer(Modifier.height(10.dp))
            DepthSoundingProximityBar(
                slPrice = sl,
                tpPrice = tp,
                livePrice = price,
                assetClass = item.assetClass
            )
        }
    }
}

@Composable
fun DepthSoundingProximityBar(
    slPrice: Double,
    tpPrice: Double,
    livePrice: Double,
    assetClass: AssetClass,
    modifier: Modifier = Modifier
) {
    val tvColors = LocalTvColors.current
    val low = min(slPrice, tpPrice)
    val high = max(slPrice, tpPrice)
    val targetRatio = if (high > low) ((livePrice - low) / (high - low)).toFloat().coerceIn(0f, 1f) else 0.5f
    val animationsEnabled = rememberAnimationsEnabled()
    val ratio by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = if (animationsEnabled) AdmiraltyMotion.DetentSpring else tween(0),
        label = "depthBeaconRatio"
    )
    val navyColor = MaterialTheme.colorScheme.primary
    val trackBg = tvColors.surfaceShoal
    val slColor = tvColors.bearish
    val tpColor = tvColors.bullish
    val ruleColor = tvColors.divider

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "SL ${PriceFormatter.formatPrice(slPrice, assetClass)}",
                style = MaterialTheme.typography.labelSmall,
                color = slColor
            )
            Text(
                text = "TP ${PriceFormatter.formatPrice(tpPrice, assetClass)}",
                style = MaterialTheme.typography.labelSmall,
                color = tpColor
            )
        }
        Spacer(Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            val centerY = size.height / 2f
            val pad = 6.dp.toPx()
            val trackStart = pad
            val trackEnd = size.width - pad
            val trackWidth = (trackEnd - trackStart).coerceAtLeast(1f)
            val markerX = trackStart + trackWidth * ratio

            // Base shoal track
            drawLine(
                color = trackBg,
                start = Offset(trackStart, centerY),
                end = Offset(trackEnd, centerY),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Calibrated quarter tick marks
            listOf(0.25f, 0.5f, 0.75f).forEach { tick ->
                val tx = trackStart + trackWidth * tick
                drawLine(
                    color = ruleColor,
                    start = Offset(tx, centerY - 4.dp.toPx()),
                    end = Offset(tx, centerY + 4.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // End-cap markers (SL left / TP right)
            drawCircle(color = slColor, radius = 3.dp.toPx(), center = Offset(trackStart, centerY))
            drawCircle(color = tpColor, radius = 3.dp.toPx(), center = Offset(trackEnd, centerY))

            // Live price bearing beacon
            drawCircle(color = navyColor, radius = 5.dp.toPx(), center = Offset(markerX, centerY))
            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = Offset(markerX, centerY))
        }
    }
}

@Composable
private fun MiniSparkline(
    points: List<Double>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.min()
        val maxVal = points.max()
        val span = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val stepX = size.width / (points.size - 1)
        val path = Path()
        points.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - ((v - minVal) / span).toFloat() * size.height
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path = path, color = color, style = Stroke(width = 1.75.dp.toPx(), cap = StrokeCap.Round))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SymbolSearchSheet(
    existingSymbols: Set<String>,
    onDismiss: () -> Unit,
    onSearch: suspend (String) -> List<SymbolSearchResult>,
    onSelect: (SymbolSearchResult) -> Unit
) {
    val tvColors = LocalTvColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SearchCategory.POPULAR) }
    var liveResults by remember { mutableStateOf<List<SymbolSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    val localResults = remember(query, selectedCategory) {
        if (query.isBlank()) {
            PopularSymbolsCatalog.byCategory(selectedCategory)
        } else {
            PopularSymbolsCatalog.searchLocal(query)
        }
    }

    LaunchedEffect(query) {
        if (query.trim().length < 2) {
            liveResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        delay(250)
        isSearching = true
        liveResults = runCatching { onSearch(query) }.getOrDefault(emptyList())
        isSearching = false
    }

    val displayedResults = remember(query, localResults, liveResults) {
        if (query.isBlank()) {
            localResults
        } else {
            (localResults + liveResults).distinctBy { it.symbol.uppercase() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Add Symbols",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDismiss) {
                    Text("Done", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search S&P 500, QQQ, GRAB, SBUX, GOLD, AMD...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (isSearching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true
            )

            if (query.isBlank()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SearchCategory.entries.forEach { category ->
                        val selected = category == selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = category },
                            label = { Text(category.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = tvColors.divider,
                                selectedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (displayedResults.isEmpty() && !isSearching) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching symbols found for \"$query\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tvColors.axisText
                    )
                }
            } else {
                // Consume leftover scroll/fling at list bounds so scrolling the list never drags the bottom sheet off-screen 22/12/2026 15:40
                val blockSheetDragConnection = remember {
                    object : NestedScrollConnection {
                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource
                        ): Offset = available

                        override suspend fun onPostFling(
                            consumed: Velocity,
                            available: Velocity
                        ): Velocity = available
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .height(360.dp)
                        .nestedScroll(blockSheetDragConnection)
                ) {
                    items(displayedResults, key = { it.symbol }) { item ->
                        val isAdded = item.symbol.uppercase() in existingSymbols
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isAdded) { onSelect(item) }
                                .padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssetIcon(
                                symbol = item.symbol,
                                assetClass = item.assetClass,
                                size = 36.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.symbol,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${item.displayName} • ${item.exchange}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tvColors.axisText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (isAdded) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = tvColors.bullishContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Added",
                                            tint = tvColors.bullish,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Added",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tvColors.bullish,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = tvColors.surfaceShoal,
                                    border = BorderStroke(1.dp, tvColors.divider)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Add",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Add",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = tvColors.divider, thickness = 0.75.dp)
                    }
                }
            }
        }
    }
}

package com.tradealarm.app.ui.chart

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tradealarm.app.domain.IndicatorCalculator
import com.tradealarm.app.model.AssetClass
import com.tradealarm.app.model.Candle
import com.tradealarm.app.model.ChartStyle
import com.tradealarm.app.model.PriceAlert
import com.tradealarm.app.ui.theme.LocalTvColors
import com.tradealarm.app.ui.theme.TvAmber
import com.tradealarm.app.ui.theme.TvBlue
import com.tradealarm.app.ui.theme.TvCyan
import com.tradealarm.app.ui.theme.TvPurple
import com.tradealarm.app.util.PriceFormatter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class DraggableLineKind { TP, SL, TARGET }

data class PendingAlertDrag(
    val alertId: Long,
    val kind: DraggableLineKind,
    val label: String,
    val oldPrice: Double,
    val newPrice: Double,
    val entryPrice: Double? = null
)

data class ChartAlertLine(
    val alertId: Long,
    val kind: DraggableLineKind,
    val label: String,
    val price: Double,
    val color: Color,
    val entryPrice: Double? = null
)

data class ChartIndicatorConfig(
    val showVolume: Boolean = true,
    val showEma20: Boolean = true,
    val showEma50: Boolean = false,
    val showSma200: Boolean = false,
    val showBollinger: Boolean = false,
    val showRsi: Boolean = true
)

@Composable
fun EmptyChartLoadingGrid(
    symbol: String,
    timeframeLabel: String,
    showRsi: Boolean,
    modifier: Modifier = Modifier
) {
    val tvColors = LocalTvColors.current
    val density = LocalDensity.current
    val rightAxisWidthPx = with(density) { 70.dp.toPx() }
    val bottomAxisHeightPx = with(density) { 24.dp.toPx() }
    val topPaddingPx = with(density) { 12.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tvColors.chartBackground)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val chartWidth = (size.width - rightAxisWidthPx).coerceAtLeast(1f)
            val usableHeight = (size.height - bottomAxisHeightPx - topPaddingPx).coerceAtLeast(1f)
            val rsiGap = if (showRsi) 10.dp.toPx() else 0f
            val mainHeight = if (showRsi) usableHeight * 0.76f else usableHeight

            val gridRows = 5
            for (i in 0..gridRows) {
                val frac = i.toFloat() / gridRows
                val y = topPaddingPx + frac * mainHeight
                drawLine(
                    color = tvColors.gridLine,
                    start = Offset(0f, y),
                    end = Offset(chartWidth, y),
                    strokeWidth = 1f
                )
            }

            // Vertical divider between chart & right price scale
            drawLine(
                color = tvColors.divider,
                start = Offset(chartWidth, 0f),
                end = Offset(chartWidth, size.height - bottomAxisHeightPx),
                strokeWidth = 1f
            )

            if (showRsi) {
                val rsiTop = topPaddingPx + mainHeight + rsiGap
                drawLine(
                    color = tvColors.divider,
                    start = Offset(0f, rsiTop),
                    end = Offset(chartWidth, rsiTop),
                    strokeWidth = 1f
                )
            }
        }

        Surface(
            modifier = Modifier.align(Alignment.Center),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, tvColors.divider)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Loading $symbol · $timeframeLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun TradingChartCanvas(
    candles: List<Candle>,
    assetClass: AssetClass,
    chartStyle: ChartStyle,
    indicators: ChartIndicatorConfig,
    alerts: List<PriceAlert>,
    livePrice: Double?,
    pendingDragPreview: PendingAlertDrag? = null,
    onAlertDragCompleted: (PendingAlertDrag) -> Unit,
    modifier: Modifier = Modifier
) {
    val tvColors = LocalTvColors.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var visibleCount by remember { mutableFloatStateOf(56f) }
    var scrollFromRight by remember { mutableFloatStateOf(0f) }
    var crosshairIndex by remember { mutableIntStateOf(-1) }

    var draggingLine by remember { mutableStateOf<ChartAlertLine?>(null) }
    var draggingPrice by remember { mutableStateOf<Double?>(null) }

    // Reset viewport when symbol candle list changes size drastically
    LaunchedEffect(candles.firstOrNull()?.timestampMs) {
        scrollFromRight = 0f
        crosshairIndex = -1
    }

    val ema20 = remember(candles, indicators.showEma20) {
        if (indicators.showEma20) IndicatorCalculator.calculateEma(candles, 20) else emptyList()
    }
    val ema50 = remember(candles, indicators.showEma50) {
        if (indicators.showEma50) IndicatorCalculator.calculateEma(candles, 50) else emptyList()
    }
    val sma200 = remember(candles, indicators.showSma200) {
        if (indicators.showSma200) IndicatorCalculator.calculateSma(candles, 200) else emptyList()
    }
    val bollinger = remember(candles, indicators.showBollinger) {
        if (indicators.showBollinger) IndicatorCalculator.calculateBollingerBands(candles, 20, 2.0) else null
    }
    val rsi14 = remember(candles, indicators.showRsi) {
        if (indicators.showRsi) IndicatorCalculator.calculateRsi(candles, 14) else emptyList()
    }

    val alertLines = remember(alerts, tvColors) {
        buildList {
            alerts.filter { it.isEnabled }.forEach { alert ->
                alert.takeProfitPrice?.let { tp ->
                    add(ChartAlertLine(alert.id, DraggableLineKind.TP, "TP", tp, tvColors.bullish, alert.entryPrice))
                }
                alert.stopLossPrice?.let { sl ->
                    add(ChartAlertLine(alert.id, DraggableLineKind.SL, "SL", sl, tvColors.bearish, alert.entryPrice))
                }
                alert.targetPrice?.let { target ->
                    add(ChartAlertLine(alert.id, DraggableLineKind.TARGET, "ALERT", target, tvColors.warningAmber, null))
                }
            }
        }
    }

    val rightAxisWidthPx = with(density) { 70.dp.toPx() }
    val bottomAxisHeightPx = with(density) { 24.dp.toPx() }
    val topPaddingPx = with(density) { 12.dp.toPx() }

    val total = candles.size
    val countInt = visibleCount.roundToInt().coerceIn(15, max(15, min(200, total)))
    val maxScroll = max(0, total - countInt)
    val clampedScroll = scrollFromRight.coerceIn(0f, maxScroll.toFloat())
    val endIdx = (total - clampedScroll.roundToInt()).coerceIn(0, total)
    val startIdx = (endIdx - countInt).coerceAtLeast(0)

    // Compute price range for visible candles
    val visibleCandles = if (endIdx > startIdx) candles.subList(startIdx, endIdx) else emptyList()
    val rawMin = visibleCandles.minOfOrNull { it.low } ?: 0.0
    val rawMax = visibleCandles.maxOfOrNull { it.high } ?: 1.0
    val pad = ((rawMax - rawMin).takeIf { it > 0 } ?: (rawMax * 0.02).coerceAtLeast(0.01)) * 0.10
    val minPrice = rawMin - pad
    val maxPrice = rawMax + pad
    val priceSpan = (maxPrice - minPrice).coerceAtLeast(1e-9)

    val currentCandles by rememberUpdatedState(candles)
    val currentAlertLines by rememberUpdatedState(alertLines)
    val currentMinPrice by rememberUpdatedState(minPrice)
    val currentMaxPrice by rememberUpdatedState(maxPrice)
    val currentPriceSpan by rememberUpdatedState(priceSpan)
    val currentShowRsi by rememberUpdatedState(indicators.showRsi)
    val currentVisibleCandles by rememberUpdatedState(visibleCandles)
    val currentStartIdx by rememberUpdatedState(startIdx)
    val currentOnAlertDragCompleted by rememberUpdatedState(onAlertDragCompleted)
    val leftTagHitWidthPx = with(density) { 88.dp.toPx() }
    val dragSlopPx = with(density) { 8.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(tvColors.chartBackground)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // Never key pointerInput on minPrice/maxPrice—auto-scaling mid-pan cancels the active drag coroutine 22/12/2026 15:09
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downY = down.position.y
                        val downX = down.position.x

                        val chartWidth = (size.width - rightAxisWidthPx).coerceAtLeast(1f)
                        val usableHeight = (size.height - bottomAxisHeightPx - topPaddingPx).coerceAtLeast(1f)
                        val mainHeight = if (currentShowRsi) usableHeight * 0.76f else usableHeight
                        val startMaxPrice = currentMaxPrice
                        val startPriceSpan = currentPriceSpan

                        fun priceToY(p: Double): Float {
                            val ratio = ((startMaxPrice - p) / startPriceSpan).toFloat()
                            return topPaddingPx + ratio * mainHeight
                        }

                        fun yToPrice(y: Float): Double {
                            val ratio = ((y - topPaddingPx) / mainHeight).coerceIn(0f, 1f)
                            return startMaxPrice - ratio * startPriceSpan
                        }

                        // Check if user touched near a TP/SL/ALERT horizontal line
                        val candidateLine = currentAlertLines.minByOrNull { abs(priceToY(it.price) - downY) }
                            ?.takeIf { abs(priceToY(it.price) - downY) < 34f }
                        val touchedLineBadge = candidateLine != null &&
                            (downX <= leftTagHitWidthPx || downX >= chartWidth)

                        var lockedLine: ChartAlertLine? = if (touchedLineBadge) candidateLine else null
                        var latestLinePrice = lockedLine?.price ?: 0.0
                        if (lockedLine != null) {
                            draggingLine = lockedLine
                            draggingPrice = lockedLine.price
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }

                        var lockedPan = false
                        var moved = false
                        var prevX = downX

                        while (true) {
                            val event = awaitPointerEvent()
                            val activePointers = event.changes.filter { it.pressed }
                            if (activePointers.isEmpty()) break

                            if (lockedLine != null) {
                                val change = activePointers.first()
                                if (change.positionChanged()) {
                                    latestLinePrice = yToPrice(change.position.y)
                                    draggingPrice = latestLinePrice
                                    moved = true
                                    change.consume()
                                }
                                continue
                            }

                            if (activePointers.size >= 2) {
                                lockedPan = true
                                val zoom = event.calculateZoom()
                                if (zoom != 1f) {
                                    visibleCount = (visibleCount / zoom).coerceIn(15f, 180f)
                                    moved = true
                                }
                                activePointers.forEach { it.consume() }
                                continue
                            }

                            val change = activePointers.first()
                            val totalDx = change.position.x - downX
                            val totalDy = change.position.y - downY

                            // Disambiguate vertical line drag vs horizontal chart pan
                            if (!lockedPan && candidateLine != null) {
                                if (abs(totalDy) > dragSlopPx && abs(totalDy) > abs(totalDx) * 1.2f) {
                                    lockedLine = candidateLine
                                    latestLinePrice = yToPrice(change.position.y)
                                    draggingLine = candidateLine
                                    draggingPrice = latestLinePrice
                                    moved = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    change.consume()
                                    continue
                                } else if (abs(totalDx) > dragSlopPx) {
                                    lockedPan = true
                                }
                            }

                            val dx = change.position.x - prevX
                            prevX = change.position.x
                            if (abs(dx) > 1.5f) {
                                lockedPan = true
                                moved = true
                                val candlesPerPx = visibleCount / chartWidth
                                scrollFromRight = (scrollFromRight + dx * candlesPerPx)
                                    .coerceIn(0f, max(0f, (currentCandles.size - visibleCount)))
                                crosshairIndex = -1
                                change.consume()
                            }
                        }

                        if (lockedLine != null) {
                            val priceMovedMeaningfully = abs(latestLinePrice - lockedLine.price) > startPriceSpan * 0.002
                            if (priceMovedMeaningfully) {
                                currentOnAlertDragCompleted(
                                    PendingAlertDrag(
                                        alertId = lockedLine.alertId,
                                        kind = lockedLine.kind,
                                        label = lockedLine.label,
                                        oldPrice = lockedLine.price,
                                        newPrice = latestLinePrice,
                                        entryPrice = lockedLine.entryPrice
                                    )
                                )
                            }
                            draggingLine = null
                            draggingPrice = null
                            return@awaitEachGesture
                        }

                        // Simple tap toggles crosshair on tapped candle
                        if (!moved && currentVisibleCandles.isNotEmpty() && downX < chartWidth) {
                            val step = chartWidth / currentVisibleCandles.size
                            val localIdx = (downX / step).toInt().coerceIn(0, currentVisibleCandles.lastIndex)
                            val globalIdx = currentStartIdx + localIdx
                            crosshairIndex = if (crosshairIndex == globalIdx) -1 else globalIdx
                        }
                    }
                }
        ) {
            if (visibleCandles.isEmpty()) return@Canvas

            val chartWidth = (size.width - rightAxisWidthPx).coerceAtLeast(1f)
            val usableHeight = (size.height - bottomAxisHeightPx - topPaddingPx).coerceAtLeast(1f)
            val rsiGap = if (indicators.showRsi) 10.dp.toPx() else 0f
            val mainHeight = if (indicators.showRsi) usableHeight * 0.76f else usableHeight
            val rsiTop = topPaddingPx + mainHeight + rsiGap
            val rsiHeight = if (indicators.showRsi) (usableHeight * 0.24f - rsiGap).coerceAtLeast(20f) else 0f

            fun priceToY(p: Double): Float {
                val ratio = ((maxPrice - p) / priceSpan).toFloat()
                return topPaddingPx + ratio * mainHeight
            }

            val candleStep = chartWidth / visibleCandles.size
            val bodyWidth = (candleStep * 0.66f).coerceIn(2f, 22f)

            val axisPaint = Paint().apply {
                isAntiAlias = true
                color = tvColors.axisText.toArgb()
                textSize = 10.sp.toPx()
                typeface = Typeface.MONOSPACE
            }

            // 1. Grid lines & Right Price Axis
            val gridRows = 5
            for (i in 0..gridRows) {
                val frac = i.toFloat() / gridRows
                val y = topPaddingPx + frac * mainHeight
                val priceAtY = maxPrice - frac * priceSpan
                drawLine(
                    color = tvColors.gridLine,
                    start = Offset(0f, y),
                    end = Offset(chartWidth, y),
                    strokeWidth = 1f
                )
                drawContext.canvas.nativeCanvas.drawText(
                    PriceFormatter.formatPrice(priceAtY, assetClass),
                    chartWidth + 6.dp.toPx(),
                    y + 3.dp.toPx(),
                    axisPaint
                )
            }

            // Vertical divider between chart & right price scale
            drawLine(
                color = tvColors.divider,
                start = Offset(chartWidth, 0f),
                end = Offset(chartWidth, size.height - bottomAxisHeightPx),
                strokeWidth = 1f
            )

            // 2. Volume Histogram (bottom 18% of main chart)
            if (indicators.showVolume) {
                val maxVol = visibleCandles.maxOfOrNull { it.volume }?.coerceAtLeast(1.0) ?: 1.0
                val volMaxHeight = mainHeight * 0.18f
                val volBottom = topPaddingPx + mainHeight
                visibleCandles.forEachIndexed { idx, c ->
                    val xCenter = idx * candleStep + candleStep / 2f
                    val barH = ((c.volume / maxVol) * volMaxHeight).toFloat()
                    val isBull = c.close >= c.open
                    drawRect(
                        color = (if (isBull) tvColors.bullish else tvColors.bearish).copy(alpha = 0.22f),
                        topLeft = Offset(xCenter - bodyWidth / 2f, volBottom - barH),
                        size = Size(bodyWidth, barH)
                    )
                }
            }

            // 3. Bollinger Bands (clipped to main chart pane)
            if (indicators.showBollinger && bollinger != null) {
                clipRect(
                    left = 0f,
                    top = topPaddingPx,
                    right = chartWidth,
                    bottom = topPaddingPx + mainHeight
                ) {
                    drawIndicatorLine(bollinger.upper, startIdx, endIdx, candleStep, ::priceToY, TvCyan.copy(alpha = 0.7f), 1.2.dp.toPx())
                    drawIndicatorLine(bollinger.middle, startIdx, endIdx, candleStep, ::priceToY, TvCyan.copy(alpha = 0.45f), 1.dp.toPx())
                    drawIndicatorLine(bollinger.lower, startIdx, endIdx, candleStep, ::priceToY, TvCyan.copy(alpha = 0.7f), 1.2.dp.toPx())
                }
            }

            // 4. Price Series (Candles / Line / Area)
            when (chartStyle) {
                ChartStyle.CANDLE -> {
                    visibleCandles.forEachIndexed { idx, c ->
                        val xCenter = idx * candleStep + candleStep / 2f
                        val isBull = c.close >= c.open
                        val color = if (isBull) tvColors.bullish else tvColors.bearish
                        val yHigh = priceToY(c.high)
                        val yLow = priceToY(c.low)
                        val yOpen = priceToY(c.open)
                        val yClose = priceToY(c.close)

                        drawLine(
                            color = color,
                            start = Offset(xCenter, yHigh),
                            end = Offset(xCenter, yLow),
                            strokeWidth = 1.2.dp.toPx()
                        )
                        val bodyTop = min(yOpen, yClose)
                        val bodyHeight = max(abs(yClose - yOpen), 1.5f)
                        drawRect(
                            color = color,
                            topLeft = Offset(xCenter - bodyWidth / 2f, bodyTop),
                            size = Size(bodyWidth, bodyHeight)
                        )
                    }
                }
                ChartStyle.LINE, ChartStyle.AREA -> {
                    val linePath = Path()
                    val areaPath = Path()
                    visibleCandles.forEachIndexed { idx, c ->
                        val x = idx * candleStep + candleStep / 2f
                        val y = priceToY(c.close)
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            areaPath.moveTo(x, topPaddingPx + mainHeight)
                            areaPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            areaPath.lineTo(x, y)
                        }
                    }
                    if (chartStyle == ChartStyle.AREA) {
                        val lastX = (visibleCandles.lastIndex) * candleStep + candleStep / 2f
                        areaPath.lineTo(lastX, topPaddingPx + mainHeight)
                        areaPath.close()
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(TvBlue.copy(alpha = 0.35f), Color.Transparent),
                                startY = topPaddingPx,
                                endY = topPaddingPx + mainHeight
                            )
                        )
                    }
                    drawPath(
                        path = linePath,
                        color = TvBlue,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            // 5. Moving Average Overlays (clipped so off-scale MAs never bleed into RSI or outside canvas)
            clipRect(
                left = 0f,
                top = topPaddingPx,
                right = chartWidth,
                bottom = topPaddingPx + mainHeight
            ) {
                if (indicators.showEma20) {
                    drawIndicatorLine(ema20, startIdx, endIdx, candleStep, ::priceToY, TvAmber, 1.4.dp.toPx())
                }
                if (indicators.showEma50) {
                    drawIndicatorLine(ema50, startIdx, endIdx, candleStep, ::priceToY, TvBlue, 1.4.dp.toPx())
                }
                if (indicators.showSma200) {
                    drawIndicatorLine(sma200, startIdx, endIdx, candleStep, ::priceToY, TvPurple, 1.4.dp.toPx())
                }
            }

            // 6. Live Price Dashed Line & Right-Axis Pill
            val currentPrice = livePrice ?: visibleCandles.last().close
            val liveY = priceToY(currentPrice).coerceIn(topPaddingPx, topPaddingPx + mainHeight)
            val isLiveBull = visibleCandles.last().close >= visibleCandles.last().open
            val liveColor = if (isLiveBull) tvColors.bullish else tvColors.bearish

            drawLine(
                color = liveColor.copy(alpha = 0.7f),
                start = Offset(0f, liveY),
                end = Offset(chartWidth, liveY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
            )
            drawAxisBadge(
                text = PriceFormatter.formatPrice(currentPrice, assetClass),
                x = chartWidth + 2.dp.toPx(),
                yCenter = liveY,
                width = rightAxisWidthPx - 4.dp.toPx(),
                bgColor = liveColor
            )

            // 7. Interactive Entry / TP / SL / Alert Horizontal Lines
            alertLines.forEach { line ->
                val isBeingDragged = draggingLine?.alertId == line.alertId && draggingLine?.kind == line.kind
                val isPendingConfirm = pendingDragPreview?.alertId == line.alertId && pendingDragPreview?.kind == line.kind
                val displayPrice = when {
                    isBeingDragged && draggingPrice != null -> draggingPrice!!
                    isPendingConfirm && pendingDragPreview != null -> pendingDragPreview.newPrice
                    else -> line.price
                }
                val isHighlighted = isBeingDragged || isPendingConfirm
                val y = priceToY(displayPrice)
                if (y in topPaddingPx..(topPaddingPx + mainHeight)) {
                    drawLine(
                        color = line.color,
                        start = Offset(0f, y),
                        end = Offset(chartWidth, y),
                        strokeWidth = if (isHighlighted) 2.2.dp.toPx() else 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f))
                    )

                    val pctSuffix = line.entryPrice?.takeIf { it > 0.0 }?.let { entry ->
                        val pct = ((displayPrice - entry) / entry) * 100.0
                        " ${PriceFormatter.formatSignedPercent(pct)}"
                    } ?: ""
                    val leftLabel = "${line.label}$pctSuffix"
                    drawLeftTag(leftLabel, y, line.color, isHighlighted)
                    drawAxisBadge(
                        text = PriceFormatter.formatPrice(displayPrice, assetClass),
                        x = chartWidth + 2.dp.toPx(),
                        yCenter = y,
                        width = rightAxisWidthPx - 4.dp.toPx(),
                        bgColor = line.color
                    )
                }
            }

            // 8. RSI (14) Sub-Pane
            if (indicators.showRsi && rsiHeight > 20f) {
                drawLine(
                    color = tvColors.divider,
                    start = Offset(0f, rsiTop - rsiGap / 2f),
                    end = Offset(size.width, rsiTop - rsiGap / 2f),
                    strokeWidth = 1f
                )
                val y70 = rsiTop + (1f - 0.70f) * rsiHeight
                val y30 = rsiTop + (1f - 0.30f) * rsiHeight
                drawRect(
                    color = TvPurple.copy(alpha = 0.07f),
                    topLeft = Offset(0f, y70),
                    size = Size(chartWidth, y30 - y70)
                )
                drawLine(tvColors.gridLine, Offset(0f, y70), Offset(chartWidth, y70), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                drawLine(tvColors.gridLine, Offset(0f, y30), Offset(chartWidth, y30), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))

                drawContext.canvas.nativeCanvas.drawText("70", chartWidth + 8.dp.toPx(), y70 + 3.dp.toPx(), axisPaint)
                drawContext.canvas.nativeCanvas.drawText("30", chartWidth + 8.dp.toPx(), y30 + 3.dp.toPx(), axisPaint)

                drawIndicatorLine(
                    series = rsi14,
                    startIdx = startIdx,
                    endIdx = endIdx,
                    candleStep = candleStep,
                    valueToY = { v -> rsiTop + ((100.0 - v.coerceIn(0.0, 100.0)) / 100.0).toFloat() * rsiHeight },
                    color = TvPurple,
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            // 9. Bottom Time Axis
            val timeY = size.height - 6.dp.toPx()
            val labelStep = max(1, visibleCandles.size / 4)
            for (i in visibleCandles.indices step labelStep) {
                val x = i * candleStep + candleStep / 2f
                if (x < chartWidth - 40.dp.toPx()) {
                    val label = PriceFormatter.formatTimeShort(visibleCandles[i].timestampMs, includeDate = false)
                    drawContext.canvas.nativeCanvas.drawText(label, x, timeY, axisPaint)
                }
            }

            // 10. Crosshair
            if (crosshairIndex in startIdx until endIdx) {
                val localIdx = crosshairIndex - startIdx
                val c = candles[crosshairIndex]
                val cx = localIdx * candleStep + candleStep / 2f
                val cy = priceToY(c.close)
                drawLine(
                    color = tvColors.axisText.copy(alpha = 0.7f),
                    start = Offset(cx, topPaddingPx),
                    end = Offset(cx, size.height - bottomAxisHeightPx),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )
                drawLine(
                    color = tvColors.axisText.copy(alpha = 0.7f),
                    start = Offset(0f, cy),
                    end = Offset(chartWidth, cy),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )
            }
        }

        // Crosshair OHLCV HUD overlay
        val activeCandle = candles.getOrNull(crosshairIndex)
        if (activeCandle != null) {
            val rsiVal = rsi14.getOrNull(crosshairIndex)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .background(tvColors.surfaceElevated.copy(alpha = 0.92f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = PriceFormatter.formatTimeShort(activeCandle.timestampMs, includeDate = true),
                    style = MaterialTheme.typography.labelSmall,
                    color = tvColors.axisText
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "O ${PriceFormatter.formatPrice(activeCandle.open, assetClass)}  " +
                        "H ${PriceFormatter.formatPrice(activeCandle.high, assetClass)}  " +
                        "L ${PriceFormatter.formatPrice(activeCandle.low, assetClass)}  " +
                        "C ${PriceFormatter.formatPrice(activeCandle.close, assetClass)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (rsiVal != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "RSI ${String.format("%.1f", rsiVal)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TvPurple,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Active Dragging TP/SL Tooltip
        val dragLine = draggingLine
        val dragVal = draggingPrice
        if (dragLine != null && dragVal != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .background(dragLine.color, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Dragging ${dragLine.label}: ${PriceFormatter.formatPrice(dragVal, assetClass)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun DrawScope.drawIndicatorLine(
    series: List<Double?>,
    startIdx: Int,
    endIdx: Int,
    candleStep: Float,
    valueToY: (Double) -> Float,
    color: Color,
    strokeWidth: Float
) {
    if (series.isEmpty()) return
    val path = Path()
    var started = false
    for (globalIdx in startIdx until endIdx) {
        val value = series.getOrNull(globalIdx) ?: continue
        val localIdx = globalIdx - startIdx
        val x = localIdx * candleStep + candleStep / 2f
        val y = valueToY(value)
        if (!started) {
            path.moveTo(x, y)
            started = true
        } else {
            path.lineTo(x, y)
        }
    }
    if (started) {
        drawPath(path = path, color = color, style = Stroke(width = strokeWidth))
    }
}

private fun DrawScope.drawAxisBadge(
    text: String,
    x: Float,
    yCenter: Float,
    width: Float,
    bgColor: Color
) {
    val badgeH = 18.dp.toPx()
    drawRoundRect(
        color = bgColor,
        topLeft = Offset(x, yCenter - badgeH / 2f),
        size = Size(width, badgeH),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )
    val paint = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.WHITE
        textSize = 10.sp.toPx()
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    drawContext.canvas.nativeCanvas.drawText(
        text,
        x + 4.dp.toPx(),
        yCenter + 3.5.dp.toPx(),
        paint
    )
}

private fun DrawScope.drawLeftTag(
    text: String,
    yCenter: Float,
    bgColor: Color,
    highlighted: Boolean
) {
    val paint = Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.WHITE
        textSize = 10.sp.toPx()
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val textW = paint.measureText(text)
    val padH = 6.dp.toPx()
    val badgeH = if (highlighted) 20.dp.toPx() else 17.dp.toPx()
    drawRoundRect(
        color = bgColor.copy(alpha = if (highlighted) 1f else 0.92f),
        topLeft = Offset(6.dp.toPx(), yCenter - badgeH / 2f),
        size = Size(textW + padH * 2, badgeH),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawContext.canvas.nativeCanvas.drawText(
        text,
        6.dp.toPx() + padH,
        yCenter + 3.5.dp.toPx(),
        paint
    )
}

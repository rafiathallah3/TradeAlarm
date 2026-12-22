# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users
Active retail traders across crypto, stocks, and forex monitoring live positions on the go or sleeping through overnight market moves.

## Product Purpose
TradeAlarm lets traders track multi-asset watchlists, inspect technical charts, and set unmissable price, take-profit (TP), and stop-loss (SL) alarms without linking a brokerage account. Success means a trader can check a symbol, drag or set an alert level in seconds, and trust that the alarm will wake them up or interrupt them when price hits.

## Positioning
Unmissable full-screen price/TP/SL alarms paired with interactive draggable chart alert lines, with zero brokerage login or account custody.

## Operating Context
Native Android phone usage throughout the trading day and overnight: quick one-handed watchlist scans, interactive candlestick/line chart inspection with technical indicators (Volume, EMA 20/50, SMA 200, Bollinger Bands, RSI), dragging TP/SL/target lines directly on the chart, managing active alerts and trigger history, and waking up to or dismissing full-screen triggered alarms.

## Capabilities and Constraints
- Android native app built with Kotlin and Jetpack Compose (Material 3).
- Four primary tabs: Watchlist, Chart, Alerts (active + history), and Settings, plus a full-screen `AlarmActivity` for triggered alarms.
- Multi-source market data: Binance (crypto), Yahoo Finance, and Twelve Data (with optional user API key).
- Background foreground-service monitoring (`PriceMonitorService`) with configurable polling interval and delivery modes (full-screen alarm, notification, etc.).
- **Binding constraint:** Light theme is the default and primary design; Dark and System theme options remain available in Settings.
- All existing functional behaviors (live quotes, symbol search/add, interactive chart panning/zooming/dragging alert lines, alert CRUD, foreground monitor lifecycle, alarm dismissal/snooze) must be preserved.

## Brand Commitments
- Name: **TradeAlarm**
- Primary theme: Light theme by default, designed with genuine craft rather than generic dark-mode or AI-slop trading-app tropes.

## Evidence on Hand
- Existing Android codebase under `app/src/main/java/com/tradealarm/app/` with working market data clients, Room database, indicator calculator, alert evaluator, and foreground service.
- No external marketing assets or custom brand logo files beyond the default launcher vector drawables.

## Product Principles
1. **Unmissable reliability over decorative noise:** Alerts, monitor status, and price levels must be immediately legible and trustworthy at a glance.
2. **Direct manipulation on the chart:** Setting and adjusting TP/SL/target levels belongs in the trader's thumb reach without modal friction.
3. **Tabular numeric precision:** Prices, percentages, and trigger deltas must align cleanly and scan effortlessly.
4. **Daylight-first clarity:** Light theme is the primary, thoughtfully crafted experience, not an inverted afterthought.

<div align="center">

<a href="https://github.com/rafiathallah3/TradeAlarm/releases/latest">
  <img src="docs/assets/cover.png" alt="TradeAlarm light-theme Android app cover showing Watchlist, Interactive Candlestick Chart with draggable TP/SL lines, and Full-Screen Alarm" width="100%" />
</a>

<br />
<br />

**Native Android price, take-profit, and stop-loss alarms that wake you through the lock screen.**

<br />

<p>
  <a href="https://github.com/rafiathallah3/TradeAlarm/releases/latest"><img src="https://img.shields.io/badge/release-v1.0.0-102A43?style=for-the-badge" alt="Release v1.0.0" /></a>
  <a href="https://github.com/rafiathallah3/TradeAlarm/releases/latest"><img src="https://img.shields.io/badge/APK-13%20MB-0D7A66?style=for-the-badge" alt="Release APK 13 MB" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-B85D00?style=for-the-badge" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-102A43?style=for-the-badge" alt="Kotlin and Jetpack Compose" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-52626E?style=for-the-badge" alt="MIT License" /></a>
</p>

<p>
  <a href="#download-and-install">Download APK</a> &nbsp;&middot;&nbsp;
  <a href="#why-it-is-faster">Why it is faster</a> &nbsp;&middot;&nbsp;
  <a href="#features">Features</a> &nbsp;&middot;&nbsp;
  <a href="#supported-markets-and-data-sources">Markets</a> &nbsp;&middot;&nbsp;
  <a href="#android-permissions">Permissions</a> &nbsp;&middot;&nbsp;
  <a href="#build-from-source">Build</a>
</p>

</div>

---

TradeAlarm is a native Android app for tracking crypto, US stocks, Indonesian (IDX) stocks, and forex without linking a brokerage account. Open a chart, drag a take-profit or stop-loss line to your target price, and leave the monitor running in the background. When price crosses your level, TradeAlarm launches a full-screen alarm over the lock screen with looping sound and vibration until you dismiss it, snooze for 5 minutes, or jump straight to the chart.

The interface uses a daylight-first light theme (warm chart paper, hairline dividers, and tabular numerals so prices line up cleanly in a glance). Dark mode and system-follow theme options are available in Settings.

## Why it is faster

Most mobile trading alert apps evaluate conditions on a remote server, queue a push message through Firebase Cloud Messaging, and drop a silent or easily missed banner into your notification shade. TradeAlarm keeps the price feed, condition evaluator, and alarm trigger directly on your phone.

- **Direct on-device WebSocket for crypto:** `PriceMonitorService` opens a live Binance `@miniTicker` WebSocket (`wss://stream.binance.com:9443`) straight from the device with exponential-backoff reconnect. Every tick evaluates locally inside `AlertEvaluator` with zero cloud-relay hop.
- **Local full-screen alarm wake-up:** The moment a level crosses, `AlertNotifier` starts `AlarmActivity` with `USE_FULL_SCREEN_INTENT`, `showWhenLocked`, and `turnScreenOn`. It does not wait on FCM delivery windows or Doze push throttling.
- **Native Kotlin and Compose Canvas rendering:** `TradingChartCanvas` draws candlesticks, volume, indicators, and drag handles directly on the Android canvas. There is no embedded WebView, browser engine, or cross-platform JavaScript bridge, keeping the release APK at 13 MB (measured before R8 shrinking).

| Capability | TradeAlarm | TradingView Mobile | Brokerage Apps | Telegram / Webhook Bots |
| :--- | :--- | :--- | :--- | :--- |
| Crypto price path | Direct Binance WebSocket on device | Cloud alert server | Broker server | Third-party webhook + Telegram server |
| Alert trigger path | Local evaluation -> instant full-screen intent | Server -> FCM/APNs push notification | Server -> FCM/APNs push notification | Webhook -> bot server -> chat notification |
| Overnight wake-up | Full-screen lock-screen alarm + looping audio + 5m snooze | Standard push sound (easy to sleep through) | Standard push or email | Chat message ping |
| Editing TP / SL levels | Drag dashed TP/SL lines directly on native Canvas | Chart alert modal / paid tiers for multiple alerts | Order-ticket screens per position | Text commands or web dashboard |
| Brokerage login | None required | Account required (alert limits on free tier) | Full brokerage login and custody | Bot token + exchange/webhook setup |
| Footprint | 13 MB native Kotlin APK | Heavy hybrid/chart bundle | Large full-brokerage app | Requires separate charting app |

*Note on non-crypto markets:* US stocks, IDX (`.JK`), and forex quotes poll Yahoo Finance (with optional Twelve Data fallback) on a configurable 10s, 15s, 30s, or 60s foreground-service interval. If you pause the live foreground monitor in Settings, `PriceCheckWorker` falls back to a 15-minute `WorkManager` check.

## Download and install

Grab the latest prebuilt APK from the [GitHub Releases](https://github.com/rafiathallah3/TradeAlarm/releases/latest) page.

> **[Download TradeAlarm v1.0.0 APK](https://github.com/rafiathallah3/TradeAlarm/releases/latest)** &nbsp;(Android 8.0+ / API 26+, 13 MB)

1. Download `TradeAlarm-v1.0.0.apk` from the latest GitHub Release onto your Android phone.
2. Tap the APK file and enable **Install unknown apps** for your browser or file manager if Android prompts you.
3. Open TradeAlarm and grant notification permission (Android 13+) and full-screen alarm intent access (Android 14+).
4. For overnight alerts, open **Settings -> Battery -> Unrestricted** for TradeAlarm so OEM background killers do not suspend `PriceMonitorService`.

## Features

- **Watchlist with inline TP/SL proximity:** Filter across All, Crypto, US Stocks, IDX, and Forex. Any symbol with an active trade plan displays a calibrated proximity bar showing current price bearing between Stop-Loss and Take-Profit.
- **Interactive candlestick and line charts:** Pan, pinch-zoom, switch timeframes, and toggle Volume, EMA 20, EMA 50, SMA 200, Bollinger Bands, and RSI (14). Drag TP, SL, or price-target lines with your thumb and confirm the new price without opening a form.
- **OCO trade plans and price alerts:** Create paired Long/Short Take-Profit and Stop-Loss plans with automatic risk-to-reward calculation and One-Cancels-Other behavior, or set single crossing-above / crossing-below alerts with repeat mode.
- **Full-screen alarm and history:** Choose between Loud Alarm (`AlarmActivity` over the lock screen) and Standard Notification per alert. Review every triggered alert in the Alerts history tab.
- **Boot persistence:** `BootCompletedReceiver` restarts the monitor automatically after a phone reboot when active alerts exist.

## Supported markets and data sources

| Market | Data Source | Update Mode | API Key Required |
| :--- | :--- | :--- | :--- |
| Crypto (`BTCUSDT`, `ETHUSDT`, `SOLUSDT`, and Binance USDT spot pairs) | Binance API + WebSocket (`@miniTicker`) | Real-time WebSocket stream | No |
| US Stocks (`AAPL`, `NVDA`, `TSLA`, etc.) | Yahoo Finance | Foreground poller (10s to 60s) | No |
| Indonesian Stocks (`BBCA.JK`, `BBRI.JK`, etc.) | Yahoo Finance | Foreground poller (10s to 60s) | No |
| Forex and fallback quotes | Yahoo Finance / Twelve Data | Foreground poller (10s to 60s) | Optional Twelve Data key in Settings |

## Android permissions

TradeAlarm requests only the permissions required to fetch market prices and fire local alarms reliably.

| Permission | Why TradeAlarm uses it |
| :--- | :--- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Connect to Binance WebSocket/REST, Yahoo Finance, and Twelve Data. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Keep `PriceMonitorService` running live price checks in the background. |
| `POST_NOTIFICATIONS` | Display the persistent monitor status bar and standard alert notifications. |
| `USE_FULL_SCREEN_INTENT` | Open `AlarmActivity` over the lock screen when a Loud Alarm triggers. |
| `WAKE_LOCK`, `VIBRATE` | Wake the screen and vibrate while a triggered alarm rings. |
| `RECEIVE_BOOT_COMPLETED` | Resume alert monitoring after the device restarts. |

## Build from source

Requirements: Android SDK (API 35) and JDK 17 or JDK 21.

```bash
git clone https://github.com/rafiathallah3/TradeAlarm.git
cd TradeAlarm

# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Run unit tests
./gradlew testDebugUnitTest
```

If your system default Java is newer than JDK 21, pass your JDK path directly to Gradle:

```bash
./gradlew -Dorg.gradle.java.home=/path/to/jdk-21 assembleRelease
```

## License

TradeAlarm is released under the [MIT License](LICENSE).

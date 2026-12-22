# Design System — TradeAlarm (Admiralty Chart)

## Visual World
**Admiralty Chart** — a daylight-first hydrographic chart operating surface for native Android (Jetpack Compose / Material 3). It refuses both the dark-mode TradingView clone (`#131722` + neon accents) and generic white/blue SaaS light templates in favor of warm sunlit chart-paper grounds, pale-shoal tonal surfaces, deep Admiralty navy structural accents, crisp 1dp hairline rules, and strict tabular numerals.

- **Mode:** Operate (Material 3 navigation and controls; the world contributes palette, typography, density, and one signature move).
- **Default Theme:** Light (`ThemeMode.LIGHT`); Dark (`Night Watch`) and System remain available in Settings.

## Color Tokens (`ui/theme/Color.kt`, `ui/theme/Theme.kt`)

### Daylight Primary (Default)
| Role | Token | Hex | Usage |
| :--- | :--- | :--- | :--- |
| Ground | `ChartPaperBackground` | `#F5F3EC` | Screen background, chart canvas, status bar |
| Elevated Surface | `ChartPaperElevated` | `#FAF9F5` | Watchlist rows, alert/settings cards, bottom nav |
| Tonal Container | `ChartShoalSurface` | `#E9EFEF` | Ticker monograms, nav indicator, paused cards, track bg |
| Primary Ink / Action | `AdmiraltyNavy` | `#102A43` | Selected chips, primary buttons, nav active state, live beacon |
| Body Ink | `ChartInkPrimary` | `#14212B` | Primary text & prices |
| Secondary Ink | `ChartInkSecondary` | `#52626E` | Exchange metadata, axis labels, hints |
| Hairline Rule | `ChartHairline` | `#D4D8D5` | 1dp borders, row dividers, nav bar top rule |
| Bullish / TP / Live | `FathomTeal` / `FathomTealSoft` | `#0D7A66` / `#DDF1EC` | Positive delta, Take-Profit, live monitor pill |
| Bearish / SL | `BuoyVermilion` / `BuoyVermilionSoft` | `#C9352B` / `#FCE6E4` | Negative delta, Stop-Loss, destructive actions |
| Loud Alarm | `BeaconAmber` / `BeaconAmberSoft` | `#B85D00` / `#FAECDC` | Armed loud alarm badges, test alarm action |

### Night Watch (Secondary Dark Option)
- Background `#0F171E`, Surface `#17232E`, Shoal Variant `#213140`, Divider `#273949`, Navy Accent `#6BA6FF`, Bullish `#2CC4A6`, Bearish `#F2645A`, Amber `#F5A623`.

## Typography (`ui/theme/Type.kt`)
- Native Android `FontFamily.SansSerif` (Roboto) mapped to Material 3 roles (`displaySmall`, `headlineMedium`, `titleLarge`, `titleMedium`, `bodyLarge`, `bodyMedium`, `labelLarge`, `labelMedium`, `labelSmall`).
- Strict tabular numerals (`fontFeatureSettings = "tnum"`) on all display, headline, titleMedium, bodyMedium, and label roles so prices, percentages, and trigger targets align vertically without jitter.

## Signature Move
**Depth-Sounding Proximity Bar** (`DepthSoundingProximityBar` in `WatchlistScreen.kt`, shared with `AlertsScreen.kt`):
- A calibrated horizontal track with quarter-tick hairlines, red SL and teal TP end-caps, and a live Admiralty Navy beacon dot showing exact price bearing between Stop-Loss and Take-Profit.
- Appears inline on Watchlist rows that have an armed TP/SL trade plan and inside active `AlertCard`s.

## Component & Layout Rules
- **Flat hairline elevation:** Cards and rows use `0.dp` shadow elevation with `BorderStroke(1.dp, tvColors.divider)` instead of muddy drop shadows.
- **Active vs. paused contrast:** Disabled alerts shift to `tvColors.surfaceShoal` at `0.58f` content alpha so armed alerts dominate at a glance.
- **Touch targets:** All interactive icon buttons and primary actions meet Android's `48dp` minimum touch target.
- **Cold-start parity:** `res/values/themes.xml` uses `Theme.Material.Light.NoActionBar` with `#F5F3EC` window/status-bar background and `windowLightStatusBar = true`.

package com.tradealarm.app.ui.theme

import androidx.compose.ui.graphics.Color

// Admiralty Chart — Daylight Primary Palette
val ChartPaperBackground = Color(0xFFF5F3EC)     // Sunlit hydrographic chart paper
val ChartPaperElevated = Color(0xFFFAF9F5)       // Crisp lifted card / nav surface
val ChartShoalSurface = Color(0xFFE9EFEF)        // Pale shoal-water tonal container
val ChartHairline = Color(0xFFD4D8D5)            // Crisp 1dp chart-grid rule
val AdmiraltyNavy = Color(0xFF102A43)            // Primary structural ink & active accent
val AdmiraltyNavyMuted = Color(0xFF334E68)       // Secondary structural ink
val ChartInkPrimary = Color(0xFF14212B)          // High-contrast body ink (>= 12:1 on paper)
val ChartInkSecondary = Color(0xFF52626E)        // Muted metadata ink (>= 5.4:1 on paper)

// Admiralty Semantic Signals (Daylight calibrated for >= 4.5:1 legibility)
val FathomTeal = Color(0xFF0D7A66)               // Bullish / Take-Profit / Live Monitor
val FathomTealSoft = Color(0xFFDDF1EC)           // Bullish tonal wash
val BuoyVermilion = Color(0xFFC9352B)            // Bearish / Stop-Loss
val BuoyVermilionSoft = Color(0xFFFCE6E4)        // Bearish tonal wash
val BeaconAmber = Color(0xFFB85D00)              // Armed Loud Alarm / Warning
val BeaconAmberSoft = Color(0xFFFAECDC)          // Amber tonal wash

// Admiralty Night Watch — Cohesive Dark Palette (Secondary option in Settings)
val NightWatchBackground = Color(0xFF0F171E)
val NightWatchSurface = Color(0xFF17232E)
val NightWatchSurfaceVariant = Color(0xFF213140)
val NightWatchDivider = Color(0xFF273949)
val NightWatchTextPrimary = Color(0xFFE8EDF2)
val NightWatchTextSecondary = Color(0xFF8DA2B5)
val NightWatchNavyAccent = Color(0xFF6BA6FF)
val NightWatchBullish = Color(0xFF2CC4A6)
val NightWatchBearish = Color(0xFFF2645A)
val NightWatchAmber = Color(0xFFF5A623)

// Legacy aliases preserved for compatibility with existing canvas/indicator references
val TvDarkBackground = NightWatchBackground
val TvDarkSurface = NightWatchSurface
val TvDarkSurfaceVariant = NightWatchSurfaceVariant
val TvDarkDivider = NightWatchDivider
val TvDarkTextPrimary = NightWatchTextPrimary
val TvDarkTextSecondary = NightWatchTextSecondary

val TvLightBackground = ChartPaperBackground
val TvLightSurface = ChartPaperElevated
val TvLightSurfaceVariant = ChartShoalSurface
val TvLightDivider = ChartHairline
val TvLightTextPrimary = ChartInkPrimary
val TvLightTextSecondary = ChartInkSecondary

val TvBullish = FathomTeal
val TvBearish = BuoyVermilion
val TvBlue = AdmiraltyNavy
val TvAmber = BeaconAmber
val TvPurple = Color(0xFF6B4E9B)
val TvCyan = Color(0xFF0E7C94)

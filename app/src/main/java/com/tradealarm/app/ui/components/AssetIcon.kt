package com.tradealarm.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.tradealarm.app.model.AssetClass
import com.tradealarm.app.ui.theme.LocalTvColors

fun assetClassIcon(assetClass: AssetClass): ImageVector = when (assetClass) {
    AssetClass.CRYPTO -> Icons.Default.CurrencyBitcoin
    AssetClass.US_STOCK -> Icons.AutoMirrored.Filled.ShowChart
    AssetClass.IDX_STOCK -> Icons.Default.AccountBalance
    AssetClass.FOREX_COMMODITY -> Icons.Default.CurrencyExchange
    AssetClass.INDEX -> Icons.Default.Public
}

fun assetClassAccentColor(assetClass: AssetClass): Color = when (assetClass) {
    AssetClass.CRYPTO -> Color(0xFFD97706)          // Warm amber-gold
    AssetClass.US_STOCK -> Color(0xFF1D4ED8)        // Crisp maritime cobalt
    AssetClass.IDX_STOCK -> Color(0xFF0D7A66)       // Fathom teal
    AssetClass.FOREX_COMMODITY -> Color(0xFFB45309) // Burnished brass
    AssetClass.INDEX -> Color(0xFF4338CA)           // Deep indigo
}

private fun resolveLogoUrl(symbol: String, assetClass: AssetClass): String? {
    val upper = symbol.trim().uppercase()
    return when (assetClass) {
        AssetClass.CRYPTO -> {
            val base = upper
                .removeSuffix("USDT")
                .removeSuffix("USDC")
                .removeSuffix("BUSD")
                .removeSuffix("-USD")
                .removeSuffix("/USD")
                .removeSuffix("USD")
                .lowercase()
            if (base.isNotEmpty()) {
                "https://assets.coincap.io/assets/icons/${base}@2x.png"
            } else null
        }
        AssetClass.US_STOCK -> {
            val clean = upper.substringBefore(".").replace("[^A-Z0-9-]".toRegex(), "")
            if (clean.isNotEmpty()) {
                "https://assets.parqet.com/logos/symbol/$clean?format=png"
            } else null
        }
        AssetClass.IDX_STOCK -> {
            val clean = upper.replace("[^A-Z0-9.]".toRegex(), "")
            if (clean.isNotEmpty()) {
                "https://assets.parqet.com/logos/symbol/$clean?format=png"
            } else null
        }
        AssetClass.FOREX_COMMODITY, AssetClass.INDEX -> null
    }
}

private data class CommodityVisual(
    val icon: ImageVector,
    val accent: Color,
    val tag: String
)

private fun resolveFallbackVisual(symbol: String, assetClass: AssetClass): CommodityVisual {
    val upper = symbol.trim().uppercase()
    return when {
        upper.startsWith("GC") || upper.contains("XAU") || upper.contains("GOLD") ->
            CommodityVisual(Icons.Default.Diamond, Color(0xFFC88A1E), "AU")
        upper.startsWith("SI") || upper.contains("XAG") || upper.contains("SILVER") ->
            CommodityVisual(Icons.Default.Diamond, Color(0xFF64748B), "AG")
        upper.startsWith("CL") || upper.startsWith("BZ") || upper.contains("OIL") ->
            CommodityVisual(Icons.Default.WaterDrop, Color(0xFF334155), "OIL")
        upper.startsWith("NG") ->
            CommodityVisual(Icons.Default.LocalFireDepartment, Color(0xFFD97706), "GAS")
        assetClass == AssetClass.FOREX_COMMODITY -> {
            val tag = upper.replace("=X", "").replace("=F", "").take(3)
            CommodityVisual(Icons.Default.CurrencyExchange, assetClassAccentColor(assetClass), tag)
        }
        assetClass == AssetClass.INDEX -> {
            val tag = upper.removePrefix("^").replace("=F", "").take(3)
            CommodityVisual(Icons.Default.Public, assetClassAccentColor(assetClass), tag)
        }
        else -> {
            val tag = upper
                .removeSuffix("USDT")
                .removeSuffix(".JK")
                .removePrefix("^")
                .take(3)
            CommodityVisual(assetClassIcon(assetClass), assetClassAccentColor(assetClass), tag)
        }
    }
}

@Composable
fun AssetIcon(
    symbol: String,
    assetClass: AssetClass,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val tvColors = LocalTvColors.current
    val context = LocalContext.current
    val logoUrl = remember(symbol, assetClass) { resolveLogoUrl(symbol, assetClass) }
    val shape = RoundedCornerShape(if (size >= 36.dp) 10.dp else 8.dp)

    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, tvColors.divider)
    ) {
        if (logoUrl != null) {
            SubcomposeAsyncImage(
                model = remember(logoUrl) {
                    ImageRequest.Builder(context)
                        .data(logoUrl)
                        .crossfade(true)
                        .build()
                },
                contentDescription = "$symbol icon",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (size >= 36.dp) 5.dp else 3.dp)
                    .clip(RoundedCornerShape(6.dp)),
                loading = {
                    AssetFallbackBadge(symbol = symbol, assetClass = assetClass, size = size)
                },
                error = {
                    AssetFallbackBadge(symbol = symbol, assetClass = assetClass, size = size)
                }
            )
        } else {
            AssetFallbackBadge(symbol = symbol, assetClass = assetClass, size = size)
        }
    }
}

@Composable
private fun AssetFallbackBadge(
    symbol: String,
    assetClass: AssetClass,
    size: Dp
) {
    val visual = remember(symbol, assetClass) { resolveFallbackVisual(symbol, assetClass) }
    val compact = size < 32.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(visual.accent.copy(alpha = 0.11f)),
        contentAlignment = Alignment.Center
    ) {
        if (compact) {
            Icon(
                imageVector = visual.icon,
                contentDescription = null,
                tint = visual.accent,
                modifier = Modifier.size(size * 0.56f)
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = null,
                    tint = visual.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = visual.tag,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = visual.accent,
                    maxLines = 1
                )
            }
        }
    }
}

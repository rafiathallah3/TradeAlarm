package com.tradealarm.app.ui.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tradealarm.app.MainActivity
import com.tradealarm.app.TradeAlarmApplication
import com.tradealarm.app.data.local.UserPreferences
import com.tradealarm.app.model.TriggerReason
import com.tradealarm.app.service.AlarmSoundPlayer
import com.tradealarm.app.service.AlertNotifier
import com.tradealarm.app.ui.theme.LocalTvColors
import com.tradealarm.app.ui.theme.TradeAlarmTheme
import com.tradealarm.app.util.PriceFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val alertId = intent.getLongExtra(AlertNotifier.EXTRA_ALERT_ID, -1L)
        val symbol = intent.getStringExtra(AlertNotifier.EXTRA_SYMBOL) ?: "MARKET"
        val displayName = intent.getStringExtra(AlertNotifier.EXTRA_DISPLAY_NAME) ?: ""
        val reasonName = intent.getStringExtra(AlertNotifier.EXTRA_REASON) ?: TriggerReason.TAKE_PROFIT.name
        val reason = runCatching { TriggerReason.valueOf(reasonName) }.getOrDefault(TriggerReason.TAKE_PROFIT)
        val triggerPrice = intent.getDoubleExtra(AlertNotifier.EXTRA_TRIGGER_PRICE, 0.0)
        val targetPrice = intent.getDoubleExtra(AlertNotifier.EXTRA_TARGET_PRICE, 0.0)
        val note = intent.getStringExtra(AlertNotifier.EXTRA_NOTE) ?: ""
        val notifId = intent.getIntExtra(AlertNotifier.EXTRA_NOTIFICATION_ID, -1)
        val app = application as TradeAlarmApplication

        setContent {
            val prefs by app.container.preferencesRepository.preferencesFlow
                .collectAsState(initial = UserPreferences())

            TradeAlarmTheme(themeMode = prefs.themeMode) {
                AlarmFullScreenUi(
                    symbol = symbol,
                    displayName = displayName,
                    reason = reason,
                    triggerPrice = triggerPrice,
                    targetPrice = targetPrice,
                    note = note,
                    onDismiss = {
                        AlarmSoundPlayer.stop()
                        AlertNotifier.cancelNotification(this, notifId)
                        finish()
                    },
                    onSnooze = {
                        AlarmSoundPlayer.stop()
                        AlertNotifier.cancelNotification(this, notifId)
                        if (alertId > 0) {
                            CoroutineScope(Dispatchers.IO).launch {
                                app.container.alertRepository.snoozeAlert(alertId)
                            }
                        }
                        finish()
                    },
                    onOpenChart = {
                        AlarmSoundPlayer.stop()
                        AlertNotifier.cancelNotification(this, notifId)
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(AlertNotifier.EXTRA_SYMBOL, symbol)
                            }
                        )
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        AlarmSoundPlayer.stop()
        super.onDestroy()
    }
}

@Composable
private fun AlarmFullScreenUi(
    symbol: String,
    displayName: String,
    reason: TriggerReason,
    triggerPrice: Double,
    targetPrice: Double,
    note: String,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
    onOpenChart: () -> Unit
) {
    val tvColors = LocalTvColors.current
    val isBullish = reason == TriggerReason.TAKE_PROFIT || reason == TriggerReason.PRICE_ABOVE
    val accent = if (isBullish) tvColors.bullish else tvColors.bearish
    val accentContainer = if (isBullish) tvColors.bullishContainer else tvColors.bearishContainer

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val animationsEnabled = rememberAnimationsEnabled()
        val beaconTransition = rememberInfiniteTransition(label = "alarmBeacon")
        val ring1 by beaconTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ring1"
        )
        val ring2 = (ring1 + 0.5f) % 1f

        Box(
            modifier = Modifier.size(140.dp),
            contentAlignment = Alignment.Center
        ) {
            if (animationsEnabled) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val minR = 42.dp.toPx()
                    val maxR = size.minDimension / 2f
                    listOf(ring1, ring2).forEach { phase ->
                        val radius = minR + (maxR - minR) * phase
                        val alpha = (1f - phase) * 0.45f
                        drawCircle(
                            color = accent.copy(alpha = alpha),
                            radius = radius,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(accentContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Alarm,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(accent)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = reason.label.uppercase(),
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                letterSpacing = 0.8.sp
            )
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = symbol,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (displayName.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = tvColors.axisText
            )
        }

        Spacer(Modifier.height(24.dp))

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, tvColors.divider),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(vertical = 20.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = PriceFormatter.formatPrice(triggerPrice),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp),
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Target: ${PriceFormatter.formatPrice(targetPrice)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (note.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = tvColors.axisText
                    )
                }
            }
        }

        Spacer(Modifier.height(36.dp))

        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("DISMISS ALARM", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onSnooze,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, tvColors.divider),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Snooze 5m", color = MaterialTheme.colorScheme.onBackground)
            }
            Button(
                onClick = onOpenChart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("Open Chart")
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AmberUsage
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldGood
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.SleepVioletGlow
import com.example.ui.theme.TealCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DailySleepSummary
import com.example.util.JalaliCalendar

@Composable
fun DailySummaryHeroCard(
    summary: DailySleepSummary,
    sleepGoalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val score = summary.regularityScore ?: 0
    val animatedScoreSweep by animateFloatAsState(
        targetValue = (score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650),
        label = "scoreSweep"
    )
    val goalProgress by animateFloatAsState(
        targetValue = if (sleepGoalMinutes > 0) {
            (summary.totalSleepMinutes.toFloat() / sleepGoalMinutes.toFloat()).coerceIn(0f, 1f)
        } else 0f,
        animationSpec = tween(durationMillis = 650),
        label = "goalProgress"
    )

    val scoreColor = when {
        summary.regularityScore == null -> TextSecondary
        score >= 85 -> EmeraldGood
        score >= 70 -> TealCyan
        score >= 50 -> AmberUsage
        else -> SleepVioletGlow
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = DeepNavySurface,
        tonalElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NavyOutline.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
        ) {
            // Atmospheric night sky background banner
            Image(
                painter = painterResource(id = R.drawable.img_night_banner_1797436751781),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.32f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MidnightNavy.copy(alpha = 0.55f),
                                DeepNavySurface.copy(alpha = 0.90f),
                                DeepNavySurface.copy(alpha = 0.97f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مجموع خواب مفید",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (summary.totalSleepMinutes > 0L) {
                                JalaliCalendar.formatDurationFa(summary.totalSleepMinutes)
                            } else {
                                "هنوز ثبت نشده"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (summary.napMinutes > 0L) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "شبانه ${JalaliCalendar.formatDurationShortFa(summary.nightSleepMinutes)} • چرت ${JalaliCalendar.formatDurationShortFa(summary.napMinutes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TealCyan
                            )
                        }
                    }

                    // Circular Regularity Score Gauge
                    Box(
                        modifier = Modifier.size(94.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 8.dp.toPx()
                            drawArc(
                                color = NavyOutline.copy(alpha = 0.45f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            if (summary.regularityScore != null) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(SleepIndigo, TealCyan, scoreColor, SleepIndigo)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedScoreSweep,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = summary.regularityScore?.let { JalaliCalendar.formatIntFa(it) } ?: "—",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "از ۱۰۰",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "امتیاز نظم خواب: ${summary.scoreLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = scoreColor
                    )
                    Text(
                        text = "هدف روزانه: ${JalaliCalendar.formatDurationFa(sleepGoalMinutes.toLong())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { goalProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = SleepVioletGlow,
                    trackColor = ElevatedNavy,
                    strokeCap = StrokeCap.Round
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BedWakePill(
                        icon = Icons.Rounded.Bedtime,
                        iconTint = SleepVioletGlow,
                        label = "ساعت خوابیدن",
                        value = summary.bedtimeMillis?.let { JalaliCalendar.formatTimeFa(it) } ?: "--:--",
                        modifier = Modifier.weight(1f)
                    )
                    BedWakePill(
                        icon = Icons.Rounded.WbSunny,
                        iconTint = TealCyan,
                        label = "ساعت بیداری",
                        value = summary.wakeUpMillis?.let { JalaliCalendar.formatTimeFa(it) } ?: "--:--",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BedWakePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ElevatedNavy.copy(alpha = 0.85f))
            .border(1.dp, NavyOutline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

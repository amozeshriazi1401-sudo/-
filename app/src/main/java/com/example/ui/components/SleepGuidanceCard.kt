package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KingBed
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberUsage
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldGood
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NavyContainerHigh
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.SleepIndigoContainer
import com.example.ui.theme.SleepVioletGlow
import com.example.ui.theme.TealCyan
import com.example.ui.theme.TealDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.JalaliCalendar
import com.example.util.SleepGuidancePlan

@Composable
fun SleepGuidanceCard(
    guidance: SleepGuidancePlan,
    onEditSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCycles by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = DeepNavySurface,
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            SleepIndigoContainer.copy(alpha = 0.42f),
                            DeepNavySurface,
                            TealDeep.copy(alpha = 0.28f)
                        )
                    )
                )
                .border(1.dp, SleepIndigo.copy(alpha = 0.48f), RoundedCornerShape(26.dp))
                .padding(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SleepIndigo.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = SleepVioletGlow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "راهنمای خواب امشب",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "هدف: ${guidance.targetBedtimeFa} تا ${guidance.targetWakeFa} (${JalaliCalendar.formatDurationShortFa(guidance.targetDurationMinutes.toLong())})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealCyan
                        )
                    }
                }

                IconButton(
                    onClick = onEditSchedule,
                    modifier = Modifier.testTag("edit_sleep_schedule_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "ویرایش ساعت خواب هدف",
                        tint = SleepVioletGlow,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3-Step Wind-down Schedule
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WindDownStepTile(
                    icon = Icons.Rounded.KingBed,
                    accent = SleepVioletGlow,
                    timeText = guidance.goToBedTimeFa,
                    title = "رفتن به رختخواب",
                    subtitle = "آرامش قبل خواب",
                    modifier = Modifier.weight(1f)
                )
                WindDownStepTile(
                    icon = Icons.Rounded.PhonelinkErase,
                    accent = AmberUsage,
                    timeText = guidance.putPhoneDownTimeFa,
                    title = "کنار گذاشتن گوشی",
                    subtitle = "${JalaliCalendar.formatIntFa(guidance.phoneOffBufferMinutes)}د بدون صفحه",
                    modifier = Modifier.weight(1f)
                )
                WindDownStepTile(
                    icon = Icons.Rounded.VisibilityOff,
                    accent = TealCyan,
                    timeText = guidance.closeEyesTimeFa,
                    title = "بستن چشم‌ها",
                    subtitle = "${JalaliCalendar.formatIntFa(guidance.onsetLatencyMinutes)}د تا خواب عمیق",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Personalized recommendation box
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MidnightNavy.copy(alpha = 0.65f))
                    .border(1.dp, NavyOutline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(EmeraldGood)
                    )
                    Text(
                        text = guidance.adviceTitleFa,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = guidance.adviceBodyFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (guidance.averageRecentBedtimeFa != null && guidance.averageRecentWakeFa != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "الگوی واقعی ۷ روز اخیر: خوابیدن ~${guidance.averageRecentBedtimeFa} • بیداری ~${guidance.averageRecentWakeFa}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SleepVioletGlow
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Expandable 90-minute Sleep Cycle Suggestions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ElevatedNavy.copy(alpha = 0.7f))
                    .clickable { showCycles = !showCycles }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .testTag("toggle_sleep_cycles"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = TealCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ساعت‌های طلایی خواب (چرخه‌های ۹۰ دقیقه‌ای)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }
                Text(
                    text = if (showCycles) "بستن" else "مشاهده",
                    style = MaterialTheme.typography.labelSmall,
                    color = TealCyan,
                    fontWeight = FontWeight.Bold
                )
            }

            if (showCycles) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    guidance.cycleSuggestions.forEach { cycle ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (cycle.isRecommended) TealDeep.copy(alpha = 0.75f)
                                    else NavyContainerHigh.copy(alpha = 0.65f)
                                )
                                .border(
                                    width = if (cycle.isRecommended) 1.2.dp else 1.dp,
                                    color = if (cycle.isRecommended) TealCyan else NavyOutline.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${JalaliCalendar.formatIntFa(cycle.cycles)} چرخه",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (cycle.isRecommended) TealCyan else TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = cycle.closeEyesFormattedFa,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = cycle.sleepHoursTextFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WindDownStepTile(
    icon: ImageVector,
    accent: Color,
    timeText: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ElevatedNavy.copy(alpha = 0.85f))
            .border(1.dp, NavyOutline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = timeText,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1
        )
    }
}

package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.SleepUiState
import com.example.ui.components.JalaliDateHeader
import com.example.ui.components.SleepGuidanceCard
import com.example.ui.components.WeeklyBarChartCard
import com.example.ui.theme.AmberUsage
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldGood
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
import com.example.util.ReportPeriod

@Composable
fun WeeklyStatsScreen(
    state: SleepUiState,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onGoToday: () -> Unit,
    onSelectDayOffset: (Int) -> Unit,
    onSelectReportPeriod: (ReportPeriod) -> Unit,
    onEditSchedule: () -> Unit,
    modifier: Modifier = Modifier
) {
    val periodStats = state.selectedPeriodStats
    val avgs = state.multiPeriodAverages

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "weekly_header") {
                JalaliDateHeader(
                    fullJalaliDate = state.fullJalaliDate,
                    relativeLabel = state.relativeDayLabel,
                    selectedDayOffset = state.selectedDayOffset,
                    onPreviousDay = onPreviousDay,
                    onNextDay = onNextDay,
                    onGoToday = onGoToday
                )
            }

            // Always-visible multi-period averages strip: 7d / 10d / 30d
            item(key = "averages_comparison_strip") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AverageMiniCard(
                        title = "میانگین هفتگی",
                        subtitle = "${JalaliCalendar.formatIntFa(avgs.weeklyDaysWithData)} روز دارای داده",
                        durationMinutes = avgs.weeklyAverageMinutes,
                        accent = TealCyan,
                        isSelected = state.selectedReportPeriod == ReportPeriod.WEEKLY,
                        onClick = { onSelectReportPeriod(ReportPeriod.WEEKLY) },
                        modifier = Modifier.weight(1f)
                    )
                    AverageMiniCard(
                        title = "میانگین ۱۰ روزه",
                        subtitle = "${JalaliCalendar.formatIntFa(avgs.tenDayDaysWithData)} روز دارای داده",
                        durationMinutes = avgs.tenDayAverageMinutes,
                        accent = SleepVioletGlow,
                        isSelected = state.selectedReportPeriod == ReportPeriod.TEN_DAYS,
                        onClick = { onSelectReportPeriod(ReportPeriod.TEN_DAYS) },
                        modifier = Modifier.weight(1f)
                    )
                    AverageMiniCard(
                        title = "میانگین ماهانه",
                        subtitle = "${JalaliCalendar.formatIntFa(avgs.monthlyDaysWithData)} روز دارای داده",
                        durationMinutes = avgs.monthlyAverageMinutes,
                        accent = AmberUsage,
                        isSelected = state.selectedReportPeriod == ReportPeriod.MONTHLY,
                        onClick = { onSelectReportPeriod(ReportPeriod.MONTHLY) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Segmented period picker: Daily / Weekly / 10-day / Monthly
            item(key = "report_period_selector") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(DeepNavySurface)
                        .border(1.dp, NavyOutline.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReportPeriod.entries.forEach { period ->
                        val selected = state.selectedReportPeriod == period
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) SleepIndigo else Color.Transparent)
                                .clickable { onSelectReportPeriod(period) }
                                .padding(vertical = 10.dp)
                                .testTag("period_tab_${period.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = period.persianTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) TextPrimary else TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            item(key = "period_chart") {
                WeeklyBarChartCard(
                    bars = periodStats.bars,
                    sleepGoalMinutes = state.settings.sleepGoalMinutes,
                    selectedDayOffset = state.selectedDayOffset,
                    onSelectDayOffset = onSelectDayOffset,
                    period = state.selectedReportPeriod
                )
            }

            item(key = "period_metrics_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            icon = Icons.Rounded.Bedtime,
                            accent = SleepVioletGlow,
                            title = "میانگین خواب (${periodStats.period.persianTitle})",
                            value = if (periodStats.averageSleepMinutes > 0L) {
                                JalaliCalendar.formatDurationFa(periodStats.averageSleepMinutes)
                            } else {
                                "بدون داده"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            icon = Icons.Rounded.AutoGraph,
                            accent = TealCyan,
                            title = "میانگین امتیاز نظم",
                            value = periodStats.averageScore?.let {
                                "${JalaliCalendar.formatIntFa(it)} از ۱۰۰"
                            } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            icon = Icons.Rounded.Schedule,
                            accent = SleepVioletGlow,
                            title = "میانگین ساعت خوابیدن",
                            value = periodStats.averageBedtimeFa ?: "--:--",
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            icon = Icons.Rounded.WbSunny,
                            accent = TealCyan,
                            title = "میانگین ساعت بیداری",
                            value = periodStats.averageWakeFa ?: "--:--",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            icon = Icons.Rounded.EmojiEvents,
                            accent = EmeraldGood,
                            title = "تحقق هدف خواب",
                            value = "${JalaliCalendar.formatIntFa(periodStats.goalReachedDays)} از ${JalaliCalendar.formatIntFa(periodStats.period.daysCount)} روز",
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            icon = Icons.Rounded.WbTwilight,
                            accent = AmberUsage,
                            title = "تعداد چرت روزانه",
                            value = "${JalaliCalendar.formatIntFa(periodStats.totalNapsCount)} نوبت",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (periodStats.totalAlarmDismissCount > 0 || periodStats.totalBriefWakeCount > 0) {
                        StatMetricCard(
                            icon = Icons.Rounded.Alarm,
                            accent = AmberUsage,
                            title = "آلارم‌های قطع‌شده و بیداری‌های کوتاه",
                            value = "${JalaliCalendar.formatIntFa(periodStats.totalAlarmDismissCount)} آلارم • ${JalaliCalendar.formatIntFa(periodStats.totalBriefWakeCount)} چک کوتاه",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item(key = "reports_guidance_card") {
                SleepGuidanceCard(
                    guidance = state.sleepGuidance,
                    onEditSchedule = onEditSchedule
                )
            }
        }
    }
}

@Composable
private fun AverageMiniCard(
    title: String,
    subtitle: String,
    durationMinutes: Long,
    accent: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (isSelected) TealDeep.copy(alpha = 0.55f) else DeepNavySurface)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) accent else NavyOutline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (durationMinutes > 0L) JalaliCalendar.formatDurationShortFa(durationMinutes) else "—",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun StatMetricCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = DeepNavySurface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NavyOutline.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ElevatedNavy),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

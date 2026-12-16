package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EmojiEvents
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.SleepUiState
import com.example.ui.components.JalaliDateHeader
import com.example.ui.components.WeeklyBarChartCard
import com.example.ui.theme.AmberUsage
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldGood
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.SleepVioletGlow
import com.example.ui.theme.TealCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.JalaliCalendar

@Composable
fun WeeklyStatsScreen(
    state: SleepUiState,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onGoToday: () -> Unit,
    onSelectDayOffset: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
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

            item(key = "weekly_chart") {
                WeeklyBarChartCard(
                    bars = state.weeklyBars,
                    sleepGoalMinutes = state.settings.sleepGoalMinutes,
                    selectedDayOffset = state.selectedDayOffset,
                    onSelectDayOffset = onSelectDayOffset
                )
            }

            item(key = "weekly_metrics_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard(
                            icon = Icons.Rounded.Bedtime,
                            accent = SleepVioletGlow,
                            title = "میانگین خواب ۷ روزه",
                            value = if (state.weeklyStats.averageSleepMinutes > 0L) {
                                JalaliCalendar.formatDurationFa(state.weeklyStats.averageSleepMinutes)
                            } else {
                                "بدون داده"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            icon = Icons.Rounded.AutoGraph,
                            accent = TealCyan,
                            title = "میانگین امتیاز نظم",
                            value = state.weeklyStats.averageScore?.let {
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
                            icon = Icons.Rounded.EmojiEvents,
                            accent = EmeraldGood,
                            title = "تحقق هدف خواب",
                            value = "${JalaliCalendar.formatIntFa(state.weeklyStats.goalReachedDays)} از ۷ روز",
                            modifier = Modifier.weight(1f)
                        )
                        StatMetricCard(
                            icon = Icons.Rounded.WbTwilight,
                            accent = AmberUsage,
                            title = "تعداد چرت روزانه",
                            value = "${JalaliCalendar.formatIntFa(state.weeklyStats.totalNapsCount)} نوبت",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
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

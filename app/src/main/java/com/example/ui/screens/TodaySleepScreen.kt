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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepType
import com.example.data.usage.DetectedSleepSuggestion
import com.example.ui.SleepUiState
import com.example.ui.components.AppUsageSectionCard
import com.example.ui.components.DailySummaryHeroCard
import com.example.ui.components.JalaliDateHeader
import com.example.ui.components.SleepGuidanceCard
import com.example.ui.components.SleepSessionItemCard
import com.example.ui.components.SleepTimeline24hCard
import com.example.ui.components.UsagePermissionBannerCard
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.SleepVioletGlow
import com.example.ui.theme.TealCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TodaySleepScreen(
    state: SleepUiState,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onGoToday: () -> Unit,
    onRefreshUsage: () -> Unit,
    onGrantUsagePermission: () -> Unit,
    onQuickConfirmSuggestion: (DetectedSleepSuggestion) -> Unit,
    onEditSuggestion: (DetectedSleepSuggestion) -> Unit,
    onDismissSuggestion: (DetectedSleepSuggestion) -> Unit,
    onAddSleep: (SleepType) -> Unit,
    onEditSession: (SleepSessionEntity) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onOpenVerticalTimeline: () -> Unit,
    onEditSchedule: () -> Unit,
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                JalaliDateHeader(
                    fullJalaliDate = state.fullJalaliDate,
                    relativeLabel = state.relativeDayLabel,
                    selectedDayOffset = state.selectedDayOffset,
                    onPreviousDay = onPreviousDay,
                    onNextDay = onNextDay,
                    onGoToday = onGoToday
                )
            }

            if (!state.usageSnapshot.hasPermission) {
                item(key = "permission_banner") {
                    UsagePermissionBannerCard(onGrantPermission = onGrantUsagePermission)
                }
            }

            item(key = "hero_summary") {
                DailySummaryHeroCard(
                    summary = state.dailySummary,
                    sleepGoalMinutes = state.settings.sleepGoalMinutes
                )
            }

            item(key = "sleep_guidance") {
                SleepGuidanceCard(
                    guidance = state.sleepGuidance,
                    onEditSchedule = onEditSchedule
                )
            }

            item(key = "timeline_24h") {
                SleepTimeline24hCard(
                    dayBounds = state.dayBounds,
                    isToday = state.selectedDayOffset == 0,
                    timelineSleeps = state.timelineSleeps,
                    activeBlocks = state.usageSnapshot.activeBlocks,
                    suggestedSleeps = state.usageSnapshot.suggestedSleeps,
                    onRefreshUsage = onRefreshUsage,
                    onQuickConfirmSuggestion = onQuickConfirmSuggestion,
                    onEditSuggestion = onEditSuggestion,
                    onDismissSuggestion = onDismissSuggestion
                )
            }

            item(key = "sleep_sessions_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "بازه‌های خواب ثبت‌شده",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onAddSleep(SleepType.NAP) },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("add_nap_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbTwilight,
                                contentDescription = null,
                                tint = TealCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("چرت روزانه", style = MaterialTheme.typography.labelMedium, color = TealCyan)
                        }
                    }
                }
            }

            if (state.daySessions.isEmpty()) {
                item(key = "empty_sleep_sessions") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = DeepNavySurface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, NavyOutline.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = SleepVioletGlow,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "برای این روز هنوز خوابی ثبت نشده است",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "می‌توانید بازه‌های خواب شبانه یا چرت روزانه را به صورت دستی ثبت کنید یا از تشخیص خودکار استفاده کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { onAddSleep(SleepType.NIGHT_SLEEP) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("empty_add_sleep_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = SleepVioletGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ثبت خواب شبانه", color = SleepVioletGlow)
                            }
                        }
                    }
                }
            } else {
                items(
                    items = state.daySessions,
                    key = { "sleep_${it.id}" }
                ) { session ->
                    SleepSessionItemCard(
                        session = session,
                        onEdit = { onEditSession(session) },
                        onDelete = { onDeleteSession(session.id) }
                    )
                }
            }

            item(key = "app_usage_breakdown") {
                AppUsageSectionCard(
                    appUsages = state.usageSnapshot.appUsages,
                    totalScreenOnMillis = state.usageSnapshot.totalScreenOnMillis,
                    hasPermission = state.usageSnapshot.hasPermission,
                    onOpenVerticalTimeline = onOpenVerticalTimeline
                )
            }
        }
    }
}

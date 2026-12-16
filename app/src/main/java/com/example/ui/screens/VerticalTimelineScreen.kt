package com.example.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.local.SleepType
import com.example.data.usage.AppUsageSession
import com.example.data.usage.DetectedSleepSuggestion
import com.example.data.usage.HourlyTimelineGroup
import com.example.data.usage.VerticalTimelineItem
import com.example.ui.SleepUiState
import com.example.ui.components.JalaliDateHeader
import com.example.ui.components.UsagePermissionBannerCard
import com.example.ui.theme.AmberUsage
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.HatchedSlate
import com.example.ui.theme.HatchedStripe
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
import kotlinx.coroutines.launch

@Composable
fun VerticalTimelineScreen(
    state: SleepUiState,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onGoToday: () -> Unit,
    onRefreshUsage: () -> Unit,
    onGrantUsagePermission: () -> Unit,
    onToggleAscending: (Boolean) -> Unit,
    onToggleIncludeSleep: (Boolean) -> Unit,
    onQuickConfirmSuggestion: (DetectedSleepSuggestion) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val expandedQuickLooks = remember(state.dayBounds.startMillis) {
        mutableStateMapOf<String, Boolean>()
    }

    // Pre-calculate item index for each hour header to enable instant jump
    val hourIndexMap = remember(state.hourlyTimeline, state.usageSnapshot.hasPermission) {
        val map = mutableMapOf<Int, Int>()
        var cursor = 2 // 0: DateHeader, 1: FilterBar (plus optional permission banner)
        if (!state.usageSnapshot.hasPermission) cursor += 1
        if (state.hourlyTimeline.isNotEmpty()) cursor += 1 // Hour jump strip
        for (group in state.hourlyTimeline) {
            map[group.hour] = cursor
            cursor += 1 + group.items.size
        }
        map
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "timeline_date_header") {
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
                item(key = "timeline_permission_banner") {
                    UsagePermissionBannerCard(onGrantPermission = onGrantUsagePermission)
                }
            }

            item(key = "timeline_controls") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = DeepNavySurface,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, NavyOutline.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "تایم‌لاین عمودی برنامه‌ها",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (state.timelineAscending) {
                                        "ترتیب زمانی از ۰۰:۰۰ تا ۲۳:۵۹"
                                    } else {
                                        "ترتیب زمانی از ۲۳:۵۹ تا ۰۰:۰۰"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            IconButton(
                                onClick = onRefreshUsage,
                                modifier = Modifier.testTag("refresh_vertical_timeline")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "به‌روزرسانی تایم‌لاین",
                                    tint = TealCyan
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.timelineAscending,
                                onClick = { onToggleAscending(!state.timelineAscending) },
                                label = {
                                    Text(
                                        text = if (state.timelineAscending) "۰۰:۰۰ ← ۲۳:۵۹" else "۲۳:۵۹ ← ۰۰:۰۰",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TealDeep,
                                    selectedLabelColor = TealCyan,
                                    selectedLeadingIconColor = TealCyan
                                ),
                                modifier = Modifier.testTag("toggle_timeline_sort")
                            )

                            FilterChip(
                                selected = state.timelineIncludeSleep,
                                onClick = { onToggleIncludeSleep(!state.timelineIncludeSleep) },
                                label = {
                                    Text(
                                        text = "نمایش بازه‌های خواب",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.NightlightRound,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SleepIndigoContainer,
                                    selectedLabelColor = SleepVioletGlow,
                                    selectedLeadingIconColor = SleepVioletGlow
                                ),
                                modifier = Modifier.testTag("toggle_timeline_sleep")
                            )
                        }
                    }
                }
            }

            if (state.hourlyTimeline.isNotEmpty()) {
                item(key = "hour_jump_strip") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = state.hourlyTimeline,
                            key = { "jump_${it.hour}" }
                        ) { group ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ElevatedNavy)
                                    .border(1.dp, NavyOutline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        val targetIdx = hourIndexMap[group.hour] ?: return@clickable
                                        coroutineScope.launch {
                                            listState.animateScrollToItem(targetIdx)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${JalaliCalendar.pad2Fa(group.hour)}:۰۰",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TealCyan,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (state.hourlyTimeline.isEmpty()) {
                item(key = "timeline_empty_state") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = DeepNavySurface
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, NavyOutline.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = TealCyan,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "رویدادی برای نمایش در این روز ثبت نشده است",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (state.usageSnapshot.hasPermission) {
                                    "استفاده از برنامه‌ها و بازه‌های خواب از ساعت ۰۰:۰۰ تا ۲۳:۵۹ به صورت ساعتی اینجا نمایش داده می‌شوند."
                                } else {
                                    "برای مشاهده تاریخچه دقیق بازشدن برنامه‌ها و مدت استفاده در هر ساعت، دسترسی Usage Access را فعال کنید."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                state.hourlyTimeline.forEach { group ->
                    item(key = "hour_header_${group.hour}") {
                        HourGroupHeader(group = group)
                    }

                    items(
                        items = group.items,
                        key = { it.key }
                    ) { item ->
                        when (item) {
                            is VerticalTimelineItem.SingleApp -> {
                                VerticalSingleAppRow(session = item.session)
                            }
                            is VerticalTimelineItem.QuickLooksGroup -> {
                                val expanded = expandedQuickLooks[item.key] == true
                                VerticalQuickLooksRow(
                                    group = item,
                                    expanded = expanded,
                                    onToggleExpand = {
                                        expandedQuickLooks[item.key] = !expanded
                                    }
                                )
                            }
                            is VerticalTimelineItem.SleepBlock -> {
                                VerticalSleepBlockRow(item = item)
                            }
                            is VerticalTimelineItem.SuggestedSleepBlock -> {
                                VerticalSuggestedSleepRow(
                                    item = item,
                                    onQuickConfirm = { onQuickConfirmSuggestion(item.suggestion) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HourGroupHeader(group: HourlyTimelineGroup) {
    val startHourText = "${JalaliCalendar.pad2Fa(group.hour)}:۰۰"
    val endHourText = "${JalaliCalendar.pad2Fa(group.hour)}:۵۹"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(TealCyan)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.AccessTime,
                contentDescription = null,
                tint = TealCyan,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "ساعت $startHourText تا $endHourText",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        if (group.totalAppUsageMillis >= 1_000L) {
            Text(
                text = "استفاده: ${JalaliCalendar.formatCompactDurationFa(group.totalAppUsageMillis)}",
                style = MaterialTheme.typography.labelMedium,
                color = AmberUsage,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ElevatedNavy)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun TimelineRailWrapper(
    dotColor: Color,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.width(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(62.dp)
                    .background(NavyOutline.copy(alpha = 0.5f))
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

@Composable
private fun VerticalSingleAppRow(session: AppUsageSession) {
    TimelineRailWrapper(dotColor = TealCyan) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = DeepNavySurface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppDrawableIcon(
                    packageName = session.packageName,
                    appIcon = session.appIcon,
                    appName = session.appName,
                    size = 40.dp
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.appName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatSessionTimeRange(session.startMillis, session.endMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = JalaliCalendar.formatCompactDurationFa(session.durationMillis),
                    style = MaterialTheme.typography.labelLarge,
                    color = TealCyan,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun VerticalQuickLooksRow(
    group: VerticalTimelineItem.QuickLooksGroup,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val distinctIcons = remember(group.sessions) {
        group.sessions.distinctBy { it.packageName }.take(2)
    }

    TimelineRailWrapper(dotColor = AmberUsage) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onToggleExpand),
            shape = RoundedCornerShape(18.dp),
            color = ElevatedNavy.copy(alpha = 0.72f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NavyOutline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Stacked overlapping mini icons like screenshot's "quick looks"
                    Box(modifier = Modifier.size(40.dp)) {
                        if (distinctIcons.isNotEmpty()) {
                            AppDrawableIcon(
                                packageName = distinctIcons[0].packageName,
                                appIcon = distinctIcons[0].appIcon,
                                appName = distinctIcons[0].appName,
                                size = 26.dp,
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                        }
                        if (distinctIcons.size > 1) {
                            AppDrawableIcon(
                                packageName = distinctIcons[1].packageName,
                                appIcon = distinctIcons[1].appIcon,
                                appName = distinctIcons[1].appName,
                                size = 26.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = (-1).dp, y = (-1).dp)
                                    .border(1.5.dp, MidnightNavy, RoundedCornerShape(8.dp))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${JalaliCalendar.formatIntFa(group.sessions.size)} نگاه سریع",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatSessionTimeRange(group.startMillis, group.endMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Text(
                        text = JalaliCalendar.formatCompactDurationFa(group.totalDurationMillis),
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberUsage
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "بستن جزئیات" else "نمایش برنامه‌ها",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(color = NavyOutline.copy(alpha = 0.45f))
                        group.sessions.forEach { sub ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppDrawableIcon(
                                    packageName = sub.packageName,
                                    appIcon = sub.appIcon,
                                    appName = sub.appName,
                                    size = 28.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sub.appName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatSessionTimeRange(sub.startMillis, sub.endMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                Text(
                                    text = JalaliCalendar.formatCompactDurationFa(sub.durationMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TealCyan
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalSleepBlockRow(item: VerticalTimelineItem.SleepBlock) {
    val isNight = item.sleep.type == SleepType.NIGHT_SLEEP
    val durationMins = ((item.clippedEndMillis - item.clippedStartMillis) / 60_000L).coerceAtLeast(1L)

    TimelineRailWrapper(dotColor = SleepVioletGlow) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = SleepIndigoContainer.copy(alpha = 0.78f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SleepIndigo.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SleepIndigo.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isNight) Icons.Rounded.NightlightRound else Icons.Rounded.WbTwilight,
                        contentDescription = item.sleep.type.persianTitle,
                        tint = SleepVioletGlow,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.sleep.type.persianTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${JalaliCalendar.formatTimeFa(item.clippedStartMillis)} تا ${JalaliCalendar.formatTimeFa(item.clippedEndMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SleepVioletGlow
                    )
                }

                Text(
                    text = JalaliCalendar.formatDurationFa(durationMins),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun VerticalSuggestedSleepRow(
    item: VerticalTimelineItem.SuggestedSleepBlock,
    onQuickConfirm: () -> Unit
) {
    val durationMins = ((item.clippedEndMillis - item.clippedStartMillis) / 60_000L).coerceAtLeast(1L)

    TimelineRailWrapper(dotColor = HatchedStripe) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MidnightNavy.copy(alpha = 0.85f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, HatchedSlate, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(HatchedSlate.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "خواب پیشنهادی",
                        tint = HatchedStripe,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سکون / خواب احتمالی",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${JalaliCalendar.formatTimeFa(item.clippedStartMillis)} تا ${JalaliCalendar.formatTimeFa(item.clippedEndMillis)} • ${JalaliCalendar.formatDurationFa(durationMins)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Button(
                    onClick = onQuickConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SleepIndigo,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تایید", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun AppDrawableIcon(
    packageName: String,
    appIcon: Drawable?,
    appName: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val iconBitmap = remember(packageName, appIcon) {
        try {
            appIcon?.toBitmap(width = 72, height = 72)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap,
            contentDescription = appName,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
                .background(NavyContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = appName,
                tint = TealCyan,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}

private fun formatSessionTimeRange(startMillis: Long, endMillis: Long): String {
    val startText = JalaliCalendar.formatTimeFa(startMillis)
    val endText = JalaliCalendar.formatTimeFa(endMillis)
    return if (startText == endText) {
        startText
    } else {
        "$startText تا $endText"
    }
}

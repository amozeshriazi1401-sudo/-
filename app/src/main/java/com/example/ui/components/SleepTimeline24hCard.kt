package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepType
import com.example.data.usage.DetectedSleepSuggestion
import com.example.data.usage.UsageTimelineBlock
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DayBounds
import com.example.util.JalaliCalendar
import kotlin.math.max
import kotlin.math.min

@Composable
fun SleepTimeline24hCard(
    dayBounds: DayBounds,
    isToday: Boolean,
    timelineSleeps: List<SleepSessionEntity>,
    activeBlocks: List<UsageTimelineBlock>,
    suggestedSleeps: List<DetectedSleepSuggestion>,
    onRefreshUsage: () -> Unit,
    onQuickConfirmSuggestion: (DetectedSleepSuggestion) -> Unit,
    onEditSuggestion: (DetectedSleepSuggestion) -> Unit,
    onDismissSuggestion: (DetectedSleepSuggestion) -> Unit,
    modifier: Modifier = Modifier
) {
    var inspectedLabel by remember(dayBounds.startMillis) { mutableStateOf<String?>(null) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = DeepNavySurface,
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NavyOutline.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تایم‌لاین ۲۴ ساعته",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "الگوی خواب، بازه‌های سکون و استفاده از گوشی",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                IconButton(
                    onClick = onRefreshUsage,
                    modifier = Modifier.testTag("refresh_timeline_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "به‌روزرسانی تایم‌لاین",
                        tint = TealCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Keep time axis LTR (00:00 -> 24:00) with explicit Persian hour markers
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val daySpan = (dayBounds.endMillis - dayBounds.startMillis).coerceAtLeast(1L).toFloat()

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .pointerInput(dayBounds.startMillis, timelineSleeps, suggestedSleeps, activeBlocks) {
                                detectTapGestures { offset ->
                                    val frac = (offset.x / size.width).coerceIn(0f, 1f)
                                    val tapMillis = dayBounds.startMillis + (frac * daySpan).toLong()
                                    inspectedLabel = findSegmentLabelAt(
                                        tapMillis = tapMillis,
                                        sleeps = timelineSleeps,
                                        suggestions = suggestedSleeps,
                                        activeBlocks = activeBlocks
                                    )
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        val barTop = 6.dp.toPx()
                        val barHeight = h - 12.dp.toPx()

                        // Base background track
                        drawRoundRect(
                            color = ElevatedNavy,
                            topLeft = Offset(0f, barTop),
                            size = Size(w, barHeight),
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                        )

                        // Subtle 6-hour grid lines
                        for (hour in listOf(6, 12, 18)) {
                            val gx = (hour / 24f) * w
                            drawLine(
                                color = NavyOutline.copy(alpha = 0.6f),
                                start = Offset(gx, barTop),
                                end = Offset(gx, barTop + barHeight),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Layer 1: Active Phone Usage (Teal / Amber)
                        for (block in activeBlocks) {
                            val s = max(block.startMillis, dayBounds.startMillis)
                            val e = min(block.endMillis, dayBounds.endMillis)
                            if (e > s) {
                                val x1 = ((s - dayBounds.startMillis) / daySpan) * w
                                val x2 = ((e - dayBounds.startMillis) / daySpan) * w
                                val segW = max(x2 - x1, 2.5.dp.toPx())
                                val color = if (block.isHighIntensity) AmberUsage else TealCyan
                                drawRoundRect(
                                    color = color.copy(alpha = 0.9f),
                                    topLeft = Offset(x1, barTop + 5.dp.toPx()),
                                    size = Size(segW, barHeight - 10.dp.toPx()),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }

                        // Layer 2: Suggested Idle / Potential Sleep (Hatched Gray)
                        for (sug in suggestedSleeps) {
                            val s = max(sug.startMillis, dayBounds.startMillis)
                            val e = min(sug.endMillis, dayBounds.endMillis)
                            if (e > s) {
                                val x1 = ((s - dayBounds.startMillis) / daySpan) * w
                                val x2 = ((e - dayBounds.startMillis) / daySpan) * w
                                val segW = max(x2 - x1, 6.dp.toPx())
                                drawRoundRect(
                                    color = HatchedSlate.copy(alpha = 0.42f),
                                    topLeft = Offset(x1, barTop + 2.dp.toPx()),
                                    size = Size(segW, barHeight - 4.dp.toPx()),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                                clipRect(
                                    left = x1,
                                    top = barTop + 2.dp.toPx(),
                                    right = x1 + segW,
                                    bottom = barTop + barHeight - 2.dp.toPx()
                                ) {
                                    val step = 8.dp.toPx()
                                    var hx = x1 - barHeight
                                    while (hx < x1 + segW + barHeight) {
                                        drawLine(
                                            color = HatchedStripe.copy(alpha = 0.55f),
                                            start = Offset(hx, barTop + barHeight),
                                            end = Offset(hx + barHeight, barTop),
                                            strokeWidth = 1.6.dp.toPx()
                                        )
                                        hx += step
                                    }
                                }
                                drawRoundRect(
                                    color = HatchedStripe.copy(alpha = 0.8f),
                                    topLeft = Offset(x1, barTop + 2.dp.toPx()),
                                    size = Size(segW, barHeight - 4.dp.toPx()),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                    style = Stroke(
                                        width = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                    )
                                )
                                // Draw small alarm/brief-check markers inside merged sleep suggestion
                                for (marker in sug.interruptions) {
                                    if (marker.timeMillis in dayBounds.startMillis..dayBounds.endMillis) {
                                        val mx = ((marker.timeMillis - dayBounds.startMillis) / daySpan) * w
                                        drawCircle(
                                            color = if (marker.isAlarm) AmberUsage else TealCyan,
                                            radius = 3.2.dp.toPx(),
                                            center = Offset(mx, barTop + barHeight / 2f)
                                        )
                                    }
                                }
                            }
                        }

                        // Layer 3: Confirmed Sleep (Purple / Indigo)
                        for (sleep in timelineSleeps) {
                            val s = max(sleep.startMillis, dayBounds.startMillis)
                            val e = min(sleep.endMillis, dayBounds.endMillis)
                            if (e > s) {
                                val x1 = ((s - dayBounds.startMillis) / daySpan) * w
                                val x2 = ((e - dayBounds.startMillis) / daySpan) * w
                                val segW = max(x2 - x1, 6.dp.toPx())
                                val brush = if (sleep.type == SleepType.NIGHT_SLEEP) {
                                    Brush.verticalGradient(listOf(SleepVioletGlow, SleepIndigo))
                                } else {
                                    Brush.verticalGradient(listOf(Color(0xFF9C8CFF), Color(0xFF5D46D6)))
                                }
                                drawRoundRect(
                                    brush = brush,
                                    topLeft = Offset(x1, barTop),
                                    size = Size(segW, barHeight),
                                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                )
                            }
                        }

                        // Current time indicator on Today
                        if (isToday) {
                            val now = System.currentTimeMillis()
                            if (now in dayBounds.startMillis..dayBounds.endMillis) {
                                val nx = ((now - dayBounds.startMillis) / daySpan) * w
                                drawLine(
                                    color = Color.White,
                                    start = Offset(nx, 0f),
                                    end = Offset(nx, h),
                                    strokeWidth = 2.dp.toPx()
                                )
                                drawCircle(
                                    color = TealCyan,
                                    radius = 4.dp.toPx(),
                                    center = Offset(nx, 4.dp.toPx())
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("۰۰:۰۰", "۰۶:۰۰", "۱۲:۰۰", "۱۸:۰۰", "۲۴:۰۰").forEach { tick ->
                            Text(
                                text = tick,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            if (inspectedLabel != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NavyContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = inspectedLabel!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendItem(color = SleepIndigo, label = "خواب تاییدشده")
                LegendItem(color = HatchedStripe, label = "خواب پیشنهادی", isHatched = true)
                LegendItem(color = TealCyan, secondaryColor = AmberUsage, label = "استفاده از گوشی")
            }

            // Quick-confirm banners for detected sleep intervals
            if (suggestedSleeps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                suggestedSleeps.forEach { suggestion ->
                    SuggestedSleepQuickCard(
                        suggestion = suggestion,
                        onConfirm = { onQuickConfirmSuggestion(suggestion) },
                        onEdit = { onEditSuggestion(suggestion) },
                        onDismiss = { onDismissSuggestion(suggestion) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun LegendItem(
    color: Color,
    label: String,
    secondaryColor: Color? = null,
    isHatched: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isHatched) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(HatchedSlate.copy(alpha = 0.6f))
                    .border(1.dp, color, CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            if (secondaryColor != null) {
                Spacer(modifier = Modifier.width(3.dp))
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(secondaryColor)
                )
            }
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun SuggestedSleepQuickCard(
    suggestion: DetectedSleepSuggestion,
    onConfirm: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MidnightNavy.copy(alpha = 0.72f))
            .border(1.dp, HatchedStripe.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = SleepVioletGlow,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "بازه خواب احتمالی (${suggestion.suggestedType.persianTitle})",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${JalaliCalendar.formatTimeFa(suggestion.startMillis)} تا ${JalaliCalendar.formatTimeFa(suggestion.endMillis)} • ${JalaliCalendar.formatDurationFa(suggestion.durationMinutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TealCyan
                    )
                    if (suggestion.sleepLatencyAppliedMinutes > 0 || suggestion.wakeBufferAppliedMinutes > 0) {
                        Text(
                            text = "خاموشی گوشی: ${JalaliCalendar.formatTimeFa(suggestion.rawStartMillis)} تا ${JalaliCalendar.formatTimeFa(suggestion.rawEndMillis)} (${JalaliCalendar.formatIntFa(suggestion.sleepLatencyAppliedMinutes)}د تاخیر خواب)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    if (suggestion.wakeReasonFa.isNotBlank() || suggestion.alarmDismissCount > 0 || suggestion.briefWakeCount > 0) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = AmberUsage,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = suggestion.wakeReasonFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberUsage
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_suggestion_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "نادیده گرفتن پیشنهاد",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SleepIndigo,
                    contentColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_confirm_suggestion_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("تایید سریع", style = MaterialTheme.typography.labelLarge)
            }

            OutlinedButton(
                onClick = onEdit,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("edit_suggestion_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = SleepVioletGlow,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "ویرایش",
                    style = MaterialTheme.typography.labelLarge,
                    color = SleepVioletGlow
                )
            }
        }
    }
}

private fun findSegmentLabelAt(
    tapMillis: Long,
    sleeps: List<SleepSessionEntity>,
    suggestions: List<DetectedSleepSuggestion>,
    activeBlocks: List<UsageTimelineBlock>
): String {
    sleeps.firstOrNull { tapMillis in it.startMillis..it.endMillis }?.let { s ->
        val mins = (s.endMillis - s.startMillis) / 60_000L
        return "${s.type.persianTitle}: ${JalaliCalendar.formatTimeFa(s.startMillis)} تا ${JalaliCalendar.formatTimeFa(s.endMillis)} (${JalaliCalendar.formatDurationFa(mins)})"
    }
    suggestions.firstOrNull { tapMillis in it.startMillis..it.endMillis }?.let { sug ->
        return "بازه سکون پیشنهادی: ${JalaliCalendar.formatTimeFa(sug.startMillis)} تا ${JalaliCalendar.formatTimeFa(sug.endMillis)} (${JalaliCalendar.formatDurationFa(sug.durationMinutes)})"
    }
    activeBlocks.firstOrNull { tapMillis in it.startMillis..it.endMillis }?.let { blk ->
        val mins = ((blk.endMillis - blk.startMillis) / 60_000L).coerceAtLeast(1L)
        return "استفاده از گوشی: ${JalaliCalendar.formatTimeFa(blk.startMillis)} تا ${JalaliCalendar.formatTimeFa(blk.endMillis)} (${JalaliCalendar.formatDurationFa(mins)})"
    }
    return "ساعت ${JalaliCalendar.formatTimeFa(tapMillis)} — بدون فعالیت ثبت‌شده"
}

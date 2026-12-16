package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.NavyContainerHigh
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.SleepVioletGlow
import com.example.ui.theme.TealCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DayBarPoint
import com.example.util.JalaliCalendar
import kotlin.math.max

@Composable
fun WeeklyBarChartCard(
    bars: List<DayBarPoint>,
    sleepGoalMinutes: Int,
    selectedDayOffset: Int,
    onSelectDayOffset: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var highlightedIndex by remember(bars) {
        mutableIntStateOf((bars.size - 1).coerceAtLeast(0))
    }

    val maxMinutes = remember(bars, sleepGoalMinutes) {
        val peak = bars.maxOfOrNull { it.totalMinutes } ?: 0L
        max(max(peak, sleepGoalMinutes.toLong() + 60L), 600L).toFloat() // At least 10h scale
    }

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
                Column {
                    Text(
                        text = "نمودار خواب ۷ روز اخیر",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "خط‌چین فیروزه‌ای نشان‌دهنده هدف روزانه شماست",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Text(
                    text = "هدف ${JalaliCalendar.formatDurationShortFa(sleepGoalMinutes.toLong())}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TealCyan,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ElevatedNavy)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val activeBar = bars.getOrNull(highlightedIndex)
            if (activeBar != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NavyContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeBar.fullDateFa,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (activeBar.totalMinutes > 0L) {
                            JalaliCalendar.formatDurationFa(activeBar.totalMinutes)
                        } else {
                            "بدون خواب ثبت‌شده"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (activeBar.totalMinutes >= sleepGoalMinutes) TealCyan else SleepVioletGlow
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Chart Canvas + Day labels in chronological LTR order
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val topPad = 12.dp.toPx()
                        val bottomPad = 6.dp.toPx()
                        val chartH = h - topPad - bottomPad

                        // Horizontal reference grid lines (4h, 8h)
                        for (refHours in listOf(4, 8)) {
                            val refMins = refHours * 60f
                            if (refMins <= maxMinutes) {
                                val ry = topPad + chartH * (1f - refMins / maxMinutes)
                                drawLine(
                                    color = NavyOutline.copy(alpha = 0.45f),
                                    start = Offset(0f, ry),
                                    end = Offset(w, ry),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }

                        // Bars
                        val count = bars.size.coerceAtLeast(1)
                        val slotW = w / count
                        val barW = (slotW * 0.46f).coerceAtMost(34.dp.toPx())

                        bars.forEachIndexed { index, point ->
                            val cx = slotW * index + slotW / 2f
                            val x = cx - barW / 2f
                            val isSelected = index == highlightedIndex || point.dayOffset == selectedDayOffset

                            // Background pillar
                            drawRoundRect(
                                color = ElevatedNavy.copy(alpha = if (isSelected) 0.9f else 0.45f),
                                topLeft = Offset(x, topPad),
                                size = Size(barW, chartH),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )

                            val nightH = (point.nightMinutes / maxMinutes) * chartH
                            val napH = (point.napMinutes / maxMinutes) * chartH

                            if (nightH > 0f) {
                                val nightTop = topPad + chartH - nightH
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(SleepVioletGlow, SleepIndigo)),
                                    topLeft = Offset(x, nightTop),
                                    size = Size(barW, nightH),
                                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                )
                            }

                            if (napH > 0f) {
                                val napTop = topPad + chartH - nightH - napH - (if (nightH > 0f) 2.dp.toPx() else 0f)
                                drawRoundRect(
                                    color = TealCyan,
                                    topLeft = Offset(x, napTop.coerceAtLeast(topPad)),
                                    size = Size(barW, napH),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                            }
                        }

                        // Sleep Goal Dashed Line
                        val goalY = topPad + chartH * (1f - (sleepGoalMinutes / maxMinutes).coerceIn(0f, 1f))
                        drawLine(
                            color = TealCyan,
                            start = Offset(0f, goalY),
                            end = Offset(w, goalY),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Interactive day labels row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        bars.forEachIndexed { index, point ->
                            val isSelected = index == highlightedIndex
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) NavyContainerHigh else androidx.compose.ui.graphics.Color.Transparent)
                                    .clickable {
                                        highlightedIndex = index
                                        onSelectDayOffset(point.dayOffset)
                                    }
                                    .padding(vertical = 6.dp)
                            ) {
                                Text(
                                    text = point.shortWeekday,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) TealCyan else TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = point.dayNumberFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(SleepIndigo)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("خواب شبانه", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(TealCyan)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("چرت روزانه / خط هدف", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }
    }
}

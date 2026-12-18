package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.local.SleepSessionEntity
import com.example.data.local.SleepType
import com.example.data.usage.AppUsageSummary
import com.example.ui.theme.AmberUsage
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.MidnightNavy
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

@Composable
fun SleepSessionItemCard(
    session: SleepSessionEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = session.type == SleepType.NIGHT_SLEEP
    val durationMins = ((session.endMillis - session.startMillis) / 60_000L).coerceAtLeast(1L)
    val accentColor = if (isNight) SleepVioletGlow else TealCyan
    val badgeBg = if (isNight) SleepIndigoContainer else TealDeep

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = DeepNavySurface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NavyOutline.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isNight) Icons.Rounded.NightlightRound else Icons.Rounded.WbTwilight,
                    contentDescription = session.type.persianTitle,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = session.type.persianTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (session.isAutoDetected) {
                        Text(
                            text = "خودکار",
                            style = MaterialTheme.typography.labelSmall,
                            color = TealCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(TealDeep)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${JalaliCalendar.formatTimeFa(session.startMillis)} تا ${JalaliCalendar.formatTimeFa(session.endMillis)}  •  ${JalaliCalendar.formatDurationFa(durationMins)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (session.note.isNotBlank() || session.qualityRating > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = AmberUsage,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${JalaliCalendar.formatIntFa(session.qualityRating)}/۵",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberUsage
                        )
                        if (session.alarmDismissCount > 0 || session.briefWakeCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = TealCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            val parts = buildList {
                                if (session.alarmDismissCount > 0) add("${JalaliCalendar.formatIntFa(session.alarmDismissCount)} آلارم")
                                if (session.briefWakeCount > 0) add("${JalaliCalendar.formatIntFa(session.briefWakeCount)} چک")
                            }.joinToString("، ")
                            Text(
                                text = parts,
                                style = MaterialTheme.typography.labelSmall,
                                color = TealCyan
                            )
                        }
                        if (session.note.isNotBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = session.note,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_sleep_session_${session.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "ویرایش بازه خواب",
                    tint = SleepVioletGlow,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_sleep_session_${session.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "حذف بازه خواب",
                    tint = CoralAlert,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun UsagePermissionBannerCard(
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SleepIndigoContainer.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SleepIndigo.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SleepIndigo.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = TealCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "فعال‌سازی تشخیص خودکار خواب و آمار برنامه‌ها",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "برای ثبت تایم‌لاین استفاده از گوشی و شناسایی خودکار خواب، دسترسی تاریخچه استفاده (Usage Access) را فعال کنید. تمام داده‌ها کاملاً آفلاین روی گوشی می‌مانند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onGrantPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealCyan,
                    contentColor = MidnightNavy
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grant_usage_permission_button")
            ) {
                Text(
                    text = "اعطای دسترسی Usage Access",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AppUsageSectionCard(
    appUsages: List<AppUsageSummary>,
    totalScreenOnMillis: Long,
    hasPermission: Boolean,
    onOpenVerticalTimeline: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = DeepNavySurface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NavyOutline.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = TealCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "برنامه‌های استفاده‌شده",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (hasPermission) {
                    val totalMins = (totalScreenOnMillis / 60_000L).coerceAtLeast(0L)
                    Text(
                        text = "کل صفحه‌روشن: ${JalaliCalendar.formatDurationShortFa(totalMins)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberUsage
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!hasPermission) {
                Text(
                    text = "پس از فعال‌سازی دسترسی استفاده از برنامه‌ها، جزئیات زمان هر اپلیکیشن در این بخش نمایش داده می‌شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else if (appUsages.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "در این روز فعالیت قابل توجهی برای برنامه‌ها ثبت نشده است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            } else {
                val maxDuration = appUsages.maxOf { it.durationMillis }.coerceAtLeast(1L)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    appUsages.forEachIndexed { index, item ->
                        AppUsageRow(
                            item = item,
                            fraction = (item.durationMillis.toFloat() / maxDuration.toFloat()).coerceIn(0.05f, 1f),
                            isTop = index < 2
                        )
                    }
                }
            }

            if (onOpenVerticalTimeline != null) {
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = onOpenVerticalTimeline,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_vertical_timeline_button")
                ) {
                    Text(
                        text = "مشاهده تایم‌لاین عمودی ساعتی (۰۰:۰۰ تا ۲۳:۵۹)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TealCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun AppUsageRow(
    item: AppUsageSummary,
    fraction: Float,
    isTop: Boolean
) {
    val iconBitmap = remember(item.packageName, item.appIcon) {
        try {
            item.appIcon?.toBitmap(width = 72, height = 72)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
    val mins = (item.durationMillis / 60_000L).coerceAtLeast(1L)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = item.appName,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ElevatedNavy),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = item.appName,
                    tint = TealCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.appName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = JalaliCalendar.formatDurationFa(mins),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isTop) AmberUsage else TealCyan
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isTop) AmberUsage else TealCyan,
                trackColor = ElevatedNavy,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

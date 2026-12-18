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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.KingBed
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.SleepUiState
import com.example.ui.theme.AmberUsage
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldGood
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NavyContainerHigh
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.SleepVioletGlow
import com.example.ui.theme.TealCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.JalaliCalendar
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: SleepUiState,
    onSleepGoalChange: (Int) -> Unit,
    onInactivityThresholdChange: (Int) -> Unit,
    onAutoDetectToggle: (Boolean) -> Unit,
    onSleepOnsetLatencyChange: (Int) -> Unit,
    onBriefWakeGraceChange: (Int) -> Unit,
    onWakeBeforePickupChange: (Int) -> Unit,
    onIgnoreAlarmAppsToggle: (Boolean) -> Unit,
    onTargetScheduleChange: (bedH: Int, bedM: Int, wakeH: Int, wakeM: Int) -> Unit,
    onWindDownBuffersChange: (screenOffMin: Int, inBedMin: Int) -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    val guidance = state.sleepGuidance

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_title") {
                Text(
                    text = "تنظیمات و برنامه خواب",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            // 1. Target Sleep Schedule Card
            item(key = "target_schedule_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = DeepNavySurface,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SleepIndigo.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = SleepVioletGlow,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "برنامه خواب هدف",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = JalaliCalendar.formatDurationShortFa(s.computedScheduleGoalMinutes.toLong()),
                                style = MaterialTheme.typography.labelLarge,
                                color = TealCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "بگویید از چه ساعتی تا چه ساعتی می‌خواهید بخوابید تا برنامه زمان رفتن به رختخواب، کنار گذاشتن گوشی و بستن چشم‌ها را محاسبه کند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactTimeAdjustBox(
                                label = "ساعت خوابیدن هدف",
                                icon = Icons.Rounded.Bedtime,
                                accent = SleepVioletGlow,
                                hour = s.targetBedtimeHour,
                                minute = s.targetBedtimeMinute,
                                onStepMinutes = { delta ->
                                    val total = (s.targetBedtimeHour * 60 + s.targetBedtimeMinute + delta + 1440) % 1440
                                    onTargetScheduleChange(total / 60, total % 60, s.targetWakeHour, s.targetWakeMinute)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("schedule_bedtime_box")
                            )
                            CompactTimeAdjustBox(
                                label = "ساعت بیداری هدف",
                                icon = Icons.Rounded.WbSunny,
                                accent = TealCyan,
                                hour = s.targetWakeHour,
                                minute = s.targetWakeMinute,
                                onStepMinutes = { delta ->
                                    val total = (s.targetWakeHour * 60 + s.targetWakeMinute + delta + 1440) % 1440
                                    onTargetScheduleChange(s.targetBedtimeHour, s.targetBedtimeMinute, total / 60, total % 60)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("schedule_wake_box")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Wind-down buffer sliders
                        SliderSettingRow(
                            icon = Icons.Rounded.PhonelinkErase,
                            accent = AmberUsage,
                            label = "فاصله کنار گذاشتن گوشی تا بستن چشم",
                            valueText = "${JalaliCalendar.formatIntFa(s.screenOffBeforeSleepMinutes)} دقیقه",
                            value = s.screenOffBeforeSleepMinutes.toFloat(),
                            valueRange = 10f..45f,
                            steps = 6,
                            onValueChange = { raw ->
                                val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(10, 45)
                                onWindDownBuffersChange(snapped, s.inBedBeforePhoneOffMinutes)
                            },
                            testTag = "screen_off_buffer_slider"
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        SliderSettingRow(
                            icon = Icons.Rounded.KingBed,
                            accent = SleepVioletGlow,
                            label = "زمان آرامش در رختخواب قبل از خاموشی",
                            valueText = "${JalaliCalendar.formatIntFa(s.inBedBeforePhoneOffMinutes)} دقیقه",
                            value = s.inBedBeforePhoneOffMinutes.toFloat(),
                            valueRange = 0f..30f,
                            steps = 5,
                            onValueChange = { raw ->
                                val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(0, 30)
                                onWindDownBuffersChange(s.screenOffBeforeSleepMinutes, snapped)
                            },
                            testTag = "in_bed_buffer_slider"
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Live computed preview
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MidnightNavy.copy(alpha = 0.72f))
                                .border(1.dp, NavyOutline.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "برنامه محاسبه‌شده امشب:",
                                style = MaterialTheme.typography.labelLarge,
                                color = TealCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• رفتن به رختخواب: ${guidance.goToBedTimeFa}   • کنار گذاشتن گوشی: ${guidance.putPhoneDownTimeFa}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "• بستن چشم‌ها: ${guidance.closeEyesTimeFa}   • خواب عمیق: ${guidance.targetBedtimeFa} تا ${guidance.targetWakeFa}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SleepVioletGlow
                            )
                        }
                    }
                }
            }

            // 2. Manual Sleep Goal Slider
            item(key = "sleep_goal_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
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
                        SliderSettingRow(
                            icon = Icons.Rounded.Flag,
                            accent = TealCyan,
                            label = "هدف خواب روزانه",
                            valueText = JalaliCalendar.formatDurationFa(s.sleepGoalMinutes.toLong()),
                            value = s.sleepGoalMinutes.toFloat(),
                            valueRange = 300f..660f,
                            steps = ((660 - 300) / 30) - 1,
                            onValueChange = { raw ->
                                val snapped = ((raw / 30f).roundToInt() * 30).coerceIn(300, 660)
                                onSleepGoalChange(snapped)
                            },
                            testTag = "sleep_goal_slider"
                        )
                        Text(
                            text = "خط هدف در نمودارهای هفتگی، ۱۰ روزه و ماهانه بر اساس این مقدار نمایش داده می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // 3. Smart Auto-Detection & Alarm Accuracy Card
            item(key = "auto_detect_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = SleepVioletGlow,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "تشخیص هوشمند خواب",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "مدیریت آلارم، تعویق، چک کوتاه و تاخیر خواب",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = s.autoDetectEnabled,
                                onCheckedChange = onAutoDetectToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = TextPrimary,
                                    checkedTrackColor = SleepIndigo,
                                    uncheckedTrackColor = ElevatedNavy
                                ),
                                modifier = Modifier.testTag("auto_detect_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Alarm,
                                    contentDescription = null,
                                    tint = TealCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "تشخیص هوشمند اپ ساعت و آلارم",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "اگر آلارم را قطع کرده و دوباره بخوابید، خواب قطع نمی‌شود.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = s.ignoreAlarmAppsEnabled,
                                enabled = s.autoDetectEnabled,
                                onCheckedChange = onIgnoreAlarmAppsToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MidnightNavy,
                                    checkedTrackColor = TealCyan,
                                    uncheckedTrackColor = ElevatedNavy
                                ),
                                modifier = Modifier.testTag("ignore_alarm_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        SliderSettingRow(
                            icon = Icons.Rounded.Timer,
                            accent = AmberUsage,
                            label = "حداقل زمان بی‌فعالیتی",
                            valueText = JalaliCalendar.formatDurationFa(s.inactivityThresholdMinutes.toLong()),
                            value = s.inactivityThresholdMinutes.toFloat(),
                            valueRange = 30f..180f,
                            steps = 9,
                            enabled = s.autoDetectEnabled,
                            onValueChange = { raw ->
                                val snapped = ((raw / 15f).roundToInt() * 15).coerceIn(30, 180)
                                onInactivityThresholdChange(snapped)
                            },
                            testTag = "inactivity_threshold_slider"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        SliderSettingRow(
                            icon = Icons.Rounded.Bedtime,
                            accent = SleepVioletGlow,
                            label = "تاخیر به خواب رفتن (پس از رها کردن گوشی)",
                            valueText = "${JalaliCalendar.formatIntFa(s.sleepOnsetLatencyMinutes)} دقیقه",
                            value = s.sleepOnsetLatencyMinutes.toFloat(),
                            valueRange = 0f..45f,
                            steps = 8,
                            enabled = s.autoDetectEnabled,
                            onValueChange = { raw ->
                                val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(0, 45)
                                onSleepOnsetLatencyChange(snapped)
                            },
                            testTag = "sleep_latency_slider"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        SliderSettingRow(
                            icon = Icons.Rounded.Alarm,
                            accent = TealCyan,
                            label = "نادیده گرفتن چک کوتاه و تعویق آلارم",
                            valueText = "${JalaliCalendar.formatIntFa(s.briefWakeGraceMinutes)} دقیقه",
                            value = s.briefWakeGraceMinutes.toFloat(),
                            valueRange = 1f..10f,
                            steps = 8,
                            enabled = s.autoDetectEnabled,
                            onValueChange = { raw ->
                                onBriefWakeGraceChange(raw.roundToInt().coerceIn(1, 10))
                            },
                            testTag = "brief_wake_grace_slider"
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        SliderSettingRow(
                            icon = Icons.Rounded.WbSunny,
                            accent = EmeraldGood,
                            label = "فاصله بیداری قبل از دست گرفتن گوشی",
                            valueText = "${JalaliCalendar.formatIntFa(s.wakeBeforePickupMinutes)} دقیقه",
                            value = s.wakeBeforePickupMinutes.toFloat(),
                            valueRange = 0f..15f,
                            steps = 14,
                            enabled = s.autoDetectEnabled,
                            onValueChange = { raw ->
                                onWakeBeforePickupChange(raw.roundToInt().coerceIn(0, 15))
                            },
                            testTag = "wake_before_pickup_slider"
                        )

                        Text(
                            text = "هنگام بیداری با آلارم، زمان دقیق آلارم به عنوان بیداری ثبت می‌شود و اگر اول بیدار شوید و بعد گوشی را بردارید، مقدار بالا از زمان برداشتن گوشی کسر می‌شود.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // 4. Usage Access Status Card
            item(key = "usage_access_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = if (state.usageSnapshot.hasPermission) EmeraldGood else AmberUsage,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "دسترسی تاریخچه استفاده (Usage Stats)",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.usageSnapshot.hasPermission) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldGood,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "فعال است — ردیابی استفاده از برنامه‌ها، آلارم‌ها و سکون گوشی در حال انجام است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldGood
                                )
                            } else {
                                Text(
                                    text = "غیرفعال — برای تشخیص هوشمند خواب و نمایش تایم‌لاین این دسترسی را فعال کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberUsage
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onOpenUsageAccessSettings,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_usage_settings_button")
                        ) {
                            Text(
                                text = if (state.usageSnapshot.hasPermission) "مدیریت دسترسی در تنظیمات سیستم" else "باز کردن تنظیمات Usage Access",
                                color = TealCyan
                            )
                        }
                    }
                }
            }

            // 5. Offline JSON Backup & Restore
            item(key = "backup_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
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
                        Text(
                            text = "پشتیبان‌گیری و بازیابی آفلاین (JSON)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "تمامی بازه‌های خواب، برنامه خواب هدف و تنظیمات دقت تشخیص بدون نیاز به اینترنت روی گوشی ذخیره می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onExportJson,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SleepIndigo,
                                    contentColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_json_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("خروجی JSON")
                            }

                            OutlinedButton(
                                onClick = onImportJson,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("import_json_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = null,
                                    tint = TealCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("بازیابی JSON", color = TealCyan)
                            }
                        }
                    }
                }
            }

            item(key = "offline_badge") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ElevatedNavy.copy(alpha = 0.65f))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "ثبت خواب • ۱۰۰٪ آفلاین و بدون نیاز به اینترنت یا حساب کاربری",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactTimeAdjustBox(
    label: String,
    icon: ImageVector,
    accent: Color,
    hour: Int,
    minute: Int,
    onStepMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ElevatedNavy)
            .border(1.dp, NavyOutline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onStepMinutes(-15) }) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "۱۵ دقیقه قبل",
                    tint = TextPrimary,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(NavyContainerHigh)
                        .padding(2.dp)
                )
            }
            Text(
                text = JalaliCalendar.formatHourMinuteFa(hour, minute),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { onStepMinutes(+15) }) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "۱۵ دقیقه بعد",
                    tint = TextPrimary,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(NavyContainerHigh)
                        .padding(2.dp)
                )
            }
        }
        Text(
            text = "گام‌های ۱۵ دقیقه‌ای",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}

@Composable
private fun SliderSettingRow(
    icon: ImageVector,
    accent: Color,
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    testTag: String,
    enabled: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ElevatedNavy
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

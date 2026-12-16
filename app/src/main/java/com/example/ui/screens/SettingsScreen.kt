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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.SleepUiState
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
import com.example.util.JalaliCalendar
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: SleepUiState,
    onSleepGoalChange: (Int) -> Unit,
    onInactivityThresholdChange: (Int) -> Unit,
    onAutoDetectToggle: (Boolean) -> Unit,
    onOpenUsageAccessSettings: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "settings_title") {
                Text(
                    text = "تنظیمات و پشتیبان‌گیری",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            // Sleep Goal Setting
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = TealCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "هدف خواب روزانه",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = JalaliCalendar.formatDurationFa(state.settings.sleepGoalMinutes.toLong()),
                                style = MaterialTheme.typography.labelLarge,
                                color = TealCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "خط هدف در نمودار هفتگی و امتیاز نظم خواب بر اساس این مقدار محاسبه می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val stepsCount = ((660 - 300) / 30) - 1 // 5h to 11h in 30m steps
                        Slider(
                            value = state.settings.sleepGoalMinutes.toFloat(),
                            onValueChange = { raw ->
                                val snapped = ((raw / 30f).roundToInt() * 30).coerceIn(300, 660)
                                onSleepGoalChange(snapped)
                            },
                            valueRange = 300f..660f,
                            steps = stepsCount,
                            colors = SliderDefaults.colors(
                                thumbColor = TealCyan,
                                activeTrackColor = TealCyan,
                                inactiveTrackColor = ElevatedNavy
                            ),
                            modifier = Modifier.testTag("sleep_goal_slider")
                        )
                    }
                }
            }

            // Auto-detection & Inactivity Threshold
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
                                        text = "تشخیص خودکار خواب",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "پیشنهاد خودکار بازه‌های خاموشی صفحه",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            Switch(
                                checked = state.settings.autoDetectEnabled,
                                onCheckedChange = onAutoDetectToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = TextPrimary,
                                    checkedTrackColor = SleepIndigo,
                                    uncheckedTrackColor = ElevatedNavy
                                ),
                                modifier = Modifier.testTag("auto_detect_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = AmberUsage,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "حداقل زمان بی‌فعالیتی",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = JalaliCalendar.formatDurationFa(state.settings.inactivityThresholdMinutes.toLong()),
                                style = MaterialTheme.typography.labelLarge,
                                color = SleepVioletGlow,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Slider(
                            value = state.settings.inactivityThresholdMinutes.toFloat(),
                            onValueChange = { raw ->
                                val snapped = ((raw / 15f).roundToInt() * 15).coerceIn(30, 180)
                                onInactivityThresholdChange(snapped)
                            },
                            valueRange = 30f..180f,
                            steps = 9, // 30, 45, 60, 75, 90, 105, 120, 135, 150, 165, 180
                            enabled = state.settings.autoDetectEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = SleepVioletGlow,
                                activeTrackColor = SleepIndigo,
                                inactiveTrackColor = ElevatedNavy
                            ),
                            modifier = Modifier.testTag("inactivity_threshold_slider")
                        )

                        Text(
                            text = "بازه‌هایی که صفحه خاموش بوده و گوشی استفاده نشده بیش از این مقدار، روی تایم‌لاین به عنوان خواب احتمالی پیشنهاد می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Usage Access Status Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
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
                                    text = "فعال است — ردیابی استفاده از برنامه‌ها و سکون گوشی در حال انجام است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldGood
                                )
                            } else {
                                Text(
                                    text = "غیرفعال — برای تشخیص خودکار خواب و نمایش آمار برنامه‌ها این دسترسی را فعال کنید.",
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

            // Offline JSON Backup & Restore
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
                            text = "تمامی بازه‌های خواب و تنظیمات شما بدون نیاز به اینترنت و حساب کاربری، روی حافظه گوشی ذخیره می‌شوند. می‌توانید نسخه پشتیبان JSON بگیرید یا بازیابی کنید.",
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

            // Offline privacy badge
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

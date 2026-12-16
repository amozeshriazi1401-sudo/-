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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SleepType
import com.example.ui.SleepEditorState
import com.example.ui.theme.AmberUsage
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DeepNavySurface
import com.example.ui.theme.ElevatedNavy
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepEditorSheet(
    state: SleepEditorState,
    onUpdate: ((SleepEditorState) -> SleepEditorState) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onDelete: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val endTotalMin = state.endHour * 60 + state.endMinute
    val startTotalMin = state.startHour * 60 + state.startMinute
    val isOvernight = startTotalMin >= endTotalMin
    val durationMinutes = if (isOvernight) {
        (24 * 60 - startTotalMin) + endTotalMin
    } else {
        endTotalMin - startTotalMin
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepNavySurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = if (state.editingSessionId == null) "ثبت بازه خواب" else "ویرایش بازه خواب",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Type toggle: Night Sleep vs Daytime Nap
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SleepTypeOptionChip(
                    title = SleepType.NIGHT_SLEEP.persianTitle,
                    icon = Icons.Rounded.NightlightRound,
                    selected = state.type == SleepType.NIGHT_SLEEP,
                    accentColor = SleepVioletGlow,
                    selectedBg = SleepIndigoContainer,
                    onClick = { onUpdate { it.copy(type = SleepType.NIGHT_SLEEP) } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("type_night_sleep")
                )
                SleepTypeOptionChip(
                    title = SleepType.NAP.persianTitle,
                    icon = Icons.Rounded.WbTwilight,
                    selected = state.type == SleepType.NAP,
                    accentColor = TealCyan,
                    selectedBg = TealDeep,
                    onClick = { onUpdate { it.copy(type = SleepType.NAP) } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("type_nap")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Start & End Time Pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimeStepperBox(
                    label = "ساعت خوابیدن",
                    icon = Icons.Rounded.Bedtime,
                    iconTint = SleepVioletGlow,
                    hour = state.startHour,
                    minute = state.startMinute,
                    onHourChange = { delta ->
                        onUpdate {
                            it.copy(startHour = (it.startHour + delta + 24) % 24)
                        }
                    },
                    onMinuteChange = { delta ->
                        onUpdate {
                            val total = (it.startHour * 60 + it.startMinute + delta + 1440) % 1440
                            it.copy(startHour = total / 60, startMinute = total % 60)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                TimeStepperBox(
                    label = "ساعت بیداری",
                    icon = Icons.Rounded.WbSunny,
                    iconTint = TealCyan,
                    hour = state.endHour,
                    minute = state.endMinute,
                    onHourChange = { delta ->
                        onUpdate {
                            it.copy(endHour = (it.endHour + delta + 24) % 24)
                        }
                    },
                    onMinuteChange = { delta ->
                        onUpdate {
                            val total = (it.endHour * 60 + it.endMinute + delta + 1440) % 1440
                            it.copy(endHour = total / 60, endMinute = total % 60)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Live duration preview pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ElevatedNavy)
                    .border(1.dp, NavyOutline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "مدت خواب محاسبه‌شده:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = JalaliCalendar.formatDurationFa(durationMinutes.toLong()),
                        style = MaterialTheme.typography.titleMedium,
                        color = TealCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (isOvernight) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "شروع از شب قبل و بیداری در صبح روز انتخاب‌شده محاسبه می‌شود.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SleepVioletGlow
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sleep Quality Rating
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "کیفیت خواب",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (star in 1..5) {
                        IconButton(
                            onClick = { onUpdate { it.copy(qualityRating = star) } },
                            modifier = Modifier.testTag("quality_star_$star")
                        ) {
                            Icon(
                                imageVector = if (star <= state.qualityRating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "امتیاز $star",
                                tint = if (star <= state.qualityRating) AmberUsage else TextMuted,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = state.note,
                onValueChange = { txt -> onUpdate { it.copy(note = txt) } },
                label = { Text("یادداشت اختیاری") },
                placeholder = { Text("مثلاً: خواب عمیق و بدون بیداری") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SleepIndigo,
                    unfocusedBorderColor = NavyOutline,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = SleepVioletGlow,
                    unfocusedLabelColor = TextSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sleep_note_input")
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.editingSessionId != null) {
                    OutlinedButton(
                        onClick = { onDelete(state.editingSessionId) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("delete_session_in_sheet")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "حذف",
                            tint = CoralAlert,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حذف", color = CoralAlert)
                    }
                }

                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SleepIndigo,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_sleep_session_button")
                ) {
                    Text(
                        text = "ذخیره بازه خواب",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepTypeOptionChip(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    selectedBg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) selectedBg else ElevatedNavy)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accentColor else NavyOutline.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accentColor else TextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) TextPrimary else TextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun TimeStepperBox(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ElevatedNavy)
            .border(1.dp, NavyOutline.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = JalaliCalendar.formatHourMinuteFa(hour, minute),
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ساعت", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row {
                    IconButton(onClick = { onHourChange(-1) }) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "کاهش ساعت",
                            tint = TextPrimary,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(NavyContainerHigh)
                                .padding(3.dp)
                        )
                    }
                    IconButton(onClick = { onHourChange(+1) }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "افزایش ساعت",
                            tint = TextPrimary,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(NavyContainerHigh)
                                .padding(3.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onMinuteChange(-15) }) {
                Text("-۱۵د", style = MaterialTheme.typography.labelMedium, color = TealCyan)
            }
            IconButton(onClick = { onMinuteChange(-5) }) {
                Text("-۵د", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            IconButton(onClick = { onMinuteChange(+5) }) {
                Text("+۵د", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
            IconButton(onClick = { onMinuteChange(+15) }) {
                Text("+۱۵د", style = MaterialTheme.typography.labelMedium, color = TealCyan)
            }
        }
    }
}

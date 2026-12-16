package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.NavyOutline
import com.example.ui.theme.SleepIndigo
import com.example.ui.theme.SleepIndigoContainer
import com.example.ui.theme.SleepVioletGlow
import com.example.ui.theme.TealCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun JalaliDateHeader(
    fullJalaliDate: String,
    relativeLabel: String,
    selectedDayOffset: Int,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onGoToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ElevatedNavy.copy(alpha = 0.78f),
        shape = RoundedCornerShape(22.dp),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NavyOutline.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // In RTL, right chevron goes back in time (روز قبل)
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier.testTag("prev_day_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "روز قبل",
                    tint = TextPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = TealCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = relativeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = TealCyan,
                        fontWeight = FontWeight.Bold
                    )
                    if (selectedDayOffset < 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "بازگشت به امروز",
                            style = MaterialTheme.typography.labelSmall,
                            color = SleepVioletGlow,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(SleepIndigoContainer)
                                .clickable(onClick = onGoToday)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("today_chip_button")
                        )
                    }
                }
                Text(
                    text = fullJalaliDate,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // In RTL, left chevron goes forward in time (روز بعد)
            IconButton(
                onClick = onNextDay,
                enabled = selectedDayOffset < 0,
                modifier = Modifier.testTag("next_day_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "روز بعد",
                    tint = if (selectedDayOffset < 0) TextPrimary else TextMuted.copy(alpha = 0.4f),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

package com.fitness.squatcounter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitness.squatcounter.ui.theme.Rl
import com.fitness.squatcounter.ui.theme.RlBottomBar
import com.fitness.squatcounter.ui.theme.RlSlidersIcon
import com.fitness.squatcounter.ui.theme.RlTab
import com.fitness.squatcounter.ui.theme.rlClickable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The "History" tab: pick a day of this week, see its workouts, compare reps across the week. */
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onOpenToday: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val days = state.days
    val selected = days.firstOrNull { it.dayStartMs == state.selectedDayStartMs }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Rl.Bg)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "History",
                        color = Rl.TextPrimary,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Every move adds up.", color = Rl.TextMuted, fontSize = 13.sp)
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .rlClickable(onClick = onOpenSettings)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Rl.Card),
                    contentAlignment = Alignment.Center
                ) {
                    RlSlidersIcon(color = Rl.TextPrimary, knobBackground = Rl.Card)
                }
            }

            if (selected != null) {
                val monthLabel = monthLabelOf(selected.dayStartMs)

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = monthLabel,
                    color = Rl.TextMuted,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )

                Spacer(modifier = Modifier.height(10.dp))
                WeekStrip(
                    days = days,
                    selectedStartMs = selected.dayStartMs,
                    onSelect = { viewModel.selectDay(it) }
                )

                Spacer(modifier = Modifier.height(16.dp))
                RepsCard(day = selected, days = days, onSelect = { viewModel.selectDay(it) })

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        title = "Earned time",
                        value = earnedLabel(selected.earnedSeconds),
                        caption = "Screen time unlocked",
                        valueColor = Rl.AccentText,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Total reps",
                        value = "${selected.reps}",
                        caption = "Workout reps completed",
                        valueColor = Rl.AccentText,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Workouts",
                        color = Rl.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(text = selected.shortLabel, color = Rl.TextMuted, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(12.dp))
                if (selected.workouts.isEmpty()) {
                    EmptyDayCard(isFuture = selected.isFuture)
                } else {
                    for (workout in selected.workouts) {
                        HistoryWorkoutRow(workout)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        RlBottomBar(
            selected = RlTab.HISTORY,
            onSelect = { tab -> if (tab == RlTab.TODAY) onOpenToday() }
        )
    }
}

private fun monthLabelOf(dayStartMs: Long): String =
    SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        .format(Date(dayStartMs))
        .uppercase(Locale.getDefault())

private fun earnedLabel(seconds: Int): String = when {
    seconds >= 60 -> "${seconds / 60} min"
    seconds > 0 -> "$seconds s"
    else -> "0 min"
}

@Composable
private fun WeekStrip(
    days: List<HistoryDay>,
    selectedStartMs: Long,
    onSelect: (Long) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        for (day in days) {
            val isSelected = day.dayStartMs == selectedStartMs
            val hasActivity = day.reps > 0 || day.earnedSeconds > 0
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .width(40.dp)
                        .rlClickable { onSelect(day.dayStartMs) }
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) Rl.Accent else Color.Transparent)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = day.weekdayLabel,
                        color = if (isSelected) Rl.OnAccent else Rl.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${day.dayOfMonth}",
                        color = if (isSelected) Rl.OnAccent else Rl.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    !hasActivity -> Color.Transparent
                                    isSelected -> Rl.OnAccent
                                    else -> Rl.TextMuted
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun RepsCard(
    day: HistoryDay,
    days: List<HistoryDay>,
    onSelect: (Long) -> Unit
) {
    val maxReps = days.maxOfOrNull { it.reps } ?: 0
    val weekTotal = days.sumOf { it.reps }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Rl.Card)
            .padding(16.dp)
    ) {
        Text(
            text = "Daily reps",
            color = Rl.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = day.fullLabel, color = Rl.TextMuted, fontSize = 12.sp)

        Spacer(modifier = Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "${day.reps}",
                color = Rl.TextPrimary,
                fontSize = 44.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "reps",
                color = Rl.TextMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 9.dp)
            )
        }
        Text(
            text = if (day.isFuture) "This day is still ahead." else "$weekTotal reps this week",
            color = Rl.TextMuted,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (d in days) {
                val isSelected = d.dayStartMs == day.dayStartMs
                val barHeight = (if (maxReps == 0 || d.isFuture) {
                    4f
                } else {
                    maxOf(4f, 92f * d.reps / maxReps)
                }).dp
                val barColor = when {
                    d.isFuture -> Rl.CardHigh
                    isSelected -> Rl.Accent
                    else -> Rl.Accent.copy(alpha = 0.35f)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .rlClickable { onSelect(d.dayStartMs) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (d.reps > 0) {
                        Text(
                            text = "${d.reps}",
                            color = if (isSelected) Rl.TextPrimary else Rl.TextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(barHeight)
                            .clip(RoundedCornerShape(6.dp))
                            .background(barColor)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = d.weekdayLabel,
                        color = if (isSelected) Rl.TextPrimary else Rl.TextMuted,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    caption: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Rl.Card)
            .padding(14.dp)
    ) {
        Text(text = title, color = Rl.TextMuted, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = caption, color = Rl.TextMuted, fontSize = 11.sp)
    }
}

@Composable
private fun EmptyDayCard(isFuture: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Rl.Card)
            .padding(16.dp)
    ) {
        Text(
            text = if (isFuture) "A fresh day ahead." else "No workouts logged.",
            color = Rl.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (isFuture) {
                "Your completed workouts will appear here. Move a little. Earn a little."
            } else {
                "Do a workout to earn screen time."
            },
            color = Rl.TextMuted,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun HistoryWorkoutRow(workout: HistoryWorkout) {
    val detail = if (workout.type.isHold) {
        "${workout.units * 5} sec held"
    } else {
        "${workout.units} reps completed"
    }
    val reward = if (workout.earnedSeconds >= 60) {
        "+${workout.earnedSeconds / 60} min"
    } else {
        "+${workout.earnedSeconds} s"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Rl.Card)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = workout.type.label,
                color = Rl.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(text = detail, color = Rl.TextMuted, fontSize = 12.sp)
        }
        Text(
            text = reward,
            color = Rl.Good,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
package com.fitness.squatcounter.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitness.squatcounter.domain.ExerciseType
import com.fitness.squatcounter.ui.theme.Rl
import com.fitness.squatcounter.ui.theme.RlBottomBar
import com.fitness.squatcounter.ui.theme.RlRingGlyph
import com.fitness.squatcounter.ui.theme.RlSlidersIcon
import com.fitness.squatcounter.ui.theme.RlTab
import com.fitness.squatcounter.ui.theme.rlClickable
import kotlinx.coroutines.delay

/**
 * The "Today" tab: screen time available, today's locked apps and the workouts.
 *
 * Backend used (through [TodayViewModel]): credit balance, per-app free time, the user's
 * levels and the reward for a max-effort set.
 */
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onSelectExercise: (ExerciseType) -> Unit,
    onOpenSettings: () -> Unit,
    onManageApps: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    // The blocker service changes free time in the background, so re-read while visible.
    LaunchedEffect(Unit) {
        while (true) {
            viewModel.refresh()
            delay(3_000L)
        }
    }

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
            Header(onOpenSettings)

            Spacer(modifier = Modifier.height(20.dp))
            HeroCard(balanceSeconds = state.balanceSeconds, capSeconds = state.dailyCapSeconds)

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today’s apps",
                    color = Rl.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Manage",
                    color = Rl.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .rlClickable(onClick = onManageApps)
                        .clip(RoundedCornerShape(50))
                        .background(Rl.Card)
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            AppsCard(
                apps = state.apps,
                balanceSeconds = state.balanceSeconds,
                onManageApps = onManageApps
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Free allowances reset at midnight.",
                color = Rl.TextMuted,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Workouts",
                color = Rl.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Your effort. Your pace. Your reward.",
                color = Rl.TextMuted,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(12.dp))
            for (workout in state.workouts) {
                WorkoutRow(workout = workout, onClick = { onSelectExercise(workout.type) })
                Spacer(modifier = Modifier.height(12.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        RlBottomBar(
            selected = RlTab.TODAY,
            onSelect = { tab -> if (tab == RlTab.HISTORY) onOpenHistory() }
        )
    }
}

@Composable
private fun Header(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "RepLock",
                color = Rl.TextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Less scrolling. More moving.",
                color = Rl.TextMuted,
                fontSize = 13.sp
            )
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
}

@Composable
private fun HeroCard(balanceSeconds: Int, capSeconds: Int) {
    val bigNumber = if (balanceSeconds >= 60) "${balanceSeconds / 60}" else "$balanceSeconds"
    val unit = if (balanceSeconds >= 60) "min" else "sec"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Rl.Card)
            .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AccentRing(
                progress = if (capSeconds > 0) balanceSeconds / capSeconds.toFloat() else 0f,
                diameter = 104.dp,
                stroke = 7.dp
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = bigNumber,
                        color = Rl.TextPrimary,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(text = unit, color = Rl.TextMuted, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.width(22.dp))

            Column {
                Text(
                    text = "Screen time available",
                    color = Rl.TextPrimary,
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (balanceSeconds > 0) {
                        "Ready for your locked apps"
                    } else {
                        "Do a workout to earn time"
                    },
                    color = if (balanceSeconds > 0) Rl.Good else Rl.AccentText,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.widthIn(max = 112.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Full day · ${capSeconds / 60} min",
                color = Rl.TextMuted,
                fontSize = 12.sp
            )
            Text(text = "Resets at midnight", color = Rl.TextMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun AccentRing(
    progress: Float,
    diameter: Dp,
    stroke: Dp,
    content: @Composable BoxScope.() -> Unit
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 900)
    )
    Box(modifier = Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(diameter)) {
            val strokePx = stroke.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = Rl.CardHigh,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (animated > 0.001f) {
                drawArc(
                    color = Rl.Accent,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

@Composable
private fun AppsCard(
    apps: List<TodayApp>,
    balanceSeconds: Int,
    onManageApps: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Rl.Card)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (apps.isEmpty()) {
            Text(
                text = "No apps locked yet. Tap Manage to choose the apps to limit.",
                color = Rl.TextMuted,
                fontSize = 13.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .rlClickable(onClick = onManageApps)
                    .padding(vertical = 14.dp)
            )
        } else {
            for (app in apps) {
                AppRow(app = app, balanceSeconds = balanceSeconds)
            }
        }
    }
}

@Composable
private fun AppRow(app: TodayApp, balanceSeconds: Int) {
    val status = when {
        app.freeLeftSeconds > 0 -> "${(app.freeLeftSeconds + 59) / 60} min left"
        balanceSeconds > 0 -> "Using credits"
        else -> "Locked"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Rl.CardHigh),
            contentAlignment = Alignment.Center
        ) {
            val icon = app.icon
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            } else {
                RlRingGlyph(color = Rl.TextPrimary)
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                color = Rl.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${app.usedSeconds / 60} of ${app.limitSeconds / 60} min",
                color = Rl.TextMuted,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = status,
            color = Rl.AccentText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun WorkoutRow(workout: TodayWorkout, onClick: () -> Unit) {
    val reward = if (workout.rewardSeconds >= 60) {
        "+${workout.rewardSeconds / 60} min"
    } else {
        "+${workout.rewardSeconds} s"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .rlClickable(onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(Rl.Card)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = workout.type.label,
                color = Rl.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(text = workout.subtitle, color = Rl.TextMuted, fontSize = 12.sp)
        }
        Text(
            text = "$reward  ›",
            color = Rl.Good,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
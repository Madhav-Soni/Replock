package com.replock.app.settings.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.replock.app.core.designsystem.Rl
import com.replock.app.core.designsystem.RlRingGlyph
import com.replock.app.core.designsystem.ThemeStore
import com.replock.app.core.designsystem.rlClickable
import com.replock.app.exercise.model.ExerciseType

// ---------------------------------------------------------------------------------------------
// Settings
// ---------------------------------------------------------------------------------------------

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onAddApps: () -> Unit,
    onAllowance: () -> Unit,
    onProfile: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    SettingsPage(
        title = "Settings",
        subtitle = "A little more control. A little less scrolling.",
        onBack = onBack,
        footer = {
            Text(
                text = "RepLock · Less scrolling. More moving.",
                color = Rl.TextMuted,
                fontSize = 11.sp
            )
        }
    ) {
        if (!state.serviceEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .rlClickable {
                        context.startActivity(
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(Rl.Card)
                    .padding(16.dp)
            ) {
                Text(
                    text = "Blocking is off",
                    color = Rl.AccentText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Tap to turn on RepLock in Accessibility settings. Without it, apps are not locked.",
                    color = Rl.TextMuted,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        SectionTitle("Blocked apps", "Pause these apps when your time runs out.")
        Spacer(modifier = Modifier.height(12.dp))

        if (state.blockedApps.isEmpty()) {
            Text(
                text = if (state.loadingApps) "Loading apps…" else "No apps blocked yet.",
                color = Rl.TextMuted,
                fontSize = 13.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Rl.Card)
                    .padding(16.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Rl.Card)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                for (app in state.blockedApps) {
                    val due = app.pendingRemovalDueMs
                    val subtitle = if (due != null) {
                        val hours = maxOf(1L, (due - state.trustedNowMs + 3_599_999L) / 3_600_000L)
                        "Turning off in $hours h"
                    } else {
                        "${minutesLabel(app.limitSeconds / 60)} free daily"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                color = Rl.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(text = subtitle, color = Rl.TextMuted, fontSize = 11.sp)
                        }
                        RlSwitch(
                            checked = true,
                            onChange = { on ->
                                // The switch is on while the app is blocked, even during a pending removal.
                                viewModel.setBlocked(app.packageName, if (due != null) true else on)
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .rlClickable(onClick = onAddApps)
                .clip(RoundedCornerShape(16.dp))
                .background(Rl.Accent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+  Add blocked apps",
                color = Rl.OnAccent,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        NavRow("Daily allowance", "Choose free minutes for each app", onAllowance)
        Spacer(modifier = Modifier.height(12.dp))
        NavRow("Your profile", "Your levels and rewards", onProfile)

        Spacer(modifier = Modifier.height(24.dp))
        SectionTitle("Appearance", null)
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Rl.Card)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ThemeOption(
                label = "Dark",
                selected = Rl.isDark,
                onClick = { ThemeStore.set(context, true) },
                modifier = Modifier.weight(1f)
            )
            ThemeOption(
                label = "Light",
                selected = !Rl.isDark,
                onClick = { ThemeStore.set(context, false) },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Add blocked apps
// ---------------------------------------------------------------------------------------------

@Composable
fun AddBlockedAppsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var selected by remember { mutableStateOf(setOf<String>()) }

    SettingsPage(
        title = "Add blocked apps",
        subtitle = "Choose the distractions you want to pause.",
        onBack = onBack,
        footer = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .rlClickable {
                        viewModel.addApps(selected)
                        onBack()
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(Rl.Accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (selected.isEmpty()) "Save selection" else "Save selection (${selected.size})",
                    color = Rl.OnAccent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Rl.Card)
                .padding(16.dp)
        ) {
            Text(
                text = "Make space for better habits",
                color = Rl.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Your existing blocked apps stay unchanged.",
                color = Rl.TextMuted,
                fontSize = 11.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        SectionTitle("Available apps", null)
        Spacer(modifier = Modifier.height(12.dp))

        if (state.availableApps.isEmpty()) {
            Text(
                text = if (state.loadingApps) "Loading apps…" else "No other apps found.",
                color = Rl.TextMuted,
                fontSize = 13.sp
            )
        }
        for (app in state.availableApps) {
            val isChecked = app.packageName in selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .rlClickable {
                        selected = if (isChecked) selected - app.packageName else selected + app.packageName
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(Rl.Card)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconBox(app.icon)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = app.label,
                    color = Rl.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                RlCheck(isChecked)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Daily allowance
// ---------------------------------------------------------------------------------------------

@Composable
fun DailyAllowanceScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    SettingsPage(
        title = "Daily allowance",
        subtitle = "Free minutes per app. They reset at midnight.",
        onBack = onBack
    ) {
        if (state.blockedApps.isEmpty()) {
            Text(
                text = "Add blocked apps first, then set a free daily time for each.",
                color = Rl.TextMuted,
                fontSize = 13.sp
            )
        }
        for (app in state.blockedApps) {
            val minutes = app.limitSeconds / 60
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Rl.Card)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIconBox(app.icon)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        color = Rl.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${minutesLabel(minutes)} free daily",
                        color = Rl.TextMuted,
                        fontSize = 11.sp
                    )
                }
                Stepper(
                    onMinus = { viewModel.setLimitMinutes(app.packageName, minutes - 5) },
                    onPlus = { viewModel.setLimitMinutes(app.packageName, minutes + 5) }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Your profile (levels)
// ---------------------------------------------------------------------------------------------

@Composable
fun ProfileScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    SettingsPage(
        title = "Your profile",
        subtitle = "How many can you do in one go?",
        onBack = onBack
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Rl.Card)
                .padding(16.dp)
        ) {
            Text(
                text = "Answer honestly",
                color = Rl.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "A full max-effort set earns the same time for everyone, so each rep pays more " +
                    "when your level is lower. Very low answers are capped, and your real counts " +
                    "raise your level automatically.",
                color = Rl.TextMuted,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.height(16.dp))

        for (row in state.levels) {
            val step = if (row.type.isHold) 5 else 1
            val unit = if (row.type.isHold) "sec" else "reps"
            val perUnitText = if (row.type.isHold) {
                "${durationLabel(row.secondsPerUnit)} per 5 s held"
            } else {
                "${durationLabel(row.secondsPerUnit)} per rep"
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
                        text = "${row.type.label} · ${row.value} $unit",
                        color = Rl.TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Full set = ${durationLabel(row.fullSetSeconds)} · $perUnitText",
                        color = Rl.TextMuted,
                        fontSize = 11.sp
                    )
                    val pending = row.pendingLowerTo
                    if (pending != null) {
                        Text(
                            text = "Lowers to $pending $unit after the cooling-off",
                            color = Rl.AccentText,
                            fontSize = 11.sp
                        )
                    }
                }
                Stepper(
                    onMinus = {
                        viewModel.setLevel(row.type, (row.value - step).coerceIn(row.min, row.max))
                    },
                    onPlus = {
                        viewModel.setLevel(row.type, (row.value + step).coerceIn(row.min, row.max))
                    }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsPage(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Rl.Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .rlClickable(onClick = onBack)
                        .clip(CircleShape)
                        .background(Rl.Card),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "‹",
                        color = Rl.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    color = Rl.TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = subtitle, color = Rl.TextMuted, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(20.dp))
            content()
        }
        if (footer != null) {
            Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                footer()
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String?) {
    Text(
        text = title,
        color = Rl.TextPrimary,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold
    )
    if (subtitle != null) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = subtitle, color = Rl.TextMuted, fontSize = 12.sp)
    }
}

@Composable
private fun NavRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .rlClickable(onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(Rl.Card)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Rl.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(text = subtitle, color = Rl.TextMuted, fontSize = 11.sp)
        }
        Text(text = "›", color = Rl.AccentText, fontSize = 22.sp)
    }
}

@Composable
private fun ThemeOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fill by animateColorAsState(
        targetValue = if (selected) Rl.Accent else Color.Transparent,
        animationSpec = tween(durationMillis = 220),
        label = "themeOption"
    )
    Box(
        modifier = modifier
            .height(44.dp)
            .rlClickable(onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .background(fill),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Rl.OnAccent else Rl.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun RlSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val knobOffset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        animationSpec = tween(durationMillis = 200),
        label = "knob"
    )
    Box(
        modifier = Modifier
            .width(52.dp)
            .height(30.dp)
            .rlClickable { onChange(!checked) }
            .clip(RoundedCornerShape(50))
            .background(if (checked) Rl.Accent else Rl.CardHigh)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(start = knobOffset)
                .size(24.dp)
                .align(Alignment.CenterStart)
                .clip(CircleShape)
                .background(if (checked) Rl.OnAccent else Rl.TextMuted)
        )
    }
}

@Composable
private fun RlCheck(checked: Boolean) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (checked) Rl.Accent else Rl.CardHigh),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Text(
                text = "✓",
                color = Rl.OnAccent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun Stepper(onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepButton("−", onMinus)
        StepButton("+", onPlus)
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .rlClickable(onClick = onClick)
            .clip(RoundedCornerShape(10.dp))
            .background(Rl.CardHigh),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Rl.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun AppIconBox(icon: androidx.compose.ui.graphics.ImageBitmap?) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Rl.CardHigh),
        contentAlignment = Alignment.Center
    ) {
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
}

private fun minutesLabel(minutes: Int): String =
    if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60} h" else "$minutes min"

private fun durationLabel(seconds: Int): String = when {
    seconds >= 60 && seconds % 60 == 0 -> "${seconds / 60} min"
    seconds >= 60 -> "${seconds / 60} min ${seconds % 60} s"
    else -> "$seconds s"
}

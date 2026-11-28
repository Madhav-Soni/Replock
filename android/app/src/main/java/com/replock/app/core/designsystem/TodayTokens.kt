package com.replock.app.core.designsystem

import android.content.Context
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.replock.app.exercise.model.ExerciseType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Colors of the app, for the two themes (dark and light). Every screen reads these inside
 * composables, so changing [isDark] repaints the whole app at once.
 * [Accent] is the pale blue used for fills. Use [AccentText] when the accent is text on a card,
 * and [OnAccent] for text or icons drawn on top of an [Accent] fill.
 */
object Rl {
    /** True = dark theme, false = light theme. Changed from Settings and saved by [ThemeStore]. */
    var isDark by mutableStateOf(true)

    val Bg: Color get() = if (isDark) Color(0xFF0C0D0F) else Color(0xFFF3F5F8)
    val Card: Color get() = if (isDark) Color(0xFF191B1F) else Color(0xFFFFFFFF)
    val CardHigh: Color get() = if (isDark) Color(0xFF2C2E33) else Color(0xFFE5E8ED)
    val Accent: Color = Color(0xFFB4D8FB)
    val AccentText: Color get() = if (isDark) Color(0xFFB4D8FB) else Color(0xFF1F5E9E)
    val OnAccent: Color = Color(0xFF0C0D0F)
    val TextPrimary: Color get() = if (isDark) Color(0xFFF5F5F6) else Color(0xFF111418)
    val TextMuted: Color get() = if (isDark) Color(0xFF9A9FA8) else Color(0xFF677080)
    val Good: Color get() = if (isDark) Color(0xFF9DCFAB) else Color(0xFF2E7D4F)
}

/** Remembers the chosen theme on the phone. Only two choices: dark or light. */
object ThemeStore {
    private const val PREFS = "replock_theme"
    private const val KEY_DARK = "dark"

    /** Call once at startup, before the first screen is drawn. Defaults to dark. */
    fun load(context: Context) {
        Rl.isDark = try {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_DARK, true)
        } catch (_: Exception) {
            true
        }
    }

    fun set(context: Context, dark: Boolean) {
        Rl.isDark = dark
        try {
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_DARK, dark)
                .apply()
        } catch (_: Exception) {
            // The choice still applies until the app closes.
        }
    }
}

/**
 * A tap target with press feedback: the element shrinks slightly and springs back, like in
 * most phone apps. Taps closer together than 350 ms are ignored, so a double tap cannot
 * open a screen twice. Put it BEFORE .clip/.background so the whole card scales.
 */
fun Modifier.rlClickable(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val lastClickAt = remember { longArrayOf(0L) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = if (pressed) 0.92f else 1f
        }
        .clickable(interactionSource = source, indication = null) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastClickAt[0] > 350L) {
                lastClickAt[0] = now
                onClick()
            }
        }
}

enum class RlTab { TODAY, HISTORY }

/** Bottom navigation: icon above label, accent underline under the selected tab. */
@Composable
fun RlBottomBar(
    selected: RlTab,
    onSelect: (RlTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Rl.Card)
            .navigationBarsPadding()
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(68.dp)) {
            RlTabItem(
                label = "Today",
                selected = selected == RlTab.TODAY,
                onClick = { onSelect(RlTab.TODAY) }
            ) { tint -> RlGridIcon(tint) }
            RlTabItem(
                label = "History",
                selected = selected == RlTab.HISTORY,
                onClick = { onSelect(RlTab.HISTORY) }
            ) { tint -> RlHistoryIcon(tint) }
        }
    }
}

@Composable
private fun RowScope.RlTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (selected) Rl.TextPrimary else Rl.TextMuted,
        animationSpec = tween(durationMillis = 200),
        label = "tabTint"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 36.dp else 0.dp,
        animationSpec = tween(durationMillis = 240),
        label = "tabIndicator"
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .rlClickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(tint)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .width(indicatorWidth)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Rl.Accent)
        )
    }
}

/** Four outlined rounded squares (the "Today" tab icon). */
@Composable
fun RlGridIcon(color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier = modifier) {
        val s = size.width
        val stroke = Stroke(width = s * 0.083f)
        val box = s * 0.30f
        val corner = CornerRadius(s * 0.07f)
        val near = s * 0.15f
        val far = s * 0.55f
        for (x in listOf(near, far)) {
            for (y in listOf(near, far)) {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(box, box),
                    cornerRadius = corner,
                    style = stroke
                )
            }
        }
    }
}

/** A clock with a counter-clockwise arrow (the "History" tab icon). */
@Composable
fun RlHistoryIcon(color: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier = modifier) {
        val s = size.width
        val sw = s * 0.09f
        val center = Offset(s * 0.55f, s * 0.5f)
        val r = s * 0.33f

        drawArc(
            color = color,
            startAngle = 205f,
            sweepAngle = 320f,
            useCenter = false,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(2f * r, 2f * r),
            style = Stroke(width = sw, cap = StrokeCap.Round)
        )

        // Arrow head in the gap on the left side of the circle.
        val tip = Offset(center.x - r, center.y)
        drawLine(color, tip, Offset(tip.x + s * 0.10f, tip.y - s * 0.10f), sw, StrokeCap.Round)
        drawLine(color, tip, Offset(tip.x + s * 0.10f, tip.y + s * 0.10f), sw, StrokeCap.Round)

        // Clock hands.
        drawLine(color, center, Offset(center.x, center.y - s * 0.17f), sw, StrokeCap.Round)
        drawLine(color, center, Offset(center.x + s * 0.12f, center.y + s * 0.07f), sw, StrokeCap.Round)
    }
}

/** Two sliders (the settings button icon). */
@Composable
fun RlSlidersIcon(
    color: Color,
    knobBackground: Color,
    modifier: Modifier = Modifier.size(24.dp)
) {
    Canvas(modifier = modifier) {
        val s = size.width
        val sw = s * 0.085f
        val y1 = s * 0.34f
        val y2 = s * 0.66f
        val knob = s * 0.13f

        drawLine(color, Offset(s * 0.12f, y1), Offset(s * 0.88f, y1), sw, StrokeCap.Round)
        drawLine(color, Offset(s * 0.12f, y2), Offset(s * 0.88f, y2), sw, StrokeCap.Round)

        val k1 = Offset(s * 0.64f, y1)
        val k2 = Offset(s * 0.36f, y2)
        drawCircle(color = knobBackground, radius = knob, center = k1)
        drawCircle(color = color, radius = knob, center = k1, style = Stroke(width = sw))
        drawCircle(color = knobBackground, radius = knob, center = k2)
        drawCircle(color = color, radius = knob, center = k2, style = Stroke(width = sw))
    }
}

/** Plain ring, used as the placeholder when an app's own icon cannot be loaded. */
@Composable
fun RlRingGlyph(color: Color, modifier: Modifier = Modifier.size(18.dp)) {
    Canvas(modifier = modifier) {
        val s = size.width
        drawCircle(
            color = color,
            radius = s * 0.40f,
            center = Offset(s / 2f, s / 2f),
            style = Stroke(width = s * 0.14f)
        )
    }
}

/** Angle helper kept for icon tweaks. */
internal fun pointOnCircle(center: Offset, radius: Float, degrees: Float): Offset {
    val rad = degrees * (PI / 180.0).toFloat()
    return Offset(center.x + radius * cos(rad), center.y + radius * sin(rad))
}

package com.fitness.squatcounter.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Colors of the new design (sampled from the Figma frames). The orange of the original
 * design is replaced by the pale blue [Accent].
 */
object Rl {
    val Bg = Color(0xFF0C0D0F)
    val Card = Color(0xFF191B1F)
    val CardHigh = Color(0xFF2C2E33)
    val Accent = Color(0xFFB4D8FB)
    val TextPrimary = Color(0xFFF5F5F6)
    val TextMuted = Color(0xFF9A9FA8)
    val Good = Color(0xFF9DCFAB)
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
    val tint = if (selected) Rl.TextPrimary else Rl.TextMuted
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(onClick = onClick),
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
                .width(36.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(if (selected) Rl.Accent else Color.Transparent)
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
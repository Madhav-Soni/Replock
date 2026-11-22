package com.fitness.squatcounter.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitness.squatcounter.ui.theme.Rl

/**
 * Shown for about a second when the app opens, then fades away to reveal Today.
 * It has no button. It swallows touches so nothing underneath is tapped by accident.
 */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 500)
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Rl.Bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RepLockLogo(modifier = Modifier.size(112.dp))
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "RepLock",
                color = Rl.TextPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Less scrolling. More moving.",
                color = Rl.TextMuted,
                fontSize = 13.sp
            )
        }

        Text(
            text = "Move your body. Earn your screen time.",
            color = Rl.TextMuted,
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .alpha(alpha)
                .navigationBarsPadding()
                .padding(bottom = 40.dp)
        )
    }
}

/** An approximation of the logo: a black tile with a lightning bolt in the accent color. */
@Composable
fun RepLockLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.width

        drawRoundRect(
            color = Color.Black,
            size = Size(s, s),
            cornerRadius = CornerRadius(s * 0.25f)
        )
        drawRoundRect(
            color = Rl.CardHigh,
            topLeft = Offset(s * 0.14f, s * 0.14f),
            size = Size(s * 0.72f, s * 0.72f),
            cornerRadius = CornerRadius(s * 0.18f),
            style = Stroke(width = s * 0.012f)
        )

        val bolt = Path().apply {
            moveTo(s * 0.60f, s * 0.20f)
            lineTo(s * 0.38f, s * 0.56f)
            lineTo(s * 0.52f, s * 0.56f)
            lineTo(s * 0.44f, s * 0.82f)
            lineTo(s * 0.72f, s * 0.44f)
            lineTo(s * 0.57f, s * 0.44f)
            lineTo(s * 0.68f, s * 0.20f)
            close()
        }
        drawPath(path = bolt, color = Rl.Accent)
        drawPath(
            path = bolt,
            color = Rl.Accent,
            style = Stroke(width = s * 0.03f, join = StrokeJoin.Round)
        )
    }
}
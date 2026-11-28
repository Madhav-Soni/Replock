package com.replock.app.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

fun screenTransition(from: AppScreen, to: AppScreen): ContentTransform {
    val ms = 320
    return when {
        to.depth > from.depth ->
            (slideInHorizontally(tween(ms, easing = FastOutSlowInEasing)) { it / 4 } +
                fadeIn(tween(ms))) togetherWith
                (slideOutHorizontally(tween(ms, easing = FastOutSlowInEasing)) { -it / 6 } +
                    fadeOut(tween(ms / 2)))
        to.depth < from.depth ->
            (slideInHorizontally(tween(ms, easing = FastOutSlowInEasing)) { -it / 6 } +
                fadeIn(tween(ms))) togetherWith
                (slideOutHorizontally(tween(ms, easing = FastOutSlowInEasing)) { it / 4 } +
                    fadeOut(tween(ms / 2)))
        else ->
            (fadeIn(tween(260, delayMillis = 60)) + scaleIn(tween(260, delayMillis = 60), 0.98f)) togetherWith
                (fadeOut(tween(160)) + scaleOut(tween(160), 0.98f))
    }
}

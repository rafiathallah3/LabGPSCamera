package com.annonymous.gambartulis.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * Animates rotation along the shortest angular path so rotating from -90° to 180° turns
 * 90° smoothly instead of spinning 270° around the circle.
 */
@Composable
fun rememberShortestRotationAngle(targetDegrees: Float, durationMillis: Int = 220): State<Float> {
    var accumulatedAngle by remember { mutableFloatStateOf(targetDegrees) }

    val delta = ((targetDegrees - accumulatedAngle) % 360f + 540f) % 360f - 180f
    val nextAngle = accumulatedAngle + delta

    SideEffect {
        accumulatedAngle = nextAngle
    }

    return animateFloatAsState(
        targetValue = nextAngle,
        animationSpec = tween(durationMillis = durationMillis),
        label = "shortestRotationAngle"
    )
}

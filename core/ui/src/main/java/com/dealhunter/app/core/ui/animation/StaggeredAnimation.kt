package com.dealhunter.app.core.ui.animation

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale

@Composable
fun StaggeredItem(
    index: Int,
    modifier: Modifier = Modifier,
    delayPerItem: Int = 50,
    durationMillis: Int = 300,
    easing: Easing = FastOutSlowInEasing,
    content: @Composable () -> Unit,
) {
    val visibleState =
        remember {
            MutableTransitionState(false).apply { targetState = true }
        }
    val transition = updateTransition(visibleState, label = "staggered_item_$index")
    val alpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis, delayMillis = index * delayPerItem, easing = easing) },
        label = "alpha_$index",
    ) { visible -> if (visible) 1f else 0f }
    val scale by transition.animateFloat(
        transitionSpec = { tween(durationMillis, delayMillis = index * delayPerItem, easing = easing) },
        label = "scale_$index",
    ) { visible -> if (visible) 1f else 0.92f }
    Box(modifier = modifier.alpha(alpha).scale(scale)) {
        content()
    }
}

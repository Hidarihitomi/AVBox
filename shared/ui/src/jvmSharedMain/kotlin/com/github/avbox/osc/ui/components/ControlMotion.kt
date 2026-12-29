package com.github.avbox.osc.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.DrawableResource

// One timeline keeps foreground, fill and border in sync, including rapid reversals.
@Composable
fun selectionProgress(selected: Boolean): Float = animateFloatAsState(
    targetValue = if (selected) 1f else 0f,
    animationSpec = motionEffectsSpec(),
    label = "controlSelection",
).value

@Composable
fun ControlVisibility(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(140)) + scaleIn(tween(190), initialScale = 0.72f),
        exit = fadeOut(tween(110)) + scaleOut(tween(130), targetScale = 0.8f),
        label = "controlVisibility",
    ) { content() }
}

// Keep the clickable and its description on the stable parent during the icon swap.
@Composable
fun ControlIconTransition(
    icon: DrawableResource,
    modifier: Modifier = Modifier,
    content: @Composable (DrawableResource) -> Unit,
) {
    AnimatedContent(
        targetState = icon,
        modifier = modifier,
        contentAlignment = Alignment.Center,
        transitionSpec = {
            (fadeIn(tween(135, delayMillis = 45)) + scaleIn(tween(185), initialScale = 0.76f)) togetherWith
                (fadeOut(tween(95)) + scaleOut(tween(120), targetScale = 0.8f))
        },
        label = "controlIcon",
    ) { current -> content(current) }
}

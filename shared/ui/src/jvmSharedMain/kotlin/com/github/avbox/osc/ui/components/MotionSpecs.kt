package com.github.avbox.osc.ui.components

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

// Match COUI's spring response for shared Compose content. Color and opacity never overshoot.
fun <T> motionFastSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.96f, stiffness = 630f)

fun <T> motionSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.94f, stiffness = 395f)

fun <T> motionSlowSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 220f)

fun <T> motionEffectsSpec(): FiniteAnimationSpec<T> = tween(180, easing = FastOutSlowInEasing)

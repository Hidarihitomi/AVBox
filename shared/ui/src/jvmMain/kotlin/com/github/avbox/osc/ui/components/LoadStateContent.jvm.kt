package com.github.avbox.osc.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private val EmptyIconContainerSize = 96.dp

private val EmptyIconSize = 40.dp

private const val EmptyIconEnterScale = 0.8f

private const val EmptyIconEnterRotationDeg = 360f

private val EmptyIconScaleSpec = spring<Float>(dampingRatio = 0.8f, stiffness = 24f)

private val EmptyIconRotateSpec = tween<Float>(durationMillis = 900, easing = LinearOutSlowInEasing)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal actual fun LoadStateBadge(iconRes: DrawableResource) {
    val effectsSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val appear = remember { Animatable(0f) }
    val rotate = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { fade.animateTo(1f, effectsSpec) }
        launch { appear.animateTo(1f, EmptyIconScaleSpec) }
        rotate.animateTo(1f, EmptyIconRotateSpec)
    }
    Box(
        modifier = Modifier.size(EmptyIconContainerSize),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = appear.value
                    val scale = EmptyIconEnterScale + (1f - EmptyIconEnterScale) * progress
                    scaleX = scale
                    scaleY = scale
                    rotationZ = EmptyIconEnterRotationDeg * rotate.value
                    alpha = fade.value
                }
                .clip(MaterialShapes.Clover4Leaf.toShape())
                .background(MaterialTheme.colorScheme.primaryContainer),
        )
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(EmptyIconSize),
        )
    }
}

@Composable
internal actual fun LoadStateMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal actual fun LoadStateRetryButton(text: String, onRetry: () -> Unit) {
    FilledTonalButton(onClick = onRetry) {
        Text(text = text)
    }
}

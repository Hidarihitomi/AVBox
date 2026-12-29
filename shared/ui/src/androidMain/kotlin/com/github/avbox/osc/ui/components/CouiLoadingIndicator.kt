package com.github.avbox.osc.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.theme.CouiTheme
import kotlin.math.cos
import kotlin.math.PI

// COUI-Kit 17.0.1 keeps its spinner private to LoadingDialog. Inline loading needs
// the same cadence without opening a modal window or requiring an API 33 shader.
@Composable
fun CouiLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = CouiTheme.colorScheme.accent,
    progress: Float? = null,
    strokeWidth: Dp? = null,
) {
    val fraction = progress?.coerceIn(0f, 1f)
    val phase = if (fraction == null) {
        rememberInfiniteTransition(label = "Loading").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1267, easing = LinearEasing)),
            label = "Arc",
        )
    } else null
    val semantics = if (fraction == null) Modifier.progressSemantics() else Modifier.progressSemantics(fraction)
    Canvas(modifier.size(36.dp).then(semantics)) {
        val diameter = size.minDimension.coerceAtMost(36.dp.toPx())
        if (diameter <= 0f) return@Canvas
        val stroke = strokeWidth?.toPx()?.coerceAtMost(diameter / 3f) ?: (diameter / 14f)
        val side = diameter - stroke
        val time = phase?.value ?: 0f
        val sweep = if (fraction != null) 360f * fraction else 162f + 108f * cos(2.0 * PI * time).toFloat()
        val start = if (fraction != null) -90f else time * 720f - sweep / 2f
        drawArc(
            color = color,
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = center - Offset(side / 2f, side / 2f),
            size = Size(side, side),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

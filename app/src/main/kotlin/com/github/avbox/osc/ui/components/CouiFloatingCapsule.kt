package com.github.avbox.osc.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.github.avbox.osc.util.AppLog
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.drawCouiBackdrop
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.CouiFloatingShadow
import com.itos.coui.effect.CouiFloatingSurface
import com.itos.coui.effect.couiFloatingSurface
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.CouiTopAppBarButtonDefaults

val LocalCouiBarCapsuleBackdrop = staticCompositionLocalOf<CouiBackdrop?> { null }

internal fun Modifier.capsuleFinish(shape: Shape, dark: Boolean): Modifier = border(
    width = 0.7.dp,
    brush = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (dark) .22f else .62f),
            Color.White.copy(alpha = if (dark) .05f else .15f),
            if (dark) Color.White.copy(alpha = .10f) else Color.Black.copy(alpha = .055f),
        ),
    ),
    shape = shape,
)

// Video is on a separate surface. Keep the button readable without capturing a video frame.
internal fun Modifier.videoCapsule(): Modifier = this
    .clip(CircleShape)
    .background(Brush.verticalGradient(listOf(Color(0x8828282D), Color(0x990D0D12))))
    .capsuleFinish(CircleShape, dark = true)

@Composable
fun Modifier.couiNavBarCapsule(
    dark: Boolean = CouiTheme.isDark,
    fallbackColor: Color = Color.Unspecified,
): Modifier = couiGlass(CircleShape, dark, fallbackColor)

@androidx.annotation.RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
internal fun createFloatingRenderer(): CouiFloatingRenderer? =
    runCatching { CouiFloatingRenderer.standalone() }.getOrElse { error ->
        if (error !is RuntimeException && error !is LinkageError) throw error
        AppLog.e("COUI floating renderer unavailable", error)
        null
    }

private val needsMeshFallback = lazy {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && createFloatingRenderer() == null
}

internal fun useCouiOverlayFallback(visible: Boolean): Boolean =
    (visible || needsMeshFallback.isInitialized()) && needsMeshFallback.value

@Composable
fun Modifier.couiGlass(
    shape: Shape,
    dark: Boolean = CouiTheme.isDark,
    fallbackColor: Color = Color.Unspecified,
): Modifier {
    val backdrop = LocalCouiBarCapsuleBackdrop.current
    val surface = clip(shape)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && backdrop != null) {
        val renderer = remember { createFloatingRenderer() }
        if (renderer != null) return surface.floatingCapsule(backdrop, shape, dark, renderer)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdrop != null) {
        val radius = with(LocalDensity.current) { 20.dp.toPx() }
        val tint = CouiTheme.colorScheme.container.copy(alpha = if (dark) 0.54f else 0.44f)
        return surface.drawCouiBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(radius) },
        ).background(tint, shape).capsuleFinish(shape, dark)
    }
    val resolved = if (fallbackColor.isSpecified) fallbackColor else CouiTheme.colorScheme.container
    return surface.background(resolved.copy(alpha = 0.86f)).capsuleFinish(shape, dark)
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
private fun Modifier.floatingCapsule(
    backdrop: CouiBackdrop,
    shape: Shape,
    dark: Boolean,
    renderer: CouiFloatingRenderer,
): Modifier {
    val contentLayer = rememberGraphicsLayer()
    val style = CouiTopAppBarButtonDefaults.style(dark)
    val material = style.material(shape != CircleShape).let {
        // Our backdrop is the page itself, not the already blurred toolbar surface.
        it.copy(blurRadius = 25f, extension = 0, edgeAlpha = it.edgeAlpha * .58f, innerGlowAlpha = it.innerGlowAlpha * .62f)
    }
    val shadow = remember {
        CouiFloatingShadow(0f, Color.Transparent, 0f, 0f, 0f, Color.Transparent, Rect.Zero, 0f)
    }
    // Measure at the render node, after caller sizing. Both passes use these same bounds.
    var bounds by remember { mutableStateOf(Rect.Zero) }
    return this
        .onSizeChanged { bounds = Rect(Offset.Zero, it.toSize()) }
        .couiFloatingSurface(
            backdrop = backdrop,
            renderer = renderer,
            material = material,
            shadow = shadow,
            shape = shape,
            contentLayer = contentLayer,
            contourGlowEnabled = true,
            foregroundComposition = true,
        ) {
            CouiFloatingSurface(bounds = bounds, cornerWeight = if (shape == CircleShape) 2f else 1f)
        }
        .drawWithContent { contentLayer.record { this@drawWithContent.drawContent() } }
}


package com.github.avbox.osc.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.drawCouiBackdrop
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.CouiFloatingSurface
import com.itos.coui.effect.CouiGlassPanelDefaults
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.effect.couiFloatingSurface
import com.itos.coui.navigation.CouiNavigationBarDefaults
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.theme.CouiTheme



val LocalCouiBarCapsuleBackdrop = staticCompositionLocalOf<CouiBackdrop?> { null }

 
@Composable
fun Modifier.couiNavBarCapsule(
    dark: Boolean = CouiTheme.isDark,
    fallbackColor: Color = Color.Unspecified,
    clipShadow: Boolean = false,
): Modifier = if (clipShadow) {
    clip(CouiCapsuleShape).couiGlass(CouiCapsuleShape, dark, fallbackColor, clipShadow = true)
} else {
    couiGlass(CouiCapsuleShape, dark, fallbackColor)
}

 
@Composable
fun Modifier.couiNavBarCircle(
    dark: Boolean = CouiTheme.isDark,
    fallbackColor: Color = Color.Unspecified,
): Modifier = couiGlass(CircleShape, dark, fallbackColor)



@Composable
fun Modifier.couiGlass(
    shape: Shape,
    dark: Boolean = CouiTheme.isDark,
    fallbackColor: Color = Color.Unspecified,
    clipShadow: Boolean = false,
): Modifier {
    val backdrop = LocalCouiBarCapsuleBackdrop.current
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && backdrop != null) {
        return floatingCapsule(backdrop, shape, dark, clipShadow)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && backdrop != null) {
        val radius = with(LocalDensity.current) { 20.dp.toPx() }
        val tint = CouiTheme.colorScheme.container.copy(alpha = if (dark) 0.54f else 0.44f)
        return drawCouiBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(radius) },
        ).background(tint, shape)
    }
    val resolved = if (fallbackColor.isSpecified) fallbackColor else CouiTheme.colorScheme.container
    return clip(shape).background(resolved.copy(alpha = 0.78f))
}

@androidx.annotation.RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
private fun Modifier.floatingCapsule(backdrop: CouiBackdrop, shape: Shape, dark: Boolean, clipShadow: Boolean): Modifier {
    val density = LocalDensity.current
    val contour = !clipShadow && LocalCouiContourGlowEnabled.current
    val renderer = remember { CouiFloatingRenderer.standalone() }
    val contentLayer = rememberGraphicsLayer()
    val material = CouiNavigationBarDefaults.material(dark).copy(
        extension = if (clipShadow) 0 else with(density) { 4.dp.roundToPx() },
    )
    val shadow = remember(dark, density, contour, clipShadow) {
        val normal = CouiGlassPanelDefaults.shadow(dark, density.density, contour)
        if (clipShadow) normal.copy(elevation = 0f, color = Color.Transparent, causticColor = Color.Transparent) else normal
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
            contourGlowEnabled = contour,
            foregroundComposition = true,
        ) {
            CouiFloatingSurface(bounds = bounds, cornerWeight = 1f)
        }
        .drawWithContent { contentLayer.record { this@drawWithContent.drawContent() } }
}


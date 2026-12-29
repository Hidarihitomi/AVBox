package com.github.avbox.osc.ui.components

import com.github.avbox.osc.ui.theme.GLASS_BACKDROP_BAND_MARGIN_DP

import com.github.avbox.osc.ui.platform.isBlurSupported
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.github.avbox.osc.ui.platform.statusBarInsetsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.ic_arrow_left
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.theme.LocalGlassConfig
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import org.jetbrains.compose.resources.DrawableResource

class AppTopBarHost(
    val scaffold: @Composable (
        titleContent: @Composable () -> Unit,
        navigationIcon: (@Composable () -> Unit)?,
        actions: @Composable RowScope.() -> Unit,
        containerColor: Color,
        collapseEnabled: Boolean,
        topBarStartInset: Dp,
        topScrimEnabled: Boolean,
        content: @Composable androidx.compose.foundation.layout.BoxScope.(Dp, Dp) -> Unit,
    ) -> Unit,
)

val LocalAppBackButton = androidx.compose.runtime.staticCompositionLocalOf<
    (@Composable (onClick: () -> Unit, modifier: Modifier, overVideo: Boolean) -> Unit)?
> { null }

val LocalAppTopBarHost = androidx.compose.runtime.staticCompositionLocalOf<AppTopBarHost?> { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBarScaffold(
    titleContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    collapseEnabled: Boolean = true,
    topBarStartInset: Dp = 0.dp,
    topScrimEnabled: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.BoxScope.(topPadding: androidx.compose.ui.unit.Dp, bottomPadding: androidx.compose.ui.unit.Dp) -> Unit,
) {
    LocalAppTopBarHost.current?.let { host ->
        host.scaffold(titleContent, navigationIcon, actions, containerColor, collapseEnabled, topBarStartInset, topScrimEnabled, content)
        return
    }
    val scrollBehavior = if (collapseEnabled) {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    } else {
        TopAppBarDefaults.pinnedScrollBehavior()
    }
    val glassConfig = LocalGlassConfig.current
    val glassEnabled = glassConfig.controlsEnabled &&
        isBlurSupported()
    val glassColor by rememberUpdatedState(containerColor)
    val glassOnDraw: ContentDrawScope.() -> Unit = remember {
        { drawRect(glassColor); drawContent() }
    }
    val glassBackdrop = rememberLayerBackdrop(onDraw = glassOnDraw)
    val pauseGlassRecording = LocalTopBarGlassPauseRecording.current
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = containerColor,
        topBar = {
            CompositionLocalProvider(
                LocalTopBarGlassBackdrop provides glassBackdrop.takeIf { glassEnabled }
            ) {
                TopAppBar(
                    modifier = Modifier
                        .windowInsetsPadding(statusBarInsetsIgnoringVisibility())
                        .padding(start = topBarStartInset),
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
                    title = titleContent,
                    navigationIcon = {
                        if (navigationIcon != null) {
                            Box(modifier = Modifier.padding(start = 12.dp)) { navigationIcon() }
                        }
                    },
                    actions = {
                        Row(modifier = Modifier.padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            actions()
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { padding ->
        val topPadding = padding.calculateTopPadding()
        val density = LocalDensity.current
        val glassBandHeight = topPadding + GLASS_BACKDROP_BAND_MARGIN_DP.dp
        val glassBounds: (Size) -> Rect? = remember(density, glassBandHeight, containerColor) {
            { size -> Rect(0f, 0f, size.width, with(density) { glassBandHeight.toPx() }) }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (glassEnabled) {
                            Modifier.layerBackdrop(glassBackdrop, glassBounds, pauseGlassRecording)
                        } else {
                            Modifier
                        }
                    ),
            ) {
                content(
                    topPadding,
                    padding.calculateBottomPadding(),
                )
            }
            if (topScrimEnabled) {
                TopScrim(height = topPadding)
            }
        }
    }
}

@Composable
fun TopScrim(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surfaceContainer,
    height: Dp = with(androidx.compose.ui.platform.LocalDensity.current) {
        (statusBarInsetsIgnoringVisibility().getTop(this) * 1.2f).toDp()
    },
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    0f to color.copy(alpha = 0.95f),
                    0.5f to color.copy(alpha = 0.7f),
                    1f to Color.Transparent,
                )
            ),
    )
}

@Composable
fun TopBarActionBox(
    iconRes: DrawableResource,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    fallbackColor: Color = MaterialTheme.colorScheme.surfaceBright,
) {
    if (iconRes == Res.drawable.ic_arrow_left) {
        LocalAppBackButton.current?.let { back ->
            back(onClick, modifier, false)
            return
        }
    }
    Box(
        modifier = modifier
            .size(48.dp)
            .glassTopBarSurface(CircleShape, fallbackColor)
            .platformClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}

package com.github.avbox.osc.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.topappbar.CouiCollapsingAppBarState
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.CouiCollapsingAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.TopAppBar as CouiTopAppBar
import com.github.avbox.osc.ui.platform.statusBarInsetsIgnoringVisibility
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_back
import org.jetbrains.compose.resources.stringResource

internal val CouiBarCapsuleSize = 48.dp

@Composable
internal fun couiTopBarInsets(): WindowInsets = CouiTopAppBarDefaults.windowInsets.union(
    statusBarInsetsIgnoringVisibility().only(WindowInsetsSides.Top),
)

@Composable
fun CouiTopBarScaffold(
    titleContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = com.github.avbox.osc.ui.components.couiSettingsColors().background,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    collapseEnabled: Boolean = true,
    topBarStartInset: Dp = 0.dp,
    topScrimEnabled: Boolean = true,
    actionEndPadding: Dp = 8.dp,
    content: @Composable BoxScope.(topPadding: Dp, bottomPadding: Dp) -> Unit,
) {
    val density = LocalDensity.current
    val insets = couiTopBarInsets()
    val bottomInset = WindowInsets.navigationBars
    var topBarHeightPx by remember { mutableIntStateOf(0) }

    val fallbackTopHeight = with(density) {
        insets.getTop(this) + CouiTopAppBarDefaults.height.roundToPx()
    }
    val topPadding = with(density) {
        (if (topBarHeightPx > 0) topBarHeightPx else fallbackTopHeight).toDp()
    }
    val bottomPadding = with(density) { bottomInset.getBottom(this).toDp() }

    val pageBackdrop = rememberCouiBackdrop(
        drawSource = {
            drawRect(containerColor)
            drawContent()
        },
    )
    val glassSlot = remember {
        GlassSurfaceSlot(isActive = { true }) { shape, color ->
            Modifier.couiGlass(shape, fallbackColor = color)
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().couiBackdrop(pageBackdrop)) {
            content(topPadding, bottomPadding)
        }
        Column(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)) {
            CompositionLocalProvider(
                LocalCouiBarCapsuleBackdrop provides pageBackdrop,
                LocalGlassSurfaceSlot provides glassSlot,
            ) {
                Box(modifier = Modifier.fillMaxWidth().onSizeChanged { topBarHeightPx = it.height }) {
                    CouiTopAppBar(
                        modifier = Modifier.padding(start = topBarStartInset),
                        backdrop = pageBackdrop,
                        windowInsets = insets,
                        title = titleContent,
                        navigationIcon = {
                            if (navigationIcon != null) {
                                Box(modifier = Modifier.padding(start = 4.dp)) { navigationIcon() }
                            }
                        },
                        actions = {
                            Row(
                                modifier = Modifier.padding(end = actionEndPadding),
                                verticalAlignment = Alignment.CenterVertically,
                                content = actions,
                            )
                        },
                        colors = CouiTopAppBarDefaults.colors(
                            backgroundColor = Color.Transparent,
                        ),
                    )
                }
            }
        }
    }
}

 
@Composable
fun CouiBarIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    overVideo: Boolean = false,
    content: @Composable () -> Unit,
) {
    // Keep the standard 48 dp touch target around the 40 dp COUI icon surface.
    Box(modifier.size(CouiBarCapsuleSize), contentAlignment = Alignment.Center) {
        CouiCapsuleButton(
            modifier = Modifier.size(40.dp).then(
                if (overVideo) Modifier.videoCapsule() else Modifier.couiNavBarCapsule(),
            ),
            onClick = onClick,
            enabled = enabled,
            dark = overVideo || CouiTheme.isDark,
            style = CouiButtonStyle.Transparent,
            contentPadding = PaddingValues(0.dp),
        ) {
            Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) { content() }
        }
    }
}

@Composable
internal fun CouiBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    overVideo: Boolean = false,
    description: String = stringResource(Res.string.common_back),
) {
    CouiBarIconButton(onClick = onClick, modifier = modifier, overVideo = overVideo) {
        Icon(
            imageVector = CouiIcons.Filled.Back,
            contentDescription = description,
            modifier = Modifier.size(22.dp),
            tint = if (overVideo) Color.White else CouiTheme.colorScheme.onSurface,
        )
    }
}

@Composable
internal fun CouiSettingsScaffold(
    title: String,
    scrollState: ScrollableState,
    onNavigateBack: () -> Unit,
    content: @Composable BoxScope.(Dp) -> Unit,
) {
    CouiCollapsingListScaffold(
        title = title,
        scrollState = scrollState,
        navigationIcon = { CouiBackButton(onNavigateBack) },
        content = content,
    )
}

@Composable
internal fun Modifier.followCollapsingBar(
    state: CouiCollapsingAppBarState,
    expandedHeight: Dp,
): Modifier {
    val travel = with(LocalDensity.current) {
        (expandedHeight - CouiCollapsingAppBarDefaults.collapsedTitleHeight).toPx()
    }
    // Read the spring in the layer, not in composition or list measurement.
    return graphicsLayer {
        translationY = travel * (1f - state.collapsedFraction)
    }
}

@Composable
internal fun CouiCollapsingListScaffold(
    title: String,
    scrollState: ScrollableState? = null,
    startInset: Dp = 0.dp,
    endInset: Dp = 0.dp,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable BoxScope.(topPadding: Dp) -> Unit,
) {
    val background = couiSettingsColors().background
    val dark = CouiTheme.isDark
    val backdrop = rememberCouiBackdrop(drawSource = {
        drawRect(background)
        drawContent()
    })
    // Configuration tabs have independent scroll containers under the same header.
    val scroll = if (scrollState == null) {
        CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    } else {
        CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(scrollState)
    }
    val height = with(LocalDensity.current) { CouiCollapsingAppBarDefaults.titleOnlyHeight.toPx() }
    if (scrollState != null) TabTopEffect(scrollState) {
        scrollState.scrollTabToTop()
        scroll.nestedScrollConnection.onPostScroll(
            Offset.Zero,
            Offset(0f, height),
            NestedScrollSource.SideEffect,
        )
    }
    val expanded = if (navigationIcon == null) CouiCollapsingAppBarDefaults.titleOnlyHeight
        else CouiCollapsingAppBarDefaults.titleHeight
    val collapsed = CouiCollapsingAppBarDefaults.collapsedTitleHeight
    val insets = couiTopBarInsets()
    val topPadding = with(LocalDensity.current) { insets.getTop(this).toDp() } + collapsed
    Box(Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection)) {
        Box(Modifier.fillMaxSize().couiBackdrop(backdrop).background(background)
            .followCollapsingBar(scroll.state, expanded)) {
            content(topPadding)
        }
        CompositionLocalProvider(LocalCouiBarCapsuleBackdrop provides backdrop) {
            LargeTopAppBar(
                modifier = Modifier.fillMaxWidth().padding(start = startInset, end = endInset),
                title = {
                    BasicText(
                        text = title,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = LocalCouiTextStyle.current,
                    )
                },
                navigationIcon = { navigationIcon?.invoke() },
                actions = actions,
                scrollBehavior = scroll,
                dark = dark,
                colors = CouiTopAppBarDefaults.colors(backgroundColor = background),
                windowInsets = insets,
                expandedHeight = expanded,
                collapsedHeight = collapsed,
                backdrop = backdrop,
                useCouiBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            )
        }
    }
}

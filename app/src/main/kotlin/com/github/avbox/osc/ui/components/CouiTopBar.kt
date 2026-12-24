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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.itos.coui.topappbar.CouiCollapsingAppBarState
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.CouiCollapsingAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar
import com.itos.coui.theme.CouiTheme
import com.itos.coui.topappbar.TopAppBar as CouiTopAppBar
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_back
import com.github.avbox.shared.ui.resources.ic_arrow_left
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal val CouiBarCapsuleSize = 48.dp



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
    val bottomInset = WindowInsets.navigationBars
    var topBarHeightPx by remember { mutableIntStateOf(0) }

    val fallbackTopHeight = with(density) {
        WindowInsets.statusBars.getTop(this) + CouiTopAppBarDefaults.height.roundToPx()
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
    surface: (@Composable () -> Modifier)? = null,
    content: @Composable () -> Unit,
) {
    com.itos.coui.button.Button(
        modifier = modifier.size(CouiBarCapsuleSize)
            .then(surface?.invoke() ?: Modifier.couiNavBarCircle()),
        onClick = onClick,
        enabled = enabled,
        style = com.itos.coui.button.CouiButtonStyle.Transparent,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) { content() }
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
        navigationIcon = {
            CouiBarIconButton(onClick = onNavigateBack) {
                com.itos.coui.icon.Icon(
                    painter = painterResource(Res.drawable.ic_arrow_left),
                    contentDescription = stringResource(Res.string.common_back),
                    tint = CouiTheme.colorScheme.onSurface,
                )
            }
        },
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
    val expanded = if (navigationIcon == null) CouiCollapsingAppBarDefaults.titleOnlyHeight
        else CouiCollapsingAppBarDefaults.titleHeight
    val collapsed = CouiCollapsingAppBarDefaults.collapsedTitleHeight
    val primaryPage = navigationIcon == null
    val expandedStyle = if (primaryPage) {
        MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, lineHeight = 44.sp)
    } else MaterialTheme.typography.headlineLarge.copy(
        fontSize = with(LocalDensity.current) { CouiCollapsingAppBarDefaults.expandedTitleSize.toSp() },
    )
    val compactStyle = if (primaryPage) {
        MaterialTheme.typography.titleLarge.copy(fontSize = 26.sp, lineHeight = 32.sp)
    } else MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, lineHeight = 30.sp)
    // COUI scales the expanded slot until it switches to unscaled compact text at 1f.
    val barState = scroll.state
    val fullyCollapsed = remember(barState) { derivedStateOf { barState.collapsedFraction == 1f } }
    val insets = CouiTopAppBarDefaults.windowInsets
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
                    androidx.compose.material3.Text(
                        text = title,
                        color = CouiTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        style = if (fullyCollapsed.value) compactStyle else expandedStyle,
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
                expandedTitleStyle = expandedStyle,
                collapsedTitleStyle = compactStyle,
                backdrop = backdrop,
                useCouiBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            )
        }
    }
}

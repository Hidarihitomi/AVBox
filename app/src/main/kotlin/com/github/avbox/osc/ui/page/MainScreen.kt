package com.github.avbox.osc.ui.page

import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.boot.AppBootstrap
import android.app.Activity
import android.content.Intent
import android.os.Build
import com.github.avbox.osc.ui.platform.PlatformBackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.github.avbox.osc.ui.components.couiBlurCard
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.rememberLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.avbox.osc.R
import com.github.avbox.osc.server.ControlManager
import com.github.avbox.osc.ui.LivePlayActivity
import com.github.avbox.osc.ui.components.LocalSheetDismissThen
import com.github.avbox.osc.ui.components.LocalSheetHost
import com.github.avbox.osc.ui.components.LocalOverlayBlurSuppression
import com.github.avbox.osc.ui.components.OverlayBlurBox
import com.github.avbox.osc.ui.components.OverlayBlurSuppressionState
import com.github.avbox.osc.ui.components.SheetHost
import com.github.avbox.osc.ui.components.SheetHostState
import com.github.avbox.osc.ui.components.AVBoxAlertDialog
import com.github.avbox.osc.util.ActivityStack
import com.github.avbox.osc.util.BootGuard
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.layout.Scaffold as CouiScaffold
import com.itos.coui.menu.ProvideCouiMenuBackdrop
import com.itos.coui.navigation.CouiNavigationBarAction
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar as CouiNavigationBar
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private enum class AppTab(
    val labelRes: StringResource,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    HOME(Res.string.tab_home, Icons.Outlined.Home, Icons.Rounded.Home),
    RECORDS(Res.string.tab_records, Icons.Outlined.History, Icons.Rounded.History),
    FOLLOWING(Res.string.tab_following, Icons.Outlined.Bookmarks, Icons.Rounded.Bookmarks),
    SETTINGS(Res.string.tab_mine, Icons.Outlined.Settings, Icons.Rounded.Settings),
}

@Composable
fun MainScreen() {
    LaunchedEffect(Unit) { AppBootstrap.start() }
    val boot by AppBootstrap.state.collectAsState()
    Box(modifier = Modifier.fillMaxSize()) {
        MainContent()
        if (boot is AppBootstrap.Boot.Error) {
            BootErrorDialog((boot as AppBootstrap.Boot.Error).msg)
        }
    }
}

@Composable
private fun BootErrorDialog(msg: String) {
    AVBoxAlertDialog(
        onDismissRequest = {},
        dismissible = false,
        title = { androidx.compose.material3.Text(stringResource(Res.string.config_load_failed)) },
        text = { androidx.compose.material3.Text(msg) },
        confirmButton = {
            val dismissThen = LocalSheetDismissThen.current
            androidx.compose.material3.TextButton(onClick = { dismissThen { AppBootstrap.retry() } }) {
                androidx.compose.material3.Text(stringResource(Res.string.common_retry))
            }
        },
        dismissButton = {
            val dismissThen = LocalSheetDismissThen.current
            androidx.compose.material3.TextButton(onClick = { dismissThen { AppBootstrap.continueOffline() } }) {
                androidx.compose.material3.Text(stringResource(Res.string.common_cancel))
            }
        },
    )
}

@Composable
private fun MainContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { AppTab.entries.size })
    val homeViewModel: HomeViewModel = viewModel()

    LaunchedEffect(Unit) {
        if (homeViewModel.defaultLiveLaunched) return@LaunchedEffect
        AppBootstrap.state.collect { boot ->
            if (boot is AppBootstrap.Boot.Ready && !homeViewModel.defaultLiveLaunched) {
                homeViewModel.markDefaultLiveLaunched()
                val disabled = BootGuard.takeSafeDisabledNotice()
                if (disabled.isNotEmpty()) {
                    PlatformToast.show(context.getString(R.string.toast_source_auto_disabled), true)
                }
                if (homeViewModel.uiSettings.value.defaultLoadLive) {
                    context.startActivity(Intent(context, LivePlayActivity::class.java))
                }
            }
        }
    }

    LaunchedEffect(pagerState) {
        withFrameNanos { }
        withFrameNanos { }
        pagerState.scrollBy(1f)
        pagerState.scrollBy(-1f)
    }

    PlatformBackHandler {
        if (homeViewModel.onBackPressedOnce()) {
            ActivityStack.getInstance().finishAllActivity()
            ControlManager.get().stopServer()
            (context as? Activity)?.finishAffinity()
        } else {
            PlatformToast.show(context.getString(R.string.toast_press_again_to_exit))
        }
    }

    val sheetHost = remember { SheetHostState() }
    val overlayBlurSuppression = remember { OverlayBlurSuppressionState() }
    val uiSettings by homeViewModel.uiSettings.collectAsStateWithLifecycle()
    val navAnimationEnabled = !uiSettings.navAnimationDisabled
    val navLiveHidden = uiSettings.navLiveHidden

    val selectTab: (Int) -> Unit = { index ->
        scope.launch {
            if (navAnimationEnabled) {
                pagerState.animateScrollToPage(index)
            } else {
                pagerState.scrollToPage(index)
            }
        }
    }
    val tabLabels = AppTab.entries.map { stringResource(it.labelRes) }
    val navItems = remember(tabLabels) {
        AppTab.entries.mapIndexed { index, tab ->
            CouiNavigationItem(
                title = tabLabels[index],
                icon = tab.icon,
                selectedIcon = tab.selectedIcon,
            )
        }
    }
    val liveActionLabel = stringResource(Res.string.common_live)
    val openLive: () -> Unit = remember(context) {
        { context.startActivity(Intent(context, LivePlayActivity::class.java)) }
    }
    val liveAction = remember(liveActionLabel, navLiveHidden, openLive) {
        CouiNavigationBarAction(
            icon = Icons.Outlined.LiveTv,
            contentDescription = liveActionLabel,
            onClick = openLive,
            visible = !navLiveHidden,
        )
    }

    val glassTabs = remember(tabLabels) {
        listOf(
            com.github.avbox.osc.ui.navbar.GlassTabItem(Res.drawable.ic_tab_home, tabLabels[0]),
            com.github.avbox.osc.ui.navbar.GlassTabItem(Res.drawable.ic_tab_records, tabLabels[1]),
            com.github.avbox.osc.ui.navbar.GlassTabItem(Res.drawable.ic_tab_following, tabLabels[2]),
            com.github.avbox.osc.ui.navbar.GlassTabItem(Res.drawable.ic_tab_mine, tabLabels[3]),
        )
    }
    val liveActionItem = remember(liveActionLabel) {
        com.github.avbox.osc.ui.navbar.GlassTabItem(Res.drawable.ic_live_fab, liveActionLabel)
    }
    val glassConfig by com.github.avbox.osc.ui.settings.ThemeSettingsFlows.glass
        .collectAsState(initial = com.github.avbox.osc.ui.settings.ThemeSettingsFlows.currentGlass)
    val navBackdrop = if (glassConfig.navbarEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        rememberCouiBackdrop(diagnosticName = "homeNavSheet")
    } else null
    CompositionLocalProvider(
        LocalSheetHost provides sheetHost,
        LocalOverlayBlurSuppression provides overlayBlurSuppression,
    ) {
        ProvideCouiMenuBackdrop { windowModifier ->
                Box(modifier = Modifier.fillMaxSize().then(windowModifier)) {
                    com.github.avbox.osc.ui.components.CouiSettingsPageBackground {
                    OverlayBlurBox(panelCollapse = sheetHost.panelCollapse) {
                        CouiScaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = androidx.compose.ui.graphics.Color.Transparent,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                androidx.compose.foundation.layout.Box(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .padding(bottom = com.github.avbox.osc.ui.navbar.NavMetrics.MARGIN_DP.dp),
                                ) {
                                    com.github.avbox.osc.ui.navbar.FloatingNavBar(
                                        backdrop = null,
                                        containerSurface = if (navBackdrop != null) {
                                            Modifier.couiBlurCard(32.dp, navBackdrop)
                                        } else {
                                            Modifier.background(CouiTheme.colorScheme.container, RoundedCornerShape(32.dp))
                                        },
                                        axis = com.github.avbox.osc.ui.navbar.NavAxis.Horizontal,
                                        selectedTabIndex = { pagerState.targetPage },
                                        onTabSelected = selectTab,
                                        tabs = glassTabs,
                                        config = glassConfig,
                                        actionItem = if (navLiveHidden) null else liveActionItem,
                                        onActionClick = openLive,
                                    )
                                }
                            },
                        ) { innerPadding ->
                            val layoutDirection = LocalLayoutDirection.current
                            val pageContentPadding = PaddingValues(
                                start = innerPadding.calculateStartPadding(layoutDirection),
                                end = innerPadding.calculateEndPadding(layoutDirection),
                                bottom = innerPadding.calculateBottomPadding(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (navBackdrop != null) Modifier.couiBackdrop(navBackdrop) else Modifier)
                                    .padding(top = innerPadding.calculateTopPadding())
                                    .consumeWindowInsets(innerPadding),
                            ) {
                                HorizontalPager(
                                    state = pagerState,
                                    userScrollEnabled = navAnimationEnabled,
                                    beyondViewportPageCount = 3,
                                    modifier = Modifier.fillMaxSize(),
                                ) { page ->
                                    val pageLifecycleOwner = rememberLifecycleOwner(
                                        maxLifecycle = if (page == pagerState.targetPage) {
                                            Lifecycle.State.RESUMED
                                        } else {
                                            Lifecycle.State.STARTED
                                        }
                                    )
                                    CompositionLocalProvider(LocalLifecycleOwner provides pageLifecycleOwner) {
                                        when (AppTab.entries[page]) {
                                            AppTab.HOME -> HomePage(homeViewModel, pageContentPadding)
                                            AppTab.RECORDS -> RecordsPageHost(contentPadding = pageContentPadding)
                                            AppTab.FOLLOWING -> FollowingPageHost(
                                                active = page == pagerState.targetPage,
                                                contentPadding = pageContentPadding,
                                            )
                                            AppTab.SETTINGS -> SettingsPageHost(contentPadding = pageContentPadding)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                SheetHost(sheetHost)
            }
        }
    }
}

@Composable
private fun CouiLegacyNavBar(
    items: List<CouiNavigationItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onLive: (() -> Unit)?,
    liveLabel: String,
) {
    val scheme = CouiTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .navigationBarsPadding(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onLive != null) {
            Column(
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onLive() }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                CouiIcon(
                    modifier = Modifier.size(24.dp),
                    imageVector = Icons.Outlined.LiveTv,
                    contentDescription = liveLabel,
                    tint = scheme.accent,
                )
            }
        }
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onSelect(index) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                CouiIcon(
                    modifier = Modifier.size(24.dp),
                    imageVector = if (selected) item.selectedIcon else item.icon,
                    contentDescription = item.title,
                    tint = if (selected) scheme.accent else scheme.onSurfaceVariant,
                )
                CouiText(
                    text = item.title,
                    kind = CouiTextKind.ItemSummary,
                    color = if (selected) scheme.accent else scheme.onSurfaceVariant,
                )
            }
        }
    }
}

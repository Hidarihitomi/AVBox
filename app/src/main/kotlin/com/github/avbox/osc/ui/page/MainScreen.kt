package com.github.avbox.osc.ui.page

import androidx.compose.foundation.shape.CircleShape
import android.app.Activity
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import com.github.avbox.osc.ui.components.LocalTabTopRequests
import com.github.avbox.osc.ui.components.tabDoubleTaps
import kotlinx.coroutines.flow.MutableSharedFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as androidStringResource
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.rememberLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.avbox.osc.R
import com.github.avbox.osc.boot.AppBootstrap
import com.github.avbox.osc.server.ControlManager
import com.github.avbox.osc.ui.LivePlayActivity
import com.github.avbox.osc.ui.components.CouiBlurDialog
import com.github.avbox.osc.ui.components.CouiSettingsPageBackground
import com.github.avbox.osc.ui.components.LocalOverlayBlurSuppression
import com.github.avbox.osc.ui.components.LocalSheetHost
import com.github.avbox.osc.ui.components.OverlayBlurBox
import com.github.avbox.osc.ui.components.OverlayBlurSuppressionState
import com.github.avbox.osc.ui.components.SheetHost
import com.github.avbox.osc.ui.components.SheetHostState
import com.github.avbox.osc.ui.components.couiBlurCard
import com.github.avbox.osc.ui.navbar.FloatingNavBar
import com.github.avbox.osc.ui.navbar.GlassTabItem
import com.github.avbox.osc.ui.navbar.NavAxis
import com.github.avbox.osc.ui.navbar.NavMetrics
import com.github.avbox.osc.ui.platform.PlatformBackHandler
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.ui.theme.LiquidGlassConfig
import com.github.avbox.osc.ui.theme.LocalGlassConfig
import com.github.avbox.osc.util.ActivityStack
import com.github.avbox.osc.util.BootGuard
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.layout.Scaffold as CouiScaffold
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private enum class AppTab(val labelRes: StringResource, val icon: DrawableResource) {
    HOME(Res.string.tab_home, Res.drawable.ic_tab_home),
    RECORDS(Res.string.tab_records, Res.drawable.ic_tab_records),
    FOLLOWING(Res.string.tab_following, Res.drawable.ic_tab_following),
    SETTINGS(Res.string.tab_mine, Res.drawable.ic_tab_mine),
}

@Composable
fun MainScreen() {
    LaunchedEffect(Unit) { AppBootstrap.start() }
    val boot by AppBootstrap.state.collectAsState()
    Box(modifier = Modifier.fillMaxSize()) {
        MainContent()
        BootErrorDialog(
            message = (boot as? AppBootstrap.Boot.Error)?.msg,
            onRetry = AppBootstrap::retry,
            onContinueOffline = AppBootstrap::continueOffline,
        )
    }
}

@Composable
internal fun BootErrorDialog(message: String?, onRetry: () -> Unit, onContinueOffline: () -> Unit) {
    var lastMessage by remember { mutableStateOf("") }
    if (message != null) SideEffect { lastMessage = message }
    CouiBlurDialog(
        visible = message != null,
        title = stringResource(Res.string.config_load_failed),
        message = message ?: lastMessage,
        confirmAction = CouiDialogAction(
            text = stringResource(Res.string.common_retry),
            onClick = onRetry,
            enabled = message != null,
        ),
        dismissAction = CouiDialogAction(
            text = stringResource(Res.string.config_continue_offline),
            onClick = onContinueOffline,
            enabled = message != null,
        ),
        dismissible = false,
        onDismissRequest = {},
    )
}

@Composable
private fun MainContent() {
    val context = LocalContext.current
    val sourceDisabledText by rememberUpdatedState(androidStringResource(R.string.toast_source_auto_disabled))
    val exitText by rememberUpdatedState(androidStringResource(R.string.toast_press_again_to_exit))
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
                    PlatformToast.show(sourceDisabledText, true)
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
            PlatformToast.show(exitText)
        }
    }

    val sheetHost = remember { SheetHostState() }
    val overlayBlurSuppression = remember { OverlayBlurSuppressionState() }
    val uiSettings by homeViewModel.uiSettings.collectAsStateWithLifecycle()
    val navAnimationEnabled = !uiSettings.navAnimationDisabled
    val navLiveHidden = uiSettings.navLiveHidden

    val topRequests = remember { List(AppTab.entries.size) { MutableSharedFlow<Unit>(extraBufferCapacity = 1) } }
    val selectTab: (Int) -> Unit = { index ->
        scope.launch {
            if (navAnimationEnabled) {
                pagerState.animateScrollToPage(index)
            } else {
                pagerState.scrollToPage(index)
            }
        }
    }
    CompositionLocalProvider(
        LocalSheetHost provides sheetHost,
        LocalOverlayBlurSuppression provides overlayBlurSuppression,
    ) {
        CouiSettingsPageBackground {
            OverlayBlurBox(panelCollapse = sheetHost.panelCollapse) {
                HomeNavigationScaffold(
                    glassConfig = LocalGlassConfig.current,
                    selectedTabIndex = { pagerState.targetPage },
                    onTabSelected = selectTab,
                    onTabDoubleTap = { topRequests[it].tryEmit(Unit) },
                    showLive = !navLiveHidden,
                    onLive = { context.startActivity(Intent(context, LivePlayActivity::class.java)) },
                ) { pageContentPadding ->
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = false,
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
                        CompositionLocalProvider(
                            LocalLifecycleOwner provides pageLifecycleOwner,
                            LocalTabTopRequests provides topRequests[page],
                        ) {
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
        SheetHost(sheetHost)
    }
}

@Composable
internal fun HomeNavigationScaffold(
    glassConfig: LiquidGlassConfig,
    selectedTabIndex: () -> Int,
    onTabSelected: (Int) -> Unit,
    showLive: Boolean,
    onLive: () -> Unit,
    onTabDoubleTap: (Int) -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val doubleTap by rememberUpdatedState(onTabDoubleTap)
    val tabs = AppTab.entries.map { GlassTabItem(it.icon, stringResource(it.labelRes)) }
    val live = if (showLive) GlassTabItem(Res.drawable.ic_live_fab, stringResource(Res.string.common_live)) else null
    val navBackdrop = if (glassConfig.navbarEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberCouiBackdrop(diagnosticName = "homeNavSheet")
    } else null
    CouiScaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        windowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
        bottomBar = {
            Box(
                modifier = Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = NavMetrics.MARGIN_DP.dp),
            ) {
                FloatingNavBar(
                    modifier = Modifier.tabDoubleTaps(tabs.size, showLive, LocalLayoutDirection.current) { doubleTap(it) },
                    backdrop = null,
                    containerSurface = if (navBackdrop != null) {
                        Modifier.couiBlurCard(CircleShape, navBackdrop)
                    } else {
                        Modifier.background(CouiTheme.colorScheme.container, CircleShape)
                    },
                    axis = NavAxis.Horizontal,
                    selectedTabIndex = selectedTabIndex,
                    onTabSelected = onTabSelected,
                    tabs = tabs,
                    config = glassConfig,
                    actionItem = live,
                    onActionClick = onLive,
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
            modifier = Modifier.fillMaxSize()
                .then(if (navBackdrop != null) Modifier.couiBackdrop(navBackdrop) else Modifier)
                .padding(top = innerPadding.calculateTopPadding())
                .consumeWindowInsets(innerPadding),
        ) {
            content(pageContentPadding)
        }
    }
}

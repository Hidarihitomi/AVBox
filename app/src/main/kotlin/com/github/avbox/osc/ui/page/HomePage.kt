@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.github.avbox.osc.ui.page

import com.github.avbox.osc.ui.components.couiCapsulePress
import com.itos.coui.layout.CouiPageDefaults
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyGridState
import com.github.avbox.osc.ui.components.TabTopEffect
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource as androidPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.avbox.osc.R
import com.github.avbox.osc.bean.Movie
import com.github.avbox.osc.bean.MovieSort
import com.github.avbox.osc.ui.ConfigManageActivity
import com.github.avbox.osc.ui.PageRoute
import com.github.avbox.osc.ui.PartitionListActivity
import com.github.avbox.osc.ui.components.CouiLoadingIndicator
import com.github.avbox.osc.ui.components.CouiSwitchRow
import com.github.avbox.osc.ui.components.CouiTopBarScaffold
import com.github.avbox.osc.ui.components.HeroSpotlight
import com.github.avbox.osc.ui.components.HomeHeroBackdrop
import com.github.avbox.osc.ui.components.LoadState
import com.github.avbox.osc.ui.components.LoadStateBox
import com.github.avbox.osc.ui.components.ProvideTmdbPosterLookup
import com.github.avbox.osc.ui.components.SearchPosterLayout
import com.github.avbox.osc.ui.components.SearchSiteSelection
import com.github.avbox.osc.ui.components.SkeletonBox
import com.github.avbox.osc.ui.components.VodCard
import com.github.avbox.osc.ui.components.VodCardMenu
import com.github.avbox.osc.ui.components.VodCardStyle
import com.github.avbox.osc.ui.components.capsuleFinish
import com.github.avbox.osc.ui.components.couiNavBarCapsule
import com.github.avbox.osc.ui.components.couiSettingsColors
import com.github.avbox.osc.ui.components.heroSpotlightHeight
import com.github.avbox.osc.ui.components.homeHeroBackdropSupported
import com.github.avbox.osc.ui.components.motionEffectsSpec
import com.github.avbox.osc.ui.components.rememberVodCardMenuState
import com.github.avbox.osc.ui.page.jumpToSearch
import com.github.avbox.osc.ui.platform.PlatformToast
import com.github.avbox.osc.ui.platform.screenHeightDp
import com.github.avbox.osc.ui.settings.CouiPosterTheme
import com.github.avbox.osc.ui.settings.currentSharedScheme
import com.github.avbox.osc.ui.theme.DefaultPaletteStyle
import com.github.avbox.osc.ui.theme.LocalThemeConfig
import com.github.avbox.osc.ui.theme.customScheme
import com.github.avbox.osc.ui.theme.isDark
import com.github.avbox.osc.ui.theme.isSystemDarkTheme
import com.github.avbox.osc.ui.uniqueLazyKeys
import com.github.avbox.osc.util.HomeLayout
import com.github.avbox.shared.ui.resources.*
import com.github.avbox.osc.ui.components.CouiCapsuleButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.sheet.BottomSheet as CouiBottomSheet
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val HomeSourceCapsuleMaxWidth = 240.dp

private const val HomeBackdropTintBlend = 0.35f

private val HomeTopBarControlSpacing = 8.dp

@Composable
fun HomePage(
    vm: HomeViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val layoutDirection = LocalLayoutDirection.current
    val navBottom = contentPadding.calculateBottomPadding()
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val context = LocalContext.current
    val subscriptionCid by vm.subscriptionCid.collectAsStateWithLifecycle()
    val currentSource by vm.currentSource.collectAsStateWithLifecycle()
    val sourceKey = currentSource?.key
    val sources by vm.sources.collectAsStateWithLifecycle()
    val rec by vm.rec.collectAsStateWithLifecycle()
    val partitions by vm.partitions.collectAsStateWithLifecycle()
    val sorts by vm.sorts.collectAsStateWithLifecycle()
    val activeSortId by vm.activeSortId.collectAsStateWithLifecycle()
    val vodMenu = rememberVodCardMenuState(
        lookupCollected = vm::isVideoCollected,
        onCollectToggle = vm::toggleVideoCollect,
    )

    // Keep the position through a reload, but never carry it to another subscription or site.
    val listState = key(subscriptionCid, sourceKey) { rememberLazyListState() }

    val pullState = rememberPullToRefreshState()

    val pageLoading by vm.pageLoading.collectAsStateWithLifecycle()
    val sortLoadFailed by vm.sortLoadFailed.collectAsStateWithLifecycle()
    val homeLayout by vm.homeLayout.collectAsStateWithLifecycle()
    LaunchedEffect(homeLayout) { vm.onLayoutChanged() }
    LaunchedEffect(vm) {
        vm.pageErrorEvents.collect { msg ->
            PlatformToast.show(msg, true)
        }
    }

    LaunchedEffect(vm) {
        vm.actionMessages.collect { msg ->
            PlatformToast.show(msg)
            vm.refreshPartitions()
        }
    }

    val showSourceSheet = remember { mutableStateOf(false) }
    val showSearchSettings = remember { mutableStateOf(false) }
    var backdropSeed by remember(currentSource) { mutableStateOf<Int?>(null) }
    var backdropPic by remember(currentSource) { mutableStateOf("") }
    val heroBackdropEnabled = homeLayout == HomeLayout.Horizontal &&
        homeHeroBackdropSupported
    val themeConfig = LocalThemeConfig.current
    val darkTheme = themeConfig.isDark(isSystemDarkTheme())
    val baseScheme = currentSharedScheme()
    val backdropSeedValue = backdropSeed?.takeIf { heroBackdropEnabled }
    val homeScheme = if (backdropSeedValue == null) {
        baseScheme
    } else {
        remember(backdropSeedValue, darkTheme) {
            customScheme(backdropSeedValue, darkTheme, DefaultPaletteStyle)
        }
    }
    val backdropContainer by animateColorAsState(
        targetValue = if (backdropSeedValue == null) {
            baseScheme.surfaceContainer
        } else {
            lerp(homeScheme.primaryContainer, homeScheme.surfaceContainer, HomeBackdropTintBlend)
        },
        animationSpec = motionEffectsSpec<Color>(),
        label = "homeBackdrop",
    )

    CouiPosterTheme(homeScheme, darkTheme) {
        CouiTopBarScaffold(
            modifier = Modifier.padding(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
            ),
            collapseEnabled = false,
            topScrimEnabled = homeLayout != HomeLayout.Horizontal,
            containerColor = backdropContainer,
            titleContent = {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    CouiCapsuleButton(
                        modifier = Modifier
                            .wrapContentWidth()
                            .widthIn(
                                max = minOf(
                                    HomeSourceCapsuleMaxWidth,
                                    maxWidth - HomeTopBarControlSpacing,
                                ),
                            )
                            .couiNavBarCapsule()
                            .heightIn(min = 40.dp),
                        onClick = {
                            showSourceSheet.value = true
                            vm.refreshSubscribes()
                        },
                        style = CouiButtonStyle.Transparent,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        AVBoxLogo(androidPainter(R.drawable.ic_launcher_foreground), 26.dp)
                        Spacer(Modifier.width(6.dp))
                        CouiText(
                            text = currentSource?.name?.takeIf { it.isNotEmpty() }
                                ?: stringResource(Res.string.home_subscription_source),
                            kind = CouiTextKind.Search,
                            color = CouiTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_down),
                            contentDescription = null,
                            tint = CouiTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            },
            actions = {
                HomeTopBarActions(
                    onSearch = { PageRoute.SEARCH.start(context) },
                    onSearchSettings = { showSearchSettings.value = true },
                )
            },
        ) { topPad, _ ->
            if (heroBackdropEnabled && backdropPic.isNotEmpty()) {
                HomeHeroBackdrop(pic = backdropPic, scrimColor = backdropContainer)
            }
            when {
                pageLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CouiLoadingIndicator()
                    }
                }
                sources.isEmpty() -> LoadStateBox(
                    state = LoadState.Empty,
                    emptyText = stringResource(Res.string.home_no_source),
                    errorText = "",
                    retryText = "",
                    emptyIconRes = Res.drawable.ic_empty_record,
                    emptyAction = {
                        CouiCapsuleButton(onClick = { ConfigManageActivity.start(context) }, style = CouiButtonStyle.Primary) {
                            CouiText(text = stringResource(Res.string.config_add_subscribe), kind = CouiTextKind.Button)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                else -> key(subscriptionCid, sourceKey) {
                val grids = remember { mutableMapOf<String, LazyGridState>() }
                TabTopEffect(homeLayout to activeSortId) {
                    if (homeLayout == HomeLayout.Vertical) grids[activeSortId.orEmpty()]?.animateScrollToItem(0)
                    else listState.animateScrollToItem(0)
                }
                if (homeLayout == HomeLayout.Vertical) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ProvideTmdbPosterLookup(vm) {
                            HomeGridLayout(
                                gridStates = grids,
                                modifier = Modifier.pullToRefresh(
                                    isRefreshing = false,
                                    state = pullState,
                                    onRefresh = { vm.reload() },
                                ),
                                sorts = sorts,
                                partitions = partitions,
                                activeSortId = activeSortId,
                                sortLoadFailed = sortLoadFailed,
                                sourceKey = sourceKey,
                                topPadding = topPad,
                                contentPadding = PaddingValues(bottom = navBottom),
                                onCardClick = { video -> handleCardClick(vm, video, context) },
                                onCardLongClick = { video -> vodMenu.show(video) },
                                onSelectSort = { vm.ensureLoaded(it) },
                                onApplyFilter = { sortId, selection ->
                                    vm.partitions.value.firstOrNull { it.sort.id.orEmpty() == sortId }
                                        ?.let { vm.applyFilter(it, selection) }
                                },
                                onRetrySort = { vm.retrySort() },
                                onRetryPartition = { sortId ->
                                    vm.partitions.value.firstOrNull { it.sort.id.orEmpty() == sortId }
                                        ?.let { vm.retryPartition(it) }
                                },
                                onLoadMore = { sortId ->
                                    vm.partitions.value.firstOrNull { it.sort.id.orEmpty() == sortId }
                                        ?.let { vm.loadMorePartition(it) }
                                },
                            )
                        }
                        HomePullRefreshIndicator(
                            state = pullState,
                            topPadding = topPad + HomeGridTabRowHeight,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                } else LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .pullToRefresh(
                            isRefreshing = false,
                            state = pullState,
                            onRefresh = { vm.reload() },
                        ),
                    contentPadding = PaddingValues(bottom = 88.dp + navBottom),
                ) {
                    item(key = "hero") {
                        when {
                            rec.state == HomePartitionState.Ready && rec.videos.isNotEmpty() -> {
                                ProvideTmdbPosterLookup(vm) {
                                    HeroSpotlight(
                                        resolvePoster = vm::resolveHomePoster,
                                        items = remember(rec.videos, partitions, currentSource, sorts) {
                                            vm.heroPosters(rec.videos, partitions)
                                        },
                                        backdropColor = backdropContainer,
                                        onBackdropSeed = { argb -> backdropSeed = argb },
                                        onPosterPic = { pic -> backdropPic = pic },
                                        onCardClick = { video -> handleCardClick(vm, video, context) },
                                        fadeToBackdrop = heroBackdropEnabled,
                                    )
                                }
                            }
                            rec.state == HomePartitionState.Loading -> {
                                SkeletonBox(
                                    modifier = Modifier
                                        .fillParentMaxWidth()
                                        .height(heroSpotlightHeight(screenHeightDp)),
                                )
                            }
                            rec.state == HomePartitionState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillParentMaxWidth()
                                        .height(heroSpotlightHeight(screenHeightDp))
                                        .background(backdropContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    LoadStateBox(
                                        state = LoadState.Error(),
                                        emptyText = "",
                                        errorText = stringResource(Res.string.home_load_timeout),
                                        retryText = stringResource(Res.string.common_retry),
                                        errorIconRes = Res.drawable.ic_warning,
                                        onRetry = { vm.retryHome() },
                                    )
                                }
                            }
                            else -> {
                                Spacer(modifier = Modifier.height(topPad + 8.dp))
                            }
                        }
                    }
                    item(key = "cats") {
                        HomeCategoryChips(
                            sorts = sorts,
                            onOpenSort = { sort -> PartitionListActivity.startForPartition(context, sort) },
                        )
                    }
                    if (rec.state != HomePartitionState.Empty &&
                        (rec.state == HomePartitionState.Loading ||
                            rec.videos.size > HomeViewModel.HERO_VIDEO_COUNT)
                    ) {
                        item(key = "rec") {
                            ProvideTmdbPosterLookup(vm) {
                                PartitionSection(
                                    title = stringResource(Res.string.home_recommend),
                                    state = rec.state,
                                    videos = rec.videos.drop(HomeViewModel.HERO_VIDEO_COUNT),
                                    onLoadMore = {},
                                    onCardClick = { video -> handleCardClick(vm, video, context) },
                                    onCardLongClick = { video -> vodMenu.show(video) },
                                )
                            }
                        }
                    }
                    if (sortLoadFailed) {
                        item(key = "sort_error") {
                            LoadStateBox(
                                state = LoadState.Error(),
                                emptyText = "",
                                errorText = stringResource(Res.string.common_load_failed_network),
                                retryText = stringResource(Res.string.common_retry),
                                errorIconRes = Res.drawable.ic_warning,
                                onRetry = { vm.retrySort() },
                                modifier = Modifier.fillParentMaxWidth(),
                            )
                        }
                    }
                    itemsIndexed(partitions, key = { index, p -> index.toString() + "_" + p.sort.id.orEmpty() }) { _, p ->
                        ProvideTmdbPosterLookup(vm) {
                            PartitionSection(
                                title = p.sort.name ?: "",
                                state = p.state,
                                videos = p.videos,
                                onLoadMore = { vm.loadMorePartition(p) },
                                onCardClick = { video -> handleCardClick(vm, video, context) },
                                onCardLongClick = { video -> vodMenu.show(video) },
                                onOpenAll = {
                                    PartitionListActivity.startForPartition(context, p.sort)
                                },
                                onRetry = { vm.retryPartition(p) },
                            )
                        }
                    }
                }
            }
            }

            if (sources.isNotEmpty() && homeLayout == HomeLayout.Horizontal) {
                HomePullRefreshIndicator(
                    state = pullState,
                    topPadding = topPad,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }

    val sourceSheetSubscribes by vm.subscribeItems.collectAsStateWithLifecycle()
    val sourceSheetActiveIndex by vm.activeSubscribeIndex.collectAsStateWithLifecycle()
    CouiSourceSheet(
        visible = showSourceSheet,
        onSaveOrder = vm::saveSourceOrder,
        defaultOrder = vm::defaultSourceOrder,
        currentSource = currentSource,
        sources = sources,
        subscribeItems = sourceSheetSubscribes,
        activeSubscribeIndex = sourceSheetActiveIndex,
        onDismiss = { showSourceSheet.value = false },
        isSubscribeDisabled = vm::isSubscribeDisabled,
        onSourceDisabled = { Toast.makeText(context, R.string.toast_source_auto_disabled, Toast.LENGTH_LONG).show() },
        onSwitchSubscribe = vm::switchSubscribe,
        onSwitchSource = { bean ->
            showSourceSheet.value = false
            vm.switchSource(bean)
        },
        onRecheckSubscribes = { vm.refreshSubscribes() },
        onOpenConfigManage = {
            showSourceSheet.value = false
            ConfigManageActivity.start(context)
        },
    )

    CouiBottomSheet(
        visible = showSearchSettings,
        onDismissRequest = { showSearchSettings.value = false },
        showDragHandle = true,
        scrollableContent = false,
        titleContent = {
            CouiText(text = stringResource(Res.string.search_settings), kind = CouiTextKind.SheetTitle)
        },
    ) {
        val searchSources by vm.searchSources.collectAsStateWithLifecycle()
        val searchSettings by vm.searchSettings.collectAsStateWithLifecycle()
        Column(Modifier.fillMaxWidth().heightIn(max = (screenHeightDp() * 0.7f).dp)) {
            SearchPosterLayout(homeLayout, vm::setHomeLayout)
            Box(Modifier.fillMaxWidth().weight(1f, fill = false).padding(horizontal = 16.dp)) {
                SearchSiteSelection(
                    sources = searchSources.sources,
                    selected = searchSources.pickedKeys,
                    onApplySelection = vm::applySourceSelection,
                    ruleContent = {
                        if (searchSources.sources.isNotEmpty()) {
                            key(searchSources.apiUrl) {
                                SearchSiteRuleEditor(
                                    rules = searchSources.matches.keys.toList(),
                                    allSitesSelected = searchSources.pickedKeys.size == searchSources.sources.size,
                                    onAdd = vm::addSearchRule,
                                    onRemove = vm::removeSearchRule,
                                )
                            }
                        }
                    },
                ) {
                    Box(Modifier.fillMaxWidth().clip(CouiPageDefaults.shape).background(couiSettingsColors().card)) {
                        CouiSwitchRow(
                            title = stringResource(Res.string.search_exact),
                            checked = searchSettings.exactMatch,
                            onCheckedChange = vm::setExactMatch,
                        )
                    }
                }
            }
        }
    }

    val menuContext = LocalContext.current
    VodCardMenu(vodMenu) { menuContext.jumpToSearch(it) }
}

@Composable
internal fun HomeTopBarActions(onSearch: () -> Unit, onSearchSettings: () -> Unit) {
    Row(Modifier.couiNavBarCapsule()) {
        HomeTopBarAction(CouiIcons.Outlined.Search, stringResource(Res.string.common_search), onSearch)
        HomeTopBarAction(CouiIcons.Outlined.More, stringResource(Res.string.search_settings), onSearchSettings)
    }
}

@Composable
private fun HomeTopBarAction(icon: ImageVector, description: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier.size(40.dp).couiCapsulePress()
            .couiButtonFeedback(interactionSource = interaction)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = description, tint = CouiTheme.colorScheme.onSurface)
    }
}

@Composable
internal fun HomePullRefreshIndicator(
    state: PullToRefreshState,
    topPadding: Dp,
    modifier: Modifier = Modifier,
) {
    // Home switches to its loading content on release. Keep the gesture state
    // for both the vertical grid and the horizontal sections, with no idle spinner.
    val distance = state.distanceFraction
    if (distance <= 0f) return
    val fraction = distance.coerceAtMost(1f)
    Box(
        modifier = modifier
            .offset(y = topPadding + 16.dp * fraction)
            .size(44.dp)
            .graphicsLayer { alpha = fraction }
            .background(CouiTheme.colorScheme.surface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        CouiLoadingIndicator(
            modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = distance * 180f },
            progress = fraction,
        )
    }
}

private fun handleCardClick(vm: HomeViewModel, video: Movie.Video, context: android.content.Context) {
    context.dispatchVodCardClick(video, onAction = { vm.handleAction(it) })
}

@Composable
private fun PartitionSection(
    title: String,
    state: HomePartitionState,
    videos: List<Movie.Video>,
    onLoadMore: () -> Unit,
    onCardClick: (Movie.Video) -> Unit,
    onCardLongClick: (Movie.Video) -> Unit,
    onOpenAll: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    cardWidth: Dp = 110.dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CouiText(
                text = title,
                kind = CouiTextKind.TopBar,
                color = CouiTheme.colorScheme.onSurface,
                textAlign = TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onOpenAll != null) {
                HomeCapsule(
                    text = stringResource(Res.string.common_all),
                    onClick = onOpenAll,
                    trailingArrow = true,
                )
            }
        }
        when (state) {
            HomePartitionState.Idle -> Unit

            HomePartitionState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    repeat(3) {
                        SkeletonBox(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(16.dp)),
                            shape = RoundedCornerShape(16.dp),
                        )
                    }
                }
            }

            HomePartitionState.Empty -> CouiText(
                text = stringResource(Res.string.common_empty_content),
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            HomePartitionState.Error -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_warning),
                        contentDescription = null,
                        tint = CouiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    CouiText(
                        text = stringResource(Res.string.common_load_failed_network),
                        kind = CouiTextKind.ItemSummary,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (onRetry != null) CouiCapsuleButton(onClick = onRetry, style = CouiButtonStyle.Transparent) {
                        CouiText(
                            text = stringResource(Res.string.common_retry),
                            kind = CouiTextKind.Button,
                            color = CouiTheme.colorScheme.accentOnSurface,
                        )
                    }
                }
            }

            HomePartitionState.Ready -> {
                val videoKeys = remember(videos) { videos.uniqueLazyKeys { it.id.orEmpty() } }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(
                        videos,
                        key = { index, _ -> videoKeys.getOrElse(index) { "__idx_$index" } },
                    ) { _, video ->
                        VodCard(
                            video = video,
                            onClick = { onCardClick(video) },
                            onLongClick = { onCardLongClick(video) },
                            modifier = Modifier.width(cardWidth),
                            style = VodCardStyle.Stacked,
                        )
                    }
                    item(key = "more_$title") {
                        LaunchedEffect(videos.size) { onLoadMore() }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCategoryChips(
    sorts: List<MovieSort.SortData>,
    onOpenSort: (MovieSort.SortData) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (sorts.isEmpty()) return
    Column(modifier = modifier.padding(top = 24.dp, bottom = 8.dp)) {
        CouiText(
            text = stringResource(Res.string.home_all_categories),
            kind = CouiTextKind.TopBar,
            textAlign = TextAlign.Start,
            color = CouiTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(sorts) { sort ->
                HomeCapsule(
                    text = sort.name ?: "",
                    onClick = { onOpenSort(sort) },
                )
            }
        }
    }
}

@Composable
private fun HomeCapsule(
    text: String,
    onClick: () -> Unit,
    trailingArrow: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val dark = CouiTheme.isDark
    val tint = if (dark) Color.White else Color.Black
    // Give both category labels and the All action a stable surface over the changing poster.
    val fill = CouiTheme.colorScheme.container.copy(alpha = 0.70f)
    // Keep the touch target larger than the visual pill. LazyRow owns horizontal drags.
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .couiCapsulePress()
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = if (trailingArrow) 60.dp else 64.dp)
                .heightIn(min = if (trailingArrow) 32.dp else 36.dp)
                .clip(CircleShape)
                .background(fill)
                .capsuleFinish(CircleShape, dark)
                .couiButtonFeedback(interactionSource = interaction)
                .padding(
                    start = if (trailingArrow) 12.dp else 16.dp,
                    end = if (trailingArrow) 8.dp else 16.dp,
                    top = 5.dp, bottom = 5.dp,
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CouiText(
                text = text,
                kind = if (trailingArrow) CouiTextKind.ItemValue else CouiTextKind.Search,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailingArrow) {
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = CouiIcons.Filled.Next,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

package com.github.avbox.osc.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import com.github.avbox.osc.ui.components.ControlVisibility
import androidx.compose.ui.graphics.lerp
import com.github.avbox.osc.ui.components.selectionProgress
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.avbox.osc.ui.components.ClearFocusOnImeDismiss
import com.github.avbox.osc.ui.components.CouiBackButton
import com.github.avbox.osc.ui.components.CouiBarCapsuleSize
import com.github.avbox.osc.ui.components.CouiBarIconButton
import com.github.avbox.osc.ui.components.CouiChoiceMenu
import com.github.avbox.osc.ui.components.CouiTopBarScaffold
import com.github.avbox.osc.ui.components.VodCardMenu
import com.github.avbox.osc.ui.components.couiNavBarCapsule
import com.github.avbox.osc.ui.components.rememberVodCardMenuState
import com.github.avbox.osc.ui.page.CouiDeleteDialog
import com.github.avbox.osc.ui.page.CouiDeleteRequest
import com.github.avbox.osc.ui.page.jumpToSearch
import com.github.avbox.osc.ui.page.openVodCardOrDetail
import com.github.avbox.osc.util.SearchLayout
import com.github.avbox.shared.ui.resources.*
import com.github.avbox.osc.ui.components.CouiCapsuleButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.textfield.TextField
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private const val SuggestDebounceMs = 120L

@Composable
private fun rememberSearchViewModel(initialQuery: String): SearchViewModel {
    return viewModel(initializer = { SearchViewModel(initialQuery) })
}

@Composable
fun SearchScreen(
    initialQuery: String = "",
    onClose: () -> Unit,
    vm: SearchViewModel = rememberSearchViewModel(initialQuery),
) {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val focusManager = LocalFocusManager.current
    val results by vm.results.collectAsState()
    val running by vm.running.collectAsState()
    val hotSearch by vm.hotSearch.collectAsState()
    val queryState = rememberTextFieldState(initialQuery)
    val query = queryState.text.toString().trim()
    var selectedSource by remember { mutableStateOf<String?>(null) }
    val history by vm.searchHistory.collectAsState()
    var confirmClear by remember { mutableStateOf(false) }
    val searchedTitle by vm.searchedTitle.collectAsState()
    val exactMatch by vm.exactMatch.collectAsState()
    val sitesEmpty by vm.sitesEmpty.collectAsState()
    val vodMenu = rememberVodCardMenuState(
        lookupCollected = vm::isVideoCollected,
        onCollectToggle = vm::toggleVideoCollect,
    )
    val resultLayout by vm.resultLayout.collectAsState()
    val incognito by vm.incognito.collectAsState()

    val showResults = query.isNotEmpty() && query == searchedTitle
    val suggestionQuery = if (showResults) "" else query
    var suggest by remember(suggestionQuery) { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(suggestionQuery) {
        if (suggestionQuery.isNotEmpty()) {
            delay(SuggestDebounceMs)
            suggest = vm.fetchSuggest(suggestionQuery)
        }
    }

    LaunchedEffect(resultLayout) {
        selectedSource = null
    }

    fun submit(text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        if (queryState.text.toString() != t) queryState.setTextAndPlaceCursorAtEnd(t)
        focusManager.clearFocus()
        hideIme(activity)
        selectedSource = null
        vm.search(t)
    }

    CouiTopBarScaffold(
        collapseEnabled = false,
        actionEndPadding = 4.dp,
        titleContent = {
            CouiSearchInput(state = queryState, onSearch = ::submit)
        },
        navigationIcon = { CouiBackButton(onClose) },
        actions = {
            val layouts = listOf(SearchLayout.Horizontal, SearchLayout.Vertical)
            CouiChoiceMenu(
                labels = listOf(
                    stringResource(Res.string.search_result_layout_horizontal),
                    stringResource(Res.string.search_result_layout_vertical),
                ),
                selectedIndex = layouts.indexOf(resultLayout),
                onSelected = { vm.setResultLayout(layouts[it]) },
            ) { open ->
                CouiBarIconButton(onClick = open) {
                    Icon(
                        modifier = Modifier.size(22.dp),
                        imageVector = CouiIcons.Outlined.More,
                        contentDescription = stringResource(Res.string.search_result_layout),
                        tint = CouiTheme.colorScheme.onSurface,
                    )
                }
            }
        },
    ) { topPad, bottomPad ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                },
        ) {
            Crossfade(
                targetState = showResults,
                animationSpec = tween(170),
                label = "searchResults",
            ) { resultsVisible ->
                if (!resultsVisible) {
                    SearchIdleContent(
                        history = history,
                        hotSearch = hotSearch,
                        suggest = suggest,
                        query = query,
                        topPad = topPad,
                        incognito = incognito,
                        onSearch = { submit(it) },
                        onClearHistory = { confirmClear = true },
                        onRemoveHistory = { word -> vm.removeSearchHistory(word) },
                        showSectionIcons = false,
                        bottomPad = bottomPad,
                    )
                } else if (sitesEmpty) {
                    SearchEmptyBox(text = stringResource(Res.string.search_no_site))
                } else key(searchedTitle) {
                    SearchResultsSection(
                        tmdbCache = vm,
                        results = results,
                        running = running,
                        selectedSource = selectedSource,
                        onSelectSource = {
                            focusManager.clearFocus()
                            selectedSource = it
                        },
                        resultLayout = resultLayout,
                        listState = rememberLazyListState(),
                        searchedTitle = searchedTitle,
                        exactMatch = exactMatch,
                        topPad = topPad,
                        onCardClick = {
                            focusManager.clearFocus()
                            context.openVodCardOrDetail(it)
                        },
                        onCardLongClick = { vodMenu.show(it) },
                        onOpenAll = { videos, name ->
                            PartitionListActivity.startForSearch(context, videos, name)
                        },
                    )
                }
            }
        }
    }

    CouiDeleteDialog(
        request = if (confirmClear && !incognito && history.isNotEmpty()) {
            CouiDeleteRequest(
                title = stringResource(Res.string.search_history_clear),
                message = stringResource(Res.string.search_history_clear_message),
                onConfirm = vm::clearSearchHistory,
            )
        } else null,
        onDismiss = { confirmClear = false },
    )
    VodCardMenu(vodMenu) { context.jumpToSearch(it) }
}

@Composable
internal fun CouiSearchInput(state: TextFieldState, onSearch: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    ClearFocusOnImeDismiss(LocalFocusManager.current, focused)
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val canClear = state.text.isNotEmpty()
    val focusProgress = selectionProgress(focused)
    Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(CouiBarCapsuleSize)) {
        Box(Modifier.matchParentSize().couiNavBarCapsule())
        TextField(
            state = state,
            modifier = Modifier.fillMaxSize().clip(CircleShape)
                .focusRequester(focusRequester).onFocusChanged { focused = it.isFocused },
            placeholder = stringResource(Res.string.search_field_hint),
            textStyle = rememberCouiTextStyle(CouiTextKind.Search),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { onSearch(state.text.toString()) },
            contentPadding = PaddingValues(start = 12.dp, end = if (canClear) 4.dp else 12.dp),
            leading = {
                Icon(
                    modifier = Modifier.size(20.dp),
                    imageVector = CouiIcons.Outlined.Search,
                    contentDescription = null,
                    tint = lerp(CouiTheme.colorScheme.onSurfaceVariant, CouiTheme.colorScheme.accentOnSurface, focusProgress),
                )
            },
            trailing = {
                ControlVisibility(canClear) {
                    CouiCapsuleButton(
                        modifier = Modifier.size(40.dp),
                        enabled = canClear,
                        onClick = {
                            state.setTextAndPlaceCursorAtEnd("")
                            focusRequester.requestFocus()
                            keyboard?.show()
                        },
                        style = CouiButtonStyle.Transparent,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Icon(
                            modifier = Modifier.size(18.dp),
                            imageVector = CouiIcons.Filled.Close,
                            contentDescription = stringResource(Res.string.common_clear),
                            tint = CouiTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )
    }
}

package com.github.avbox.osc.ui.page

import com.github.avbox.osc.ui.uniqueLazyKeys
import com.github.avbox.osc.ui.components.platformClickable
import androidx.compose.foundation.shape.CircleShape
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.github.avbox.osc.bean.SourceBean
import com.github.avbox.osc.ui.components.CouiBlurDialog
import com.github.avbox.osc.ui.components.CouiChoiceMenu
import com.github.avbox.osc.ui.components.CouiChoiceRow
import com.github.avbox.osc.ui.components.couiSettingsColors
import com.github.avbox.osc.ui.components.useCouiOverlayFallback
import com.github.avbox.osc.util.SiteSearch
import com.github.avbox.shared.ui.resources.*
import com.github.avbox.osc.ui.components.CouiCapsuleButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Item
import com.itos.coui.sheet.BottomSheet as CouiBottomSheet
import com.itos.coui.sheet.CouiSheetButton
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.textfield.CouiTextFieldDefaults
import com.itos.coui.textfield.TextField as CouiTextField
import com.itos.coui.textfield.UnderlinedTextField
import org.jetbrains.compose.resources.stringResource

@Composable
fun CouiSourceSheet(
    visible: MutableState<Boolean>,
    onSaveOrder: (List<SourceBean>) -> Unit,
    defaultOrder: () -> List<SourceBean>,
    currentSource: SourceBean?,
    sources: List<SourceBean>,
    subscribeItems: List<SubscribeSource>,
    activeSubscribeIndex: Int,
    onDismiss: () -> Unit,
    onSwitchSubscribe: (SubscribeSource) -> Unit,
    onSwitchSource: (SourceBean) -> Unit,
    onRecheckSubscribes: () -> Unit,
    onOpenConfigManage: () -> Unit,
    onSourceDisabled: () -> Unit,
    isSubscribeDisabled: (SubscribeSource) -> Boolean,
) {
    val currentKey = currentSource?.key
    var ordered by remember { mutableStateOf(sources) }
    var sorting by remember { mutableStateOf(false) }
    var dragging by remember(visible.value, sources, activeSubscribeIndex) { mutableStateOf<SourceBean?>(null) }
    // Keep the current rows during the sheet's exit. Refresh when opened or when the subscription changes.
    LaunchedEffect(visible.value, sources, activeSubscribeIndex) {
        if (visible.value) {
            ordered = sources
            sorting = false
        }
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val pageColors = couiSettingsColors()
    val leading = CouiSheetButton(
        onClick = {
            keyboard?.hide()
            if (sorting) {
                val original = defaultOrder()
                if (original.size == sources.size && original.toSet() == sources.toSet()) ordered = original
            } else onDismiss()
        },
        label = stringResource(if (sorting) Res.string.theme_reset else Res.string.common_cancel),
        enabled = visible.value && dragging == null,
    )
    val trailing = CouiSheetButton(
        onClick = {
            keyboard?.hide()
            if (sorting) onSaveOrder(ordered)
            onDismiss()
        },
        label = stringResource(if (sorting) Res.string.common_save else Res.string.common_confirm),
        enabled = visible.value && dragging == null,
    )
    val fallback = useCouiOverlayFallback(visible.value)
    val title = stringResource(if (sorting) Res.string.home_source_sort else Res.string.home_subscription_source)
    CouiBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showDragHandle = true,
        scrollableContent = false,
        leadingButton = leading.takeUnless { fallback },
        trailingButton = trailing.takeUnless { fallback },
        titleContent = {
            if (fallback) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SourceSheetAction(leading)
                    CouiText(modifier = Modifier.weight(1f), text = title, kind = CouiTextKind.SheetTitle)
                    SourceSheetAction(trailing)
                }
            } else {
                CouiText(text = title, kind = CouiTextKind.SheetTitle)
            }
        },
    ) {
        var query by remember { mutableStateOf("") }
        val listState = remember {
            val i = currentKey?.let { k -> sources.indexOfFirst { it.key == k } } ?: -1
            LazyListState(firstVisibleItemIndex = (i - 1).coerceAtLeast(0))
        }
        val filtered = remember(ordered, query) { SiteSearch.filter(ordered, query) }
        val rowKeys = remember(filtered) { filtered.uniqueLazyKeys { it.key?.takeIf(String::isNotBlank) ?: it.name.orEmpty() } }
        val haptic = LocalHapticFeedback.current
        val layoutDirection = LocalLayoutDirection.current
        val moveUp = stringResource(Res.string.home_source_move_up)
        val moveDown = stringResource(Res.string.home_source_move_down)
        val moveFirst = stringResource(Res.string.home_source_move_first)
        val moveLast = stringResource(Res.string.home_source_move_last)
        val moveTo = stringResource(Res.string.home_source_move_to)
        val menuLabels = listOf(moveFirst, moveUp, moveDown, moveLast, moveTo)
        val sortLabel = stringResource(Res.string.home_source_sort)
        var positionTarget by remember(sorting, query, sources) { mutableStateOf<SourceBean?>(null) }
        var pointerY by remember { mutableStateOf(0f) }
        var grabOffset by remember { mutableStateOf(0f) }
        var moved by remember { mutableStateOf(false) }
        val density = LocalDensity.current
        val edge = with(density) { 64.dp.toPx() }
        val maxSpeed = with(density) { 900.dp.toPx() }
        val latestFiltered by rememberUpdatedState(filtered)
        fun move(moving: SourceBean, to: Int) {
            val changed = moveSourceInResults(ordered, latestFiltered, moving, to)
            if (changed === ordered) return
            ordered = changed
            // A stable key at the first visible slot must not pull the viewport along with it.
            if (dragging != null) {
                listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
            } else if (listState.layoutInfo.visibleItemsInfo.none { it.index == to && it.offset >= 0 && it.offset + it.size <= listState.layoutInfo.viewportEndOffset }) {
                listState.requestScrollToItem((to - 1).coerceAtLeast(0))
            }
        }
        fun moveToTarget() {
            val moving = dragging ?: return
            val layout = listState.layoutInfo
            val y = pointerY.coerceIn(0f, (layout.viewportEndOffset - 1).coerceAtLeast(0).toFloat())
            val target = layout.visibleItemsInfo.firstOrNull {
                y >= it.offset && y < it.offset + it.size
            } ?: return
            move(moving, target.index)
        }
        LaunchedEffect(dragging, moved, density) {
            if (dragging == null || !moved) return@LaunchedEffect
            var previous = withFrameNanos { it }
            while (dragging != null && moved) {
                val now = withFrameNanos { it }
                val dt = (now - previous).coerceAtMost(32_000_000L) / 1_000_000_000f
                previous = now
                val speed = sourceScrollSpeed(pointerY, listState.layoutInfo.viewportEndOffset.toFloat(), edge)
                if (speed != 0f && listState.scrollBy(speed * maxSpeed * dt) != 0f) moveToTarget()
            }
        }
        val showSubscriptions = !sorting && subscribeItems.isNotEmpty()
        SourcePositionDialog(
            visible = positionTarget != null,
            count = filtered.size,
            onDismiss = { positionTarget = null },
            onMove = { target ->
                positionTarget?.let { move(it, target) }
                positionTarget = null
            },
        )
        CouiTextField(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(CircleShape).background(pageColors.card),
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(Res.string.home_site_search_hint),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            contentPadding = PaddingValues(
                start = 16.dp, end = if (showSubscriptions) 4.dp else 16.dp, top = 14.dp, bottom = 14.dp,
            ),
            leading = {
                CouiIcon(
                    modifier = Modifier.size(20.dp),
                    imageVector = CouiIcons.Outlined.Search,
                    contentDescription = null,
                    tint = pageColors.summary,
                )
            },
            trailing = {
                if (showSubscriptions) {
                    SubscriptionMenu(
                        subscriptions = subscribeItems,
                        activeIndex = activeSubscribeIndex,
                        onOpen = {
                            keyboard?.hide()
                            onRecheckSubscribes()
                        },
                        onSelect = { item ->
                            if (isSubscribeDisabled(item)) {
                                onSourceDisabled()
                            } else {
                                onDismiss()
                                onSwitchSubscribe(item)
                            }
                        },
                    )
                }
            },
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp)
                .then(if (sorting) Modifier else Modifier.selectableGroup())
                .heightIn(max = 420.dp).clip(RoundedCornerShape(24.dp)).background(pageColors.card)
                .pointerInput(visible.value, sources, activeSubscribeIndex, query, layoutDirection) {
                    // Keep this detector alive while the first long press changes the row layout.
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val row = listState.layoutInfo.visibleItemsInfo.firstOrNull {
                            down.position.y >= it.offset && down.position.y < it.offset + it.size
                        } ?: return@awaitEachGesture
                        val bean = latestFiltered.getOrNull(row.index) ?: return@awaitEachGesture
                        val endDistance = if (layoutDirection == LayoutDirection.Ltr) size.width - down.position.x else down.position.x
                        val handle = sorting && endDistance <= 64.dp.toPx()
                        val start = if (handle) {
                            // Let a tap reach the menu; claim a drag before the list starts scrolling.
                            var change = down
                            while ((change.position - down.position).getDistance() < viewConfiguration.touchSlop) {
                                change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                                    ?: return@awaitEachGesture
                                if (!change.pressed || change.isConsumed) return@awaitEachGesture
                            }
                            change
                        } else {
                            val press = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            press
                        }
                        start.consume()
                        val original = ordered
                        keyboard?.hide()
                        sorting = true
                        grabOffset = down.position.y - row.offset
                        pointerY = start.position.y
                        moved = handle
                        dragging = bean
                        var completed = false
                        try {
                            if (handle) moveToTarget()
                            while (true) {
                                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == start.id } ?: break
                                if (change.isConsumed) break
                                change.consume()
                                if (!change.pressed) {
                                    completed = true
                                    break
                                }
                                if (!moved && kotlin.math.abs(change.position.y - start.position.y) < viewConfiguration.touchSlop) continue
                                moved = true
                                pointerY = change.position.y
                                moveToTarget()
                            }
                        } finally {
                            if (!completed) ordered = original
                            moved = false
                            dragging = null
                        }
                    }
                },
            state = listState,
            contentPadding = PaddingValues(0.dp),
        ) {
            if (filtered.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 32.dp), contentAlignment = Alignment.Center) {
                        CouiText(
                            text = stringResource(if (query.isEmpty()) Res.string.config_empty_subscribe else Res.string.home_site_search_empty),
                            kind = CouiTextKind.ItemSummary, color = pageColors.summary,
                        )
                    }
                }
            } else {
                itemsIndexed(filtered, key = { index, _ -> rowKeys[index] }) { index, bean ->
                    val selected = currentKey != null && bean.key == currentKey
                    val moving = dragging === bean
                    val dragModifier = if (moving) Modifier.zIndex(1f).graphicsLayer {
                        val row = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                        if (row != null) {
                            val bottom = (listState.layoutInfo.viewportEndOffset - row.size).coerceAtLeast(0)
                            translationY = (pointerY - grabOffset).coerceIn(0f, bottom.toFloat()) - row.offset
                        }
                        shadowElevation = 6.dp.toPx()
                        shape = RoundedCornerShape(16.dp)
                        clip = true
                    }.background(pageColors.card) else Modifier.animateItem()
                    androidx.compose.foundation.layout.Column(dragModifier.fillMaxWidth()) {
                        val label = bean.name ?: bean.key.orEmpty()
                        if (sorting) {
                            if (index > 0 && !moving) Divider(startIndent = 16.dp, endIndent = 16.dp)
                            Item(
                                modifier = Modifier.semantics(mergeDescendants = true) {
                                    customActions = buildList {
                                        if (index > 0) add(CustomAccessibilityAction(moveUp) { move(bean, index - 1); true })
                                        if (index < filtered.lastIndex) add(CustomAccessibilityAction(moveDown) { move(bean, index + 1); true })
                                    }
                                },
                                title = { CouiText(text = label, kind = CouiTextKind.ItemTitle, color = pageColors.title) },
                                trailing = {
                                    CouiChoiceMenu(menuLabels, selectedIndex = -1, buttonAnchor = true, onSelected = { action ->
                                        when (action) {
                                            0 -> move(bean, 0)
                                            1 -> move(bean, index - 1)
                                            2 -> move(bean, index + 1)
                                            3 -> move(bean, filtered.lastIndex)
                                            4 -> positionTarget = bean
                                        }
                                    }) { open ->
                                        Box(
                                            Modifier.size(48.dp).clip(CircleShape).platformClickable {
                                                keyboard?.hide()
                                                open()
                                            },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CouiIcon(
                                                painter = painterResource(Res.drawable.ic_source_reorder),
                                                modifier = Modifier.size(24.dp),
                                                contentDescription = "$sortLabel $label",
                                                tint = pageColors.summary,
                                            )
                                        }
                                    }
                                },
                            )
                        } else CouiChoiceRow(label, selected, index > 0) {
                            if (!sorting) {
                                keyboard?.hide()
                                if (!selected) onSwitchSource(bean) else onDismiss()
                            }
                        }
                    }
                }
            }
            if (!sorting) item {
                Divider(startIndent = 16.dp, endIndent = 16.dp)
                Item(
                    onClick = { keyboard?.hide(); onOpenConfigManage() },
                    title = {
                        CouiText(text = stringResource(Res.string.settings_config_manage), kind = CouiTextKind.ItemTitle, color = pageColors.title)
                    },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SourceSheetAction(action: CouiSheetButton) {
    CouiCapsuleButton(
        onClick = action.onClick,
        enabled = action.enabled,
        style = CouiButtonStyle.Transparent,
    ) {
        CouiText(text = requireNotNull(action.label), kind = CouiTextKind.Button)
    }
}

@Composable
private fun SubscriptionMenu(
    subscriptions: List<SubscribeSource>,
    activeIndex: Int,
    onOpen: () -> Unit,
    onSelect: (SubscribeSource) -> Unit,
) {
    val labels = remember(subscriptions) { subscriptions.map { it.name.ifBlank { it.url } } }
    val current = labels.getOrNull(activeIndex)?.let { stringResource(Res.string.config_current_vod_source, it) }
    CouiChoiceMenu(
        labels = labels,
        selectedIndex = activeIndex,
        onSelected = { index -> onSelect(subscriptions[index]) },
        buttonAnchor = true,
        showSelectionCheckmark = true,
    ) { open ->
        CouiCapsuleButton(
            modifier = Modifier.size(48.dp).semantics { if (current != null) stateDescription = current },
            style = CouiButtonStyle.Transparent,
            contentPadding = PaddingValues(0.dp),
            onClick = {
                onOpen()
                open()
            },
        ) {
            CouiIcon(
                imageVector = CouiIcons.Outlined.More,
                contentDescription = stringResource(Res.string.home_subscription_source),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SourcePositionDialog(visible: Boolean, count: Int, onDismiss: () -> Unit, onMove: (Int) -> Unit) {
    var input by remember { mutableStateOf("") }
    LaunchedEffect(visible) { if (visible) input = "" }
    val target = sourcePosition(input, count)
    val submit: () -> Unit = { if (visible) target?.let(onMove) }
    CouiBlurDialog(
        visible = visible,
        title = stringResource(Res.string.home_source_move_to),
        onDismissRequest = onDismiss,
        confirmAction = CouiDialogAction(
            text = stringResource(Res.string.common_confirm),
            enabled = visible && target != null,
            onClick = submit,
        ),
        dismissAction = CouiDialogAction(text = stringResource(Res.string.common_cancel), onClick = onDismiss),
    ) {
        val range = stringResource(Res.string.home_source_position, count)
        val invalid = input.isNotEmpty() && target == null
        val colors = CouiTextFieldDefaults.underlinedColors()
        UnderlinedTextField(
            modifier = Modifier.fillMaxWidth().padding(horizontal = CouiDialogDefaults.contentPadding)
                .padding(bottom = 18.dp).semantics { if (invalid) error(range) },
            enabled = visible,
            value = input,
            onValueChange = { value -> if (value.all { it.isDigit() }) input = value },
            title = range,
            colors = if (invalid) colors.copy(
                indicator = colors.errorCounter,
                focusedIndicator = colors.errorCounter,
            ) else colors,
            contentPadding = PaddingValues(top = 10.dp, bottom = 11.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
        )
    }
}

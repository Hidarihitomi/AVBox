package com.github.avbox.osc.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.github.avbox.osc.ui.components.ControlIconTransition
import com.github.avbox.osc.ui.components.ControlVisibility
import androidx.compose.ui.graphics.lerp
import com.github.avbox.osc.ui.components.selectionProgress
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.github.avbox.osc.bean.LiveChannelGroup
import com.github.avbox.osc.player.core.PlayState
import com.github.avbox.osc.ui.components.CouiBackButton
import com.github.avbox.osc.ui.components.CouiBlurDialog
import com.github.avbox.osc.ui.components.CouiLoadingIndicator
import com.github.avbox.osc.ui.components.CouiSwitchRow
import com.github.avbox.osc.ui.components.LoadState
import com.github.avbox.osc.ui.components.LoadStateBox
import com.github.avbox.osc.ui.components.RegisterOverlayBlurSuppression
import com.github.avbox.osc.ui.components.SheetHeightFraction
import com.github.avbox.shared.ui.resources.*
import com.github.avbox.osc.ui.components.CouiCapsuleButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.radiobutton.RadioButton
import com.itos.coui.sheet.BottomSheet
import com.itos.coui.slider.CouiSliderDefaults
import com.itos.coui.slider.Slider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.theme.CouiTheme
import java.util.ArrayList
import java.util.Date
import kotlin.math.max
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun LiveScreen(state: LivePlayUiState, actions: LivePlayActions) {
    val playingFullscreen = state.frame.pageState == PageState.READY && state.frame.isFullBox
    Box(
        modifier = Modifier.fillMaxSize()
            .background(if (playingFullscreen) Color.Black else CouiTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        when (state.frame.pageState) {
            PageState.LOADING -> CouiLoadingIndicator()
            PageState.EMPTY -> LoadStateBox(
                state = LoadState.Empty,
                emptyText = stringResource(Res.string.live_empty_channels),
                errorText = "",
                retryText = stringResource(Res.string.common_retry),
                emptyIconRes = Res.drawable.ic_empty_record,
                emptyAction = {
                    CouiCapsuleButton(modifier = Modifier.widthIn(min = 80.dp), onClick = actions.page.onRetryLoad) {
                        Text(text = stringResource(Res.string.common_retry), kind = CouiTextKind.Button)
                    }
                },
                modifier = Modifier.fillMaxSize().padding(16.dp),
            )
            PageState.READY -> LiveReadyContent(state, actions)
        }
        EpgSheet(
            epg = state.epg,
            onDismiss = actions.epg.onDismiss,
            onRowClicked = actions.epg.onRowClicked,
        )
        SettingsSheet(
            settings = state.settings,
            onItemClick = actions.settings.onItemClick,
            onItemLongClick = actions.settings.onItemLongClick,
            onDismiss = actions.settings.onDismiss,
        )
        LivePasswordDialog(
            target = state.passwordDialogTarget,
            onConfirm = actions.page.onPasswordConfirm,
            onDismiss = actions.page.onPasswordDismiss,
        )
    }
}

@Composable
private fun LivePasswordDialog(
    target: Pair<Int, Int>?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var password by remember(target) { mutableStateOf("") }
    val submit: () -> Unit = { if (target != null && password.isNotBlank()) onConfirm(password.trim()) }
    CouiBlurDialog(
        visible = target != null,
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.live_password_title),
        confirmAction = CouiDialogAction(
            text = stringResource(Res.string.common_confirm),
            enabled = password.isNotBlank(),
            style = CouiDialogActionStyle.Primary,
            onClick = submit,
        ),
        dismissAction = CouiDialogAction(stringResource(Res.string.common_cancel), onDismiss),
    ) {
        UnderlinedTextField(
            modifier = Modifier.fillMaxWidth().padding(horizontal = CouiDialogDefaults.contentPadding).padding(bottom = 18.dp),
            contentPadding = PaddingValues(vertical = 15.dp),
            enabled = target != null,
            value = password,
            onValueChange = { password = it },
            placeholder = stringResource(Res.string.live_password_hint),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
        )
    }
}

@Composable
private fun LiveReadyContent(state: LivePlayUiState, actions: LivePlayActions) {
    val configuration = LocalConfiguration.current
    val shortEdge = minOf(configuration.screenWidthDp, configuration.screenHeightDp).dp
    val longEdge = maxOf(configuration.screenWidthDp, configuration.screenHeightDp).dp
    val previewHeight = (shortEdge * 9f / 16f)
        .coerceAtLeast(150.dp)
        .coerceAtMost(maxOf(150.dp, longEdge / 2))
    Column(modifier = Modifier.fillMaxSize()) {
        PlayerArea(
            state = state,
            actions = actions,
            modifier = if (state.frame.isFullBox) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .statusBarsPadding()
                    .height(previewHeight)
            },
        )
        if (!state.frame.isFullBox) {
            ChannelInfoSection(info = state.channelInfo, timeshift = state.timeshift, overlay = state.overlay)
            ChannelListSection(
                channelList = state.channelList,
                onToggleGroup = actions.list.onToggleGroup,
                onSelectChannel = actions.list.onSelectChannel,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PlayerArea(state: LivePlayUiState, actions: LivePlayActions, modifier: Modifier) {
    val videoView = actions.player.videoView()
    Box(modifier = modifier.background(Color.Black)) {
        if (videoView != null) {
            RegisterOverlayBlurSuppression()
            AndroidView(
                factory = { videoView },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (state.player.snapshotVisible) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                state.player.snapshotBitmap?.let { bitmap ->
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                CouiLoadingIndicator(color = Color.White)
            }
        }
        if (!state.player.snapshotVisible &&
            (state.player.playState == PlayState.PREPARING || state.player.playState == PlayState.BUFFERING)
        ) {
            CouiLoadingIndicator(modifier = Modifier.align(Alignment.Center).size(40.dp), color = Color.White)
        }
        if (state.player.resolutionVisible && state.player.resolutionText.isNotEmpty()) {
            Text(
                text = state.player.resolutionText,
                kind = CouiTextKind.GroupTitle,
                color = Color.White,
                modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        state.player.gestureHintText?.let { hint ->
            Text(
                text = hint,
                kind = CouiTextKind.ItemTitle,
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
        AnimatedVisibility(
            visible = state.timeshift.isBackState && state.overlay.visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(tween(155)) + slideInVertically(tween(190)) { it / 3 },
            exit = fadeOut(tween(125)) + slideOutVertically(tween(150)) { it / 3 },
        ) {
            TimeshiftBar(
                timeshift = state.timeshift,
                paused = state.player.playState == PlayState.PAUSED,
                onSeek = actions.player.onTimeshiftSeek,
                onTogglePlay = actions.player.onTimeshiftTogglePlay,
                modifier = Modifier,
            )
        }
        ControlVisibility(state.frame.isFullBox && state.overlay.visible, Modifier.align(Alignment.TopStart)) {
            CouiBackButton(
                onClick = actions.player.onExitFullscreen,
                modifier = Modifier.padding(6.dp),
                overVideo = true,
                description = stringResource(Res.string.live_exit_fullscreen),
            )
        }
        ControlVisibility(!state.frame.isFullBox || state.overlay.visible, Modifier.align(Alignment.TopEnd)) {
            PlayerCornerButtons(actions.player, Modifier)
        }
    }
}

@Composable
private fun PlayerCornerButtons(actions: LivePlayerActions, modifier: Modifier) {
    Row(modifier = modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PlayerCornerButton(
            icon = {
                Icon(
                    painter = painterResource(Res.drawable.ic_live_schedule),
                    contentDescription = stringResource(Res.string.live_epg),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            },
            onClick = actions.onEpgSheetOpen,
        )
        PlayerCornerButton(
            icon = {
                Icon(
                    imageVector = CouiIcons.Outlined.Setting,
                    contentDescription = stringResource(Res.string.live_settings),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            },
            onClick = actions.onSettingsSheetOpen,
        )
    }
}

@Composable
private fun PlayerCornerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    CouiCapsuleButton(
        modifier = modifier.size(44.dp).background(Color.Black.copy(alpha = 0.48f), RoundedCornerShape(50)),
        onClick = onClick,
        style = CouiButtonStyle.Transparent,
        contentPadding = PaddingValues(0.dp),
        dark = true,
    ) { icon() }
}

@Composable
private fun TimeshiftBar(
    timeshift: LiveTimeshiftUi,
    paused: Boolean,
    onSeek: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val playLabel = stringResource(Res.string.player_play_pause)
        CouiCapsuleButton(
            modifier = Modifier.semantics { contentDescription = playLabel },
            onClick = onTogglePlay,
            style = CouiButtonStyle.Transparent,
            contentPadding = PaddingValues(0.dp),
            dark = true,
        ) {
            ControlIconTransition(if (paused) Res.drawable.player_ic_play else Res.drawable.player_ic_pause) { current ->
                Icon(
                    painter = painterResource(current),
                    modifier = Modifier.size(24.dp),
                    contentDescription = null,
                    tint = Color.White,
                )
            }
        }
        val seekRange = 0f..max(timeshift.duration, 1).toFloat()
        val seekPosition = timeshift.position.toFloat().coerceIn(seekRange)
        val seekLabel = stringResource(Res.string.live_replaying)
        val time = LiveEpgParser.durationToString(timeshift.position) + " / " + LiveEpgParser.durationToString(timeshift.duration)
        Slider(
            value = seekPosition,
            valueRange = seekRange,
            onValueChange = onSeek,
            dark = true,
            colors = CouiSliderDefaults.colors(CouiTheme.colorScheme.controlAccent, dark = true),
            modifier = Modifier.weight(1f).semantics {
                contentDescription = seekLabel
                stateDescription = time
            },
        )
        Text(
            text = time,
            color = Color.White,
            kind = CouiTextKind.GroupTitle,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
private fun ChannelInfoSection(
    info: ChannelInfoUi,
    timeshift: LiveTimeshiftUi,
    overlay: LiveOverlayUi,
) {
    if (info.name.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = info.num.toString(),
                kind = CouiTextKind.GroupTitle,
                color = CouiTheme.colorScheme.onAccent,
                modifier = Modifier.background(CouiTheme.colorScheme.accent, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = info.name,
                kind = CouiTextKind.TopBar,
                textAlign = TextAlign.Start,
                color = CouiTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(if (timeshift.isBackState) Res.string.live_replaying else Res.string.live_on_air),
                kind = CouiTextKind.GroupTitle,
                color = CouiTheme.colorScheme.accent,
            )
            if (info.sourceText.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = info.sourceText, kind = CouiTextKind.GroupTitle, color = CouiTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = info.currentEpgTime + "  " + info.currentEpgTitle,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = info.nextEpgTime + "  " + info.nextEpgTitle,
            kind = CouiTextKind.ItemSummary,
            color = CouiTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (overlay.showTimeOn || overlay.showNetSpeedOn) {
            Spacer(modifier = Modifier.height(2.dp))
            val parts = ArrayList<String>()
            if (overlay.showTimeOn && overlay.timeText.isNotEmpty()) parts.add(overlay.timeText)
            if (overlay.showNetSpeedOn && overlay.netSpeedText.isNotEmpty()) parts.add(overlay.netSpeedText)
            Text(
                text = parts.joinToString("  "),
                kind = CouiTextKind.GroupTitle,
                color = CouiTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ChannelListSection(
    channelList: LiveChannelListUi,
    onToggleGroup: (Int) -> Unit,
    onSelectChannel: (Int, Int) -> Unit,
    modifier: Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(channelList.scrollRequestId) {
        var target = -1
        for (i in channelList.rows.indices) {
            val row = channelList.rows[i]
            val channel = row.channel
            if (channel != null &&
                row.group?.groupIndex == channelList.playingGroupIndex &&
                channel.channelIndex == channelList.playingChannelIndex
            ) {
                target = i
                break
            }
        }
        if (target > 0) listState.animateScrollToItem(max(0, target - 2))
    }
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val rowKeys = remember(channelList.rows) { channelList.rows.uniqueLazyKeys { it.key } }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = navBarInset + 24.dp),
    ) {
        itemsIndexed(channelList.rows, key = { index, _ -> rowKeys.getOrElse(index) { "__idx_$index" } }) { _, row ->
            val channel = row.channel
            if (channel == null) {
                val group = row.group ?: return@itemsIndexed
                GroupHeaderRow(
                    group = group,
                    expanded = channelList.expandedGroups.contains(group.groupIndex),
                    locked = channelList.lockedGroups.contains(group.groupIndex),
                    onToggle = { onToggleGroup(group.groupIndex) },
                    modifier = Modifier.animateItem(),
                )
            } else {
                val group = row.group
                ChannelRow(
                    row = row,
                    selected = group != null &&
                        group.groupIndex == channelList.playingGroupIndex &&
                        channel.channelIndex == channelList.playingChannelIndex,
                    onSelect = { onSelectChannel(group?.groupIndex ?: 0, row.channelPos) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun GroupHeaderRow(
    group: LiveChannelGroup,
    expanded: Boolean,
    locked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier,
) {
    Item(
        modifier = modifier,
        onClick = onToggle,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (locked) {
                    Icon(
                        imageVector = CouiIcons.Filled.Lock,
                        contentDescription = stringResource(Res.string.live_need_password),
                        tint = CouiTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Icon(
                    imageVector = CouiIcons.Filled.Next,
                    contentDescription = null,
                    tint = CouiTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp).rotate(90f * selectionProgress(expanded)),
                )
            }
        },
    ) {
        Text(text = group.groupName.orEmpty(), kind = CouiTextKind.ItemTitle)
    }
}

@Composable
private fun ChannelRow(
    row: LiveListRow,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier,
) {
    val channel = row.channel ?: return
    val progress = selectionProgress(selected)
    val source = remember { MutableInteractionSource() }
    val colors = CouiTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth()
            .background(colors.card.copy(alpha = colors.card.alpha * progress))
            .couiButtonFeedback(interactionSource = source, list = true)
            .selectable(selected, source, indication = null, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 48.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = channel.channelNum.toString(),
            kind = CouiTextKind.GroupTitle,
            textAlign = TextAlign.Start,
            color = colors.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 36.dp).padding(end = 4.dp),
        )
        Text(
            text = channel.channelName.orEmpty(),
            kind = CouiTextKind.ItemTitle,
            color = lerp(colors.onSurface, colors.accent, progress),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EpgSheet(
    epg: LiveEpgUi,
    onDismiss: () -> Unit,
    onRowClicked: (Int) -> Boolean,
) {
    val channelNameStr = epg.channelName
    BottomSheet(
        visible = remember(epg.sheetVisible) { mutableStateOf(epg.sheetVisible) },
        onDismissRequest = onDismiss,
        showDragHandle = true,
        scrollableContent = false,
        sheetHeight = LocalConfiguration.current.screenHeightDp.coerceAtLeast(1).dp * SheetHeightFraction,
        titleContent = {
            Text(
                text = if (channelNameStr.isEmpty()) stringResource(Res.string.live_epg)
                    else stringResource(Res.string.live_epg_of, channelNameStr),
                kind = CouiTextKind.SheetTitle,
            )
        },
    ) {
        val epgList = epg.epgList
        if (epgList.isEmpty()) {
            Text(
                text = stringResource(Res.string.live_epg_empty),
                kind = CouiTextKind.ItemSummary,
                textAlign = TextAlign.Center,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            )
            return@BottomSheet
        }
        val canCatchup = epg.canCatchup
        val now = Date()
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            itemsIndexed(epgList) { index, item ->
                val isNow = item.startdateTime != null && item.enddateTime != null &&
                        !now.before(item.startdateTime) && !now.after(item.enddateTime)
                val clickable = item.startdateTime != null && !now.before(item.startdateTime) &&
                        (canCatchup || (item.enddateTime != null && !now.after(item.enddateTime)))
                val selected = index == epg.lookBackIndex
                val source = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .couiButtonFeedback(interactionSource = source, enabled = clickable, list = true)
                        .clickable(source, indication = null, enabled = clickable) {
                            if (onRowClicked(index)) onDismiss()
                        }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.start + "-" + item.end,
                        kind = CouiTextKind.ItemSummary,
                        color = CouiTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = item.title.orEmpty(),
                        kind = if (selected || isNow) CouiTextKind.ItemTitle else CouiTextKind.ItemSummary,
                        textAlign = TextAlign.Start,
                        color = when {
                            selected -> CouiTheme.colorScheme.accent
                            isNow -> CouiTheme.colorScheme.onSurface
                            clickable -> CouiTheme.colorScheme.onSurface
                            else -> CouiTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    when {
                        selected -> Text(
                            text = stringResource(Res.string.live_replaying),
                            kind = CouiTextKind.GroupTitle,
                            color = CouiTheme.colorScheme.accent,
                        )
                        isNow -> Text(
                            text = stringResource(Res.string.live_now_playing),
                            kind = CouiTextKind.GroupTitle,
                            color = CouiTheme.colorScheme.accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSheet(
    settings: LiveSettingsUi,
    onItemClick: (Int, Int) -> Unit,
    onItemLongClick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    BottomSheet(
        visible = remember(settings.sheetVisible) { mutableStateOf(settings.sheetVisible) },
        onDismissRequest = onDismiss,
        titleContent = { Text(text = stringResource(Res.string.live_settings), kind = CouiTextKind.SheetTitle) },
        showDragHandle = true,
        scrollableContent = false,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            settings.groups.forEach { group ->
                item(key = group.groupIndex) {
                    Group(
                        title = if (group.longPressDelete) {
                            stringResource(Res.string.live_group_long_press_delete, group.title)
                        } else {
                            group.title
                        },
                    ) {
                        group.items.forEachIndexed { index, item ->
                            if (index > 0) Divider()
                            val onClick = { onItemClick(group.groupIndex, item.itemIndex) }
                            if (group.switchRow) {
                                CouiSwitchRow(title = item.title, checked = item.checked, onCheckedChange = { onClick() })
                            } else {
                                val source = remember { MutableInteractionSource() }
                                val canRemove = group.groupIndex == LiveSettingsSnapshot.CONFIG_GROUP_INDEX && item.itemIndex > 0
                                Item(
                                    modifier = Modifier.couiButtonFeedback(interactionSource = source, list = true)
                                        .semantics { selected = item.selected }
                                        .combinedClickable(
                                            interactionSource = source,
                                            indication = null,
                                            role = Role.RadioButton,
                                            onClick = onClick,
                                            onLongClick = if (canRemove) {
                                                { onItemLongClick(item.itemIndex - 1) }
                                            } else null,
                                        ),
                                    trailing = { RadioButton(selected = item.selected) },
                                ) {
                                    Text(
                                        text = item.title,
                                        kind = CouiTextKind.ItemTitle,
                                        color = if (item.selected) CouiTheme.colorScheme.accent else CouiTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

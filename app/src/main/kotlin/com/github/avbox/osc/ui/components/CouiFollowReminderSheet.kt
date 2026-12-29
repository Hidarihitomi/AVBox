package com.github.avbox.osc.ui.components

import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.layout.Spacer
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.ui.DetailFollowState
import com.github.avbox.osc.ui.DetailSchedule
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.picker.WheelPicker
import com.itos.coui.picker.couiPickerSelectionLines
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.shape.CouiShape
import com.itos.coui.sheet.BottomSheet as CouiBottomSheet
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val Weekdays = (0..4).toSet()
private val Weekend = setOf(5, 6)
private val Daily = (0..6).toSet()
private enum class SchedulePanel { SingleDay, MultipleDays, Time }

@Composable
internal fun CouiFollowReminderSheet(
    state: DetailFollowState,
    info: VodInfo?,
    onChange: ((DetailSchedule) -> DetailSchedule) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    val visible = remember { mutableStateOf(state.open) }
    val enabled = state.open && !state.saving
    val ready = !state.loading && !state.loadFailed
    var panel by remember { mutableStateOf<SchedulePanel?>(null) }
    LaunchedEffect(state.open) {
        if (state.open) panel = null
        visible.value = state.open
    }
    val insets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    CouiBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        showDragHandle = true,
        draggable = !state.saving && (panel == null || panel == SchedulePanel.MultipleDays),
        dismissOnClickOutside = !state.saving,
        scrollableContent = false,
        titleContent = {
            val editing = remember(ready) { state.saved != null }
            CouiText(
                text = stringResource(when {
                    !ready -> Res.string.tab_following
                    editing -> Res.string.following_edit_schedule
                    else -> Res.string.following_add_schedule
                }),
                kind = CouiTextKind.SheetTitle,
            )
        },
    ) {
        val editing = remember(ready) { state.saved != null }
        val scroll = rememberScrollState()
        LaunchedEffect(scroll, panel, state.open) {
            if (!state.open || panel == null) return@LaunchedEffect
            // Wait for the picker height to settle instead of restarting a scroll on every frame.
            snapshotFlow { scroll.maxValue }.collectLatest { limit ->
                if (limit in 1 until Int.MAX_VALUE) {
                    delay(48)
                    if (!scroll.isScrollInProgress && scroll.value < limit) {
                        scroll.animateScrollTo(limit, tween(170))
                    }
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f, fill = false).fillMaxWidth()
                .couiVerticalScroll(scroll).windowInsetsPadding(insets)
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (ready) {
                FollowPreview(info, state.draft)
                FollowScheduleFields(
                    draft = state.draft,
                    enabled = enabled,
                    panel = panel,
                    onPanel = { panel = it },
                    onChange = onChange,
                )
            } else {
                CouiText(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    text = stringResource(if (state.loadFailed) Res.string.follow_load_failed else Res.string.following_schedule_loading),
                    kind = CouiTextKind.ItemSummary,
                    textAlign = TextAlign.Center,
                )
            }
        }
        AnimatedVisibility(visible = state.saveFailed) {
            CouiText(
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                text = stringResource(Res.string.following_schedule_save_failed),
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().windowInsetsPadding(insets)
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CouiCapsuleButton(
                modifier = Modifier.weight(1f),
                enabled = enabled,
                onClick = onDismiss,
            ) {
                CouiText(text = stringResource(Res.string.common_cancel), kind = CouiTextKind.Button)
            }
            CouiCapsuleButton(
                modifier = Modifier.weight(1.4f),
                enabled = enabled && (state.loadFailed || (ready && state.draft != state.saved)),
                style = CouiButtonStyle.Primary,
                onClick = if (state.loadFailed) onRetry else onSave,
            ) {
                val label = when {
                    state.loadFailed || state.saveFailed -> Res.string.common_retry
                    state.saving -> Res.string.follow_saving
                    editing -> Res.string.follow_save_changes
                    else -> Res.string.follow_add
                }
                CouiText(text = stringResource(label), kind = CouiTextKind.Button)
            }
        }
    }
}

@Composable
private fun FollowPreview(info: VodInfo?, draft: DetailSchedule) {
    val colors = CouiTheme.colorScheme
    val time = formatReminderTime(draft.hour, draft.minute)
    val summary = when (draft.days) {
        Daily -> stringResource(Res.string.following_daily_time, time)
        Weekdays -> stringResource(Res.string.follow_weekdays_time, time)
        Weekend -> stringResource(Res.string.follow_weekend_time, time)
        else -> {
            val labels = WeekdayRes.map { stringResource(it) }
            val days = joinedDaysText(labels, draft.days, stringResource(Res.string.follow_days_separator))
            stringResource(Res.string.follow_summary, days, time)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().background(colors.accent.copy(alpha = 0.08f), CouiShape(18.dp, 3f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VodPoster(
            name = info?.name,
            pic = info?.pic,
            sourceKey = info?.sourceKey,
            tmdbCacheOnly = true,
            modifier = Modifier.size(40.dp, 60.dp).clip(CouiShape(9.dp, 3f)),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            CouiText(
                text = info?.name?.trim()?.takeIf { it.isNotEmpty() } ?: stringResource(Res.string.common_unnamed),
                kind = CouiTextKind.ItemTitle,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            CouiText(text = summary, kind = CouiTextKind.ItemSummary, color = colors.accentOnSurface)
        }
    }
}

@Composable
private fun FollowScheduleFields(
    draft: DetailSchedule,
    enabled: Boolean,
    panel: SchedulePanel?,
    onPanel: (SchedulePanel?) -> Unit,
    onChange: ((DetailSchedule) -> DetailSchedule) -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val labels = WeekdayRes.map { stringResource(it) }
    // Keep both drafts local to this sheet until the user saves the active one.
    var singleDay by remember { mutableStateOf(draft.days.min()) }
    var multipleDays by remember { mutableStateOf(draft.days.takeIf { it.size > 1 }) }
    var multiMode by remember { mutableStateOf(draft.days.size > 1) }
    val dayText = when (draft.days) {
        Daily -> stringResource(Res.string.follow_every_day)
        Weekdays -> stringResource(Res.string.follow_weekdays)
        Weekend -> stringResource(Res.string.follow_weekend)
        else -> joinedDaysText(labels, draft.days, stringResource(Res.string.follow_days_separator))
    }
    val dayOpen = panel == SchedulePanel.SingleDay || panel == SchedulePanel.MultipleDays
    val dayTitle = stringResource(Res.string.follow_update_day)
    val timeTitle = stringResource(Res.string.follow_reminder_time)
    Column(Modifier.fillMaxWidth().clip(CouiShape(20.dp, 3f)).background(colors.card)) {
        ScheduleField(Res.drawable.ic_follow_update_week, dayTitle, dayText, dayOpen, enabled) {
            onPanel(when {
                dayOpen -> null
                multiMode -> SchedulePanel.MultipleDays
                else -> SchedulePanel.SingleDay
            })
        }
        Box(Modifier.padding(start = 48.dp, end = 16.dp).fillMaxWidth().height(0.5.dp).background(colors.outlineVariant))
        ScheduleField(
            Res.drawable.ic_follow_update_time, timeTitle, formatReminderTime(draft.hour, draft.minute),
            panel == SchedulePanel.Time, enabled,
        ) { onPanel(if (panel == SchedulePanel.Time) null else SchedulePanel.Time) }
        AnimatedVisibility(
            visible = dayOpen,
            enter = expandVertically(expandFrom = Alignment.Top, animationSpec = tween(210)) + fadeIn(tween(150)),
            exit = shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(170)) + fadeOut(tween(115)),
        ) {
            SegmentedControl(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                labels = listOf(stringResource(Res.string.follow_day_single), stringResource(Res.string.follow_day_multiple)),
                selectedIndex = if (multiMode) 1 else 0,
                enabled = enabled && dayOpen,
                commitOnRelease = true,
                onSelected = { index ->
                    if (index == 0 && multiMode) {
                        multipleDays = draft.days
                        multiMode = false
                        onChange { it.copy(days = setOf(singleDay)) }
                        onPanel(SchedulePanel.SingleDay)
                    } else if (index == 1 && !multiMode) {
                        singleDay = draft.days.min()
                        multiMode = true
                        multipleDays?.let { days -> onChange { it.copy(days = days) } }
                        onPanel(SchedulePanel.MultipleDays)
                    }
                },
            )
        }
        AnimatedContent(
            targetState = panel,
            contentAlignment = Alignment.TopCenter,
            transitionSpec = {
                (fadeIn(tween(140, delayMillis = 55)) togetherWith fadeOut(tween(100)))
                    .using(SizeTransform { _, _ -> tween(210) })
            },
            label = "followPicker",
        ) { shown ->
            // A wheel can still be settling while its exit animation is running.
            val interactive = enabled && shown == panel
            when (shown) {
                SchedulePanel.SingleDay -> ScheduleWheel(
                    label = dayTitle,
                    value = draft.days.min(),
                    range = labels.indices,
                    enabled = interactive,
                    format = { labels[it] },
                ) { day -> if (interactive) onChange { it.copy(days = setOf(day)) } }
                SchedulePanel.MultipleDays -> FollowMultipleDays(draft, labels, interactive, onChange)
                SchedulePanel.Time -> ScheduleTimePicker(draft, interactive, onChange)
                null -> Spacer(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ScheduleField(
    icon: DrawableResource,
    title: String,
    value: String,
    expanded: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val progress = selectionProgress(expanded)
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .couiButtonFeedback(interactionSource = interaction, enabled = enabled)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                if (enabled) {
                    if (expanded) collapse { onClick(); true } else expand { onClick(); true }
                }
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(22.dp), tint = colors.accentOnSurface)
        CouiText(text = title, kind = CouiTextKind.ItemTitle, color = colors.onSurface)
        CouiText(
            text = value,
            modifier = Modifier.weight(1f),
            kind = CouiTextKind.ItemValue,
            color = lerp(colors.onSurfaceVariant, colors.accentOnSurface, progress),
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = CouiIcons.Filled.Next,
            contentDescription = null,
            modifier = Modifier.size(18.dp).rotate(90f - 180f * progress),
            tint = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun ScheduleWheel(
    label: String,
    value: Int,
    range: IntRange,
    enabled: Boolean,
    format: (Int) -> String,
    onSelect: (Int) -> Unit,
) {
    WheelPicker(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(144.dp)
            .couiPickerSelectionLines(CouiTheme.colorScheme.outlineVariant),
        label = label,
        value = value,
        valueRange = range,
        enabled = enabled,
        onValueChange = onSelect,
        formatter = format,
        verticalFading = true,
        clockTypeface = false,
    )
}

@Composable
private fun ScheduleTimePicker(
    draft: DetailSchedule,
    enabled: Boolean,
    onChange: ((DetailSchedule) -> DetailSchedule) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(144.dp)
            .couiPickerSelectionLines(CouiTheme.colorScheme.outlineVariant),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WheelPicker(
            modifier = Modifier.weight(1f).height(144.dp),
            label = stringResource(Res.string.follow_hour),
            value = draft.hour,
            valueRange = 0..23,
            enabled = enabled,
            onValueChange = { hour -> if (enabled) onChange { it.copy(hour = hour) } },
            formatter = ::formatReminderPart,
            verticalFading = true,
            clockTypeface = true,
        )
        CouiText(text = ":", kind = CouiTextKind.SheetTitle, color = CouiTheme.colorScheme.onSurface)
        WheelPicker(
            modifier = Modifier.weight(1f).height(144.dp),
            label = stringResource(Res.string.follow_minute),
            value = draft.minute,
            valueRange = 0..59,
            enabled = enabled,
            onValueChange = { minute -> if (enabled) onChange { it.copy(minute = minute) } },
            formatter = ::formatReminderPart,
            verticalFading = true,
            clockTypeface = true,
        )
    }
}

@Composable
private fun FollowMultipleDays(
    draft: DetailSchedule,
    labels: List<String>,
    enabled: Boolean,
    onChange: ((DetailSchedule) -> DetailSchedule) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) {
        for (row in labels.indices.chunked(4)) {
            Row(Modifier.fillMaxWidth()) {
                for (day in row) {
                    val selected = day in draft.days
                    ScheduleChoice(
                        modifier = Modifier.weight(1f),
                        label = labels[day],
                        selected = selected,
                        enabled = enabled && (!selected || draft.days.size > 1),
                        role = Role.Checkbox,
                    ) {
                        onChange { it.copy(days = if (day in it.days) it.days - day else it.days + day) }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            val presets = listOf(
                Res.string.follow_every_day to Daily,
                Res.string.follow_weekdays to Weekdays,
                Res.string.follow_weekend to Weekend,
            )
            presets.forEach { (label, days) ->
                ScheduleChoice(
                    modifier = Modifier.weight(1f),
                    label = stringResource(label),
                    selected = draft.days == days,
                    enabled = enabled,
                    role = Role.Button,
                ) { onChange { it.copy(days = days) } }
            }
        }
    }
}

@Composable
private fun ScheduleChoice(
    modifier: Modifier,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    role: Role,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val colors = CouiTheme.colorScheme
    val preset = role == Role.Button
    val progress = selectionProgress(selected)
    val background = lerp(
        colors.onSurface.copy(alpha = 0.055f),
        if (preset) colors.accent.copy(alpha = 0.14f) else colors.accent,
        progress,
    )
    val foreground = lerp(
        if (preset) colors.onSurfaceVariant else colors.onSurface,
        if (preset) colors.accentOnSurface else colors.onAccent,
        progress,
    )
    val input = if (role == Role.Checkbox) {
        Modifier.toggleable(selected, interaction, indication = null, enabled = enabled, role = role) { onClick() }
    } else {
        Modifier.selectable(selected, interaction, indication = null, enabled = enabled, role = role, onClick = onClick)
    }
    Box(
        modifier = modifier.then(input).padding(horizontal = 2.dp, vertical = 3.dp)
            .defaultMinSize(minHeight = 42.dp)
            .clip(CircleShape).background(background)
            .couiButtonFeedback(interactionSource = interaction, enabled = enabled).padding(horizontal = 2.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = label,
            style = rememberCouiTextStyle(CouiTextKind.ItemValue).copy(
                color = foreground,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 14.sp),
        )
    }
}

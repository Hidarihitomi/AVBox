package com.github.avbox.osc.ui.page

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.ui.components.VodPoster
import com.github.avbox.osc.ui.components.WeekdayRes
import com.github.avbox.osc.ui.components.formatReminderTime
import com.github.avbox.osc.ui.components.joinedDaysText
import com.github.avbox.osc.util.EpisodeText
import com.github.avbox.osc.util.FollowDays
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.rememberCouiTextStyle
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CouiFollowCard(
    follow: FollowRowModel,
    history: VodInfo?,
    totalEpisodes: Int?,
    playedPercent: Int?,
    editMode: Boolean,
    selected: Boolean,
    selectedDay: Int?,
    today: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = CouiTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val progress = remember(history, totalEpisodes, playedPercent) {
        followPlayback(history, totalEpisodes, playedPercent)
    }
    val title = follow.name?.trim()?.takeIf { it.isNotEmpty() } ?: stringResource(Res.string.common_unnamed)
    Row(
        modifier = modifier.fillMaxWidth().clip(CouiShape(22.dp, 3f)).background(colors.card)
            .couiButtonFeedback(interactionSource = interaction, list = true)
            .semantics { if (editMode) this.selected = selected }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClickLabel = if (editMode) null else stringResource(Res.string.common_delete),
                onLongClick = onLongClick,
            )
            .padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(68.dp).aspectRatio(2f / 3f).clip(CouiShape(12.dp, 3f))) {
            VodPoster(
                name = follow.name,
                pic = follow.pic,
                sourceKey = follow.sourceKey,
                tmdbCacheOnly = true,
                modifier = Modifier.fillMaxSize(),
            )
            SelectCircle(selected, Modifier.align(Alignment.TopStart).padding(6.dp), visible = editMode)
        }
        Column(Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = rememberCouiTextStyle(CouiTextKind.ItemTitle).copy(
                    fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(if (progress == null) 8.dp else 5.dp))
            FollowSchedule(follow, selectedDay, today)
            if (progress != null) {
                Spacer(Modifier.height(12.dp))
                FollowProgress(progress)
            }
        }
    }
}

@Composable
private fun FollowSchedule(follow: FollowRowModel, selectedDay: Int?, today: Int) {
    val days = remember(follow.updateDays) { FollowDays.decode(follow.updateDays) }
    val day = selectedDay?.takeIf { it in days }
    val time = formatReminderTime(follow.updateHour, follow.updateMinute)
    val label = when {
        days.isEmpty() -> stringResource(Res.string.following_no_schedule)
        day == today -> stringResource(Res.string.following_update_today_time, time)
        day != null -> stringResource(Res.string.follow_summary, stringResource(WeekdayRes[day]), time)
        days.size == WeekdayRes.size -> stringResource(Res.string.following_daily_time, time)
        else -> {
            val weekdays = joinedDaysText(
                WeekdayRes.map { stringResource(it) }, days, stringResource(Res.string.follow_days_separator),
            )
            stringResource(Res.string.follow_summary, weekdays, time)
        }
    }
    val colors = CouiTheme.colorScheme
    val tint = if (day == today) colors.accentOnSurface else colors.onSurfaceVariant
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        CouiIcon(
            painter = painterResource(Res.drawable.ic_follow_update_time),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
        BasicText(
            text = label,
            style = rememberCouiTextStyle(CouiTextKind.ItemSummary).copy(color = tint, lineHeight = 18.sp),
        )
    }
}

private data class FollowPlayback(
    val episode: Int?,
    val total: Int?,
    val episodeName: String?,
    val percent: Int?,
) {
    val fraction = when {
        percent != null -> percent / 100f
        episode != null && total != null -> episode.toFloat() / total
        else -> null
    }
}

private fun followPlayback(history: VodInfo?, totalEpisodes: Int?, playedPercent: Int?): FollowPlayback? {
    val percent = playedPercent?.coerceIn(0, 100)
    val note = history?.playNote?.trim().orEmpty()
    val named = note.isNotEmpty() && !EpisodeText.isNumberedEpisode(note)
    val current = history?.playIndex?.takeIf { it in 0 until Int.MAX_VALUE && !named }?.plus(1)
    val total = if (history != null && current != null) {
        (totalEpisodes ?: parseEpisodeTotal(history.note) ?: parseEpisodeTotal(history.state))
            ?.takeIf { it > 1 && it >= current }
    } else null
    val episode = current?.takeIf { total != null || note.isNotEmpty() || it > 1 }
    val episodeName = note.takeIf { named && it != history?.name }
    if (episode == null && episodeName == null && percent == null) return null
    return FollowPlayback(episode, total, episodeName, percent)
}

@Composable
private fun FollowProgress(progress: FollowPlayback) {
    val colors = CouiTheme.colorScheme
    val label = when {
        progress.episode != null && progress.total != null ->
            stringResource(Res.string.history_episode_progress, progress.episode, progress.total)
        progress.episode != null -> stringResource(Res.string.history_episode_num, progress.episode)
        else -> progress.episodeName
    }
    val style = rememberCouiTextStyle(CouiTextKind.GroupTitle).copy(fontSize = 13.sp, lineHeight = 17.sp)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (label != null) {
            BasicText(
                text = label,
                style = style.copy(color = colors.onSurface),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (progress.percent != null) {
            if (label != null) Spacer(Modifier.width(8.dp))
            BasicText(text = "${progress.percent}%", style = style.copy(color = colors.onSurfaceVariant))
        }
    }
    val fraction = progress.fraction ?: return
    val fill = animateFloatAsState(fraction, label = "followProgress")
    Spacer(Modifier.height(6.dp))
    Box(
        Modifier.fillMaxWidth().height(4.dp).clip(CouiCapsuleShape).background(colors.outlineVariant)
            .progressSemantics(fraction),
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fill.value.coerceIn(0f, 1f)).background(colors.accent, CouiCapsuleShape))
    }
}

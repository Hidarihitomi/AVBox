package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.font.FontWeight
import com.github.avbox.osc.util.EpisodeMatcher
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import com.github.avbox.osc.ui.components.platformCombinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import com.github.avbox.osc.ui.theme.controlAccent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.bean.VodInfo
import com.github.avbox.osc.util.EpisodeText
import com.github.avbox.osc.ui.components.VodPoster
import com.github.avbox.osc.ui.theme.cardContainer
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.stringResource

const val PROGRESS_ENTER_DURATION_MS = 600

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryRow(
    item: VodInfo,
    totalEpisodes: Int?,
    playedPercent: Int?,
    timeText: String,
    editMode: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    var progressEntered by rememberSaveable { mutableStateOf(false) }
    val playAccent = controlAccent()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(HistoryCardCorner),
        color = MaterialTheme.colorScheme.cardContainer,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(HistoryCardCorner))
                .platformCombinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(HistoryPosterWidth)
                    .aspectRatio(2f / 3f),
            ) {
                VodPoster(
                    name = item.name,
                    pic = item.pic,
                    year = item.year,
                    sourceKey = item.sourceKey,
                    tmdbCacheOnly = true,
                    altName = item.en,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(HistoryPosterCorner)),
                )
                SelectCircle(selected, Modifier.align(Alignment.TopStart).padding(6.dp), visible = editMode)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f).heightIn(min = HistoryPosterWidth * 1.5f),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = item.name?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.common_unnamed),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val episode = historyEpisodeLabel(item, totalEpisodes)
                val percent = playedPercent?.coerceIn(0, 100)
                if (episode.isNotBlank() || percent != null) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = episode,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (percent != null) {
                                Text(
                                    text = stringResource(Res.string.history_watched_percent, percent),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = playAccent.color,
                                    modifier = Modifier.padding(start = 6.dp),
                                )
                            }
                        }
                        if (percent != null) {
                            val fraction = percent / 100f
                            val progress = remember { Animatable(if (progressEntered) fraction else 0f) }
                            LaunchedEffect(fraction) {
                                val spec = if (progressEntered) ProgressIndicatorDefaults.ProgressAnimationSpec
                                    else tween<Float>(PROGRESS_ENTER_DURATION_MS)
                                progressEntered = true
                                progress.animateTo(fraction, spec)
                            }
                            LinearProgressIndicator(
                                progress = { progress.value },
                                modifier = Modifier.padding(top = 6.dp).fillMaxWidth().height(4.dp),
                                color = playAccent.color,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f),
                                drawStopIndicator = {},
                            )
                        }
                    }
                }
                val meta = listOf(timeText, item.sourceName).filter { it.isNotBlank() }.joinToString(" · ")
                if (meta.isNotEmpty() || item.sourceUnavailable) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (item.sourceUnavailable) {
                            Text(
                                text = stringResource(Res.string.source_unavailable),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private val HistoryPosterWidth = 72.dp
private val HistoryCardCorner = 22.dp
private val HistoryPosterCorner = 14.dp

@Composable
private fun historyEpisodeLabel(item: VodInfo, totalEpisodes: Int?): String {
    val note = item.playNote.orEmpty().trim()
    if (note.isNotEmpty() && !EpisodeText.isNumberedEpisode(note)) return note
    val total = totalEpisodes?.takeIf { it > 1 } ?: parseEpisodeTotal(item.note) ?: parseEpisodeTotal(item.state)
    if (note.isEmpty() && total == null && item.playIndex == 0) return item.note.orEmpty()
    // A saved episode name survives source reordering. Only fall back to the list index when needed.
    val number = EpisodeMatcher.extractEpisodeNumber(note).takeIf { it > 0 }
        ?: if (item.reverseSort && total != null) (total - item.playIndex).coerceAtLeast(1) else item.playIndex + 1
    return if (total != null && number <= total) {
        stringResource(Res.string.history_episode_progress, number, total)
    } else {
        stringResource(Res.string.history_episode_num, number)
    }
}

// i18n: keep
private val EpisodeTotalRegex = Regex("(\\d+)\\s*[集期]")

fun parseEpisodeTotal(note: String?): Int? {
    val total = note?.let { EpisodeTotalRegex.find(it)?.groupValues?.get(1)?.toIntOrNull() } ?: return null
    return total.takeIf { it in 2..1000 }
}

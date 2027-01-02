package com.github.avbox.osc.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import com.github.avbox.osc.ui.components.platformButtonShape
import com.github.avbox.osc.ui.components.platformClickable
import com.github.avbox.osc.ui.components.ControlIcon
import com.github.avbox.osc.ui.components.controlPainter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.components.SettingsIconBadge
import com.github.avbox.osc.ui.components.clearFocusOnDrag
import com.github.avbox.osc.ui.page.ManageActionIcon
import com.github.avbox.osc.ui.theme.cardContainer
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.stringResource

private const val RecentHistoryLimit = 6

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun SearchIdleContent(
    history: List<String>,
    hotSearch: List<String>,
    suggest: List<String>,
    query: String,
    topPad: Dp,
    incognito: Boolean,
    onSearch: (String) -> Unit,
    onClearHistory: () -> Unit,
    onRemoveHistory: (String) -> Unit,
    showSectionIcons: Boolean = true,
    bottomPad: Dp = 0.dp,
) {
    val keyword = query.trim()
    val scroll = rememberScrollState()
    var expanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(keyword) { scroll.scrollTo(0) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scroll)
            .clearFocusOnDrag(LocalFocusManager.current)
            .padding(start = 12.dp, end = 12.dp, top = topPad + 10.dp, bottom = bottomPad + 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (keyword.isNotEmpty()) {
            SearchPanel {
                SearchSuggestion(keyword, direct = true, onSearch = onSearch)
                val words = suggest.map { it.trim() }.filter { it.isNotEmpty() && it != keyword }.distinct()
                if (words.isNotEmpty()) {
                    Text(
                        text = stringResource(Res.string.search_suggest),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 6.dp, top = 14.dp, bottom = 4.dp),
                    )
                    words.forEach { word -> SearchSuggestion(word, direct = false, onSearch = onSearch) }
                }
            }
            return@Column
        }
        SearchPanel {
            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                val title = stringResource(Res.string.search_history)
                if (showSectionIcons) {
                    SettingsIconBadge(Res.drawable.ic_search_history, title)
                    Spacer(Modifier.width(10.dp))
                }
                SearchHeading(title, Modifier.weight(1f))
                if (!incognito && history.isNotEmpty()) {
                    if (history.size > RecentHistoryLimit) {
                        Text(
                            text = stringResource(if (expanded) Res.string.detail_collapse else Res.string.detail_expand),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.clip(CircleShape).platformClickable { expanded = !expanded }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                        )
                    }
                    ManageActionIcon(
                        iconRes = Res.drawable.ic_delete,
                        contentDescription = stringResource(Res.string.search_history_clear),
                        onClick = onClearHistory,
                    )
                }
            }
            if (incognito || history.isEmpty()) {
                SearchHint(stringResource(if (incognito) Res.string.search_incognito else Res.string.search_history_empty))
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).animateContentSize(tween(210)),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val recent = if (expanded) history else history.take(RecentHistoryLimit)
                    recent.forEach { word ->
                        HistoryChip(word, onClick = { onSearch(word) }, onLongClick = { onRemoveHistory(word) })
                    }
                }
            }
        }
        SearchPanel {
            Row(Modifier.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                val title = stringResource(Res.string.search_hot_rank)
                if (showSectionIcons) {
                    SettingsIconBadge(Res.drawable.ic_hot_search, title)
                    Spacer(Modifier.width(10.dp))
                }
                SearchHeading(title)
            }
            if (hotSearch.isEmpty()) {
                SearchHint(stringResource(Res.string.search_hot_empty))
            } else {
                HotSearchRanking(hotSearch, onSearch)
            }
        }
    }
}

@Composable
private fun SearchPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.cardContainer, RoundedCornerShape(24.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        content = content,
    )
}

@Composable
private fun SearchHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(start = 4.dp),
    )
}

@Composable
private fun SearchHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
    )
}

@Composable
private fun SearchSuggestion(word: String, direct: Boolean, onSearch: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).clip(if (direct) platformButtonShape(16.dp) else RoundedCornerShape(16.dp))
            .then(if (direct) Modifier.background(colors.primary.copy(alpha = 0.09f)) else Modifier)
            .platformClickable { onSearch(word) }.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(controlPainter(ControlIcon.Search), null, Modifier.size(19.dp), if (direct) colors.primary else colors.onSurfaceVariant)
        Text(
            text = word,
            modifier = Modifier.weight(1f),
            color = colors.onSurface,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (direct) {
            Text(stringResource(Res.string.common_search), color = colors.primary, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun HotSearchRanking(words: List<String>, onSearch: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth < 300.dp * LocalDensity.current.fontScale) 1 else 2
        Column {
            words.take(10).chunked(columns).forEachIndexed { rowIndex, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEachIndexed { index, word ->
                        val rank = rowIndex * columns + index + 1
                        Row(
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                                .platformClickable { onSearch(word) }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = rank.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(28.dp),
                            )
                            Text(
                                text = word,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(start = 4.dp),
                            )
                        }
                    }
                    if (row.size < columns) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

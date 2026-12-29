package com.github.avbox.osc.ui.components

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import com.github.avbox.osc.ui.platform.screenHeightDp
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalDensity
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.github.avbox.osc.bean.SourceBean
import androidx.compose.foundation.background
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.util.HomeLayout
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
actual fun SearchPosterLayout(
    homeLayout: HomeLayout,
    onHomeLayoutChange: (HomeLayout) -> Unit,
) {
    Text(
        text = stringResource(Res.string.search_home_poster),
        kind = CouiTextKind.ItemTitle,
        color = CouiTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
    )
    SegmentedControl(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        labels = listOf(stringResource(Res.string.search_layout_horizontal), stringResource(Res.string.search_layout_vertical)),
        selectedIndex = if (homeLayout == HomeLayout.Horizontal) 0 else 1,
        onSelected = { onHomeLayoutChange(if (it == 0) HomeLayout.Horizontal else HomeLayout.Vertical) },
    )
}

@Composable
actual fun SearchSiteSelection(
    sources: List<SourceBean>,
    selected: Set<String>,
    onApplySelection: (Set<String>) -> Unit,
    ruleContent: @Composable () -> Unit,
    headerContent: @Composable () -> Unit,
) {
    val allKeys = remember(sources) { sources.map { it.key.orEmpty() }.toSet() }
    val ordered = remember(sources, selected) {
        val (enabled, disabled) = sources.partition { it.key in selected }
        enabled + disabled
    }
    val colors = CouiPageDefaults.themeColors()
    val accent = CouiTheme.colorScheme.accent
    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(max = (screenHeightDp() * 0.7f).dp)) {
        val compact = maxWidth < 304.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val columns = if (compact) 1 else 2
        val rowCount = (sources.size + columns - 1) / columns
        LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = 20.dp)) {
            item { headerContent() }
            item {
                Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(Res.string.search_sites),
                            kind = CouiTextKind.ItemTitle,
                            color = colors.title,
                            modifier = Modifier.weight(1f),
                        )
                        if (sources.isNotEmpty()) {
                            PlatformTextButton(onClick = { onApplySelection(allKeys) }) {
                                Text(text = stringResource(Res.string.common_select_all), kind = CouiTextKind.Button, color = accent)
                            }
                            PlatformTextButton(onClick = { onApplySelection(allKeys - selected) }) {
                                Text(text = stringResource(Res.string.common_invert_selection), kind = CouiTextKind.Button, color = accent)
                            }
                        }
                    }
                    Text(
                        text = when {
                            sources.isEmpty() -> stringResource(Res.string.search_sites_empty)
                            selected.isEmpty() -> stringResource(Res.string.search_sites_none_hint)
                            else -> stringResource(Res.string.search_sites_selected_hint, selected.size, allKeys.size)
                        },
                        kind = CouiTextKind.ItemSummary,
                        color = colors.summary,
                    )
                }
            }
            item { ruleContent() }
            items(count = rowCount, contentType = { "source" }) { row ->
                val top = if (row == 0) 24.dp else 0.dp
                val bottom = if (row == rowCount - 1) 24.dp else 0.dp
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(top, top, bottom, bottom)).background(colors.card)) {
                    if (row > 0) Divider()
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        repeat(columns) { column ->
                            val source = ordered.getOrNull(row * columns + column)
                            if (source == null) {
                                Spacer(Modifier.weight(1f))
                            } else {
                                val siteKey = source.key.orEmpty()
                                val checked = siteKey in selected
                                key(siteKey) {
                                    CouiChoiceRow(
                                        label = source.name?.takeIf { it.isNotBlank() } ?: siteKey,
                                        selected = checked,
                                        divider = false,
                                        multiSelect = true,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    ) {
                                        onApplySelection(if (checked) selected - siteKey else selected + siteKey)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

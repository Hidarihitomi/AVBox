package com.github.avbox.osc.ui.components

import com.github.avbox.osc.ui.theme.cardContainer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.bean.SourceBean
import com.github.avbox.osc.ui.platform.screenHeightDp
import com.github.avbox.osc.util.HomeLayout
import com.github.avbox.shared.ui.resources.*
import org.jetbrains.compose.resources.stringResource

private val ExactCardShape = RoundedCornerShape(28.dp)

@Composable
fun SearchSettingsSheet(
    sources: List<SourceBean>,
    selected: Set<String>,
    onApplySelection: (Set<String>) -> Unit,
    exactMatch: Boolean,
    onExactMatchChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    showPosterStyle: Boolean = true,
    homeLayout: HomeLayout = HomeLayout.Horizontal,
    onHomeLayoutChange: (HomeLayout) -> Unit = {},
) {
    val maxSheetHeight = (screenHeightDp() * 0.7f).dp

    AVBoxBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.search_settings),
        containerColor = MaterialTheme.colorScheme.cardContainer.copy(alpha = 0.92f),
        modifier = modifier.heightIn(max = maxSheetHeight),
        headerContent = if (showPosterStyle) {
            {
                SearchPosterLayout(homeLayout, onHomeLayoutChange)
            }
        } else {
            null
        },
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            SettingsGroup(title = null) {
                SettingsCard(
                    position = SettingsCardPosition.SINGLE,
                    color = MaterialTheme.colorScheme.cardContainer.copy(alpha = 0.92f),
                    shape = ExactCardShape,
                ) {
                    SettingsSwitchRow(
                        title = stringResource(Res.string.search_exact),
                        checked = exactMatch,
                        onCheckedChange = onExactMatchChange,
                    )
                }
            }
            SearchSiteSelection(sources, selected, onApplySelection)
        }
    }
}

@Composable
expect fun SearchPosterLayout(
    homeLayout: HomeLayout,
    onHomeLayoutChange: (HomeLayout) -> Unit,
)

@Composable
expect fun SearchSiteSelection(
    sources: List<SourceBean>,
    selected: Set<String>,
    onApplySelection: (Set<String>) -> Unit,
    ruleContent: @Composable () -> Unit = {},
    headerContent: @Composable () -> Unit = {},
)

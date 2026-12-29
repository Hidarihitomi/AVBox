package com.github.avbox.osc.ui.page

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.components.SettingsCard
import com.github.avbox.osc.ui.components.SettingsCardPosition
import com.github.avbox.osc.ui.components.SettingsGroup
import com.github.avbox.osc.ui.components.SettingsOptionRow
import com.github.avbox.osc.ui.theme.cardContainer
import org.jetbrains.compose.resources.stringResource
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.config_source_disabled_tag
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal actual fun SourceCheckbox(checked: Boolean, onClick: () -> Unit) {
    Checkbox(checked = checked, onCheckedChange = { onClick() })
}

@Composable
internal actual fun SourceTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    label: String,
    supportingText: (@Composable () -> Unit)?,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        singleLine = true,
        label = { Text(label) },
        supportingText = supportingText,
    )
}

@Composable
internal actual fun RepoSwitchOptions(
    entries: List<SubscribeSource>,
    activeUrl: String,
    disabledUrls: Set<String>,
    onSelect: (SubscribeSource) -> Unit,
) {
    SettingsGroup(
        title = null,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
    ) {
        entries.forEachIndexed { index, entry ->
            val url = entry.url
            SettingsCard(
                position = when {
                    entries.size <= 1 -> SettingsCardPosition.SINGLE
                    index == 0 -> SettingsCardPosition.FIRST
                    index == entries.size - 1 -> SettingsCardPosition.LAST
                    else -> SettingsCardPosition.MIDDLE
                },
                color = MaterialTheme.colorScheme.cardContainer,
            ) {
                SettingsOptionRow(
                    title = entry.name,
                    selected = url == activeUrl,
                    onClick = { onSelect(entry) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (url in disabledUrls) {
                                DisabledSourceTag()
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = url,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 180.dp),
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
internal actual fun DisabledSourceTag() {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Text(
            text = stringResource(Res.string.config_source_disabled_tag),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

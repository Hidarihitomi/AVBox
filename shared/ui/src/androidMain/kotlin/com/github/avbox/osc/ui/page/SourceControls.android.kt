package com.github.avbox.osc.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextOverflow
import com.github.avbox.osc.ui.components.CouiChoiceRow
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.config_source_disabled_tag
import com.itos.coui.layout.Group
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itos.coui.checkbox.Checkbox
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.textfield.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal actual fun SourceCheckbox(checked: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier.size(48.dp)
            .couiButtonFeedback(interactionSource = interaction)
            .toggleable(checked, interaction, indication = null, role = Role.Checkbox) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Checkbox(checked = checked)
    }
}

@Composable
internal actual fun SourceTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    label: String,
    supportingText: (@Composable () -> Unit)?,
) {
    Column(modifier) {
        TextField(value = value, onValueChange = onValueChange, title = label)
        if (supportingText != null) {
            Box(Modifier.padding(start = 12.dp, top = 4.dp, end = 12.dp)) { supportingText() }
        }
    }
}

@Composable
internal actual fun RepoSwitchOptions(
    entries: List<SubscribeSource>,
    activeUrl: String,
    disabledUrls: Set<String>,
    onSelect: (SubscribeSource) -> Unit,
) {
    Group(modifier = Modifier.padding(bottom = 16.dp)) {
        entries.forEachIndexed { index, entry ->
            val disabled = entry.url in disabledUrls
            val showUrl = entry.name.isNotBlank() && entry.name != entry.url && entry.url.isNotBlank()
            val details: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (disabled) DisabledSourceTag()
                    if (showUrl) {
                        Text(
                            text = entry.url,
                            kind = CouiTextKind.ItemSummary,
                            color = CouiTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 8.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            CouiChoiceRow(
                label = entry.name.ifBlank { entry.url },
                selected = entry.url == activeUrl,
                divider = index > 0,
                first = index == 0,
                last = index == entries.lastIndex,
                summary = if (disabled || showUrl) details else null,
                onClick = { onSelect(entry) },
            )
        }
    }
}

@Composable
internal actual fun DisabledSourceTag() {
    val color = if (CouiTheme.isDark) CouiColor.Night.RED else CouiColor.Day.RED
    Text(
        text = stringResource(Res.string.config_source_disabled_tag),
        color = color,
        kind = CouiTextKind.ItemSummary,
        maxLines = 1,
        modifier = Modifier.padding(end = 6.dp).background(color.copy(alpha = 0.12f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

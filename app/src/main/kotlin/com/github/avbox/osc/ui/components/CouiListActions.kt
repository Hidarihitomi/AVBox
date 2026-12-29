package com.github.avbox.osc.ui.components

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CouiListActions(
    visible: Boolean,
    editing: Boolean,
    hasSelection: Boolean,
    clearLabel: String,
    onEdit: () -> Unit,
    onDone: () -> Unit,
    onDelete: () -> Unit,
) {
    ControlVisibility(visible) {
        Row(Modifier.couiNavBarCapsule()) {
            ListAction(
                icon = if (editing) Res.drawable.ic_check else Res.drawable.ic_edit,
                label = stringResource(if (editing) Res.string.common_done else Res.string.common_edit),
                enabled = visible,
                onClick = if (editing) onDone else onEdit,
            )
            ListAction(
                icon = Res.drawable.ic_delete,
                label = if (editing) stringResource(Res.string.common_delete_selected) else clearLabel,
                enabled = visible && (!editing || hasSelection),
                onClick = onDelete,
            )
        }
    }
}

@Composable
private fun ListAction(icon: DrawableResource, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val colors = CouiTheme.colorScheme
    Box(
        modifier = Modifier.size(48.dp, 42.dp)
            .semantics { contentDescription = label }
            .couiCapsulePress(enabled)
            .couiButtonFeedback(interactionSource = interaction, enabled = enabled)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val tint = colors.onSurface.copy(alpha = 0.3f + 0.7f * selectionProgress(enabled))
        ControlIconTransition(icon, Modifier.size(21.dp)) { current ->
            CouiIcon(
                modifier = Modifier.size(21.dp),
                painter = painterResource(current),
                contentDescription = null,
                tint = tint,
            )
        }
    }
}

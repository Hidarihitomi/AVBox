package com.github.avbox.osc.ui

import com.github.avbox.osc.ui.components.couiCapsulePress
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.github.avbox.osc.ui.components.selectionProgress
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_unnamed
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.icon.Icon
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal actual fun SearchSourceOption(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    rail: Boolean,
    iconRes: DrawableResource?,
) {
    CouiChoiceChip(name, selected, onClick, modifier, rail, iconRes)
}

@Composable
internal fun CouiChoiceChip(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rail: Boolean = false,
    iconRes: DrawableResource? = null,
    unselectedContentColor: Color = CouiTheme.colorScheme.onSurface,
) {
    val colors = CouiTheme.colorScheme
    val progress = selectionProgress(selected)
    val foreground = lerp(unselectedContentColor, colors.onAccent, progress)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .then(if (rail) Modifier.fillMaxWidth() else Modifier.widthIn(max = 200.dp))
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .couiCapsulePress()
            .selectable(selected, interaction, indication = null, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .then(if (rail) Modifier.fillMaxWidth() else Modifier)
                .defaultMinSize(minWidth = 48.dp, minHeight = if (rail) 44.dp else 36.dp)
                .clip(CircleShape)
                .background(lerp(colors.card, colors.accent, progress))
                .couiButtonFeedback(interactionSource = interaction)
                .padding(horizontal = if (rail) 10.dp else 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconRes != null) {
                Icon(
                    modifier = Modifier.size(16.dp),
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = foreground,
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = if (name.isBlank()) stringResource(Res.string.common_unnamed) else name,
                kind = if (rail) CouiTextKind.ItemTitle else CouiTextKind.Search,
                color = foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

package com.github.avbox.osc.ui.player

import com.github.avbox.osc.ui.components.platformClickable

import com.github.avbox.osc.ui.platform.PlatformBackHandler
import com.github.avbox.osc.ui.components.AVBoxBottomSheet
import com.github.avbox.osc.ui.components.LocalSheetDismiss
import com.github.avbox.osc.ui.components.LocalSheetDismissThen
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_cancel
import org.jetbrains.compose.resources.stringResource
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clip
import androidx.compose.material3.BottomSheetDefaults
import com.github.avbox.osc.ui.platform.PlatformLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource

private const val PANEL_ENTER_DURATION_MS = 220
private const val PANEL_ENTER_SCALE = 0.90f
private const val PANEL_SCRIM_ALPHA = 0.6f

val LocalPlayerSheetDismiss = staticCompositionLocalOf<() -> Unit> { {} }

val LocalPlayerSheetDismissThen = staticCompositionLocalOf<(action: () -> Unit) -> Unit> { { it() } }

internal val LocalPlayerDialogSlideFromEnd = staticCompositionLocalOf { false }

val LocalPlayerSidePanel = staticCompositionLocalOf { false }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerDialog(
    onDismiss: () -> Unit,
    slideFromEnd: Boolean = LocalPlayerDialogSlideFromEnd.current,
    scrollSideContent: Boolean = false,
    sideHeader: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (slideFromEnd) {
        AVBoxBottomSheet(
            onDismissRequest = onDismiss,
            modifier = Modifier.imePadding(),
            slideFromEnd = true,
            isScrollable = scrollSideContent,
            headerContent = sideHeader,
        ) {
            val dismissThen = LocalSheetDismissThen.current
            CompositionLocalProvider(
                LocalPlayerSidePanel provides true,
                LocalPlayerSheetDismiss provides LocalSheetDismiss.current,
                LocalPlayerSheetDismissThen provides { action ->
                    dismissThen {
                        onDismiss()
                        action()
                    }
                },
                content = content,
            )
        }
        return
    }
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(PANEL_ENTER_DURATION_MS))
    }

    DisposableEffect(Unit) {
        onDispose { if (closing && !dismissed) onDismiss() }
    }

    val dismissAnimated: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch {
                progress.animateTo(0f, tween(PANEL_ENTER_DURATION_MS))
                dismissed = true
                onDismiss()
            }
        }
    }
    val dismissThen: (() -> Unit) -> Unit = { action ->
        if (!closing) {
            closing = true
            scope.launch {
                progress.animateTo(0f, tween(PANEL_ENTER_DURATION_MS))
                action()
                dismissed = true
                onDismiss()
            }
        }
    }

    PlatformBackHandler { if (!closing) dismissAnimated() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value }
                .background(BottomSheetDefaults.ScrimColor.copy(alpha = PANEL_SCRIM_ALPHA))
                .clickable(
                    enabled = !closing,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { dismissAnimated() },
                ),
        )
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val p = progress.value
                    val scale = PANEL_ENTER_SCALE + (1f - PANEL_ENTER_SCALE) * p
                    scaleX = scale
                    scaleY = scale
                    alpha = p
                }
                .pointerInput(Unit) { detectTapGestures { } },
        ) {
            CompositionLocalProvider(
                LocalPlayerSheetDismiss provides dismissAnimated,
                LocalPlayerSheetDismissThen provides dismissThen,
                content = content,
            )
        }
        if (closing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            )
        }
    }
}

@Composable
fun SheetPanel(
    width: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalPlayerSidePanel.current) {
        Column(modifier = modifier.fillMaxWidth(), content = content)
        return
    }
    PlatformSheetPanel(modifier.width(width), content)
}

@Composable
internal expect fun PlatformSheetPanel(modifier: Modifier, content: @Composable ColumnScope.() -> Unit)

@Composable
expect fun SheetTitle(text: String)

@Composable
expect fun SheetButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    contentPadding: Dp = 0.dp,
    iconRes: DrawableResource? = null,
    onPressChange: ((Boolean) -> Unit)? = null,
)

private const val ACTION_FLASH_MS = 100L

@Composable
fun SheetTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    padding: Dp? = null,
    fontSizeMm: Float = PlayerDims.TS_20,
) {
    Box(
        modifier = modifier.clip(CircleShape).platformClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.primary,
            fontSize = playerTextSize(fontSizeMm),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = padding ?: playerDim(PlayerDims.VS_10),
                vertical = playerDim(PlayerDims.VS_10),
            ),
        )
    }
}

@Composable
fun SheetHeaderRow(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Box(
        modifier = modifier.fillMaxWidth().padding(horizontal = playerDim(PlayerDims.VS_30)),
        contentAlignment = Alignment.Center,
    ) {
        SheetTitle(title)
        if (action != null) Box(Modifier.align(Alignment.CenterEnd)) { action() }
    }
}

@Composable
fun PlayerSideHeader(title: String, action: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PanelAction(stringResource(Res.string.common_cancel), LocalSheetDismiss.current, Modifier.weight(1f))
        Text(
            text = title,
            modifier = Modifier.weight(2f),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        PanelAction(action, onAction, Modifier.weight(1f))
    }
}

@Composable
private fun PanelAction(text: String, onClick: () -> Unit, modifier: Modifier) {
    val foreground = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 5.dp)
            .clip(CircleShape)
            .background(foreground.copy(alpha = 0.09f))
            .platformClickable(onClick = onClick)
            .heightIn(min = 38.dp).padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = foreground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SheetActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRes: DrawableResource? = null,
) {
    var flashing by remember { mutableStateOf(false) }
    LaunchedEffect(flashing) {
        if (flashing) {
            delay(ACTION_FLASH_MS)
            flashing = false
        }
    }
    SheetButton(
        text = text,
        iconRes = iconRes,
        selected = flashing,
        onClick = {
            flashing = true
            onClick()
        },
        modifier = modifier,
    )
}

@Composable
fun SheetLabelRow(label: String, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = playerDim(PlayerDims.VS_5), horizontal = playerDim(PlayerDims.VS_30)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = playerTextSize(PlayerDims.TS_20),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.width(playerDim(PlayerDims.VS_120)),
        )
        Row(
            Modifier
                .weight(1f)
                .padding(start = playerDim(PlayerDims.VS_20))
                .height(playerDim(PlayerDims.VS_50)),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    }
}

@Composable
fun SheetChipRow(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(playerDim(PlayerDims.VS_10))) {
        options.forEachIndexed { idx, label ->
            SheetButton(
                text = label,
                selected = idx == selected,
                onClick = { onSelect(idx) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun SheetStepper(
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SheetButton("-", onClick = onMinus, modifier = Modifier.size(playerDim(PlayerDims.VS_50)))
        Text(
            text = valueText,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = playerTextSize(PlayerDims.TS_20),
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        SheetButton("+", onClick = onPlus, modifier = Modifier.size(playerDim(PlayerDims.VS_50)))
    }
}

@Composable
expect fun SheetInput(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null,
)

@Composable
fun SheetLoading(size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        PlatformLoadingIndicator(
            modifier = Modifier.size(size),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = playerDim(PlayerDims.VS_2),
        )
    }
}

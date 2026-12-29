package com.github.avbox.osc.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.remember
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import org.jetbrains.compose.resources.painterResource
import com.github.avbox.shared.ui.resources.player_ic_params_playback
import com.github.avbox.shared.ui.resources.player_ic_params_picture
import com.github.avbox.osc.ui.components.CapsuleSegmentedButton
import com.github.avbox.osc.ui.components.SegmentOption
import com.github.avbox.osc.ui.components.SegmentStyle
import com.github.avbox.osc.player.state.ParamsTab
import androidx.compose.foundation.layout.fillMaxWidth
import org.jetbrains.compose.resources.stringResource
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.player_menu_params
import com.github.avbox.shared.ui.resources.player_menu_picture
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.theme.ContinuousPlayerPanel
import com.github.avbox.osc.ui.theme.cardContainer
import org.jetbrains.compose.resources.DrawableResource

@Composable
internal actual fun PlatformSheetPanel(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier,
        shape = ContinuousPlayerPanel,
        color = MaterialTheme.colorScheme.cardContainer.copy(alpha = 0.92f),
        shadowElevation = 6.dp,
    ) {
        Column(content = content)
    }
}

@Composable
actual fun SheetTitle(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = playerTextSize(PlayerDims.TS_26),
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = playerDim(PlayerDims.VS_30)),
    )
}

@Composable
actual fun SheetButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    selected: Boolean,
    contentPadding: Dp,
    iconRes: DrawableResource?,
    onPressChange: ((Boolean) -> Unit)?,
) {
    val container = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.cardContainer.copy(alpha = 0.92f)
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val rowModifier = modifier
        .background(container, RoundedCornerShape(12.dp))
        .pointerInput(onClick, onPressChange) {
            detectTapGestures(
                onTap = { onClick() },
                onPress = press@{
                    val change = onPressChange ?: return@press
                    change(true)
                    tryAwaitRelease()
                    change(false)
                },
            )
        }
        .padding(horizontal = contentPadding)
        .height(playerDim(PlayerDims.VS_40))
    Box(modifier = rowModifier, contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(playerDim(PlayerDims.VS_24)),
                )
                Spacer(Modifier.width(playerDim(PlayerDims.VS_8)))
            }
            Text(
                text = text,
                color = contentColor,
                fontSize = playerTextSize(PlayerDims.TS_20),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal actual fun PlayerParamsTabs(tab: ParamsTab, onTabSelected: (ParamsTab) -> Unit) {
    CapsuleSegmentedButton(
        options = listOf(
            SegmentOption(
                label = stringResource(Res.string.player_menu_params),
                value = ParamsTab.Playback,
                iconPainter = painterResource(Res.drawable.player_ic_params_playback),
            ),
            SegmentOption(
                label = stringResource(Res.string.player_menu_picture),
                value = ParamsTab.Picture,
                iconPainter = painterResource(Res.drawable.player_ic_params_picture),
            ),
        ),
        selectedValue = tab,
        onOptionSelected = onTabSelected,
        modifier = Modifier.fillMaxWidth(),
        style = SegmentStyle.Separated,
        containerColor = MaterialTheme.colorScheme.cardContainer.copy(alpha = 0.92f),
        pressMorph = true,
    )
}

@Composable
internal actual fun PlayerParamsSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier,
    steps: Int,
    onValueChangeFinished: () -> Unit,
) {
    val slider = remember(steps, valueRange) { SliderState(value, steps, valueRange) }
    slider.value = value
    Slider(
        state = slider,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        modifier = modifier,
    )
}

package com.github.avbox.osc.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.sheet.BottomSheet
import com.itos.coui.slider.Slider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CouiThemeColorPickerSheet(
    show: MutableState<Boolean>,
    initialColor: Int,
    onDismissRequest: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    BottomSheet(
        visible = show,
        onDismissRequest = onDismissRequest,
        showDragHandle = true,
        scrollableContent = false,
        titleContent = {
            Text(text = stringResource(Res.string.theme_custom_color), kind = CouiTextKind.SheetTitle)
        },
    ) {
        var hsv by rememberSaveable(show.value, initialColor) { mutableStateOf(argbToHsv(initialColor)) }
        Column(
            modifier = Modifier.weight(1f, fill = false).fillMaxWidth()
                .couiVerticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ColorPreview(Modifier.weight(1f), stringResource(Res.string.theme_initial_color), initialColor)
                ColorPreview(Modifier.weight(1f), stringResource(Res.string.theme_current_color), hsvToArgb(hsv))
            }
            ColorChannelSlider(
                label = stringResource(Res.string.player_picture_hue),
                value = hsv[0],
                valueText = "${hsv[0].roundToInt()}°",
                range = 0f..360f,
            ) { hsv = floatArrayOf(it, hsv[1], hsv[2]) }
            ColorChannelSlider(
                label = stringResource(Res.string.player_picture_saturation),
                value = hsv[1],
                valueText = "${(hsv[1] * 100f).roundToInt()}%",
            ) { hsv = floatArrayOf(hsv[0], it, hsv[2]) }
            ColorChannelSlider(
                label = stringResource(Res.string.live_brightness),
                value = hsv[2],
                valueText = "${(hsv[2] * 100f).roundToInt()}%",
            ) { hsv = floatArrayOf(hsv[0], hsv[1], it) }
        }
        Row(
            modifier = Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CouiCapsuleButton(modifier = Modifier.weight(1f), onClick = onDismissRequest) {
                Text(text = stringResource(Res.string.common_cancel), kind = CouiTextKind.Button)
            }
            CouiCapsuleButton(
                modifier = Modifier.weight(1f),
                style = CouiButtonStyle.Primary,
                onClick = { if (show.value) onConfirm(hsvToArgb(hsv)) },
            ) {
                Text(text = stringResource(Res.string.common_confirm), kind = CouiTextKind.Button)
            }
        }
    }
}

@Composable
private fun ColorPreview(modifier: Modifier, label: String, argb: Int) {
    val color = Color(argb)
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            modifier = Modifier.fillMaxWidth(),
            text = label,
            kind = CouiTextKind.ItemSummary,
            textAlign = TextAlign.Center,
        )
        Text(
            modifier = Modifier.fillMaxWidth()
                .background(color, CircleShape)
                .border(1.dp, CouiTheme.colorScheme.outlineVariant, CircleShape)
                .padding(vertical = 10.dp),
            text = "#" + (argb and 0xFFFFFF).toString(16).padStart(6, '0').uppercase(),
            kind = CouiTextKind.ItemValue,
            color = if (color.luminance() > 0.179f) Color.Black else Color.White,
        )
    }
}

@Composable
private fun ColorChannelSlider(
    label: String,
    value: Float,
    valueText: String,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(modifier = Modifier.weight(1f), text = label, kind = CouiTextKind.ItemTitle)
            Text(text = valueText, kind = CouiTextKind.ItemValue, color = CouiTheme.colorScheme.onSurfaceVariant)
        }
        Slider(
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                stateDescription = valueText
            },
            value = value,
            valueRange = range,
            onValueChange = onValueChange,
        )
    }
}

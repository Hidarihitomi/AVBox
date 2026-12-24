package com.github.avbox.osc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.drawCouiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import androidx.compose.ui.unit.dp
import com.itos.coui.button.Button as CouiButton
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.icon.Icon as CouiIcon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageColors
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.slider.Slider
import com.itos.coui.switch.CouiSwitchDefaults
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import com.github.avbox.osc.ui.theme.LocalThemeAccent
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource



@Composable
fun couiSettingsColors(): CouiPageColors {
    val base = CouiPageDefaults.themeColors()
    val dark = CouiTheme.isDark
    return base.copy(
        background = if (dark) Color.Black else Color(0xFFF0F1F2),
        card = if (dark) Color(0xFF1F1F1F) else Color.White,
    )
}

@Composable
fun CouiThemeSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val accent = LocalThemeAccent.current?.color
    if (accent == null) {
        Switch(modifier = modifier, checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
        return
    }
    val dark = CouiTheme.isDark
    Switch(
        modifier = modifier,
        checked = checked,
        onCheckedChange = onCheckedChange,
        dark = dark,
        colors = CouiSwitchDefaults.colors(accent, dark),
        enabled = enabled,
    )
}

val LocalCouiSheetBackdrop = staticCompositionLocalOf<CouiBackdrop?> { null }

@Composable
fun CouiSettingsPageBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val backdrop = rememberCouiBackdrop()
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxSize().couiBackdrop(backdrop)
                .background(couiSettingsColors().background)
        )
        CompositionLocalProvider(LocalCouiSheetBackdrop provides backdrop) {
            Box(modifier = Modifier.fillMaxSize()) { content() }
        }
    }
}

 
@Composable
fun CouiSettingsGroup(
    title: String? = null,
    colors: CouiPageColors = couiSettingsColors(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Group(title = title, colors = colors) { content() }
}

 
@Composable
fun CouiRowDivider(colors: CouiPageColors = couiSettingsColors()) {
    Divider(
        startIndent = CouiPageDefaults.rowPadding + CouiPageDefaults.iconSize + CouiPageDefaults.iconSpacing,
        endIndent = CouiPageDefaults.rowPadding,
        color = colors.divider,
    )
}

@Composable
private fun RowIcon(iconRes: DrawableResource?, tint: Color) {
    if (iconRes != null) {
        CouiIcon(
            modifier = Modifier.size(CouiPageDefaults.iconSize),
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
        )
    }
}

 
@Composable
fun CouiSwitchRow(
    title: String,
    iconRes: DrawableResource? = null,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = couiSettingsColors()
    Item(
        icon = iconRes?.let {
            {
                RowIcon(it, if (enabled) CouiTheme.colorScheme.accent else colors.disabled)
            }
        },
        enabled = enabled,
        onClick = if (enabled) {
            { onCheckedChange(!checked) }
        } else null,
        title = { CouiText(text = title, kind = CouiTextKind.ItemTitle, color = colors.title) },
        summary = subtitle?.let {
            {
                CouiText(text = it, kind = CouiTextKind.ItemSummary, color = colors.summary)
            }
        },
        trailing = {
            CouiThemeSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
        },
    )
}

 
@Composable
fun CouiOptionRow(
    title: String,
    valueText: String,
    subtitle: String? = null,
    iconRes: DrawableResource? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = couiSettingsColors()
    Item(
        icon = iconRes?.let {
            {
                RowIcon(it, if (enabled) CouiTheme.colorScheme.accent else colors.disabled)
            }
        },
        enabled = enabled,
        onClick = if (enabled) onClick else null,
        title = { CouiText(text = title, kind = CouiTextKind.ItemTitle, color = colors.title) },
        summary = subtitle?.let { { CouiText(text = it, kind = CouiTextKind.ItemSummary, color = colors.summary) } },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CouiText(
                    text = valueText,
                    kind = CouiTextKind.ItemSummary,
                    color = if (enabled) colors.summary else colors.disabled,
                )
                CouiIcon(
                    modifier = Modifier.padding(start = 4.dp).size(16.dp),
                    imageVector = CouiIcons.Filled.Next,
                    contentDescription = null,
                    tint = if (enabled) colors.summary else colors.disabled,
                )
            }
        },
    )
}

 
@Composable
fun CouiSliderRow(
    title: String,
    value: Float,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    iconRes: DrawableResource? = null,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val colors = couiSettingsColors()
    Column(modifier = Modifier.fillMaxWidth()) {
        Item(
            icon = iconRes?.let {
                {
                    RowIcon(it, if (enabled) CouiTheme.colorScheme.accent else colors.disabled)
                }
            },
            enabled = enabled,
            title = { CouiText(text = title, kind = CouiTextKind.ItemTitle, color = colors.title) },
            trailing = {
                CouiText(
                    text = valueText,
                    kind = CouiTextKind.ItemSummary,
                    color = if (enabled) colors.summary else colors.disabled,
                )
            },
        )
        Slider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = CouiPageDefaults.rowPadding + (if (iconRes != null) CouiPageDefaults.iconSize + CouiPageDefaults.iconSpacing else 0.dp),
                    end = CouiPageDefaults.rowPadding,
                    bottom = 10.dp,
                ),
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
            onValueChangeFinished = onValueChangeFinished,
        )
    }
}

 
@Composable
fun CouiValueRow(
    title: String,
    valueText: String,
    iconRes: DrawableResource? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailingSwatch: Int? = null,
) {
    val colors = couiSettingsColors()
    Item(
        icon = iconRes?.let { { RowIcon(it, CouiTheme.colorScheme.accent) } },
        onClick = onClick,
        enabled = enabled && onClick != null,
        title = {
            CouiText(
                text = title,
                kind = CouiTextKind.ItemTitle,
                color = if (enabled) colors.title else colors.disabled,
            )
        },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (trailingSwatch != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(trailingSwatch))
                            .border(1.dp, colors.divider, RoundedCornerShape(8.dp)),
                    )
                }
                if (valueText.isNotEmpty()) {
                    CouiText(
                        text = valueText,
                        kind = CouiTextKind.ItemSummary,
                        color = if (enabled) colors.summary else colors.disabled,
                    )
                }
            }
        },
    )
}

 
@Composable
fun CouiNoteRow(title: String, summary: String) {
    val colors = couiSettingsColors()
    Item(
        title = { CouiText(text = title, kind = CouiTextKind.ItemTitle, color = colors.title) },
        summary = { CouiText(text = summary, kind = CouiTextKind.ItemSummary, color = colors.summary) },
    )
}

 
@Composable
fun CouiGroupActionLabel(text: String, onClick: () -> Unit) {
    CouiButton(
        onClick = onClick,
        style = CouiButtonStyle.Transparent,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    ) {
        CouiText(
            text = text,
            kind = CouiTextKind.Button,
            color = CouiTheme.colorScheme.accent,
        )
    }
}

internal val CouiRowVerticalArrangement = Arrangement.spacedBy(0.dp)

 
@Composable
fun Modifier.couiBlurCard(
    corner: androidx.compose.ui.unit.Dp = 22.dp,
    backdrop: CouiBackdrop? = LocalCouiSheetBackdrop.current,
): Modifier {
    if (backdrop == null) return this
    val dark = CouiTheme.isDark
    val material = com.itos.coui.sheet.CouiSheetDefaults.material(dark)
    val materialEffect = com.itos.coui.effect.rememberCouiMaterialEffect(
        material.mix, material.blend, material.blendMode,
    )
    return this.drawCouiBackdrop(
        backdrop = backdrop,
        shape = { RoundedCornerShape(corner) },
        effects = {
            renderEffect = materialEffect.asComposeRenderEffect()
            blur(160f)
        },
    )
}

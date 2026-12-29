package com.github.avbox.osc.ui.page

import androidx.compose.ui.graphics.lerp
import com.github.avbox.osc.ui.components.selectionProgress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.components.CouiBlurSingleChoiceDialog as CouiSingleChoiceDialog
import com.github.avbox.osc.ui.components.CouiChoiceRow
import com.github.avbox.osc.ui.components.CouiOptionRow
import com.github.avbox.osc.ui.components.CouiSettingsGroup
import com.github.avbox.osc.ui.components.CouiSettingsScreen
import com.github.avbox.osc.ui.components.CouiSwitchRow
import com.github.avbox.osc.ui.components.CouiThemeColorPickerSheet
import com.github.avbox.osc.ui.components.couiSettingsColors
import com.github.avbox.osc.ui.settings.ThemeSettingsActions
import com.github.avbox.osc.ui.theme.PaletteStyles
import com.github.avbox.osc.ui.theme.PresetSeeds
import com.github.avbox.osc.ui.theme.ThemeConfig
import com.github.avbox.osc.util.ThemeMode
import com.github.avbox.osc.util.ThemeSource
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.radiobutton.CouiRadioButtonDefaults
import com.itos.coui.radiobutton.RadioButton
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun CouiThemeSettingsScreen(
    theme: ThemeConfig,
    themeActions: ThemeSettingsActions,
    onNavigateBack: () -> Unit,
) {
    val isCustom = theme.source == ThemeSource.CUSTOM
    val seedPickerOpen = rememberSaveable { mutableStateOf(false) }
    var styleDialog by rememberSaveable(isCustom) { mutableStateOf(false) }
    val colors = couiSettingsColors()
    val styleLabel = PaletteStyles.firstOrNull { it.first == theme.style }?.second
        ?.let { stringResource(it) } ?: stringResource(PaletteStyles.first().second)
    val modes = listOf(ThemeMode.FOLLOW_SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK)
    val modeLabels = listOf(
        stringResource(Res.string.settings_language_system),
        stringResource(Res.string.theme_mode_light),
        stringResource(Res.string.theme_mode_dark),
    )
    val systemLabel = stringResource(Res.string.theme_seed_system)
    val customLabel = stringResource(Res.string.theme_seed_custom)
    val currentSeedLabel = if (!isCustom) systemLabel
        else PresetSeeds.firstOrNull { it.second == theme.seedArgb }?.first?.let { stringResource(it) } ?: customLabel

    fun selectSeed(color: Int) {
        themeActions.setSeed(color)
        themeActions.setSource(ThemeSource.CUSTOM)
    }

    CouiSettingsScreen(
        title = stringResource(Res.string.settings_theme),
        onNavigateBack = onNavigateBack,
    ) {
        Group(
            title = stringResource(Res.string.theme_mode),
            colors = colors.copy(card = Color.Transparent),
        ) {
            SegmentedControl(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                labels = modeLabels,
                selectedIndex = modes.indexOf(theme.mode).coerceAtLeast(0),
                onSelected = { index -> themeActions.setMode(modes[index]) },
            )
        }
        CouiSettingsGroup {
            CouiSwitchRow(
                title = stringResource(Res.string.theme_pure_black),
                checked = theme.pureBlack,
                onCheckedChange = themeActions.setPureBlack,
            )
        }
        Group(
            modifier = Modifier.selectableGroup(),
            title = stringResource(Res.string.theme_color),
            footer = stringResource(Res.string.theme_seed_current, currentSeedLabel),
        ) {
            CouiChoiceRow(systemLabel, selected = !isCustom, divider = false, first = true) {
                themeActions.setSource(ThemeSource.SYSTEM)
            }
            Divider()
            ThemePresetChoices(theme, ::selectSeed)
            CouiChoiceRow(
                label = customLabel,
                selected = isCustom && PresetSeeds.none { it.second == theme.seedArgb },
                divider = true,
                last = true,
            ) { seedPickerOpen.value = true }
        }
        if (isCustom) {
            Group {
                CouiOptionRow(
                    title = stringResource(Res.string.theme_palette_style),
                    valueText = styleLabel,
                    onClick = { styleDialog = true },
                )
            }
        }
    }
    CouiSingleChoiceDialog(
        visible = styleDialog,
        title = stringResource(Res.string.theme_palette_style),
        items = PaletteStyles.map { (style, labelRes) ->
            CouiSingleChoiceItem(style, stringResource(labelRes))
        },
        selectedValue = theme.style,
        onItemSelected = { style ->
            themeActions.setStyle(style)
            styleDialog = false
        },
        onDismissRequest = { styleDialog = false },
    )
    CouiThemeColorPickerSheet(
        show = seedPickerOpen,
        initialColor = theme.seedArgb,
        onDismissRequest = { seedPickerOpen.value = false },
        onConfirm = { color ->
            seedPickerOpen.value = false
            selectSeed(color)
        },
    )
}

@Composable
private fun ThemePresetChoices(theme: ThemeConfig, onSelect: (Int) -> Unit) {
    val dark = CouiTheme.isDark
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
        val columns = when {
            maxWidth >= 64.dp * fontScale * 4 -> 4
            maxWidth >= 64.dp * fontScale * 2 -> 2
            else -> 1
        }
        Column {
            PresetSeeds.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { (label, argb) ->
                        val selected = theme.source == ThemeSource.CUSTOM && theme.seedArgb == argb
                        val interaction = remember { MutableInteractionSource() }
                        val color = Color(argb)
                        Column(
                            modifier = Modifier.weight(1f).clip(CouiPageDefaults.shape)
                                .couiButtonFeedback(dark, interaction, enabled = true, list = true)
                                .selectable(selected, interaction, indication = null, role = Role.RadioButton) {
                                    onSelect(argb)
                                }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            RadioButton(
                                modifier = Modifier.size(42.dp),
                                selected = selected,
                                colors = CouiRadioButtonDefaults.colors(color, dark).copy(unselected = color),
                            )
                            CouiText(
                                text = stringResource(label),
                                kind = CouiTextKind.ItemSummary,
                                textAlign = TextAlign.Center,
                                color = lerp(CouiTheme.colorScheme.onSurface, CouiTheme.colorScheme.accent, selectionProgress(selected)),
                            )
                        }
                    }
                }
            }
        }
    }
}

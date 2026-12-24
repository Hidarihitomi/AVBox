package com.github.avbox.osc.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.components.CouiNoteRow
import com.github.avbox.osc.ui.components.CouiOptionRow
import com.github.avbox.osc.ui.components.CouiSettingsGroup
import com.github.avbox.osc.ui.components.CouiSettingsPageBackground
import com.github.avbox.osc.ui.components.CouiSettingsScaffold
import com.github.avbox.osc.ui.components.ThemeColorPickerSheet
import com.github.avbox.osc.ui.components.couiSettingsColors
import com.github.avbox.osc.ui.settings.ThemeSettingsActions
import com.github.avbox.osc.ui.theme.PaletteStyles
import com.github.avbox.osc.ui.theme.PresetSeeds
import com.github.avbox.osc.ui.theme.ThemeConfig
import com.github.avbox.osc.util.ThemeMode
import com.github.avbox.osc.util.ThemeSource
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.icon.Icon as CouiIcon
import com.github.avbox.osc.ui.components.CouiBlurSingleChoiceDialog as CouiSingleChoiceDialog
import com.itos.coui.layout.Footer
import com.itos.coui.segmentbutton.SegmentedControl
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource

 
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CouiThemeSettingsScreen(
    theme: ThemeConfig,
    themeActions: ThemeSettingsActions,
    onNavigateBack: () -> Unit,
) {
    val isCustom = theme.source == ThemeSource.CUSTOM
    var seedPickerOpen by remember { mutableStateOf(false) }
    var styleDialog by remember { mutableStateOf(false) }
    val scheme = CouiTheme.colorScheme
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

    val listState = rememberScrollState()
    CouiSettingsPageBackground {
        CouiSettingsScaffold(
            title = stringResource(Res.string.settings_theme),
            scrollState = listState,
            onNavigateBack = onNavigateBack,
        ) { topPad ->
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(listState).padding(bottom = 8.dp),
            ) {
                Spacer(Modifier.height(topPad + 6.dp))
                com.itos.coui.layout.Group(
                    title = stringResource(Res.string.theme_mode),
                    colors = couiSettingsColors().copy(card = androidx.compose.ui.graphics.Color.Transparent),
                ) {
                    SegmentedControl(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        labels = modeLabels,
                        selectedIndex = modes.indexOf(theme.mode).coerceAtLeast(0),
                        onSelected = { index -> themeActions.setMode(modes[index]) },
                    )
                }
                CouiSettingsGroup(title = stringResource(Res.string.theme_color)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        FlowRow(
                            modifier = Modifier.selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = 4,
                        ) {
                            AccentSwatch(
                                label = systemLabel,
                                selected = !isCustom,
                                swatchColor = scheme.accent,
                                selectedColor = scheme.accent,
                                unselectedColor = scheme.onSurfaceVariant,
                                onClick = { themeActions.setSource(ThemeSource.SYSTEM) },
                            )
                            PresetSeeds.forEach { (labelRes, argb) ->
                                AccentSwatch(
                                    label = stringResource(labelRes),
                                    selected = isCustom && theme.seedArgb == argb,
                                    swatchColor = Color(argb),
                                    selectedColor = scheme.accent,
                                    unselectedColor = scheme.onSurfaceVariant,
                                    onClick = {
                                        themeActions.setSource(ThemeSource.CUSTOM)
                                        themeActions.setSeed(argb)
                                    },
                                )
                            }
                            AccentSwatch(
                                label = customLabel,
                                selected = isCustom && PresetSeeds.none { it.second == theme.seedArgb },
                                swatchColor = Color(theme.seedArgb),
                                selectedColor = scheme.accent,
                                unselectedColor = scheme.onSurfaceVariant,
                                onClick = { seedPickerOpen = true },
                            )
                        }
                        CouiText(
                            text = stringResource(Res.string.theme_seed_current, currentSeedLabel),
                            kind = CouiTextKind.ItemSummary,
                            color = colors.summary,
                        )
                    }
                }
                Spacer(Modifier.height(36.dp))
            }
            if (styleDialog) {
                CouiSingleChoiceDialog(
                    visible = true,
                    title = stringResource(Res.string.theme_palette_style),
                    items = PaletteStyles.mapIndexed { index, (_, labelRes) ->
                        CouiSingleChoiceItem(index, stringResource(labelRes))
                    },
                    selectedValue = PaletteStyles.indexOfFirst { it.first == theme.style },
                    onItemSelected = { index ->
                        themeActions.setStyle(PaletteStyles[index].first)
                        styleDialog = false
                    },
                    onDismissRequest = { styleDialog = false },
                )
            }
        }
    }
    if (seedPickerOpen) {
        ThemeColorPickerSheet(
            title = stringResource(Res.string.theme_custom_color),
            initialColor = theme.seedArgb,
            onConfirm = { argb ->
                themeActions.setSource(ThemeSource.CUSTOM)
                themeActions.setSeed(argb)
            },
            onDismiss = { seedPickerOpen = false },
        )
    }
}

@Composable
private fun AccentSwatch(
    label: String,
    selected: Boolean,
    swatchColor: Color,
    selectedColor: Color,
    unselectedColor: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.width(78.dp).clip(RoundedCornerShape(14.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(50.dp).clip(CircleShape)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) selectedColor else unselectedColor.copy(alpha = 0.35f),
                    shape = CircleShape,
                )
                .padding(5.dp).clip(CircleShape).background(swatchColor),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                CouiIcon(
                    modifier = Modifier.size(20.dp),
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        CouiText(
            text = label,
            kind = CouiTextKind.GroupFooter,
            color = if (selected) selectedColor else unselectedColor,
            maxLines = 1,
        )
    }
}

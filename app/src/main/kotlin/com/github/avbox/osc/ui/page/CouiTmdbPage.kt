package com.github.avbox.osc.ui.page

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.components.ClearFocusOnImeDismiss
import com.github.avbox.osc.ui.components.CouiCapsuleButton
import com.github.avbox.osc.ui.components.CouiChoiceMenu
import com.github.avbox.osc.ui.components.CouiOptionRow
import com.github.avbox.osc.ui.components.CouiRowDivider
import com.github.avbox.osc.ui.components.CouiSettingsGroup
import com.github.avbox.osc.ui.components.CouiSwitchRow
import com.github.avbox.osc.ui.components.HoistedBasicTextField
import com.github.avbox.osc.ui.components.SettingsTestButton
import com.github.avbox.osc.ui.components.clearFocusOnDrag
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.icon.Icon
import com.itos.coui.layout.Divider
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.textfield.CouiTextFieldDefaults
import com.itos.coui.textfield.TextField
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CouiTmdbPage(state: ConfigTmdbState, actions: ConfigTmdbActions, testing: TmdbTest) {
    val focus = LocalFocusManager.current
    Column(
        Modifier.fillMaxSize().clearFocusOnDrag(focus).verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        CouiSettingsGroup {
            CouiSwitchRow(
                title = stringResource(Res.string.tmdb_enable),
                iconRes = if (state.enabled) Res.drawable.ic_config_tmdb_on else Res.drawable.ic_config_tmdb_off,
                checked = state.enabled,
                onCheckedChange = actions.setEnabled,
            )
            CouiRowDivider()
            val labels = TmdbPosterStyle.entries.map { stringResource(it.labelRes()) }
            CouiChoiceMenu(
                labels = labels,
                selectedIndex = state.posterStyle.ordinal,
                onSelected = { actions.setPosterStyle(TmdbPosterStyle.of(it)) },
                modifier = Modifier.fillMaxWidth(),
                showSelectionCheckmark = true,
            ) { open ->
                CouiOptionRow(
                    title = stringResource(Res.string.tmdb_poster_style),
                    iconRes = Res.drawable.ic_config_poster_style,
                    valueText = labels[state.posterStyle.ordinal],
                    onClick = {
                        focus.clearFocus()
                        open()
                    },
                )
            }
        }
        CouiSettingsGroup {
            TmdbApiKey(state.apiKey, actions.setApiKey)
            Divider()
            TmdbAddress(
                stringResource(Res.string.tmdb_api_base), state.apiBase, state.apiBaseError,
                actions.setApiBase, actions.commitApiBase,
            )
            Divider()
            TmdbAddress(
                stringResource(Res.string.tmdb_image_base), state.imageBase, state.imageBaseError,
                actions.setImageBase, actions.commitImageBase,
            )
            Divider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsTestButton(
                    text = stringResource(if (testing == TmdbTest.Api) Res.string.tmdb_test_running else Res.string.tmdb_test_api),
                    onClick = {
                        focus.clearFocus()
                        actions.testApi()
                    },
                    loading = testing == TmdbTest.Api,
                    modifier = Modifier.weight(1f),
                )
                SettingsTestButton(
                    text = stringResource(if (testing == TmdbTest.Image) Res.string.tmdb_test_running else Res.string.tmdb_test_image),
                    onClick = {
                        focus.clearFocus()
                        actions.testImage()
                    },
                    loading = testing == TmdbTest.Image,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TmdbApiKey(value: String, onChange: (String) -> Unit) {
    val focus = LocalFocusManager.current
    val colors = CouiTextFieldDefaults.colors()
    var focused by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(false) }
    ClearFocusOnImeDismiss(focus, focused)
    Row(
        modifier = Modifier.fillMaxWidth().padding(CouiTextFieldDefaults.titledContentPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(
                text = stringResource(Res.string.tmdb_api_key),
                style = CouiTextFieldDefaults.titleStyle().copy(color = colors.text),
            )
            HoistedBasicTextField(
                value = value,
                onValueChange = { next ->
                    if (next.isEmpty()) revealed = false
                    onChange(next)
                },
                modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.padding(vertical = 4.dp),
                textStyle = CouiTheme.typography.body.copy(color = colors.text),
                cursorBrush = SolidColor(colors.cursor),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                onKeyboardAction = { focus.clearFocus() },
                masked = true,
                revealSecret = revealed,
                decorator = TextFieldDecorator { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.tmdb_api_key_public_hint),
                                kind = CouiTextKind.ItemSummary,
                                color = colors.placeholder,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    }
                },
            )
        }
        if (value.isNotEmpty()) {
            CouiCapsuleButton(
                onClick = { revealed = !revealed },
                style = CouiButtonStyle.Transparent,
                contentPadding = PaddingValues(0.dp),
            ) {
                Icon(
                    painter = painterResource(if (revealed) Res.drawable.ic_hide_value else Res.drawable.ic_show_value),
                    contentDescription = stringResource(if (revealed) Res.string.tmdb_hide_key else Res.string.tmdb_show_key),
                    modifier = Modifier.size(20.dp),
                    tint = CouiTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TmdbAddress(
    title: String,
    value: String,
    invalid: Boolean,
    onChange: (String) -> Unit,
    onCommit: () -> Unit,
) {
    val focus = LocalFocusManager.current
    var focused by remember { mutableStateOf(false) }
    val message = stringResource(Res.string.tmdb_api_base_invalid)
    ClearFocusOnImeDismiss(focus, focused)
    TextField(
        modifier = Modifier.fillMaxWidth().onFocusChanged {
            if (focused && !it.isFocused) onCommit()
            focused = it.isFocused
        }.semantics { if (invalid) error(message) },
        title = title,
        value = value,
        onValueChange = onChange,
        placeholder = stringResource(Res.string.tmdb_field_optional),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
    )
    AnimatedVisibility(visible = invalid) {
        Text(
            text = message,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            kind = CouiTextKind.ItemSummary,
            color = if (CouiTheme.isDark) CouiColor.Night.RED else CouiColor.Day.RED,
        )
    }
}

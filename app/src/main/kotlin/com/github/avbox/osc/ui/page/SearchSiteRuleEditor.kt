package com.github.avbox.osc.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.bean.SearchRuleResult
import com.github.avbox.osc.ui.components.CouiCapsuleButton
import com.github.avbox.shared.ui.resources.*
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.icon.Icon
import com.itos.coui.icons.CouiIcons
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.textfield.CouiTextFieldDefaults
import com.itos.coui.textfield.TextField
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SearchSiteRuleEditor(
    rules: List<String>,
    allSitesSelected: Boolean,
    onAdd: (String, (SearchRuleResult) -> Unit) -> Unit,
    onRemove: (String) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<SearchRuleResult?>(null) }
    var saving by remember { mutableStateOf(false) }
    var editVersion by remember { mutableIntStateOf(0) }
    val colors = CouiPageDefaults.themeColors()
    val scroll = rememberLazyListState()
    val submit: () -> Unit = {
        if (!saving && input.isNotBlank()) {
            val value = input
            val submittedVersion = editVersion
            saving = true
            onAdd(value) { outcome ->
                saving = false
                if (editVersion == submittedVersion) {
                    result = outcome
                    if (outcome == SearchRuleResult.Saved || outcome == SearchRuleResult.NoMatch) input = ""
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextField(
                modifier = Modifier.weight(1f).clip(CircleShape).background(colors.card),
                value = input,
                onValueChange = {
                    if (input != it) {
                        editVersion++
                        input = it
                        result = null
                    }
                },
                placeholder = stringResource(Res.string.search_rule_hint),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            CouiCapsuleButton(
                onClick = submit,
                enabled = !saving && input.isNotBlank(),
                style = CouiButtonStyle.Primary,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text(text = stringResource(Res.string.common_confirm), kind = CouiTextKind.Button)
            }
        }
        val message = when (result) {
            SearchRuleResult.Invalid -> Res.string.search_rule_invalid
            SearchRuleResult.Duplicate -> Res.string.search_rule_duplicate
            SearchRuleResult.NoMatch -> Res.string.search_rule_no_match
            SearchRuleResult.SourceChanged -> Res.string.search_rule_changed
            else -> if (rules.isEmpty() && allSitesSelected) Res.string.search_rule_all else null
        }
        if (message != null) {
            Text(
                text = stringResource(message), kind = CouiTextKind.ItemSummary,
                color = if (result == SearchRuleResult.Invalid) CouiTextFieldDefaults.underlinedColors().errorCounter else colors.summary,
            )
        }
        if (rules.isNotEmpty()) {
            LaunchedEffect(rules.last()) { scroll.scrollToItem(0) }
            LazyRow(Modifier.fillMaxWidth(), state = scroll, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rules.asReversed(), key = { it }) { pattern ->
                    Row(
                        Modifier.clip(CircleShape).background(colors.card).padding(start = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(text = pattern, kind = CouiTextKind.ItemSummary, color = colors.title, maxLines = 1)
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).clickable(role = Role.Button) {
                                if (result == SearchRuleResult.Duplicate && input.trim() == pattern) result = null
                                onRemove(pattern)
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = CouiIcons.Outlined.Close,
                                contentDescription = stringResource(Res.string.search_rule_remove, pattern),
                                tint = colors.summary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

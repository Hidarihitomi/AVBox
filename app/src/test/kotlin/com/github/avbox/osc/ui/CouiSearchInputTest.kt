package com.github.avbox.osc.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.components.CouiTopBarScaffold
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_clear
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [31, 34], application = TestApplication::class)
class CouiSearchInputTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    @Test
    fun compactInputClearsAndSubmitsLatestTextIncludingHistorySelections() {
        val state = TextFieldState("initial")
        val submitted = mutableListOf<String>()
        lateinit var clear: String
        rule.setContent {
            CouiTheme(darkTheme = true) {
                clear = stringResource(Res.string.common_clear)
                CouiTopBarScaffold(
                    collapseEnabled = false,
                    titleContent = {
                        Box(Modifier.width(180.dp)) {
                            CouiSearchInput(state) { submitted.add(it) }
                        }
                    },
                ) { _, _ -> }
            }
        }
        val field = rule.onNode(hasImeAction(ImeAction.Search))
        field.assertTextContains("initial")
        rule.onNodeWithContentDescription(clear).assertIsDisplayed().performClick()
        rule.onNodeWithContentDescription(clear).assertDoesNotExist()
        rule.runOnIdle { assertEquals("", state.text.toString()) }
        field.performTextReplacement("query")
        field.performImeAction()
        rule.runOnIdle { state.setTextAndPlaceCursorAtEnd("history selection") }
        field.assertTextContains("history selection").performImeAction()
        rule.runOnIdle { assertEquals(listOf("query", "history selection"), submitted) }
    }
}

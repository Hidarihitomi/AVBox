package com.github.avbox.osc.ui

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.page.SearchResultState
import com.github.avbox.osc.ui.page.SearchSourceResult
import com.github.avbox.shared.ui.resources.Res
import com.github.avbox.shared.ui.resources.common_all
import com.github.avbox.shared.ui.resources.common_unnamed
import com.itos.coui.theme.CouiTheme
import org.jetbrains.compose.resources.stringResource
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [31], application = TestApplication::class)
class CouiSearchSourcesTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    private fun choice(name: String) = rule.onNode(
        hasText(name) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected),
    )

    @Test
    fun horizontalSourceTogglesBackToAllEvenWhenTheKeyMatchesTheAllChip() {
        var selected by mutableStateOf<String?>(null)
        lateinit var all: String
        val sources = listOf(
            SearchSourceResult("filter_all", "A", SearchResultState.Done, emptyList()),
            SearchSourceResult("search_leading", "B", SearchResultState.Done, emptyList()),
        )
        rule.setContent {
            CouiTheme(darkTheme = false) {
                all = stringResource(Res.string.common_all)
                SearchListResults(
                    done = sources,
                    running = false,
                    selectedSource = selected,
                    onSelectSource = { selected = it },
                    listState = rememberLazyListState(),
                    topPad = 16.dp,
                    onCardClick = {},
                    onCardLongClick = {},
                    onOpenAll = { _, _ -> },
                )
            }
        }
        choice(all).assertIsSelected()
        choice("A").assertIsNotSelected().performClick()
        rule.runOnIdle { assertEquals("filter_all", selected) }
        choice("A").assertIsSelected().performClick()
        choice(all).assertIsSelected()
    }

    @Test
    fun railPreservesLongNamesAndKeepsSelectionUntilAllIsPressed() {
        var selected by mutableStateOf<String?>(null)
        lateinit var all: String
        lateinit var unnamed: String
        val longName = "A long source title that cannot fit on one line"
        val sources = listOf(
            SearchSourceResult("filter", longName, SearchResultState.Done, emptyList()),
            SearchSourceResult("all", "  ", SearchResultState.Done, emptyList()),
        )
        rule.setContent {
            CouiTheme(darkTheme = true) {
                all = stringResource(Res.string.common_all)
                unnamed = stringResource(Res.string.common_unnamed)
                RailResults(
                    hits = sources,
                    running = false,
                    selectedSource = selected,
                    onSelectSource = { selected = it },
                    topPad = 16.dp,
                    railState = rememberLazyListState(),
                    listState = rememberLazyListState(),
                    onCardClick = {},
                    onCardLongClick = {},
                )
            }
        }
        choice(all).assertIsSelected()
        choice(longName).assertIsDisplayed().performClick()
        choice(longName).assertIsSelected().performClick()
        choice(longName).assertIsSelected()
        choice(unnamed).performClick()
        choice(unnamed).assertIsSelected()
        rule.runOnIdle { assertEquals("all", selected) }
        choice(all).performClick().assertIsSelected()
    }
}

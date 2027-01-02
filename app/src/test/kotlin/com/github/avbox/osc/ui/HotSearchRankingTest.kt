package com.github.avbox.osc.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class, qualifiers = "en-rUS-w360dp-h640dp-port-mdpi")
class HotSearchRankingTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()
    private val words = (1..20).map { "Hot item %02d".format(it) }
    private val clicks = mutableListOf<String>()
    private fun show(count: Int = words.size) {
        rule.setContent {
            MaterialTheme {
                SearchIdleContent(
                    history = emptyList(), hotSearch = words.take(count), suggest = emptyList(), query = "",
                    topPad = 0.dp, incognito = false, onSearch = { clicks.add(it) },
                    onClearHistory = {}, onRemoveHistory = {}, showSectionIcons = false,
                )
            }
        }
    }

    @Test fun phoneRankingContainsTenNotThreeAndTenthItemCanScrollAndSearch() {
        show()
        rule.onAllNodes(hasText("Hot item", substring = true)).assertCountEquals(10)
        rule.onNodeWithText(words[10]).assertDoesNotExist()
        rule.onNodeWithText(words[9]).performScrollTo().assertIsDisplayed().performClick()
        rule.runOnIdle { assertEquals(listOf(words[9]), clicks) }
    }

    @Test
    @Config(qualifiers = "en-rUS-w280dp-h640dp-port-mdpi")
    fun narrowSingleColumnStillContainsAllTen() {
        show()
        rule.onAllNodes(hasText("Hot item", substring = true)).assertCountEquals(10)
        rule.onNodeWithText(words[9]).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("10", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test fun shortRankingDoesNotInventExtraEntries() {
        show(count = 3)
        rule.onAllNodes(hasText("Hot item", substring = true)).assertCountEquals(3)
        rule.onNodeWithText(words[3]).assertDoesNotExist()
    }
}

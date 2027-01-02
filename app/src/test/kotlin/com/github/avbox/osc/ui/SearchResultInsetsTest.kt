package com.github.avbox.osc.ui

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.bean.Movie
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.page.SearchResultState
import com.github.avbox.osc.ui.page.SearchSourceResult
import com.itos.coui.theme.CouiTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-port-mdpi", application = TestApplication::class)
class SearchResultInsetsTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    @Test
    fun horizontalResultsClearTheBottomInsetOnce() = checkResultEnd(withRail = false)

    @Test
    fun railAndResultsClearTheSameBottomInsetOnce() = checkResultEnd(withRail = true)

    private fun checkResultEnd(withRail: Boolean) {
        val sources = (1..20).map { index ->
            val video = Movie.Video().apply { id = "$index"; name = "Movie $index" }
            SearchSourceResult("$index", "Site $index", SearchResultState.Done, listOf(video))
        }
        val list = LazyListState()
        val rail = LazyListState()
        val states = if (withRail) listOf(list, rail) else listOf(list)
        lateinit var host: View
        var height = 0
        var parentHandlesNav by mutableStateOf(false)
        rule.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(rule.activity.window, false) }
        rule.setContent {
            host = LocalView.current
            CouiTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize().onSizeChanged { height = it.height }
                    .then(if (parentHandlesNav) Modifier.navigationBarsPadding() else Modifier)) {
                    if (withRail) {
                        RailResults(sources, false, null, {}, 48.dp, rail, list, {}, {})
                    } else {
                        SearchListResults(sources, false, null, {}, list, 48.dp, {}, {}, { _, _ -> })
                    }
                }
            }
        }
        fun checkInsets(nav: Int, ime: Int, consumed: Boolean = false) {
            rule.runOnIdle {
                parentHandlesNav = consumed
                val bars = WindowInsetsCompat.Type.navigationBars()
                val keyboard = WindowInsetsCompat.Type.ime()
                ViewCompat.dispatchApplyWindowInsets(host, WindowInsetsCompat.Builder()
                    .setInsets(bars, Insets.of(0, 0, 0, nav))
                    .setVisible(bars, nav > 0)
                    .setInsets(keyboard, Insets.of(0, 0, 0, ime))
                    .setVisible(keyboard, ime > 0)
                    .build())
            }
            rule.runOnIdle {
                runBlocking { states.forEach { it.scrollToItem(it.layoutInfo.totalItemsCount - 1) } }
            }
            rule.runOnIdle {
                for (state in states) {
                    assertFalse(state.canScrollForward)
                    val info = state.layoutInfo
                    val last = info.visibleItemsInfo.last()
                    val bottom = info.beforeContentPadding + last.offset + last.size
                    assertEquals(maxOf(nav, ime) + 12, height - bottom)
                }
            }
        }
        checkInsets(nav = 48, ime = 0)
        checkInsets(nav = 48, ime = 180, consumed = true)
        checkInsets(nav = 0, ime = 0)
    }
}

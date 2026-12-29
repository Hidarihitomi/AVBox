package com.github.avbox.osc.ui.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.rememberLifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.avbox.osc.testing.TestApplication
import com.github.avbox.osc.ui.ComposeTestActivity
import com.github.avbox.osc.ui.platform.PlatformBackHandler
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = TestApplication::class)
class CouiTabEditBackHandlerTest {
    @get:Rule val rule = createAndroidComposeRule<ComposeTestActivity>()

    @Composable
    private fun Tab(active: Boolean, editing: Boolean, onExit: () -> Unit) {
        val owner = rememberLifecycleOwner(
            maxLifecycle = if (active) Lifecycle.State.RESUMED else Lifecycle.State.STARTED,
        )
        CompositionLocalProvider(LocalLifecycleOwner provides owner) {
            TabEditBackHandler(editing, onExit)
        }
    }

    @Test
    fun backOnlyExitsTheVisibleEditorAndPreservesOtherTabs() {
        val events = mutableListOf<String>()
        var recordsActive by mutableStateOf(true)
        var recordsEditing by mutableStateOf(true)
        var followingEditing by mutableStateOf(true)
        rule.setContent {
            PlatformBackHandler { events.add("home") }
            Tab(recordsActive, recordsEditing) {
                recordsEditing = false
                events.add("records")
            }
            Tab(!recordsActive, followingEditing) {
                followingEditing = false
                events.add("following")
            }
        }

        fun back() = rule.runOnIdle { rule.activity.onBackPressedDispatcher.onBackPressed() }
        back()
        back()
        rule.runOnIdle {
            assertEquals(listOf("records", "home"), events)
            recordsActive = false
        }
        back()
        back()
        rule.runOnIdle { assertEquals(listOf("records", "home", "following", "home"), events) }
    }
}

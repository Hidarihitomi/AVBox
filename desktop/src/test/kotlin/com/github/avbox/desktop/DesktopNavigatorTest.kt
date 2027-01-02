package com.github.avbox.desktop

import com.github.avbox.osc.util.KV
import com.github.avbox.shared.core.PlatformEnv
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DesktopNavigatorTest {

    @get:Rule val temp = TemporaryFolder()

    private val navigator = DesktopNavigator(DesktopRoute.Home) {
        DesktopSearchController(DesktopSourceQueries(), CoroutineScope(Dispatchers.Unconfined))
    }

    @Before
    fun setUp() {
        DesktopPlatformEnv.install(temp.root)
        KV.install(PlatformEnv.current().store)
    }

    @After
    fun tearDown() {
        navigator.close()
    }

    @Test
    fun pushAssignsDistinctEntryIds() {
        navigator.push(DesktopRoute.Search("a"))
        val first = requireNotNull(navigator.currentEntry.search)
        navigator.push(DesktopRoute.Search("a"))
        assertEquals(3, navigator.depth)
        assertEquals(3, navigator.entryIds.size)
        assertNotSame(first, requireNotNull(navigator.currentEntry.search))
    }

    @Test
    fun popReturnsRouteAndKeepsRoot() {
        navigator.push(DesktopRoute.Preference)
        assertEquals(DesktopRoute.Preference, navigator.pop())
        assertEquals(DesktopRoute.Home, navigator.current)
        assertNull(navigator.pop())
    }

    @Test
    fun entriesStayUniqueAfterRepush() {
        navigator.push(DesktopRoute.Detail("1", "src"))
        val first = navigator.currentEntry.id
        navigator.pop()
        navigator.push(DesktopRoute.Detail("1", "src"))
        assertEquals(1, navigator.depth - 1)
        assertEquals(false, first == navigator.currentEntry.id)
    }
}

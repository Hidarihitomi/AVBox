package com.github.avbox.desktop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.Canvas
import java.awt.event.KeyEvent

class DesktopPlayerInputTest {

    private val component = Canvas()

    private fun key(code: Int, id: Int = KeyEvent.KEY_PRESSED) =
        KeyEvent(component, id, 0L, 0, code, KeyEvent.CHAR_UNDEFINED)

    @Test
    fun subtitleInputKeepsPlaybackKeysButNotEscape() {
        val panel = DesktopSubtitlePanelState()
        val shortcuts = listOf(KeyEvent.VK_SPACE, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT).map { key(it) }
        assertTrue(shortcuts.all { it.isPlayerKeyPress(panel.visible) })
        panel.open = true
        assertFalse(shortcuts.any { it.isPlayerKeyPress(panel.visible) })
        assertTrue(key(KeyEvent.VK_ESCAPE).isPlayerKeyPress(panel.visible))
        assertFalse(key(KeyEvent.VK_ESCAPE, KeyEvent.KEY_RELEASED).isPlayerKeyPress(panel.visible))
        panel.open = false
        panel.sheetOpen = true
        assertFalse(shortcuts.any { it.isPlayerKeyPress(panel.visible) })
        panel.sheetOpen = false
        assertTrue(shortcuts.all { it.isPlayerKeyPress(panel.visible) })
    }

    @Test
    fun reactivationRefreshesSingleTapGuardIncludingImmediateClick() {
        val guard = PipFocusGuard()
        assertFalse(guard.wasJustActivated(0L))
        guard.gained(100L)
        assertTrue(guard.wasJustActivated(100L))
        assertTrue(guard.wasJustActivated(400L))
        assertFalse(guard.wasJustActivated(701L))
        guard.gained(850L)
        assertTrue(guard.wasJustActivated(1150L))
        assertFalse(guard.wasJustActivated(1451L))
    }
}

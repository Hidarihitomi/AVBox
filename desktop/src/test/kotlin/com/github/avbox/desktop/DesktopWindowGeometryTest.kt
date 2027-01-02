package com.github.avbox.desktop

import com.github.avbox.osc.util.KV
import com.github.avbox.shared.core.PlatformEnv
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.awt.Insets
import java.awt.Rectangle
import java.io.File

class DesktopWindowGeometryTest {

    private val root = File(System.getProperty("java.io.tmpdir"), "avbox-window-" + System.nanoTime())

    @Before
    fun setUp() {
        DesktopPlatformEnv.install(root)
        KV.install(PlatformEnv.current().store)
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    @Test
    fun saveThenLoadRestoresGeometry() {
        val geometry = WindowGeometry(120, 90, 1440, 900)
        DesktopWindowGeometry.save(geometry, maximized = false)

        val restored = DesktopWindowGeometry.load(listOf(Rectangle(0, 0, 1920, 1080)))

        assertEquals(geometry, restored.geometry)
        assertFalse(restored.maximized)
    }

    @Test
    fun maximizedFlagSurvivesRestart() {
        DesktopWindowGeometry.save(WindowGeometry(120, 90, 1440, 900), maximized = true)

        assertTrue(DesktopWindowGeometry.load(1f).maximized)
    }

    @Test
    fun sizeBelowMinimumIsClamped() {
        DesktopWindowGeometry.save(WindowGeometry(100, 100, 200, 100), maximized = false)

        val restored = DesktopWindowGeometry.load(listOf(Rectangle(0, 0, 1920, 1080)))

        assertTrue("宽度必须被抬到下限", restored.geometry.width >= 960)
        assertTrue("高度必须被抬到下限", restored.geometry.height >= 540)
    }

    @Test
    fun offScreenPositionFallsBackInsideScreen() {
        DesktopWindowGeometry.save(WindowGeometry(99_999, 99_999, 1280, 720), maximized = false)

        val restored = DesktopWindowGeometry.load(listOf(Rectangle(0, 0, 1920, 1080)))

        assertTrue("越界位置必须回落", restored.geometry.x < 99_999)
        assertTrue("越界位置必须回落", restored.geometry.y < 99_999)
    }

    @Test
    fun noDisplayPreservesValidNegativePositionsButRejectsCorruptGeometry() {
        val saved = WindowGeometry(-1500, 35, 1440, 900)
        DesktopWindowGeometry.save(saved, maximized = false)
        assertEquals(saved, DesktopWindowGeometry.load(emptyList()).geometry)
        DesktopWindowGeometry.save(WindowGeometry(99_999, 99_999, Int.MAX_VALUE, Int.MAX_VALUE), maximized = true)
        val fallback = DesktopWindowGeometry.load(emptyList())
        assertEquals(WindowGeometry(0, 0, 1230, 780), fallback.geometry)
        assertTrue(fallback.maximized)
    }

    @Test
    fun firstLaunchFitsTheWorkAreaEvenBelowMinimumSize() {
        val screen = Rectangle(0, 0, 1024, 600)
        assertEquals(WindowGeometry(0, 0, 1024, 600), DesktopWindowGeometry.load(listOf(screen)).geometry)
        val area = DesktopWindowGeometry.workArea(screen, Insets(30, 70, 40, 20))
        assertEquals(WindowGeometry(70, 30, 934, 530), DesktopWindowGeometry.load(listOf(area)).geometry)
    }

    @Test
    fun clampsPositionWithinSecondaryMonitorAndRecentersAfterDisconnect() {
        val primary = Rectangle(0, 0, 1920, 1080)
        val left = Rectangle(-1600, 50, 1600, 850)
        DesktopWindowGeometry.save(WindowGeometry(-1300, 20, 1280, 980), maximized = false)
        assertEquals(WindowGeometry(-1300, 50, 1280, 850), DesktopWindowGeometry.load(listOf(primary, left)).geometry)
        assertEquals(WindowGeometry(320, 50, 1280, 980), DesktopWindowGeometry.load(listOf(primary)).geometry)
        DesktopWindowGeometry.save(WindowGeometry(-80, 870, 960, 540), maximized = false)
        assertEquals(WindowGeometry(-960, 360, 960, 540), DesktopWindowGeometry.load(listOf(primary, left)).geometry)
    }

    @Test
    fun firstLaunchCentersDefaultSize() {
        val restored = DesktopWindowGeometry.load(listOf(Rectangle(0, 0, 1920, 1080)))

        assertEquals(1230, restored.geometry.width)
        assertEquals(780, restored.geometry.height)
        assertFalse(restored.maximized)
    }
}

package com.github.avbox.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.rememberWindowState
import com.github.avbox.osc.util.KV
import java.awt.GraphicsConfiguration
import java.awt.GraphicsEnvironment
import java.awt.Insets
import java.awt.Rectangle
import java.awt.Toolkit

data class WindowGeometry(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)

data class RestoredWindow(
    val geometry: WindowGeometry,
    val maximized: Boolean,
)

object DesktopWindowGeometry {

    private const val KEY_X = "desktop_window_x"

    private const val KEY_Y = "desktop_window_y"

    private const val KEY_WIDTH = "desktop_window_width"

    private const val KEY_HEIGHT = "desktop_window_height"

    private const val KEY_MAXIMIZED = "desktop_window_maximized"

    private const val DEFAULT_WIDTH = 1230

    private const val DEFAULT_HEIGHT = 780

    private const val MIN_WIDTH = 960

    private const val MIN_HEIGHT = 540

    private const val HEADLESS_LIMIT = 32_767

    fun load(density: Float = 1f): RestoredWindow = load(workAreas())

    internal fun load(areas: List<Rectangle>): RestoredWindow {
        val saved = WindowGeometry(
            x = KV.get(KEY_X, Int.MIN_VALUE),
            y = KV.get(KEY_Y, Int.MIN_VALUE),
            width = KV.get(KEY_WIDTH, DEFAULT_WIDTH).coerceAtLeast(MIN_WIDTH),
            height = KV.get(KEY_HEIGHT, DEFAULT_HEIGHT).coerceAtLeast(MIN_HEIGHT),
        )
        return RestoredWindow(fit(saved, areas.filterNot { it.isEmpty }), KV.get(KEY_MAXIMIZED, false))
    }

    fun save(geometry: WindowGeometry, maximized: Boolean) {
        KV.put(KEY_X, geometry.x)
        KV.put(KEY_Y, geometry.y)
        KV.put(KEY_WIDTH, geometry.width)
        KV.put(KEY_HEIGHT, geometry.height)
        KV.put(KEY_MAXIMIZED, maximized)
    }

    private fun fit(saved: WindowGeometry, areas: List<Rectangle>): WindowGeometry {
        val (x, y, width, height) = saved
        if (areas.isEmpty()) {
            val valid = -HEADLESS_LIMIT..HEADLESS_LIMIT
            return WindowGeometry(
                x = if (x in valid && y in valid) x else 0,
                y = if (x in valid && y in valid) y else 0,
                width = width.takeIf { it <= HEADLESS_LIMIT } ?: DEFAULT_WIDTH,
                height = height.takeIf { it <= HEADLESS_LIMIT } ?: DEFAULT_HEIGHT,
            )
        }
        val positionKnown = x != Int.MIN_VALUE && y != Int.MIN_VALUE
        val bounds = Rectangle(x, y, width, height)
        val selected = areas.firstOrNull { it.contains(x, y) }
            ?: areas.filter { it.intersects(bounds) }.maxByOrNull {
                val overlap = it.intersection(bounds)
                overlap.width.toLong() * overlap.height
            }
        val area = selected ?: areas.first()
        val w = minOf(width, area.width)
        val h = minOf(height, area.height)
        if (!positionKnown || selected == null) {
            return WindowGeometry(area.x + (area.width - w) / 2, area.y + (area.height - h) / 2, w, h)
        }
        return WindowGeometry(
            x = x.coerceIn(area.x, area.x + area.width - w),
            y = y.coerceIn(area.y, area.y + area.height - h),
            width = w,
            height = h,
        )
    }

    private fun workAreas(): List<Rectangle> = runCatching {
        val env = GraphicsEnvironment.getLocalGraphicsEnvironment()
        val primary = env.defaultScreenDevice
        env.screenDevices.sortedByDescending { it == primary }.map { workArea(it.defaultConfiguration) }
    }.getOrDefault(emptyList())

    internal fun workArea(configuration: GraphicsConfiguration): Rectangle {
        val insets = runCatching { Toolkit.getDefaultToolkit().getScreenInsets(configuration) }
            .getOrDefault(Insets(0, 0, 0, 0))
        return workArea(configuration.bounds, insets)
    }

    internal fun workArea(bounds: Rectangle, insets: Insets): Rectangle = Rectangle(
        bounds.x + insets.left,
        bounds.y + insets.top,
        bounds.width - insets.left - insets.right,
        bounds.height - insets.top - insets.bottom,
    )
}

@Composable
fun rememberRestoredWindowState(): Pair<WindowState, WindowGeometry> {
    val restored = remember { DesktopWindowGeometry.load() }
    val state = rememberWindowState(
        placement = if (restored.maximized) WindowPlacement.Maximized else WindowPlacement.Floating,
        position = WindowPosition(restored.geometry.x.dp, restored.geometry.y.dp),
        size = DpSize(restored.geometry.width.dp, restored.geometry.height.dp),
    )
    return state to restored.geometry
}

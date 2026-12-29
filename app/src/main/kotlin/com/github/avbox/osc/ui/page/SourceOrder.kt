package com.github.avbox.osc.ui.page

import kotlin.math.abs

// Positions and targets are relative to the filtered list, not the subscription.
internal fun <T> moveSourceInResults(all: List<T>, results: List<T>, item: T, target: Int): List<T> {
    val from = results.indexOf(item)
    if (from < 0 || target !in results.indices || from == target) return all
    val changed = results.toMutableList().apply { add(target, removeAt(from)) }
    if (all === results) return changed
    val matches = results.toSet()
    val next = changed.iterator()
    return all.map { if (it in matches) next.next() else it }
}

internal fun sourceScrollSpeed(y: Float, height: Float, edge: Float): Float {
    val band = minOf(edge, height / 2f)
    if (band <= 0f) return 0f
    val depth = when {
        y < band -> (y - band) / band
        y > height - band -> (y - height + band) / band
        else -> 0f
    }.coerceIn(-1f, 1f)
    return depth * (0.35f + 0.65f * abs(depth))
}

internal fun sourcePosition(input: String, count: Int): Int? =
    input.toIntOrNull()?.takeIf { it in 1..count }?.minus(1)

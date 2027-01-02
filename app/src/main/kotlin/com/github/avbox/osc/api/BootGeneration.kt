package com.github.avbox.osc.api

import java.util.concurrent.atomic.AtomicLong

internal class BootGeneration {

    private val latest = AtomicLong(0)

    fun next(): Long = latest.incrementAndGet()

    fun current(): Long = latest.get()

    fun isLatest(generation: Long): Boolean = generation == current()
}

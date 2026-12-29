package com.github.avbox.desktop

import java.util.concurrent.atomic.AtomicReference



internal object DesktopNodePlay {

    private class Entry(val flag: String, val id: String)

    private val entry = AtomicReference<Entry?>(null)

    fun record(flag: String?, id: String?) {
        val value = id.orEmpty().trim()
        if (value.isEmpty()) return
        entry.set(Entry(flag.orEmpty().trim(), value))
    }

    fun current(): Pair<String, String>? = entry.get()?.let { it.flag to it.id }

    fun clear() {
        entry.set(null)
    }
}

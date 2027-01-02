package com.github.avbox.osc.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsKeysTest {

    @Test
    fun allSettingsKeysStayAtFrozenCount() {
        assertEquals(70, SettingsKeys.ALL.size)
        assertEquals(emptyList<String>(), SettingsKeys.ALL.filter { it.isBlank() })
    }

    @Test
    fun allSettingsKeysAreUnique() {
        assertEquals(SettingsKeys.ALL.size, SettingsKeys.ALL.toSet().size)
    }
}

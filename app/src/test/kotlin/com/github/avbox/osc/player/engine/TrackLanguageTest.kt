package com.github.avbox.osc.player.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackLanguageTest {
    @Test
    fun keepsLanguageIdentityIndependentOfLocalizedNames() {
        assertEquals(TrackLanguage.Mandarin, trackLanguage("cmn-Hans"))
        assertEquals(TrackLanguage.Mandarin, trackLanguage("國語"))
        assertEquals(TrackLanguage.Cantonese, trackLanguage("zh_HK"))
        assertEquals(TrackLanguage.Cantonese, trackLanguage("zh-yue"))
        assertEquals(TrackLanguage.Cantonese, trackLanguage("粵語"))
        assertEquals(TrackLanguage.English, trackLanguage("English 5.1"))
        assertEquals(TrackLanguage.Japanese, trackLanguage("jpn"))
        assertEquals(TrackLanguage.Korean, trackLanguage("韓語"))
        assertEquals(TrackLanguage.Thai, trackLanguage("th-TH"))
        assertNull(trackLanguage("French"))
        assertNull(trackLanguage("TrueHD Atmos"))
        assertNull(trackLanguage(null))
    }
}

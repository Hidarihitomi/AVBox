package com.github.avbox.osc.player.danmu

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmuSourceTextTest {
    private fun parse(text: String, seconds: Int = 0) =
        DanmuParser.parseXml("""<i><d p="$seconds,1,25,16777215">$text</d></i>""")

    @Test
    fun verificationRequiresPlayableComments() = runBlocking {
        fun xml(text: String) = """<i><d p="0,1,25,16777215">$text</d></i>"""
        assertNull(DanmuSourceText.verified("<i/>"))
        assertNull(DanmuSourceText.verified("<html>error</html>"))
        assertNull(DanmuSourceText.verified(xml("暂无弹幕")))
        assertNull(DanmuSourceText.verified(xml("正在加载弹幕")))
        assertEquals(xml("好看"), DanmuSourceText.verified(xml("好看")))
    }

    @Test
    fun oneRealCommentIsAvailableWithoutRetry() {
        val one = parse("好看")
        assertFalse(DanmuSourceText.isPending(one))
        assertFalse(DanmuSourceText.isUnavailable(one))
        assertFalse(DanmuSourceText.isUnavailable(parse("暂无弹幕", 60)))
        assertFalse(DanmuSourceText.isUnavailable(parse("暂无弹幕") + one))
    }

    @Test
    fun separateTransientAndFailedResponses() {
        assertTrue(DanmuSourceText.isPending(parse("正在加载弹幕，请稍候")))
        assertTrue(DanmuSourceText.isPending(parse("弹幕匹配中")))
        assertTrue(DanmuSourceText.isUnavailable(parse("弹幕加载失败")))
        assertTrue(DanmuSourceText.isUnavailable(parse("暂无弹幕")))
        assertFalse(DanmuSourceText.isPending(parse("暂无弹幕")))
    }
}

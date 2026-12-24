package com.github.avbox.osc.util

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryHelperTest {

    @Test
    fun thirdOptionIsUnlimited() {
        assertEquals(30, HistoryHelper.getHisNum(0))
        assertEquals(50, HistoryHelper.getHisNum(1))
        assertEquals(Int.MAX_VALUE, HistoryHelper.getHisNum(2))
    }

    @Test
    fun invalidIndexKeepsFirstOptionFallback() {
        assertEquals(30, HistoryHelper.getHisNum(-1))
        assertEquals(30, HistoryHelper.getHisNum(3))
    }
}

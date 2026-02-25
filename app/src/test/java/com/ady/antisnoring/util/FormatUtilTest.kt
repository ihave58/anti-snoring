package com.ady.antisnoring.util

import org.junit.Assert.*
import org.junit.Test

class FormatUtilTest {

    @Test
    fun `zero milliseconds formats as 00_00`() {
        assertEquals("00:00", FormatUtil.formatDuration(0))
    }

    @Test
    fun `59 seconds formats correctly`() {
        assertEquals("00:59", FormatUtil.formatDuration(59_000))
    }

    @Test
    fun `exactly one minute formats as 01_00`() {
        assertEquals("01:00", FormatUtil.formatDuration(60_000))
    }

    @Test
    fun `90 seconds formats as 01_30`() {
        assertEquals("01:30", FormatUtil.formatDuration(90_000))
    }

    @Test
    fun `large duration formats correctly`() {
        // 3661 seconds = 61 min 1 sec
        assertEquals("61:01", FormatUtil.formatDuration(3_661_000))
    }

    @Test
    fun `negative duration returns 00_00`() {
        assertEquals("00:00", FormatUtil.formatDuration(-1000))
    }

    @Test
    fun `fractional seconds are truncated not rounded`() {
        // 1999 ms = 1 second (truncated)
        assertEquals("00:01", FormatUtil.formatDuration(1999))
    }

    @Test
    fun `formatDate returns non-empty string for valid epoch`() {
        val result = FormatUtil.formatDate(1_700_000_000_000L)
        assertTrue(result.isNotEmpty())
    }
}

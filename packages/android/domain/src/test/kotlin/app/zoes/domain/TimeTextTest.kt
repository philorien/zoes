package app.zoes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeTextTest {
    @Test
    fun `the launch clock reads minutes and padded seconds, and a step's time tenths of a second under a minute`() {
        assertEquals("0:00", TimeText.stopwatch(-3))
        assertEquals("0:09", TimeText.stopwatch(9))
        assertEquals("12:30", TimeText.stopwatch(750))
        assertEquals("0.4s", TimeText.took(0.44))
        assertEquals("59.9s", TimeText.took(59.9))
        assertEquals("rounds before it picks the form", "1:00", TimeText.took(59.96))
        assertEquals("1:15", TimeText.took(75.0))
    }

    @Test
    fun `ago reads now, minutes, hours, yesterday, then days, and nothing for no time`() {
        val now = 10 * 86_400_000L
        assertEquals("", TimeText.ago(0, now))
        assertEquals("now", TimeText.ago(now + 5_000, now))
        assertEquals("12m", TimeText.ago(now - 12 * 60_000, now))
        assertEquals("3h", TimeText.ago(now - 3 * 3_600_000, now))
        assertEquals("yesterday", TimeText.ago(now - 30 * 3_600_000, now))
        assertEquals("4d", TimeText.ago(now - 4 * 86_400_000, now))
    }
}

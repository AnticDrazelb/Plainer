package app.plainer

import app.plainer.ui.home.formatDuration
import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatTest {

    @Test
    fun `seconds are zero padded`() {
        assertEquals("3:07", formatDuration(187_000L))
    }

    @Test
    fun `hours appear only for long tracks`() {
        assertEquals("1:02:03", formatDuration(3_723_000L))
    }

    @Test
    fun `unknown and negative durations read as zero`() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:00", formatDuration(-1L))
    }
}

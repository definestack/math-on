package com.mathtugofwar.app.ui.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerInputBufferTest {
    @Test
    fun `digits accumulate, backspace removes last, clear empties`() {
        val buffer = AnswerInputBuffer()
        buffer.digit(1); buffer.digit(2)
        assertEquals("12", buffer.text.value)
        assertEquals(12, buffer.currentValue())
        buffer.backspace()
        assertEquals("1", buffer.text.value)
        buffer.clear()
        assertEquals("", buffer.text.value)
        assertNull(buffer.currentValue())
    }

    @Test
    fun `buffer caps at a reasonable max length so huge inputs cannot overflow`() {
        val buffer = AnswerInputBuffer()
        repeat(10) { buffer.digit(9) }
        assertTrue(buffer.text.value.length <= 5)
    }
}

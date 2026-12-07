package com.example.reb

import com.example.reb.util.PillFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PillFormatterTest {

    @Test
    fun parse_acceptsZeroAndDecimals() {
        assertEquals(0.0, PillFormatter.parse("0")!!, 0.001)
        assertEquals(0.0, PillFormatter.parse("0.0")!!, 0.001)
        assertEquals(1.5, PillFormatter.parse("1.5")!!, 0.001)
        assertEquals(1.5, PillFormatter.parse("1,5")!!, 0.001)
    }

    @Test
    fun parse_acceptsFractionsAndSpanishPhrases() {
        assertEquals(0.25, PillFormatter.parse("1/4")!!, 0.001)
        assertEquals(0.5, PillFormatter.parse("1/2")!!, 0.001)
        assertEquals(0.75, PillFormatter.parse("3/4")!!, 0.001)
        assertEquals(1.5, PillFormatter.parse("1½")!!, 0.001)
        assertEquals(1.5, PillFormatter.parse("1 1/2")!!, 0.001)
        assertEquals(0.5, PillFormatter.parse("media")!!, 0.001)
    }

    @Test
    fun parse_rejectsInvalidInputs() {
        assertNull(PillFormatter.parse(""))
        assertNull(PillFormatter.parse("   "))
        assertNull(PillFormatter.parse("-1"))
        assertNull(PillFormatter.parse("192.168.1.1"))
        assertNull(PillFormatter.parse("abc"))
        assertNull(PillFormatter.parse("1/0"))
    }

    @Test
    fun format_and_formatCompact_produceExpectedStrings() {
        assertEquals("0", PillFormatter.format(0.0))
        assertEquals("1/4", PillFormatter.format(0.25))
        assertEquals("1/2", PillFormatter.format(0.5))
        assertEquals("3/4", PillFormatter.format(0.75))
        assertEquals("1", PillFormatter.format(1.0))
        assertEquals("1½", PillFormatter.format(1.5))

        assertEquals("0", PillFormatter.formatCompact(0.0))
        assertEquals("¼", PillFormatter.formatCompact(0.25))
        assertEquals("½", PillFormatter.formatCompact(0.5))
        assertEquals("¾", PillFormatter.formatCompact(0.75))
        assertEquals("1½", PillFormatter.formatCompact(1.5))
    }
}

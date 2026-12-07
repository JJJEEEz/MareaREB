package com.example.reb

import com.example.reb.data.local.converter.Converters
import com.example.reb.data.local.entity.MoodLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun toMoodLevel_handlesValidAndInvalidValues() {
        assertEquals(MoodLevel.MANIA_LEVE, converters.toMoodLevel("MANIA_LEVE"))
        assertEquals(MoodLevel.ESTABLE, converters.toMoodLevel("UNKNOWN_VALUE"))
        assertEquals(MoodLevel.ESTABLE, converters.toMoodLevel(""))
    }

    @Test
    fun toStringList_handlesValidBlankAndMalformedJson() {
        assertEquals(listOf("a", "b"), converters.toStringList("""["a","b"]"""))
        assertEquals(emptyList<String>(), converters.toStringList(null))
        assertEquals(emptyList<String>(), converters.toStringList("   "))
        assertEquals(emptyList<String>(), converters.toStringList("{not-valid-json"))
    }
}

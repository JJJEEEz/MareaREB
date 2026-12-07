package com.example.reb

import com.example.reb.util.IdGenerator
import org.junit.Assert.assertTrue
import org.junit.Test

class IdGeneratorTest {

    @Test
    fun nextId_generatesPositiveStrictlyIncreasingIdsWithinJsSafeInt() {
        val maxJsSafeInt = 9_007_199_254_740_991L
        val generated = mutableSetOf<Long>()
        var previous = 0L

        repeat(2000) {
            val id = IdGenerator.nextId()
            assertTrue("ID must be positive: $id", id > 0L)
            assertTrue("ID must be strictly increasing ($id > $previous)", id > previous)
            assertTrue("ID must fit within JS MAX_SAFE_INTEGER: $id", id <= maxJsSafeInt)
            assertTrue("ID must be unique: $id", generated.add(id))
            previous = id
        }
    }
}

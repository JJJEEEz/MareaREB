package com.example.reb.util

import kotlin.random.Random

object IdGenerator {
    private var lastId: Long = 0L

    /**
     * Generates a positive, monotonic, globally collision-resistant Long ID
     * well below JS Number.MAX_SAFE_INTEGER (2^53 - 1) so it works cleanly in
     * SQLite INTEGER, Postgres BIGINT, and Supabase Table Editor.
     */
    @Synchronized
    fun nextId(): Long {
        val candidate = System.currentTimeMillis() * 1000L + Random.nextInt(0, 1000)
        val id = if (candidate > lastId) candidate else lastId + 1L
        lastId = id
        return id
    }
}

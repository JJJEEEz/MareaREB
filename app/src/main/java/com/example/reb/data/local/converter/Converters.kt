package com.example.reb.data.local.converter

import androidx.room.TypeConverter
import com.example.reb.data.local.entity.MoodLevel
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {

    // --- MoodLevel Converter ---
    @TypeConverter
    fun fromMoodLevel(value: MoodLevel): String {
        return value.name
    }

    @TypeConverter
    fun toMoodLevel(value: String): MoodLevel {
        return MoodLevel.valueOf(value)
    }

    // --- List<String> Converter ---
    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        return if (value == null) "[]" else Json.encodeToString(value)
    }

    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        return if (value.isNullOrBlank()) emptyList() else Json.decodeFromString(value)
    }
}

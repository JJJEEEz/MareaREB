package com.example.reb.util

import java.util.Locale
import kotlin.math.round

object PillFormatter {

    /**
     * Formats a double pill amount into a clean, human-readable fraction string.
     * Examples:
     * 0.0 -> "0"
     * 0.25 -> "1/4"
     * 0.5 -> "1/2"
     * 0.75 -> "3/4"
     * 1.0 -> "1"
     * 1.25 -> "1¼"
     * 1.5 -> "1½"
     * 2.0 -> "2"
     */
    fun format(amount: Double): String {
        if (amount <= 0.0) return "0"
        val intPart = amount.toInt()
        val fracPart = round((amount - intPart) * 100.0) / 100.0

        val fracChar = when {
            fracPart in 0.23..0.27 -> "¼"
            fracPart in 0.31..0.35 -> "⅓"
            fracPart in 0.48..0.52 -> "½"
            fracPart in 0.64..0.68 -> "⅔"
            fracPart in 0.73..0.77 -> "¾"
            fracPart >= 0.98 -> return (intPart + 1).toString()
            fracPart <= 0.02 -> ""
            else -> {
                String.format(Locale.US, "%.2f", fracPart).trimEnd('0').trimEnd('.')
            }
        }

        return when {
            intPart > 0 && fracChar.isNotEmpty() -> {
                if (fracChar in listOf("¼", "⅓", "½", "⅔", "¾")) "$intPart$fracChar"
                else "$intPart $fracChar"
            }
            intPart > 0 -> intPart.toString()
            fracChar.isNotEmpty() -> {
                when (fracChar) {
                    "¼" -> "1/4"
                    "½" -> "1/2"
                    "¾" -> "3/4"
                    "⅓" -> "1/3"
                    "⅔" -> "2/3"
                    else -> fracChar
                }
            }
            else -> "0"
        }
    }

    /**
     * Formats into compact vulgar fraction symbols for tight spaces like PDF table cells and widgets.
     * Examples:
     * 0.25 -> "¼"
     * 0.5 -> "½"
     * 0.75 -> "¾"
     * 1.5 -> "1½"
     * 1.25 -> "1¼"
     */
    fun formatCompact(amount: Double): String {
        if (amount <= 0.0) return "0"
        val intPart = amount.toInt()
        val fracPart = round((amount - intPart) * 100.0) / 100.0

        val fracChar = when {
            fracPart in 0.23..0.27 -> "¼"
            fracPart in 0.31..0.35 -> "⅓"
            fracPart in 0.48..0.52 -> "½"
            fracPart in 0.64..0.68 -> "⅔"
            fracPart in 0.73..0.77 -> "¾"
            fracPart >= 0.98 -> return (intPart + 1).toString()
            fracPart <= 0.02 -> ""
            else -> {
                String.format(Locale.US, "%.1f", fracPart).trimEnd('0').trimEnd('.')
            }
        }

        return when {
            intPart > 0 && fracChar.isNotEmpty() -> "$intPart$fracChar"
            intPart > 0 -> intPart.toString()
            fracChar.isNotEmpty() -> fracChar
            else -> "0"
        }
    }

    /**
     * Parses a string input (e.g. "1/4", "1/2", "0.5", "1.5", "1 1/2", "1½", "2", "media", "1 y media") into a Double.
     * Returns null for invalid inputs (like IP addresses "192.168.1.1", negative numbers, or out of range).
     */
    fun parse(input: String): Double? {
        var trimmed = input.trim().lowercase(Locale.ROOT).replace(',', '.')
        if (trimmed.isEmpty()) return null

        trimmed = trimmed
            .replace("y media", "+ 0.5")
            .replace("y medio", "+ 0.5")
            .replace("y 1/2", "+ 0.5")
            .replace("media", "0.5")
            .replace("medio", "0.5")
            .replace("un cuarto", "0.25")

        var unicodeFrac = 0.0
        if (trimmed.contains('¼')) { unicodeFrac += 0.25; trimmed = trimmed.replace("¼", "") }
        if (trimmed.contains('½')) { unicodeFrac += 0.5; trimmed = trimmed.replace("½", "") }
        if (trimmed.contains('¾')) { unicodeFrac += 0.75; trimmed = trimmed.replace("¾", "") }
        if (trimmed.contains('⅓')) { unicodeFrac += 0.33; trimmed = trimmed.replace("⅓", "") }
        if (trimmed.contains('⅔')) { unicodeFrac += 0.67; trimmed = trimmed.replace("⅔", "") }

        trimmed = trimmed.replace("+", " ").trim()

        if (unicodeFrac > 0.0) {
            val base = if (trimmed.isEmpty()) 0.0 else trimmed.toDoubleOrNull()
            if (base != null) {
                val res = round((base + unicodeFrac) * 100.0) / 100.0
                return if (res in 0.05..50.0) res else null
            }
        }

        // Standard decimal (single dot, no slashes, no IP addresses)
        if (trimmed.count { it == '.' } <= 1 && !trimmed.contains('/')) {
            trimmed.toDoubleOrNull()?.let {
                if (it == 0.0 || it in 0.05..50.0) return round(it * 100.0) / 100.0
            }
        }

        // Mixed fraction: e.g. "1 1/2" or "1 1/4"
        if (trimmed.contains(' ') && trimmed.contains('/')) {
            val mainParts = trimmed.split(Regex("\\s+"))
            if (mainParts.size == 2) {
                val whole = mainParts[0].trim().toDoubleOrNull()
                val fracParts = mainParts[1].trim().split('/')
                if (whole != null && fracParts.size == 2) {
                    val num = fracParts[0].trim().toDoubleOrNull()
                    val den = fracParts[1].trim().toDoubleOrNull()
                    if (num != null && den != null && den > 0.0) {
                        val res = round((whole + (num / den)) * 100.0) / 100.0
                        return if (res in 0.05..50.0) res else null
                    }
                }
            }
        }

        // Simple fraction: e.g. "1/2", "1/4", "3/4"
        if (trimmed.contains('/')) {
            val parts = trimmed.split('/')
            if (parts.size == 2) {
                val num = parts[0].trim().toDoubleOrNull()
                val den = parts[1].trim().toDoubleOrNull()
                if (num != null && den != null && den > 0.0) {
                    val res = round((num / den) * 100.0) / 100.0
                    return if (res in 0.05..50.0) res else null
                }
            }
        }

        return null
    }
}

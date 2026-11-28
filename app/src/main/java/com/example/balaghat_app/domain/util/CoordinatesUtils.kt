package com.example.balaghat_app.domain.util

import java.util.Locale

/**
 * Formatting and validation utilities for geographic GPS coordinates.
 */
object CoordinatesUtils {

    fun format(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.5f, %.5f", latitude, longitude)

    fun isValidLatitude(latitude: Double): Boolean =
        latitude.isFinite() && latitude in -90.0..90.0

    fun isValidLongitude(longitude: Double): Boolean =
        longitude.isFinite() && longitude in -180.0..180.0

    fun parseNumber(raw: String): Double? =
        normalizeDigits(raw)
            .trim()
            .replace('٫', '.')
            .toDoubleOrNull()

    fun parsePair(raw: String): Pair<Double, Double>? {
        val normalized = normalizeDigits(raw)
            .replace('،', ',')
            .replace(';', ',')
            .replace('٫', '.')
            .trim()
        if (normalized.isEmpty()) return null
        val parts = normalized.split(Regex("[,\\s]+"))
            .filter { it.isNotBlank() }
        if (parts.size != 2) return null
        val lat = parts[0].toDoubleOrNull() ?: return null
        val lon = parts[1].toDoubleOrNull() ?: return null
        if (!isValidLatitude(lat) || !isValidLongitude(lon)) return null
        return lat to lon
    }

    private fun normalizeDigits(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                else -> append(ch)
            }
        }
    }
}

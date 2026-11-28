package com.example.balaghat_app.domain.util

import java.util.Locale
import kotlin.math.abs

enum class CoordinateFormatKind {
    LINK,
    DMS,
    DDM,
    DD
}

data class ExtractedCoordinate(
    val latitude: Double,
    val longitude: Double,
    val rawText: String,
    val formatKind: CoordinateFormatKind
)

/**
 * Formatting, validation, multi-format parsing (DD, DMS, DDM, and Geo/Map URLs),
 * and high-precision coordinate extraction from free-form report text.
 */
object CoordinatesUtils {

    private val LINK_PATTERNS = listOf(
        Regex("""geo:([-+]?\d+(?:\.\d+)?)\s*,\s*([-+]?\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE),
        Regex(
            """https?://(?:www\.|maps\.)?(?:google\.[^\s/]+/maps|maps\.google\.[^\s/]+)[^\s]*?(?:@|[?&](?:q|ll|center|destination|query)=)([-+]?\d+(?:\.\d+)?)\s*,\s*([-+]?\d+(?:\.\d+)?)""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """https?://(?:www\.)?openstreetmap\.org[^\s]*?[?&]mlat=([-+]?\d+(?:\.\d+)?)&(?:amp;)?mlon=([-+]?\d+(?:\.\d+)?)""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """https?://(?:www\.)?openstreetmap\.org[^\s]*?#map=\d+/([-+]?\d+(?:\.\d+)?)/([-+]?\d+(?:\.\d+)?)""",
            RegexOption.IGNORE_CASE
        )
    )

    // DMS: e.g. 24°42'49.0"N 46°40'31.1"E  or  N 24° 42' 49" E 46° 40' 31"
    private const val HEMI_LAT_TOKEN = """(?:[NS]|شمالا|شمال|ش|جنوبا|جنوب|ج)"""
    private const val HEMI_LON_TOKEN = """(?:[EW]|شرقا|شرق|ق|غربا|غرب|غ)"""
    private const val HEMI_ANY_TOKEN = """(?:[NSEW]|شمالا|شمال|ش|جنوبا|جنوب|ج|شرقا|شرق|ق|غربا|غرب|غ)"""

    private val DMS_PART =
        """(?:($HEMI_ANY_TOKEN)\s*)?(\d{1,3})\s*[°]\s*(\d{1,2})\s*['′]\s*(\d{1,2}(?:\.\d+)?)\s*(?:"|″|'')?\s*($HEMI_ANY_TOKEN)?"""
    private val DMS_PAIR_REGEX = Regex(
        """$DMS_PART(?:\s*[,،;/\s]\s*)$DMS_PART""",
        RegexOption.IGNORE_CASE
    )

    // DDM: e.g. 24°42.816'N 46°40.518'E  or  N24 42.816 E46 40.518
    private val DDM_DEG_PART =
        """(?:($HEMI_ANY_TOKEN)\s*)?(\d{1,3})\s*[°]\s*(\d{1,2}(?:\.\d+)?)\s*['′]?\s*($HEMI_ANY_TOKEN)?"""
    private val DDM_SPACE_PART =
        """($HEMI_ANY_TOKEN)\s*(\d{1,3})\s+(\d{1,2}(?:\.\d+)?)\s*['′]?"""
    private val DDM_SPACE_TRAILING_PART =
        """(\d{1,3})\s+(\d{1,2}(?:\.\d+)?)\s*['′]?\s*($HEMI_ANY_TOKEN)"""

    private val DDM_DEG_PAIR_REGEX = Regex(
        """$DDM_DEG_PART(?:\s*[,،;/\s]\s*)$DDM_DEG_PART""",
        RegexOption.IGNORE_CASE
    )
    private val DDM_SPACE_PAIR_REGEX = Regex(
        """(?:$DDM_SPACE_PART\s*[,،;/\s]\s*$DDM_SPACE_PART)|(?:$DDM_SPACE_TRAILING_PART\s*[,،;/\s]\s*$DDM_SPACE_TRAILING_PART)""",
        RegexOption.IGNORE_CASE
    )

    // DD with degree or hemisphere markers: e.g. 24.7136° N, 46.6753° E  or  N 24.7136, E 46.6753
    private val DD_ANNOTATED_PART =
        """(?:($HEMI_ANY_TOKEN)\s*)?([-+]?\d{1,3}(?:\.\d+)?)\s*°?\s*($HEMI_ANY_TOKEN)?"""
    private val DD_ANNOTATED_PAIR_REGEX = Regex(
        """$DD_ANNOTATED_PART\s*[,،;\s]\s*$DD_ANNOTATED_PART""",
        RegexOption.IGNORE_CASE
    )

    // Bare DD in free text: requires >= 3 decimal digits on both numbers to avoid false positives (dates, prices, etc.)
    private val DD_BARE_PAIR_REGEX = Regex(
        """(?<![\d./-])([-+]?\d{1,3}\.\d{3,})\s*[,،;\s]\s*([-+]?\d{1,3}\.\d{3,})(?![\d./])"""
    )

    fun format(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.5f, %.5f", latitude, longitude)

    fun isValidLatitude(latitude: Double): Boolean =
        latitude.isFinite() && latitude in -90.0..90.0

    fun isValidLongitude(longitude: Double): Boolean =
        longitude.isFinite() && longitude in -180.0..180.0

    fun isNearEqual(latA: Double, lonA: Double, latB: Double, lonB: Double): Boolean =
        abs(latA - latB) < 0.00001 && abs(lonA - lonB) < 0.00001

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
        if (parts.size == 2) {
            val lat = parts[0].toDoubleOrNull()
            val lon = parts[1].toDoubleOrNull()
            if (lat != null && lon != null && isValidLatitude(lat) && isValidLongitude(lon)) {
                return lat to lon
            }
        }
        val extracted = extractFromText(raw)
        return extracted.singleOrNull()?.let { it.latitude to it.longitude }
    }

    /**
     * Extracts unique valid geographic coordinates from free-form text across the 4 major formats:
     * Direct location links, DMS, DDM, and Decimal Degrees (DD).
     */
    fun extractFromText(rawText: String): List<ExtractedCoordinate> {
        if (rawText.isBlank()) return emptyList()
        val normalized = normalizeInputForExtraction(rawText)
        val occupiedRanges = mutableListOf<IntRange>()
        val results = mutableListOf<ExtractedCoordinate>()

        fun overlapsOccupied(range: IntRange): Boolean =
            occupiedRanges.any { existing -> range.first <= existing.last && range.last >= existing.first }

        fun addCandidate(range: IntRange, lat: Double, lon: Double, kind: CoordinateFormatKind) {
            if (!isValidLatitude(lat) || !isValidLongitude(lon)) return
            val duplicate = results.any { isNearEqual(it.latitude, it.longitude, lat, lon) }
            occupiedRanges.add(range)
            if (!duplicate) {
                val snippet = rawText.substring(
                    range.first.coerceIn(0, rawText.length),
                    (range.last + 1).coerceIn(0, rawText.length)
                ).trim()
                results.add(
                    ExtractedCoordinate(
                        latitude = lat,
                        longitude = lon,
                        rawText = snippet,
                        formatKind = kind
                    )
                )
            }
        }

        // 1. Direct geo / maps URLs
        LINK_PATTERNS.forEach { regex ->
            regex.findAll(normalized).forEach { match ->
                if (overlapsOccupied(match.range)) return@forEach
                val lat = match.groupValues.getOrNull(1)?.toDoubleOrNull() ?: return@forEach
                val lon = match.groupValues.getOrNull(2)?.toDoubleOrNull() ?: return@forEach
                addCandidate(match.range, lat, lon, CoordinateFormatKind.LINK)
            }
        }

        // 2. DMS (Degrees Minutes Seconds)
        DMS_PAIR_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val parsed = parseDmsPairMatch(match) ?: return@forEach
            addCandidate(match.range, parsed.first, parsed.second, CoordinateFormatKind.DMS)
        }

        // 3. DDM (Degrees Decimal Minutes)
        DDM_DEG_PAIR_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val parsed = parseDdmDegPairMatch(match) ?: return@forEach
            addCandidate(match.range, parsed.first, parsed.second, CoordinateFormatKind.DDM)
        }
        DDM_SPACE_PAIR_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val parsed = parseDdmSpacePairMatch(match) ?: return@forEach
            addCandidate(match.range, parsed.first, parsed.second, CoordinateFormatKind.DDM)
        }

        // 4a. Annotated DD (with hemisphere or degree symbol)
        DD_ANNOTATED_PAIR_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val rawSlice = match.value
            val hasAnnotation = rawSlice.contains('°') ||
                Regex(HEMI_ANY_TOKEN, RegexOption.IGNORE_CASE).containsMatchIn(rawSlice)
            if (!hasAnnotation) return@forEach
            val parsed = parseAnnotatedDdMatch(match) ?: return@forEach
            addCandidate(match.range, parsed.first, parsed.second, CoordinateFormatKind.DD)
        }

        // 4b. Bare DD (requires >= 3 decimal digits on both parts)
        DD_BARE_PAIR_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val lat = match.groupValues[1].toDoubleOrNull() ?: return@forEach
            val lon = match.groupValues[2].toDoubleOrNull() ?: return@forEach
            if (lat == 0.0 && lon == 0.0) return@forEach
            addCandidate(match.range, lat, lon, CoordinateFormatKind.DD)
        }

        return results
    }

    private fun parseDmsPairMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val hemi1 = g[1].ifBlank { g[5] }
        val deg1 = g[2].toIntOrNull() ?: return null
        val min1 = g[3].toIntOrNull() ?: return null
        val sec1 = g[4].toDoubleOrNull() ?: return null

        val hemi2 = g[6].ifBlank { g[10] }
        val deg2 = g[7].toIntOrNull() ?: return null
        val min2 = g[8].toIntOrNull() ?: return null
        val sec2 = g[9].toDoubleOrNull() ?: return null

        if (min1 !in 0..59 || sec1 < 0.0 || sec1 >= 60.0) return null
        if (min2 !in 0..59 || sec2 < 0.0 || sec2 >= 60.0) return null

        val v1 = deg1 + (min1 / 60.0) + (sec1 / 3600.0)
        val v2 = deg2 + (min2 / 60.0) + (sec2 / 3600.0)
        return resolveHemispherePair(v1, hemi1, v2, hemi2)
    }

    private fun parseDdmDegPairMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val hemi1 = g[1].ifBlank { g[4] }
        val deg1 = g[2].toIntOrNull() ?: return null
        val min1 = g[3].toDoubleOrNull() ?: return null

        val hemi2 = g[5].ifBlank { g[8] }
        val deg2 = g[6].toIntOrNull() ?: return null
        val min2 = g[7].toDoubleOrNull() ?: return null

        if (min1 < 0.0 || min1 >= 60.0 || min2 < 0.0 || min2 >= 60.0) return null
        val v1 = deg1 + (min1 / 60.0)
        val v2 = deg2 + (min2 / 60.0)
        return resolveHemispherePair(v1, hemi1, v2, hemi2)
    }

    private fun parseDdmSpacePairMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val hemi1: String
        val deg1Str: String
        val min1Str: String
        val hemi2: String
        val deg2Str: String
        val min2Str: String
        if (g[1].isNotBlank()) {
            hemi1 = g[1]
            deg1Str = g[2]
            min1Str = g[3]
            hemi2 = g[4]
            deg2Str = g[5]
            min2Str = g[6]
        } else {
            hemi1 = g[9]
            deg1Str = g[7]
            min1Str = g[8]
            hemi2 = g[12]
            deg2Str = g[10]
            min2Str = g[11]
        }
        val deg1 = deg1Str.toIntOrNull() ?: return null
        val min1 = min1Str.toDoubleOrNull() ?: return null
        val deg2 = deg2Str.toIntOrNull() ?: return null
        val min2 = min2Str.toDoubleOrNull() ?: return null
        if (min1 < 0.0 || min1 >= 60.0 || min2 < 0.0 || min2 >= 60.0) return null
        val v1 = deg1 + (min1 / 60.0)
        val v2 = deg2 + (min2 / 60.0)
        return resolveHemispherePair(v1, hemi1, v2, hemi2)
    }

    private fun parseAnnotatedDdMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val hemi1 = g[1].ifBlank { g[3] }
        val v1 = g[2].toDoubleOrNull() ?: return null
        val hemi2 = g[4].ifBlank { g[6] }
        val v2 = g[5].toDoubleOrNull() ?: return null
        return resolveHemispherePair(v1, hemi1, v2, hemi2)
    }

    private fun resolveHemispherePair(
        rawVal1: Double,
        hemi1: String,
        rawVal2: Double,
        hemi2: String
    ): Pair<Double, Double>? {
        val kind1 = classifyHemi(hemi1)
        val kind2 = classifyHemi(hemi2)

        val signed1 = applyHemiSign(rawVal1, hemi1)
        val signed2 = applyHemiSign(rawVal2, hemi2)

        val (lat, lon) = when {
            kind1 == HemiAxis.LON && kind2 == HemiAxis.LAT -> signed2 to signed1
            kind1 == HemiAxis.LAT && kind2 == HemiAxis.LAT -> return null
            kind1 == HemiAxis.LON && kind2 == HemiAxis.LON -> return null
            else -> signed1 to signed2
        }
        if (!isValidLatitude(lat) || !isValidLongitude(lon)) return null
        return lat to lon
    }

    private enum class HemiAxis { LAT, LON, UNKNOWN }

    private fun classifyHemi(token: String): HemiAxis {
        return when (token.trim().uppercase(Locale.US)) {
            "N", "S", "ش", "شمال", "شمالا", "ج", "جنوب", "جنوبا" -> HemiAxis.LAT
            "E", "W", "ق", "شرق", "شرقا", "غ", "غرب", "غربا" -> HemiAxis.LON
            else -> HemiAxis.UNKNOWN
        }
    }

    private fun applyHemiSign(value: Double, hemi: String): Double {
        val isNegativeHemi = when (hemi.trim().uppercase(Locale.US)) {
            "S", "W", "ج", "جنوب", "جنوبا", "غ", "غرب", "غربا" -> true
            else -> false
        }
        return if (isNegativeHemi) -abs(value) else value
    }

    private fun normalizeInputForExtraction(input: String): String {
        val normalizedDigits = normalizeDigits(input)
        return buildString(normalizedDigits.length) {
            for (ch in normalizedDigits) {
                when (ch) {
                    '٫' -> append('.')
                    'º', '˚' -> append('°')
                    '’', '‘', 'ʼ' -> append('\'')
                    '”', '“' -> append('"')
                    else -> append(ch)
                }
            }
        }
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

package com.example.balaghat_app.domain.util

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

enum class CoordinateFormatKind {
    LINK,
    DMS,
    DDM,
    DD,
    UTM,
    MGRS;

    fun shortBadge(): String = when (this) {
        DD -> "DD"
        DDM -> "DDM"
        DMS -> "DMS"
        UTM -> "UTM"
        MGRS -> "MGRS"
        LINK -> "LINK"
    }

    companion object {
        fun fromRaw(raw: String?): CoordinateFormatKind =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: DD
    }
}

data class ExtractedCoordinate(
    val latitude: Double,
    val longitude: Double,
    val rawText: String,
    val formatKind: CoordinateFormatKind
)

data class DdmParts(
    val degrees: Int,
    val minutes: Double,
    val hemisphere: Char
)

data class DmsParts(
    val degrees: Int,
    val minutes: Int,
    val seconds: Double,
    val hemisphere: Char
)

/**
 * Formatting, validation, multi-format parsing (DD, DDM, DMS, UTM, MGRS, and Geo/Map URLs),
 * and high-precision coordinate extraction from free-form report text.
 */
object CoordinatesUtils {

    private val LINK_PATTERNS = listOf(
        Regex("""geo:([-+]?\d+(?:\.\d+)?)\s*,\s*([-+]?\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE),
        Regex(
            """https?://(?:www\.|maps\.)?(?:google\.[^\s/]+/maps|maps\.google\.[^\s/]+)[^\s]*?(?:@|[?&](?:q|ll|center|destination|query)=)([-+]?\d+(?:\.\d+)?)(?:\s*,\s*|%2C)([-+]?\d+(?:\.\d+)?)""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """https?://(?:www\.|maps\.)?(?:google\.[^\s/]+/maps|maps\.google\.[^\s/]+)[^\s]*?!3d([-+]?\d+(?:\.\d+)?)!4d([-+]?\d+(?:\.\d+)?)""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """https?://maps\.apple\.com[^\s]*?[?&](?:ll|q|sll)=([-+]?\d+(?:\.\d+)?)(?:\s*,\s*|%2C)([-+]?\d+(?:\.\d+)?)""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """https?://(?:www\.)?waze\.com[^\s]*?[?&]ll=([-+]?\d+(?:\.\d+)?)(?:\s*,\s*|%2C)([-+]?\d+(?:\.\d+)?)""",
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

    private const val SAME_LINE_SEP = """[ \t]*[,،;/][ \t]*|[ \t]+"""
    private const val CROSS_LINE_SEP = """[ \t]*[,،;/]?[ \t]*\r?\n[ \t]*"""
    private const val MGRS_SAME_LINE_SEP = """[ \t,،;/\-]+"""
    private const val MGRS_CROSS_LINE_SEP = """[ \t]*[,،;/\-]?[ \t]*\r?\n[ \t]*"""

    private fun dualLinePairRegexes(
        sameLineSep: String = SAME_LINE_SEP,
        crossLineSep: String = CROSS_LINE_SEP,
        build: (sep: String) -> String
    ): Pair<Regex, Regex> =
        Regex(build(sameLineSep), RegexOption.IGNORE_CASE) to
            Regex(build(crossLineSep), RegexOption.IGNORE_CASE)

    // MGRS: e.g. 38P MA 02045 06556 | 38PMA0204506556 | 38P-MA-02045-0655 | 38P MA 02045\n06556
    private val MGRS_SPLIT_PAIR = dualLinePairRegexes(MGRS_SAME_LINE_SEP, MGRS_CROSS_LINE_SEP) { sep ->
        """(?<![A-Za-z0-9])(\d{1,2})[ \t\-]*([C-HJ-NP-X])[ \t\-]*([A-HJ-NP-Z]{2})[ \t\-,،/]*(\d{1,5})($sep)(\d{1,5})(?![A-Za-z0-9])"""
    }
    private val MGRS_COMPACT_REGEX = Regex(
        """(?<![A-Za-z0-9])(\d{1,2})[ \t\-]*([C-HJ-NP-X])[ \t\-]*([A-HJ-NP-Z]{2})[ \t\-]*(\d{2}|\d{4}|\d{6}|\d{8}|\d{10})(?![A-Za-z0-9])""",
        RegexOption.IGNORE_CASE
    )

    // UTM: e.g. 38 P 402045 1506556 | 38P402045 1506556 | 38P 402045.96\n1506556.96 | 38P 402045mE 1506556mN
    private val UTM_PAIR = dualLinePairRegexes { sep ->
        """(?<![A-Za-z0-9])(\d{1,2})[ \t]*([C-HJ-NP-X])[ \t\-]*(?:(?:E|mE|ق|شرق)[ \t]*:?[ \t]*)?(\d{6,7}(?:\.\d+)?)[ \t]*(?:m?E|ق|شرق)?(?:$sep)(?:(?:N|mN|ش|شمال)[ \t]*:?[ \t]*)?(\d{5,8}(?:\.\d+)?)[ \t]*(?:m?N|ش|شمال)?(?![A-Za-z0-9])"""
    }

    private const val HEMI_CORE_TOKEN =
        """(?:شمالاً|شمالا|شمال|جنوباً|جنوبا|جنوب|شرقاً|شرقا|شرق|غرباً|غربا|غرب|[NSEW]|ش|ج|ق|غ)"""
    private const val HEMI_BOUNDED = """(?<!\p{L})($HEMI_CORE_TOKEN)(?!\p{L})"""
    private val HEMI_BOUNDED_REGEX = Regex(HEMI_BOUNDED, RegexOption.IGNORE_CASE)

    // DMS with degree/minute symbols: 1-line or 2-line
    private val DMS_PART =
        """(?:$HEMI_BOUNDED[ \t]*)?(?<![\d.])(\d{1,3})[ \t]*[°][ \t]*(\d{1,2})[ \t]*['′][ \t]*(\d{1,2}(?:\.\d+)?)[ \t]*(?:"|″|'')?(?:[ \t]*$HEMI_BOUNDED)?"""
    private val DMS_PAIR = dualLinePairRegexes { sep ->
        """$DMS_PART(?:$sep)$DMS_PART"""
    }

    // Space-separated DMS without degree/minute symbols: 1-line or 2-line
    private val DMS_SPACE_PART =
        """(?:$HEMI_BOUNDED[ \t]*)?(?<![\d.])(\d{1,3})[ \t]+(\d{1,2})[ \t]+(\d{1,2}(?:\.\d+)?)(?![\d.])(?:[ \t]*$HEMI_BOUNDED)?"""
    private val DMS_SPACE_PAIR = dualLinePairRegexes { sep ->
        """$DMS_SPACE_PART($sep)$DMS_SPACE_PART"""
    }

    // Compact DMS (DDMMSS.ss / DDDMMSS.ss): 1-line or 2-line (e.g. 133112.73\n435955.33)
    private val DMS_COMPACT_PART =
        """(?:$HEMI_BOUNDED[ \t]*)?(?<![\d.])(\d{6,7}(?:\.\d+)?)(?![\d.])(?:[ \t]*$HEMI_BOUNDED)?"""
    private val DMS_COMPACT_PAIR = dualLinePairRegexes { sep ->
        """$DMS_COMPACT_PART(?:$sep)$DMS_COMPACT_PART"""
    }

    // DDM with degree symbol: 1-line or 2-line
    private val DDM_DEG_PART =
        """(?:$HEMI_BOUNDED[ \t]*)?(?<![\d.])(\d{1,3})[ \t]*[°][ \t]*(\d{1,2}(?:\.\d+)?)[ \t]*['′]?(?:[ \t]*$HEMI_BOUNDED)?"""
    private val DDM_DEG_PAIR = dualLinePairRegexes { sep ->
        """$DDM_DEG_PART(?:$sep)$DDM_DEG_PART"""
    }

    // Space-separated DDM without degree symbol: 1-line or 2-line
    private val DDM_SPACE_FLEX_PART =
        """(?:$HEMI_BOUNDED[ \t]*)?(?<![\d.])(\d{1,3})[ \t]+(\d{1,2}(?:\.\d+)?)[ \t]*['′]?(?![\d.])(?:[ \t]*$HEMI_BOUNDED)?"""
    private val DDM_SPACE_PAIR = dualLinePairRegexes { sep ->
        """$DDM_SPACE_FLEX_PART($sep)$DDM_SPACE_FLEX_PART"""
    }

    // Compact DDM / NMEA (DDMM.mmmm / DDDMM.mmmm): 1-line or 2-line (e.g. 2625.2420\n05005.3280)
    private val DDM_COMPACT_PART =
        """(?:$HEMI_BOUNDED[ \t]*)?(?<![\d.])(\d{4,5}\.\d+)(?![\d.])(?:[ \t]*$HEMI_BOUNDED)?"""
    private val DDM_COMPACT_PAIR = dualLinePairRegexes { sep ->
        """$DDM_COMPACT_PART(?:$sep)$DDM_COMPACT_PART"""
    }

    // DD with degree or hemisphere markers: 1-line or 2-line
    private val DD_ANNOTATED_PART =
        """(?:$HEMI_BOUNDED[ \t]*)?(?<![\d.])([-+]?\d{1,3}(?:\.\d+)?)[ \t]*°?(?![\d.])(?:[ \t]*$HEMI_BOUNDED)?"""
    private val DD_ANNOTATED_PAIR = dualLinePairRegexes { sep ->
        """$DD_ANNOTATED_PART(?:$sep)$DD_ANNOTATED_PART"""
    }

    // Bare DD in free text: 1-line or 2-line, requires >= 3 decimal digits on both numbers
    private val DD_BARE_PAIR = dualLinePairRegexes { sep ->
        """(?<![\d./\-\p{L}])([-+]?\d{1,3}\.\d{3,})(?:$sep)([-+]?\d{1,3}\.\d{3,})(?![\d./\p{L}])"""
    }

    fun format(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.5f, %.5f", latitude, longitude)

    fun formatDd(latitude: Double, longitude: Double, decimals: Int = 6): String {
        val latHemi = if (latitude >= 0) 'N' else 'S'
        val lonHemi = if (longitude >= 0) 'E' else 'W'
        val fmt = "%.${decimals.coerceIn(1, 7)}f"
        return String.format(
            Locale.US,
            "$fmt° %c $fmt° %c",
            abs(latitude),
            latHemi,
            abs(longitude),
            lonHemi
        )
    }

    fun formatDdm(latitude: Double, longitude: Double): String {
        val lat = toDdmParts(latitude, isLatitude = true)
        val lon = toDdmParts(longitude, isLatitude = false)
        return String.format(
            Locale.US,
            "%d°%07.4f' %c %03d°%07.4f' %c",
            lat.degrees,
            lat.minutes,
            lat.hemisphere,
            lon.degrees,
            lon.minutes,
            lon.hemisphere
        )
    }

    fun formatDms(latitude: Double, longitude: Double): String {
        val lat = toDmsParts(latitude, isLatitude = true)
        val lon = toDmsParts(longitude, isLatitude = false)
        return String.format(
            Locale.US,
            "%d°%02d'%05.2f\" %c %03d°%02d'%05.2f\" %c",
            lat.degrees,
            lat.minutes,
            lat.seconds,
            lat.hemisphere,
            lon.degrees,
            lon.minutes,
            lon.seconds,
            lon.hemisphere
        )
    }

    fun formatByKind(latitude: Double, longitude: Double, kind: CoordinateFormatKind): String = when (kind) {
        CoordinateFormatKind.DD -> formatDd(latitude, longitude)
        CoordinateFormatKind.DDM -> formatDdm(latitude, longitude)
        CoordinateFormatKind.DMS -> formatDms(latitude, longitude)
        CoordinateFormatKind.UTM -> GridCoordinateConverter.toUtm(latitude, longitude)?.format()
            ?: formatDd(latitude, longitude)
        CoordinateFormatKind.MGRS -> GridCoordinateConverter.toMgrs(latitude, longitude)?.format()
            ?: formatDd(latitude, longitude)
        CoordinateFormatKind.LINK -> format(latitude, longitude)
    }

    /**
     * Splits a coordinate string into two stacked vertical lines (top over bottom) for display
     * across DD, DDM, DMS, UTM, MGRS, and location-link coordinates.
     */
    fun splitVerticalLines(
        rawText: String,
        kind: CoordinateFormatKind,
        latitude: Double,
        longitude: Double
    ): Pair<String, String> {
        val trimmed = rawText.trim()
        if (trimmed.isNotEmpty()) {
            val nonBlankLines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (nonBlankLines.size == 2) {
                return nonBlankLines[0] to nonBlankLines[1]
            }
            splitSinglePairString(trimmed, kind)?.let { return it }
        }
        val formatted = formatByKind(latitude, longitude, kind)
        return splitSinglePairString(formatted, kind)
            ?: splitSinglePairString(formatted, CoordinateFormatKind.DD)
            ?: (String.format(Locale.US, "%.5f", latitude) to String.format(Locale.US, "%.5f", longitude))
    }

    private fun splitSinglePairString(
        source: String,
        kind: CoordinateFormatKind
    ): Pair<String, String>? {
        val normalized = normalizeInputForExtraction(source)
        if (normalized.length != source.length) return null
        val trimmedNorm = normalized.trim()
        return when (kind) {
            CoordinateFormatKind.MGRS -> {
                for (regex in listOf(MGRS_SPLIT_PAIR.first, MGRS_SPLIT_PAIR.second)) {
                    regex.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                        m.groups[6]?.range?.first?.let { secondStart ->
                            return slicePairBySecondStart(source, m, secondStart)
                        }
                    }
                }
                MGRS_COMPACT_REGEX.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                    val digits = m.groupValues[4]
                    val half = digits.length / 2
                    val line1 = "${m.groupValues[1]}${m.groupValues[2].uppercase(Locale.US)} ${m.groupValues[3].uppercase(Locale.US)} ${digits.substring(0, half)}"
                    val line2 = digits.substring(half)
                    return line1 to line2
                }
                null
            }
            CoordinateFormatKind.UTM -> {
                for (regex in listOf(UTM_PAIR.first, UTM_PAIR.second)) {
                    regex.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                        m.groups[4]?.range?.first?.let { secondStart ->
                            return slicePairBySecondStart(source, m, secondStart)
                        }
                    }
                }
                null
            }
            CoordinateFormatKind.DMS -> {
                for (regex in listOf(DMS_PAIR.first, DMS_PAIR.second)) {
                    regex.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                        resolveSecondPartStart(m, lead1Idx = 1, trail1Idx = 5, lead2Idx = 6, val2Idx = 7, trail2Idx = 10)
                            ?.let { return slicePairBySecondStart(source, m, it) }
                    }
                }
                for (regex in listOf(DMS_SPACE_PAIR.first, DMS_SPACE_PAIR.second)) {
                    regex.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                        resolveSecondPartStart(m, lead1Idx = 1, trail1Idx = 5, lead2Idx = 7, val2Idx = 8, trail2Idx = 11)
                            ?.let { return slicePairBySecondStart(source, m, it) }
                    }
                }
                for (regex in listOf(DMS_COMPACT_PAIR.first, DMS_COMPACT_PAIR.second)) {
                    regex.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                        resolveSecondPartStart(m, lead1Idx = 1, trail1Idx = 3, lead2Idx = 4, val2Idx = 5, trail2Idx = 6)
                            ?.let { return slicePairBySecondStart(source, m, it) }
                    }
                }
                null
            }
            CoordinateFormatKind.DDM -> {
                for (regex in listOf(DDM_DEG_PAIR.first, DDM_DEG_PAIR.second)) {
                    regex.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                        resolveSecondPartStart(m, lead1Idx = 1, trail1Idx = 4, lead2Idx = 5, val2Idx = 6, trail2Idx = 8)
                            ?.let { return slicePairBySecondStart(source, m, it) }
                    }
                }
                for (regex in listOf(DDM_SPACE_PAIR.first, DDM_SPACE_PAIR.second)) {
                    regex.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                        resolveSecondPartStart(m, lead1Idx = 1, trail1Idx = 4, lead2Idx = 6, val2Idx = 7, trail2Idx = 9)
                            ?.let { return slicePairBySecondStart(source, m, it) }
                    }
                }
                for (regex in listOf(DDM_COMPACT_PAIR.first, DDM_COMPACT_PAIR.second)) {
                    regex.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                        resolveSecondPartStart(m, lead1Idx = 1, trail1Idx = 3, lead2Idx = 4, val2Idx = 5, trail2Idx = 6)
                            ?.let { return slicePairBySecondStart(source, m, it) }
                    }
                }
                null
            }
            CoordinateFormatKind.DD, CoordinateFormatKind.LINK -> {
                if (kind == CoordinateFormatKind.LINK && LINK_PATTERNS.any { it.containsMatchIn(normalized) }) {
                    return null
                }
                for (regex in listOf(DD_ANNOTATED_PAIR.first, DD_ANNOTATED_PAIR.second)) {
                    regex.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                        resolveSecondPartStart(m, lead1Idx = 1, trail1Idx = 3, lead2Idx = 4, val2Idx = 5, trail2Idx = 6)
                            ?.let { return slicePairBySecondStart(source, m, it) }
                    }
                }
                for (regex in listOf(DD_BARE_PAIR.first, DD_BARE_PAIR.second)) {
                    regex.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                        m.groups[2]?.range?.first?.let { secondStart ->
                            return slicePairBySecondStart(source, m, secondStart)
                        }
                    }
                }
                null
            }
        }
    }

    private fun resolveSecondPartStart(
        match: MatchResult,
        lead1Idx: Int,
        trail1Idx: Int,
        lead2Idx: Int,
        val2Idx: Int,
        trail2Idx: Int
    ): Int? {
        // When part 1 already had a leading hemisphere, a greedy trailing-hemisphere group
        // without a trailing hemisphere on part 2 actually consumed part 2's leading token.
        if (match.groups[lead1Idx] != null &&
            match.groups[trail1Idx] != null &&
            match.groups[lead2Idx] == null &&
            match.groups[trail2Idx] == null
        ) {
            return match.groups[trail1Idx]?.range?.first
        }
        return listOfNotNull(match.groups[lead2Idx], match.groups[val2Idx]).minOfOrNull { it.range.first }
    }

    private fun slicePairBySecondStart(
        source: String,
        match: MatchResult,
        secondPartStart: Int
    ): Pair<String, String>? {
        if (secondPartStart <= match.range.first || secondPartStart > match.range.last) return null
        val first = source.substring(match.range.first, secondPartStart)
            .trim()
            .trimEnd(',', '،', ';', '/', ' ', '\t')
            .trim()
        val second = source.substring(secondPartStart, match.range.last + 1).trim()
        return if (first.isNotEmpty() && second.isNotEmpty()) first to second else null
    }

    fun toDdmParts(value: Double, isLatitude: Boolean): DdmParts {
        val hemi = if (isLatitude) {
            if (value >= 0) 'N' else 'S'
        } else {
            if (value >= 0) 'E' else 'W'
        }
        val absVal = abs(value)
        var deg = floor(absVal).toInt()
        var min = (absVal - deg) * 60.0
        min = round(min * 10000.0) / 10000.0
        if (min >= 60.0) {
            min -= 60.0
            deg += 1
        }
        return DdmParts(degrees = deg, minutes = min, hemisphere = hemi)
    }

    fun toDmsParts(value: Double, isLatitude: Boolean): DmsParts {
        val hemi = if (isLatitude) {
            if (value >= 0) 'N' else 'S'
        } else {
            if (value >= 0) 'E' else 'W'
        }
        val absVal = abs(value)
        var deg = floor(absVal).toInt()
        val remMin = (absVal - deg) * 60.0
        var min = floor(remMin).toInt()
        var sec = (remMin - min) * 60.0
        sec = round(sec * 100.0) / 100.0
        if (sec >= 60.0) {
            sec -= 60.0
            min += 1
        }
        if (min >= 60) {
            min -= 60
            deg += 1
        }
        return DmsParts(degrees = deg, minutes = min, seconds = sec, hemisphere = hemi)
    }

    fun ddmToDecimal(degrees: Int, minutes: Double, hemisphere: Char): Double? {
        if (degrees < 0 || minutes < 0.0 || minutes >= 60.0) return null
        val mag = degrees + (minutes / 60.0)
        return applyHemiSign(mag, hemisphere.toString())
    }

    fun dmsToDecimal(degrees: Int, minutes: Int, seconds: Double, hemisphere: Char): Double? {
        if (degrees < 0 || minutes !in 0..59 || seconds < 0.0 || seconds >= 60.0) return null
        val mag = degrees + (minutes / 60.0) + (seconds / 3600.0)
        return applyHemiSign(mag, hemisphere.toString())
    }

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

    fun parseAny(raw: String): ExtractedCoordinate? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val extracted = extractFromText(trimmed)
        if (extracted.isNotEmpty()) return extracted.first()
        val normalized = normalizeInputForExtraction(trimmed)
            .replace('،', ',')
            .replace(';', ',')
            .replace('/', ',')
        val parts = normalized.split(Regex("[,\\s]+")).filter { it.isNotBlank() }
        if (parts.size == 2) {
            val lat = parts[0].toDoubleOrNull()
            val lon = parts[1].toDoubleOrNull()
            if (lat != null && lon != null && isValidLatitude(lat) && isValidLongitude(lon)) {
                return ExtractedCoordinate(
                    latitude = lat,
                    longitude = lon,
                    rawText = trimmed,
                    formatKind = CoordinateFormatKind.DD
                )
            }
            val cLat = parseCompactDmsValue(parts[0])
            val cLon = parseCompactDmsValue(parts[1])
            if (cLat != null && cLon != null && !(cLat == 0.0 && cLon == 0.0) &&
                isValidLatitude(cLat) && isValidLongitude(cLon)
            ) {
                return ExtractedCoordinate(
                    latitude = cLat,
                    longitude = cLon,
                    rawText = trimmed,
                    formatKind = CoordinateFormatKind.DMS
                )
            }
        }
        if (parts.size == 4) {
            val d1 = parts[0].toIntOrNull()
            val m1 = parts[1].toDoubleOrNull()
            val d2 = parts[2].toIntOrNull()
            val m2 = parts[3].toDoubleOrNull()
            if (d1 != null && m1 != null && d2 != null && m2 != null) {
                val lat = ddmToDecimal(d1, m1, 'N')
                val lon = ddmToDecimal(d2, m2, 'E')
                if (lat != null && lon != null && isValidLatitude(lat) && isValidLongitude(lon)) {
                    return ExtractedCoordinate(
                        latitude = lat,
                        longitude = lon,
                        rawText = trimmed,
                        formatKind = CoordinateFormatKind.DDM
                    )
                }
            }
        }
        if (parts.size == 6) {
            val d1 = parts[0].toIntOrNull()
            val m1 = parts[1].toIntOrNull()
            val s1 = parts[2].toDoubleOrNull()
            val d2 = parts[3].toIntOrNull()
            val m2 = parts[4].toIntOrNull()
            val s2 = parts[5].toDoubleOrNull()
            if (d1 != null && m1 != null && s1 != null && d2 != null && m2 != null && s2 != null) {
                val lat = dmsToDecimal(d1, m1, s1, 'N')
                val lon = dmsToDecimal(d2, m2, s2, 'E')
                if (lat != null && lon != null && isValidLatitude(lat) && isValidLongitude(lon)) {
                    return ExtractedCoordinate(
                        latitude = lat,
                        longitude = lon,
                        rawText = trimmed,
                        formatKind = CoordinateFormatKind.DMS
                    )
                }
            }
        }
        return null
    }

    fun parsePair(raw: String): Pair<Double, Double>? {
        val normalized = normalizeInputForExtraction(raw)
            .replace('،', ',')
            .replace(';', ',')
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
        if (extracted.size == 1) {
            return extracted.first().let { it.latitude to it.longitude }
        }
        return if (extracted.isEmpty()) parseAny(raw)?.let { it.latitude to it.longitude } else null
    }

    private data class MatchedCoordinateRange(
        val coordinate: ExtractedCoordinate,
        val range: IntRange
    )

    /**
     * Extracts unique valid geographic coordinates from free-form text across all 6 formats:
     * Direct location links, MGRS, UTM, DMS, DDM, and Decimal Degrees (DD).
     */
    fun extractFromText(rawText: String): List<ExtractedCoordinate> {
        val unique = mutableListOf<ExtractedCoordinate>()
        for (match in scanAllCoordinateMatches(rawText, extendFullUrl = false)) {
            val duplicate = unique.any {
                isNearEqual(it.latitude, it.longitude, match.coordinate.latitude, match.coordinate.longitude)
            }
            if (!duplicate) {
                unique.add(match.coordinate)
            }
        }
        return unique
    }

    /**
     * Finds all character ranges within [rawText] whose extracted coordinates match any coordinate
     * in [targets], ordered by start index.
     */
    fun findMatchingCoordinateRanges(
        rawText: String,
        targets: List<Pair<Double, Double>>
    ): List<IntRange> {
        if (rawText.isBlank() || targets.isEmpty()) return emptyList()
        return scanAllCoordinateMatches(rawText, extendFullUrl = true)
            .filter { matched ->
                targets.any { (tLat, tLon) ->
                    isNearEqual(matched.coordinate.latitude, matched.coordinate.longitude, tLat, tLon)
                }
            }
            .map { it.range }
            .sortedBy { it.first }
    }

    /**
     * Removes [rangesToRemove] from [rawText] and cleans redundant spaces and emptied lines
     * left behind without altering unrelated text formatting.
     */
    fun removeRangesFromText(
        rawText: String,
        rangesToRemove: List<IntRange>
    ): String {
        if (rawText.isEmpty() || rangesToRemove.isEmpty()) return rawText
        val merged = mergeRanges(rangesToRemove, rawText.length)
        if (merged.isEmpty()) return rawText

        val lines = rawText.split('\n')
        val outputLines = ArrayList<String>(lines.size)
        var offset = 0
        var droppedLinePreviously = false

        for (lineIdx in lines.indices) {
            val line = lines[lineIdx]
            val lineStart = offset
            val lineEnd = offset + line.length
            offset = lineEnd + 1

            val overlapping = merged.filter { it.first < lineEnd && it.last >= lineStart }
            if (overlapping.isEmpty()) {
                val isBlankLine = line.isBlank()
                if (isBlankLine && droppedLinePreviously) {
                    droppedLinePreviously = false
                    continue
                }
                droppedLinePreviously = false
                outputLines.add(line)
            } else {
                val cleanedLine = removeRangesFromSingleLine(line, lineStart, overlapping)
                if (cleanedLine == null) {
                    // Drop any single blank line that existed immediately before a now-deleted line
                    if (outputLines.isNotEmpty() && outputLines.last().isBlank()) {
                        outputLines.removeAt(outputLines.lastIndex)
                    }
                    droppedLinePreviously = true
                } else {
                    droppedLinePreviously = false
                    outputLines.add(cleanedLine)
                }
            }
        }

        while (outputLines.isNotEmpty() && outputLines.first().isBlank()) {
            outputLines.removeAt(0)
        }
        while (outputLines.isNotEmpty() && outputLines.last().isBlank()) {
            outputLines.removeAt(outputLines.lastIndex)
        }
        return outputLines.joinToString("\n")
    }

    private fun mergeRanges(ranges: List<IntRange>, maxLen: Int): List<IntRange> {
        val clamped = ranges
            .mapNotNull { r ->
                val s = r.first.coerceIn(0, maxLen)
                val e = r.last.coerceIn(-1, maxLen - 1)
                if (s <= e) s..e else null
            }
            .sortedBy { it.first }
        if (clamped.isEmpty()) return emptyList()
        val result = ArrayList<IntRange>(clamped.size)
        var current = clamped.first()
        for (i in 1 until clamped.size) {
            val next = clamped[i]
            if (next.first <= current.last + 1) {
                current = current.first..maxOf(current.last, next.last)
            } else {
                result.add(current)
                current = next
            }
        }
        result.add(current)
        return result
    }

    private fun removeRangesFromSingleLine(
        line: String,
        lineStart: Int,
        ranges: List<IntRange>
    ): String? {
        val sb = StringBuilder(line.length)
        var cursor = 0
        for (r in ranges) {
            val localStart = (r.first - lineStart).coerceIn(0, line.length)
            val localEndExclusive = (r.last + 1 - lineStart).coerceIn(localStart, line.length)
            if (localStart > cursor) {
                sb.append(line, cursor, localStart)
            }
            val needJoinSpace = sb.isNotEmpty() && !sb.last().isWhitespace() &&
                localEndExclusive < line.length && !line[localEndExclusive].isWhitespace()
            if (needJoinSpace) {
                sb.append(' ')
            }
            cursor = maxOf(cursor, localEndExclusive)
        }
        if (cursor < line.length) {
            sb.append(line, cursor, line.length)
        }
        val compacted = sb.toString()
            .replace(Regex("""[ \t]{2,}"""), " ")
            .replace(Regex(""" +([,،.;؛!?])"""), "$1")
            .trim()
        val onlySeparators = compacted.isEmpty() ||
            compacted.all { it.isWhitespace() || it in "-•*,،;؛/|" }
        return if (onlySeparators) null else compacted
    }

    private fun scanAllCoordinateMatches(
        rawText: String,
        extendFullUrl: Boolean
    ): List<MatchedCoordinateRange> {
        if (rawText.isBlank()) return emptyList()
        val normalized = normalizeInputForExtraction(rawText)
        val occupiedRanges = mutableListOf<IntRange>()
        val results = mutableListOf<MatchedCoordinateRange>()

        fun overlapsOccupied(range: IntRange): Boolean =
            occupiedRanges.any { existing -> range.first <= existing.last && range.last >= existing.first }

        fun extendLinkRangeIfNeeded(range: IntRange): IntRange {
            if (!extendFullUrl) return range
            var end = range.last
            while (end + 1 < rawText.length && !rawText[end + 1].isWhitespace()) {
                val ch = rawText[end + 1]
                if (end + 2 >= rawText.length && ch in ",،.;)]") break
                end++
            }
            while (end > range.last && rawText[end] in ",،.;)]") {
                end--
            }
            return range.first..end
        }

        fun addMatch(range: IntRange, lat: Double, lon: Double, kind: CoordinateFormatKind) {
            if (!isValidLatitude(lat) || !isValidLongitude(lon)) return
            val finalRange = if (kind == CoordinateFormatKind.LINK) extendLinkRangeIfNeeded(range) else range
            if (overlapsOccupied(finalRange)) return
            occupiedRanges.add(finalRange)
            val snippet = rawText.substring(
                finalRange.first.coerceIn(0, rawText.length),
                (finalRange.last + 1).coerceIn(0, rawText.length)
            ).trim()
            results.add(
                MatchedCoordinateRange(
                    coordinate = ExtractedCoordinate(
                        latitude = lat,
                        longitude = lon,
                        rawText = snippet,
                        formatKind = kind
                    ),
                    range = finalRange
                )
            )
        }

        fun scanRegex(
            regex: Regex,
            kind: CoordinateFormatKind,
            parser: (MatchResult) -> Pair<Double, Double>?
        ) {
            var searchFrom = 0
            while (searchFrom < normalized.length) {
                val match = regex.find(normalized, searchFrom) ?: break
                if (!overlapsOccupied(match.range)) {
                    val parsed = parser(match)
                    if (parsed != null) {
                        val beforeCount = results.size
                        addMatch(match.range, parsed.first, parsed.second, kind)
                        if (results.size > beforeCount) {
                            searchFrom = results.last().range.last + 1
                            continue
                        }
                    }
                }
                searchFrom = match.range.first + 1
            }
        }

        fun scanAnnotatedDd(regex: Regex, isCrossLine: Boolean) {
            scanRegex(regex, CoordinateFormatKind.DD) { match ->
                val rawSlice = match.value
                val hasAnnotation = rawSlice.contains('°') || HEMI_BOUNDED_REGEX.containsMatchIn(rawSlice)
                if (!hasAnnotation) return@scanRegex null
                parseAnnotatedDdMatch(match, isCrossLine = isCrossLine)
            }
        }

        fun scanBareDd(regex: Regex) {
            scanRegex(regex, CoordinateFormatKind.DD) { match ->
                val lat = match.groupValues[1].toDoubleOrNull() ?: return@scanRegex null
                val lon = match.groupValues[2].toDoubleOrNull() ?: return@scanRegex null
                if (lat == 0.0 && lon == 0.0) return@scanRegex null
                lat to lon
            }
        }

        // Pass 1: Same-line matches across all 6 formats (keeps complete 1-line coords atomic)
        LINK_PATTERNS.forEach { regex ->
            scanRegex(regex, CoordinateFormatKind.LINK) { match ->
                val lat = match.groupValues.getOrNull(1)?.toDoubleOrNull() ?: return@scanRegex null
                val lon = match.groupValues.getOrNull(2)?.toDoubleOrNull() ?: return@scanRegex null
                lat to lon
            }
        }
        scanRegex(MGRS_SPLIT_PAIR.first, CoordinateFormatKind.MGRS, ::parseMgrsSplitMatch)
        scanRegex(MGRS_COMPACT_REGEX, CoordinateFormatKind.MGRS, ::parseMgrsCompactMatch)
        scanRegex(UTM_PAIR.first, CoordinateFormatKind.UTM, ::parseUtmMatch)
        scanRegex(DMS_PAIR.first, CoordinateFormatKind.DMS, ::parseDmsPairMatch)
        scanRegex(DMS_SPACE_PAIR.first, CoordinateFormatKind.DMS, ::parseDmsSpacePairMatch)
        scanRegex(DMS_COMPACT_PAIR.first, CoordinateFormatKind.DMS, ::parseDmsCompactPairMatch)
        scanRegex(DDM_DEG_PAIR.first, CoordinateFormatKind.DDM, ::parseDdmDegPairMatch)
        scanRegex(DDM_SPACE_PAIR.first, CoordinateFormatKind.DDM, ::parseDdmSpacePairMatch)
        scanRegex(DDM_COMPACT_PAIR.first, CoordinateFormatKind.DDM, ::parseDdmCompactPairMatch)
        scanAnnotatedDd(DD_ANNOTATED_PAIR.first, isCrossLine = false)
        scanBareDd(DD_BARE_PAIR.first)

        // Pass 2: Two-line coordinate pairs (e.g. "133112.73\n435955.33" or "13.52020\n43.99870")
        scanRegex(MGRS_SPLIT_PAIR.second, CoordinateFormatKind.MGRS, ::parseMgrsSplitMatch)
        scanRegex(UTM_PAIR.second, CoordinateFormatKind.UTM, ::parseUtmMatch)
        scanRegex(DMS_PAIR.second, CoordinateFormatKind.DMS, ::parseDmsPairMatch)
        scanRegex(DMS_SPACE_PAIR.second, CoordinateFormatKind.DMS, ::parseDmsSpacePairMatch)
        scanRegex(DMS_COMPACT_PAIR.second, CoordinateFormatKind.DMS, ::parseDmsCompactPairMatch)
        scanRegex(DDM_DEG_PAIR.second, CoordinateFormatKind.DDM, ::parseDdmDegPairMatch)
        scanRegex(DDM_SPACE_PAIR.second, CoordinateFormatKind.DDM, ::parseDdmSpacePairMatch)
        scanRegex(DDM_COMPACT_PAIR.second, CoordinateFormatKind.DDM, ::parseDdmCompactPairMatch)
        scanAnnotatedDd(DD_ANNOTATED_PAIR.second, isCrossLine = true)
        scanBareDd(DD_BARE_PAIR.second)

        return results.sortedBy { it.range.first }
    }

    private fun parseMgrsSplitMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val zone = g[1].toIntOrNull() ?: return null
        val band = g[2].firstOrNull()?.uppercaseChar() ?: return null
        val sq = g[3].uppercase(Locale.US)
        return GridCoordinateConverter.mgrsToLatLon(zone, band, sq, g[4], g[6])
    }

    private fun parseMgrsCompactMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val zone = g[1].toIntOrNull() ?: return null
        val band = g[2].firstOrNull()?.uppercaseChar() ?: return null
        val sq = g[3].uppercase(Locale.US)
        val digits = g[4]
        val half = digits.length / 2
        val eStr = digits.substring(0, half)
        val nStr = digits.substring(half)
        return GridCoordinateConverter.mgrsToLatLon(zone, band, sq, eStr, nStr)
    }

    private fun parseUtmMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val zone = g[1].toIntOrNull() ?: return null
        val band = g[2].firstOrNull()?.uppercaseChar() ?: return null
        val easting = g[3].toDoubleOrNull() ?: return null
        val northing = g[4].toDoubleOrNull() ?: return null
        if (easting < 100000.0 || easting > 900000.0) return null
        return GridCoordinateConverter.utmToLatLon(zone, band, easting, northing)
    }

    private fun resolveHemispheresFromMatch(
        lead1: String,
        trail1: String,
        lead2: String,
        trail2: String
    ): Pair<String, String> =
        if (lead1.isNotBlank() && trail1.isNotBlank() && lead2.isBlank() && trail2.isBlank()) {
            lead1 to trail1
        } else {
            lead1.ifBlank { trail1 } to lead2.ifBlank { trail2 }
        }

    private fun parseDmsPairMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val (hemi1, hemi2) = resolveHemispheresFromMatch(g[1], g[5], g[6], g[10])
        val deg1 = g[2].toIntOrNull() ?: return null
        val min1 = g[3].toIntOrNull() ?: return null
        val sec1 = g[4].toDoubleOrNull() ?: return null

        val deg2 = g[7].toIntOrNull() ?: return null
        val min2 = g[8].toIntOrNull() ?: return null
        val sec2 = g[9].toDoubleOrNull() ?: return null

        if (min1 !in 0..59 || sec1 < 0.0 || sec1 >= 60.0) return null
        if (min2 !in 0..59 || sec2 < 0.0 || sec2 >= 60.0) return null

        val v1 = deg1 + (min1 / 60.0) + (sec1 / 3600.0)
        val v2 = deg2 + (min2 / 60.0) + (sec2 / 3600.0)
        return resolveHemispherePair(v1, hemi1, v2, hemi2)
    }

    private fun parseDmsSpacePairMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val (hemi1, hemi2) = resolveHemispheresFromMatch(g[1], g[5], g[7], g[11])
        val sep = g[6]
        val hasHemi = hemi1.isNotBlank() || hemi2.isNotBlank()
        val hasExplicitSep = sep.any { it in ",،;/\r\n" }
        val hasDecimalSec = g[4].contains('.') || g[10].contains('.')
        if (!hasHemi && !hasExplicitSep && !hasDecimalSec) return null

        val deg1 = g[2].toIntOrNull() ?: return null
        val min1 = g[3].toIntOrNull() ?: return null
        val sec1 = g[4].toDoubleOrNull() ?: return null

        val deg2 = g[8].toIntOrNull() ?: return null
        val min2 = g[9].toIntOrNull() ?: return null
        val sec2 = g[10].toDoubleOrNull() ?: return null

        if (min1 !in 0..59 || sec1 < 0.0 || sec1 >= 60.0) return null
        if (min2 !in 0..59 || sec2 < 0.0 || sec2 >= 60.0) return null

        val v1 = deg1 + (min1 / 60.0) + (sec1 / 3600.0)
        val v2 = deg2 + (min2 / 60.0) + (sec2 / 3600.0)
        return resolveHemispherePair(v1, hemi1, v2, hemi2)
    }

    private fun parseDmsCompactPairMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val (hemi1, hemi2) = resolveHemispheresFromMatch(g[1], g[3], g[4], g[6])
        val raw1 = g[2]
        val raw2 = g[5]
        val hasHemi = hemi1.isNotBlank() || hemi2.isNotBlank()
        if (!hasHemi && (!raw1.contains('.') || !raw2.contains('.'))) return null

        val v1 = parseCompactDmsValue(raw1) ?: return null
        val v2 = parseCompactDmsValue(raw2) ?: return null
        if (v1 == 0.0 && v2 == 0.0) return null
        return resolveHemispherePair(v1, hemi1, v2, hemi2)
    }

    private fun parseCompactDmsValue(raw: String): Double? {
        val dotIdx = raw.indexOf('.')
        val intPart = if (dotIdx >= 0) raw.substring(0, dotIdx) else raw
        val fracPart = if (dotIdx >= 0) raw.substring(dotIdx + 1) else null
        if (intPart.length !in 6..7) return null
        if (dotIdx >= 0 && fracPart.isNullOrEmpty()) return null

        val secInt = intPart.takeLast(2).toIntOrNull() ?: return null
        val min = intPart.dropLast(2).takeLast(2).toIntOrNull() ?: return null
        val deg = intPart.dropLast(4).toIntOrNull() ?: return null
        val frac = fracPart?.let { "0.$it".toDoubleOrNull() } ?: 0.0
        val sec = secInt + frac
        if (min !in 0..59 || sec < 0.0 || sec >= 60.0 || deg !in 0..180) return null
        return deg + (min / 60.0) + (sec / 3600.0)
    }

    private fun parseDdmDegPairMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val (hemi1, hemi2) = resolveHemispheresFromMatch(g[1], g[4], g[5], g[8])
        val deg1 = g[2].toIntOrNull() ?: return null
        val min1 = g[3].toDoubleOrNull() ?: return null

        val deg2 = g[6].toIntOrNull() ?: return null
        val min2 = g[7].toDoubleOrNull() ?: return null

        if (min1 < 0.0 || min1 >= 60.0 || min2 < 0.0 || min2 >= 60.0) return null
        val v1 = deg1 + (min1 / 60.0)
        val v2 = deg2 + (min2 / 60.0)
        return resolveHemispherePair(v1, hemi1, v2, hemi2)
    }

    private fun parseDdmSpacePairMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val (hemi1, hemi2) = resolveHemispheresFromMatch(g[1], g[4], g[6], g[9])
        val sep = g[5]
        val min1Str = g[3]
        val min2Str = g[8]
        val hasHemi = hemi1.isNotBlank() || hemi2.isNotBlank()
        if (!hasHemi) {
            val hasExplicitSep = sep.any { it in ",،;/\r\n" }
            if (!hasExplicitSep || decimalDigitsCount(min1Str) < 3 || decimalDigitsCount(min2Str) < 3) {
                return null
            }
        }

        val deg1 = g[2].toIntOrNull() ?: return null
        val min1 = min1Str.toDoubleOrNull() ?: return null
        val deg2 = g[7].toIntOrNull() ?: return null
        val min2 = min2Str.toDoubleOrNull() ?: return null
        if (min1 < 0.0 || min1 >= 60.0 || min2 < 0.0 || min2 >= 60.0) return null
        val v1 = deg1 + (min1 / 60.0)
        val v2 = deg2 + (min2 / 60.0)
        return resolveHemispherePair(v1, hemi1, v2, hemi2)
    }

    private fun parseDdmCompactPairMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val (hemi1, hemi2) = resolveHemispheresFromMatch(g[1], g[3], g[4], g[6])
        val raw1 = g[2]
        val raw2 = g[5]
        val hasHemi = hemi1.isNotBlank() || hemi2.isNotBlank()
        if (!hasHemi && (decimalDigitsCount(raw1) < 3 || decimalDigitsCount(raw2) < 3)) return null

        val v1 = parseCompactDdmValue(raw1) ?: return null
        val v2 = parseCompactDdmValue(raw2) ?: return null
        if (v1 == 0.0 && v2 == 0.0) return null
        return resolveHemispherePair(v1, hemi1, v2, hemi2)
    }

    private fun parseCompactDdmValue(raw: String): Double? {
        val dotIdx = raw.indexOf('.')
        if (dotIdx < 0) return null
        val intPart = raw.substring(0, dotIdx)
        val fracPart = raw.substring(dotIdx + 1)
        if (intPart.length !in 4..5 || fracPart.isEmpty()) return null
        val deg = intPart.dropLast(2).toIntOrNull() ?: return null
        val min = "${intPart.takeLast(2)}.$fracPart".toDoubleOrNull() ?: return null
        if (min < 0.0 || min >= 60.0 || deg !in 0..180) return null
        return deg + (min / 60.0)
    }

    private fun decimalDigitsCount(raw: String): Int {
        val dotIdx = raw.indexOf('.')
        return if (dotIdx < 0) 0 else raw.length - dotIdx - 1
    }

    private fun parseAnnotatedDdMatch(
        match: MatchResult,
        isCrossLine: Boolean = false
    ): Pair<Double, Double>? {
        val g = match.groupValues
        if (isCrossLine) {
            val lineBreak = match.value.indexOf('\n')
            val leftSlice = if (lineBreak >= 0) match.value.substring(0, lineBreak) else ""
            val rightSlice = if (lineBreak >= 0) match.value.substring(lineBreak + 1) else ""
            val leftOk = leftSlice.contains('°') || HEMI_BOUNDED_REGEX.containsMatchIn(leftSlice) ||
                decimalDigitsCount(g[2]) >= 3
            val rightOk = rightSlice.contains('°') || HEMI_BOUNDED_REGEX.containsMatchIn(rightSlice) ||
                decimalDigitsCount(g[5]) >= 3
            if (!leftOk || !rightOk) return null
        }
        val (hemi1, hemi2) = resolveHemispheresFromMatch(g[1], g[3], g[4], g[6])
        val v1 = g[2].toDoubleOrNull() ?: return null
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
        return when (token.trim().replace("\u064B", "").uppercase(Locale.US)) {
            "N", "S", "ش", "شمال", "شمالا", "ج", "جنوب", "جنوبا" -> HemiAxis.LAT
            "E", "W", "ق", "شرق", "شرقا", "غ", "غرب", "غربا" -> HemiAxis.LON
            else -> HemiAxis.UNKNOWN
        }
    }

    private fun applyHemiSign(value: Double, hemi: String): Double {
        val isNegativeHemi = when (hemi.trim().replace("\u064B", "").uppercase(Locale.US)) {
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

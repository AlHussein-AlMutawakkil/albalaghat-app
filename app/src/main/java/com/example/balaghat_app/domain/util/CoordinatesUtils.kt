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

    // MGRS: e.g. 38P MA 02045 06556  or  38PMA0204506556  or  38 P MA 02045 06556
    private val MGRS_SPLIT_REGEX = Regex(
        """(?<![A-Za-z0-9])(\d{1,2})\s*([C-HJ-NP-X])\s*([A-HJ-NP-Z]{2})\s*(\d{2,5})\s+(\d{2,5})(?![A-Za-z0-9])""",
        RegexOption.IGNORE_CASE
    )
    private val MGRS_COMPACT_REGEX = Regex(
        """(?<![A-Za-z0-9])(\d{1,2})\s*([C-HJ-NP-X])\s*([A-HJ-NP-Z]{2})\s*(\d{4}|\d{6}|\d{8}|\d{10})(?![A-Za-z0-9])""",
        RegexOption.IGNORE_CASE
    )

    // UTM: e.g. 38 P 402045 1506556  or  38P 402045mE 1506556mN  or  UTM 38P 402045, 1506556
    private val UTM_PAIR_REGEX = Regex(
        """(?<![A-Za-z0-9])(\d{1,2})\s*([C-HJ-NP-X])\s+(\d{6,7}(?:\.\d+)?)\s*(?:m?E)?\s*[,،;\s]\s*(\d{5,8}(?:\.\d+)?)\s*(?:m?N)?(?![A-Za-z0-9])""",
        RegexOption.IGNORE_CASE
    )

    // DMS: e.g. 24°42'49.0"N 46°40'31.1"E  or  N 24° 42' 49" E 46° 40' 31"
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

    // DD with degree or hemisphere markers: e.g. 13.626084° N 44.094411° E  or  N 24.7136, E 46.6753
    private val DD_ANNOTATED_PART =
        """(?:($HEMI_ANY_TOKEN)\s*)?([-+]?\d{1,3}(?:\.\d+)?)\s*°?\s*($HEMI_ANY_TOKEN)?"""
    private val DD_ANNOTATED_PAIR_REGEX = Regex(
        """$DD_ANNOTATED_PART\s*[,،;\s]\s*$DD_ANNOTATED_PART""",
        RegexOption.IGNORE_CASE
    )

    // Bare DD in free text: requires >= 3 decimal digits on both numbers to avoid false positives
    private val DD_BARE_PAIR_REGEX = Regex(
        """(?<![\d./-])([-+]?\d{1,3}\.\d{3,})\s*[,،;\s]\s*([-+]?\d{1,3}\.\d{3,})(?![\d./])"""
    )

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
                MGRS_SPLIT_REGEX.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                    m.groups[5]?.range?.first?.let { secondStart ->
                        return slicePairBySecondStart(source, m, secondStart)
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
                UTM_PAIR_REGEX.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                    m.groups[4]?.range?.first?.let { secondStart ->
                        return slicePairBySecondStart(source, m, secondStart)
                    }
                }
                null
            }
            CoordinateFormatKind.DMS -> {
                DMS_PAIR_REGEX.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                    resolveSecondPartStart(m, lead1Idx = 1, trail1Idx = 5, lead2Idx = 6, val2Idx = 7, trail2Idx = 10)
                        ?.let { return slicePairBySecondStart(source, m, it) }
                }
                null
            }
            CoordinateFormatKind.DDM -> {
                DDM_DEG_PAIR_REGEX.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                    resolveSecondPartStart(m, lead1Idx = 1, trail1Idx = 4, lead2Idx = 5, val2Idx = 6, trail2Idx = 8)
                        ?.let { return slicePairBySecondStart(source, m, it) }
                }
                DDM_SPACE_PAIR_REGEX.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                    val secondStart = if (m.groups[1] != null) {
                        m.groups[4]?.range?.first
                    } else {
                        m.groups[10]?.range?.first
                    }
                    if (secondStart != null) return slicePairBySecondStart(source, m, secondStart)
                }
                null
            }
            CoordinateFormatKind.DD, CoordinateFormatKind.LINK -> {
                if (kind == CoordinateFormatKind.LINK && LINK_PATTERNS.any { it.containsMatchIn(normalized) }) {
                    return null
                }
                DD_ANNOTATED_PAIR_REGEX.find(normalized)?.takeIf { it.value.trim() == trimmedNorm }?.let { m ->
                    resolveSecondPartStart(m, lead1Idx = 1, trail1Idx = 3, lead2Idx = 4, val2Idx = 5, trail2Idx = 6)
                        ?.let { return slicePairBySecondStart(source, m, it) }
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
        val normalized = normalizeDigits(trimmed)
            .replace('،', ',')
            .replace(';', ',')
            .replace('٫', '.')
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
        }
        return null
    }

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

        // 1. Direct geo / maps URLs
        LINK_PATTERNS.forEach { regex ->
            regex.findAll(normalized).forEach { match ->
                if (overlapsOccupied(match.range)) return@forEach
                val lat = match.groupValues.getOrNull(1)?.toDoubleOrNull() ?: return@forEach
                val lon = match.groupValues.getOrNull(2)?.toDoubleOrNull() ?: return@forEach
                addMatch(match.range, lat, lon, CoordinateFormatKind.LINK)
            }
        }

        // 2. MGRS (split Easting/Northing then compact)
        MGRS_SPLIT_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val parsed = parseMgrsSplitMatch(match) ?: return@forEach
            addMatch(match.range, parsed.first, parsed.second, CoordinateFormatKind.MGRS)
        }
        MGRS_COMPACT_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val parsed = parseMgrsCompactMatch(match) ?: return@forEach
            addMatch(match.range, parsed.first, parsed.second, CoordinateFormatKind.MGRS)
        }

        // 3. UTM
        UTM_PAIR_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val parsed = parseUtmMatch(match) ?: return@forEach
            addMatch(match.range, parsed.first, parsed.second, CoordinateFormatKind.UTM)
        }

        // 4. DMS (Degrees Minutes Seconds)
        DMS_PAIR_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val parsed = parseDmsPairMatch(match) ?: return@forEach
            addMatch(match.range, parsed.first, parsed.second, CoordinateFormatKind.DMS)
        }

        // 5. DDM (Degrees Decimal Minutes)
        DDM_DEG_PAIR_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val parsed = parseDdmDegPairMatch(match) ?: return@forEach
            addMatch(match.range, parsed.first, parsed.second, CoordinateFormatKind.DDM)
        }
        DDM_SPACE_PAIR_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val parsed = parseDdmSpacePairMatch(match) ?: return@forEach
            addMatch(match.range, parsed.first, parsed.second, CoordinateFormatKind.DDM)
        }

        // 6a. Annotated DD (with hemisphere or degree symbol)
        DD_ANNOTATED_PAIR_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val rawSlice = match.value
            val hasAnnotation = rawSlice.contains('°') ||
                Regex(HEMI_ANY_TOKEN, RegexOption.IGNORE_CASE).containsMatchIn(rawSlice)
            if (!hasAnnotation) return@forEach
            val parsed = parseAnnotatedDdMatch(match) ?: return@forEach
            addMatch(match.range, parsed.first, parsed.second, CoordinateFormatKind.DD)
        }

        // 6b. Bare DD (requires >= 3 decimal digits on both parts)
        DD_BARE_PAIR_REGEX.findAll(normalized).forEach { match ->
            if (overlapsOccupied(match.range)) return@forEach
            val lat = match.groupValues[1].toDoubleOrNull() ?: return@forEach
            val lon = match.groupValues[2].toDoubleOrNull() ?: return@forEach
            if (lat == 0.0 && lon == 0.0) return@forEach
            addMatch(match.range, lat, lon, CoordinateFormatKind.DD)
        }

        return results
    }

    private fun parseMgrsSplitMatch(match: MatchResult): Pair<Double, Double>? {
        val g = match.groupValues
        val zone = g[1].toIntOrNull() ?: return null
        val band = g[2].firstOrNull()?.uppercaseChar() ?: return null
        val sq = g[3].uppercase(Locale.US)
        return GridCoordinateConverter.mgrsToLatLon(zone, band, sq, g[4], g[5])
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

package com.example.balaghat_app.data.export

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.balaghat_app.data.local.db.BalaghatDatabase
import com.example.balaghat_app.data.local.db.dao.LocationDao
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.dao.SourceDao
import com.example.balaghat_app.data.local.db.dao.TypeDao
import com.example.balaghat_app.data.local.db.entity.LocationEntity
import com.example.balaghat_app.data.local.db.entity.ReportEntity
import com.example.balaghat_app.data.local.db.entity.ReportSourceEntity
import com.example.balaghat_app.data.local.db.entity.ReportTypeEntity
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.CoordinatesUtils
import com.example.balaghat_app.domain.util.DateTimeUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class ParsedExcelReportRow(
    val title: String,
    val description: String,
    val typeName: String?,
    val sourceName: String?,
    val reportDateMillis: Long,
    val locations: List<ReportLocation>
)

data class ExcelParseOutput(
    val sheetName: String,
    val rows: List<ParsedExcelReportRow>,
    val skippedEmptyRows: Int
)

data class ExcelImportPreview(
    val sheetName: String,
    val validReportsCount: Int,
    val duplicateReportsCount: Int,
    val locationsCount: Int,
    val newTypesCount: Int,
    val newSourcesCount: Int,
    val skippedRowsCount: Int,
    internal val parsedOutput: ExcelParseOutput
)

data class ExcelImportResult(
    val importedCount: Int,
    val skippedDuplicatesCount: Int,
    val importedLocationsCount: Int,
    val createdTypesCount: Int,
    val createdSourcesCount: Int
)

@Singleton
class ExcelImportManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: BalaghatDatabase,
    private val reportDao: ReportDao,
    private val typeDao: TypeDao,
    private val sourceDao: SourceDao,
    private val locationDao: LocationDao
) {

    suspend fun inspectExcel(
        sourceUri: Uri,
        untitledLabel: String
    ): ExcelImportPreview = withContext(Dispatchers.IO) {
        val parsed = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            ExcelRowParser.parseStream(input, untitledLabel)
        } ?: error("Cannot open Excel file")

        val existingReports = reportDao.observeAllIncludingTrashed().first()
        val existingSignatures = existingReports.mapTo(HashSet()) { item ->
            Triple(
                item.report.title.trim(),
                item.report.description.trim(),
                item.report.reportDate
            )
        }

        val existingTypeKeys = typeDao.getAll().mapTo(HashSet()) { it.name.trim().lowercase() }
        val existingSourceKeys = sourceDao.getAll().mapTo(HashSet()) { it.name.trim().lowercase() }

        var duplicateCount = 0
        val newTypes = hashSetOf<String>()
        val newSources = hashSetOf<String>()
        var totalLocations = 0

        for (row in parsed.rows) {
            val sig = Triple(row.title.trim(), row.description.trim(), row.reportDateMillis)
            if (sig in existingSignatures) {
                duplicateCount++
            }
            row.typeName?.trim()?.takeIf { it.isNotEmpty() }?.let { tName ->
                val key = tName.lowercase()
                if (key !in existingTypeKeys) newTypes.add(key)
            }
            row.sourceName?.trim()?.takeIf { it.isNotEmpty() }?.let { sName ->
                val key = sName.lowercase()
                if (key !in existingSourceKeys) newSources.add(key)
            }
            totalLocations += row.locations.size
        }

        ExcelImportPreview(
            sheetName = parsed.sheetName,
            validReportsCount = parsed.rows.size,
            duplicateReportsCount = duplicateCount,
            locationsCount = totalLocations,
            newTypesCount = newTypes.size,
            newSourcesCount = newSources.size,
            skippedRowsCount = parsed.skippedEmptyRows,
            parsedOutput = parsed
        )
    }

    suspend fun importParsedExcel(
        preview: ExcelImportPreview,
        skipDuplicates: Boolean
    ): ExcelImportResult = withContext(Dispatchers.IO) {
        val rows = preview.parsedOutput.rows
        if (rows.isEmpty()) {
            return@withContext ExcelImportResult(0, 0, 0, 0, 0)
        }

        val existingTypes = typeDao.getAll()
        val existingSources = sourceDao.getAll()
        val existingReports = reportDao.observeAllIncludingTrashed().first()
        val existingSignatures = existingReports.mapTo(HashSet()) { item ->
            Triple(
                item.report.title.trim(),
                item.report.description.trim(),
                item.report.reportDate
            )
        }

        var importedCount = 0
        var skippedDuplicatesCount = 0
        var importedLocationsCount = 0
        var createdTypesCount = 0
        var createdSourcesCount = 0

        database.withTransaction {
            val typeByKey = existingTypes.associateBy { it.name.trim().lowercase() }.toMutableMap()
            val fallbackTypeId = existingTypes.firstOrNull()?.id
                ?: typeDao.insert(
                    ReportTypeEntity(
                        id = 0L,
                        name = BalaghatDatabase.DEFAULT_TYPE_NAMES.first(),
                        color = null
                    )
                ).also { newId ->
                    val name = BalaghatDatabase.DEFAULT_TYPE_NAMES.first()
                    typeByKey[name.trim().lowercase()] = ReportTypeEntity(id = newId, name = name, color = null)
                }

            val sourceByKey = existingSources.associateBy { it.name.trim().lowercase() }.toMutableMap()

            for (row in rows) {
                val sig = Triple(row.title.trim(), row.description.trim(), row.reportDateMillis)
                if (skipDuplicates && !existingSignatures.add(sig)) {
                    skippedDuplicatesCount++
                    continue
                }

                val typeId = row.typeName?.trim()?.takeIf { it.isNotEmpty() }?.let { rawType ->
                    val key = rawType.lowercase()
                    typeByKey[key]?.id ?: run {
                        val id = typeDao.insert(ReportTypeEntity(id = 0L, name = rawType, color = null))
                        typeByKey[key] = ReportTypeEntity(id = id, name = rawType, color = null)
                        createdTypesCount++
                        id
                    }
                } ?: fallbackTypeId

                val sourceId = row.sourceName?.trim()?.takeIf { it.isNotEmpty() }?.let { rawSource ->
                    val key = rawSource.lowercase()
                    sourceByKey[key]?.id ?: run {
                        val id = sourceDao.insert(ReportSourceEntity(id = 0L, name = rawSource, color = null))
                        sourceByKey[key] = ReportSourceEntity(id = id, name = rawSource, color = null)
                        createdSourcesCount++
                        id
                    }
                }

                val reportId = reportDao.insert(
                    ReportEntity(
                        id = 0L,
                        typeId = typeId,
                        sourceId = sourceId,
                        title = row.title,
                        description = row.description,
                        reportDate = row.reportDateMillis,
                        deletedAt = null
                    )
                )

                if (row.locations.isNotEmpty()) {
                    val entities = row.locations.map { loc ->
                        LocationEntity(
                            id = 0L,
                            reportId = reportId,
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            name = loc.name,
                            formatKind = loc.formatKind.name,
                            formattedText = loc.formattedText
                        )
                    }
                    entities.chunked(100).forEach { batch ->
                        locationDao.insertAll(batch)
                    }
                    importedLocationsCount += entities.size
                }

                importedCount++
            }
        }

        ExcelImportResult(
            importedCount = importedCount,
            skippedDuplicatesCount = skippedDuplicatesCount,
            importedLocationsCount = importedLocationsCount,
            createdTypesCount = createdTypesCount,
            createdSourcesCount = createdSourcesCount
        )
    }
}

/**
 * Pure JVM-testable Excel sheet row parser for Balaghat reports.
 */
object ExcelRowParser {

    private data class ColumnMap(
        val headerRowIndex: Int,
        val dateCol: Int = -1,
        val timeCol: Int = -1,
        val typeCol: Int = -1,
        val sourceCol: Int = -1,
        val titleCol: Int = -1,
        val descriptionCol: Int = -1,
        val coordinatesCol: Int = -1,
        val latCol: Int = -1,
        val lonCol: Int = -1,
        val locationNameCol: Int = -1
    ) {
        val recognizedCount: Int
            get() = listOf(
                dateCol, timeCol, typeCol, sourceCol,
                titleCol, descriptionCol, coordinatesCol, latCol, lonCol
            ).count { it >= 0 }
    }

    private val DATE_PATTERNS = listOf(
        DateTimeFormatter.ofPattern("yyyy/M/d", Locale.US),
        DateTimeFormatter.ofPattern("yyyy-M-d", Locale.US),
        DateTimeFormatter.ofPattern("yyyy.M.d", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("d-M-yyyy", Locale.US)
    )

    private val TIME_PATTERNS = listOf(
        DateTimeFormatter.ofPattern("H:mm[:ss]", Locale.US),
        DateTimeFormatter.ofPattern("h:mm[:ss] a", Locale.US)
    )

    private val TRAILING_BADGE_REGEX = Regex("""\s*\[(DD|DDM|DMS|UTM|MGRS|LINK)]\s*$""", RegexOption.IGNORE_CASE)
    private val NAMED_PARENS_REGEX = Regex("""^(.+?)\s*\(([^()]+)\)\s*$""")

    fun parseStream(
        inputStream: InputStream,
        untitledLabel: String,
        defaultDate: LocalDate = LocalDate.now()
    ): ExcelParseOutput {
        val sheet = XlsxReader.readFirstSheet(inputStream)
        val columnMap = detectHeaderRow(sheet.rows)
            ?: error("Unrecognized Excel columns in worksheet")

        val parsedRows = mutableListOf<ParsedExcelReportRow>()
        var skippedEmpty = 0

        for (rIdx in (columnMap.headerRowIndex + 1) until sheet.rows.size) {
            val cells = sheet.rows[rIdx]
            if (cells.all { it.isBlank() }) {
                skippedEmpty++
                continue
            }

            fun cell(col: Int): String = if (col in cells.indices) cells[col].trim() else ""

            val rawTitle = cell(columnMap.titleCol)
            val description = cell(columnMap.descriptionCol)
            val rawType = cell(columnMap.typeCol).ifBlank { null }
            val rawSource = cell(columnMap.sourceCol).ifBlank { null }
            val rawCoords = cell(columnMap.coordinatesCol)
            val rawLat = cell(columnMap.latCol)
            val rawLon = cell(columnMap.lonCol)
            val rawLocName = cell(columnMap.locationNameCol).ifBlank { null }

            val locations = buildList {
                if (rawCoords.isNotBlank()) {
                    addAll(parseCoordinatesCell(rawCoords))
                }
                if (rawLat.isNotBlank() && rawLon.isNotBlank()) {
                    val lat = CoordinatesUtils.parseNumber(rawLat)
                    val lon = CoordinatesUtils.parseNumber(rawLon)
                    if (lat != null && lon != null &&
                        CoordinatesUtils.isValidLatitude(lat) &&
                        CoordinatesUtils.isValidLongitude(lon)
                    ) {
                        val duplicate = any { CoordinatesUtils.isNearEqual(it.latitude, it.longitude, lat, lon) }
                        if (!duplicate) {
                            add(
                                ReportLocation(
                                    latitude = lat,
                                    longitude = lon,
                                    name = rawLocName,
                                    formatKind = CoordinateFormatKind.DD,
                                    formattedText = CoordinatesUtils.formatDd(lat, lon)
                                )
                            )
                        }
                    }
                }
            }

            val cleanTitle = if (rawTitle == untitledLabel) "" else rawTitle
            if (cleanTitle.isBlank() && description.isBlank() && locations.isEmpty()) {
                skippedEmpty++
                continue
            }

            val (date, timeFromDateCell) = parseDateAndOptionalTime(cell(columnMap.dateCol))
            val time = parseTime(cell(columnMap.timeCol)) ?: timeFromDateCell ?: LocalTime.MIDNIGHT
            val timestamp = DateTimeUtils.toEpochMillis(date ?: defaultDate, time)

            parsedRows.add(
                ParsedExcelReportRow(
                    title = cleanTitle,
                    description = description,
                    typeName = rawType,
                    sourceName = rawSource,
                    reportDateMillis = timestamp,
                    locations = locations
                )
            )
        }

        return ExcelParseOutput(
            sheetName = sheet.sheetName,
            rows = parsedRows,
            skippedEmptyRows = skippedEmpty
        )
    }

    private fun detectHeaderRow(rows: List<List<String>>): ColumnMap? {
        val searchLimit = minOf(rows.size, 8)
        var best: ColumnMap? = null
        for (rowIdx in 0 until searchLimit) {
            val row = rows[rowIdx]
            if (row.all { it.isBlank() }) continue
            var map = ColumnMap(headerRowIndex = rowIdx)
            row.forEachIndexed { colIdx, rawHeader ->
                val h = normalizeDigits(rawHeader).trim().lowercase(Locale.US)
                if (h.isEmpty()) return@forEachIndexed
                when {
                    map.dateCol < 0 && h in setOf("التاريخ", "تاريخ", "تاريخ البلاغ", "date", "report date") ->
                        map = map.copy(dateCol = colIdx)
                    map.timeCol < 0 && h in setOf("الوقت", "وقت", "الساعة", "time", "report time") ->
                        map = map.copy(timeCol = colIdx)
                    map.typeCol < 0 && h in setOf("النوع", "نوع", "نوع البلاغ", "الفئة", "type", "category", "report type") ->
                        map = map.copy(typeCol = colIdx)
                    map.sourceCol < 0 && h in setOf("المصدر", "مصدر", "الجهة", "source") ->
                        map = map.copy(sourceCol = colIdx)
                    map.titleCol < 0 && h in setOf("العنوان", "عنوان", "الموضوع", "title", "subject") ->
                        map = map.copy(titleCol = colIdx)
                    map.descriptionCol < 0 && h in setOf("التفاصيل", "تفاصيل", "الوصف", "وصف", "النص", "الملاحظات", "description", "details", "notes", "body") ->
                        map = map.copy(descriptionCol = colIdx)
                    map.coordinatesCol < 0 && h in setOf("الإحداثيات", "الاحداثيات", "إحداثيات", "احداثيات", "الموقع", "المواقع", "coordinates", "coords", "location", "locations") ->
                        map = map.copy(coordinatesCol = colIdx)
                    map.latCol < 0 && h in setOf("خط العرض", "العرض", "latitude", "lat") ->
                        map = map.copy(latCol = colIdx)
                    map.lonCol < 0 && h in setOf("خط الطول", "الطول", "longitude", "lon", "lng") ->
                        map = map.copy(lonCol = colIdx)
                    map.locationNameCol < 0 && h in setOf("اسم الموقع", "اسم الإحداثيات", "اسم الاحداثيات", "location name") ->
                        map = map.copy(locationNameCol = colIdx)
                }
            }
            if (map.recognizedCount >= 1 && (best == null || map.recognizedCount > best.recognizedCount)) {
                best = map
            }
        }
        return best
    }

    fun parseCoordinatesCell(rawCell: String): List<ReportLocation> {
        if (rawCell.isBlank()) return emptyList()
        val segments = rawCell.split('|', '\n', '؛')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val result = mutableListOf<ReportLocation>()
        for (segment in segments) {
            var remaining = segment
            var explicitFormat: CoordinateFormatKind? = null

            val badgeMatch = TRAILING_BADGE_REGEX.find(remaining)
            if (badgeMatch != null) {
                explicitFormat = CoordinateFormatKind.fromRaw(badgeMatch.groupValues[1])
                remaining = remaining.removeRange(badgeMatch.range).trim()
            }

            val namedMatch = NAMED_PARENS_REGEX.matchEntire(remaining)
            if (namedMatch != null) {
                val candidateName = namedMatch.groupValues[1].trim().ifBlank { null }
                val innerCoord = namedMatch.groupValues[2].trim()
                val parsed = CoordinatesUtils.parseAny(innerCoord)
                if (parsed != null) {
                    val format = explicitFormat ?: parsed.formatKind
                    val formatted = if (format == CoordinateFormatKind.LINK) {
                        CoordinatesUtils.format(parsed.latitude, parsed.longitude)
                    } else {
                        innerCoord
                    }
                    if (result.none { CoordinatesUtils.isNearEqual(it.latitude, it.longitude, parsed.latitude, parsed.longitude) }) {
                        result.add(
                            ReportLocation(
                                latitude = parsed.latitude,
                                longitude = parsed.longitude,
                                name = candidateName,
                                formatKind = format,
                                formattedText = formatted
                            )
                        )
                    }
                    continue
                }
            }

            val singleParsed = CoordinatesUtils.parseAny(remaining)
            if (singleParsed != null) {
                val format = explicitFormat ?: singleParsed.formatKind
                val formatted = if (format == CoordinateFormatKind.LINK) {
                    CoordinatesUtils.format(singleParsed.latitude, singleParsed.longitude)
                } else {
                    remaining
                }
                if (result.none { CoordinatesUtils.isNearEqual(it.latitude, it.longitude, singleParsed.latitude, singleParsed.longitude) }) {
                    result.add(
                        ReportLocation(
                            latitude = singleParsed.latitude,
                            longitude = singleParsed.longitude,
                            name = null,
                            formatKind = format,
                            formattedText = formatted
                        )
                    )
                }
                continue
            }

            // Fallback multi-extract within the segment
            CoordinatesUtils.extractFromText(remaining).forEach { ext ->
                if (result.none { CoordinatesUtils.isNearEqual(it.latitude, it.longitude, ext.latitude, ext.longitude) }) {
                    result.add(
                        ReportLocation(
                            latitude = ext.latitude,
                            longitude = ext.longitude,
                            name = null,
                            formatKind = explicitFormat ?: ext.formatKind,
                            formattedText = if (ext.formatKind == CoordinateFormatKind.LINK) {
                                CoordinatesUtils.format(ext.latitude, ext.longitude)
                            } else {
                                ext.rawText
                            }
                        )
                    )
                }
            }
        }
        return result
    }

    private fun parseDateAndOptionalTime(raw: String): Pair<LocalDate?, LocalTime?> {
        val text = normalizeDigits(raw).trim()
        if (text.isEmpty()) return null to null

        // Check combined date + time strings like "2026/11/29 14:30" or ISO
        val parts = text.split(Regex("[T\\s]+"), limit = 2)
        if (parts.size == 2) {
            val d = parseOnlyDate(parts[0])
            val t = parseTime(parts[1])
            if (d != null) return d to t
        }
        return parseOnlyDate(text) to null
    }

    private fun parseOnlyDate(raw: String): LocalDate? {
        val clean = normalizeDigits(raw).trim()
        if (clean.isEmpty()) return null
        for (fmt in DATE_PATTERNS) {
            runCatching { LocalDate.parse(clean, fmt) }.getOrNull()?.let { return it }
        }
        return runCatching { LocalDate.parse(clean) }.getOrNull()
    }

    private fun parseTime(raw: String): LocalTime? {
        var clean = normalizeDigits(raw).trim()
        if (clean.isEmpty()) return null
        clean = clean
            .replace("ص", "AM")
            .replace("صباحاً", "AM")
            .replace("صباحا", "AM")
            .replace("م", "PM")
            .replace("مساءً", "PM")
            .replace("مساءا", "PM")
            .uppercase(Locale.US)
        for (fmt in TIME_PATTERNS) {
            runCatching { LocalTime.parse(clean, fmt) }.getOrNull()?.let { return it }
        }
        return runCatching { LocalTime.parse(clean) }.getOrNull()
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

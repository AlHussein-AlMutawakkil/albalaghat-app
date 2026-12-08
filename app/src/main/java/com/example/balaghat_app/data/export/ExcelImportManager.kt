package com.example.balaghat_app.data.export

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.balaghat_app.data.local.db.BalaghatDatabase
import com.example.balaghat_app.data.local.db.dao.ClassificationDao
import com.example.balaghat_app.data.local.db.dao.LocationDao
import com.example.balaghat_app.data.local.db.dao.PrimarySourceDao
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.dao.SourceDao
import com.example.balaghat_app.data.local.db.dao.TypeDao
import com.example.balaghat_app.data.local.db.entity.ClassificationEntity
import com.example.balaghat_app.data.local.db.entity.LocationEntity
import com.example.balaghat_app.data.local.db.entity.PrimarySourceEntity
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class ExcelColumnRole {
    IGNORE,
    TITLE,
    DESCRIPTION,
    APPEND_DESCRIPTION,
    TYPE,
    SOURCE,
    PRIMARY_SOURCE,
    CLASSIFICATION,
    DATE,
    TIME,
    COORDINATES,
    LATITUDE,
    LONGITUDE,
    LOCATION_NAME
}

data class ExcelImportConfig(
    val sheetIndex: Int = 0,
    val headerRowIndex: Int = 0,
    val hasHeaderRow: Boolean = true,
    val columnRoles: List<ExcelColumnRole> = emptyList(),
    val mergeUnmappedIntoDescription: Boolean = false,
    val extractCoordsFromDescription: Boolean = true
)

data class ExcelImportContext(
    val untitledLabel: String,
    val sheets: List<XlsxSheetData>,
    val existingSignatures: Set<Triple<String, String, Long>>,
    val existingTypeKeys: Set<String>,
    val existingSourceKeys: Set<String>,
    val existingPrimarySourceKeys: Set<String> = emptySet(),
    val existingClassificationKeys: Set<String> = emptySet()
)

data class ParsedExcelReportRow(
    val title: String,
    val description: String,
    val typeName: String?,
    val sourceName: String?,
    val primarySourceName: String? = null,
    val classificationName: String? = null,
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
    val newPrimarySourcesCount: Int = 0,
    val newClassificationsCount: Int = 0,
    val skippedRowsCount: Int,
    val initialConfig: ExcelImportConfig,
    val hasAnyWorkbookData: Boolean,
    internal val importContext: ExcelImportContext,
    internal val parsedOutput: ExcelParseOutput
) {
    fun rebuildWithConfig(config: ExcelImportConfig): ExcelImportPreview =
        ExcelRowParser.buildPreview(importContext, config)
}

data class ExcelImportResult(
    val importedCount: Int,
    val skippedDuplicatesCount: Int,
    val importedLocationsCount: Int,
    val createdTypesCount: Int,
    val createdSourcesCount: Int,
    val createdPrimarySourcesCount: Int = 0,
    val createdClassificationsCount: Int = 0
)

@Singleton
class ExcelImportManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: BalaghatDatabase,
    private val reportDao: ReportDao,
    private val typeDao: TypeDao,
    private val sourceDao: SourceDao,
    private val primarySourceDao: PrimarySourceDao,
    private val classificationDao: ClassificationDao,
    private val locationDao: LocationDao
) {

    suspend fun inspectExcel(
        sourceUri: Uri,
        untitledLabel: String
    ): ExcelImportPreview = withContext(Dispatchers.IO) {
        val sheets = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            XlsxReader.readAllSheets(input)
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
        val existingPrimarySourceKeys = primarySourceDao.getAll().mapTo(HashSet()) { it.name.trim().lowercase() }
        val existingClassificationKeys = classificationDao.getAll().mapTo(HashSet()) { it.name.trim().lowercase() }

        val initialSheetIndex = sheets.indexOfFirst { sheet ->
            sheet.rows.any { row -> row.any { it.isNotBlank() } }
        }.coerceAtLeast(0)

        val importContext = ExcelImportContext(
            untitledLabel = untitledLabel,
            sheets = sheets,
            existingSignatures = existingSignatures,
            existingTypeKeys = existingTypeKeys,
            existingSourceKeys = existingSourceKeys,
            existingPrimarySourceKeys = existingPrimarySourceKeys,
            existingClassificationKeys = existingClassificationKeys
        )
        val initialConfig = ExcelRowParser.suggestInitialConfig(
            sheet = sheets[initialSheetIndex],
            sheetIndex = initialSheetIndex
        )
        ExcelRowParser.buildPreview(importContext, initialConfig)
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
        val existingPrimarySources = primarySourceDao.getAll()
        val existingClassifications = classificationDao.getAll()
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
        var createdPrimarySourcesCount = 0
        var createdClassificationsCount = 0

        database.withTransaction {
            val typeIdByKey = existingTypes.associate { it.name.trim().lowercase() to it.id }.toMutableMap()
            val sourceIdByKey = existingSources.associate { it.name.trim().lowercase() to it.id }.toMutableMap()
            val primarySourceIdByKey = existingPrimarySources.associate { it.name.trim().lowercase() to it.id }.toMutableMap()
            val classificationIdByKey = existingClassifications.associate { it.name.trim().lowercase() to it.id }.toMutableMap()

            for (row in rows) {
                val sig = Triple(row.title.trim(), row.description.trim(), row.reportDateMillis)
                if (skipDuplicates && !existingSignatures.add(sig)) {
                    skippedDuplicatesCount++
                    continue
                }

                val typeId = row.typeName?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                    val key = raw.lowercase()
                    typeIdByKey[key] ?: typeDao.insert(ReportTypeEntity(id = 0L, name = raw, color = null)).also {
                        typeIdByKey[key] = it
                        createdTypesCount++
                    }
                }

                val sourceId = row.sourceName?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                    val key = raw.lowercase()
                    sourceIdByKey[key] ?: sourceDao.insert(ReportSourceEntity(id = 0L, name = raw, color = null)).also {
                        sourceIdByKey[key] = it
                        createdSourcesCount++
                    }
                }

                val primarySourceId = row.primarySourceName?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                    val key = raw.lowercase()
                    primarySourceIdByKey[key] ?: primarySourceDao.insert(PrimarySourceEntity(id = 0L, name = raw, color = null)).also {
                        primarySourceIdByKey[key] = it
                        createdPrimarySourcesCount++
                    }
                }

                val classificationId = row.classificationName?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
                    val key = raw.lowercase()
                    classificationIdByKey[key] ?: classificationDao.insert(ClassificationEntity(id = 0L, name = raw, color = null)).also {
                        classificationIdByKey[key] = it
                        createdClassificationsCount++
                    }
                }

                val reportId = reportDao.insert(
                    ReportEntity(
                        id = 0L,
                        typeId = typeId,
                        sourceId = sourceId,
                        primarySourceId = primarySourceId,
                        classificationId = classificationId,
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
            createdSourcesCount = createdSourcesCount,
            createdPrimarySourcesCount = createdPrimarySourcesCount,
            createdClassificationsCount = createdClassificationsCount
        )
    }
}

/**
 * Pure JVM-testable Excel sheet parser with flexible header normalization,
 * content-based column role inference, unmapped-column merging, and manual mapping support.
 */
object ExcelRowParser {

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

    private val EXACT_ROLE_BY_HEADER: Map<String, ExcelColumnRole> = mapOf(
        "التاريخ" to ExcelColumnRole.DATE,
        "تاريخ" to ExcelColumnRole.DATE,
        "تاريخ البلاغ" to ExcelColumnRole.DATE,
        "تاريخ الحدث" to ExcelColumnRole.DATE,
        "اليوم" to ExcelColumnRole.DATE,
        "date" to ExcelColumnRole.DATE,
        "report date" to ExcelColumnRole.DATE,

        "الوقت" to ExcelColumnRole.TIME,
        "وقت" to ExcelColumnRole.TIME,
        "الساعه" to ExcelColumnRole.TIME,
        "ساعه" to ExcelColumnRole.TIME,
        "توقيت" to ExcelColumnRole.TIME,
        "time" to ExcelColumnRole.TIME,
        "report time" to ExcelColumnRole.TIME,

        "النوع" to ExcelColumnRole.TYPE,
        "نوع" to ExcelColumnRole.TYPE,
        "نوع البلاغ" to ExcelColumnRole.TYPE,
        "الفئه" to ExcelColumnRole.TYPE,
        "type" to ExcelColumnRole.TYPE,
        "category" to ExcelColumnRole.TYPE,
        "report type" to ExcelColumnRole.TYPE,

        "مصدر المعلومه" to ExcelColumnRole.SOURCE,
        "مصادر المعلومه" to ExcelColumnRole.SOURCE,
        "info source" to ExcelColumnRole.SOURCE,
        "information source" to ExcelColumnRole.SOURCE,

        "المصدر" to ExcelColumnRole.PRIMARY_SOURCE,
        "مصدر" to ExcelColumnRole.PRIMARY_SOURCE,
        "الجهه" to ExcelColumnRole.PRIMARY_SOURCE,
        "المبلغ" to ExcelColumnRole.PRIMARY_SOURCE,
        "الراصد" to ExcelColumnRole.PRIMARY_SOURCE,
        "source" to ExcelColumnRole.PRIMARY_SOURCE,
        "reporter" to ExcelColumnRole.PRIMARY_SOURCE,

        "تصنيف البلاغ" to ExcelColumnRole.CLASSIFICATION,
        "التصنيف" to ExcelColumnRole.CLASSIFICATION,
        "تصنيف" to ExcelColumnRole.CLASSIFICATION,
        "classification" to ExcelColumnRole.CLASSIFICATION,
        "report classification" to ExcelColumnRole.CLASSIFICATION,

        "اسم الموقع" to ExcelColumnRole.LOCATION_NAME,
        "اسم الاحداثيات" to ExcelColumnRole.LOCATION_NAME,
        "اسم الاحداثيه" to ExcelColumnRole.LOCATION_NAME,
        "اسم النقطه" to ExcelColumnRole.LOCATION_NAME,
        "location name" to ExcelColumnRole.LOCATION_NAME,

        "العنوان" to ExcelColumnRole.TITLE,
        "عنوان" to ExcelColumnRole.TITLE,
        "الموضوع" to ExcelColumnRole.TITLE,
        "الاسم" to ExcelColumnRole.TITLE,
        "title" to ExcelColumnRole.TITLE,
        "subject" to ExcelColumnRole.TITLE,

        "التفاصيل" to ExcelColumnRole.DESCRIPTION,
        "تفاصيل" to ExcelColumnRole.DESCRIPTION,
        "الوصف" to ExcelColumnRole.DESCRIPTION,
        "وصف" to ExcelColumnRole.DESCRIPTION,
        "النص" to ExcelColumnRole.DESCRIPTION,
        "نص البلاغ" to ExcelColumnRole.DESCRIPTION,
        "المضمون" to ExcelColumnRole.DESCRIPTION,
        "البيان" to ExcelColumnRole.DESCRIPTION,
        "الملاحظات" to ExcelColumnRole.DESCRIPTION,
        "ملاحظات" to ExcelColumnRole.DESCRIPTION,
        "الحدث" to ExcelColumnRole.DESCRIPTION,
        "description" to ExcelColumnRole.DESCRIPTION,
        "details" to ExcelColumnRole.DESCRIPTION,
        "notes" to ExcelColumnRole.DESCRIPTION,
        "body" to ExcelColumnRole.DESCRIPTION,
        "content" to ExcelColumnRole.DESCRIPTION,

        "الاحداثيات" to ExcelColumnRole.COORDINATES,
        "احداثيات" to ExcelColumnRole.COORDINATES,
        "احداثيه" to ExcelColumnRole.COORDINATES,
        "الموقع" to ExcelColumnRole.COORDINATES,
        "المواقع" to ExcelColumnRole.COORDINATES,
        "رابط الموقع" to ExcelColumnRole.COORDINATES,
        "coordinates" to ExcelColumnRole.COORDINATES,
        "coords" to ExcelColumnRole.COORDINATES,
        "coordinate" to ExcelColumnRole.COORDINATES,
        "location" to ExcelColumnRole.COORDINATES,
        "locations" to ExcelColumnRole.COORDINATES,
        "gps" to ExcelColumnRole.COORDINATES,

        "خط العرض" to ExcelColumnRole.LATITUDE,
        "العرض" to ExcelColumnRole.LATITUDE,
        "latitude" to ExcelColumnRole.LATITUDE,
        "lat" to ExcelColumnRole.LATITUDE,

        "خط الطول" to ExcelColumnRole.LONGITUDE,
        "الطول" to ExcelColumnRole.LONGITUDE,
        "longitude" to ExcelColumnRole.LONGITUDE,
        "lon" to ExcelColumnRole.LONGITUDE,
        "lng" to ExcelColumnRole.LONGITUDE
    )

    fun parseStream(
        inputStream: InputStream,
        untitledLabel: String,
        defaultDate: LocalDate = LocalDate.now()
    ): ExcelParseOutput {
        val sheet = XlsxReader.readFirstSheet(inputStream)
        val config = suggestInitialConfig(sheet, sheetIndex = 0)
        return parseSheet(sheet, config, untitledLabel, defaultDate)
    }

    fun suggestInitialConfig(
        sheet: XlsxSheetData,
        sheetIndex: Int = 0
    ): ExcelImportConfig {
        val maxCols = sheet.rows.maxOfOrNull { it.size } ?: 0
        if (maxCols == 0) {
            return ExcelImportConfig(sheetIndex = sheetIndex)
        }

        val firstNonEmptyIdx = sheet.rows.indexOfFirst { row -> row.any { it.isNotBlank() } }
            .coerceAtLeast(0)

        var headerMatchCount = 0
        var bestHeaderIdx = firstNonEmptyIdx
        var bestRoles = MutableList(maxCols) { ExcelColumnRole.IGNORE }

        val searchLimit = minOf(sheet.rows.size, 8)
        for (rowIdx in firstNonEmptyIdx until searchLimit) {
            val row = sheet.rows[rowIdx]
            if (row.all { it.isBlank() }) continue
            if (rowLooksLikeCoordinateOrDateData(row)) continue

            val candidateRoles = MutableList(maxCols) { ExcelColumnRole.IGNORE }
            val usedSingletonRoles = mutableSetOf<ExcelColumnRole>()
            var matched = 0

            row.forEachIndexed { colIdx, rawHeader ->
                val guessed = matchHeaderRole(rawHeader)
                if (guessed != null && guessed !in usedSingletonRoles) {
                    candidateRoles[colIdx] = guessed
                    usedSingletonRoles.add(guessed)
                    matched++
                }
            }

            if (matched > headerMatchCount) {
                headerMatchCount = matched
                bestHeaderIdx = rowIdx
                bestRoles = candidateRoles
            }
        }

        val hasHeaderRow = if (headerMatchCount > 0) {
            true
        } else {
            looksLikeArbitraryHeaderRow(sheet.rows, firstNonEmptyIdx)
        }
        val effectiveHeaderIdx = if (hasHeaderRow) bestHeaderIdx else 0
        val dataStartIdx = if (hasHeaderRow) effectiveHeaderIdx + 1 else firstNonEmptyIdx

        inferMissingRolesFromContent(
            rows = sheet.rows,
            startRowIdx = dataStartIdx,
            roles = bestRoles
        )

        val unmappedNonEmptyCols = bestRoles.indices.count { colIdx ->
            bestRoles[colIdx] == ExcelColumnRole.IGNORE &&
                (dataStartIdx until sheet.rows.size).any { r ->
                    sheet.rows[r].getOrNull(colIdx)?.isNotBlank() == true
                }
        }

        return ExcelImportConfig(
            sheetIndex = sheetIndex,
            headerRowIndex = effectiveHeaderIdx,
            hasHeaderRow = hasHeaderRow,
            columnRoles = bestRoles,
            mergeUnmappedIntoDescription = headerMatchCount <= 2 && unmappedNonEmptyCols > 0,
            extractCoordsFromDescription = true
        )
    }

    fun buildPreview(
        context: ExcelImportContext,
        config: ExcelImportConfig,
        defaultDate: LocalDate = LocalDate.now()
    ): ExcelImportPreview {
        val safeSheetIndex = config.sheetIndex.coerceIn(0, (context.sheets.size - 1).coerceAtLeast(0))
        val sheet = context.sheets.getOrNull(safeSheetIndex)
            ?: XlsxSheetData(sheetName = "Sheet1", rows = emptyList())
        val parsed = parseSheet(sheet, config.copy(sheetIndex = safeSheetIndex), context.untitledLabel, defaultDate)

        var duplicateCount = 0
        val newTypes = hashSetOf<String>()
        val newSources = hashSetOf<String>()
        val newPrimarySources = hashSetOf<String>()
        val newClassifications = hashSetOf<String>()
        var totalLocations = 0

        for (row in parsed.rows) {
            val sig = Triple(row.title.trim(), row.description.trim(), row.reportDateMillis)
            if (sig in context.existingSignatures) {
                duplicateCount++
            }
            row.typeName?.trim()?.takeIf { it.isNotEmpty() }?.let { tName ->
                val key = tName.lowercase()
                if (key !in context.existingTypeKeys) newTypes.add(key)
            }
            row.sourceName?.trim()?.takeIf { it.isNotEmpty() }?.let { sName ->
                val key = sName.lowercase()
                if (key !in context.existingSourceKeys) newSources.add(key)
            }
            row.primarySourceName?.trim()?.takeIf { it.isNotEmpty() }?.let { pName ->
                val key = pName.lowercase()
                if (key !in context.existingPrimarySourceKeys) newPrimarySources.add(key)
            }
            row.classificationName?.trim()?.takeIf { it.isNotEmpty() }?.let { cName ->
                val key = cName.lowercase()
                if (key !in context.existingClassificationKeys) newClassifications.add(key)
            }
            totalLocations += row.locations.size
        }

        val hasAnyData = context.sheets.any { s -> s.rows.any { row -> row.any { it.isNotBlank() } } }

        return ExcelImportPreview(
            sheetName = parsed.sheetName,
            validReportsCount = parsed.rows.size,
            duplicateReportsCount = duplicateCount,
            locationsCount = totalLocations,
            newTypesCount = newTypes.size,
            newSourcesCount = newSources.size,
            newPrimarySourcesCount = newPrimarySources.size,
            newClassificationsCount = newClassifications.size,
            skippedRowsCount = parsed.skippedEmptyRows,
            initialConfig = config.copy(sheetIndex = safeSheetIndex),
            hasAnyWorkbookData = hasAnyData,
            importContext = context,
            parsedOutput = parsed
        )
    }

    fun parseSheet(
        sheet: XlsxSheetData,
        config: ExcelImportConfig,
        untitledLabel: String,
        defaultDate: LocalDate = LocalDate.now()
    ): ExcelParseOutput {
        val headerRow = if (config.hasHeaderRow && config.headerRowIndex in sheet.rows.indices) {
            sheet.rows[config.headerRowIndex]
        } else {
            emptyList()
        }
        val startRow = if (config.hasHeaderRow) config.headerRowIndex + 1 else 0
        val parsedRows = mutableListOf<ParsedExcelReportRow>()
        var skippedEmpty = 0

        for (rIdx in startRow until sheet.rows.size) {
            val cells = sheet.rows[rIdx]
            if (cells.all { it.isBlank() }) {
                skippedEmpty++
                continue
            }

            var title = ""
            var typeName: String? = null
            var sourceName: String? = null
            var primarySourceName: String? = null
            var classificationName: String? = null
            var dateStr = ""
            var timeStr = ""
            var locName: String? = null
            val primaryDescParts = mutableListOf<String>()
            val appendDescParts = mutableListOf<String>()
            val coordCells = mutableListOf<String>()
            val latCells = mutableListOf<String>()
            val lonCells = mutableListOf<String>()

            val colLimit = maxOf(cells.size, config.columnRoles.size)
            for (cIdx in 0 until colLimit) {
                val cellVal = cells.getOrNull(cIdx)?.trim().orEmpty()
                if (cellVal.isEmpty()) continue
                val role = config.columnRoles.getOrNull(cIdx) ?: ExcelColumnRole.IGNORE
                val headerLabel = headerRow.getOrNull(cIdx)?.trim().orEmpty()

                when (role) {
                    ExcelColumnRole.TITLE -> if (title.isEmpty()) title = cellVal
                    ExcelColumnRole.DESCRIPTION -> primaryDescParts.add(cellVal)
                    ExcelColumnRole.APPEND_DESCRIPTION -> {
                        val line = if (headerLabel.isNotEmpty()) "$headerLabel: $cellVal" else cellVal
                        appendDescParts.add(line)
                    }
                    ExcelColumnRole.TYPE -> if (typeName == null) typeName = cellVal
                    ExcelColumnRole.SOURCE -> if (sourceName == null) sourceName = cellVal
                    ExcelColumnRole.PRIMARY_SOURCE -> if (primarySourceName == null) primarySourceName = cellVal
                    ExcelColumnRole.CLASSIFICATION -> if (classificationName == null) classificationName = cellVal
                    ExcelColumnRole.DATE -> if (dateStr.isEmpty()) dateStr = cellVal
                    ExcelColumnRole.TIME -> if (timeStr.isEmpty()) timeStr = cellVal
                    ExcelColumnRole.COORDINATES -> coordCells.add(cellVal)
                    ExcelColumnRole.LATITUDE -> latCells.add(cellVal)
                    ExcelColumnRole.LONGITUDE -> lonCells.add(cellVal)
                    ExcelColumnRole.LOCATION_NAME -> if (locName == null) locName = cellVal
                    ExcelColumnRole.IGNORE -> {
                        if (config.mergeUnmappedIntoDescription) {
                            val line = if (headerLabel.isNotEmpty()) "$headerLabel: $cellVal" else cellVal
                            appendDescParts.add(line)
                        }
                    }
                }
            }

            val description = (primaryDescParts + appendDescParts).joinToString("\n")
            val locations = mutableListOf<ReportLocation>()

            fun addLocationIfUnique(loc: ReportLocation) {
                val duplicate = locations.any {
                    CoordinatesUtils.isNearEqual(it.latitude, it.longitude, loc.latitude, loc.longitude)
                }
                if (!duplicate) {
                    locations.add(
                        if (loc.name == null && locName != null) loc.copy(name = locName) else loc
                    )
                }
            }

            for (rawCoords in coordCells) {
                parseCoordinatesCell(rawCoords).forEach(::addLocationIfUnique)
            }

            val pairCount = minOf(latCells.size, lonCells.size)
            for (pIdx in 0 until pairCount) {
                val lat = CoordinatesUtils.parseNumber(latCells[pIdx])
                val lon = CoordinatesUtils.parseNumber(lonCells[pIdx])
                if (lat != null && lon != null &&
                    CoordinatesUtils.isValidLatitude(lat) &&
                    CoordinatesUtils.isValidLongitude(lon)
                ) {
                    addLocationIfUnique(
                        ReportLocation(
                            latitude = lat,
                            longitude = lon,
                            name = locName,
                            formatKind = CoordinateFormatKind.DD,
                            formattedText = CoordinatesUtils.formatDd(lat, lon)
                        )
                    )
                }
            }

            if (config.extractCoordsFromDescription && description.isNotBlank()) {
                CoordinatesUtils.extractFromText(description).forEach { ext ->
                    addLocationIfUnique(
                        ReportLocation(
                            latitude = ext.latitude,
                            longitude = ext.longitude,
                            name = null,
                            formatKind = ext.formatKind,
                            formattedText = if (ext.formatKind == CoordinateFormatKind.LINK) {
                                CoordinatesUtils.format(ext.latitude, ext.longitude)
                            } else {
                                ext.rawText.ifBlank {
                                    CoordinatesUtils.formatByKind(ext.latitude, ext.longitude, ext.formatKind)
                                }
                            }
                        )
                    )
                }
            }

            val cleanTitle = if (title == untitledLabel) "" else title
            if (cleanTitle.isBlank() && description.isBlank() && locations.isEmpty()) {
                skippedEmpty++
                continue
            }

            val (date, timeFromDateCell) = parseDateAndOptionalTime(dateStr)
            val time = parseTime(timeStr) ?: timeFromDateCell ?: LocalTime.MIDNIGHT
            val timestamp = DateTimeUtils.toEpochMillis(date ?: defaultDate, time)

            parsedRows.add(
                ParsedExcelReportRow(
                    title = cleanTitle,
                    description = description,
                    typeName = typeName,
                    sourceName = sourceName,
                    primarySourceName = primarySourceName,
                    classificationName = classificationName,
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

    private fun matchHeaderRole(rawHeader: String): ExcelColumnRole? {
        val norm = normalizeHeaderText(rawHeader)
        if (norm.isEmpty()) return null
        EXACT_ROLE_BY_HEADER[norm]?.let { return it }

        return when {
            "اسم الموقع" in norm || "اسم الاحداث" in norm || "location name" in norm -> ExcelColumnRole.LOCATION_NAME
            "خط العرض" in norm || "latitude" in norm -> ExcelColumnRole.LATITUDE
            "خط الطول" in norm || "longitude" in norm -> ExcelColumnRole.LONGITUDE
            "احداث" in norm || "coord" in norm || "gps" in norm -> ExcelColumnRole.COORDINATES
            "تاريخ" in norm || "date" in norm -> ExcelColumnRole.DATE
            "وقت" in norm || "ساعه" in norm || "time" in norm -> ExcelColumnRole.TIME
            "مصدر المعلوم" in norm || "info source" in norm || "information source" in norm -> ExcelColumnRole.SOURCE
            "مصدر" in norm || "الجهه" in norm || "مبلغ" in norm || "source" in norm -> ExcelColumnRole.PRIMARY_SOURCE
            "تصنيف" in norm || "classification" in norm -> ExcelColumnRole.CLASSIFICATION
            "نوع" in norm || "category" in norm || "type" in norm -> ExcelColumnRole.TYPE
            "تفاصيل" in norm || "وصف" in norm || "مضمون" in norm || "ملاحظ" in norm ||
                "description" in norm || "detail" in norm || "note" in norm -> ExcelColumnRole.DESCRIPTION
            "عنوان" in norm || "موضوع" in norm || "title" in norm || "subject" in norm -> ExcelColumnRole.TITLE
            else -> null
        }
    }

    private fun rowLooksLikeCoordinateOrDateData(row: List<String>): Boolean =
        row.any { cell ->
            val trimmed = cell.trim()
            trimmed.isNotEmpty() && (
                parseDateAndOptionalTime(trimmed).first != null ||
                    parseTime(trimmed) != null ||
                    CoordinatesUtils.extractFromText(trimmed).isNotEmpty()
                )
        }

    private fun looksLikeArbitraryHeaderRow(
        rows: List<List<String>>,
        firstNonEmptyIdx: Int
    ): Boolean {
        val headerCandidate = rows.getOrNull(firstNonEmptyIdx) ?: return false
        val hasFollowingData = (firstNonEmptyIdx + 1 until rows.size).any { idx ->
            rows[idx].any { it.isNotBlank() }
        }
        if (!hasFollowingData) return false
        if (rowLooksLikeCoordinateOrDateData(headerCandidate)) return false
        val nonBlank = headerCandidate.map { it.trim() }.filter { it.isNotEmpty() }
        return nonBlank.isNotEmpty() && nonBlank.all { it.length <= 28 && !it.contains('\n') }
    }

    private fun inferMissingRolesFromContent(
        rows: List<List<String>>,
        startRowIdx: Int,
        roles: MutableList<ExcelColumnRole>
    ) {
        if (startRowIdx >= rows.size) return
        val sampleEnd = minOf(rows.size, startRowIdx + 15)
        val usedRoles = roles.filter { it != ExcelColumnRole.IGNORE }.toMutableSet()

        val textStats = mutableListOf<Triple<Int, Double, Int>>() // (colIdx, avgLen, nonBlankCount)
        for (colIdx in roles.indices) {
            if (roles[colIdx] != ExcelColumnRole.IGNORE) continue
            val samples = (startRowIdx until sampleEnd)
                .mapNotNull { r -> rows[r].getOrNull(colIdx)?.trim()?.takeIf { it.isNotEmpty() } }
            if (samples.isEmpty()) continue

            val dateMatches = samples.count { parseDateAndOptionalTime(it).first != null }
            val timeMatches = samples.count { parseTime(it) != null }
            val coordMatches = samples.count { isDedicatedCoordinatesCell(it) }
            val avgLen = samples.map { it.length }.average()

            when {
                ExcelColumnRole.DATE !in usedRoles && dateMatches * 2 >= samples.size -> {
                    roles[colIdx] = ExcelColumnRole.DATE
                    usedRoles.add(ExcelColumnRole.DATE)
                }
                ExcelColumnRole.TIME !in usedRoles && timeMatches * 2 >= samples.size -> {
                    roles[colIdx] = ExcelColumnRole.TIME
                    usedRoles.add(ExcelColumnRole.TIME)
                }
                ExcelColumnRole.COORDINATES !in usedRoles && coordMatches * 2 >= samples.size -> {
                    roles[colIdx] = ExcelColumnRole.COORDINATES
                    usedRoles.add(ExcelColumnRole.COORDINATES)
                }
                else -> textStats.add(Triple(colIdx, avgLen, samples.size))
            }
        }

        if (ExcelColumnRole.DESCRIPTION !in usedRoles && textStats.isNotEmpty()) {
            // Skip columns that look purely numeric (like row serial numbers) when picking text description
            val textCandidates = textStats.filter { (colIdx, _, _) ->
                val samples = (startRowIdx until sampleEnd)
                    .mapNotNull { r -> rows[r].getOrNull(colIdx)?.trim()?.takeIf { it.isNotEmpty() } }
                samples.any { it.toDoubleOrNull() == null }
            }
            val descPick = (textCandidates.ifEmpty { textStats }).maxByOrNull { it.second }
            if (descPick != null) {
                roles[descPick.first] = ExcelColumnRole.DESCRIPTION
                usedRoles.add(ExcelColumnRole.DESCRIPTION)
                textStats.removeAll { it.first == descPick.first }
            }
        }

        if (ExcelColumnRole.TITLE !in usedRoles && textStats.isNotEmpty()) {
            val shortTextPick = textStats
                .filter { (colIdx, avgLen, _) ->
                    val samples = (startRowIdx until sampleEnd)
                        .mapNotNull { r -> rows[r].getOrNull(colIdx)?.trim()?.takeIf { it.isNotEmpty() } }
                    avgLen <= 60.0 && samples.any { it.toDoubleOrNull() == null }
                }
                .minByOrNull { it.first }
            if (shortTextPick != null) {
                roles[shortTextPick.first] = ExcelColumnRole.TITLE
            }
        }
    }

    private fun normalizeHeaderText(raw: String): String {
        val digits = normalizeDigits(raw).trim().lowercase(Locale.US)
        if (digits.isEmpty()) return ""
        val sb = StringBuilder(digits.length)
        for (ch in digits) {
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى' -> sb.append('ي')
                in 'a'..'z', in '0'..'9', in '\u0621'..'\u064A' -> sb.append(ch)
                ' ', '_', '-', '/', '(', ')' -> sb.append(' ')
            }
        }
        return sb.toString().replace(Regex("""\s+"""), " ").trim()
    }

    private fun isDedicatedCoordinatesCell(rawCell: String): Boolean {
        if (rawCell.isBlank()) return false
        val segments = rawCell.split('|', '\n', '؛')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (segments.isEmpty()) return false

        return segments.all { segment ->
            var remaining = segment
            val badgeMatch = TRAILING_BADGE_REGEX.find(remaining)
            if (badgeMatch != null) {
                remaining = remaining.removeRange(badgeMatch.range).trim()
            }
            val inner = NAMED_PARENS_REGEX.matchEntire(remaining)
                ?.groupValues?.getOrNull(2)?.trim()
                ?: remaining
            if (inner.isEmpty()) return@all false

            val extracted = CoordinatesUtils.extractFromText(inner)
            if (extracted.isNotEmpty()) {
                val coveredChars = extracted.sumOf { it.rawText.length }
                (inner.length - coveredChars) <= 10
            } else {
                CoordinatesUtils.parseAny(inner) != null
            }
        }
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

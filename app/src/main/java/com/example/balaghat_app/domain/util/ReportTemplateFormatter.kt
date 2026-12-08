package com.example.balaghat_app.domain.util

import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.DEFAULT_SHARE_TEMPLATE_ID
import com.example.balaghat_app.domain.model.Report
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportPrimarySource
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.model.SavedShareTemplate
import java.util.Locale

/**
 * Flexible template engine for formatting reports for Copy, Share, and Post-save Preview.
 * Supports Arabic & English variable tokens, conditional `[ ... {var} ... ]` blocks,
 * smart line cleanup when variables are empty, and customizable per-location formatting.
 */
object ReportTemplateFormatter {

    const val DEFAULT_TEMPLATE_ID = DEFAULT_SHARE_TEMPLATE_ID
    const val DEFAULT_LOCATION_TEMPLATE = "[{الصيغة}: ][{الاسم} · ]{الإحداثيات}"
    const val DEFAULT_LOCATIONS_SEPARATOR = "\n"

    val DEFAULT_TEMPLATE_AR: String = """
        {العنوان}
        [{التصنيفات} · ]{التاريخ} {الوقت}
        {المواقع}

        {التفاصيل}
    """.trimIndent()

    val DEFAULT_TEMPLATE_EN: String = """
        {title}
        [{tags} · ]{date} {time}
        {locations}

        {details}
    """.trimIndent()

    private val PLACEHOLDER_REGEX = Regex("""\{([^{}\r\n]+)\}""")
    private val CONDITIONAL_BLOCK_REGEX = Regex("""\[([^\]\[]*\{[^{}\r\n]+\}[^\]\[]*)\]""")

    fun defaultTemplate(language: AppLanguage): String =
        if (language == AppLanguage.ENGLISH) DEFAULT_TEMPLATE_EN else DEFAULT_TEMPLATE_AR

    fun allTemplates(
        preferences: AppPreferences,
        defaultName: String
    ): List<SavedShareTemplate> {
        val defaultBody = preferences.shareTemplate.takeIf { it.isNotBlank() }
            ?: defaultTemplate(preferences.language)
        return buildList {
            add(
                SavedShareTemplate(
                    id = DEFAULT_TEMPLATE_ID,
                    name = defaultName,
                    bodyTemplate = defaultBody,
                    isDefault = true
                )
            )
            addAll(preferences.customShareTemplates)
        }
    }

    fun resolveActiveReportTemplate(
        preferences: AppPreferences,
        templateIdOverride: String? = null
    ): String {
        val targetId = templateIdOverride ?: preferences.activeShareTemplateId
        if (targetId != DEFAULT_TEMPLATE_ID) {
            val custom = preferences.customShareTemplates.firstOrNull { it.id == targetId }
            if (custom != null && custom.bodyTemplate.isNotBlank()) {
                return custom.bodyTemplate
            }
        }
        return preferences.shareTemplate.takeIf { it.isNotBlank() }
            ?: defaultTemplate(preferences.language)
    }

    fun resolveActiveLocationTemplate(preferences: AppPreferences): String =
        preferences.shareLocationTemplate.takeIf { it.isNotBlank() }
            ?: DEFAULT_LOCATION_TEMPLATE

    fun resolveActiveLocationsSeparator(preferences: AppPreferences): String =
        preferences.shareLocationsSeparator

    fun formatReport(
        details: ReportWithDetails,
        preferences: AppPreferences,
        untitledFallback: String,
        templateIdOverride: String? = null
    ): String {
        val locale = Locale.forLanguageTag(preferences.language.tag)
        val reportTemplate = resolveActiveReportTemplate(preferences, templateIdOverride)
        val locationTemplate = resolveActiveLocationTemplate(preferences)
        val locationsSep = resolveActiveLocationsSeparator(preferences)

        val formattedLocationsList = details.locations.mapIndexed { idx, loc ->
            formatLocation(loc = loc, index = idx + 1, locationTemplate = locationTemplate)
        }.filter { it.isNotBlank() }
        val locationsText = formattedLocationsList.joinToString(locationsSep)
        val rawCoordinatesText = details.locations.joinToString(locationsSep) {
            it.resolvedCoordinateText()
        }
        val mapLinksText = details.locations.joinToString(locationsSep) { loc ->
            googleMapsUrl(loc.latitude, loc.longitude)
        }
        val tagsText = listOfNotNull(
            details.type?.name?.trim()?.takeIf { it.isNotEmpty() },
            details.source?.name?.trim()?.takeIf { it.isNotEmpty() },
            details.primarySource?.name?.trim()?.takeIf { it.isNotEmpty() },
            details.classification?.name?.trim()?.takeIf { it.isNotEmpty() }
        ).joinToString(" · ")

        val reportDateText = DateTimeUtils.formatDate(details.report.reportDate)
        val reportTimeText = DateTimeUtils.formatTime(details.report.reportDate)
        val localDate = DateTimeUtils.toLocalDate(details.report.reportDate)
        val textualDate = DateTimeUtils.formatDateForInsert(
            date = localDate,
            format = com.example.balaghat_app.domain.model.InsertDateFormat.TEXTUAL_FULL,
            locale = locale
        )
        val shortDate = DateTimeUtils.formatDateForInsert(
            date = localDate,
            format = com.example.balaghat_app.domain.model.InsertDateFormat.TEXTUAL_SHORT,
            locale = locale
        )

        val rawValues = mapOf(
            "العنوان" to details.report.title.trim(),
            "title" to details.report.title.trim(),
            "العنوان_الذكي" to details.report.displayTitle(untitledFallback),
            "auto_title" to details.report.displayTitle(untitledFallback),
            "التفاصيل" to details.report.description.trim(),
            "الوصف" to details.report.description.trim(),
            "details" to details.report.description.trim(),
            "description" to details.report.description.trim(),
            "النوع" to details.type?.name.orEmpty().trim(),
            "type" to details.type?.name.orEmpty().trim(),
            "مصدر_المعلومة" to details.source?.name.orEmpty().trim(),
            "info_source" to details.source?.name.orEmpty().trim(),
            "المصدر" to details.primarySource?.name.orEmpty().trim(),
            "source" to details.primarySource?.name.orEmpty().trim(),
            "التصنيف" to details.classification?.name.orEmpty().trim(),
            "classification" to details.classification?.name.orEmpty().trim(),
            "التصنيفات" to tagsText,
            "tags" to tagsText,
            "التاريخ" to reportDateText,
            "date" to reportDateText,
            "التاريخ_المختصر" to shortDate,
            "التاريخ_مختصر" to shortDate,
            "date_short" to shortDate,
            "short_date" to shortDate,
            "التاريخ_النصي" to textualDate,
            "date_textual" to textualDate,
            "الوقت" to reportTimeText,
            "time" to reportTimeText,
            "المواقع" to locationsText,
            "الموقع" to locationsText,
            "locations" to locationsText,
            "location" to locationsText,
            "الإحداثيات" to rawCoordinatesText,
            "coordinates" to rawCoordinatesText,
            "روابط_المواقع" to mapLinksText,
            "map_links" to mapLinksText,
            "عدد_المواقع" to if (details.locations.isNotEmpty()) details.locations.size.toString() else "",
            "locations_count" to if (details.locations.isNotEmpty()) details.locations.size.toString() else "",
            "عدد_المرفقات" to if (details.attachments.isNotEmpty()) details.attachments.size.toString() else "",
            "attachments_count" to if (details.attachments.isNotEmpty()) details.attachments.size.toString() else ""
        )

        return evaluateTemplate(
            template = reportTemplate,
            values = rawValues,
            dropEmptyLines = true
        )
    }

    fun formatLocation(
        loc: ReportLocation,
        index: Int,
        locationTemplate: String
    ): String {
        val latStr = String.format(Locale.US, "%.6f", loc.latitude)
        val lonStr = String.format(Locale.US, "%.6f", loc.longitude)
        val coordText = loc.resolvedCoordinateText()
        val locName = loc.name?.trim().orEmpty()
        val link = googleMapsUrl(loc.latitude, loc.longitude)
        val values = mapOf(
            "الإحداثيات" to coordText,
            "الاحداثيات" to coordText,
            "coordinates" to coordText,
            "الاسم" to locName,
            "اسم_الموقع" to locName,
            "location_name" to locName,
            "الصيغة" to loc.formatKind.shortBadge(),
            "نوع_الصيغة" to loc.formatKind.shortBadge(),
            "format" to loc.formatKind.shortBadge(),
            "الرابط" to link,
            "link" to link,
            "خط_العرض" to latStr,
            "lat" to latStr,
            "خط_الطول" to lonStr,
            "lon" to lonStr,
            "الرقم" to index.toString(),
            "index" to index.toString()
        )
        return evaluateTemplate(
            template = locationTemplate,
            values = values,
            dropEmptyLines = true
        )
    }

    fun sampleReport(language: AppLanguage): ReportWithDetails {
        val now = System.currentTimeMillis()
        return if (language == AppLanguage.ENGLISH) {
            ReportWithDetails(
                report = Report(
                    id = 1L,
                    typeId = 1L,
                    sourceId = 1L,
                    primarySourceId = 1L,
                    classificationId = 1L,
                    title = "Main street power outage",
                    description = "Complete outage reported near the eastern intersection.",
                    reportDate = now
                ),
                type = ReportType(1L, "Maintenance"),
                source = ReportSource(1L, "Field patrol"),
                primarySource = ReportPrimarySource(1L, "Operations room"),
                classification = ReportClassification(1L, "Urgent"),
                locations = listOf(
                    ReportLocation(
                        id = 1L,
                        reportId = 1L,
                        latitude = 13.52020,
                        longitude = 43.99870,
                        name = "Sector A",
                        formatKind = CoordinateFormatKind.DD,
                        formattedText = "13.52020, 43.99870"
                    ),
                    ReportLocation(
                        id = 2L,
                        reportId = 1L,
                        latitude = 13.54110,
                        longitude = 44.01240,
                        name = "Sector B",
                        formatKind = CoordinateFormatKind.DD,
                        formattedText = "13.54110, 44.01240"
                    )
                ),
                attachments = emptyList()
            )
        } else {
            ReportWithDetails(
                report = Report(
                    id = 1L,
                    typeId = 1L,
                    sourceId = 1L,
                    primarySourceId = 1L,
                    classificationId = 1L,
                    title = "انقطاع كهرباء في الشارع العام",
                    description = "انقطاع تام للتيار بالقرب من التقاطع الشرقي.",
                    reportDate = now
                ),
                type = ReportType(1L, "صيانة"),
                source = ReportSource(1L, "رصد ميداني"),
                primarySource = ReportPrimarySource(1L, "غرفة العمليات"),
                classification = ReportClassification(1L, "عاجل"),
                locations = listOf(
                    ReportLocation(
                        id = 1L,
                        reportId = 1L,
                        latitude = 13.52020,
                        longitude = 43.99870,
                        name = "نقطة أ",
                        formatKind = CoordinateFormatKind.DD,
                        formattedText = "13.52020, 43.99870"
                    ),
                    ReportLocation(
                        id = 2L,
                        reportId = 1L,
                        latitude = 13.54110,
                        longitude = 44.01240,
                        name = "نقطة ب",
                        formatKind = CoordinateFormatKind.DD,
                        formattedText = "13.54110, 44.01240"
                    )
                ),
                attachments = emptyList()
            )
        }
    }

    private fun googleMapsUrl(lat: Double, lon: Double): String =
        String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", lat, lon)

    private fun evaluateTemplate(
        template: String,
        values: Map<String, String>,
        dropEmptyLines: Boolean
    ): String {
        val afterConditionals = resolveConditionalBlocks(template, values)
        val rawLines = afterConditionals.replace("\r\n", "\n").split('\n')
        val outLines = ArrayList<String>(rawLines.size)

        for (rawLine in rawLines) {
            val matches = PLACEHOLDER_REGEX.findAll(rawLine).toList()
            if (matches.isEmpty()) {
                if (rawLine.isNotBlank() || (outLines.isNotEmpty() && outLines.last().isNotBlank())) {
                    outLines.add(rawLine.trimEnd())
                }
                continue
            }

            var anyResolvedNonBlank = false
            val replaced = PLACEHOLDER_REGEX.replace(rawLine) { m ->
                val token = m.groupValues[1].trim()
                val value = values[token] ?: ""
                if (value.isNotBlank()) anyResolvedNonBlank = true
                value
            }

            if (!anyResolvedNonBlank && dropEmptyLines) {
                continue
            }

            val cleaned = cleanDanglingLineSeparators(replaced)
            if (cleaned.isNotBlank()) {
                outLines.add(cleaned)
            }
        }

        while (outLines.isNotEmpty() && outLines.first().isBlank()) outLines.removeAt(0)
        while (outLines.isNotEmpty() && outLines.last().isBlank()) outLines.removeAt(outLines.lastIndex)
        return outLines.joinToString("\n")
    }

    private fun resolveConditionalBlocks(
        input: String,
        values: Map<String, String>
    ): String {
        var current = input
        var iterations = 0
        while (iterations < 4) {
            var changed = false
            current = CONDITIONAL_BLOCK_REGEX.replace(current) { match ->
                changed = true
                val inner = match.groupValues[1]
                var hasNonBlank = false
                val substituted = PLACEHOLDER_REGEX.replace(inner) { tokenMatch ->
                    val token = tokenMatch.groupValues[1].trim()
                    val resolved = values[token] ?: ""
                    if (resolved.isNotBlank()) hasNonBlank = true
                    resolved
                }
                if (hasNonBlank) substituted else ""
            }
            if (!changed) break
            iterations++
        }
        return current
    }

    private fun cleanDanglingLineSeparators(multilineBlock: String): String {
        val cleaned = multilineBlock
            .replace("\r\n", "\n")
            .split('\n')
            .joinToString("\n") { singleLine -> cleanSingleLineSeparators(singleLine) }
        return if (cleaned.isBlank()) "" else cleaned
    }

    private fun cleanSingleLineSeparators(line: String): String {
        var cleaned = line.replace(Regex("""[ \t]{2,}"""), " ")
        cleaned = cleaned
            .replace(Regex("""[ \t]*·[ \t]*(?:·[ \t]*)+"""), " · ")
            .replace(Regex("""[ \t]*\|[ \t]*(?:\|[ \t]*)+"""), " | ")
            .replace(Regex("""^(?:[·|][ \t]*)+"""), "")
            .replace(Regex("""(?:[ \t]*[·|])+$"""), "")
            .trimEnd(' ', '\t')
        return if (cleaned.isBlank()) "" else cleaned
    }

    fun encodeTemplatesJson(templates: List<SavedShareTemplate>): String = buildString {
        append('[')
        templates.forEachIndexed { idx, tpl ->
            if (idx > 0) append(',')
            append("{\"id\":").append(quoteJson(tpl.id))
                .append(",\"name\":").append(quoteJson(tpl.name))
                .append(",\"body\":").append(quoteJson(tpl.bodyTemplate))
                .append('}')
        }
        append(']')
    }

    fun decodeTemplatesJson(raw: String?): List<SavedShareTemplate> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val list = ArrayList<SavedShareTemplate>()
            var pos = 0
            val len = raw.length
            fun skipWs() {
                while (pos < len && raw[pos].isWhitespace()) pos++
            }
            fun readString(): String {
                pos++ // skip '"'
                val sb = StringBuilder()
                while (pos < len) {
                    val ch = raw[pos++]
                    when (ch) {
                        '"' -> return sb.toString()
                        '\\' -> if (pos < len) {
                            when (val esc = raw[pos++]) {
                                '"', '\\', '/' -> sb.append(esc)
                                'b' -> sb.append('\b')
                                'f' -> sb.append('\u000C')
                                'n' -> sb.append('\n')
                                'r' -> sb.append('\r')
                                't' -> sb.append('\t')
                                'u' -> if (pos + 4 <= len) {
                                    val code = raw.substring(pos, pos + 4).toInt(16)
                                    sb.append(code.toChar())
                                    pos += 4
                                }
                            }
                        }
                        else -> sb.append(ch)
                    }
                }
                return sb.toString()
            }
            skipWs()
            if (pos >= len || raw[pos] != '[') return emptyList()
            pos++
            while (pos < len) {
                skipWs()
                if (pos >= len) break
                if (raw[pos] == ']') break
                if (raw[pos] == ',') {
                    pos++
                    continue
                }
                if (raw[pos] != '{') break
                pos++
                var id = ""
                var name = ""
                var body = ""
                while (pos < len) {
                    skipWs()
                    if (pos >= len) break
                    if (raw[pos] == '}') {
                        pos++
                        break
                    }
                    if (raw[pos] == ',') {
                        pos++
                        continue
                    }
                    val key = if (raw[pos] == '"') readString() else break
                    skipWs()
                    if (pos < len && raw[pos] == ':') pos++
                    skipWs()
                    val value = if (pos < len && raw[pos] == '"') readString() else ""
                    when (key) {
                        "id" -> id = value
                        "name" -> name = value
                        "body" -> body = value
                    }
                }
                if (id.isNotBlank() && id != DEFAULT_TEMPLATE_ID && name.isNotBlank()) {
                    list.add(SavedShareTemplate(id = id, name = name, bodyTemplate = body, isDefault = false))
                }
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun quoteJson(value: String): String = buildString {
        append('"')
        for (ch in value) {
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
        append('"')
    }
}

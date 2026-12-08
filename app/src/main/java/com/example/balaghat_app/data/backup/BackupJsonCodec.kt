package com.example.balaghat_app.data.backup

import com.example.balaghat_app.domain.model.AttachmentKind

data class BackupTypeRecord(
    val id: Long,
    val name: String,
    val color: Long?
)

data class BackupSourceRecord(
    val id: Long,
    val name: String,
    val color: Long?
)

data class BackupPrimarySourceRecord(
    val id: Long,
    val name: String,
    val color: Long?
)

data class BackupClassificationRecord(
    val id: Long,
    val name: String,
    val color: Long?
)

data class BackupReportRecord(
    val id: Long,
    val typeId: Long? = null,
    val sourceId: Long? = null,
    val primarySourceId: Long? = null,
    val classificationId: Long? = null,
    val title: String,
    val description: String,
    val reportDate: Long,
    val deletedAt: Long? = null
)

data class BackupLocationRecord(
    val id: Long,
    val reportId: Long,
    val latitude: Double,
    val longitude: Double,
    val name: String?,
    val formatKind: String? = null,
    val formattedText: String? = null
)

data class BackupAttachmentRecord(
    val id: Long,
    val reportId: Long,
    val fileName: String,
    val kind: AttachmentKind,
    val displayName: String? = null,
    val sizeBytes: Long? = null,
    val sha256: String? = null
)

data class BackupPreferencesRecord(
    val themeMode: String,
    val language: String,
    val weekStartDay: Int,
    val untitledDisplayMode: String,
    val insertTimeFormat: String,
    val insertDateFormat: String,
    val coordinateExtractionMode: String,
    val shareTemplate: String? = null,
    val shareLocationTemplate: String? = null,
    val shareLocationsSeparator: String? = null,
    val customShareTemplatesJson: String? = null,
    val activeShareTemplateId: String? = null,
    val showPostSavePreview: Boolean? = null
)

data class BackupPayload(
    val version: Int = CURRENT_FORMAT_VERSION,
    val createdAt: Long? = null,
    val appVersionName: String? = null,
    val types: List<BackupTypeRecord>,
    val sources: List<BackupSourceRecord> = emptyList(),
    val primarySources: List<BackupPrimarySourceRecord> = emptyList(),
    val classifications: List<BackupClassificationRecord> = emptyList(),
    val reports: List<BackupReportRecord>,
    val locations: List<BackupLocationRecord>,
    val attachments: List<BackupAttachmentRecord>,
    val preferences: BackupPreferencesRecord? = null
) {
    companion object {
        const val CURRENT_FORMAT_VERSION = 4
    }
}

/**
 * Dependency-free JSON encoder/decoder for portable cross-device ZIP backups (`manifest.json`),
 * supporting v1-v4 payloads (with metadata, SHA-256 attachment checksums, and display prefs).
 */
object BackupJsonCodec {

    fun encode(payload: BackupPayload): String = buildString {
        append('{')
        append("\"version\":").append(payload.version)
        payload.createdAt?.let { append(",\"createdAt\":").append(it) }
        payload.appVersionName?.let { append(",\"appVersionName\":").append(quote(it)) }
        append(",\"types\":[")
        payload.types.forEachIndexed { idx, t ->
            if (idx > 0) append(',')
            append("{\"id\":").append(t.id)
                .append(",\"name\":").append(quote(t.name))
                .append(",\"color\":").append(t.color?.toString() ?: "null")
                .append('}')
        }
        append("],\"sources\":[")
        payload.sources.forEachIndexed { idx, s ->
            if (idx > 0) append(',')
            append("{\"id\":").append(s.id)
                .append(",\"name\":").append(quote(s.name))
                .append(",\"color\":").append(s.color?.toString() ?: "null")
                .append('}')
        }
        append("],\"primarySources\":[")
        payload.primarySources.forEachIndexed { idx, p ->
            if (idx > 0) append(',')
            append("{\"id\":").append(p.id)
                .append(",\"name\":").append(quote(p.name))
                .append(",\"color\":").append(p.color?.toString() ?: "null")
                .append('}')
        }
        append("],\"classifications\":[")
        payload.classifications.forEachIndexed { idx, c ->
            if (idx > 0) append(',')
            append("{\"id\":").append(c.id)
                .append(",\"name\":").append(quote(c.name))
                .append(",\"color\":").append(c.color?.toString() ?: "null")
                .append('}')
        }
        append("],\"reports\":[")
        payload.reports.forEachIndexed { idx, r ->
            if (idx > 0) append(',')
            append("{\"id\":").append(r.id)
                .append(",\"typeId\":").append(r.typeId?.toString() ?: "null")
                .append(",\"sourceId\":").append(r.sourceId?.toString() ?: "null")
                .append(",\"primarySourceId\":").append(r.primarySourceId?.toString() ?: "null")
                .append(",\"classificationId\":").append(r.classificationId?.toString() ?: "null")
                .append(",\"title\":").append(quote(r.title))
                .append(",\"description\":").append(quote(r.description))
                .append(",\"reportDate\":").append(r.reportDate)
                .append(",\"deletedAt\":").append(r.deletedAt?.toString() ?: "null")
                .append('}')
        }
        append("],\"locations\":[")
        payload.locations.forEachIndexed { idx, l ->
            if (idx > 0) append(',')
            append("{\"id\":").append(l.id)
                .append(",\"reportId\":").append(l.reportId)
                .append(",\"latitude\":").append(l.latitude)
                .append(",\"longitude\":").append(l.longitude)
                .append(",\"name\":").append(l.name?.let(::quote) ?: "null")
                .append(",\"formatKind\":").append(l.formatKind?.let(::quote) ?: "null")
                .append(",\"formattedText\":").append(l.formattedText?.let(::quote) ?: "null")
                .append('}')
        }
        append("],\"attachments\":[")
        payload.attachments.forEachIndexed { idx, a ->
            if (idx > 0) append(',')
            append("{\"id\":").append(a.id)
                .append(",\"reportId\":").append(a.reportId)
                .append(",\"fileName\":").append(quote(a.fileName))
                .append(",\"kind\":").append(quote(a.kind.name))
                .append(",\"displayName\":").append(a.displayName?.let(::quote) ?: "null")
                .append(",\"sizeBytes\":").append(a.sizeBytes?.toString() ?: "null")
                .append(",\"sha256\":").append(a.sha256?.let(::quote) ?: "null")
                .append('}')
        }
        append(']')
        payload.preferences?.let { prefs ->
            append(",\"preferences\":{")
            append("\"themeMode\":").append(quote(prefs.themeMode))
                .append(",\"language\":").append(quote(prefs.language))
                .append(",\"weekStartDay\":").append(prefs.weekStartDay)
                .append(",\"untitledDisplayMode\":").append(quote(prefs.untitledDisplayMode))
                .append(",\"insertTimeFormat\":").append(quote(prefs.insertTimeFormat))
                .append(",\"insertDateFormat\":").append(quote(prefs.insertDateFormat))
                .append(",\"coordinateExtractionMode\":").append(quote(prefs.coordinateExtractionMode))
                .append(",\"shareTemplate\":").append(prefs.shareTemplate?.let(::quote) ?: "null")
                .append(",\"shareLocationTemplate\":").append(prefs.shareLocationTemplate?.let(::quote) ?: "null")
                .append(",\"shareLocationsSeparator\":").append(prefs.shareLocationsSeparator?.let(::quote) ?: "null")
                .append(",\"customShareTemplatesJson\":").append(prefs.customShareTemplatesJson?.let(::quote) ?: "null")
                .append(",\"activeShareTemplateId\":").append(prefs.activeShareTemplateId?.let(::quote) ?: "null")
                .append(",\"showPostSavePreview\":").append(prefs.showPostSavePreview?.toString() ?: "null")
                .append('}')
        }
        append('}')
    }

    @Suppress("UNCHECKED_CAST")
    fun decode(json: String): BackupPayload {
        val root = Parser(json).parseObject()
        val version = (root["version"] as? Number)?.toInt() ?: 1
        val createdAt = (root["createdAt"] as? Number)?.toLong()
        val appVersionName = root["appVersionName"] as? String

        val typesList = asObjectList(root["types"]).map { obj ->
            BackupTypeRecord(
                id = (obj["id"] as Number).toLong(),
                name = obj["name"] as String,
                color = (obj["color"] as? Number)?.toLong()
            )
        }
        val sourcesList = asObjectList(root["sources"]).map { obj ->
            BackupSourceRecord(
                id = (obj["id"] as Number).toLong(),
                name = obj["name"] as String,
                color = (obj["color"] as? Number)?.toLong()
            )
        }
        val primarySourcesList = asObjectList(root["primarySources"]).map { obj ->
            BackupPrimarySourceRecord(
                id = (obj["id"] as Number).toLong(),
                name = obj["name"] as String,
                color = (obj["color"] as? Number)?.toLong()
            )
        }
        val classificationsList = asObjectList(root["classifications"]).map { obj ->
            BackupClassificationRecord(
                id = (obj["id"] as Number).toLong(),
                name = obj["name"] as String,
                color = (obj["color"] as? Number)?.toLong()
            )
        }
        val reportsList = asObjectList(root["reports"]).map { obj ->
            BackupReportRecord(
                id = (obj["id"] as Number).toLong(),
                typeId = (obj["typeId"] as? Number)?.toLong(),
                sourceId = (obj["sourceId"] as? Number)?.toLong(),
                primarySourceId = (obj["primarySourceId"] as? Number)?.toLong(),
                classificationId = (obj["classificationId"] as? Number)?.toLong(),
                title = obj["title"] as? String ?: "",
                description = obj["description"] as? String ?: "",
                reportDate = (obj["reportDate"] as Number).toLong(),
                deletedAt = (obj["deletedAt"] as? Number)?.toLong()
            )
        }
        val locationsList = asObjectList(root["locations"]).map { obj ->
            BackupLocationRecord(
                id = (obj["id"] as Number).toLong(),
                reportId = (obj["reportId"] as Number).toLong(),
                latitude = (obj["latitude"] as Number).toDouble(),
                longitude = (obj["longitude"] as Number).toDouble(),
                name = obj["name"] as? String,
                formatKind = obj["formatKind"] as? String,
                formattedText = obj["formattedText"] as? String
            )
        }
        val attachmentsList = asObjectList(root["attachments"]).map { obj ->
            val kindRaw = obj["kind"] as? String ?: AttachmentKind.FILE.name
            BackupAttachmentRecord(
                id = (obj["id"] as Number).toLong(),
                reportId = (obj["reportId"] as Number).toLong(),
                fileName = obj["fileName"] as String,
                kind = AttachmentKind.entries.firstOrNull { it.name == kindRaw } ?: AttachmentKind.FILE,
                displayName = obj["displayName"] as? String,
                sizeBytes = (obj["sizeBytes"] as? Number)?.toLong(),
                sha256 = obj["sha256"] as? String
            )
        }

        val prefsMap = root["preferences"] as? Map<String, Any?>
        val preferencesRecord = prefsMap?.let { p ->
            BackupPreferencesRecord(
                themeMode = p["themeMode"] as? String ?: "SYSTEM",
                language = p["language"] as? String ?: "ar",
                weekStartDay = (p["weekStartDay"] as? Number)?.toInt() ?: 6,
                untitledDisplayMode = p["untitledDisplayMode"] as? String ?: "HIDE_TITLE",
                insertTimeFormat = p["insertTimeFormat"] as? String ?: "NUMERIC_24H",
                insertDateFormat = p["insertDateFormat"] as? String ?: "NUMERIC",
                coordinateExtractionMode = p["coordinateExtractionMode"] as? String ?: "SUGGEST_CONFIRM",
                shareTemplate = p["shareTemplate"] as? String,
                shareLocationTemplate = p["shareLocationTemplate"] as? String,
                shareLocationsSeparator = p["shareLocationsSeparator"] as? String,
                customShareTemplatesJson = p["customShareTemplatesJson"] as? String,
                activeShareTemplateId = p["activeShareTemplateId"] as? String,
                showPostSavePreview = p["showPostSavePreview"] as? Boolean
            )
        }

        return BackupPayload(
            version = version,
            createdAt = createdAt,
            appVersionName = appVersionName,
            types = typesList,
            sources = sourcesList,
            primarySources = primarySourcesList,
            classifications = classificationsList,
            reports = reportsList,
            locations = locationsList,
            attachments = attachmentsList,
            preferences = preferencesRecord
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun asObjectList(value: Any?): List<Map<String, Any?>> =
        (value as? List<*>)?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()

    private fun quote(value: String): String = buildString {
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
                else -> {
                    if (ch.code < 0x20) {
                        append(String.format("\\u%04x", ch.code))
                    } else {
                        append(ch)
                    }
                }
            }
        }
        append('"')
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWhitespace()
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek() == '}') {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return map
                    }
                    else -> error("Expected ',' or '}' at position $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek() == ']') {
                pos++
                return list
            }
            while (true) {
                list.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return list
                    }
                    else -> error("Expected ',' or ']' at position $pos")
                }
            }
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            return when (val ch = peek()) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> {
                    expectLiteral("true")
                    true
                }
                'f' -> {
                    expectLiteral("false")
                    false
                }
                'n' -> {
                    expectLiteral("null")
                    null
                }
                '-', in '0'..'9' -> parseNumber()
                else -> error("Unexpected character '$ch' at position $pos")
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) error("Unterminated escape at $pos")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                pos += 4
                                sb.append(hex.toInt(16).toChar())
                            }
                            else -> error("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (src[pos] == '-') pos++
            while (pos < src.length && src[pos].isDigit()) pos++
            var isFloat = false
            if (pos < src.length && src[pos] == '.') {
                isFloat = true
                pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                isFloat = true
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            val token = src.substring(start, pos)
            return if (isFloat) token.toDouble() else token.toLong()
        }

        private fun expectLiteral(lit: String) {
            if (!src.startsWith(lit, pos)) error("Expected $lit at $pos")
            pos += lit.length
        }

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                error("Expected '$expected' at position $pos")
            }
            pos++
        }

        private fun peek(): Char {
            if (pos >= src.length) error("Unexpected end of JSON")
            return src[pos]
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }
    }
}

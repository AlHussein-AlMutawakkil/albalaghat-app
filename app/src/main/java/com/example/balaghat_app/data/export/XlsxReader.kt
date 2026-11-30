package com.example.balaghat_app.data.export

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilder
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.floor
import kotlin.math.roundToLong

data class XlsxSheetData(
    val sheetName: String,
    val rows: List<List<String>>
)

/**
 * Dependency-free reader for standard OOXML Excel workbooks (.xlsx),
 * handling sharedStrings, inlineStr, sparse cell references, formulas,
 * and Excel date/time numeric serial cells.
 */
object XlsxReader {

    private const val MAX_XML_ENTRY_BYTES = 32 * 1024 * 1024 // 32 MB per XML part
    private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)
    private val DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm", Locale.US)
    private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    private enum class ExcelNumberKind {
        NUMBER,
        DATE,
        TIME,
        DATETIME
    }

    fun readFirstSheet(inputStream: InputStream): XlsxSheetData {
        val all = readAllSheets(inputStream)
        return all.firstOrNull { sheet -> sheet.rows.any { row -> row.any { it.isNotBlank() } } }
            ?: all.first()
    }

    fun readAllSheets(inputStream: InputStream): List<XlsxSheetData> {
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(inputStream).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val normName = entry.name.replace('\\', '/').trimStart('/')
                    if (normName.endsWith(".xml", ignoreCase = true) ||
                        normName.endsWith(".rels", ignoreCase = true)
                    ) {
                        entries[normName] = readBoundedBytes(zip, MAX_XML_ENTRY_BYTES)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        val sheetTargets = resolveSheetTargets(entries)
        val sharedStrings = entries["xl/sharedStrings.xml"]?.let(::parseSharedStrings).orEmpty()
        val styleKinds = entries["xl/styles.xml"]?.let(::parseCellStyleKinds).orEmpty()

        val parsed = sheetTargets.mapNotNull { (sheetName, sheetPath) ->
            val sheetBytes = entries[sheetPath] ?: return@mapNotNull null
            val rows = parseWorksheetRows(
                xmlBytes = sheetBytes,
                sharedStrings = sharedStrings,
                styleKinds = styleKinds
            )
            XlsxSheetData(sheetName = sheetName, rows = rows)
        }

        if (parsed.isEmpty()) {
            error("Worksheet not found in XLSX archive")
        }
        val nonEmpty = parsed.filter { sheet -> sheet.rows.any { row -> row.any { it.isNotBlank() } } }
        return nonEmpty.ifEmpty { listOf(parsed.first()) }
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            if (total > maxBytes) {
                error("XLSX XML entry exceeds size limit")
            }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun newDocumentBuilder(): DocumentBuilder {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = false
        runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-general-entities", false) }
        runCatching { factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        return factory.newDocumentBuilder()
    }

    private fun resolveSheetTargets(entries: Map<String, ByteArray>): List<Pair<String, String>> {
        val relTargets = mutableMapOf<String, String>()
        entries["xl/_rels/workbook.xml.rels"]?.let { relBytes ->
            runCatching {
                val doc = newDocumentBuilder().parse(ByteArrayInputStream(relBytes))
                val nodes = doc.getElementsByTagName("Relationship")
                for (i in 0 until nodes.length) {
                    val el = nodes.item(i) as? Element ?: continue
                    val id = el.getAttribute("Id")
                    val target = el.getAttribute("Target").replace('\\', '/')
                    if (id.isNotBlank() && target.isNotBlank()) {
                        val resolved = when {
                            target.startsWith("/") -> target.trimStart('/')
                            target.startsWith("xl/") -> target
                            else -> "xl/$target"
                        }
                        relTargets[id] = resolved
                    }
                }
            }
        }

        val orderedSheets = mutableListOf<Pair<String, String>>()
        entries["xl/workbook.xml"]?.let { wbBytes ->
            runCatching {
                val doc = newDocumentBuilder().parse(ByteArrayInputStream(wbBytes))
                val sheets = doc.getElementsByTagName("sheet")
                for (i in 0 until sheets.length) {
                    val el = sheets.item(i) as? Element ?: continue
                    val name = el.getAttribute("name").ifBlank { "Sheet${i + 1}" }
                    val relId = el.getAttribute("r:id").ifBlank { el.getAttribute("id") }
                    val target = relTargets[relId]
                    if (target != null && entries.containsKey(target)) {
                        orderedSheets.add(name to target)
                    }
                }
            }
        }
        if (orderedSheets.isNotEmpty()) return orderedSheets

        val fallbackPaths = entries.keys
            .filter { it.startsWith("xl/worksheets/sheet", ignoreCase = true) && it.endsWith(".xml", ignoreCase = true) }
            .sorted()
        if (fallbackPaths.isEmpty()) {
            error("No worksheet XML found in XLSX file")
        }
        return fallbackPaths.mapIndexed { idx, path -> "Sheet${idx + 1}" to path }
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val doc = newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
        val items = doc.getElementsByTagName("si")
        val result = ArrayList<String>(items.length)
        for (i in 0 until items.length) {
            val si = items.item(i) as? Element ?: continue
            result.add(collectTextElements(si))
        }
        return result
    }

    private fun collectTextElements(parent: Element): String {
        val texts = parent.getElementsByTagName("t")
        if (texts.length == 0) return ""
        if (texts.length == 1) return texts.item(0).textContent.orEmpty()
        return buildString {
            for (i in 0 until texts.length) {
                append(texts.item(i).textContent.orEmpty())
            }
        }
    }

    private fun parseCellStyleKinds(xmlBytes: ByteArray): List<ExcelNumberKind> {
        return runCatching {
            val doc = newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
            val customFormats = mutableMapOf<Int, String>()
            val numFmtNodes = doc.getElementsByTagName("numFmt")
            for (i in 0 until numFmtNodes.length) {
                val el = numFmtNodes.item(i) as? Element ?: continue
                val id = el.getAttribute("numFmtId").toIntOrNull() ?: continue
                val code = el.getAttribute("formatCode")
                customFormats[id] = code
            }

            val result = mutableListOf<ExcelNumberKind>()
            val cellXfsNodes = doc.getElementsByTagName("cellXfs")
            if (cellXfsNodes.length > 0) {
                val cellXfs = cellXfsNodes.item(0)
                val children = cellXfs.childNodes
                for (i in 0 until children.length) {
                    val xf = children.item(i)
                    if (xf.nodeType != Node.ELEMENT_NODE || xf.nodeName != "xf") continue
                    val el = xf as Element
                    val numFmtId = el.getAttribute("numFmtId").toIntOrNull() ?: 0
                    result.add(classifyNumFmt(numFmtId, customFormats[numFmtId]))
                }
            }
            result
        }.getOrDefault(emptyList())
    }

    private fun classifyNumFmt(numFmtId: Int, formatCode: String?): ExcelNumberKind {
        when (numFmtId) {
            in 14..17 -> return ExcelNumberKind.DATE
            in 18..21 -> return ExcelNumberKind.TIME
            22 -> return ExcelNumberKind.DATETIME
            in 45..47 -> return ExcelNumberKind.TIME
        }
        val code = formatCode?.lowercase(Locale.US) ?: return ExcelNumberKind.NUMBER
        val cleaned = code.replace(Regex("\"[^\"]*\"|\\[[^\\]]*]|\\\\."), "")
        val hasDate = cleaned.contains('y') || cleaned.contains('d')
        val hasTime = cleaned.contains('h') || cleaned.contains('s') || cleaned.contains("am/pm")
        return when {
            hasDate && hasTime -> ExcelNumberKind.DATETIME
            hasDate -> ExcelNumberKind.DATE
            hasTime -> ExcelNumberKind.TIME
            else -> ExcelNumberKind.NUMBER
        }
    }

    private fun parseWorksheetRows(
        xmlBytes: ByteArray,
        sharedStrings: List<String>,
        styleKinds: List<ExcelNumberKind>
    ): List<List<String>> {
        val doc = newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
        val rowNodes = doc.getElementsByTagName("row")
        val rows = ArrayList<List<String>>(rowNodes.length)

        for (i in 0 until rowNodes.length) {
            val rowEl = rowNodes.item(i) as? Element ?: continue
            val cellMap = linkedMapOf<Int, String>()
            var maxCol = -1
            var sequentialCol = 0

            val children = rowEl.childNodes
            for (j in 0 until children.length) {
                val node = children.item(j)
                if (node.nodeType != Node.ELEMENT_NODE || node.nodeName != "c") continue
                val cellEl = node as Element
                val ref = cellEl.getAttribute("r")
                val colIdx = if (ref.isNotBlank()) columnIndexFromRef(ref) else sequentialCol
                sequentialCol = colIdx + 1
                if (colIdx > maxCol) maxCol = colIdx

                val value = extractCellValue(cellEl, sharedStrings, styleKinds)
                if (value.isNotEmpty()) {
                    cellMap[colIdx] = value
                }
            }

            if (maxCol >= 0) {
                val list = MutableList(maxCol + 1) { col -> cellMap[col].orEmpty() }
                rows.add(list)
            }
        }
        return rows
    }

    private fun extractCellValue(
        cellEl: Element,
        sharedStrings: List<String>,
        styleKinds: List<ExcelNumberKind>
    ): String {
        val type = cellEl.getAttribute("t")
        if (type == "inlineStr") {
            val isNodes = cellEl.getElementsByTagName("is")
            if (isNodes.length > 0) {
                val isEl = isNodes.item(0) as? Element
                if (isEl != null) return collectTextElements(isEl)
            }
            return ""
        }

        val vNodes = cellEl.getElementsByTagName("v")
        val rawValue = if (vNodes.length > 0) vNodes.item(0).textContent.orEmpty() else return ""

        return when (type) {
            "s" -> {
                val idx = rawValue.trim().toIntOrNull()
                if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
            }
            "b" -> if (rawValue.trim() == "1") "TRUE" else "FALSE"
            "str", "e" -> rawValue
            else -> {
                val num = rawValue.trim().toDoubleOrNull() ?: return rawValue
                val styleIdx = cellEl.getAttribute("s").toIntOrNull()
                val kind = if (styleIdx != null && styleIdx in styleKinds.indices) {
                    styleKinds[styleIdx]
                } else {
                    ExcelNumberKind.NUMBER
                }
                when (kind) {
                    ExcelNumberKind.DATE -> formatExcelSerial(num, includeDate = true, includeTime = false)
                    ExcelNumberKind.TIME -> formatExcelSerial(num, includeDate = false, includeTime = true)
                    ExcelNumberKind.DATETIME -> formatExcelSerial(num, includeDate = true, includeTime = true)
                    ExcelNumberKind.NUMBER -> {
                        if (num == floor(num) && abs(num) < 1e15) {
                            num.roundToLong().toString()
                        } else {
                            rawValue.trim()
                        }
                    }
                }
            }
        }
    }

    private fun abs(value: Double): Double = if (value < 0) -value else value

    private fun formatExcelSerial(
        serial: Double,
        includeDate: Boolean,
        includeTime: Boolean
    ): String {
        val wholeDays = floor(serial).toLong()
        val fracDay = (serial - wholeDays).coerceIn(0.0, 0.999999)
        val totalSeconds = (fracDay * 86400.0).roundToLong().coerceIn(0L, 86399L)
        val time = LocalTime.ofSecondOfDay(totalSeconds)

        if (!includeDate && includeTime) {
            return time.format(TIME_FORMATTER)
        }

        // Excel 1900 date system includes phantom 1900-02-29 at serial 60
        val baseEpoch = LocalDate.of(1899, 12, 31)
        val adjustedDays = if (wholeDays >= 60) wholeDays - 1 else wholeDays
        val date = baseEpoch.plusDays(adjustedDays)
        return when {
            includeDate && includeTime -> LocalDateTime.of(date, time).format(DATETIME_FORMATTER)
            includeDate -> date.format(DATE_FORMATTER)
            else -> ""
        }
    }

    fun columnIndexFromRef(cellRef: String): Int {
        var col = 0
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }
}

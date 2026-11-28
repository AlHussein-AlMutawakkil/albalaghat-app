package com.example.balaghat_app.data.export

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Dependency-free writer producing standard ECMA-376 Excel workbooks (.xlsx)
 * with inline UTF-8 strings, header styling, and optional RTL worksheet layout.
 */
object XlsxWriter {

    data class ColumnSpec(
        val header: String,
        val width: Int = 20
    )

    fun write(
        outputStream: OutputStream,
        sheetName: String,
        columns: List<ColumnSpec>,
        rows: List<List<String>>,
        isRtl: Boolean
    ) {
        val safeSheetName = sanitizeSheetName(sheetName)
        ZipOutputStream(outputStream).use { zip ->
            writeEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeEntry(zip, "_rels/.rels", rootRelsXml())
            writeEntry(zip, "xl/workbook.xml", workbookXml(safeSheetName))
            writeEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            writeEntry(zip, "xl/styles.xml", stylesXml())
            writeEntry(
                zip,
                "xl/worksheets/sheet1.xml",
                worksheetXml(columns = columns, rows = rows, isRtl = isRtl)
            )
        }
    }

    private fun writeEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun sanitizeSheetName(raw: String): String {
        val cleaned = raw
            .replace(Regex("[\\\\/*?:\\[\\]]"), " ")
            .trim()
            .take(31)
        return cleaned.ifBlank { "Reports" }
    }

    private fun contentTypesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
            <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
            <Default Extension="xml" ContentType="application/xml"/>
            <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
            <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
            <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
        </Types>
    """.trimIndent()

    private fun rootRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
            <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
        </Relationships>
    """.trimIndent()

    private fun workbookXml(sheetName: String): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
            <sheets>
                <sheet name="${escapeXml(sheetName)}" sheetId="1" r:id="rId1"/>
            </sheets>
        </workbook>
    """.trimIndent()

    private fun workbookRelsXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
            <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
            <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
        </Relationships>
    """.trimIndent()

    private fun stylesXml(): String = """
        <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
        <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
            <fonts count="2">
                <font><sz val="11"/><name val="Calibri"/></font>
                <font><b/><sz val="11"/><name val="Calibri"/></font>
            </fonts>
            <fills count="3">
                <fill><patternFill patternType="none"/></fill>
                <fill><patternFill patternType="gray125"/></fill>
                <fill><patternFill patternType="solid"><fgColor rgb="FFEDEDED"/></patternFill></fill>
            </fills>
            <borders count="2">
                <border><left/><right/><top/><bottom/><diagonal/></border>
                <border>
                    <left style="thin"><color rgb="FFD5D5D5"/></left>
                    <right style="thin"><color rgb="FFD5D5D5"/></right>
                    <top style="thin"><color rgb="FFD5D5D5"/></top>
                    <bottom style="thin"><color rgb="FFD5D5D5"/></bottom>
                    <diagonal/>
                </border>
            </borders>
            <cellStyleXfs count="1">
                <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
            </cellStyleXfs>
            <cellXfs count="2">
                <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0" applyAlignment="1">
                    <alignment vertical="top" wrapText="1"/>
                </xf>
                <xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1">
                    <alignment vertical="center" wrapText="1"/>
                </xf>
            </cellXfs>
        </styleSheet>
    """.trimIndent()

    private fun worksheetXml(
        columns: List<ColumnSpec>,
        rows: List<List<String>>,
        isRtl: Boolean
    ): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
        append("<sheetViews><sheetView workbookViewId=\"0\"")
        if (isRtl) append(" rightToLeft=\"1\"")
        append("/></sheetViews>")

        if (columns.isNotEmpty()) {
            append("<cols>")
            columns.forEachIndexed { idx, col ->
                val colNum = idx + 1
                append("<col min=\"$colNum\" max=\"$colNum\" width=\"${col.width}\" customWidth=\"1\"/>")
            }
            append("</cols>")
        }

        append("<sheetData>")
        appendRow(rowNumber = 1, cells = columns.map { it.header }, styleId = 1)
        rows.forEachIndexed { index, row ->
            appendRow(rowNumber = index + 2, cells = row, styleId = 0)
        }
        append("</sheetData>")
        append("</worksheet>")
    }

    private fun StringBuilder.appendRow(
        rowNumber: Int,
        cells: List<String>,
        styleId: Int
    ) {
        append("<row r=\"$rowNumber\">")
        cells.forEachIndexed { colIndex, value ->
            val ref = "${columnRef(colIndex)}$rowNumber"
            append("<c r=\"$ref\" t=\"inlineStr\" s=\"$styleId\"><is><t xml:space=\"preserve\">")
            append(escapeXml(value))
            append("</t></is></c>")
        }
        append("</row>")
    }

    fun columnRef(zeroBasedIndex: Int): String {
        var index = zeroBasedIndex
        val sb = StringBuilder()
        while (index >= 0) {
            sb.append(('A' + (index % 26)))
            index = (index / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> {
                    val code = ch.code
                    val validXmlChar = code == 0x9 || code == 0xA || code == 0xD || code >= 0x20
                    if (validXmlChar) append(ch)
                }
            }
        }
    }
}

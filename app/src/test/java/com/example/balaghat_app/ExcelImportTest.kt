package com.example.balaghat_app

import com.example.balaghat_app.data.export.ExcelColumnRole
import com.example.balaghat_app.data.export.ExcelImportConfig
import com.example.balaghat_app.data.export.ExcelRowParser
import com.example.balaghat_app.data.export.XlsxReader
import com.example.balaghat_app.data.export.XlsxSheetData
import com.example.balaghat_app.data.export.XlsxWriter
import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.GridCoordinateConverter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ExcelImportTest {

    @Test
    fun roundTrip_writerToReaderAndParser_preservesUnlimitedNamedAndTypedLocations() {
        val output = ByteArrayOutputStream()
        val columns = listOf(
            XlsxWriter.ColumnSpec("التاريخ", 14),
            XlsxWriter.ColumnSpec("الوقت", 10),
            XlsxWriter.ColumnSpec("النوع", 18),
            XlsxWriter.ColumnSpec("مصدر المعلومة", 18),
            XlsxWriter.ColumnSpec("المصدر", 18),
            XlsxWriter.ColumnSpec("تصنيف البلاغ", 18),
            XlsxWriter.ColumnSpec("العنوان", 28),
            XlsxWriter.ColumnSpec("التفاصيل", 45),
            XlsxWriter.ColumnSpec("الإحداثيات", 34),
            XlsxWriter.ColumnSpec("المرفقات", 12)
        )

        // Include 15 distinct coordinates in a single report across multiple formats
        val manyCoords = (0 until 15).joinToString(" | ") { idx ->
            val lat = 13.60 + (idx * 0.02)
            val lon = 44.00 + (idx * 0.02)
            when (idx % 3) {
                0 -> "نقطة $idx ($lat, $lon) [DD]"
                1 -> "موقع $idx (${GridCoordinateConverter.toMgrs(lat, lon)!!.format()}) [MGRS]"
                else -> "هدف $idx (${GridCoordinateConverter.toUtm(lat, lon)!!.format()}) [UTM]"
            }
        }
        val riyadhMgrs = GridCoordinateConverter.toMgrs(24.7136, 46.6753)!!.format()
        val singleComplexRow = "نقطة تجمع (13°37'33.90\" N 44°05'39.88\" E) [DMS] | $riyadhMgrs [MGRS]"

        val rows = listOf(
            listOf(
                "2026/11/29",
                "14:30",
                "صيانة",
                "ميداني",
                "مكتب العمليات",
                "عاجل",
                "بلاغ متعدد المواقع",
                "وصف تفصيلي للبلاغ",
                manyCoords,
                "0"
            ),
            listOf(
                "2026/11/28",
                "09:15",
                "",
                "",
                "",
                "",
                "",
                "بلاغ بدون عنوان صريح",
                singleComplexRow,
                "0"
            )
        )

        XlsxWriter.write(
            outputStream = output,
            sheetName = "البلاغات",
            columns = columns,
            rows = rows,
            isRtl = true
        )

        val parsed = ExcelRowParser.parseStream(
            inputStream = ByteArrayInputStream(output.toByteArray()),
            untitledLabel = "بدون عنوان"
        )

        assertEquals(2, parsed.rows.size)
        val first = parsed.rows[0]
        assertEquals("بلاغ متعدد المواقع", first.title)
        assertEquals("صيانة", first.typeName)
        assertEquals("ميداني", first.sourceName)
        assertEquals("مكتب العمليات", first.primarySourceName)
        assertEquals("عاجل", first.classificationName)
        assertEquals(15, first.locations.size)
        assertEquals("نقطة 0", first.locations[0].name)
        assertEquals(CoordinateFormatKind.DD, first.locations[0].formatKind)
        assertEquals("موقع 1", first.locations[1].name)
        assertEquals(CoordinateFormatKind.MGRS, first.locations[1].formatKind)
        assertEquals("هدف 2", first.locations[2].name)
        assertEquals(CoordinateFormatKind.UTM, first.locations[2].formatKind)

        val second = parsed.rows[1]
        assertEquals(null, second.typeName)
        assertEquals(null, second.sourceName)
        assertEquals(null, second.primarySourceName)
        assertEquals(null, second.classificationName)
        assertEquals(2, second.locations.size)
        assertEquals("نقطة تجمع", second.locations[0].name)
        assertEquals(CoordinateFormatKind.DMS, second.locations[0].formatKind)
        assertEquals("13°37'33.90\" N 44°05'39.88\" E", second.locations[0].formattedText)
        assertEquals(CoordinateFormatKind.MGRS, second.locations[1].formatKind)
    }

    @Test
    fun parseCoordinatesCell_supportsMoreThan10UniqueCoordinates() {
        val sixteenCoords = (1..16).joinToString(" | ") { idx ->
            val lat = 13.0 + idx * 0.05
            val lon = 44.0 + idx * 0.05
            "موقع $idx ($lat, $lon) [DD]"
        }
        val parsed = ExcelRowParser.parseCoordinatesCell(sixteenCoords)
        assertEquals(16, parsed.size)
        assertEquals("موقع 16", parsed[15].name)
        assertEquals(CoordinateFormatKind.DD, parsed[15].formatKind)
    }

    @Test
    fun reader_parsesSharedStringsSparseCellsAndExcelSerialDates() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            fun add(name: String, xml: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(xml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            add(
                "xl/workbook.xml",
                """<workbook><sheets><sheet name="Reports" sheetId="1" r:id="rId1"/></sheets></workbook>"""
            )
            add(
                "xl/_rels/workbook.xml.rels",
                """<Relationships><Relationship Id="rId1" Target="worksheets/sheet1.xml"/></Relationships>"""
            )
            add(
                "xl/sharedStrings.xml",
                """
                <sst>
                    <si><t>Date</t></si>
                    <si><t>Time</t></si>
                    <si><t>Title</t></si>
                    <si><t>Latitude</t></si>
                    <si><t>Longitude</t></si>
                    <si><t>External Excel Report</t></si>
                </sst>
                """.trimIndent()
            )
            add(
                "xl/styles.xml",
                """
                <styleSheet>
                    <cellXfs count="3">
                        <xf numFmtId="0"/>
                        <xf numFmtId="14"/>
                        <xf numFmtId="20"/>
                    </cellXfs>
                </styleSheet>
                """.trimIndent()
            )
            // Note: B1=Time, A2=46355 (2026/11/29), B2=0.60416667 (14:30), skipped/sparse C2 string, D2/E2 numeric coords
            add(
                "xl/worksheets/sheet1.xml",
                """
                <worksheet>
                    <sheetData>
                        <row r="1">
                            <c r="A1" t="s"><v>0</v></c>
                            <c r="B1" t="s"><v>1</v></c>
                            <c r="C1" t="s"><v>2</v></c>
                            <c r="D1" t="s"><v>3</v></c>
                            <c r="E1" t="s"><v>4</v></c>
                        </row>
                        <row r="2">
                            <c r="A2" s="1"><v>46355</v></c>
                            <c r="B2" s="2"><v>0.6041666667</v></c>
                            <c r="C2" t="s"><v>5</v></c>
                            <c r="D2"><v>13.626084</v></c>
                            <c r="E2"><v>44.094411</v></c>
                        </row>
                    </sheetData>
                </worksheet>
                """.trimIndent()
            )
        }

        val sheet = XlsxReader.readFirstSheet(ByteArrayInputStream(baos.toByteArray()))
        assertEquals("Reports", sheet.sheetName)
        assertEquals(2, sheet.rows.size)
        assertEquals("2026/11/29", sheet.rows[1][0])
        assertEquals("14:30", sheet.rows[1][1])
        assertEquals("External Excel Report", sheet.rows[1][2])

        val parsed = ExcelRowParser.parseStream(
            inputStream = ByteArrayInputStream(baos.toByteArray()),
            untitledLabel = "Untitled"
        )
        assertEquals(1, parsed.rows.size)
        assertEquals("External Excel Report", parsed.rows[0].title)
        assertEquals(1, parsed.rows[0].locations.size)
        assertEquals(13.626084, parsed.rows[0].locations[0].latitude, 0.000001)
        assertEquals(44.094411, parsed.rows[0].locations[0].longitude, 0.000001)
    }

    @Test
    fun suggestInitialConfigAndParseSheet_handlesArbitraryHeadersAndHeaderlessSheets() {
        // 1. Completely arbitrary client headers + embedded coordinate inside text column
        val clientSheet = XlsxSheetData(
            sheetName = "ملف العميل",
            rows = listOf(
                listOf("كود المعاملة", "بيان الحالة", "الحي", "تاريخ الرصد"),
                listOf("A-10", "رصد حركة عند 24.71360, 46.67530 وطلب متابعة", "العليا", "2026/11/25")
            )
        )
        val suggested = ExcelRowParser.suggestInitialConfig(clientSheet, sheetIndex = 0)
        assertEquals(true, suggested.hasHeaderRow)
        assertEquals(true, suggested.mergeUnmappedIntoDescription)
        val parsedClient = ExcelRowParser.parseSheet(clientSheet, suggested, untitledLabel = "بدون عنوان")
        assertEquals(1, parsedClient.rows.size)
        assertEquals(1, parsedClient.rows[0].locations.size)
        assertEquals(24.71360, parsedClient.rows[0].locations[0].latitude, 0.00001)
        assertEquals(true, parsedClient.rows[0].description.contains("رصد حركة"))
        assertEquals(true, parsedClient.rows[0].description.contains("العليا"))

        // 2. Headerless sheet starting directly with data on Row 1 + manual role override
        val headerlessSheet = XlsxSheetData(
            sheetName = "Sheet1",
            rows = listOf(
                listOf("2026/11/26", "عنوان أول", "تفاصيل ميدانية قرب الموقع", "13.626084, 44.094411")
            )
        )
        val headerlessSuggested = ExcelRowParser.suggestInitialConfig(headerlessSheet, sheetIndex = 0)
        assertEquals(false, headerlessSuggested.hasHeaderRow)

        val explicitConfig = ExcelImportConfig(
            sheetIndex = 0,
            headerRowIndex = 0,
            hasHeaderRow = false,
            columnRoles = listOf(
                ExcelColumnRole.DATE,
                ExcelColumnRole.TITLE,
                ExcelColumnRole.DESCRIPTION,
                ExcelColumnRole.COORDINATES
            ),
            mergeUnmappedIntoDescription = false,
            extractCoordsFromDescription = true
        )
        val parsedManual = ExcelRowParser.parseSheet(headerlessSheet, explicitConfig, untitledLabel = "بدون عنوان")
        assertEquals(1, parsedManual.rows.size)
        assertEquals("عنوان أول", parsedManual.rows[0].title)
        assertEquals("تفاصيل ميدانية قرب الموقع", parsedManual.rows[0].description)
        assertEquals(1, parsedManual.rows[0].locations.size)
        assertEquals(13.626084, parsedManual.rows[0].locations[0].latitude, 0.00001)
    }
}

package com.example.balaghat_app

import com.example.balaghat_app.data.export.XlsxWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class XlsxWriterTest {

    @Test
    fun write_generatesValidXlsxArchiveWithRtlAndEscapedArabicContent() {
        val output = ByteArrayOutputStream()
        val columns = listOf(
            XlsxWriter.ColumnSpec("التاريخ", 14),
            XlsxWriter.ColumnSpec("العنوان", 28),
            XlsxWriter.ColumnSpec("التفاصيل", 40)
        )
        val rows = listOf(
            listOf(
                "2026/11/28",
                "بلاغ <تجريبي> & \"مهم\"",
                "تفاصيل مع محرف تحكم\u0001وسطر\nجديد"
            )
        )

        XlsxWriter.write(
            outputStream = output,
            sheetName = "البلاغات",
            columns = columns,
            rows = rows,
            isRtl = true
        )

        val entries = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(output.toByteArray())).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))

        val workbook = entries.getValue("xl/workbook.xml")
        assertTrue(workbook.contains("name=\"البلاغات\""))

        val sheet = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet.contains("rightToLeft=\"1\""))
        assertTrue(sheet.contains("بلاغ &lt;تجريبي&gt; &amp; &quot;مهم&quot;"))
        assertFalse(sheet.contains("\u0001"))
        assertTrue(sheet.contains("r=\"A1\""))
        assertTrue(sheet.contains("r=\"C2\""))
    }

    @Test
    fun columnRef_handlesSingleAndMultiLetterColumns() {
        assertEquals("A", XlsxWriter.columnRef(0))
        assertEquals("Z", XlsxWriter.columnRef(25))
        assertEquals("AA", XlsxWriter.columnRef(26))
        assertEquals("AB", XlsxWriter.columnRef(27))
    }
}

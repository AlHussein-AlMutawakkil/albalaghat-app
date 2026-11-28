package com.example.balaghat_app

import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.CoordinatesUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoordinatesUtilsTest {

    @Test
    fun format_usesFixedFiveDecimalsInUsLocale() {
        assertEquals("24.71360, 46.67530", CoordinatesUtils.format(24.7136, 46.6753))
    }

    @Test
    fun validation_checksLatitudeAndLongitudeBounds() {
        assertTrue(CoordinatesUtils.isValidLatitude(0.0))
        assertTrue(CoordinatesUtils.isValidLatitude(-90.0))
        assertTrue(CoordinatesUtils.isValidLatitude(90.0))
        assertFalse(CoordinatesUtils.isValidLatitude(90.1))
        assertFalse(CoordinatesUtils.isValidLatitude(Double.NaN))

        assertTrue(CoordinatesUtils.isValidLongitude(-180.0))
        assertTrue(CoordinatesUtils.isValidLongitude(180.0))
        assertFalse(CoordinatesUtils.isValidLongitude(181.0))
    }

    @Test
    fun parsePair_parsesCommaSpaceAndArabicDigits() {
        val standard = CoordinatesUtils.parsePair("24.7136, 46.6753")
        assertNotNull(standard)
        assertEquals(24.7136, standard!!.first, 0.00001)
        assertEquals(46.6753, standard.second, 0.00001)

        val arabicDigits = CoordinatesUtils.parsePair("٢٤٫٧١٣٦، ٤٦٫٦٧٥٣")
        assertNotNull(arabicDigits)
        assertEquals(24.7136, arabicDigits!!.first, 0.00001)
        assertEquals(46.6753, arabicDigits.second, 0.00001)

        assertNull(CoordinatesUtils.parsePair("95.0, 46.6753"))
        assertNull(CoordinatesUtils.parsePair("24.7136"))
    }

    @Test
    fun parsePair_supportsDmsDdmAndLocationUrls() {
        val dms = CoordinatesUtils.parsePair("""24°42'49.0"N 46°40'31.1"E""")
        assertNotNull(dms)
        assertEquals(24.71361, dms!!.first, 0.0001)
        assertEquals(46.67531, dms.second, 0.0001)

        val ddm = CoordinatesUtils.parsePair("""24°42.816'N 46°40.518'E""")
        assertNotNull(ddm)
        assertEquals(24.71360, ddm!!.first, 0.0001)
        assertEquals(46.67530, ddm.second, 0.0001)

        val mapsUrl = CoordinatesUtils.parsePair("https://maps.google.com/?q=24.71360,46.67530")
        assertNotNull(mapsUrl)
        assertEquals(24.71360, mapsUrl!!.first, 0.00001)
        assertEquals(46.67530, mapsUrl.second, 0.00001)
    }

    @Test
    fun extractFromText_extractsFourFormatsDeduplicatesAndSkipsShortNumbers() {
        val text = """
            بلاغ رقم 12.50، التكلفة 14.20 والتاريخ 2026-11-28 الساعة 10:30.
            الموقع الأول: https://www.google.com/maps?q=24.71360,46.67530
            الموقع نفسه مكرر: 24.71360, 46.67530
            الموقع الثاني بنظام الدرجات: 21°32'36.0"N 39°10'22.0"E
            الموقع الثالث دقائق عشرية: N26 25.242, E50 05.328
            الموقع الرابع عشري صريح: 18.21640, 42.50530
        """.trimIndent()

        val extracted = CoordinatesUtils.extractFromText(text)
        assertEquals(4, extracted.size)

        assertEquals(CoordinateFormatKind.LINK, extracted[0].formatKind)
        assertEquals(24.71360, extracted[0].latitude, 0.00001)
        assertEquals(46.67530, extracted[0].longitude, 0.00001)

        assertEquals(CoordinateFormatKind.DMS, extracted[1].formatKind)
        assertEquals(21.54333, extracted[1].latitude, 0.0001)
        assertEquals(39.17278, extracted[1].longitude, 0.0001)

        assertEquals(CoordinateFormatKind.DDM, extracted[2].formatKind)
        assertEquals(26.42070, extracted[2].latitude, 0.0001)
        assertEquals(50.08880, extracted[2].longitude, 0.0001)

        assertEquals(CoordinateFormatKind.DD, extracted[3].formatKind)
        assertEquals(18.21640, extracted[3].latitude, 0.00001)
        assertEquals(42.50530, extracted[3].longitude, 0.00001)
    }
}

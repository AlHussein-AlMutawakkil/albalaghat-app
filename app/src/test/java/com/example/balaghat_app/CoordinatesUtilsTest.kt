package com.example.balaghat_app

import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.CoordinatesUtils
import com.example.balaghat_app.domain.util.GridCoordinateConverter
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

    @Test
    fun gridConverter_convertsScreenshotVectorsAccuratelyBetweenDdUtmMgrsDms() {
        val lat = 13.626084
        val lon = 44.094411

        val utm = GridCoordinateConverter.toUtm(lat, lon)
        assertNotNull(utm)
        assertEquals(38, utm!!.zone)
        assertEquals('P', utm.band)
        assertEquals(402045.0, utm.easting, 2.0)
        assertEquals(1506556.0, utm.northing, 2.0)

        val fromUtm = GridCoordinateConverter.utmToLatLon(38, 'P', 402045.0, 1506556.0)
        assertNotNull(fromUtm)
        assertEquals(lat, fromUtm!!.first, 0.0001)
        assertEquals(lon, fromUtm.second, 0.0001)

        val mgrs = GridCoordinateConverter.toMgrs(lat, lon, precision = 5)
        assertNotNull(mgrs)
        assertEquals(38, mgrs!!.zone)
        assertEquals('P', mgrs.band)
        assertEquals("MA", mgrs.square100k)
        assertEquals(2045, mgrs.easting)
        assertEquals(6556, mgrs.northing)
        assertEquals("38P MA 02045 06556", mgrs.format())

        val fromMgrs = GridCoordinateConverter.mgrsToLatLon(38, 'P', "MA", "02045", "06556")
        assertNotNull(fromMgrs)
        assertEquals(lat, fromMgrs!!.first, 0.0001)
        assertEquals(lon, fromMgrs.second, 0.0001)
    }

    @Test
    fun gridConverter_handlesSouthernHemisphereUtmAndMgrs() {
        val lat = -33.8688
        val lon = 151.2093
        val utm = GridCoordinateConverter.toUtm(lat, lon)!!
        assertEquals(56, utm.zone)
        assertEquals('H', utm.band)
        val backUtm = GridCoordinateConverter.utmToLatLon(utm.zone, utm.band, utm.easting, utm.northing)!!
        assertEquals(lat, backUtm.first, 0.0001)
        assertEquals(lon, backUtm.second, 0.0001)

        val mgrs = GridCoordinateConverter.toMgrs(lat, lon)!!
        val backMgrs = GridCoordinateConverter.mgrsToLatLon(
            mgrs.zone,
            mgrs.band,
            mgrs.square100k,
            "%05d".format(mgrs.easting),
            "%05d".format(mgrs.northing)
        )!!
        assertEquals(lat, backMgrs.first, 0.0001)
        assertEquals(lon, backMgrs.second, 0.0001)
    }

    @Test
    fun extractFromText_detectsMgrsAndUtmAlongSideOtherFormats() {
        val text = """
            النقطة أ: 38P MA 02045 06556
            النقطة ب: 38 P 402100 1506900
            النقطة ج: 24°42'49.0" N 46°40'31.1" E
        """.trimIndent()
        val extracted = CoordinatesUtils.extractFromText(text)
        assertEquals(3, extracted.size)
        assertEquals(CoordinateFormatKind.MGRS, extracted[0].formatKind)
        assertEquals(CoordinateFormatKind.UTM, extracted[1].formatKind)
        assertEquals(CoordinateFormatKind.DMS, extracted[2].formatKind)
    }

    @Test
    fun splitVerticalLines_splitsAllSixCoordinateFormatsCleanly() {
        assertEquals(
            "13.626084° N" to "44.094411° E",
            CoordinatesUtils.splitVerticalLines(
                rawText = "13.626084° N 44.094411° E",
                kind = CoordinateFormatKind.DD,
                latitude = 13.626084,
                longitude = 44.094411
            )
        )
        assertEquals(
            "24°42.816'N" to "46°40.518'E",
            CoordinatesUtils.splitVerticalLines(
                rawText = "24°42.816'N 46°40.518'E",
                kind = CoordinateFormatKind.DDM,
                latitude = 24.7136,
                longitude = 46.6753
            )
        )
        assertEquals(
            "N 24° 42' 49\"" to "E 46° 40' 31\"",
            CoordinatesUtils.splitVerticalLines(
                rawText = """N 24° 42' 49" E 46° 40' 31"""",
                kind = CoordinateFormatKind.DMS,
                latitude = 24.7136,
                longitude = 46.6753
            )
        )
        assertEquals(
            "38 P 402045" to "1506556",
            CoordinatesUtils.splitVerticalLines(
                rawText = "38 P 402045 1506556",
                kind = CoordinateFormatKind.UTM,
                latitude = 13.626084,
                longitude = 44.094411
            )
        )
        assertEquals(
            "38P MA 02045" to "06556",
            CoordinatesUtils.splitVerticalLines(
                rawText = "38P MA 02045 06556",
                kind = CoordinateFormatKind.MGRS,
                latitude = 13.626084,
                longitude = 44.094411
            )
        )
        assertEquals(
            "38P MA 02045" to "06556",
            CoordinatesUtils.splitVerticalLines(
                rawText = "38PMA0204506556",
                kind = CoordinateFormatKind.MGRS,
                latitude = 13.626084,
                longitude = 44.094411
            )
        )
        assertEquals(
            "24.71360" to "46.67530",
            CoordinatesUtils.splitVerticalLines(
                rawText = "https://maps.google.com/?q=24.71360,46.67530",
                kind = CoordinateFormatKind.LINK,
                latitude = 24.7136,
                longitude = 46.6753
            )
        )
    }

    @Test
    fun findMatchingRangesAndRemoveFromText_removesOnlyExtractedCoordinatesCleanly() {
        val text = """
            تم رصد الموقع في القطاع الشمالي
            https://maps.google.com/?q=24.71360,46.67530&z=15
            تفاصيل أخرى قرب 18.21640° N 42.50530° E للمتابعة
            - 38P MA 02045 06556
        """.trimIndent()

        // Only match the map URL and MGRS point, leave the untouched DD coordinate intact
        val ranges = CoordinatesUtils.findMatchingCoordinateRanges(
            rawText = text,
            targets = listOf(
                24.71360 to 46.67530,
                GridCoordinateConverter.mgrsToLatLon(38, 'P', "MA", "02045", "06556")!!
            )
        )
        assertEquals(2, ranges.size)
        assertEquals(
            "https://maps.google.com/?q=24.71360,46.67530&z=15",
            text.substring(ranges[0].first, ranges[0].last + 1)
        )
        assertEquals(
            "38P MA 02045 06556",
            text.substring(ranges[1].first, ranges[1].last + 1)
        )

        val cleaned = CoordinatesUtils.removeRangesFromText(text, ranges)
        assertEquals(
            """
            تم رصد الموقع في القطاع الشمالي
            تفاصيل أخرى قرب 18.21640° N 42.50530° E للمتابعة
            """.trimIndent(),
            cleaned
        )
    }
}

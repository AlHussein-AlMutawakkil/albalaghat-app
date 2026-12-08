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

    @Test
    fun extractFromText_supportsCompactWithAndWithoutSeparatorsAndLetters() {
        val text = """
            1) مضغوط بدون رموز ولا حروف: 133733.96 440539.88
            2) مضغوط بفواصل وحروف: 244249.00N, 0464031.10E
            3) DMS بمسافات بدون رموز: 21 32 36.0 N, 39 10 22.0 E
            4) DMS بمسافات وفواصل بدون حروف: 15 21 17, 44 12 23
            5) DDM مضغوط NMEA بدون حروف: 2625.2420, 05005.3280
            6) UTM بدون مسافة بعد النطاق وبكسور: 38P412345.96, 1516789.96
            7) MGRS بشرطات ودقة مختلفة: 38P-MB-0204-0655
            8) عشري بحروف ملاصقة وشرطة مائلة: 18.21640N / 42.50530E
        """.trimIndent()

        val extracted = CoordinatesUtils.extractFromText(text)
        assertEquals(8, extracted.size)

        assertEquals(CoordinateFormatKind.DMS, extracted[0].formatKind)
        assertEquals(13.62610, extracted[0].latitude, 0.0001)
        assertEquals(44.09441, extracted[0].longitude, 0.0001)

        assertEquals(CoordinateFormatKind.DMS, extracted[1].formatKind)
        assertEquals(24.71361, extracted[1].latitude, 0.0001)
        assertEquals(46.67531, extracted[1].longitude, 0.0001)

        assertEquals(CoordinateFormatKind.DMS, extracted[2].formatKind)
        assertEquals(21.54333, extracted[2].latitude, 0.0001)
        assertEquals(39.17278, extracted[2].longitude, 0.0001)

        assertEquals(CoordinateFormatKind.DMS, extracted[3].formatKind)
        assertEquals(15.35472, extracted[3].latitude, 0.0001)
        assertEquals(44.20639, extracted[3].longitude, 0.0001)

        assertEquals(CoordinateFormatKind.DDM, extracted[4].formatKind)
        assertEquals(26.42070, extracted[4].latitude, 0.0001)
        assertEquals(50.08880, extracted[4].longitude, 0.0001)

        val expectedUtm = GridCoordinateConverter.utmToLatLon(38, 'P', 412345.96, 1516789.96)!!
        assertEquals(CoordinateFormatKind.UTM, extracted[5].formatKind)
        assertEquals(expectedUtm.first, extracted[5].latitude, 0.0001)
        assertEquals(expectedUtm.second, extracted[5].longitude, 0.0001)

        val expectedMgrs = GridCoordinateConverter.mgrsToLatLon(38, 'P', "MB", "0204", "0655")!!
        assertEquals(CoordinateFormatKind.MGRS, extracted[6].formatKind)
        assertEquals(expectedMgrs.first, extracted[6].latitude, 0.0001)
        assertEquals(expectedMgrs.second, extracted[6].longitude, 0.0001)

        assertEquals(CoordinateFormatKind.DD, extracted[7].formatKind)
        assertEquals(18.21640, extracted[7].latitude, 0.00001)
        assertEquals(42.50530, extracted[7].longitude, 0.00001)
    }

    @Test
    fun extractFromText_preservesBothLeadingSouthWestHemispheresAndAvoidsFalsePositives() {
        val leadingSouthWest = CoordinatesUtils.extractFromText(
            """
            S 24° 42' 49.0" W 46° 40' 31.1"
            S 13.626084° W 44.094411°
            E 44.094411° S 13.626084°
            """.trimIndent()
        )
        assertEquals(3, leadingSouthWest.size)
        assertEquals(-24.71361, leadingSouthWest[0].latitude, 0.0001)
        assertEquals(-46.67531, leadingSouthWest[0].longitude, 0.0001)
        assertEquals(-13.626084, leadingSouthWest[1].latitude, 0.00001)
        assertEquals(-44.094411, leadingSouthWest[1].longitude, 0.00001)
        assertEquals(-13.626084, leadingSouthWest[2].latitude, 0.00001)
        assertEquals(44.094411, leadingSouthWest[2].longitude, 0.00001)

        // Ensure ordinary Arabic words, phone/ID numbers, prices, and temperatures do NOT match
        val noiseText = """
            رقم الهوية 123456 والرقم الآخر 234512
            المبلغ 1500.00، 2000.00 والتاريخ 2026/12/07
            من 15.5 إلى 20.5 غداً في شقة رقم 12.5 ودرجة الحرارة 37.5°C 60.2°C
            القيم 10 20 30 40 50 15
        """.trimIndent()
        assertEquals(emptyList<Any>(), CoordinatesUtils.extractFromText(noiseText))
    }

    @Test
    fun extractFromText_supportsExtendedLinksAndArabicDirections() {
        val text = """
            رابط المشفر: https://www.google.com/maps?q=24.71360%2C46.67530
            رابط أبل: https://maps.apple.com/?ll=13.626084,44.094411
            بالعربي: ٢١٫٤٨٥٨ شمالاً، ٣٩٫١٩٢٥ شرقاً
        """.trimIndent()

        val extracted = CoordinatesUtils.extractFromText(text)
        assertEquals(3, extracted.size)
        assertEquals(CoordinateFormatKind.LINK, extracted[0].formatKind)
        assertEquals(CoordinateFormatKind.LINK, extracted[1].formatKind)
        assertEquals(CoordinateFormatKind.DD, extracted[2].formatKind)
        assertEquals(21.4858, extracted[2].latitude, 0.0001)
        assertEquals(39.1925, extracted[2].longitude, 0.0001)
    }

    @Test
    fun extractFromText_supportsTwoLineCoordinatesAcrossAllFormatsWithoutLetters() {
        val twoLineCompact = CoordinatesUtils.extractFromText(
            """
            133112.73
            435955.33
            """.trimIndent()
        )
        assertEquals(1, twoLineCompact.size)
        assertEquals(CoordinateFormatKind.DMS, twoLineCompact[0].formatKind)
        assertEquals(13.52020, twoLineCompact[0].latitude, 0.0001)
        assertEquals(43.99870, twoLineCompact[0].longitude, 0.0001)

        val multiTwoLine = CoordinatesUtils.extractFromText(
            """
            عشري سطرين:
            13.52020
            43.99870

            مضغوط دقائق عشرية سطرين:
            2625.2420
            05005.3280

            درجات دقائق ثوان بمسافات سطرين:
            15 21 17
            44 12 23

            درجات دقائق ثوان برموز سطرين:
            24°42'49.0"N
            46°40'31.1"E

            UTM سطرين:
            38 P 412345.96
            1516789.96

            MGRS سطرين:
            38P MA 02045
            06556

            رقم عادي قبل إحداثي بسطر:
            بلاغ رقم 12
            18.21640° N 42.50530° E

            قيمة خارج الحد قبل عشري بسطرين:
            99.000
            14.12345
            44.12345
            """.trimIndent()
        )
        assertEquals(8, multiTwoLine.size)
        assertEquals(CoordinateFormatKind.DD, multiTwoLine[0].formatKind)
        assertEquals(13.52020, multiTwoLine[0].latitude, 0.00001)
        assertEquals(CoordinateFormatKind.DDM, multiTwoLine[1].formatKind)
        assertEquals(CoordinateFormatKind.DMS, multiTwoLine[2].formatKind)
        assertEquals(CoordinateFormatKind.DMS, multiTwoLine[3].formatKind)
        assertEquals(CoordinateFormatKind.UTM, multiTwoLine[4].formatKind)
        assertEquals(CoordinateFormatKind.MGRS, multiTwoLine[5].formatKind)
        assertEquals(CoordinateFormatKind.DD, multiTwoLine[6].formatKind)
        assertEquals(18.21640, multiTwoLine[6].latitude, 0.00001)
        assertEquals(42.50530, multiTwoLine[6].longitude, 0.00001)
        assertEquals(CoordinateFormatKind.DD, multiTwoLine[7].formatKind)
        assertEquals(14.12345, multiTwoLine[7].latitude, 0.00001)
        assertEquals(44.12345, multiTwoLine[7].longitude, 0.00001)

        // Ensure splitVerticalLines cleanly handles 2-line rawText as well
        assertEquals(
            "133112.73" to "435955.33",
            CoordinatesUtils.splitVerticalLines(
                rawText = "133112.73\n435955.33",
                kind = CoordinateFormatKind.DMS,
                latitude = twoLineCompact[0].latitude,
                longitude = twoLineCompact[0].longitude
            )
        )
    }
}

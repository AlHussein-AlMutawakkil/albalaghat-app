package com.example.balaghat_app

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
}

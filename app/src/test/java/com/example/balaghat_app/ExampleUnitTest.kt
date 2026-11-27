package com.example.balaghat_app

import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportLimits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportFilterTest {

    @Test
    fun reportFilter_distinguishesDayModeFromGlobalList() {
        val empty = ReportFilter()
        assertFalse(empty.isActive)
        assertFalse(empty.isGlobalList)

        val typeOnly = ReportFilter(typeId = 2L)
        assertTrue(typeOnly.isActive)
        assertFalse(typeOnly.isGlobalList)

        val allDates = ReportFilter(showAllDates = true)
        assertTrue(allDates.isActive)
        assertTrue(allDates.isGlobalList)

        val withoutLoc = ReportFilter(onlyWithoutLocation = true)
        assertTrue(withoutLoc.isActive)
        assertTrue(withoutLoc.isGlobalList)
    }

    @Test
    fun reportLimits_matchSpecification() {
        assertEquals(20, ReportLimits.MAX_ATTACHMENTS_PER_REPORT)
        assertEquals(10, ReportLimits.MAX_LOCATIONS_PER_REPORT)
    }
}

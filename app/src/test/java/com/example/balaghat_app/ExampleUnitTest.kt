package com.example.balaghat_app

import com.example.balaghat_app.domain.model.Report
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportLimits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportFilterTest {

    @Test
    fun reportDisplayTitle_fallsBackCleanlyWhenTitleIsOptional() {
        val withTitle = Report(id = 1L, typeId = 1L, title = "انقطاع كهرباء", description = "تفاصيل", reportDate = 0L)
        assertEquals("انقطاع كهرباء", withTitle.displayTitle("بلاغ بدون عنوان"))

        val blankTitleWithDesc = Report(id = 2L, typeId = 1L, title = "  ", description = "تسرب مياه في الحي", reportDate = 0L)
        assertEquals("تسرب مياه في الحي", blankTitleWithDesc.displayTitle("بلاغ بدون عنوان"))

        val bothBlank = Report(id = 3L, typeId = 1L, title = "", description = "", reportDate = 0L)
        assertEquals("بلاغ بدون عنوان", bothBlank.displayTitle("بلاغ بدون عنوان"))
    }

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

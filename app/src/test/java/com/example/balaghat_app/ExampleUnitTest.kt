package com.example.balaghat_app

import com.example.balaghat_app.domain.model.Report
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportLimits
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.UntitledDisplayMode
import com.example.balaghat_app.domain.util.CoordinateFormatKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportFilterTest {

    @Test
    fun reportDisplayTitle_fallsBackCleanlyWhenTitleIsOptional() {
        val withTitle = Report(id = 1L, typeId = 1L, title = "انقطاع كهرباء", description = "تفاصيل", reportDate = 0L)
        assertEquals("انقطاع كهرباء", withTitle.displayTitle("بدون عنوان"))

        val blankTitleWithDesc = Report(id = 2L, typeId = 1L, title = "  ", description = "تسرب مياه في الحي", reportDate = 0L)
        assertEquals("تسرب مياه في الحي", blankTitleWithDesc.displayTitle("بدون عنوان"))

        val bothBlank = Report(id = 3L, typeId = null, title = "", description = "", reportDate = 0L)
        assertNull(bothBlank.typeId)
        assertEquals("بدون عنوان", bothBlank.displayTitle("بدون عنوان"))
    }

    @Test
    fun resolveTitle_respectsUntitledDisplayModes() {
        val blankTitleWithDesc = Report(id = 1L, typeId = 1L, title = "", description = "السطر الأول\nالثاني", reportDate = 0L)
        val bothBlank = Report(id = 2L, typeId = 1L, title = "", description = "   ", reportDate = 0L)

        assertNull(blankTitleWithDesc.resolveTitle("بدون عنوان", UntitledDisplayMode.HIDE_TITLE))
        assertEquals("بدون عنوان", bothBlank.resolveTitle("بدون عنوان", UntitledDisplayMode.HIDE_TITLE))
        assertEquals("بدون عنوان", blankTitleWithDesc.resolveTitle("بدون عنوان", UntitledDisplayMode.SHOW_FALLBACK_LABEL))
        assertEquals("السطر الأول", blankTitleWithDesc.resolveTitle("بدون عنوان", UntitledDisplayMode.FIRST_LINE_PREVIEW))
    }

    @Test
    fun reportFilter_distinguishesDayModeFromGlobalList() {
        val empty = ReportFilter()
        assertFalse(empty.isActive)
        assertFalse(empty.isGlobalList)

        val typeOnly = ReportFilter(typeIds = setOf(2L))
        assertTrue(typeOnly.isActive)
        assertFalse(typeOnly.isGlobalList)

        val allDates = ReportFilter(showAllDates = true)
        assertTrue(allDates.isActive)
        assertTrue(allDates.isGlobalList)

        val primarySourceOnly = ReportFilter(primarySourceIds = setOf(3L))
        assertTrue(primarySourceOnly.isActive)

        val classificationOnly = ReportFilter(classificationIds = setOf(4L))
        assertTrue(classificationOnly.isActive)

        val withoutLoc = ReportFilter(onlyWithoutLocation = true)
        assertTrue(withoutLoc.isActive)
        assertTrue(withoutLoc.isGlobalList)
    }

    @Test
    fun reportLimits_matchSpecification() {
        assertEquals(20, ReportLimits.MAX_ATTACHMENTS_PER_REPORT)
    }

    @Test
    fun reportLocation_preservesFormatKindAndFormattedText() {
        val loc = ReportLocation(
            latitude = 13.626084,
            longitude = 44.094411,
            name = "نقطة المراقبة",
            formatKind = CoordinateFormatKind.MGRS,
            formattedText = "38P MA 02045 06556"
        )
        assertEquals("نقطة المراقبة", loc.name)
        assertEquals("MGRS", loc.formatKind.shortBadge())
        assertEquals("38P MA 02045 06556", loc.resolvedCoordinateText())
    }
}

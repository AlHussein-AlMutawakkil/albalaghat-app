package com.example.balaghat_app

import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.AppPreferences
import com.example.balaghat_app.domain.model.Report
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportPrimarySource
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.model.SavedShareTemplate
import com.example.balaghat_app.domain.util.CoordinateFormatKind
import com.example.balaghat_app.domain.util.ReportTemplateFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportTemplateFormatterTest {

    @Test
    fun formatReport_appliesCustomArabicTemplateAndDropsEmptyLinesAndConditionals() {
        val details = ReportWithDetails(
            report = Report(
                id = 1L,
                typeId = 1L,
                sourceId = null,
                primarySourceId = 2L,
                classificationId = null,
                title = "بلاغ عاجل",
                description = "انقطاع خط المياه الرئيسي",
                reportDate = 1795804665881L
            ),
            type = ReportType(1L, "صيانة"),
            source = null,
            primarySource = ReportPrimarySource(2L, "العمليات"),
            classification = null,
            locations = listOf(
                ReportLocation(
                    latitude = 13.52020,
                    longitude = 43.99870,
                    name = "المحطة",
                    formatKind = CoordinateFormatKind.DD,
                    formattedText = "13.52020, 43.99870"
                ),
                ReportLocation(
                    latitude = 13.60000,
                    longitude = 44.10000,
                    name = null,
                    formatKind = CoordinateFormatKind.DMS,
                    formattedText = "13°36'00.00\" N 44°06'00.00\" E"
                )
            ),
            attachments = emptyList()
        )

        val prefs = AppPreferences(
            language = AppLanguage.ARABIC,
            shareTemplate = """
                == {العنوان} ==
                النوع: {النوع}
                مصدر المعلومة: {مصدر_المعلومة}
                المصدر: {المصدر}
                [التصنيف: {التصنيف}]
                [{التاريخ} · {الوقت}]
                المواقع:
                {المواقع}
                التفاصيل: {التفاصيل}
            """.trimIndent(),
            shareLocationTemplate = "[{الاسم}: ]{الإحداثيات}",
            shareLocationsSeparator = " | "
        )

        val rendered = ReportTemplateFormatter.formatReport(details, prefs, "بدون عنوان")

        assertTrue(rendered.contains("== بلاغ عاجل =="))
        assertTrue(rendered.contains("النوع: صيانة"))
        assertTrue(rendered.contains("المصدر: العمليات"))
        // Missing source & classification lines/blocks should automatically disappear
        assertFalse(rendered.contains("مصدر المعلومة:"))
        assertFalse(rendered.contains("التصنيف:"))
        // Locations use custom pattern + separator cleanly
        assertTrue(rendered.contains("المحطة: 13.52020, 43.99870 | 13°36'00.00\" N 44°06'00.00\" E"))
        assertTrue(rendered.contains("التفاصيل: انقطاع خط المياه الرئيسي"))
    }

    @Test
    fun formatReport_preservesLiteralBracketTagsWithoutPlaceholders() {
        val sample = ReportTemplateFormatter.sampleReport(AppLanguage.ARABIC)
        val prefs = AppPreferences(
            shareTemplate = "{العنوان}\n{المواقع}",
            shareLocationTemplate = "[[MGRS] ]{الإحداثيات} ({الرابط})"
        )
        // Literal [DD] without variable should stay if written as e.g. "(DD) {الإحداثيات}" or "[موقع] {الإحداثيات}"
        val prefsLiteral = AppPreferences(
            shareTemplate = "{العنوان}\n{المواقع}",
            shareLocationTemplate = "[موقع] {الإحداثيات}"
        )
        val rendered = ReportTemplateFormatter.formatReport(sample, prefsLiteral, "بدون عنوان")
        assertTrue(rendered.contains("[موقع] 13.52020, 43.99870"))

        val renderedNested = ReportTemplateFormatter.formatReport(sample, prefs, "بدون عنوان")
        assertTrue(renderedNested.contains("13.52020, 43.99870"))
        assertTrue(renderedNested.contains("https://maps.google.com/?q=13.520200,43.998700"))
    }

    @Test
    fun allTemplates_startsWithSingleDefaultAndFormatsOverrideAndRoundTripsJson() {
        val sample = ReportTemplateFormatter.sampleReport(AppLanguage.ARABIC)
        val defaultOnly = ReportTemplateFormatter.allTemplates(AppPreferences(), "الافتراضي")
        assertEquals(1, defaultOnly.size)
        assertTrue(defaultOnly.first().isDefault)

        val custom = SavedShareTemplate(
            id = "tpl_custom_1",
            name = "مختصر \"ميداني\"",
            bodyTemplate = "بلاغ: {العنوان}\nالتاريخ: {التاريخ}"
        )
        val encoded = ReportTemplateFormatter.encodeTemplatesJson(listOf(custom))
        val decoded = ReportTemplateFormatter.decodeTemplatesJson(encoded)
        assertEquals(1, decoded.size)
        assertEquals(custom.id, decoded.first().id)
        assertEquals(custom.name, decoded.first().name)
        assertEquals(custom.bodyTemplate, decoded.first().bodyTemplate)

        val prefs = AppPreferences(
            customShareTemplates = decoded,
            activeShareTemplateId = ReportTemplateFormatter.DEFAULT_TEMPLATE_ID
        )
        val withCustom = ReportTemplateFormatter.allTemplates(prefs, "الافتراضي")
        assertEquals(2, withCustom.size)

        val customFormatted = ReportTemplateFormatter.formatReport(
            details = sample,
            preferences = prefs,
            untitledFallback = "بدون عنوان",
            templateIdOverride = custom.id
        )
        assertTrue(customFormatted.startsWith("بلاغ: انقطاع كهرباء في الشارع العام"))
        assertFalse(customFormatted.contains("صيانة"))
    }

    @Test
    fun formatReport_preservesNewlineAndBlankLineSeparatorsAndShortDateToken() {
        val report = Report(
            id = 5L,
            title = "اختبار المواقع",
            description = "تفاصيل",
            reportDate = 1796800000000L
        )
        val details = ReportWithDetails(
            report = report,
            locations = listOf(
                ReportLocation(1L, 5L, 13.52020, 43.99870, name = null, formatKind = CoordinateFormatKind.DD, formattedText = "13.52020\n43.99870"),
                ReportLocation(2L, 5L, 13.60000, 44.10000, name = null, formatKind = CoordinateFormatKind.DD, formattedText = "13.60000\n44.10000")
            ),
            attachments = emptyList()
        )

        val prefsNewline = AppPreferences(
            language = AppLanguage.ARABIC,
            shareTemplate = "{المواقع}",
            shareLocationTemplate = "[{الصيغة}: ]{الإحداثيات}",
            shareLocationsSeparator = "\n"
        )
        val outNewline = ReportTemplateFormatter.formatReport(details, prefsNewline, "بدون عنوان")
        assertTrue(outNewline.contains("43.99870\nDD: 13.60000"))

        val prefsBlankLine = prefsNewline.copy(shareLocationsSeparator = "\n\n")
        val outBlankLine = ReportTemplateFormatter.formatReport(details, prefsBlankLine, "بدون عنوان")
        assertTrue(outBlankLine.contains("43.99870\n\nDD: 13.60000"))

        val prefsShortDateAr = AppPreferences(
            language = AppLanguage.ARABIC,
            shareTemplate = "{التاريخ_المختصر}"
        )
        val renderedShortAr = ReportTemplateFormatter.formatReport(details, prefsShortDateAr, "بدون عنوان")
        assertTrue(renderedShortAr.isNotBlank())
        assertFalse(renderedShortAr.contains("{التاريخ_المختصر}"))

        val prefsShortDateEn = AppPreferences(
            language = AppLanguage.ENGLISH,
            shareTemplate = "{date_short}"
        )
        val renderedShortEn = ReportTemplateFormatter.formatReport(details, prefsShortDateEn, "Untitled")
        assertTrue(renderedShortEn.isNotBlank())
        assertFalse(renderedShortEn.contains("{date_short}"))
    }
}

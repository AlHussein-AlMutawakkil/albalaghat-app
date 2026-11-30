package com.example.balaghat_app

import com.example.balaghat_app.data.backup.BackupAttachmentRecord
import com.example.balaghat_app.data.backup.BackupJsonCodec
import com.example.balaghat_app.data.backup.BackupLocationRecord
import com.example.balaghat_app.data.backup.BackupPayload
import com.example.balaghat_app.data.backup.BackupPreferencesRecord
import com.example.balaghat_app.data.backup.BackupReportRecord
import com.example.balaghat_app.data.backup.BackupSourceRecord
import com.example.balaghat_app.data.backup.BackupTypeRecord
import com.example.balaghat_app.domain.model.AttachmentKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupJsonCodecTest {

    @Test
    fun encodeAndDecode_roundTripsArabicTextLocationsAndAttachments() {
        val original = BackupPayload(
            version = 3,
            createdAt = 1795816000000L,
            appVersionName = "1.0.0",
            types = listOf(
                BackupTypeRecord(1L, "عام", null),
                BackupTypeRecord(2L, "صيانة", 0xFF1A2BD6)
            ),
            sources = listOf(
                BackupSourceRecord(1L, "مباشر", null),
                BackupSourceRecord(2L, "ميداني", 0xFF3E3E3E)
            ),
            reports = listOf(
                BackupReportRecord(
                    id = 10L,
                    typeId = 2L,
                    sourceId = 1L,
                    title = "انقطاع إنارة \"الشارع\" الرئيسي",
                    description = "سطر أول\nسطر ثاني مع \\ شرط",
                    reportDate = 1795804665881L,
                    deletedAt = 1795815000000L
                )
            ),
            locations = listOf(
                BackupLocationRecord(100L, 10L, 24.7136, 46.6753, "حي العليا", "DMS", "24°42'48.96\" N 046°40'31.08\" E"),
                BackupLocationRecord(101L, 10L, 24.7200, 46.6800, null)
            ),
            attachments = listOf(
                BackupAttachmentRecord(200L, 10L, "photo_1.jpg", AttachmentKind.IMAGE, "صورة الموقع.jpg", 124500L, "abc123def456"),
                BackupAttachmentRecord(201L, 10L, "doc.pdf", AttachmentKind.FILE, "تقرير الحادث.pdf", 48200L, null)
            ),
            preferences = BackupPreferencesRecord(
                themeMode = "DARK",
                language = "ar",
                weekStartDay = 6,
                untitledDisplayMode = "SHOW_FALLBACK_LABEL",
                insertTimeFormat = "NUMERIC_12H",
                insertDateFormat = "TEXTUAL_FULL",
                coordinateExtractionMode = "AUTO_ADD"
            )
        )

        val encoded = BackupJsonCodec.encode(original)
        val decoded = BackupJsonCodec.decode(encoded)

        assertEquals(original.types.size, decoded.types.size)
        assertNull(decoded.types[0].color)
        assertEquals(0xFF1A2BD6L, decoded.types[1].color)
        assertEquals(2, decoded.sources.size)
        assertEquals("مباشر", decoded.sources[0].name)
        assertEquals(1L, decoded.reports[0].sourceId)
        assertEquals(original.reports[0].title, decoded.reports[0].title)
        assertEquals(original.reports[0].description, decoded.reports[0].description)
        assertEquals(1795815000000L, decoded.reports[0].deletedAt)
        assertEquals(2, decoded.locations.size)
        assertEquals("حي العليا", decoded.locations[0].name)
        assertEquals("DMS", decoded.locations[0].formatKind)
        assertEquals("24°42'48.96\" N 046°40'31.08\" E", decoded.locations[0].formattedText)
        assertNull(decoded.locations[1].name)
        assertNull(decoded.locations[1].formatKind)
        assertEquals(AttachmentKind.IMAGE, decoded.attachments[0].kind)
        assertEquals("صورة الموقع.jpg", decoded.attachments[0].displayName)
        assertEquals(124500L, decoded.attachments[0].sizeBytes)
        assertEquals("abc123def456", decoded.attachments[0].sha256)
        assertEquals(AttachmentKind.FILE, decoded.attachments[1].kind)
        assertEquals("تقرير الحادث.pdf", decoded.attachments[1].displayName)
        assertEquals(48200L, decoded.attachments[1].sizeBytes)
        assertNull(decoded.attachments[1].sha256)
        assertEquals(3, decoded.version)
        assertEquals(1795816000000L, decoded.createdAt)
        assertEquals("1.0.0", decoded.appVersionName)
        assertEquals("AUTO_ADD", decoded.preferences?.coordinateExtractionMode)
    }
}

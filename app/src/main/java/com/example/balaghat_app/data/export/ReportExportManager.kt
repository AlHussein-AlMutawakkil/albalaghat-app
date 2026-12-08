package com.example.balaghat_app.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.balaghat_app.data.backup.BackupManager
import com.example.balaghat_app.domain.model.AppLanguage
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.util.CoordinatesUtils
import com.example.balaghat_app.domain.util.DateTimeUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

enum class ExportFormat(
    val mimeType: String,
    val extension: String
) {
    ZIP("application/zip", "zip"),
    EXCEL("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "xlsx"),
    PDF("application/pdf", "pdf")
}

/**
 * Exports filtered reports in ZIP (portable backup subset), Excel (.xlsx), or PDF format.
 */
@Singleton
class ReportExportManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val backupManager: BackupManager
) {

    suspend fun export(
        format: ExportFormat,
        reports: List<ReportWithDetails>,
        language: AppLanguage,
        untitledLabel: String,
        filterSummary: String?,
        destinationUri: Uri
    ): Int = when (format) {
        ExportFormat.ZIP -> backupManager.exportFilteredReports(reports, destinationUri)
        ExportFormat.EXCEL -> exportExcel(reports, language, untitledLabel, destinationUri)
        ExportFormat.PDF -> exportPdf(reports, language, untitledLabel, filterSummary, destinationUri)
    }

    private suspend fun exportExcel(
        reports: List<ReportWithDetails>,
        language: AppLanguage,
        untitledLabel: String,
        destinationUri: Uri
    ): Int = withContext(Dispatchers.IO) {
        val isArabic = language == AppLanguage.ARABIC
        val columns = if (isArabic) {
            listOf(
                XlsxWriter.ColumnSpec("التاريخ", 14),
                XlsxWriter.ColumnSpec("الوقت", 10),
                XlsxWriter.ColumnSpec("النوع", 18),
                XlsxWriter.ColumnSpec("مصدر المعلومة", 18),
                XlsxWriter.ColumnSpec("المصدر", 18),
                XlsxWriter.ColumnSpec("التصنيف", 18),
                XlsxWriter.ColumnSpec("العنوان", 28),
                XlsxWriter.ColumnSpec("التفاصيل", 45),
                XlsxWriter.ColumnSpec("الإحداثيات", 34),
                XlsxWriter.ColumnSpec("المرفقات", 12)
            )
        } else {
            listOf(
                XlsxWriter.ColumnSpec("Date", 14),
                XlsxWriter.ColumnSpec("Time", 10),
                XlsxWriter.ColumnSpec("Type", 18),
                XlsxWriter.ColumnSpec("Info Source", 18),
                XlsxWriter.ColumnSpec("Source", 18),
                XlsxWriter.ColumnSpec("Classification", 18),
                XlsxWriter.ColumnSpec("Title", 28),
                XlsxWriter.ColumnSpec("Description", 45),
                XlsxWriter.ColumnSpec("Coordinates", 34),
                XlsxWriter.ColumnSpec("Attachments", 12)
            )
        }

        val rows = reports.map { item ->
            val locationsText = item.locations.joinToString(" | ") { loc ->
                val coords = loc.resolvedCoordinateText()
                val badge = "[${loc.formatKind.shortBadge()}]"
                if (!loc.name.isNullOrBlank()) "${loc.name} ($coords) $badge" else "$coords $badge"
            }
            listOf(
                DateTimeUtils.formatDate(item.report.reportDate),
                DateTimeUtils.formatTime(item.report.reportDate),
                item.type?.name.orEmpty(),
                item.source?.name.orEmpty(),
                item.primarySource?.name.orEmpty(),
                item.classification?.name.orEmpty(),
                item.report.displayTitle(untitledLabel),
                item.report.description,
                locationsText,
                item.attachments.size.toString()
            )
        }

        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
            XlsxWriter.write(
                outputStream = out,
                sheetName = if (isArabic) "البلاغات" else "Reports",
                columns = columns,
                rows = rows,
                isRtl = isArabic
            )
        } ?: error("Cannot open output stream for Excel export")

        reports.size
    }

    private suspend fun exportPdf(
        reports: List<ReportWithDetails>,
        language: AppLanguage,
        untitledLabel: String,
        filterSummary: String?,
        destinationUri: Uri
    ): Int = withContext(Dispatchers.IO) {
        val isArabic = language == AppLanguage.ARABIC
        val textDir = if (isArabic) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR
        val contentWidth = PAGE_WIDTH - (MARGIN * 2)

        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1A1A")
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#666666")
            textSize = 10f
            typeface = Typeface.SANS_SERIF
        }
        val dateHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#555555")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val reportTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1A1A")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A2A2A")
            textSize = 10.5f
            typeface = Typeface.SANS_SERIF
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DEDEDE")
            strokeWidth = 0.8f
        }

        val document = PdfDocument()
        try {
            var pageNumber = 1
            var page = startNewPage(document, pageNumber)
            var canvas = page.canvas
            var y = MARGIN.toFloat()

            fun finishAndStartNextPage() {
                drawPageFooter(canvas, pageNumber, metaPaint)
                document.finishPage(page)
                pageNumber++
                page = startNewPage(document, pageNumber)
                canvas = page.canvas
                y = MARGIN.toFloat()
            }

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    finishAndStartNextPage()
                }
            }

            // Document Header
            val docTitle = if (isArabic) "تقرير البلاغات" else "Balaghat Reports"
            val docTitleLayout = buildLayout(docTitle, headerTitlePaint, contentWidth, textDir)
            docTitleLayout.drawAt(canvas, MARGIN.toFloat(), y)
            y += docTitleLayout.height + 4f

            val nowStamp = "${DateTimeUtils.formatDate(System.currentTimeMillis())} · ${DateTimeUtils.formatTime(System.currentTimeMillis())}"
            val countLine = if (isArabic) {
                "إجمالي البلاغات: ${reports.size}  |  تاريخ التصدير: $nowStamp"
            } else {
                "Total reports: ${reports.size}  |  Exported: $nowStamp"
            }
            val countLayout = buildLayout(countLine, metaPaint, contentWidth, textDir)
            countLayout.drawAt(canvas, MARGIN.toFloat(), y)
            y += countLayout.height + 3f

            if (!filterSummary.isNullOrBlank()) {
                val filterLine = if (isArabic) "الفلتر: $filterSummary" else "Filter: $filterSummary"
                val filterLayout = buildLayout(filterLine, metaPaint, contentWidth, textDir)
                filterLayout.drawAt(canvas, MARGIN.toFloat(), y)
                y += filterLayout.height + 4f
            }

            y += 6f
            canvas.drawLine(MARGIN.toFloat(), y, (PAGE_WIDTH - MARGIN).toFloat(), y, dividerPaint)
            y += 14f

            // Group reports by day preserving descending sort order
            val groupedByDate: List<Pair<LocalDate, List<ReportWithDetails>>> =
                reports.groupBy { DateTimeUtils.toLocalDate(it.report.reportDate) }.entries
                    .map { it.key to it.value }

            groupedByDate.forEach { (date, dayItems) ->
                ensureSpace(34f)
                val dateStr = DateTimeUtils.formatDate(date)
                val lineY = y + 9f
                val textHalfWidth = dateHeaderPaint.measureText(dateStr) / 2f + 12f
                val centerX = PAGE_WIDTH / 2f
                canvas.drawLine(MARGIN.toFloat(), lineY, centerX - textHalfWidth, lineY, dividerPaint)
                canvas.drawText(dateStr, centerX, lineY + 4f, dateHeaderPaint)
                canvas.drawLine(centerX + textHalfWidth, lineY, (PAGE_WIDTH - MARGIN).toFloat(), lineY, dividerPaint)
                y += 24f

                dayItems.forEachIndexed { idx, item ->
                    val titleLayout = buildLayout(
                        item.report.displayTitle(untitledLabel),
                        reportTitlePaint,
                        contentWidth,
                        textDir
                    )
                    val metaParts = buildList {
                        item.type?.name?.let { add(it) }
                        item.source?.name?.let { add(it) }
                        item.primarySource?.name?.let { add(it) }
                        item.classification?.name?.let { add(it) }
                        add(DateTimeUtils.formatTime(item.report.reportDate))
                        if (item.attachments.isNotEmpty()) {
                            add(if (isArabic) "${item.attachments.size} مرفقات" else "${item.attachments.size} attachments")
                        }
                    }
                    val metaStr = metaParts.joinToString(" · ")
                    val metaLayout = buildLayout(metaStr, metaPaint, contentWidth, textDir)

                    val descText = item.report.description.trim()
                    val descLayout = if (descText.isNotEmpty()) {
                        buildLayout(descText, bodyPaint, contentWidth, textDir)
                    } else null

                    val locText = if (item.locations.isNotEmpty()) {
                        val prefix = if (isArabic) "الإحداثيات: " else "Coordinates: "
                        prefix + item.locations.joinToString(" | ") { loc ->
                            val coords = loc.resolvedCoordinateText()
                            val badge = "[${loc.formatKind.shortBadge()}]"
                            if (!loc.name.isNullOrBlank()) "$badge ${loc.name} · $coords" else "$badge $coords"
                        }
                    } else null
                    val locLayout = locText?.let { buildLayout(it, metaPaint, contentWidth, textDir) }

                    val blockHeight = titleLayout.height + 2f +
                        metaLayout.height +
                        (descLayout?.let { it.height + 4f } ?: 0f) +
                        (locLayout?.let { it.height + 4f } ?: 0f) +
                        14f

                    if (blockHeight <= PAGE_HEIGHT - MARGIN - MARGIN_BOTTOM) {
                        ensureSpace(blockHeight)
                    } else {
                        ensureSpace(titleLayout.height + metaLayout.height + 24f)
                    }

                    titleLayout.drawAt(canvas, MARGIN.toFloat(), y)
                    y += titleLayout.height + 2f

                    metaLayout.drawAt(canvas, MARGIN.toFloat(), y)
                    y += metaLayout.height + 4f

                    if (descLayout != null) {
                        if (y + descLayout.height <= PAGE_HEIGHT - MARGIN_BOTTOM) {
                            descLayout.drawAt(canvas, MARGIN.toFloat(), y)
                            y += descLayout.height + 4f
                        } else {
                            // Split long descriptions across pages cleanly by line
                            for (lineIdx in 0 until descLayout.lineCount) {
                                val lineTop = descLayout.getLineTop(lineIdx)
                                val lineBottom = descLayout.getLineBottom(lineIdx)
                                val lineHeight = (lineBottom - lineTop).toFloat()
                                ensureSpace(lineHeight + 4f)
                                val lineText = descText.substring(
                                    descLayout.getLineStart(lineIdx),
                                    descLayout.getLineEnd(lineIdx)
                                ).trimEnd('\n')
                                val singleLine = buildLayout(lineText, bodyPaint, contentWidth, textDir)
                                singleLine.drawAt(canvas, MARGIN.toFloat(), y)
                                y += singleLine.height
                            }
                            y += 4f
                        }
                    }

                    if (locLayout != null) {
                        ensureSpace(locLayout.height + 4f)
                        locLayout.drawAt(canvas, MARGIN.toFloat(), y)
                        y += locLayout.height + 4f
                    }

                    if (idx < dayItems.lastIndex) {
                        y += 4f
                        ensureSpace(8f)
                        canvas.drawLine(
                            MARGIN.toFloat(),
                            y,
                            (PAGE_WIDTH - MARGIN).toFloat(),
                            y,
                            dividerPaint
                        )
                        y += 8f
                    } else {
                        y += 10f
                    }
                }
            }

            drawPageFooter(canvas, pageNumber, metaPaint)
            document.finishPage(page)

            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                document.writeTo(out)
            } ?: error("Cannot open output stream for PDF export")
        } finally {
            document.close()
        }

        reports.size
    }

    private fun startNewPage(document: PdfDocument, pageNumber: Int): PdfDocument.Page {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        return document.startPage(pageInfo)
    }

    private fun drawPageFooter(canvas: Canvas, pageNumber: Int, paint: TextPaint) {
        val footerPaint = Paint(paint).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText(
            pageNumber.toString(),
            PAGE_WIDTH / 2f,
            (PAGE_HEIGHT - 16).toFloat(),
            footerPaint
        )
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        direction: android.text.TextDirectionHeuristic
    ): StaticLayout = StaticLayout.Builder
        .obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setTextDirection(direction)
        .setIncludePad(false)
        .build()

    private fun StaticLayout.drawAt(canvas: Canvas, x: Float, y: Float) {
        canvas.save()
        canvas.translate(x, y)
        draw(canvas)
        canvas.restore()
    }

    companion object {
        private const val PAGE_WIDTH = 595
        private const val PAGE_HEIGHT = 842
        private const val MARGIN = 36
        private const val MARGIN_BOTTOM = 40
    }
}

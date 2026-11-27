package com.example.balaghat_app.domain.repository

import androidx.paging.PagingData
import com.example.balaghat_app.domain.model.Report
import com.example.balaghat_app.domain.model.ReportAttachment
import com.example.balaghat_app.domain.model.ReportFilter
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportWithDetails
import kotlinx.coroutines.flow.Flow

interface ReportRepository {
    fun observeReportById(id: Long): Flow<ReportWithDetails?>
    suspend fun getReportById(id: Long): ReportWithDetails?
    fun observeReportsForDay(dayStartMillis: Long, dayEndMillis: Long, filter: ReportFilter): Flow<List<ReportWithDetails>>
    fun observeFilteredReports(filter: ReportFilter): Flow<List<ReportWithDetails>>
    fun observePagedFilteredReports(filter: ReportFilter): Flow<PagingData<ReportWithDetails>>
    fun observeReportCountsByDay(rangeStartMillis: Long, rangeEndMillis: Long, filter: ReportFilter): Flow<Map<Long, Int>>
    fun observeAllReportsWithLocations(): Flow<List<ReportWithDetails>>
    fun observeReportsWithoutLocationCount(): Flow<Int>
    fun observeAllReports(): Flow<List<ReportWithDetails>>
    fun observeTrashedReports(): Flow<List<ReportWithDetails>>
    suspend fun saveReport(
        report: Report,
        locations: List<ReportLocation>,
        attachments: List<ReportAttachment>
    ): Long
    suspend fun deleteReport(reportId: Long)
    suspend fun restoreReport(reportId: Long)
    suspend fun permanentlyDeleteReport(reportId: Long)
    suspend fun emptyTrash()
}

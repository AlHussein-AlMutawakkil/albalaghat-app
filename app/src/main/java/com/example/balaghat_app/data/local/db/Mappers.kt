package com.example.balaghat_app.data.local.db

import com.example.balaghat_app.data.local.db.entity.AttachmentEntity
import com.example.balaghat_app.data.local.db.entity.ClassificationEntity
import com.example.balaghat_app.data.local.db.entity.LocationEntity
import com.example.balaghat_app.data.local.db.entity.PrimarySourceEntity
import com.example.balaghat_app.data.local.db.entity.ReportEntity
import com.example.balaghat_app.data.local.db.entity.ReportSourceEntity
import com.example.balaghat_app.data.local.db.entity.ReportTypeEntity
import com.example.balaghat_app.data.local.db.entity.ReportWithRelations
import com.example.balaghat_app.domain.model.Report
import com.example.balaghat_app.domain.model.ReportAttachment
import com.example.balaghat_app.domain.model.ReportClassification
import com.example.balaghat_app.domain.model.ReportLocation
import com.example.balaghat_app.domain.model.ReportPrimarySource
import com.example.balaghat_app.domain.model.ReportSource
import com.example.balaghat_app.domain.model.ReportType
import com.example.balaghat_app.domain.model.ReportWithDetails
import com.example.balaghat_app.domain.util.CoordinateFormatKind

fun ReportTypeEntity.toDomain(): ReportType = ReportType(
    id = id,
    name = name,
    color = color
)

fun ReportType.toEntity(): ReportTypeEntity = ReportTypeEntity(
    id = id,
    name = name,
    color = color
)

fun ReportSourceEntity.toDomain(): ReportSource = ReportSource(
    id = id,
    name = name,
    color = color
)

fun ReportSource.toEntity(): ReportSourceEntity = ReportSourceEntity(
    id = id,
    name = name,
    color = color
)

fun PrimarySourceEntity.toDomain(): ReportPrimarySource = ReportPrimarySource(
    id = id,
    name = name,
    color = color
)

fun ReportPrimarySource.toEntity(): PrimarySourceEntity = PrimarySourceEntity(
    id = id,
    name = name,
    color = color
)

fun ClassificationEntity.toDomain(): ReportClassification = ReportClassification(
    id = id,
    name = name,
    color = color
)

fun ReportClassification.toEntity(): ClassificationEntity = ClassificationEntity(
    id = id,
    name = name,
    color = color
)

fun ReportEntity.toDomain(): Report = Report(
    id = id,
    typeId = typeId,
    sourceId = sourceId,
    primarySourceId = primarySourceId,
    classificationId = classificationId,
    title = title,
    description = description,
    reportDate = reportDate,
    deletedAt = deletedAt
)

fun Report.toEntity(): ReportEntity = ReportEntity(
    id = id,
    typeId = typeId,
    sourceId = sourceId,
    primarySourceId = primarySourceId,
    classificationId = classificationId,
    title = title,
    description = description,
    reportDate = reportDate,
    deletedAt = deletedAt
)

fun LocationEntity.toDomain(): ReportLocation = ReportLocation(
    id = id,
    reportId = reportId,
    latitude = latitude,
    longitude = longitude,
    name = name,
    formatKind = CoordinateFormatKind.fromRaw(formatKind),
    formattedText = formattedText
)

fun ReportLocation.toEntity(reportId: Long): LocationEntity = LocationEntity(
    id = id,
    reportId = reportId,
    latitude = latitude,
    longitude = longitude,
    name = name,
    formatKind = formatKind.name,
    formattedText = formattedText
)

fun AttachmentEntity.toDomain(): ReportAttachment = ReportAttachment(
    id = id,
    reportId = reportId,
    filePath = filePath,
    kind = kind,
    displayName = displayName,
    sizeBytes = sizeBytes
)

fun ReportAttachment.toEntity(reportId: Long): AttachmentEntity = AttachmentEntity(
    id = id,
    reportId = reportId,
    filePath = filePath,
    kind = kind,
    displayName = displayName,
    sizeBytes = sizeBytes
)

fun ReportWithRelations.toDomain(): ReportWithDetails = ReportWithDetails(
    report = report.toDomain(),
    type = type?.toDomain(),
    source = source?.toDomain(),
    primarySource = primarySource?.toDomain(),
    classification = classification?.toDomain(),
    locations = locations.map { it.toDomain() },
    attachments = attachments.map { it.toDomain() }
)

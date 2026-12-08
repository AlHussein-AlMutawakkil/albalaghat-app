package com.example.balaghat_app.data.local.db.entity

import androidx.room.Embedded
import androidx.room.Relation

data class ReportWithRelations(
    @Embedded
    val report: ReportEntity,
    @Relation(
        parentColumn = "typeId",
        entityColumn = "id"
    )
    val type: ReportTypeEntity?,
    @Relation(
        parentColumn = "sourceId",
        entityColumn = "id"
    )
    val source: ReportSourceEntity?,
    @Relation(
        parentColumn = "primarySourceId",
        entityColumn = "id"
    )
    val primarySource: PrimarySourceEntity?,
    @Relation(
        parentColumn = "classificationId",
        entityColumn = "id"
    )
    val classification: ClassificationEntity?,
    @Relation(
        parentColumn = "id",
        entityColumn = "reportId"
    )
    val locations: List<LocationEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "reportId"
    )
    val attachments: List<AttachmentEntity>
)

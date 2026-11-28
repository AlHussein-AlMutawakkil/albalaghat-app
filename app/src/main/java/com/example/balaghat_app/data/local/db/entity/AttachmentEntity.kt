package com.example.balaghat_app.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.balaghat_app.domain.model.AttachmentKind

@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = ReportEntity::class,
            parentColumns = ["id"],
            childColumns = ["reportId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["reportId"])
    ]
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val reportId: Long,
    val filePath: String,
    val kind: AttachmentKind,
    val displayName: String? = null,
    val sizeBytes: Long? = null
)

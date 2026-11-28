package com.example.balaghat_app.data.local.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reports",
    foreignKeys = [
        ForeignKey(
            entity = ReportTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["typeId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ReportSourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["typeId"]),
        Index(value = ["sourceId"]),
        Index(value = ["reportDate"]),
        Index(value = ["deletedAt"])
    ]
)
data class ReportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val typeId: Long,
    val sourceId: Long? = null,
    val title: String,
    val description: String,
    val reportDate: Long,
    val deletedAt: Long? = null
)

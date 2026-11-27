package com.example.balaghat_app.data.local.db

import androidx.room.TypeConverter
import com.example.balaghat_app.domain.model.AttachmentKind

class Converters {
    @TypeConverter
    fun fromAttachmentKind(kind: AttachmentKind): String = kind.name

    @TypeConverter
    fun toAttachmentKind(value: String): AttachmentKind =
        AttachmentKind.entries.firstOrNull { it.name == value } ?: AttachmentKind.FILE
}

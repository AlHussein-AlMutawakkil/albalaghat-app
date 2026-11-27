package com.example.balaghat_app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.balaghat_app.data.local.db.dao.AttachmentDao
import com.example.balaghat_app.data.local.db.dao.LocationDao
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.dao.TypeDao
import com.example.balaghat_app.data.local.db.entity.AttachmentEntity
import com.example.balaghat_app.data.local.db.entity.LocationEntity
import com.example.balaghat_app.data.local.db.entity.ReportEntity
import com.example.balaghat_app.data.local.db.entity.ReportTypeEntity

@Database(
    entities = [
        ReportTypeEntity::class,
        ReportEntity::class,
        LocationEntity::class,
        AttachmentEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class BalaghatDatabase : RoomDatabase() {
    abstract fun typeDao(): TypeDao
    abstract fun reportDao(): ReportDao
    abstract fun locationDao(): LocationDao
    abstract fun attachmentDao(): AttachmentDao

    companion object {
        const val DATABASE_NAME = "balaghat.db"

        val DEFAULT_TYPE_NAMES = listOf("عام", "صيانة", "شكوى")

        val SEED_CALLBACK = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                DEFAULT_TYPE_NAMES.forEach { name ->
                    db.execSQL(
                        "INSERT INTO types (name, color) VALUES (?, NULL)",
                        arrayOf(name)
                    )
                }
            }
        }
    }
}

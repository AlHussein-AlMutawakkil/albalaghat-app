package com.example.balaghat_app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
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
    version = 2,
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

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reports ADD COLUMN deletedAt INTEGER DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reports_deletedAt ON reports(deletedAt)")
            }
        }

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

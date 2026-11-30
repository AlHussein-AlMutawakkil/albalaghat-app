package com.example.balaghat_app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.balaghat_app.data.local.db.dao.AttachmentDao
import com.example.balaghat_app.data.local.db.dao.LocationDao
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.dao.SourceDao
import com.example.balaghat_app.data.local.db.dao.TypeDao
import com.example.balaghat_app.data.local.db.entity.AttachmentEntity
import com.example.balaghat_app.data.local.db.entity.LocationEntity
import com.example.balaghat_app.data.local.db.entity.ReportEntity
import com.example.balaghat_app.data.local.db.entity.ReportSourceEntity
import com.example.balaghat_app.data.local.db.entity.ReportTypeEntity

@Database(
    entities = [
        ReportTypeEntity::class,
        ReportSourceEntity::class,
        ReportEntity::class,
        LocationEntity::class,
        AttachmentEntity::class
    ],
    version = 5,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class BalaghatDatabase : RoomDatabase() {
    abstract fun typeDao(): TypeDao
    abstract fun sourceDao(): SourceDao
    abstract fun reportDao(): ReportDao
    abstract fun locationDao(): LocationDao
    abstract fun attachmentDao(): AttachmentDao

    companion object {
        const val DATABASE_NAME = "balaghat.db"

        val DEFAULT_TYPE_NAMES = listOf("عام", "صيانة", "شكوى")
        val DEFAULT_SOURCE_NAMES = listOf("مباشر", "اتصال هاتفي", "ميداني")

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reports ADD COLUMN deletedAt INTEGER DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_reports_deletedAt ON reports(deletedAt)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `sources` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `color` INTEGER)"
                )
                DEFAULT_SOURCE_NAMES.forEach { name ->
                    db.execSQL(
                        "INSERT INTO sources (name, color) VALUES (?, NULL)",
                        arrayOf(name)
                    )
                }
                db.execSQL(
                    "ALTER TABLE `reports` ADD COLUMN `sourceId` INTEGER DEFAULT NULL REFERENCES `sources`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reports_sourceId` ON `reports`(`sourceId`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `attachments` ADD COLUMN `displayName` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `attachments` ADD COLUMN `sizeBytes` INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `locations` ADD COLUMN `formatKind` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `locations` ADD COLUMN `formattedText` TEXT DEFAULT NULL")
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
                DEFAULT_SOURCE_NAMES.forEach { name ->
                    db.execSQL(
                        "INSERT INTO sources (name, color) VALUES (?, NULL)",
                        arrayOf(name)
                    )
                }
            }
        }
    }
}

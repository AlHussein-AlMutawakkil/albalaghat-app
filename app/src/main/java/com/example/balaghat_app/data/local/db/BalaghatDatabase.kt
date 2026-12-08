package com.example.balaghat_app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.balaghat_app.data.local.db.dao.AttachmentDao
import com.example.balaghat_app.data.local.db.dao.ClassificationDao
import com.example.balaghat_app.data.local.db.dao.LocationDao
import com.example.balaghat_app.data.local.db.dao.PrimarySourceDao
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.dao.SourceDao
import com.example.balaghat_app.data.local.db.dao.TypeDao
import com.example.balaghat_app.data.local.db.entity.AttachmentEntity
import com.example.balaghat_app.data.local.db.entity.ClassificationEntity
import com.example.balaghat_app.data.local.db.entity.LocationEntity
import com.example.balaghat_app.data.local.db.entity.PrimarySourceEntity
import com.example.balaghat_app.data.local.db.entity.ReportEntity
import com.example.balaghat_app.data.local.db.entity.ReportSourceEntity
import com.example.balaghat_app.data.local.db.entity.ReportTypeEntity

@Database(
    entities = [
        ReportTypeEntity::class,
        ReportSourceEntity::class,
        PrimarySourceEntity::class,
        ClassificationEntity::class,
        ReportEntity::class,
        LocationEntity::class,
        AttachmentEntity::class
    ],
    version = 6,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class BalaghatDatabase : RoomDatabase() {
    abstract fun typeDao(): TypeDao
    abstract fun sourceDao(): SourceDao
    abstract fun primarySourceDao(): PrimarySourceDao
    abstract fun classificationDao(): ClassificationDao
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

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `primary_sources` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `color` INTEGER)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `classifications` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `color` INTEGER)"
                )
                db.execSQL(
                    "CREATE TEMP TABLE `_tmp_locations` AS SELECT `id`, `reportId`, `latitude`, `longitude`, `name`, `formatKind`, `formattedText` FROM `locations`"
                )
                db.execSQL(
                    "CREATE TEMP TABLE `_tmp_attachments` AS SELECT `id`, `reportId`, `filePath`, `kind`, `displayName`, `sizeBytes` FROM `attachments`"
                )
                db.execSQL("DROP TABLE `locations`")
                db.execSQL("DROP TABLE `attachments`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reports_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `typeId` INTEGER,
                        `sourceId` INTEGER,
                        `primarySourceId` INTEGER,
                        `classificationId` INTEGER,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `reportDate` INTEGER NOT NULL,
                        `deletedAt` INTEGER,
                        FOREIGN KEY(`typeId`) REFERENCES `types`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT ,
                        FOREIGN KEY(`sourceId`) REFERENCES `sources`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT ,
                        FOREIGN KEY(`primarySourceId`) REFERENCES `primary_sources`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT ,
                        FOREIGN KEY(`classificationId`) REFERENCES `classifications`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `reports_new` (`id`, `typeId`, `sourceId`, `primarySourceId`, `classificationId`, `title`, `description`, `reportDate`, `deletedAt`)
                    SELECT `id`, `typeId`, `sourceId`, NULL, NULL, `title`, `description`, `reportDate`, `deletedAt` FROM `reports`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `reports`")
                db.execSQL("ALTER TABLE `reports_new` RENAME TO `reports`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reports_typeId` ON `reports` (`typeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reports_sourceId` ON `reports` (`sourceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reports_primarySourceId` ON `reports` (`primarySourceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reports_classificationId` ON `reports` (`classificationId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reports_reportDate` ON `reports` (`reportDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reports_deletedAt` ON `reports` (`deletedAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `locations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `reportId` INTEGER NOT NULL,
                        `latitude` REAL NOT NULL,
                        `longitude` REAL NOT NULL,
                        `name` TEXT,
                        `formatKind` TEXT,
                        `formattedText` TEXT,
                        FOREIGN KEY(`reportId`) REFERENCES `reports`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_locations_reportId` ON `locations` (`reportId`)")
                db.execSQL(
                    "INSERT INTO `locations` (`id`, `reportId`, `latitude`, `longitude`, `name`, `formatKind`, `formattedText`) SELECT `id`, `reportId`, `latitude`, `longitude`, `name`, `formatKind`, `formattedText` FROM `_tmp_locations`"
                )
                db.execSQL("DROP TABLE `_tmp_locations`")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `attachments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `reportId` INTEGER NOT NULL,
                        `filePath` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `displayName` TEXT,
                        `sizeBytes` INTEGER,
                        FOREIGN KEY(`reportId`) REFERENCES `reports`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachments_reportId` ON `attachments` (`reportId`)")
                db.execSQL(
                    "INSERT INTO `attachments` (`id`, `reportId`, `filePath`, `kind`, `displayName`, `sizeBytes`) SELECT `id`, `reportId`, `filePath`, `kind`, `displayName`, `sizeBytes` FROM `_tmp_attachments`"
                )
                db.execSQL("DROP TABLE `_tmp_attachments`")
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

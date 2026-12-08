package com.example.balaghat_app.di

import android.content.Context
import androidx.room.Room
import com.example.balaghat_app.data.local.db.BalaghatDatabase
import com.example.balaghat_app.data.local.db.dao.AttachmentDao
import com.example.balaghat_app.data.local.db.dao.ClassificationDao
import com.example.balaghat_app.data.local.db.dao.LocationDao
import com.example.balaghat_app.data.local.db.dao.PrimarySourceDao
import com.example.balaghat_app.data.local.db.dao.ReportDao
import com.example.balaghat_app.data.local.db.dao.SourceDao
import com.example.balaghat_app.data.local.db.dao.TypeDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideBalaghatDatabase(
        @ApplicationContext context: Context
    ): BalaghatDatabase = Room.databaseBuilder(
        context,
        BalaghatDatabase::class.java,
        BalaghatDatabase.DATABASE_NAME
    )
        .addMigrations(
            BalaghatDatabase.MIGRATION_1_2,
            BalaghatDatabase.MIGRATION_2_3,
            BalaghatDatabase.MIGRATION_3_4,
            BalaghatDatabase.MIGRATION_4_5,
            BalaghatDatabase.MIGRATION_5_6
        )
        .addCallback(BalaghatDatabase.SEED_CALLBACK)
        .build()

    @Provides
    fun provideTypeDao(database: BalaghatDatabase): TypeDao = database.typeDao()

    @Provides
    fun provideSourceDao(database: BalaghatDatabase): SourceDao = database.sourceDao()

    @Provides
    fun providePrimarySourceDao(database: BalaghatDatabase): PrimarySourceDao = database.primarySourceDao()

    @Provides
    fun provideClassificationDao(database: BalaghatDatabase): ClassificationDao = database.classificationDao()

    @Provides
    fun provideReportDao(database: BalaghatDatabase): ReportDao = database.reportDao()

    @Provides
    fun provideLocationDao(database: BalaghatDatabase): LocationDao = database.locationDao()

    @Provides
    fun provideAttachmentDao(database: BalaghatDatabase): AttachmentDao = database.attachmentDao()
}

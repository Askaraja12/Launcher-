package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.LaunchProfileEntity

@Database(
    entities = [LaunchProfileEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AcDatabase : RoomDatabase() {
    abstract fun launchProfileDao(): LaunchProfileDao

    companion object {
        @Volatile
        private var INSTANCE: AcDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE launch_profiles ADD COLUMN fpsLock INTEGER NOT NULL DEFAULT 60")
                db.execSQL("ALTER TABLE launch_profiles ADD COLUMN shadowQuality INTEGER NOT NULL DEFAULT 1024")
                db.execSQL("ALTER TABLE launch_profiles ADD COLUMN aaSamples INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE launch_profiles ADD COLUMN reflectionFaces INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE launch_profiles ADD COLUMN smokeEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE launch_profiles ADD COLUMN postProcessEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AcDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AcDatabase::class.java,
                    "ac_launcher_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

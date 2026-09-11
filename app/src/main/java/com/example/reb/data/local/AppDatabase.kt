package com.example.reb.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.reb.data.local.converter.Converters
import com.example.reb.data.local.dao.*
import com.example.reb.data.local.entity.*

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfile::class,
        DailyRecord::class,
        Medication::class,
        MedicationLog::class,
        SecurityPlan::class,
        EmergencyContact::class
    ],
    version = 11,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userProfileDao(): UserProfileDao
    abstract fun dailyRecordDao(): DailyRecordDao
    abstract fun medicationDao(): MedicationDao
    abstract fun medicationLogDao(): MedicationLogDao
    abstract fun securityPlanDao(): SecurityPlanDao
    abstract fun emergencyContactDao(): EmergencyContactDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Non-destructive migration updating medication dosage columns to REAL (Double)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `medications_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `dailyDose` TEXT NOT NULL,
                        `frequencyHours` INTEGER,
                        `pillsPerDose` REAL,
                        `startDate` INTEGER NOT NULL,
                        `endDate` INTEGER,
                        `isSuspended` INTEGER NOT NULL,
                        `targetPillsPerDay` REAL NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `medications_new` (`id`, `userId`, `name`, `dailyDose`, `frequencyHours`, `pillsPerDose`, `startDate`, `endDate`, `isSuspended`, `targetPillsPerDay`, `isSynced`, `updatedAt`)
                    SELECT `id`, COALESCE(`userId`, 'guest'), `name`, `dailyDose`, `frequencyHours`, CAST(`pillsPerDose` AS REAL), COALESCE(`startDate`, 0), `endDate`, `isSuspended`, CAST(`targetPillsPerDay` AS REAL), `isSynced`, `updatedAt` FROM `medications`
                """.trimIndent())
                db.execSQL("DROP TABLE `medications`")
                db.execSQL("ALTER TABLE `medications_new` RENAME TO `medications`")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `medication_logs_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `dailyRecordDate` TEXT NOT NULL,
                        `medicationId` INTEGER NOT NULL,
                        `pillsTaken` REAL NOT NULL,
                        `isSynced` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`medicationId`) REFERENCES `medications`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("""
                    INSERT INTO `medication_logs_new` (`id`, `userId`, `dailyRecordDate`, `medicationId`, `pillsTaken`, `isSynced`, `updatedAt`)
                    SELECT `id`, COALESCE(`userId`, 'guest'), `dailyRecordDate`, `medicationId`, CAST(`pillsTaken` AS REAL), `isSynced`, `updatedAt` FROM `medication_logs`
                """.trimIndent())
                db.execSQL("DROP TABLE `medication_logs`")
                db.execSQL("ALTER TABLE `medication_logs_new` RENAME TO `medication_logs`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_medication_logs_dailyRecordDate` ON `medication_logs` (`dailyRecordDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_medication_logs_medicationId` ON `medication_logs` (`medicationId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_medication_logs_userId_dailyRecordDate_medicationId` ON `medication_logs` (`userId`, `dailyRecordDate`, `medicationId`)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mood_tracker_database"
                )
                .addMigrations(MIGRATION_10_11)
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

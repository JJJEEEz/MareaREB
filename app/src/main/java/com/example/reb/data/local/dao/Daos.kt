package com.example.reb.data.local.dao

import androidx.room.*
import com.example.reb.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles LIMIT 1")
    fun getUserProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profiles LIMIT 1")
    suspend fun getUserProfileOnce(): UserProfile?

    @Upsert
    suspend fun insertOrUpdateProfile(profile: UserProfile)

    @Query("SELECT * FROM user_profiles WHERE isSynced = 0")
    suspend fun getUnsyncedProfiles(): List<UserProfile>
}

@Dao
interface DailyRecordDao {
    @Query("SELECT * FROM daily_records WHERE userId = :userId ORDER BY date DESC")
    fun getAllDailyRecordsByUser(userId: String): Flow<List<DailyRecord>>

    @Query("SELECT * FROM daily_records ORDER BY date DESC")
    fun getAllDailyRecords(): Flow<List<DailyRecord>>

    @Query("SELECT * FROM daily_records WHERE userId = :userId ORDER BY date ASC")
    suspend fun getAllDailyRecordsOnceByUser(userId: String): List<DailyRecord>

    @Query("SELECT * FROM daily_records ORDER BY date ASC")
    suspend fun getAllDailyRecordsOnce(): List<DailyRecord>

    @Query("SELECT * FROM daily_records WHERE date = :date ORDER BY CASE WHEN userId = :userId THEN 0 ELSE 1 END, updatedAt DESC LIMIT 1")
    fun getDailyRecordByDate(date: String, userId: String): Flow<DailyRecord?>

    @Query("SELECT * FROM daily_records WHERE date = :date LIMIT 1")
    fun getDailyRecordByDate(date: String): Flow<DailyRecord?>

    @Query("SELECT * FROM daily_records WHERE date = :date ORDER BY CASE WHEN userId = :userId THEN 0 ELSE 1 END, updatedAt DESC LIMIT 1")
    suspend fun getDailyRecordByDateOnce(date: String, userId: String): DailyRecord?

    @Query("SELECT * FROM daily_records WHERE date = :date LIMIT 1")
    suspend fun getDailyRecordByDateOnce(date: String): DailyRecord?

    @Query("SELECT weight FROM daily_records WHERE date < :date AND weight IS NOT NULL AND weight > 0 ORDER BY CASE WHEN userId = :userId THEN 0 ELSE 1 END, date DESC LIMIT 1")
    suspend fun getLatestWeightBeforeDate(date: String, userId: String): Float?

    @Query("SELECT weight FROM daily_records WHERE date < :date AND weight IS NOT NULL AND weight > 0 ORDER BY date DESC LIMIT 1")
    suspend fun getLatestWeightBeforeDate(date: String): Float?

    @Upsert
    suspend fun insertOrUpdateDailyRecord(record: DailyRecord)

    @Query("DELETE FROM daily_records WHERE date = :date")
    suspend fun deleteDailyRecord(date: String)

    @Query("DELETE FROM daily_records WHERE userId = :userId AND date = :date")
    suspend fun deleteDailyRecordForUser(userId: String, date: String)

    @Query("SELECT * FROM daily_records WHERE isSynced = 0")
    suspend fun getUnsyncedRecords(): List<DailyRecord>
}

@Dao
interface MedicationDao {
    @Query("SELECT * FROM medications ORDER BY name ASC")
    fun getAllMedications(): Flow<List<Medication>>

    @Query("SELECT * FROM medications ORDER BY name ASC")
    suspend fun getAllMedicationsOnce(): List<Medication>

    @Query("SELECT * FROM medications WHERE id = :id")
    suspend fun getMedicationById(id: Long): Medication?

    @Upsert
    suspend fun insertOrUpdateMedication(medication: Medication): Long

    @Delete
    suspend fun deleteMedication(medication: Medication)

    @Query("SELECT * FROM medications WHERE isSynced = 0")
    suspend fun getUnsyncedMedications(): List<Medication>
}

@Dao
interface MedicationLogDao {
    @Query("SELECT * FROM medication_logs")
    fun getAllMedicationLogs(): Flow<List<MedicationLog>>

    @Query("SELECT * FROM medication_logs")
    suspend fun getAllMedicationLogsOnce(): List<MedicationLog>

    @Query("SELECT * FROM medication_logs WHERE dailyRecordDate = :date")
    fun getLogsForDate(date: String): Flow<List<MedicationLog>>

    @Query("SELECT * FROM medication_logs WHERE dailyRecordDate = :date")
    suspend fun getLogsForDateOnce(date: String): List<MedicationLog>

    @Query("SELECT * FROM medication_logs WHERE dailyRecordDate = :date AND medicationId = :medicationId LIMIT 1")
    suspend fun getLogByDateAndMedication(date: String, medicationId: Long): MedicationLog?

    @Upsert
    suspend fun insertOrUpdateLog(log: MedicationLog): Long

    @Delete
    suspend fun deleteLog(log: MedicationLog)

    @Query("SELECT * FROM medication_logs WHERE isSynced = 0")
    suspend fun getUnsyncedLogs(): List<MedicationLog>
}

@Dao
interface SecurityPlanDao {
    @Query("SELECT * FROM security_plans LIMIT 1")
    fun getSecurityPlan(): Flow<SecurityPlan?>

    @Query("SELECT * FROM security_plans LIMIT 1")
    suspend fun getSecurityPlanOnce(): SecurityPlan?

    @Upsert
    suspend fun insertOrUpdateSecurityPlan(plan: SecurityPlan)

    @Query("SELECT * FROM security_plans WHERE isSynced = 0")
    suspend fun getUnsyncedPlans(): List<SecurityPlan>
}

@Dao
interface EmergencyContactDao {
    @Query("SELECT * FROM emergency_contacts ORDER BY name ASC")
    fun getAllContacts(): Flow<List<EmergencyContact>>

    @Query("SELECT * FROM emergency_contacts ORDER BY name ASC")
    suspend fun getAllContactsOnce(): List<EmergencyContact>

    @Query("SELECT * FROM emergency_contacts WHERE id = :id")
    suspend fun getContactById(id: Long): EmergencyContact?

    @Upsert
    suspend fun insertOrUpdateContact(contact: EmergencyContact): Long

    @Delete
    suspend fun deleteContact(contact: EmergencyContact)

    @Query("SELECT * FROM emergency_contacts WHERE isSynced = 0")
    suspend fun getUnsyncedContacts(): List<EmergencyContact>
}

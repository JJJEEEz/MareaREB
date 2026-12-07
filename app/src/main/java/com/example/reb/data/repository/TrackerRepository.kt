package com.example.reb.data.repository

import android.util.Log
import com.example.reb.data.local.dao.DailyRecordDao
import com.example.reb.data.local.dao.MedicationDao
import com.example.reb.data.local.dao.MedicationLogDao
import com.example.reb.data.local.entity.DailyRecord
import com.example.reb.data.local.entity.Medication
import com.example.reb.data.local.entity.MedicationLog
import com.example.reb.data.local.entity.MoodLevel
import com.example.reb.util.IdGenerator
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class TrackerRepository(
    private val dailyRecordDao: DailyRecordDao,
    private val medicationDao: MedicationDao,
    private val medicationLogDao: MedicationLogDao,
    private val supabaseClient: SupabaseClient?
) {

    // --- Flow Streams from Room ---

    fun getDailyRecord(date: String, userId: String = getCurrentUserId()): Flow<DailyRecord?> {
        return dailyRecordDao.getDailyRecordByDate(date, userId)
    }

    fun getAllDailyRecords(userId: String = getCurrentUserId()): Flow<List<DailyRecord>> {
        return if (userId != "guest") dailyRecordDao.getAllDailyRecordsByUser(userId) else dailyRecordDao.getAllDailyRecords()
    }

    suspend fun getAllDailyRecordsOnce(): List<DailyRecord> {
        val uid = getCurrentUserId()
        return if (uid != "guest") dailyRecordDao.getAllDailyRecordsOnceByUser(uid) else dailyRecordDao.getAllDailyRecordsOnce()
    }

    suspend fun getLatestWeightBeforeDate(date: String): Float? {
        return dailyRecordDao.getLatestWeightBeforeDate(date, getCurrentUserId())
    }

    fun getAllMedications(): Flow<List<Medication>> {
        return medicationDao.getAllMedications()
    }

    fun getMedicationLogs(date: String): Flow<List<MedicationLog>> {
        return medicationLogDao.getLogsForDate(date)
    }

    fun getAllMedicationLogs(): Flow<List<MedicationLog>> {
        return medicationLogDao.getAllMedicationLogs()
    }

    suspend fun getAllMedicationLogsOnce(): List<MedicationLog> {
        return medicationLogDao.getAllMedicationLogsOnce()
    }

    private fun getCurrentUserId(): String {
        return try {
            supabaseClient?.auth?.currentUserOrNull()?.id
                ?: supabaseClient?.auth?.currentSessionOrNull()?.user?.id
                ?: "guest"
        } catch (_: Exception) {
            "guest"
        }
    }

    // --- Offline-first Helper for DailyRecord ---

    private suspend fun saveAndSyncRecord(record: DailyRecord) = withContext(Dispatchers.IO) {
        val currentUserId = getCurrentUserId()
        val localRecord = record.copy(userId = currentUserId, isSynced = false, updatedAt = System.currentTimeMillis())
        
        // If user is authenticated, remove any orphaned guest records for this date
        if (currentUserId != "guest") {
            try {
                dailyRecordDao.deleteDailyRecordForUser("guest", record.date)
            } catch (_: Exception) {}
        }

        dailyRecordDao.insertOrUpdateDailyRecord(localRecord)

        if (currentUserId != "guest" && supabaseClient != null) {
            try {
                supabaseClient.postgrest["daily_records"].upsert(localRecord)
                val syncedRecord = localRecord.copy(isSynced = true)
                dailyRecordDao.insertOrUpdateDailyRecord(syncedRecord)
                Log.d("TrackerRepository", "DailyRecord synced to Supabase for user: $currentUserId")
            } catch (e: Exception) {
                Log.e("TrackerRepository", "Error syncing DailyRecord to Supabase", e)
            }
        }
    }

    // --- Writing Operations ---

    suspend fun updateSleep(date: String, sleepHours: Int) {
        val user = supabaseClient?.auth?.currentUserOrNull()
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user
        val currentUserId = user?.id ?: "guest"
        val existing = dailyRecordDao.getDailyRecordByDateOnce(date, currentUserId)
            ?: DailyRecord(
                userId = currentUserId,
                date = date,
                sleepHours = sleepHours,
                moodLevel = MoodLevel.ESTABLE,
                irritableMania = false,
                moodFluctuations = 0
            )
        val updated = existing.copy(sleepHours = sleepHours)
        saveAndSyncRecord(updated)
    }

    suspend fun updateMood(date: String, moodLevel: MoodLevel, irritableMania: Boolean = false) {
        val user = supabaseClient?.auth?.currentUserOrNull()
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user
        val currentUserId = user?.id ?: "guest"
        val existing = dailyRecordDao.getDailyRecordByDateOnce(date, currentUserId)
            ?: DailyRecord(
                userId = currentUserId,
                date = date,
                sleepHours = 8,
                moodLevel = moodLevel,
                irritableMania = irritableMania,
                moodFluctuations = 0
            )
        val updated = existing.copy(moodLevel = moodLevel, irritableMania = irritableMania)
        saveAndSyncRecord(updated)
    }

    suspend fun incrementFluctuations(date: String) {
        val user = supabaseClient?.auth?.currentUserOrNull()
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user
        val currentUserId = user?.id ?: "guest"
        val existing = dailyRecordDao.getDailyRecordByDateOnce(date, currentUserId)
            ?: DailyRecord(
                userId = currentUserId,
                date = date,
                sleepHours = 8,
                moodLevel = MoodLevel.ESTABLE,
                irritableMania = false,
                moodFluctuations = 1
            )
        val updated = existing.copy(moodFluctuations = (existing.moodFluctuations ?: 0) + 1)
        saveAndSyncRecord(updated)
    }

    suspend fun decrementFluctuations(date: String) {
        val currentUserId = getCurrentUserId()
        val existing = dailyRecordDao.getDailyRecordByDateOnce(date, currentUserId) ?: return
        val currentCount = existing.moodFluctuations ?: 0
        if (currentCount <= 0) return
        val updated = existing.copy(moodFluctuations = currentCount - 1)
        saveAndSyncRecord(updated)
    }

    suspend fun saveFullDailyRecord(
        date: String,
        sleepHours: Int,
        moodLevel: MoodLevel,
        irritableMania: Boolean,
        menstrualPeriod: Boolean?,
        comments: String?,
        weight: Float? = null
    ) {
        val user = supabaseClient?.auth?.currentUserOrNull()
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user
        val currentUserId = user?.id ?: "guest"
        val existing = dailyRecordDao.getDailyRecordByDateOnce(date, currentUserId)
            ?: DailyRecord(
                userId = currentUserId,
                date = date,
                sleepHours = sleepHours,
                moodLevel = moodLevel,
                irritableMania = irritableMania,
                menstrualPeriod = menstrualPeriod,
                moodFluctuations = 0,
                additionalComments = comments,
                weight = weight
            )
        val updated = existing.copy(
            sleepHours = sleepHours,
            moodLevel = moodLevel,
            irritableMania = irritableMania,
            menstrualPeriod = menstrualPeriod,
            additionalComments = comments,
            weight = weight
        )
        
        if (existing == updated && existing.isSynced) {
            Log.d("TrackerRepository", "Record has no changes and is already synced. Skipping PUT.")
            return
        }
        
        saveAndSyncRecord(updated)
    }

    suspend fun updateComments(date: String, comments: String?) {
        val user = supabaseClient?.auth?.currentUserOrNull()
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user
        val currentUserId = user?.id ?: "guest"
        val existing = dailyRecordDao.getDailyRecordByDateOnce(date, currentUserId)
            ?: DailyRecord(
                userId = currentUserId,
                date = date,
                sleepHours = 8,
                moodLevel = MoodLevel.ESTABLE,
                irritableMania = false,
                moodFluctuations = 0,
                additionalComments = comments
            )
        val updated = existing.copy(additionalComments = comments)
        saveAndSyncRecord(updated)
    }

    suspend fun logMedication(dailyRecordDate: String, medicationId: Long, pillsTaken: Double) = withContext(Dispatchers.IO) {
        val currentUserId = getCurrentUserId()
        val safePillsTaken = kotlin.math.max(0.0, kotlin.math.round(pillsTaken * 100.0) / 100.0)
        val existing = medicationLogDao.getLogByDateAndMedication(dailyRecordDate, medicationId)
        val log = if (existing != null) {
            existing.copy(
                pillsTaken = safePillsTaken,
                isSynced = false,
                updatedAt = System.currentTimeMillis()
            )
        } else {
            MedicationLog(
                id = IdGenerator.nextId(),
                userId = currentUserId,
                dailyRecordDate = dailyRecordDate,
                medicationId = medicationId,
                pillsTaken = safePillsTaken,
                isSynced = false,
                updatedAt = System.currentTimeMillis()
            )
        }
        val returnedId = medicationLogDao.insertOrUpdateLog(log)
        val resolvedId = if (returnedId != -1L) returnedId else log.id
        val localLog = log.copy(id = resolvedId)

        if (currentUserId != "guest" && supabaseClient != null) {
            try {
                supabaseClient.postgrest["medication_logs"].upsert(localLog)
                medicationLogDao.insertOrUpdateLog(localLog.copy(isSynced = true))
                Log.d("TrackerRepository", "MedicationLog synced to Supabase")
            } catch (e: Exception) {
                Log.e("TrackerRepository", "Error syncing MedicationLog to Supabase", e)
            }
        }
    }

    suspend fun saveMedication(medication: Medication) = withContext(Dispatchers.IO) {
        val user = supabaseClient?.auth?.currentUserOrNull()
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user
        val currentUserId = user?.id ?: "guest"
        val localMed = medication.copy(
            id = if (medication.id == 0L) IdGenerator.nextId() else medication.id,
            userId = currentUserId,
            isSynced = false,
            updatedAt = System.currentTimeMillis()
        )
        val returnedId = medicationDao.insertOrUpdateMedication(localMed)
        val resolvedId = if (returnedId != -1L) returnedId else localMed.id
        val savedMed = localMed.copy(id = resolvedId)

        if (currentUserId != "guest" && supabaseClient != null) {
            try {
                supabaseClient.postgrest["medications"].upsert(savedMed)
                medicationDao.insertOrUpdateMedication(savedMed.copy(isSynced = true))
                Log.d("TrackerRepository", "Medication synced to Supabase")
            } catch (e: Exception) {
                Log.e("TrackerRepository", "Error syncing Medication to Supabase", e)
            }
        }
    }

    suspend fun deleteMedication(medication: Medication) = withContext(Dispatchers.IO) {
        medicationDao.deleteMedication(medication)
        val currentUserId = getCurrentUserId()
        if (currentUserId != "guest" && supabaseClient != null) {
            try {
                supabaseClient.postgrest["medications"].delete {
                    filter {
                        eq("id", medication.id)
                        eq("user_id", currentUserId)
                    }
                }
                Log.d("TrackerRepository", "Medication deleted from Supabase")
            } catch (e: Exception) {
                Log.e("TrackerRepository", "Error deleting Medication from Supabase", e)
            }
        }
    }

    // --- Sync All Unsynced Data ---

    suspend fun syncUnsyncedData() = withContext(Dispatchers.IO) {
        val user = supabaseClient?.auth?.currentUserOrNull()
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user
        val currentUserId = user?.id ?: return@withContext
        if (currentUserId == "guest" || supabaseClient == null) return@withContext

        // Sync Records
        val unsyncedRecords = dailyRecordDao.getUnsyncedRecords()
        for (record in unsyncedRecords) {
            try {
                val wasGuest = record.userId == "guest"
                val toSync = if (wasGuest) record.copy(userId = currentUserId) else record
                supabaseClient.postgrest["daily_records"].upsert(toSync)
                dailyRecordDao.insertOrUpdateDailyRecord(toSync.copy(isSynced = true))
                if (wasGuest) {
                    try {
                        dailyRecordDao.deleteDailyRecordForUser("guest", record.date)
                    } catch (_: Exception) {}
                }
            } catch (e: Exception) {
                Log.e("TrackerRepository", "Error syncing unsynced record", e)
            }
        }

        // Sync Medications
        val unsyncedMeds = medicationDao.getUnsyncedMedications()
        for (med in unsyncedMeds) {
            try {
                val toSync = med.copy(userId = currentUserId)
                supabaseClient.postgrest["medications"].upsert(toSync)
                medicationDao.insertOrUpdateMedication(toSync.copy(isSynced = true))
            } catch (e: Exception) {
                Log.e("TrackerRepository", "Error syncing unsynced medication", e)
            }
        }

        // Sync Medication Logs
        val unsyncedLogs = medicationLogDao.getUnsyncedLogs()
        for (log in unsyncedLogs) {
            try {
                val toSync = log.copy(userId = currentUserId)
                supabaseClient.postgrest["medication_logs"].upsert(toSync)
                medicationLogDao.insertOrUpdateLog(toSync.copy(isSynced = true))
            } catch (e: Exception) {
                Log.e("TrackerRepository", "Error syncing unsynced log", e)
            }
        }
    }

    suspend fun fetchFromRemote() = withContext(Dispatchers.IO) {
        val user = supabaseClient?.auth?.currentUserOrNull()
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user
        val currentUserId = user?.id ?: return@withContext
        if (currentUserId == "guest" || supabaseClient == null) return@withContext

        try {
            Log.d("TrackerRepository", "Fetching remote records for user: $currentUserId")
            val remoteRecords = supabaseClient.postgrest["daily_records"]
                .select { filter { eq("user_id", currentUserId) } }
                .decodeList<DailyRecord>()
            Log.d("TrackerRepository", "Fetched ${remoteRecords.size} daily_records from Supabase. Dates: ${remoteRecords.map { it.date }}")
            for (record in remoteRecords) {
                val local = dailyRecordDao.getDailyRecordByDateOnce(record.date, currentUserId)
                if (local == null || local.userId != currentUserId || (local.isSynced && record.updatedAt >= local.updatedAt)) {
                    dailyRecordDao.insertOrUpdateDailyRecord(record.copy(isSynced = true))
                }
            }
        } catch (e: Exception) {
            Log.e("TrackerRepository", "Error fetching daily_records from Supabase", e)
        }

        try {
            val remoteMeds = supabaseClient.postgrest["medications"]
                .select { filter { eq("user_id", currentUserId) } }
                .decodeList<Medication>()
            Log.d("TrackerRepository", "Fetched ${remoteMeds.size} medications from Supabase")
            for (med in remoteMeds) {
                val local = medicationDao.getMedicationById(med.id)
                if (local == null || local.userId != currentUserId || (local.isSynced && med.updatedAt >= local.updatedAt)) {
                    medicationDao.insertOrUpdateMedication(med.copy(isSynced = true))
                }
            }
        } catch (e: Exception) {
            Log.e("TrackerRepository", "Error fetching medications from Supabase", e)
        }

        try {
            val remoteLogs = supabaseClient.postgrest["medication_logs"]
                .select { filter { eq("user_id", currentUserId) } }
                .decodeList<MedicationLog>()
            Log.d("TrackerRepository", "Fetched ${remoteLogs.size} medication_logs from Supabase")
            for (log in remoteLogs) {
                try {
                    if (medicationDao.getMedicationById(log.medicationId) == null) continue
                    val local = medicationLogDao.getLogByDateAndMedication(log.dailyRecordDate, log.medicationId)
                    if (local == null || local.userId != currentUserId || (local.isSynced && log.updatedAt >= local.updatedAt)) {
                        if (local != null && local.id != log.id) {
                            medicationLogDao.deleteLog(local)
                        }
                        medicationLogDao.insertOrUpdateLog(log.copy(isSynced = true))
                    }
                } catch (e: Exception) {
                    Log.e("TrackerRepository", "Error saving remote medication_log ${log.id}", e)
                }
            }
            Log.d("TrackerRepository", "Tracker data fetched completely for user: $currentUserId")
        } catch (e: Exception) {
            Log.e("TrackerRepository", "Error fetching medication_logs from Supabase", e)
        }
    }
}

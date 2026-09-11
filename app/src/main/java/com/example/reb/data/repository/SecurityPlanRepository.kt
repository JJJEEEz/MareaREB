package com.example.reb.data.repository

import android.util.Log
import com.example.reb.data.local.dao.EmergencyContactDao
import com.example.reb.data.local.dao.SecurityPlanDao
import com.example.reb.data.local.entity.EmergencyContact
import com.example.reb.data.local.entity.SecurityPlan
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SecurityPlanRepository(
    private val securityPlanDao: SecurityPlanDao,
    private val emergencyContactDao: EmergencyContactDao,
    private val supabaseClient: SupabaseClient?
) {

    fun getSecurityPlan(): Flow<SecurityPlan?> {
        return securityPlanDao.getSecurityPlan()
    }

    fun getAllEmergencyContacts(): Flow<List<EmergencyContact>> {
        return emergencyContactDao.getAllContacts()
    }

    suspend fun saveSecurityPlan(plan: SecurityPlan) = withContext(Dispatchers.IO) {
        val currentUserId = supabaseClient?.auth?.currentUserOrNull()?.id
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user?.id
            ?: "guest"
        val localPlan = plan.copy(id = 1, userId = currentUserId, isSynced = false, updatedAt = System.currentTimeMillis())
        securityPlanDao.insertOrUpdateSecurityPlan(localPlan)

        if (currentUserId != "guest" && supabaseClient != null) {
            try {
                supabaseClient.postgrest["security_plans"].upsert(localPlan)
                securityPlanDao.insertOrUpdateSecurityPlan(localPlan.copy(isSynced = true))
                Log.d("SecurityPlanRepository", "SecurityPlan synced to Supabase for user: $currentUserId")
            } catch (e: Exception) {
                Log.e("SecurityPlanRepository", "Error syncing SecurityPlan to Supabase", e)
            }
        }
    }

    suspend fun saveEmergencyContact(contact: EmergencyContact) = withContext(Dispatchers.IO) {
        val currentUserId = supabaseClient?.auth?.currentUserOrNull()?.id
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user?.id
            ?: "guest"
        val localContact = contact.copy(userId = currentUserId, isSynced = false, updatedAt = System.currentTimeMillis())
        val id = emergencyContactDao.insertOrUpdateContact(localContact)
        val savedContact = localContact.copy(id = id)

        if (currentUserId != "guest" && supabaseClient != null) {
            try {
                supabaseClient.postgrest["emergency_contacts"].upsert(savedContact)
                emergencyContactDao.insertOrUpdateContact(savedContact.copy(isSynced = true))
                Log.d("SecurityPlanRepository", "EmergencyContact synced to Supabase")
            } catch (e: Exception) {
                Log.e("SecurityPlanRepository", "Error syncing EmergencyContact to Supabase", e)
            }
        }
    }

    suspend fun deleteEmergencyContact(contact: EmergencyContact) = withContext(Dispatchers.IO) {
        emergencyContactDao.deleteContact(contact)
        val currentUserId = supabaseClient?.auth?.currentUserOrNull()?.id
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user?.id
            ?: "guest"
        if (currentUserId != "guest" && supabaseClient != null) {
            try {
                supabaseClient.postgrest["emergency_contacts"].delete {
                    filter {
                        eq("id", contact.id)
                        eq("user_id", currentUserId)
                    }
                }
            } catch (e: Exception) {
                Log.e("SecurityPlanRepository", "Error deleting EmergencyContact from Supabase", e)
            }
        }
    }

    suspend fun fetchFromRemote() = withContext(Dispatchers.IO) {
        val currentUserId = supabaseClient?.auth?.currentUserOrNull()?.id
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user?.id
            ?: return@withContext
        if (currentUserId == "guest" || supabaseClient == null) return@withContext
        try {
            val remotePlan = supabaseClient.postgrest["security_plans"]
                .select { filter { eq("user_id", currentUserId) } }
                .decodeSingleOrNull<SecurityPlan>()
            if (remotePlan != null) {
                securityPlanDao.insertOrUpdateSecurityPlan(remotePlan.copy(id = 1, isSynced = true))
            }
            val remoteContacts = supabaseClient.postgrest["emergency_contacts"]
                .select { filter { eq("user_id", currentUserId) } }
                .decodeList<EmergencyContact>()
            for (contact in remoteContacts) {
                emergencyContactDao.insertOrUpdateContact(contact.copy(isSynced = true))
            }
            Log.d("SecurityPlanRepository", "SecurityPlan fetched from Supabase for user: $currentUserId")
        } catch (e: Exception) {
            Log.e("SecurityPlanRepository", "Error fetching SecurityPlan from Supabase", e)
        }
    }
}

package com.example.reb.data.repository

import android.util.Log
import com.example.reb.data.local.dao.UserProfileDao
import com.example.reb.data.local.entity.UserProfile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ProfileRepository(
    private val userProfileDao: UserProfileDao,
    private val supabaseClient: SupabaseClient?
) {

    fun getUserProfile(): Flow<UserProfile?> {
        return userProfileDao.getUserProfile()
    }

    suspend fun getUserProfileOnce(): UserProfile? = withContext(Dispatchers.IO) {
        userProfileDao.getUserProfileOnce()
    }

    suspend fun saveUserProfile(profile: UserProfile) = withContext(Dispatchers.IO) {
        val currentUserId = supabaseClient?.auth?.currentUserOrNull()?.id
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user?.id
            ?: "guest"
        val localProfile = profile.copy(id = 1, userId = currentUserId, isSynced = false, updatedAt = System.currentTimeMillis())
        userProfileDao.insertOrUpdateProfile(localProfile)

        if (currentUserId != "guest" && supabaseClient != null) {
            try {
                supabaseClient.postgrest["user_profiles"].upsert(localProfile)
                userProfileDao.insertOrUpdateProfile(localProfile.copy(isSynced = true))
                Log.d("ProfileRepository", "Profile synced successfully to Supabase for user: $currentUserId")
            } catch (e: Exception) {
                Log.e("ProfileRepository", "Error syncing profile to Supabase", e)
            }
        }
    }

    suspend fun syncUnsyncedData() = withContext(Dispatchers.IO) {
        val currentUserId = supabaseClient?.auth?.currentUserOrNull()?.id
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user?.id
            ?: return@withContext
        if (currentUserId == "guest" || supabaseClient == null) return@withContext

        val unsyncedProfiles = userProfileDao.getUnsyncedProfiles()
        for (profile in unsyncedProfiles) {
            try {
                val toSync = profile.copy(userId = currentUserId)
                supabaseClient.postgrest["user_profiles"].upsert(toSync)
                userProfileDao.insertOrUpdateProfile(toSync.copy(isSynced = true))
                Log.d("ProfileRepository", "Synced unsynced profile for user: $currentUserId")
            } catch (e: Exception) {
                Log.e("ProfileRepository", "Error syncing unsynced profile", e)
            }
        }
    }

    suspend fun fetchFromRemote() = withContext(Dispatchers.IO) {
        val currentUserId = supabaseClient?.auth?.currentUserOrNull()?.id
            ?: supabaseClient?.auth?.currentSessionOrNull()?.user?.id
            ?: return@withContext
        if (currentUserId == "guest" || supabaseClient == null) return@withContext
        try {
            val remoteProfile = supabaseClient.postgrest["user_profiles"]
                .select { filter { eq("user_id", currentUserId) } }
                .decodeSingleOrNull<UserProfile>()
            if (remoteProfile != null) {
                val local = userProfileDao.getUserProfileOnce()
                if (local == null || local.userId != currentUserId || (local.isSynced && remoteProfile.updatedAt >= local.updatedAt)) {
                    userProfileDao.insertOrUpdateProfile(remoteProfile.copy(id = 1, isSynced = true))
                    Log.d("ProfileRepository", "Profile fetched from Supabase for user: $currentUserId")
                }
            }
        } catch (e: Exception) {
            Log.e("ProfileRepository", "Error fetching profile from Supabase", e)
        }
    }
}

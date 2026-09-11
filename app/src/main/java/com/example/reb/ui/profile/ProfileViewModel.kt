package com.example.reb.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reb.data.local.entity.UserProfile
import com.example.reb.data.repository.ProfileRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ProfileUiState(
    val userProfile: UserProfile? = null,
    val isInitialLoaded: Boolean = false,
    val isLoading: Boolean = false
)

class ProfileViewModel(
    private val repository: ProfileRepository
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState> = repository.getUserProfile()
        .map { profile -> ProfileUiState(userProfile = profile, isInitialLoaded = true) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ProfileUiState(isInitialLoaded = false)
        )

    fun saveUserProfile(profile: UserProfile) {
        viewModelScope.launch {
            repository.saveUserProfile(profile)
        }
    }
}

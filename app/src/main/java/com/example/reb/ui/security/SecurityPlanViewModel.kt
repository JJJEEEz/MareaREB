package com.example.reb.ui.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reb.data.local.entity.EmergencyContact
import com.example.reb.data.local.entity.SecurityPlan
import com.example.reb.data.repository.SecurityPlanRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SecurityPlanUiState(
    val securityPlan: SecurityPlan? = null,
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val isLoading: Boolean = false
)

class SecurityPlanViewModel(
    private val repository: SecurityPlanRepository
) : ViewModel() {

    val uiState: StateFlow<SecurityPlanUiState> = combine(
        repository.getSecurityPlan(),
        repository.getAllEmergencyContacts()
    ) { plan, contacts ->
        SecurityPlanUiState(
            securityPlan = plan,
            emergencyContacts = contacts,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SecurityPlanUiState()
    )

    fun saveSecurityPlan(plan: SecurityPlan) {
        viewModelScope.launch {
            repository.saveSecurityPlan(plan)
        }
    }

    fun saveEmergencyContact(contact: EmergencyContact) {
        viewModelScope.launch {
            repository.saveEmergencyContact(contact)
        }
    }

    fun deleteEmergencyContact(contact: EmergencyContact) {
        viewModelScope.launch {
            repository.deleteEmergencyContact(contact)
        }
    }
}

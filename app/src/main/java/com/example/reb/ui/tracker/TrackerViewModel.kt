package com.example.reb.ui.tracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reb.data.local.entity.DailyRecord
import com.example.reb.data.local.entity.Medication
import com.example.reb.data.local.entity.MedicationLog
import com.example.reb.data.local.entity.MoodLevel
import com.example.reb.data.repository.TrackerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TrackerUiState(
    val selectedDate: String = LocalDate.now().toString(),
    val currentRecord: DailyRecord? = null,
    val medications: List<Medication> = emptyList(),
    val medicationLogs: List<MedicationLog> = emptyList(),
    val isInitialLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val userMessage: String? = null
)

data class TrackerDataHolder(
    val selectedDate: String,
    val currentRecord: DailyRecord?,
    val medications: List<Medication>,
    val medicationLogs: List<MedicationLog>
)

@OptIn(ExperimentalCoroutinesApi::class)
class TrackerViewModel(
    private val repository: TrackerRepository
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now().toString())
    private val _activeUserId = MutableStateFlow("guest")
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing

    private val _isLoading = MutableStateFlow(false)

    private val _userMessage = MutableStateFlow<String?>(null)

    init {
        // Remote fetch and synchronization is managed globally in MainActivity
    }

    fun setActiveUser(userId: String) {
        _activeUserId.value = userId
    }

    private val _dataFlow = combine(
        _selectedDate,
        combine(_selectedDate, _activeUserId) { d, u -> d to u }
            .flatMapLatest { (date, uid) -> repository.getDailyRecord(date, uid) },
        repository.getAllMedications(),
        _selectedDate.flatMapLatest { date -> repository.getMedicationLogs(date) }
    ) { date, record, meds, logs ->
        TrackerDataHolder(date, record, meds, logs)
    }

    val uiState: StateFlow<TrackerUiState> = combine(
        _dataFlow,
        _isLoading,
        _userMessage
    ) { data, loading, message ->
        TrackerUiState(
            selectedDate = data.selectedDate,
            currentRecord = data.currentRecord,
            medications = data.medications,
            medicationLogs = data.medicationLogs,
            isInitialLoaded = true,
            isLoading = loading,
            userMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TrackerUiState(isInitialLoaded = false)
    )

    val allRecordsFlow: Flow<List<DailyRecord>> = _activeUserId.flatMapLatest { uid ->
        repository.getAllDailyRecords(uid)
    }
    val allMedicationLogsFlow: Flow<List<MedicationLog>> = repository.getAllMedicationLogs()

    suspend fun getAllRecordsOnce(): List<DailyRecord> = repository.getAllDailyRecordsOnce()
    suspend fun getAllMedicationLogsOnce(): List<MedicationLog> = repository.getAllMedicationLogsOnce()
    suspend fun getPreviousDayWeight(date: String): Float? = repository.getLatestWeightBeforeDate(date)

    fun selectDate(date: String) {
        _selectedDate.value = date
    }

    fun forceRefresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.syncUnsyncedData()
            repository.fetchFromRemote()
            _isRefreshing.value = false
        }
    }

    fun updateSleep(sleepHours: Int) {
        viewModelScope.launch {
            repository.updateSleep(_selectedDate.value, sleepHours)
        }
    }

    fun updateMood(moodLevel: MoodLevel, irritableMania: Boolean = false) {
        viewModelScope.launch {
            repository.updateMood(_selectedDate.value, moodLevel, irritableMania)
        }
    }

    fun incrementFluctuations() {
        viewModelScope.launch {
            repository.incrementFluctuations(_selectedDate.value)
        }
    }

    fun decrementFluctuations() {
        viewModelScope.launch {
            repository.decrementFluctuations(_selectedDate.value)
        }
    }

    fun updateComments(comments: String?) {
        viewModelScope.launch {
            repository.updateComments(_selectedDate.value, comments)
        }
    }

    fun saveFullRecord(
        sleepHours: Int,
        moodLevel: MoodLevel,
        irritableMania: Boolean,
        menstrualPeriod: Boolean?,
        comments: String?,
        weight: Float? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.saveFullDailyRecord(
                    _selectedDate.value,
                    sleepHours,
                    moodLevel,
                    irritableMania,
                    menstrualPeriod,
                    comments,
                    weight
                )
                _userMessage.value = "¡Registro diario guardado correctamente!"
            } catch (e: Exception) {
                _userMessage.value = "Error al guardar: ${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun logMedication(medicationId: Long, pillsTaken: Double) {
        viewModelScope.launch {
            repository.logMedication(_selectedDate.value, medicationId, pillsTaken)
        }
    }

    fun saveMedication(medication: Medication) {
        viewModelScope.launch {
            repository.saveMedication(medication)
        }
    }

    fun deleteMedication(medication: Medication) {
        viewModelScope.launch {
            repository.deleteMedication(medication)
        }
    }

    fun syncUnsyncedData() {
        viewModelScope.launch {
            repository.syncUnsyncedData()
        }
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }
}

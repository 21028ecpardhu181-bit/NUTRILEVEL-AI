package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.HairHealthRepository
import com.example.domain.HairJournalEntry
import com.example.domain.HairPhotoAngle
import com.example.domain.HairTreatmentRecord
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HairHubUiState {
    data object Loading : HairHubUiState
    data class Ready(
        val todayDateKey: String,
        val currentYearMonth: String,
        val journalEntries: List<HairJournalEntry>,
        val treatments: List<HairTreatmentRecord>
    ) : HairHubUiState
    data class Error(val message: String) : HairHubUiState
}

class HairHealthViewModel(
    private val repository: HairHealthRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Photo Comparison state: selected angle, left (baseline/earlier) entry ID, right (latest) entry ID, zoom & framing guide
    private val _comparisonAngle = MutableStateFlow(HairPhotoAngle.FRONTAL)
    val comparisonAngle: StateFlow<HairPhotoAngle> = _comparisonAngle.asStateFlow()

    private val _leftComparisonEntryId = MutableStateFlow<String?>(null)
    val leftComparisonEntryId: StateFlow<String?> = _leftComparisonEntryId.asStateFlow()

    private val _rightComparisonEntryId = MutableStateFlow<String?>(null)
    val rightComparisonEntryId: StateFlow<String?> = _rightComparisonEntryId.asStateFlow()

    private val _comparisonZoomScale = MutableStateFlow(1.0f)
    val comparisonZoomScale: StateFlow<Float> = _comparisonZoomScale.asStateFlow()

    private val _comparisonVerticalCropBias = MutableStateFlow(0.0f)
    val comparisonVerticalCropBias: StateFlow<Float> = _comparisonVerticalCropBias.asStateFlow()

    private val _showAlignmentGrid = MutableStateFlow(true)
    val showAlignmentGrid: StateFlow<Boolean> = _showAlignmentGrid.asStateFlow()

    // Selected report month (yyyy-MM)
    private val _selectedReportMonth = MutableStateFlow(repository.currentDateKey().take(7))
    val selectedReportMonth: StateFlow<String> = _selectedReportMonth.asStateFlow()

    val hubState: StateFlow<HairHubUiState> = combine(
        repository.observeHairJournal(currentUserId),
        repository.observeHairTreatments(currentUserId)
    ) { journal, treatments ->
        val todayKey = repository.currentDateKey()
        val sortedJournal = journal.sortedByDescending { it.dateKey }
        HairHubUiState.Ready(
            todayDateKey = todayKey,
            currentYearMonth = todayKey.take(7),
            journalEntries = sortedJournal,
            treatments = treatments
        ) as HairHubUiState
    }.catch { throwable ->
        var cause: Throwable? = throwable
        while (cause is CancellationException && cause.cause != null) {
            cause = cause.cause
        }
        if (cause is CancellationException) throw cause
        val firestoreEx = cause as? FirebaseFirestoreException ?: Exception(cause ?: throwable)
        handleFirestoreError(firestoreEx, OperationType.LIST, "users/$currentUserId/hair_journal")
        emit(HairHubUiState.Error(firestoreEx.localizedMessage ?: "Failed to load hair health data"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HairHubUiState.Loading
    )

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectComparisonAngle(angle: HairPhotoAngle) {
        _comparisonAngle.value = angle
    }

    fun selectLeftComparisonEntry(entryId: String?) {
        _leftComparisonEntryId.value = entryId
    }

    fun selectRightComparisonEntry(entryId: String?) {
        _rightComparisonEntryId.value = entryId
    }

    fun setComparisonZoomScale(scale: Float) {
        _comparisonZoomScale.value = scale.coerceIn(1.0f, 3.0f)
    }

    fun setComparisonVerticalCropBias(bias: Float) {
        _comparisonVerticalCropBias.value = bias.coerceIn(-120f, 120f)
    }

    fun toggleAlignmentGrid(enabled: Boolean) {
        _showAlignmentGrid.value = enabled
    }

    fun resetCropAndZoom() {
        _comparisonZoomScale.value = 1.0f
        _comparisonVerticalCropBias.value = 0.0f
    }

    fun selectReportMonth(yearMonth: String) {
        if (yearMonth.length == 7) {
            _selectedReportMonth.value = yearMonth
        }
    }

    fun saveJournalEntry(entry: HairJournalEntry) {
        viewModelScope.launch {
            val isNew = entry.id.isBlank()
            val result = repository.saveHairJournalEntry(
                userId = currentUserId,
                entry = entry
            )
            result.onSuccess { xp ->
                _statusMessage.value = if (isNew && xp > 0) {
                    "HAIR JOURNAL SAVED (${entry.dateKey}) • +$xp XP"
                } else {
                    "HAIR JOURNAL ENTRY UPDATED (${entry.dateKey})"
                }
            }.onFailure { err ->
                _statusMessage.value = "FAILED TO SAVE HAIR JOURNAL: ${err.localizedMessage}"
            }
        }
    }

    fun deleteJournalEntry(entryId: String) {
        viewModelScope.launch {
            repository.deleteHairJournalEntry(currentUserId, entryId)
                .onSuccess {
                    _statusMessage.value = "HAIR JOURNAL ENTRY REMOVED"
                }
                .onFailure { err ->
                    _statusMessage.value = "DELETE FAILED: ${err.localizedMessage}"
                }
        }
    }

    fun saveTreatment(record: HairTreatmentRecord) {
        viewModelScope.launch {
            val isNew = record.id.isBlank()
            repository.saveHairTreatment(currentUserId, record)
                .onSuccess {
                    _statusMessage.value = if (isNew) {
                        "CLINICIAN TREATMENT ADDED: ${record.productName} (Reminder ${record.reminderTime})"
                    } else {
                        "TREATMENT UPDATED: ${record.productName}"
                    }
                }
                .onFailure { err ->
                    _statusMessage.value = "FAILED TO SAVE TREATMENT: ${err.localizedMessage}"
                }
        }
    }

    fun toggleTreatmentDoseForToday(record: HairTreatmentRecord) {
        viewModelScope.launch {
            val today = repository.currentDateKey()
            repository.toggleTreatmentCompletionForDate(currentUserId, record, today)
                .onSuccess { xp ->
                    _statusMessage.value = if (xp > 0) {
                        "LOGGED ${record.productName} FOR $today • +$xp XP"
                    } else {
                        "UNMARKED ${record.productName} FOR $today"
                    }
                }
                .onFailure { err ->
                    _statusMessage.value = "FAILED TO UPDATE ADHERENCE: ${err.localizedMessage}"
                }
        }
    }

    fun deleteTreatment(treatmentId: String) {
        viewModelScope.launch {
            repository.deleteHairTreatment(currentUserId, treatmentId)
                .onSuccess {
                    _statusMessage.value = "TREATMENT REMOVED FROM TRACKER"
                }
                .onFailure { err ->
                    _statusMessage.value = "DELETE FAILED: ${err.localizedMessage}"
                }
        }
    }
}

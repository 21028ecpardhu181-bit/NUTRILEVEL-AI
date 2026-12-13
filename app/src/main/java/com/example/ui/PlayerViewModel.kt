package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.PreferencesManager
import com.example.data.OnboardingSubmission
import com.example.data.PlayerRepository
import com.example.domain.DailyCheckin
import com.example.domain.FullHealthProfile
import com.example.domain.LevelSystem
import com.example.domain.PlayerLevelInfo
import com.example.domain.PlayerProfile
import com.example.domain.XpEvent
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data class Ready(
        val fullProfile: FullHealthProfile,
        val levelInfo: PlayerLevelInfo,
        val todayCheckin: DailyCheckin,
        val xpEvents: List<XpEvent>,
        val reducedMotion: Boolean
    ) : DashboardUiState {
        val profile: PlayerProfile get() = fullProfile.core
    }
    data class Error(val message: String) : DashboardUiState
}

class PlayerViewModel(
    private val repository: PlayerRepository,
    private val preferencesManager: PreferencesManager,
    private val currentUserId: String,
    private val fallbackDisplayName: String
) : ViewModel() {

    private val dateKey: String = repository.currentDateKey()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)

    init {
        initializeProfile()
    }

    fun retryInitialization() {
        initializeProfile()
    }

    private fun initializeProfile() {
        viewModelScope.launch {
            _initError.value = null
            val localReducedMotion = preferencesManager.reducedMotionFlow.first()
            repository.ensureInitialProfile(
                userId = currentUserId,
                fallbackDisplayName = fallbackDisplayName,
                reducedMotion = localReducedMotion
            ).onFailure { error ->
                val msg = error.localizedMessage ?: "Failed to initialize player profile."
                _initError.value = msg
                _statusBanner.value = msg
            }
        }
    }

    private val healthProfileFlow = combine(
        repository.observeProfile(currentUserId),
        repository.observeLifestyleProfile(currentUserId),
        repository.observeClinicalProfile(currentUserId)
    ) { core, lifestyle, clinical ->
        core?.let { FullHealthProfile(core = it, lifestyle = lifestyle, clinical = clinical) }
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        healthProfileFlow,
        repository.observeDailyCheckin(currentUserId, dateKey),
        repository.observeXpEvents(currentUserId),
        preferencesManager.reducedMotionFlow,
        _initError
    ) { fullProfile, checkin, xpEvents, localReducedMotion, initError ->
        when {
            fullProfile != null -> {
                val effectiveReducedMotion = fullProfile.core.reducedMotion || localReducedMotion
                val levelInfo = LevelSystem.compute(fullProfile.core.totalXp)
                DashboardUiState.Ready(
                    fullProfile = fullProfile,
                    levelInfo = levelInfo,
                    todayCheckin = checkin ?: DailyCheckin(userId = currentUserId, dateKey = dateKey),
                    xpEvents = xpEvents,
                    reducedMotion = effectiveReducedMotion
                )
            }
            initError != null -> DashboardUiState.Error(initError)
            else -> DashboardUiState.Loading
        }
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing player dashboard", rootError)
        emit(DashboardUiState.Error(rootError.localizedMessage ?: "Failed to load player HUD"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DashboardUiState.Loading
    )

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun saveOnboarding(
        existingProfile: PlayerProfile?,
        submission: OnboardingSubmission,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            preferencesManager.setReducedMotion(submission.reducedMotion)
            repository.saveOnboardingProfile(
                userId = currentUserId,
                existingProfile = existingProfile,
                submission = submission
            ).onSuccess { awardedCalibrationXp ->
                _statusBanner.value = when {
                    awardedCalibrationXp -> "ONBOARDING COMPLETE • +100 XP AWARDED"
                    submission.markCompleted -> "HEALTH PROFILE & TARGETS UPDATED"
                    else -> "DRAFT SAVED AT STEP ${submission.onboardingStep}/7"
                }
                onComplete()
            }.onFailure { error ->
                _statusBanner.value = error.localizedMessage ?: "Failed to save onboarding profile."
            }
            _isSaving.value = false
        }
    }

    fun toggleReducedMotion(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setReducedMotion(enabled)
            repository.setReducedMotion(currentUserId, enabled)
                .onSuccess {
                    _statusBanner.value = if (enabled) {
                        "REDUCED MOTION MODE ENABLED"
                    } else {
                        "HOLOGRAPHIC 3D MOTION ENABLED"
                    }
                }
                .onFailure { error ->
                    _statusBanner.value = error.localizedMessage ?: "Failed to update preference."
                }
        }
    }

    fun logWater(deltaMl: Int, targetWaterMl: Int) {
        viewModelScope.launch {
            repository.logWater(currentUserId, dateKey, deltaMl, targetWaterMl)
                .onSuccess { xpAwarded ->
                    _statusBanner.value = if (xpAwarded > 0) {
                        "HYDRATION QUEST COMPLETE • +$xpAwarded XP"
                    } else {
                        "HYDRATION LOGGED (+${deltaMl} ml)"
                    }
                }
                .onFailure { error ->
                    _statusBanner.value = error.localizedMessage ?: "Failed to log hydration."
                }
        }
    }

    fun completeReadinessQuest(sleepHours: Double, energyScore: Int) {
        viewModelScope.launch {
            repository.completeReadinessQuest(currentUserId, dateKey, sleepHours, energyScore)
                .onSuccess { xpAwarded ->
                    _statusBanner.value = if (xpAwarded > 0) {
                        "READINESS QUEST COMPLETE • +$xpAwarded XP"
                    } else {
                        "DAILY READINESS UPDATED"
                    }
                }
                .onFailure { error ->
                    _statusBanner.value = error.localizedMessage ?: "Failed to log readiness."
                }
        }
    }

    fun completeHairProtocolCheck() {
        viewModelScope.launch {
            repository.completeHairProtocolCheck(currentUserId, dateKey)
                .onSuccess { xpAwarded ->
                    if (xpAwarded > 0) {
                        _statusBanner.value = "HAIR & SCALP CHECK-IN COMPLETE • +$xpAwarded XP"
                    }
                }
                .onFailure { error ->
                    _statusBanner.value = error.localizedMessage ?: "Failed to log check-in."
                }
        }
    }

    fun updateCustomNutritionTargets(
        targetCalories: Int,
        targetProteinG: Int,
        targetFatG: Int,
        targetCarbsG: Int,
        targetFiberG: Int,
        dailyBudgetInr: Int? = null
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            if (dailyBudgetInr != null) {
                preferencesManager.setDailyBudgetInr(dailyBudgetInr)
            }
            val budgetLabel = dailyBudgetInr?.let { "₹${it.coerceIn(50, 2000)}/day" }
            repository.updateNutritionTargets(
                userId = currentUserId,
                targetCalories = targetCalories,
                targetProteinG = targetProteinG,
                targetFatG = targetFatG,
                targetCarbsG = targetCarbsG,
                targetFiberG = targetFiberG,
                dailyFoodBudgetLabel = budgetLabel
            ).onSuccess {
                _statusBanner.value = "FITNESS TARGETS UPDATED • ${targetCalories} kcal • ${targetProteinG}g Protein"
            }.onFailure { error ->
                _statusBanner.value = error.localizedMessage ?: "Failed to update nutrition targets."
            }
            _isSaving.value = false
        }
    }

    private companion object {
        const val TAG = "PlayerVM"
    }
}

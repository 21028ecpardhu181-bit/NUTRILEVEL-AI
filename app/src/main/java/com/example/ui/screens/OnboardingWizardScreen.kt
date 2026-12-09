package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.OnboardingSubmission
import com.example.domain.FullHealthProfile
import com.example.domain.NutritionCalculator
import com.example.domain.UnitSystem
import com.example.ui.theme.EmeraldVitality

private val STEP_TITLES = listOf(
    "1. Personal",
    "2. Goals",
    "3. Food",
    "4. Fitness",
    "5. Hair",
    "6. Medical",
    "7. Results"
)

@Composable
fun OnboardingWizardScreen(
    fullProfile: FullHealthProfile,
    initialStep: Int,
    reducedMotion: Boolean,
    isSaving: Boolean,
    onSubmitOnboarding: (OnboardingSubmission) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val core = fullProfile.core
    val lifestyle = fullProfile.lifestyle
    val clinical = fullProfile.clinical

    var currentStep by remember(initialStep) {
        mutableIntStateOf(initialStep.coerceIn(1, 7))
    }

    // Step 1: Personal Profile
    var displayName by remember(core.displayName) { mutableStateOf(core.displayName) }
    var ageText by remember(core.age) { mutableStateOf(core.age.toString()) }
    var unitSystem by remember(core.unitSystem) { mutableStateOf(core.unitSystemEnum()) }
    var heightCmText by remember(core.heightCm) { mutableStateOf(core.heightCm.toInt().toString()) }
    val initialFtIn = remember(core.heightCm) { NutritionCalculator.cmToFeetInches(core.heightCm) }
    var heightFtText by remember(core.heightCm) { mutableStateOf(initialFtIn.first.toString()) }
    var heightInText by remember(core.heightCm) { mutableStateOf(initialFtIn.second.toString()) }
    var weightText by remember(core.weightKg, core.unitSystem) {
        mutableStateOf(
            if (core.unitSystemEnum() == UnitSystem.METRIC) core.weightKg.toString()
            else NutritionCalculator.kgToLbs(core.weightKg).toString()
        )
    }
    var selectedSex by remember(core.biologicalSex) { mutableStateOf(core.sexEnum()) }
    var country by remember(core.country) { mutableStateOf(core.country) }

    // Step 2: Health Goals
    val selectedGoals = remember(core.healthGoals) {
        mutableStateListOf(*core.healthGoalEnums().toTypedArray())
    }

    // Step 3: Food Preferences
    var selectedDiet by remember(lifestyle.dietType) { mutableStateOf(lifestyle.dietEnum()) }
    val allergies = remember(lifestyle.allergies) { mutableStateListOf(*lifestyle.allergies.toTypedArray()) }
    val intolerances = remember(lifestyle.intolerances) { mutableStateListOf(*lifestyle.intolerances.toTypedArray()) }
    val dislikedIngredients = remember(lifestyle.dislikedIngredients) { mutableStateListOf(*lifestyle.dislikedIngredients.toTypedArray()) }
    var regionalCuisine by remember(lifestyle.regionalCuisine) { mutableStateOf(lifestyle.regionalCuisine) }
    var dailyBudget by remember(lifestyle.dailyFoodBudget) { mutableStateOf(lifestyle.dailyFoodBudget) }

    // Step 4: Fitness Profile
    var fitnessLevel by remember(lifestyle.fitnessLevel) { mutableStateOf(lifestyle.fitnessEnum()) }
    var workoutSetting by remember(lifestyle.workoutSetting) { mutableStateOf(lifestyle.settingEnum()) }
    val availableEquipment = remember(lifestyle.availableEquipment) { mutableStateListOf(*lifestyle.availableEquipment.toTypedArray()) }
    var weeklyWorkoutDays by remember(lifestyle.weeklyWorkoutDays) { mutableIntStateOf(lifestyle.weeklyWorkoutDays.coerceIn(0, 7)) }
    var physicalLimitations by remember(lifestyle.physicalLimitations) { mutableStateOf(lifestyle.physicalLimitations) }

    // Step 5: Hair Health Profile
    val hairConcerns = remember(clinical.hairConcerns) { mutableStateListOf(*clinical.hairConcerns.toTypedArray()) }
    val hairPhotoRefs = remember(clinical.hairPhotoRefs) { mutableStateListOf(*clinical.hairPhotoRefs.toTypedArray()) }
    var dermatologistDiagnosis by remember(clinical.dermatologistDiagnosis) { mutableStateOf(clinical.dermatologistDiagnosis) }

    // Step 6: Medical & Nutrition
    var labResultsSummary by remember(clinical.labResultsSummary) { mutableStateOf(clinical.labResultsSummary) }
    val confirmedDeficiencies = remember(clinical.confirmedDeficiencies) { mutableStateListOf(*clinical.confirmedDeficiencies.toTypedArray()) }
    val existingSupplements = remember(clinical.existingSupplements) { mutableStateListOf(*clinical.existingSupplements.toTypedArray()) }
    val prescribedMedications = remember(clinical.prescribedMedications) { mutableStateListOf(*clinical.prescribedMedications.toTypedArray()) }
    val dietaryRestrictions = remember(clinical.dietaryRestrictions) { mutableStateListOf(*clinical.dietaryRestrictions.toTypedArray()) }
    var medicalContext by remember(clinical.medicalContext) { mutableStateOf(clinical.medicalContext) }

    var validationError by remember { mutableStateOf<String?>(null) }

    fun resolveHeightCm(): Double? {
        return if (unitSystem == UnitSystem.METRIC) {
            heightCmText.toDoubleOrNull()
        } else {
            val ft = heightFtText.toIntOrNull() ?: return null
            val inch = heightInText.toIntOrNull() ?: return null
            if (ft !in 3..8 || inch !in 0..11) null else NutritionCalculator.feetInchesToCm(ft, inch)
        }
    }

    fun resolveWeightKg(): Double? {
        val raw = weightText.toDoubleOrNull() ?: return null
        return if (unitSystem == UnitSystem.METRIC) raw else NutritionCalculator.lbsToKg(raw)
    }

    fun validateCurrentStep(step: Int): String? {
        return when (step) {
            1 -> NutritionCalculator.validatePersonalProfile(
                name = displayName,
                age = ageText.toIntOrNull(),
                heightCm = resolveHeightCm(),
                weightKg = resolveWeightKg(),
                country = country
            )
            2 -> if (selectedGoals.isEmpty()) "Select at least one health goal." else null
            else -> null
        }
    }

    fun buildSubmission(markCompleted: Boolean): OnboardingSubmission? {
        val step1Error = validateCurrentStep(1)
        if (step1Error != null) {
            validationError = step1Error
            currentStep = 1
            return null
        }
        val step2Error = validateCurrentStep(2)
        if (markCompleted && step2Error != null) {
            validationError = step2Error
            currentStep = 2
            return null
        }
        validationError = null
        return OnboardingSubmission(
            displayName = displayName.trim(),
            age = ageText.toIntOrNull() ?: core.age,
            biologicalSex = selectedSex,
            heightCm = resolveHeightCm() ?: core.heightCm,
            weightKg = resolveWeightKg() ?: core.weightKg,
            country = country.trim().ifEmpty { "India" },
            unitSystem = unitSystem,
            healthGoals = selectedGoals.toList(),
            dietType = selectedDiet,
            allergies = allergies.toList(),
            intolerances = intolerances.toList(),
            dislikedIngredients = dislikedIngredients.toList(),
            regionalCuisine = regionalCuisine.trim().ifEmpty { "Flexible / Mixed" },
            dailyFoodBudget = dailyBudget.trim().ifEmpty { "Moderate" },
            fitnessLevel = fitnessLevel,
            workoutSetting = workoutSetting,
            availableEquipment = availableEquipment.toList(),
            weeklyWorkoutDays = weeklyWorkoutDays,
            physicalLimitations = physicalLimitations.trim(),
            hairConcerns = hairConcerns.toList(),
            hairPhotoRefs = hairPhotoRefs.toList(),
            dermatologistDiagnosis = dermatologistDiagnosis.trim(),
            labResultsSummary = labResultsSummary.trim(),
            confirmedDeficiencies = confirmedDeficiencies.toList(),
            existingSupplements = existingSupplements.toList(),
            prescribedMedications = prescribedMedications.toList(),
            dietaryRestrictions = dietaryRestrictions.toList(),
            medicalContext = medicalContext.trim(),
            onboardingStep = currentStep,
            markCompleted = markCompleted,
            reducedMotion = reducedMotion
        )
    }

    fun handleUnitChange(newSystem: UnitSystem) {
        if (newSystem == unitSystem) return
        val currentCm = resolveHeightCm() ?: core.heightCm
        val currentKg = resolveWeightKg() ?: core.weightKg
        unitSystem = newSystem
        if (newSystem == UnitSystem.IMPERIAL) {
            val (ft, inch) = NutritionCalculator.cmToFeetInches(currentCm)
            heightFtText = ft.toString()
            heightInText = inch.toString()
            weightText = NutritionCalculator.kgToLbs(currentKg).toString()
        } else {
            heightCmText = currentCm.toInt().toString()
            weightText = currentKg.toString()
        }
    }

    BackHandler {
        if (currentStep > 1) {
            validationError = null
            currentStep -= 1
        } else {
            onBack()
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Sticky Step Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "SYSTEM ONBOARDING • STEP $currentStep OF 7",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = {
                            val sub = buildSubmission(markCompleted = false)
                            if (sub != null) onSubmitOnboarding(sub)
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_draft_exit_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Filled.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SAVE DRAFT", style = MaterialTheme.typography.labelMedium)
                    }
                }

                LinearProgressIndicator(
                    progress = { currentStep / 7f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    STEP_TITLES.forEachIndexed { idx, title ->
                        val stepNumber = idx + 1
                        val active = stepNumber == currentStep
                        Surface(
                            onClick = {
                                val err = validateCurrentStep(currentStep)
                                if (stepNumber <= currentStep || err == null) {
                                    validationError = null
                                    currentStep = stepNumber
                                } else {
                                    validationError = err
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(modifier = Modifier.widthIn(max = 720.dp)) {
                    when (currentStep) {
                        1 -> PersonalProfileStep(
                            displayName = displayName,
                            onDisplayNameChange = { displayName = it },
                            ageText = ageText,
                            onAgeChange = { ageText = it },
                            unitSystem = unitSystem,
                            onUnitSystemChange = ::handleUnitChange,
                            heightCmText = heightCmText,
                            onHeightCmChange = { heightCmText = it },
                            heightFeetText = heightFtText,
                            onHeightFeetChange = { heightFtText = it },
                            heightInchesText = heightInText,
                            onHeightInchesChange = { heightInText = it },
                            weightText = weightText,
                            onWeightChange = { weightText = it },
                            selectedSex = selectedSex,
                            onSexChange = { selectedSex = it },
                            country = country,
                            onCountryChange = { country = it }
                        )

                        2 -> HealthGoalsStep(
                            selectedGoals = selectedGoals,
                            onToggleGoal = { goal ->
                                if (goal in selectedGoals) selectedGoals.remove(goal)
                                else selectedGoals.add(goal)
                            }
                        )

                        3 -> FoodPreferencesStep(
                            selectedDiet = selectedDiet,
                            onDietChange = { selectedDiet = it },
                            allergies = allergies,
                            intolerances = intolerances,
                            dislikedIngredients = dislikedIngredients,
                            regionalCuisine = regionalCuisine,
                            onRegionalCuisineChange = { regionalCuisine = it },
                            dailyBudget = dailyBudget,
                            onDailyBudgetChange = { dailyBudget = it }
                        )

                        4 -> FitnessProfileStep(
                            fitnessLevel = fitnessLevel,
                            onFitnessLevelChange = { fitnessLevel = it },
                            workoutSetting = workoutSetting,
                            onWorkoutSettingChange = { workoutSetting = it },
                            availableEquipment = availableEquipment,
                            weeklyWorkoutDays = weeklyWorkoutDays,
                            onWeeklyWorkoutDaysChange = { weeklyWorkoutDays = it },
                            physicalLimitations = physicalLimitations,
                            onPhysicalLimitationsChange = { physicalLimitations = it }
                        )

                        5 -> HairHealthStep(
                            hairConcerns = hairConcerns,
                            hairPhotoRefs = hairPhotoRefs,
                            dermatologistDiagnosis = dermatologistDiagnosis,
                            onDermatologistDiagnosisChange = { dermatologistDiagnosis = it }
                        )

                        6 -> MedicalNutritionStep(
                            labResultsSummary = labResultsSummary,
                            onLabResultsChange = { labResultsSummary = it },
                            confirmedDeficiencies = confirmedDeficiencies,
                            existingSupplements = existingSupplements,
                            prescribedMedications = prescribedMedications,
                            dietaryRestrictions = dietaryRestrictions,
                            medicalContext = medicalContext,
                            onMedicalContextChange = { medicalContext = it }
                        )

                        7 -> OnboardingResultsStep(
                            displayName = displayName,
                            age = ageText.toIntOrNull() ?: core.age,
                            biologicalSex = selectedSex,
                            heightCm = resolveHeightCm() ?: core.heightCm,
                            weightKg = resolveWeightKg() ?: core.weightKg,
                            country = country.ifEmpty { "India" },
                            unitSystem = unitSystem,
                            healthGoals = selectedGoals.toList(),
                            dietType = selectedDiet,
                            allergies = allergies.toList(),
                            fitnessLevel = fitnessLevel,
                            workoutSetting = workoutSetting,
                            weeklyWorkoutDays = weeklyWorkoutDays,
                            hairConcerns = hairConcerns.toList(),
                            hairPhotoCount = hairPhotoRefs.size,
                            confirmedDeficiencies = confirmedDeficiencies.toList()
                        )
                    }
                }
            }

            if (validationError != null) {
                item {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxWidth()
                            .testTag("onboarding_validation_error")
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (currentStep > 1) {
                                validationError = null
                                currentStep -= 1
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_back_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (currentStep > 1) "PREVIOUS" else "CANCEL")
                    }

                    if (currentStep < 7) {
                        Button(
                            onClick = {
                                val err = validateCurrentStep(currentStep)
                                if (err != null) {
                                    validationError = err
                                } else {
                                    validationError = null
                                    currentStep += 1
                                }
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_next_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("NEXT STEP")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        Button(
                            onClick = {
                                val sub = buildSubmission(markCompleted = true)
                                if (sub != null) onSubmitOnboarding(sub)
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .weight(1.5f)
                                .minimumInteractiveComponentSize()
                                .testTag("complete_onboarding_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("SAVING...")
                            } else {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp), tint = EmeraldVitality)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (core.calibrated) "SAVE UPDATES" else "FINISH (+100 XP)")
                            }
                        }
                    }
                }
            }
        }
    }
}

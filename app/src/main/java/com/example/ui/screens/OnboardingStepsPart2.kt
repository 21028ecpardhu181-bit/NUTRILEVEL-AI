package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.HairPhotoStorage
import com.example.domain.BiologicalSex
import com.example.domain.DietType
import com.example.domain.FitnessLevel
import com.example.domain.HealthGoalOption
import com.example.domain.NutritionCalculator
import com.example.domain.UnitSystem
import com.example.domain.WorkoutSetting
import com.example.ui.components.HudSystemWindow
import com.example.ui.components.NutrientTargetChip
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import java.io.File

private val HAIR_CONCERN_OPTIONS = listOf(
    "Hair thinning",
    "Receding hairline",
    "Crown thinning",
    "Diffuse shedding",
    "Dandruff",
    "Scalp irritation"
)

private val KNOWN_DEFICIENCY_OPTIONS = listOf(
    "FERRITIN / IRON",
    "VITAMIN D",
    "ZINC",
    "VITAMIN B12",
    "FOLATE",
    "BIOTIN"
)

private val COMMON_DIETARY_RESTRICTIONS = listOf(
    "Low sodium",
    "Halal",
    "Kosher",
    "Low glycemic",
    "Low FODMAP",
    "No alcohol"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HairHealthStep(
    hairConcerns: MutableList<String>,
    hairPhotoRefs: MutableList<String>,
    dermatologistDiagnosis: String,
    onDermatologistDiagnosisChange: (String) -> Unit
) {
    val context = LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && hairPhotoRefs.size < 10) {
            val savedPath = HairPhotoStorage.persistFromUri(context, uri)
            if (savedPath != null && savedPath !in hairPhotoRefs) {
                hairPhotoRefs.add(savedPath)
            }
        }
    }

    HudSystemWindow(
        title = "Step 5 • Hair Health Profile",
        accentColor = SubtleViolet
    ) {
        Text(
            text = "HAIR & SCALP OBSERVATIONS (OPTIONAL)",
            style = MaterialTheme.typography.labelMedium,
            color = SubtleViolet
        )
        Text(
            text = "Logged strictly for personal progress tracking. Symptoms never trigger medical diagnoses or automatic deficiency inferences.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HAIR_CONCERN_OPTIONS.forEach { concern ->
                val selected = hairConcerns.contains(concern)
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (selected) hairConcerns.remove(concern)
                        else if (hairConcerns.size < 10) hairConcerns.add(concern)
                    },
                    label = { Text(concern) },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier.testTag("hair_${concern.lowercase().replace(" ", "_")}")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "HAIR PROGRESS PHOTOGRAPHS (DOCUMENTATION ONLY)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Add up to 10 baseline photos via the system Photo Picker. Photos remain progress documentation, not diagnostic evidence.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            enabled = hairPhotoRefs.size < 10,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("add_hair_photo_button"),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, SubtleViolet.copy(alpha = 0.7f))
        ) {
            Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("ADD HAIR PROGRESS PHOTO (${hairPhotoRefs.size}/10)")
        }

        if (hairPhotoRefs.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                hairPhotoRefs.forEach { path ->
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        val model: Any = if (path.startsWith("content://")) Uri.parse(path) else File(path)
                        AsyncImage(
                            model = model,
                            contentDescription = "Hair progress documentation photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = { hairPhotoRefs.remove(path) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(24.dp)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove photo",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
            value = dermatologistDiagnosis,
            onValueChange = { onDermatologistDiagnosisChange(it.take(300)) },
            label = { Text("Existing Dermatologist Diagnosis, if known (Optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dermatologist_diagnosis_input")
        )
    }
}

@Composable
fun MedicalNutritionStep(
    labResultsSummary: String,
    onLabResultsChange: (String) -> Unit,
    confirmedDeficiencies: MutableList<String>,
    existingSupplements: MutableList<String>,
    prescribedMedications: MutableList<String>,
    dietaryRestrictions: MutableList<String>,
    medicalContext: String,
    onMedicalContextChange: (String) -> Unit
) {
    HudSystemWindow(
        title = "Step 6 • Medical & Nutrition Info",
        accentColor = AmberAlert
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = AmberAlert.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, AmberAlert.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = AmberAlert, modifier = Modifier.size(18.dp))
                Text(
                    text = "Only record lab results, deficiencies, supplements, or medications confirmed by your clinician. NutriLevel AI never diagnoses or prescribes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = labResultsSummary,
            onValueChange = { onLabResultsChange(it.take(500)) },
            label = { Text("User-Entered Laboratory Results (Optional)") },
            placeholder = { Text("e.g. Ferritin 34 ng/mL, Vit D 28 ng/mL, TSH normal") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("lab_results_input")
        )

        Spacer(modifier = Modifier.height(14.dp))
        TagChipSection(
            title = "CLINICIAN-CONFIRMED DEFICIENCIES",
            placeholder = "Add lab-confirmed deficiency",
            suggestions = KNOWN_DEFICIENCY_OPTIONS,
            items = confirmedDeficiencies,
            maxItems = 15,
            maxLen = 40,
            testTagPrefix = "deficiency"
        )

        Spacer(modifier = Modifier.height(14.dp))
        TagChipSection(
            title = "EXISTING SUPPLEMENTS (USER-ENTERED)",
            placeholder = "Add current supplement (e.g. Vitamin D3 1000 IU)",
            suggestions = emptyList(),
            items = existingSupplements,
            maxItems = 15,
            maxLen = 60,
            testTagPrefix = "supplement"
        )

        Spacer(modifier = Modifier.height(14.dp))
        TagChipSection(
            title = "DOCTOR-PRESCRIBED MEDICATIONS",
            placeholder = "Add prescribed medication",
            suggestions = emptyList(),
            items = prescribedMedications,
            maxItems = 15,
            maxLen = 60,
            testTagPrefix = "medication"
        )

        Spacer(modifier = Modifier.height(14.dp))
        TagChipSection(
            title = "RELEVANT DIETARY RESTRICTIONS",
            placeholder = "Add restriction",
            suggestions = COMMON_DIETARY_RESTRICTIONS,
            items = dietaryRestrictions,
            maxItems = 15,
            maxLen = 50,
            testTagPrefix = "restriction"
        )

        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
            value = medicalContext,
            onValueChange = { onMedicalContextChange(it.take(500)) },
            label = { Text("Additional Clinician Notes / Context (Optional)") },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun OnboardingResultsStep(
    displayName: String,
    age: Int,
    biologicalSex: BiologicalSex,
    heightCm: Double,
    weightKg: Double,
    country: String,
    unitSystem: UnitSystem,
    healthGoals: List<HealthGoalOption>,
    dietType: DietType,
    allergies: List<String>,
    fitnessLevel: FitnessLevel,
    workoutSetting: WorkoutSetting,
    weeklyWorkoutDays: Int,
    hairConcerns: List<String>,
    hairPhotoCount: Int,
    confirmedDeficiencies: List<String>
) {
    val activityLevel = NutritionCalculator.deriveActivityLevel(weeklyWorkoutDays)
    val primaryGoal = NutritionCalculator.derivePrimaryGoal(healthGoals)
    val targets = NutritionCalculator.calculateTargets(
        age = age,
        sex = biologicalSex,
        heightCm = heightCm,
        weightKg = weightKg,
        activityLevel = activityLevel,
        goal = primaryGoal,
        dietType = dietType,
        confirmedDeficiencies = confirmedDeficiencies,
        healthGoals = healthGoals
    )

    val formattedWeight = if (unitSystem == UnitSystem.METRIC) {
        "${weightKg.toInt()} kg"
    } else {
        "${NutritionCalculator.kgToLbs(weightKg)} lbs"
    }
    val formattedHeight = if (unitSystem == UnitSystem.METRIC) {
        "${heightCm.toInt()} cm"
    } else {
        val (ft, inch) = NutritionCalculator.cmToFeetInches(heightCm)
        "${ft}'${inch}\""
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HudSystemWindow(title = "Step 7 • Personalized Profile Results") {
            Text(
                text = "${displayName.ifEmpty { "Player" }} • $country",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Age $age • $formattedHeight • $formattedWeight • ${dietType.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NutrientTargetChip(
                    label = "BMI (${targets.bmi.category})",
                    value = "${targets.bmi.value}",
                    accentColor = EmeraldVitality,
                    modifier = Modifier.weight(1f)
                )
                NutrientTargetChip(
                    label = "EER / TDEE",
                    value = "${targets.tdee} kcal",
                    accentColor = ElectricBlue,
                    modifier = Modifier.weight(1f)
                )
                NutrientTargetChip(
                    label = "BMR (Mifflin)",
                    value = "${targets.bmr} kcal",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = targets.bmi.note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HudSystemWindow(title = "Initial DRI Nutrition Targets") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NutrientTargetChip("Daily Target", "${targets.calories} kcal", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                NutrientTargetChip("Protein", "${targets.proteinG} g", EmeraldVitality, Modifier.weight(1f))
                NutrientTargetChip("Carbs", "${targets.carbsG} g", ElectricBlue, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NutrientTargetChip("Fat", "${targets.fatG} g", SubtleViolet, Modifier.weight(1f))
                NutrientTargetChip("Fiber", "${targets.fiberG} g", EmeraldVitality, Modifier.weight(1f))
                NutrientTargetChip("Water", "${targets.waterMl} ml", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NutrientTargetChip("Iron (DRI)", "${targets.ironMg} mg", SubtleViolet, Modifier.weight(1f))
                NutrientTargetChip("Zinc (DRI)", "${targets.zincMg} mg", SubtleViolet, Modifier.weight(1f))
                NutrientTargetChip("Vit D / Biotin", "${targets.vitaminDIu} IU / ${targets.biotinMcg} mcg", MaterialTheme.colorScheme.primary, Modifier.weight(1.4f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = targets.safetyNote,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HudSystemWindow(title = "Profile Summary Verification", accentColor = SubtleViolet) {
            SummaryLine("Goals", healthGoals.joinToString(", ") { it.label }.ifEmpty { "General health" })
            SummaryLine("Fitness", "${fitnessLevel.label} • ${workoutSetting.label} ($weeklyWorkoutDays days/wk)")
            SummaryLine("Allergies", allergies.joinToString(", ").ifEmpty { "None listed" })
            SummaryLine("Hair Focus", hairConcerns.joinToString(", ").ifEmpty { "None listed" } + if (hairPhotoCount > 0) " • $hairPhotoCount photo(s)" else "")
            SummaryLine("Confirmed Deficiencies", confirmedDeficiencies.joinToString(", ").ifEmpty { "None entered" })
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(120.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

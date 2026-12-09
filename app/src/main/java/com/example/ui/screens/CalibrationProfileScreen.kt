package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.FullHealthProfile
import com.example.domain.NutritionCalculator
import com.example.domain.UnitSystem
import com.example.ui.components.HudSystemWindow
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet

private val QUICK_STEP_LINKS = listOf(
    1 to "1. Personal",
    2 to "2. Goals",
    3 to "3. Food",
    4 to "4. Fitness",
    5 to "5. Hair",
    6 to "6. Medical",
    7 to "7. Results"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalibrationProfileScreen(
    fullProfile: FullHealthProfile,
    reducedMotion: Boolean,
    onLaunchOnboardingStep: (Int) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val core = fullProfile.core
    val lifestyle = fullProfile.lifestyle
    val clinical = fullProfile.clinical
    val bmi = NutritionCalculator.calculateBmi(core.weightKg, core.heightCm)

    val displayHeight = if (core.unitSystemEnum() == UnitSystem.METRIC) {
        "${core.heightCm.toInt()} cm"
    } else {
        val (ft, inch) = NutritionCalculator.cmToFeetInches(core.heightCm)
        "${ft}'${inch}\""
    }
    val displayWeight = if (core.unitSystemEnum() == UnitSystem.METRIC) {
        "${core.weightKg} kg"
    } else {
        "${NutritionCalculator.kgToLbs(core.weightKg)} lbs"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            HudSystemWindow(
                title = "Health Profile & Onboarding",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Text(
                    text = if (core.calibrated) {
                        "Onboarding Complete • Editable Anytime"
                    } else {
                        "Draft Saved at Step ${core.onboardingStep}/7"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (core.calibrated) EmeraldVitality else MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Update any section of your 7-step profile to immediately recalculate your safe EER, BMI, and DRI micronutrient targets.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { onLaunchOnboardingStep(if (core.calibrated) 1 else core.onboardingStep) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("launch_onboarding_wizard_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = if (core.calibrated) Icons.Filled.Edit else Icons.Filled.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (core.calibrated) "EDIT 7-STEP HEALTH PROFILE" else "RESUME ONBOARDING (STEP ${core.onboardingStep}/7)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "JUMP DIRECTLY TO SECTION",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_STEP_LINKS.forEach { (stepNum, label) ->
                        OutlinedButton(
                            onClick = { onLaunchOnboardingStep(stepNum) },
                            modifier = Modifier.testTag("jump_step_${stepNum}_button"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        item {
            HudSystemWindow(
                title = "Saved Profile Snapshot",
                accentColor = SubtleViolet,
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                ProfileDetailRow("Personal", "${core.displayName} • Age ${core.age} • $displayHeight • $displayWeight • ${core.country}")
                ProfileDetailRow("BMI & Energy", "${bmi.value} (${bmi.category}) • ${core.targetCalories} kcal/day target")
                ProfileDetailRow("Goals", core.healthGoalEnums().joinToString(", ") { it.label })
                ProfileDetailRow("Diet & Cuisine", "${lifestyle.dietEnum().label} • ${lifestyle.regionalCuisine} • Budget: ${lifestyle.dailyFoodBudget}")
                ProfileDetailRow("Allergies / Intol.", (lifestyle.allergies + lifestyle.intolerances).joinToString(", ").ifEmpty { "None" })
                ProfileDetailRow("Fitness", "${lifestyle.fitnessEnum().label} • ${lifestyle.settingEnum().label} • ${lifestyle.weeklyWorkoutDays} days/wk")
                ProfileDetailRow(
                    "Hair Profile",
                    clinical.hairConcerns.joinToString(", ").ifEmpty { "None" } +
                        if (clinical.hairPhotoRefs.isNotEmpty()) " • ${clinical.hairPhotoRefs.size} progress photo(s)" else ""
                )
                ProfileDetailRow(
                    "Confirmed Defic.",
                    clinical.confirmedDeficiencies.joinToString(", ").ifEmpty { "None entered" }
                )
                ProfileDetailRow(
                    "Supplements / Meds",
                    (clinical.existingSupplements + clinical.prescribedMedications).joinToString(", ").ifEmpty { "None entered" }
                )
            }
        }

        item {
            HudSystemWindow(
                title = "System & Account Controls",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reduced Motion / Low-Performance Mode",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Disables continuous 3D core rotation for accessibility or battery savings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = reducedMotion,
                        onCheckedChange = onToggleReducedMotion,
                        modifier = Modifier.testTag("reduced_motion_switch")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SIGN OUT",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(124.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

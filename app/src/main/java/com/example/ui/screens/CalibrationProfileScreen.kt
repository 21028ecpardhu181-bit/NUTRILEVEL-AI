package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.FullHealthProfile
import com.example.domain.NutritionCalculator
import com.example.domain.PlayerLevelInfo
import com.example.domain.UnitSystem
import com.example.ui.components.HudSystemWindow
import com.example.ui.components.SubtleLevelBadgeCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.PrimaryAccent
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftLavenderSurface
import com.example.ui.theme.SuccessGreen

private val QUICK_STEP_LINKS = listOf(
    1 to "Personal",
    2 to "Goals",
    3 to "Food & Diet",
    4 to "Fitness",
    5 to "Hair Health",
    6 to "Medical & Labs",
    7 to "Summary"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalibrationProfileScreen(
    fullProfile: FullHealthProfile,
    reducedMotion: Boolean,
    levelInfo: PlayerLevelInfo? = null,
    onLaunchOnboardingStep: (Int) -> Unit,
    onOpenNotifications: () -> Unit = {},
    onOpenGroceryPlanner: () -> Unit = {},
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
        // 1. User Header Card
        item {
            HudSystemWindow(
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SoftLavenderSurface,
                        border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.25f)),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = core.displayName.trim().take(1).uppercase().ifEmpty { "U" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = PrimaryAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = core.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryText
                        )
                        Text(
                            text = "${core.country} • ${if (core.calibrated) "Profile active" else "Setup in progress (Step ${core.onboardingStep}/7)"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (core.calibrated) SuccessGreen else SecondaryText
                        )
                    }
                }

                if (levelInfo != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    SubtleLevelBadgeCard(
                        level = levelInfo.level,
                        tierTitle = levelInfo.levelTierTitle,
                        xpIntoLevel = levelInfo.xpIntoLevel,
                        xpForNextLevel = levelInfo.xpForNextLevel,
                        progress = levelInfo.progress
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { onLaunchOnboardingStep(if (core.calibrated) 1 else core.onboardingStep) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("launch_onboarding_wizard_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (core.calibrated) "Edit health profile" else "Continue profile setup (Step ${core.onboardingStep}/7)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Edit a specific section",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_STEP_LINKS.forEach { (stepNum, label) ->
                        OutlinedButton(
                            onClick = { onLaunchOnboardingStep(stepNum) },
                            modifier = Modifier.testTag("jump_step_${stepNum}_button"),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = PrimaryText)
                        }
                    }
                }
            }
        }

        // 2. Saved Health Summary
        item {
            HudSystemWindow(
                title = "Health profile summary",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                ProfileDetailRow("Personal", "Age ${core.age} • $displayHeight • $displayWeight")
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("BMI & Energy", "${bmi.value} (${bmi.category}) • ${core.targetCalories} kcal/day")
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("Daily Macros", "Protein ${core.targetProteinG}g • Carbs ${core.targetCarbsG}g • Fat ${core.targetFatG}g")
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("Goals", core.healthGoalEnums().joinToString(", ") { it.label })
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("Diet & Cuisine", "${lifestyle.dietEnum().label} • ${lifestyle.regionalCuisine} (${lifestyle.dailyFoodBudget})")
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("Allergies", (lifestyle.allergies + lifestyle.intolerances).joinToString(", ").ifEmpty { "None listed" })
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow("Workout Plan", "${lifestyle.fitnessEnum().label} • ${lifestyle.settingEnum().label} (${lifestyle.weeklyWorkoutDays} days/wk)")
                HorizontalDivider(color = CardBorder)
                ProfileDetailRow(
                    "Hair & Clinical",
                    clinical.hairConcerns.joinToString(", ").ifEmpty { "General care" } +
                        if (clinical.confirmedDeficiencies.isNotEmpty()) " • Deficiencies: ${clinical.confirmedDeficiencies.joinToString(", ")}" else ""
                )
            }
        }

        // 3. Tools & Preferences
        item {
            HudSystemWindow(
                title = "Settings & preferences",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("profile_open_notifications_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(Icons.Filled.NotificationsNone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reminders", color = PrimaryText)
                    }
                    OutlinedButton(
                        onClick = onOpenGroceryPlanner,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("profile_open_grocery_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Grocery List", color = PrimaryText)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = CardBorder)
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reduced motion",
                            style = MaterialTheme.typography.titleSmall,
                            color = PrimaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Minimize progress bar and transition animations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SecondaryText
                        )
                    }
                    Switch(
                        checked = reducedMotion,
                        onCheckedChange = onToggleReducedMotion,
                        modifier = Modifier.testTag("reduced_motion_switch")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign out",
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
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = SecondaryText,
            modifier = Modifier.width(120.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = PrimaryText,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}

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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DailyCheckin
import com.example.domain.FullHealthProfile
import com.example.domain.NutritionCalculator
import com.example.domain.PlayerLevelInfo
import com.example.ui.components.HolographicPlayerCore
import com.example.ui.components.HudSystemWindow
import com.example.ui.components.NutrientTargetChip
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerDashboardScreen(
    fullProfile: FullHealthProfile,
    levelInfo: PlayerLevelInfo,
    todayCheckin: DailyCheckin,
    reducedMotion: Boolean,
    onOpenOnboarding: (Int) -> Unit,
    onOpenAiNutrition: () -> Unit = {},
    onOpenHairRecovery: () -> Unit = {},
    onOpenWorkoutsAndAssistant: () -> Unit = {},
    onLogWater: (Int) -> Unit,
    onCompleteReadiness: (Double, Int) -> Unit,
    onCompleteHairCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = fullProfile.core
    val lifestyle = fullProfile.lifestyle
    val clinical = fullProfile.clinical

    var sleepSlider by remember(todayCheckin.sleepHours) {
        mutableFloatStateOf(todayCheckin.sleepHours.toFloat().coerceIn(3f, 12f))
    }
    var energyScore by remember(todayCheckin.energyScore) {
        mutableIntStateOf(todayCheckin.energyScore.coerceIn(1, 10))
    }

    val computedTargets = remember(fullProfile) {
        NutritionCalculator.calculateTargets(
            age = profile.age,
            sex = profile.sexEnum(),
            heightCm = profile.heightCm,
            weightKg = profile.weightKg,
            activityLevel = profile.activityEnum(),
            goal = profile.goalEnum(),
            dietType = lifestyle.dietEnum(),
            confirmedDeficiencies = clinical.confirmedDeficiencies,
            healthGoals = profile.healthGoalEnums()
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Player Status Header + 3D Core
        item {
            HudSystemWindow(
                title = "Player Status",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HolographicPlayerCore(
                        level = levelInfo.level,
                        rank = levelInfo.rank,
                        xpProgress = levelInfo.progress,
                        reducedMotion = reducedMotion,
                        size = 136.dp
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Level ${levelInfo.level} • ${levelInfo.levelTierTitle} (${levelInfo.rank.title}) • ${profile.country}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        LinearProgressIndicator(
                            progress = { levelInfo.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${levelInfo.xpIntoLevel} / ${levelInfo.xpForNextLevel} XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "TOTAL ${levelInfo.totalXp} XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // 2. 7-Step Onboarding Quest Card (Resume Partial Draft or Edit Anytime)
        item {
            if (!profile.calibrated) {
                HudSystemWindow(
                    title = "System Quest: 7-Step Health Onboarding",
                    accentColor = AmberAlert,
                    modifier = Modifier.widthIn(max = 720.dp)
                ) {
                    Text(
                        text = "Complete your 7-step Personal, Goals, Food, Fitness, Hair, and Medical profile to unlock personalized BMI, EER, and DRI targets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onOpenOnboarding(profile.onboardingStep) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("open_onboarding_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberAlert,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        val label = if (profile.onboardingStep > 1) {
                            "RESUME ONBOARDING (STEP ${profile.onboardingStep}/7 • +100 XP)"
                        } else {
                            "START 7-STEP ONBOARDING (+100 XP)"
                        }
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                HudSystemWindow(
                    title = "Personalized Health Profile",
                    modifier = Modifier.widthIn(max = 720.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NutrientTargetChip(
                            label = "BMI (${computedTargets.bmi.category})",
                            value = "${computedTargets.bmi.value}",
                            accentColor = EmeraldVitality,
                            modifier = Modifier.weight(1f)
                        )
                        NutrientTargetChip(
                            label = "EER / TDEE",
                            value = "${computedTargets.tdee} kcal",
                            accentColor = ElectricBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        profile.healthGoalEnums().forEach { goal ->
                            AssistChip(
                                onClick = { onOpenOnboarding(2) },
                                label = { Text(goal.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${lifestyle.dietEnum().label} • ${lifestyle.regionalCuisine}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = SubtleViolet, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${lifestyle.fitnessEnum().label} • ${lifestyle.weeklyWorkoutDays}d/wk",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (clinical.hairConcerns.isNotEmpty() || clinical.hairPhotoRefs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Spa, contentDescription = null, tint = SubtleViolet, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Hair Tracking: " + clinical.hairConcerns.joinToString(", ").ifEmpty { "Active" } +
                                    if (clinical.hairPhotoRefs.isNotEmpty()) " (${clinical.hairPhotoRefs.size} baseline photo(s))" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onOpenOnboarding(1) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("edit_profile_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("EDIT 7-STEP HEALTH PROFILE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 3. Evidence-Based Macro & Hair Micronutrient Targets
        item {
            HudSystemWindow(
                title = "Evidence-Based Daily Targets",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NutrientTargetChip("Calories", "${profile.targetCalories} kcal", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    NutrientTargetChip("Protein", "${profile.targetProteinG} g", EmeraldVitality, Modifier.weight(1f))
                    NutrientTargetChip("Carbs", "${profile.targetCarbsG} g", ElectricBlue, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NutrientTargetChip("Healthy Fat", "${profile.targetFatG} g", SubtleViolet, Modifier.weight(1f))
                    NutrientTargetChip("Fiber", "${profile.targetFiberG} g", EmeraldVitality, Modifier.weight(1f))
                    NutrientTargetChip("Hydration", "${profile.targetWaterMl} ml", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "HAIR-SUPPORTING MICRONUTRIENT REFERENCE (DRI)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NutrientTargetChip("Iron", "${profile.targetIronMg} mg", SubtleViolet, Modifier.weight(1f))
                    NutrientTargetChip("Zinc", "${profile.targetZincMg} mg", SubtleViolet, Modifier.weight(1f))
                    NutrientTargetChip("Vit D / Biotin", "${profile.targetVitaminDIu} IU / ${profile.targetBiotinMcg} mcg", MaterialTheme.colorScheme.primary, Modifier.weight(1.4f))
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = computedTargets.safetyNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 4. Active Daily Baseline Quests
        item {
            HudSystemWindow(
                title = "Active Daily Baseline Quests",
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                val waterProgress = (todayCheckin.waterMl.toFloat() / profile.targetWaterMl.coerceAtLeast(1).toFloat())
                    .coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.WaterDrop,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Hydration: ${todayCheckin.waterMl} / ${profile.targetWaterMl} ml",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = if (todayCheckin.hydrationQuestDone) "COMPLETE" else "+50 XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (todayCheckin.hydrationQuestDone) EmeraldVitality else MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { waterProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (todayCheckin.hydrationQuestDone) EmeraldVitality else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onLogWater(250) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("add_water_250_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    ) {
                        Text("+250 ML", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = { onLogWater(500) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("add_water_500_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("+500 ML", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Daily Readiness (${(sleepSlider * 2).roundToInt() / 2.0}h sleep • Energy $energyScore/10)",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (todayCheckin.readinessQuestDone) "COMPLETE" else "+40 XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (todayCheckin.readinessQuestDone) EmeraldVitality else MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = sleepSlider,
                    onValueChange = { sleepSlider = it },
                    valueRange = 3f..12f,
                    steps = 17
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(4, 6, 8, 10).forEach { score ->
                        val selected = energyScore == score
                        Surface(
                            onClick = { energyScore = score },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize(),
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$score/10",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val roundedSleep = (sleepSlider * 2).roundToInt() / 2.0
                        onCompleteReadiness(roundedSleep, energyScore)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("complete_readiness_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = if (todayCheckin.readinessQuestDone) Icons.Filled.CheckCircle else Icons.Filled.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (todayCheckin.readinessQuestDone) "UPDATE READINESS" else "LOG READINESS (+40 XP)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Spa,
                            contentDescription = null,
                            tint = SubtleViolet,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Hair & Scalp Routine Check-In",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = if (todayCheckin.hairProtocolCheckDone) "COMPLETE" else "+35 XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (todayCheckin.hairProtocolCheckDone) EmeraldVitality else SubtleViolet
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onCompleteHairCheck,
                    enabled = !todayCheckin.hairProtocolCheckDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("complete_hair_check_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (todayCheckin.hairProtocolCheckDone) EmeraldVitality else SubtleViolet
                    )
                ) {
                    Text(
                        text = if (todayCheckin.hairProtocolCheckDone) {
                            "COMPLETED TODAY"
                        } else {
                            "MARK SCALP CARE CHECKED (+35 XP)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 5. Phase Status & Quick AI Nutrition / Scanner Launchers
        item {
            HudSystemWindow(
                title = "System Deployment Phases",
                accentColor = SubtleViolet,
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                PhaseRow("Phase 1", "Google Auth, HUD Core, Safe DRI Targets & Daily XP Quests", active = true)
                Spacer(modifier = Modifier.height(8.dp))
                PhaseRow("Phase 2", "7-Step Health Onboarding, BMI, EER, Multi-Goal & Hair Profile", active = true)
                Spacer(modifier = Modifier.height(8.dp))
                PhaseRow("Phase 3", "AI Diet Planner, 35-Nutrient Engine, ICMR-NIN / USDA / Open Food Facts", active = true)
                Spacer(modifier = Modifier.height(8.dp))
                PhaseRow("Phase 4", "4-Mode AI Food Scanner (Camera Vision, Photo Upload, EAN/UPC Barcode & Search)", active = true)
                Spacer(modifier = Modifier.height(8.dp))
                PhaseRow("Phase 5", "Hair Health & Recovery (Photo Journal, Side-by-Side Compare, 10-Nutrient Intel & Treatments)", active = true)
                Spacer(modifier = Modifier.height(8.dp))
                PhaseRow("Phase 6", "Lean Body Transformation & Personalized Biomechanical Workout Split", active = true)
                Spacer(modifier = Modifier.height(8.dp))
                PhaseRow("Phase 7", "Gamified RPG Achievements Hall, Hunter Ranks & Verified XP Ledger", active = true)
                Spacer(modifier = Modifier.height(8.dp))
                PhaseRow("Phase 8", "AI Personal Health, Nutrition & Hair Recovery Assistant (Firebase AI Logic)", active = true)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onOpenWorkoutsAndAssistant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("open_workouts_assistant_hub_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("OPEN WORKOUTS, ACHIEVEMENTS & AI ASSISTANT", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenHairRecovery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("open_hair_recovery_hub_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.Spa, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("OPEN HAIR HEALTH & RECOVERY MODULE", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenAiNutrition,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("open_ai_nutrition_hub_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.Restaurant, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("OPEN AI NUTRITION & DIET PLANNER", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun PhaseRow(phase: String, description: String, active: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (active) EmeraldVitality.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, if (active) EmeraldVitality else MaterialTheme.colorScheme.outline)
        ) {
            Text(
                text = if (active) "$phase • LIVE" else "$phase • NEXT",
                style = MaterialTheme.typography.labelSmall,
                color = if (active) EmeraldVitality else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

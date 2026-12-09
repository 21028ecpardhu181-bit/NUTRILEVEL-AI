package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.EvaluatedQuestMission
import com.example.domain.PlayerAttributes
import com.example.domain.PlayerLevelInfo
import com.example.domain.QuestHistoryRecord
import com.example.domain.QuestStatus
import com.example.domain.RpgAttributeType
import com.example.domain.RpgXpConfig
import com.example.ui.RpgCelebrationEvent
import com.example.ui.components.HudSystemWindow
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import com.example.ui.theme.SystemCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HolographicRpgCelebrationOverlay(
    celebration: RpgCelebrationEvent?,
    reducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = celebration != null,
        enter = fadeIn(tween(220)) + scaleIn(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            initialScale = if (reducedMotion) 0.98f else 0.85f
        ),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.92f)
    ) {
        if (celebration != null) {
            val accent = if (celebration.leveledUp) AmberAlert else SystemCyan
            Surface(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .testTag("rpg_celebration_overlay"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(2.dp, accent)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (celebration.leveledUp) Icons.Filled.AutoAwesome else Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = celebration.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                            Text(
                                text = celebration.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (celebration.leveledUp) {
                                Text(
                                    text = "ASCENDED TO LEVEL ${celebration.newLevel} • ${celebration.newTierTitle.uppercase()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldVitality
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Dismiss notification",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoloLevelingPlayerStatusWindow(
    playerName: String,
    levelInfo: PlayerLevelInfo,
    attributes: PlayerAttributes,
    reducedMotion: Boolean
) {
    val animatedTotalXp by animateIntAsState(
        targetValue = levelInfo.totalXp,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 650, easing = FastOutSlowInEasing),
        label = "totalXpAnim"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = levelInfo.progress,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 650, easing = FastOutSlowInEasing),
        label = "levelProgressAnim"
    )

    val pulseAlpha = if (reducedMotion) {
        0.85f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "hudPulse")
        val alpha by infiniteTransition.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hudPulseAlpha"
        )
        alpha
    }

    HudSystemWindow(
        title = "Solo Leveling System • Player Status",
        accentColor = SystemCyan.copy(alpha = pulseAlpha),
        modifier = Modifier
            .widthIn(max = 720.dp)
            .testTag("solo_leveling_status_window")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$playerName • Level ${levelInfo.level} (${levelInfo.levelTierTitle})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Current XP: $animatedTotalXp XP • Next Level: ${levelInfo.xpIntoLevel} / ${levelInfo.xpForNextLevel} XP (${levelInfo.xpForNextLevel - levelInfo.xpIntoLevel} XP needed)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SystemCyan
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, SystemCyan)
                ) {
                    Text(
                        text = "RANK ${levelInfo.rank.code} • ${levelInfo.levelTierTitle.uppercase()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SystemCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = SystemCyan,
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            )

            // Level System Milestone Roadmap (Phase 7 Spec Tiers)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val milestones = listOf(
                    1 to "Lv.1 Beginner",
                    5 to "Lv.5 Health Explorer",
                    10 to "Lv.10 Nutrition Warrior",
                    20 to "Lv.20 Fitness Elite",
                    30 to "Lv.30 Health Master",
                    50 to "Lv.50 Legendary"
                )
                milestones.forEach { (lvl, label) ->
                    val reached = levelInfo.level >= lvl
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (reached) EmeraldVitality.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (reached) EmeraldVitality else MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reached) EmeraldVitality else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Text(
                text = "CORE PLAYER ATTRIBUTES (VERIFIED FROM LIVE ACTIVITY)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )

            AttributeProgressBarRow(
                attribute = RpgAttributeType.NUTRITION,
                score = attributes.nutrition,
                detail = attributes.nutritionDetail,
                accentColor = EmeraldVitality,
                reducedMotion = reducedMotion
            )
            AttributeProgressBarRow(
                attribute = RpgAttributeType.STRENGTH,
                score = attributes.strength,
                detail = attributes.strengthDetail,
                accentColor = AmberAlert,
                reducedMotion = reducedMotion
            )
            AttributeProgressBarRow(
                attribute = RpgAttributeType.ENDURANCE,
                score = attributes.endurance,
                detail = attributes.enduranceDetail,
                accentColor = ElectricBlue,
                reducedMotion = reducedMotion
            )
            AttributeProgressBarRow(
                attribute = RpgAttributeType.RECOVERY,
                score = attributes.recovery,
                detail = attributes.recoveryDetail,
                accentColor = SystemCyan,
                reducedMotion = reducedMotion
            )
            AttributeProgressBarRow(
                attribute = RpgAttributeType.HAIR_CARE,
                score = attributes.hairCareConsistency,
                detail = attributes.hairCareDetail,
                accentColor = SubtleViolet,
                reducedMotion = reducedMotion
            )
        }
    }
}

@Composable
private fun AttributeProgressBarRow(
    attribute: RpgAttributeType,
    score: Int,
    detail: String,
    accentColor: Color,
    reducedMotion: Boolean
) {
    val animatedFraction by animateFloatAsState(
        targetValue = (score / 100f).coerceIn(0.05f, 1f),
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 550, easing = FastOutSlowInEasing),
        label = "attr_${attribute.code}"
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "[${attribute.code}] ${attribute.label}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$score / 100",
                style = MaterialTheme.typography.labelLarge,
                color = accentColor
            )
        }
        LinearProgressIndicator(
            progress = { animatedFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = accentColor,
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DailyMissionsAndWeeklyChallengesSection(
    todayDateKey: String,
    currentWeekKey: String,
    dailyMissions: List<EvaluatedQuestMission>,
    weeklyChallenges: List<EvaluatedQuestMission>,
    xpConfig: RpgXpConfig,
    onUpdateXpConfig: (RpgXpConfig) -> Unit,
    onClaimMissionXp: (EvaluatedQuestMission) -> Unit,
    onMarkMissionMissed: (EvaluatedQuestMission) -> Unit
) {
    var showXpConfigPanel by rememberSaveable { mutableStateOf(false) }

    val completedDailyCount = dailyMissions.count { it.status == QuestStatus.COMPLETED }
    val completedWeeklyCount = weeklyChallenges.count { it.status == QuestStatus.COMPLETED }

    // 1. Daily Quests Window (8 Daily Missions)
    HudSystemWindow(
        title = "Daily System Quests ($completedDailyCount / ${dailyMissions.size} Cleared • $todayDateKey)",
        accentColor = EmeraldVitality,
        modifier = Modifier.widthIn(max = 720.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = SystemCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Anti-Duplication Active: XP is only awarded after real activity validation & never rewards unsafe restriction or overtraining.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showXpConfigPanel = !showXpConfigPanel },
                    modifier = Modifier.testTag("toggle_xp_config_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Configure XP Rewards",
                        tint = SystemCyan
                    )
                }
            }

            if (showXpConfigPanel) {
                var dailyBreakfastSlider by remember(xpConfig) { mutableFloatStateOf(xpConfig.completeBreakfastXp.toFloat()) }
                var dailyWorkoutSlider by remember(xpConfig) { mutableFloatStateOf(xpConfig.completeWorkoutXp.toFloat()) }
                var weeklyNutritionSlider by remember(xpConfig) { mutableFloatStateOf(xpConfig.weeklyBalancedNutritionXp.toFloat()) }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, SystemCyan.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Configurable XP Reward System (Backend Validated Bounds)",
                            style = MaterialTheme.typography.titleSmall,
                            color = SystemCyan
                        )
                        Text(
                            text = "Breakfast / Meal Quest XP: ${dailyBreakfastSlider.roundToInt()} XP (Allowed: 10–100 XP)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = dailyBreakfastSlider,
                            onValueChange = { dailyBreakfastSlider = it },
                            valueRange = 15f..80f
                        )
                        Text(
                            text = "Workout Quest XP: ${dailyWorkoutSlider.roundToInt()} XP (Allowed: 10–100 XP)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = dailyWorkoutSlider,
                            onValueChange = { dailyWorkoutSlider = it },
                            valueRange = 20f..90f
                        )
                        Text(
                            text = "Weekly Challenge XP: ${weeklyNutritionSlider.roundToInt()} XP (Allowed: 50–250 XP)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = weeklyNutritionSlider,
                            onValueChange = { weeklyNutritionSlider = it },
                            valueRange = 80f..220f
                        )
                        Button(
                            onClick = {
                                val mealXp = dailyBreakfastSlider.roundToInt()
                                val wkXp = dailyWorkoutSlider.roundToInt()
                                val weeklyXp = weeklyNutritionSlider.roundToInt()
                                onUpdateXpConfig(
                                    xpConfig.copy(
                                        completeBreakfastXp = mealXp,
                                        eatFruitXp = (mealXp - 5).coerceAtLeast(15),
                                        eatVegetablesXp = mealXp,
                                        completeWorkoutXp = wkXp,
                                        weeklyBalancedNutritionXp = weeklyXp,
                                        weeklyStrengthSplitXp = (weeklyXp + 20).coerceAtMost(240)
                                    )
                                )
                                showXpConfigPanel = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Apply XP Reward Configuration")
                        }
                    }
                }
            }

            dailyMissions.forEach { mission ->
                MissionCardItem(
                    mission = mission,
                    onClaimXp = { onClaimMissionXp(mission) },
                    onMarkMissed = { onMarkMissionMissed(mission) }
                )
            }
        }
    }

    // 2. Weekly Challenges Window (4 Weekly Challenges)
    HudSystemWindow(
        title = "Weekly System Challenges ($completedWeeklyCount / ${weeklyChallenges.size} Cleared • $currentWeekKey)",
        accentColor = SubtleViolet,
        modifier = Modifier.widthIn(max = 720.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            weeklyChallenges.forEach { challenge ->
                MissionCardItem(
                    mission = challenge,
                    onClaimXp = { onClaimMissionXp(challenge) },
                    onMarkMissed = { onMarkMissionMissed(challenge) }
                )
            }
        }
    }
}

@Composable
private fun MissionCardItem(
    mission: EvaluatedQuestMission,
    onClaimXp: () -> Unit,
    onMarkMissed: () -> Unit
) {
    val borderColor = when (mission.status) {
        QuestStatus.COMPLETED -> EmeraldVitality
        QuestStatus.MISSED -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        QuestStatus.ACTIVE -> if (!mission.healthyGuardrailPassed) {
            CrimsonDanger
        } else if (mission.isActivityVerified) {
            SystemCyan
        } else {
            MaterialTheme.colorScheme.outline
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quest_card_${mission.code.name}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, SystemCyan.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = mission.code.attribute.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = SystemCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = mission.code.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = mission.code.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when (mission.status) {
                        QuestStatus.COMPLETED -> EmeraldVitality.copy(alpha = 0.2f)
                        QuestStatus.MISSED -> MaterialTheme.colorScheme.surfaceContainerHigh
                        QuestStatus.ACTIVE -> MaterialTheme.colorScheme.primaryContainer
                    },
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Text(
                        text = when (mission.status) {
                            QuestStatus.COMPLETED -> "CLEARED (+${mission.persistedRecord?.xpAwarded ?: mission.xpReward} XP)"
                            QuestStatus.MISSED -> "MISSED (0 XP)"
                            QuestStatus.ACTIVE -> "+${mission.xpReward} XP"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = when (mission.status) {
                            QuestStatus.COMPLETED -> EmeraldVitality
                            QuestStatus.MISSED -> MaterialTheme.colorScheme.onSurfaceVariant
                            QuestStatus.ACTIVE -> SystemCyan
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Text(
                text = mission.verifiedSummary,
                style = MaterialTheme.typography.bodySmall,
                color = if (mission.isActivityVerified) EmeraldVitality else MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (mission.guardrailWarning != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CrimsonDanger.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CrimsonDanger)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = CrimsonDanger,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = mission.guardrailWarning,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonDanger
                        )
                    }
                }
            }

            when (mission.status) {
                QuestStatus.COMPLETED -> {
                    val tsLabel = mission.persistedRecord?.completedAtEpochMs?.takeIf { it > 0L }?.let { ms ->
                        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(ms))
                    } ?: mission.periodKey
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldVitality,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Completed at $tsLabel • Anti-duplication lock active",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldVitality
                        )
                    }
                }

                QuestStatus.MISSED -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EventBusy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Logged as legitimate missed / rest day (0 XP awarded)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                QuestStatus.ACTIVE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onClaimXp,
                            enabled = mission.canClaimXpNow,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (mission.canClaimXpNow) EmeraldVitality else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("claim_quest_${mission.code.name}_btn")
                        ) {
                            Icon(
                                imageVector = if (mission.canClaimXpNow) Icons.Filled.Bolt else Icons.Filled.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (mission.canClaimXpNow) {
                                    "CLAIM +${mission.xpReward} XP"
                                } else {
                                    "VERIFY ACTIVITY FIRST"
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        OutlinedButton(
                            onClick = onMarkMissed,
                            enabled = mission.canMarkMissedNow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("miss_quest_${mission.code.name}_btn")
                        ) {
                            Text(
                                text = "Rest / Missed (0 XP)",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuestHistorySection(
    questHistory: List<QuestHistoryRecord>
) {
    HudSystemWindow(
        title = "Persistent Quest History (${questHistory.size})",
        accentColor = SystemCyan,
        modifier = Modifier.widthIn(max = 720.dp)
    ) {
        if (questHistory.isEmpty()) {
            Text(
                text = "No completed or missed quest records yet. Complete any verified Daily Quest above to record an immutable timestamped entry synced across your devices.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                questHistory.take(15).forEach { rec ->
                    val statusEnum = rec.statusEnum()
                    val timeLabel = if (rec.completedAtEpochMs > 0L) {
                        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(rec.completedAtEpochMs))
                    } else {
                        rec.periodKey
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (statusEnum == QuestStatus.COMPLETED) EmeraldVitality.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${rec.questTitle} (${rec.periodKey})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${rec.verifiedActivitySummary} • $timeLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (statusEnum == QuestStatus.COMPLETED) "+${rec.xpAwarded} XP" else "MISSED (0 XP)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (statusEnum == QuestStatus.COMPLETED) EmeraldVitality else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

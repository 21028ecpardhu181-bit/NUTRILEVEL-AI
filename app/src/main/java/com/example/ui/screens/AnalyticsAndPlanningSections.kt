package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.HealthReminderNotificationHelper
import com.example.domain.AnalyticsTimeframe
import com.example.domain.DailyAnalyticsReport
import com.example.domain.GroceryCategory
import com.example.domain.HairTreatmentRecord
import com.example.domain.MealSlot
import com.example.domain.MonthlyAnalyticsReport
import com.example.domain.NotificationPreferencesDoc
import com.example.domain.NutrientEngine
import com.example.domain.ReminderCategory
import com.example.domain.SmartGroceryItem
import com.example.domain.WeeklyAnalyticsReport
import com.example.ui.components.HudSystemWindow
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import com.example.ui.theme.SystemCyan
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsDashboardWindow(
    selectedTimeframe: AnalyticsTimeframe,
    onSelectTimeframe: (AnalyticsTimeframe) -> Unit,
    dailyReport: DailyAnalyticsReport,
    weeklyReport: WeeklyAnalyticsReport,
    monthlyReport: MonthlyAnalyticsReport,
    modifier: Modifier = Modifier
) {
    HudSystemWindow(
        title = "Progress Analytics Engine • Daily, Weekly & Monthly Reports",
        accentColor = SystemCyan,
        modifier = modifier.widthIn(max = 720.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "All metrics derive strictly from your saved Firestore food logs, 35-nutrient compositions, hydration check-ins, workouts, body metrics, hair journal, and quest records.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsTimeframe.entries.forEach { tf ->
                    FilterChip(
                        selected = selectedTimeframe == tf,
                        onClick = { onSelectTimeframe(tf) },
                        label = { Text(tf.label) },
                        leadingIcon = {
                            Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("analytics_tf_${tf.name.lowercase()}")
                    )
                }
            }

            when (selectedTimeframe) {
                AnalyticsTimeframe.DAILY -> DailyReportView(report = dailyReport)
                AnalyticsTimeframe.WEEKLY -> WeeklyReportView(report = weeklyReport)
                AnalyticsTimeframe.MONTHLY -> MonthlyReportView(report = monthlyReport)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyReportView(report: DailyAnalyticsReport) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "DAILY ANALYTICS SNAPSHOT (${report.dateKey})",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SystemCyan
        )

        AnalyticsProgressRow(
            label = "Calories",
            valueText = "${report.caloriesConsumed} / ${report.caloriesTarget} kcal",
            progress = report.caloriesProgress,
            color = SystemCyan
        )
        AnalyticsProgressRow(
            label = "Protein",
            valueText = "${NutrientEngine.formatNumber(report.proteinConsumedG)} / ${report.proteinTargetG} g",
            progress = report.proteinProgress,
            color = EmeraldVitality
        )
        AnalyticsProgressRow(
            label = "Carbohydrates",
            valueText = "${NutrientEngine.formatNumber(report.carbsConsumedG)} / ${report.carbsTargetG} g",
            progress = report.carbsProgress,
            color = AmberAlert
        )
        AnalyticsProgressRow(
            label = "Total Fats",
            valueText = "${NutrientEngine.formatNumber(report.fatConsumedG)} / ${report.fatTargetG} g",
            progress = report.fatProgress,
            color = SubtleViolet
        )
        AnalyticsProgressRow(
            label = "Hydration",
            valueText = "${report.waterConsumedMl} / ${report.waterTargetMl} ml",
            progress = report.hydrationProgress,
            color = SystemCyan
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Completed Meals
        Text(
            text = "Completed Meals (${report.completedMealSlots.size}/4 Meal Slots • ${report.totalMealEntriesCount} Logged Items)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MealSlot.entries.forEach { slot ->
                val done = slot in report.completedMealSlots
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (done) EmeraldVitality.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (done) EmeraldVitality else MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = if (done) "✓ ${slot.label}" else "• ${slot.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (done) EmeraldVitality else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
        if (report.loggedMealsPreview.isNotEmpty()) {
            Text(
                text = report.loggedMealsPreview.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = "No meals logged today yet. Log food in the Nutrition Hub or AI Scanner to populate today's macro breakdown.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Workout Completion
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                1.dp,
                if (report.workoutCompletedToday) EmeraldVitality else MaterialTheme.colorScheme.outline
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (report.workoutCompletedToday) {
                        "Workout Completion: COMPLETED (${report.todayWorkoutSessionsCount} session(s) • ${report.todayWorkoutMinutes} min • ~${report.todayWorkoutCaloriesBurned} kcal est.)"
                    } else {
                        "Workout Completion: Pending / Rest Day (0 sessions logged today)"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (report.workoutCompletedToday) EmeraldVitality else MaterialTheme.colorScheme.onSurface
                )
                if (report.todayWorkoutTitles.isNotEmpty()) {
                    Text(
                        text = report.todayWorkoutTitles.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyReportView(report: WeeklyAnalyticsReport) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "WEEKLY ANALYTICS REPORT (${report.activeNutritionDaysCount}/7 Active Logging Days)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SystemCyan
        )

        // 1. Average Calories & Average Protein
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricSummaryBox(
                title = "Avg Daily Calories",
                value = "${report.averageCaloriesPerActiveDay} kcal",
                subtitle = "Target: ${report.targetCalories} kcal/day",
                accent = SystemCyan,
                modifier = Modifier.weight(1f)
            )
            MetricSummaryBox(
                title = "Avg Daily Protein",
                value = "${NutrientEngine.formatNumber(report.averageProteinPerActiveDayG)} g",
                subtitle = "Target: ${report.targetProteinG} g/day",
                accent = EmeraldVitality,
                modifier = Modifier.weight(1f)
            )
        }

        // 7-Day Calorie & Protein Trend Bars
        if (report.dailyCalorieSeries.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "7-Day Energy & Protein Log Breakdown",
                        style = MaterialTheme.typography.labelMedium,
                        color = SystemCyan
                    )
                    report.dailyCalorieSeries.forEachIndexed { idx, (dayLabel, kcal) ->
                        val prot = report.dailyProteinSeries.getOrNull(idx)?.second ?: 0.0
                        val ratio = (kcal.toFloat() / report.targetCalories.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = dayLabel, style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = "$kcal kcal • ${NutrientEngine.formatNumber(prot)}g protein",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier.fillMaxWidth(),
                                color = if (kcal >= 1200) SystemCyan else AmberAlert
                            )
                        }
                    }
                }
            }
        }

        // 2. Workout Consistency, Weight Trends & Quest Completion
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricSummaryBox(
                title = "Workout Consistency",
                value = "${report.workoutsCompletedThisWeek}/${report.targetWeeklyWorkouts} days (${report.workoutConsistencyPercent}%)",
                subtitle = "${report.totalWeeklyWorkoutMinutes} min • ${report.totalWeeklyWorkoutVolumeKg.roundToInt()} kg vol",
                accent = AmberAlert,
                modifier = Modifier.weight(1f)
            )
            MetricSummaryBox(
                title = "Quest Completion",
                value = "${report.questsCompletedCount} cleared (${report.questCompletionPercent}%)",
                subtitle = "+${report.totalQuestXpEarned} Quest XP • ${report.questsMissedCount} rest/missed",
                accent = SubtleViolet,
                modifier = Modifier.weight(1f)
            )
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Weekly Weight Trend",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldVitality
                )
                Text(
                    text = report.weightTrendSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 3. Weekly Micronutrient Intake (10 Key Hair & Metabolic Micronutrients)
        Text(
            text = "Weekly Micronutrient Intake (Daily Average on Documented Days)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            report.micronutrientStats.forEach { stat ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stat.key.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Avg: ${stat.formattedAverage()} vs Target: ${stat.formattedTarget()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (stat.dailyAverageValue == null) "Unavailable" else "${stat.adequacyPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                stat.dailyAverageValue == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                stat.adequacyPercent >= 85 -> EmeraldVitality
                                else -> AmberAlert
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyReportView(report: MonthlyAnalyticsReport) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "MONTHLY ANALYTICS & LONG-TERM PROGRESSION",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SystemCyan
        )

        // 1. Body Measurement Changes
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, SystemCyan.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Body Measurement Changes (${report.bodyCheckinsCount} Lean Body Check-In(s))",
                    style = MaterialTheme.typography.titleSmall,
                    color = SystemCyan
                )
                Text(
                    text = "Weight: ${report.startWeightKg} kg → ${report.currentWeightKg} kg (${formatSignedDelta(report.weightChangeKg, "kg")})",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (report.startWaistCm != null && report.currentWaistCm != null && report.waistChangeCm != null) {
                    Text(
                        text = "Waist: ${report.startWaistCm} cm → ${report.currentWaistCm} cm (${formatSignedDelta(report.waistChangeCm, "cm")})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (report.startBodyFatPct != null && report.currentBodyFatPct != null && report.bodyFatChangePct != null) {
                    Text(
                        text = "Est. Body Fat: ${report.startBodyFatPct}% → ${report.currentBodyFatPct}% (${formatSignedDelta(report.bodyFatChangePct, "%")}) • Est. Lean Mass Δ: ${formatSignedDelta(report.leanMassChangeKg ?: 0.0, "kg")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldVitality
                    )
                }
            }
        }

        // 2. Workout Progression & Nutrition Consistency
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricSummaryBox(
                title = "Monthly Workouts",
                value = "${report.totalMonthlyWorkouts} sessions",
                subtitle = "${report.totalMonthlyMinutes} min • ${report.totalMonthlyVolumeKg.roundToInt()} kg",
                accent = AmberAlert,
                modifier = Modifier.weight(1f)
            )
            MetricSummaryBox(
                title = "Nutrition Consistency",
                value = "${report.distinctLoggedNutritionDays}/30 days (${report.nutritionConsistencyPercent}%)",
                subtitle = "${report.totalFoodEntriesLogged} verified meal entries",
                accent = EmeraldVitality,
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = report.workoutProgressionSummary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // 3. Hair Journal Timeline
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, SubtleViolet.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Hair Journal Chronological Timeline (${report.hairJournalTimeline.size} Entries)",
                    style = MaterialTheme.typography.titleSmall,
                    color = SubtleViolet
                )
                Text(
                    text = report.hairTimelineProgressionNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                report.hairJournalTimeline.takeLast(5).forEach { pt ->
                    Text(
                        text = "• ${pt.dateKey}: Hairline ${pt.hairlineScore}/5 | Crown ${pt.crownScore}/5 | Density ${pt.densityAppearanceScore}/5 | Shedding: ${pt.sheddingLabel} | Photos: ${pt.uploadedPhotoCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. Clinician Treatment Adherence
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, EmeraldVitality.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Prescribed Treatment Adherence (${report.overallTreatmentAdherencePercent}% Monthly Avg)",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldVitality
                )
                if (report.treatmentAdherenceStats.isEmpty()) {
                    Text(
                        text = "No clinician-prescribed treatments tracked yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    report.treatmentAdherenceStats.forEach { tr ->
                        AnalyticsProgressRow(
                            label = "${tr.productName} (${tr.prescribedFrequency})",
                            valueText = "${tr.completedDosesCount}/${tr.expectedMonthlyDoses} doses (${tr.adherencePercent}%)",
                            progress = (tr.adherencePercent / 100f).coerceIn(0f, 1f),
                            color = EmeraldVitality
                        )
                    }
                }
            }
        }

        // 5. Long-Term Trends
        Text(
            text = "Long-Term Health & Progression Trends",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        report.longTermTrends.forEach { trend ->
            Text(
                text = "• $trend",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartGroceryPlannerWindow(
    groceryItems: List<SmartGroceryItem>,
    hasActiveMealPlan: Boolean,
    currencySymbol: String,
    onGenerateNewList: () -> Unit,
    onAddCustomItem: (
        foodName: String,
        category: GroceryCategory,
        dailyGrams: Double,
        estimatedWeeklyCost: Double?
    ) -> Unit,
    onUpdateQuantity: (SmartGroceryItem, Double) -> Unit,
    onTogglePurchased: (SmartGroceryItem) -> Unit,
    onRemoveItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddForm by rememberSaveable { mutableStateOf(false) }
    var customName by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(GroceryCategory.PRODUCE_VEGETABLES_FRUITS) }
    var customDailyGramsText by rememberSaveable { mutableStateOf("150") }
    var customWeeklyCostText by rememberSaveable { mutableStateOf("") }

    val purchasedCount = groceryItems.count { it.purchased }
    val totalWeeklyKg = NutrientEngine.round2(groceryItems.sumOf { it.weeklyQuantityGrams } / 1000.0)
    val supportedCostTotal = groceryItems.filter { it.costSupported }.sumOf { it.estimatedWeeklyCost }.roundToInt()

    HudSystemWindow(
        title = "Smart Grocery Planner (${groceryItems.size} Items • $purchasedCount Purchased)",
        accentColor = EmeraldVitality,
        modifier = modifier.widthIn(max = 720.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasActiveMealPlan) {
                            "Syncs directly from your active AI Meal Plan ingredients & portions."
                        } else {
                            "Generates whole-food weekly quantities from your profile diet & ICMR-NIN / USDA catalog."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (groceryItems.isNotEmpty()) {
                        Text(
                            text = "Weekly Total: $totalWeeklyKg kg • Est. Weekly Cost (supported items): $currencySymbol$supportedCostTotal",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldVitality
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onGenerateNewList,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldVitality,
                        contentColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.testTag("generate_grocery_list_btn")
                ) {
                    Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (groceryItems.isEmpty()) "Generate List" else "Regenerate")
                }
            }

            OutlinedButton(
                onClick = { showAddForm = !showAddForm },
                modifier = Modifier.testTag("toggle_custom_grocery_form_btn")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (showAddForm) "Hide Custom Item Form" else "Add Custom Grocery Item")
            }

            if (showAddForm) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, SystemCyan)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Add Custom Grocery Item",
                            style = MaterialTheme.typography.titleSmall,
                            color = SystemCyan
                        )
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("Food Name (e.g., Fresh Curry Leaves, Tofu, Oats)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_grocery_name_input")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GroceryCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat.label) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customDailyGramsText,
                                onValueChange = { customDailyGramsText = it },
                                label = { Text("Daily Qty (grams)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("custom_grocery_grams_input")
                            )
                            OutlinedTextField(
                                value = customWeeklyCostText,
                                onValueChange = { customWeeklyCostText = it },
                                label = { Text("Est. Weekly Cost ($currencySymbol, optional)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("custom_grocery_cost_input")
                            )
                        }
                        Button(
                            onClick = {
                                val dailyG = customDailyGramsText.toDoubleOrNull() ?: 100.0
                                val cost = customWeeklyCostText.toDoubleOrNull()
                                if (customName.isNotBlank()) {
                                    onAddCustomItem(customName, selectedCategory, dailyG, cost)
                                    customName = ""
                                    customWeeklyCostText = ""
                                    showAddForm = false
                                }
                            },
                            enabled = customName.isNotBlank(),
                            modifier = Modifier.testTag("add_custom_grocery_btn")
                        ) {
                            Text("Save Grocery Item")
                        }
                    }
                }
            }

            if (groceryItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = "Your Smart Grocery list is currently empty. Tap 'Generate List' above to build a weekly shopping list from your meal plan or profile nutrition targets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    groceryItems.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (item.purchased) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (item.purchased) EmeraldVitality else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = item.purchased,
                                            onCheckedChange = { onTogglePurchased(item) },
                                            modifier = Modifier.testTag("grocery_purchased_${item.id}")
                                        )
                                        Column {
                                            Text(
                                                text = item.foodName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                textDecoration = if (item.purchased) TextDecoration.LineThrough else TextDecoration.None,
                                                color = if (item.purchased) EmeraldVitality else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${item.categoryEnum().label} • ${item.sourcePlanLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onRemoveItem(item.id) },
                                        modifier = Modifier.testTag("grocery_delete_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove grocery item",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Required: ${item.formattedDailyQuantity()} • Weekly: ${item.formattedWeeklyQuantity()}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SystemCyan
                                        )
                                        Text(
                                            text = item.formattedCost(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.costSupported) EmeraldVitality else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                onUpdateQuantity(
                                                    item,
                                                    (item.dailyQuantityGrams - 25.0).coerceAtLeast(10.0)
                                                )
                                            },
                                            modifier = Modifier.testTag("grocery_minus_${item.id}")
                                        ) {
                                            Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(14.dp))
                                            Text("25g", style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onUpdateQuantity(
                                                    item,
                                                    (item.dailyQuantityGrams + 25.0).coerceAtMost(5000.0)
                                                )
                                            },
                                            modifier = Modifier.testTag("grocery_plus_${item.id}")
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "Increase quantity", modifier = Modifier.size(14.dp))
                                            Text("25g", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmartNotificationsWindow(
    prefs: NotificationPreferencesDoc,
    activeTreatments: List<HairTreatmentRecord>,
    onUpdatePrefs: (NotificationPreferencesDoc) -> Unit,
    onNotificationFeedback: (message: String, isError: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasDevicePermission by remember {
        mutableStateOf(HealthReminderNotificationHelper.hasNotificationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasDevicePermission = granted && HealthReminderNotificationHelper.hasNotificationPermission(context)
        if (granted) {
            HealthReminderNotificationHelper.ensureChannelRegistered(context)
            onNotificationFeedback("Device notification permission granted.", false)
        } else {
            onNotificationFeedback("Notification permission denied. Reminders remain muted until allowed in device settings.", true)
        }
    }

    val treatmentNames = remember(activeTreatments) {
        if (activeTreatments.isEmpty()) {
            "No active clinician treatments entered"
        } else {
            activeTreatments.joinToString { "${it.productName} (${it.reminderTime})" }
        }
    }

    HudSystemWindow(
        title = "Smart Reminders & Notification Center",
        accentColor = AmberAlert,
        modifier = modifier.widthIn(max = 720.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Device Permission & Master Switch Banner
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    1.dp,
                    if (hasDevicePermission && prefs.masterRemindersEnabled) EmeraldVitality else AmberAlert
                )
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (prefs.masterRemindersEnabled) {
                                    Icons.Filled.NotificationsActive
                                } else {
                                    Icons.Filled.NotificationsOff
                                },
                                contentDescription = null,
                                tint = if (prefs.masterRemindersEnabled) EmeraldVitality else CrimsonDanger,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (prefs.masterRemindersEnabled) {
                                        "Master Reminders: ENABLED"
                                    } else {
                                        "Master Reminders: DISABLED (All Alerts Muted)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (prefs.masterRemindersEnabled) EmeraldVitality else CrimsonDanger
                                )
                                Text(
                                    text = "Device Permission: ${if (hasDevicePermission) "Granted" else "Not Granted"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = prefs.masterRemindersEnabled,
                            onCheckedChange = { enabled ->
                                if (!enabled) {
                                    HealthReminderNotificationHelper.cancelAllReminders(context)
                                }
                                onUpdatePrefs(prefs.copy(masterRemindersEnabled = enabled))
                            },
                            modifier = Modifier.testTag("notif_master_switch")
                        )
                    }

                    if (!hasDevicePermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            modifier = Modifier.testTag("request_notif_permission_btn")
                        ) {
                            Text("Grant Android Notification Permission")
                        }
                    }
                }
            }

            // 1. Meal Reminders
            ReminderPreferenceRow(
                category = ReminderCategory.MEAL,
                enabled = prefs.mealRemindersEnabled,
                masterEnabled = prefs.masterRemindersEnabled,
                scheduleText = "Daily schedule: ${prefs.mealReminderTime} (Breakfast, Lunch & Dinner logging)",
                onToggle = { onUpdatePrefs(prefs.copy(mealRemindersEnabled = it)) },
                onDispatchNow = {
                    val res = HealthReminderNotificationHelper.dispatchReminderNow(
                        context = context,
                        prefs = prefs,
                        category = ReminderCategory.MEAL
                    )
                    res.onSuccess { msg -> onNotificationFeedback(msg, false) }
                        .onFailure { err -> onNotificationFeedback(err.localizedMessage ?: "Reminder blocked", true) }
                }
            )

            // 2. Hydration Reminders
            ReminderPreferenceRow(
                category = ReminderCategory.HYDRATION,
                enabled = prefs.hydrationRemindersEnabled,
                masterEnabled = prefs.masterRemindersEnabled,
                scheduleText = "Interval: Every ${prefs.hydrationIntervalHours} hours during waking hours",
                onToggle = { onUpdatePrefs(prefs.copy(hydrationRemindersEnabled = it)) },
                onDispatchNow = {
                    val res = HealthReminderNotificationHelper.dispatchReminderNow(
                        context = context,
                        prefs = prefs,
                        category = ReminderCategory.HYDRATION
                    )
                    res.onSuccess { msg -> onNotificationFeedback(msg, false) }
                        .onFailure { err -> onNotificationFeedback(err.localizedMessage ?: "Reminder blocked", true) }
                }
            )

            // 3. Workout Reminders
            ReminderPreferenceRow(
                category = ReminderCategory.WORKOUT,
                enabled = prefs.workoutRemindersEnabled,
                masterEnabled = prefs.masterRemindersEnabled,
                scheduleText = "Scheduled time: ${prefs.workoutReminderTime} on planned workout days",
                onToggle = { onUpdatePrefs(prefs.copy(workoutRemindersEnabled = it)) },
                onDispatchNow = {
                    val res = HealthReminderNotificationHelper.dispatchReminderNow(
                        context = context,
                        prefs = prefs,
                        category = ReminderCategory.WORKOUT
                    )
                    res.onSuccess { msg -> onNotificationFeedback(msg, false) }
                        .onFailure { err -> onNotificationFeedback(err.localizedMessage ?: "Reminder blocked", true) }
                }
            )

            // 4. User-Configured Clinician Treatment Reminders
            ReminderPreferenceRow(
                category = ReminderCategory.TREATMENT,
                enabled = prefs.treatmentRemindersEnabled,
                masterEnabled = prefs.masterRemindersEnabled,
                scheduleText = "Scheduled time: ${prefs.treatmentReminderTime} • Active Regimens: $treatmentNames",
                onToggle = { onUpdatePrefs(prefs.copy(treatmentRemindersEnabled = it)) },
                onDispatchNow = {
                    val customBody = if (activeTreatments.isNotEmpty()) {
                        "Prescribed Regimen Check-In: ${activeTreatments.joinToString { "${it.productName} (${it.prescribedFrequency})" }}"
                    } else null
                    val res = HealthReminderNotificationHelper.dispatchReminderNow(
                        context = context,
                        prefs = prefs,
                        category = ReminderCategory.TREATMENT,
                        customBody = customBody
                    )
                    res.onSuccess { msg -> onNotificationFeedback(msg, false) }
                        .onFailure { err -> onNotificationFeedback(err.localizedMessage ?: "Reminder blocked", true) }
                }
            )

            // 5. Weekly Analytics Reports Reminder
            ReminderPreferenceRow(
                category = ReminderCategory.WEEKLY_REPORT,
                enabled = prefs.weeklyReportRemindersEnabled,
                masterEnabled = prefs.masterRemindersEnabled,
                scheduleText = "Weekly digest day: ${prefs.weeklyReportDay}",
                onToggle = { onUpdatePrefs(prefs.copy(weeklyReportRemindersEnabled = it)) },
                onDispatchNow = {
                    val res = HealthReminderNotificationHelper.dispatchReminderNow(
                        context = context,
                        prefs = prefs,
                        category = ReminderCategory.WEEKLY_REPORT
                    )
                    res.onSuccess { msg -> onNotificationFeedback(msg, false) }
                        .onFailure { err -> onNotificationFeedback(err.localizedMessage ?: "Reminder blocked", true) }
                }
            )

            // 6. Daily RPG Quest Reminders
            ReminderPreferenceRow(
                category = ReminderCategory.QUEST,
                enabled = prefs.questRemindersEnabled,
                masterEnabled = prefs.masterRemindersEnabled,
                scheduleText = "Evening check-in: ${prefs.questReminderTime}",
                onToggle = { onUpdatePrefs(prefs.copy(questRemindersEnabled = it)) },
                onDispatchNow = {
                    val res = HealthReminderNotificationHelper.dispatchReminderNow(
                        context = context,
                        prefs = prefs,
                        category = ReminderCategory.QUEST
                    )
                    res.onSuccess { msg -> onNotificationFeedback(msg, false) }
                        .onFailure { err -> onNotificationFeedback(err.localizedMessage ?: "Reminder blocked", true) }
                }
            )
        }
    }
}

@Composable
private fun ReminderPreferenceRow(
    category: ReminderCategory,
    enabled: Boolean,
    masterEnabled: Boolean,
    scheduleText: String,
    onToggle: (Boolean) -> Unit,
    onDispatchNow: () -> Unit
) {
    val effectiveActive = masterEnabled && enabled
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (effectiveActive) SystemCyan.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (effectiveActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = scheduleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = SystemCyan
                    )
                }
                Switch(
                    checked = enabled,
                    enabled = masterEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("notif_switch_${category.name.lowercase()}")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = category.channelSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onDispatchNow,
                    enabled = effectiveActive,
                    modifier = Modifier.testTag("notif_send_${category.name.lowercase()}")
                ) {
                    Text("Send Alert", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun AnalyticsProgressRow(
    label: String,
    valueText: String,
    progress: Float,
    color: androidx.compose.ui.graphics.Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp),
            color = color
        )
    }
}

@Composable
private fun MetricSummaryBox(
    title: String,
    value: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatSignedDelta(delta: Double, unit: String): String {
    val formatted = NutrientEngine.formatNumber(delta)
    return if (delta > 0.0) "+$formatted $unit" else "$formatted $unit"
}

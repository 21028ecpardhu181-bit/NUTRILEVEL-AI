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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.ClinicalAdvisorySeverity
import com.example.domain.ClinicalSafetyAdvisory
import com.example.domain.FullHealthProfile
import com.example.domain.HairIntelligenceEngine
import com.example.domain.HairJournalEntry
import com.example.domain.HairMonthlyReport
import com.example.domain.HairNutrientEvaluation
import com.example.domain.HairTreatmentRecord
import com.example.domain.MealSlot
import com.example.domain.NutrientEngine
import com.example.ui.HairHealthViewModel
import com.example.ui.HairHubUiState
import com.example.ui.NutritionHubState
import com.example.ui.NutritionViewModel
import com.example.ui.components.HudSystemWindow
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import com.example.ui.theme.SystemCyan

enum class HairModuleTab(val label: String) {
    DASHBOARD("Hair Dashboard"),
    JOURNAL("Hair Journal"),
    COMPARISON("Photo Compare"),
    NUTRITION("10-Nutrient Intel"),
    TREATMENTS_AND_REPORT("Treatments & Report")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HairRecoveryHubScreen(
    fullProfile: FullHealthProfile,
    hairHubState: HairHubUiState,
    nutritionHubState: NutritionHubState,
    hairViewModel: HairHealthViewModel,
    nutritionViewModel: NutritionViewModel
) {
    var activeTab by remember { mutableStateOf(HairModuleTab.DASHBOARD) }

    val comparisonAngle by hairViewModel.comparisonAngle.collectAsStateWithLifecycle()
    val leftEntryId by hairViewModel.leftComparisonEntryId.collectAsStateWithLifecycle()
    val rightEntryId by hairViewModel.rightComparisonEntryId.collectAsStateWithLifecycle()
    val zoomScale by hairViewModel.comparisonZoomScale.collectAsStateWithLifecycle()
    val verticalCropBias by hairViewModel.comparisonVerticalCropBias.collectAsStateWithLifecycle()
    val showAlignmentGrid by hairViewModel.showAlignmentGrid.collectAsStateWithLifecycle()
    val selectedReportMonth by hairViewModel.selectedReportMonth.collectAsStateWithLifecycle()

    when (val state = hairHubState) {
        HairHubUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = SubtleViolet)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "LOADING HAIR HEALTH & RECOVERY SYSTEM...",
                        style = MaterialTheme.typography.labelLarge,
                        color = SubtleViolet
                    )
                }
            }
        }

        is HairHubUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                HudSystemWindow(
                    title = "Hair Recovery Sync Error",
                    accentColor = MaterialTheme.colorScheme.error
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        is HairHubUiState.Ready -> {
            val todayAggregated = nutritionHubState.todayAggregated
            val sevenDayMap = nutritionHubState.sevenDayLogsByDate
            val customCatalog = nutritionHubState.customRecipes.map { it.toCatalogItem() }
            val pastSevenDateKeys = remember(sevenDayMap, state.todayDateKey) {
                sevenDayMap.keys.toList().ifEmpty { listOf(state.todayDateKey) }
            }

            val nutrientEvaluations = remember(
                fullProfile,
                todayAggregated,
                sevenDayMap,
                customCatalog
            ) {
                HairIntelligenceEngine.evaluateHairNutrients(
                    fullProfile = fullProfile,
                    todayAggregated = todayAggregated,
                    sevenDayLogsByDate = sevenDayMap,
                    customCatalogItems = customCatalog
                )
            }

            val weeklyAdherencePct = remember(state.treatments, pastSevenDateKeys) {
                HairIntelligenceEngine.calculateWeeklyTreatmentAdherencePercent(
                    treatments = state.treatments,
                    pastSevenDateKeys = pastSevenDateKeys
                )
            }

            val safetyAdvisories = remember(state.journalEntries, state.treatments) {
                HairIntelligenceEngine.evaluateClinicalSafetyAdvisories(
                    journalEntries = state.journalEntries,
                    treatments = state.treatments
                )
            }

            val availableMonths = remember(state.journalEntries, state.currentYearMonth) {
                (state.journalEntries.map { it.dateKey.take(7) } + state.currentYearMonth)
                    .filter { it.length == 7 }
                    .distinct()
                    .sortedDescending()
            }

            val monthlyReport = remember(
                selectedReportMonth,
                state.journalEntries,
                nutrientEvaluations,
                state.treatments,
                pastSevenDateKeys
            ) {
                HairIntelligenceEngine.generateMonthlyReport(
                    yearMonth = selectedReportMonth,
                    allJournalEntries = state.journalEntries,
                    nutrientEvaluations = nutrientEvaluations,
                    treatments = state.treatments,
                    pastSevenDateKeys = pastSevenDateKeys
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("hair_recovery_hub_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header & Sub-Tab Navigation Bar
                item {
                    HudSystemWindow(
                        title = "Phase 5 • Hair Health & Recovery Command",
                        accentColor = SubtleViolet,
                        modifier = Modifier.widthIn(max = 760.dp)
                    ) {
                        Text(
                            text = "Track hairline & crown progress, side-by-side photographs, daily shedding & scalp condition, 10 hair-supporting nutrients from the main food database, and clinician-prescribed treatment adherence.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HairModuleTab.entries.forEach { tab ->
                                FilterChip(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("hair_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // High-Visibility Medical Follow-Up Warnings (Severe/Persistent Shedding or Adverse Treatment Effects)
                if (safetyAdvisories.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.widthIn(max = 760.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            safetyAdvisories.forEach { advisory ->
                                ClinicalAdvisoryBannerCard(advisory = advisory)
                            }
                        }
                    }
                }

                when (activeTab) {
                    HairModuleTab.DASHBOARD -> {
                        item {
                            Box(modifier = Modifier.widthIn(max = 760.dp)) {
                                HairOverviewDashboardSection(
                                    fullProfile = fullProfile,
                                    journalEntries = state.journalEntries,
                                    treatments = state.treatments,
                                    nutrientEvaluations = nutrientEvaluations,
                                    weeklyAdherencePercent = weeklyAdherencePct,
                                    monthlyReport = monthlyReport,
                                    onNavigateTab = { activeTab = it }
                                )
                            }
                        }
                    }

                    HairModuleTab.JOURNAL -> {
                        item {
                            Box(modifier = Modifier.widthIn(max = 760.dp)) {
                                HairJournalSection(
                                    todayDateKey = state.todayDateKey,
                                    journalEntries = state.journalEntries,
                                    onSaveEntry = { entry -> hairViewModel.saveJournalEntry(entry) },
                                    onDeleteEntry = { id -> hairViewModel.deleteJournalEntry(id) },
                                    onOpenComparisonForEntry = { entry ->
                                        hairViewModel.selectRightComparisonEntry(entry.id)
                                        activeTab = HairModuleTab.COMPARISON
                                    }
                                )
                            }
                        }
                    }

                    HairModuleTab.COMPARISON -> {
                        item {
                            Box(modifier = Modifier.widthIn(max = 760.dp)) {
                                HairPhotoComparisonSection(
                                    journalEntries = state.journalEntries,
                                    selectedAngle = comparisonAngle,
                                    leftEntryId = leftEntryId,
                                    rightEntryId = rightEntryId,
                                    zoomScale = zoomScale,
                                    verticalCropBias = verticalCropBias,
                                    showAlignmentGrid = showAlignmentGrid,
                                    onSelectAngle = { hairViewModel.selectComparisonAngle(it) },
                                    onSelectLeftEntry = { hairViewModel.selectLeftComparisonEntry(it) },
                                    onSelectRightEntry = { hairViewModel.selectRightComparisonEntry(it) },
                                    onZoomScaleChange = { hairViewModel.setComparisonZoomScale(it) },
                                    onVerticalCropBiasChange = { hairViewModel.setComparisonVerticalCropBias(it) },
                                    onToggleAlignmentGrid = { hairViewModel.toggleAlignmentGrid(it) },
                                    onResetCropAndZoom = { hairViewModel.resetCropAndZoom() }
                                )
                            }
                        }
                    }

                    HairModuleTab.NUTRITION -> {
                        item {
                            Box(modifier = Modifier.widthIn(max = 760.dp)) {
                                HairNutritionIntelligenceSection(
                                    evaluations = nutrientEvaluations,
                                    onQuickLogSuggestedFood = { food ->
                                        nutritionViewModel.logFoodItem(
                                            mealSlot = MealSlot.LUNCH,
                                            food = food,
                                            portionGrams = food.defaultMeasure.gramsPerUnit,
                                            measureLabel = food.defaultMeasure.label,
                                            measureQuantity = 1.0
                                        )
                                    }
                                )
                            }
                        }
                    }

                    HairModuleTab.TREATMENTS_AND_REPORT -> {
                        item {
                            Column(
                                modifier = Modifier.widthIn(max = 760.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                HairTreatmentTrackerSection(
                                    todayDateKey = state.todayDateKey,
                                    treatments = state.treatments,
                                    weeklyAdherencePercent = weeklyAdherencePct,
                                    onSaveTreatment = { hairViewModel.saveTreatment(it) },
                                    onToggleTodayCompletion = { hairViewModel.toggleTreatmentDoseForToday(it) },
                                    onDeleteTreatment = { hairViewModel.deleteTreatment(it) }
                                )

                                HairMonthlyReportSection(
                                    availableMonths = availableMonths,
                                    selectedMonth = selectedReportMonth,
                                    report = monthlyReport,
                                    onSelectMonth = { hairViewModel.selectReportMonth(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClinicalAdvisoryBannerCard(advisory: ClinicalSafetyAdvisory) {
    val color = if (advisory.severity == ClinicalAdvisorySeverity.URGENT_MEDICAL_FOLLOWUP) {
        MaterialTheme.colorScheme.error
    } else {
        AmberAlert
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, color),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clinical_safety_advisory_banner")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.WarningAmber,
                    contentDescription = "Clinical Safety Warning",
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = advisory.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = advisory.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Medical Follow-Up Guidance: ${advisory.recommendedAction}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HairOverviewDashboardSection(
    fullProfile: FullHealthProfile,
    journalEntries: List<HairJournalEntry>,
    treatments: List<HairTreatmentRecord>,
    nutrientEvaluations: List<HairNutrientEvaluation>,
    weeklyAdherencePercent: Int,
    monthlyReport: HairMonthlyReport,
    onNavigateTab: (HairModuleTab) -> Unit
) {
    val latestEntry = journalEntries.maxByOrNull { it.dateKey }
    val earliestEntry = journalEntries.minByOrNull { it.dateKey }
    val adequateNutrientsCount = nutrientEvaluations.count { it.isAdequateToday }

    HudSystemWindow(
        title = "Hair Health & Recovery Dashboard • 8-Domain Telemetry",
        accentColor = SystemCyan
    ) {
        if (fullProfile.clinical.dermatologistDiagnosis.isNotBlank() || fullProfile.clinical.hairConcerns.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, SubtleViolet.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "PROFILE HAIR CONTEXT",
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleViolet
                    )
                    if (fullProfile.clinical.hairConcerns.isNotEmpty()) {
                        Text(
                            text = "Logged Concerns: ${fullProfile.clinical.hairConcerns.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (fullProfile.clinical.dermatologistDiagnosis.isNotBlank()) {
                        Text(
                            text = "Dermatologist Diagnosis: ${fullProfile.clinical.dermatologistDiagnosis}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Row 1: 1. Hairline Progress & 2. Crown Progress
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DashboardDomainCard(
                title = "1. Hairline Progress",
                primaryValue = latestEntry?.let { "${it.hairlineVisualScore} / 5 Visual" } ?: "Not Logged",
                secondaryNote = if (earliestEntry != null && latestEntry != null && earliestEntry.id != latestEntry.id) {
                    "Baseline ${earliestEntry.hairlineVisualScore}/5 -> Latest ${latestEntry.hairlineVisualScore}/5"
                } else {
                    "${journalEntries.count { it.frontalPhotoRef.isNotBlank() }} Frontal photo(s)"
                },
                accentColor = SystemCyan,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_hairline_progress_card")
            )

            DashboardDomainCard(
                title = "2. Crown Progress",
                primaryValue = latestEntry?.let { "${it.crownVisualScore} / 5 Visual" } ?: "Not Logged",
                secondaryNote = if (earliestEntry != null && latestEntry != null && earliestEntry.id != latestEntry.id) {
                    "Baseline ${earliestEntry.crownVisualScore}/5 -> Latest ${latestEntry.crownVisualScore}/5"
                } else {
                    "${journalEntries.count { it.crownPhotoRef.isNotBlank() }} Crown photo(s)"
                },
                accentColor = SubtleViolet,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_crown_progress_card")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Row 2: 3. Hair Density Appearance Journal & 4. Daily Shedding Observations
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DashboardDomainCard(
                title = "3. Density Appearance Journal",
                primaryValue = latestEntry?.let { "${it.densityAppearanceScore} / 5 Visual" } ?: "No Journal Yet",
                secondaryNote = "Visual appearance only (does not measure hairs/cm²)",
                accentColor = ElectricBlue,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_density_appearance_card")
            )

            val shedEnum = latestEntry?.sheddingEnum()
            DashboardDomainCard(
                title = "4. Daily Shedding",
                primaryValue = shedEnum?.label?.substringBefore("(")?.trim() ?: "Not Logged",
                secondaryNote = latestEntry?.let { "~${it.estimatedShedCount} strands (${it.dateKey})" }
                    ?: "Log daily shedding in Journal",
                accentColor = if (shedEnum?.triggersMedicalFollowUp == true) MaterialTheme.colorScheme.error else EmeraldVitality,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_shedding_card")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Row 3: 5. Scalp Condition & 6. Nutrition Adequacy
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DashboardDomainCard(
                title = "5. Scalp Condition",
                primaryValue = latestEntry?.let {
                    "Dandruff: ${it.dandruffEnum().label}"
                } ?: "Not Logged",
                secondaryNote = latestEntry?.let {
                    "Itching: ${it.itchingEnum().label}"
                } ?: "Record scalp status in Journal",
                accentColor = AmberAlert,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_scalp_condition_card")
            )

            DashboardDomainCard(
                title = "6. Nutrition Adequacy",
                primaryValue = "${monthlyReport.nutritionAdequacyPercent}% Adequacy",
                secondaryNote = "$adequateNutrientsCount / 10 Hair Nutrients >= 85% DRI today",
                accentColor = EmeraldVitality,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_nutrition_adequacy_card")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Row 4: 7. Treatment Adherence & 8. Monthly Progress
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DashboardDomainCard(
                title = "7. Treatment Adherence",
                primaryValue = if (treatments.isEmpty()) "0 Active" else "$weeklyAdherencePercent% Weekly",
                secondaryNote = if (treatments.isEmpty()) {
                    "Enter clinician-prescribed regimens"
                } else {
                    "${treatments.size} regimen(s): ${treatments.joinToString { it.productName }.take(38)}"
                },
                accentColor = ElectricBlue,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_treatment_adherence_card")
            )

            DashboardDomainCard(
                title = "8. Monthly Progress",
                primaryValue = monthlyReport.yearMonth,
                secondaryNote = "${monthlyReport.journalEntriesCount} journal log(s) • Observed vs. Clinical report ready",
                accentColor = SystemCyan,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_monthly_progress_card")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Quick-access action buttons to every module
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { onNavigateTab(HairModuleTab.JOURNAL) },
                modifier = Modifier.testTag("open_hair_journal_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("LOG HAIR JOURNAL")
            }

            OutlinedButton(
                onClick = { onNavigateTab(HairModuleTab.COMPARISON) },
                modifier = Modifier.testTag("open_photo_comparison_button")
            ) {
                Icon(Icons.Filled.Compare, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("SIDE-BY-SIDE PHOTOS")
            }

            OutlinedButton(
                onClick = { onNavigateTab(HairModuleTab.NUTRITION) },
                modifier = Modifier.testTag("open_hair_nutrition_button")
            ) {
                Icon(Icons.Filled.Restaurant, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("10-NUTRIENT INTEL")
            }

            OutlinedButton(
                onClick = { onNavigateTab(HairModuleTab.TREATMENTS_AND_REPORT) },
                modifier = Modifier.testTag("open_treatment_tracker_button")
            ) {
                Icon(Icons.Filled.LocalHospital, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("TREATMENTS & REPORT")
            }
        }
    }
}

@Composable
private fun DashboardDomainCard(
    title: String,
    primaryValue: String,
    secondaryNote: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = secondaryNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

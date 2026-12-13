package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CheckCircle
import com.example.ui.icons.AutoAwesome
import com.example.ui.icons.CameraAlt
import com.example.ui.icons.LocalHospital
import com.example.ui.icons.PhotoLibrary
import com.example.ui.icons.Restaurant
import com.example.ui.icons.Spa
import com.example.ui.icons.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.HairPhotoStorage
import com.example.domain.ClinicalAdvisorySeverity
import com.example.domain.ClinicalSafetyAdvisory
import com.example.domain.DailyCheckin
import com.example.domain.FullHealthProfile
import com.example.domain.HairIntelligenceEngine
import com.example.domain.HairJournalEntry
import com.example.domain.HairPhotoAngle
import com.example.domain.HairTreatmentRecord
import com.example.domain.NotificationPreferencesDoc
import com.example.ui.HairHealthViewModel
import com.example.ui.HairHubUiState
import com.example.ui.NutritionHubState
import com.example.ui.NutritionViewModel
import com.example.ui.WorkoutAndAssistantUiState
import com.example.ui.WorkoutAndAssistantViewModel
import com.example.ui.components.CleanAiAssistantCard
import com.example.ui.components.HudSystemWindow
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.PrimaryAccent
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryAccent
import com.example.ui.theme.SecondaryBackground
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftLavenderSurface
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.io.File

enum class HairModuleTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Filled.Spa),
    PHOTO_JOURNAL("Photo Journal", Icons.Filled.PhotoLibrary),
    NUTRITION_LOG("Nutrition Log", Icons.Filled.Restaurant),
    CARE_ROUTINE("Care Routine", Icons.Filled.LocalHospital),
    HAIR_AI("Hair Assistant", Icons.Filled.AutoAwesome)
}

private val HAIR_AI_QUICK_PROMPTS = listOf(
    "What did I eat today that supports my general hair nutrition?",
    "I am not eating enough protein.",
    "Compare my latest crown photos.",
    "Summarize my hair-care routine consistency."
)

private const val HAIR_AI_SAFETY_NOTICE =
    "Informational guidance only. Hair Health Assistant cannot diagnose hair loss, measure follicle density from photos, promise guaranteed regrowth, or alter prescribed medication doses. Lighting, angle, and hair length affect visual appearance. Consult a dermatologist for medical decisions."

/**
 * Phase 1 Redesign — Clean 5-Section Hair Health Module:
 * 1. Hair Overview (latest photo, previous photo, last update date, routine completion)
 * 2. Hair Photo Journal (Front hairline / Crown / Top-view uploads, timeline & side-by-side comparison)
 * 3. Hair Nutrition Log (daily meals, protein vs goal, key hair-supporting nutrients)
 * 4. Hair Care Routine (manual dermatologist-recommended treatments, daily check-off & reminders)
 * 5. Hair AI Assistant (Firebase AI Logic with strict medical safety boundaries)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HairRecoveryHubScreen(
    fullProfile: FullHealthProfile,
    hairHubState: HairHubUiState,
    nutritionHubState: NutritionHubState,
    hairViewModel: HairHealthViewModel,
    nutritionViewModel: NutritionViewModel,
    workoutUiState: WorkoutAndAssistantUiState,
    workoutViewModel: WorkoutAndAssistantViewModel,
    todayCheckin: DailyCheckin? = null
) {
    var activeTab by remember { mutableStateOf(HairModuleTab.OVERVIEW) }

    val comparisonAngle by hairViewModel.comparisonAngle.collectAsStateWithLifecycle()
    val leftEntryId by hairViewModel.leftComparisonEntryId.collectAsStateWithLifecycle()
    val rightEntryId by hairViewModel.rightComparisonEntryId.collectAsStateWithLifecycle()
    val zoomScale by hairViewModel.comparisonZoomScale.collectAsStateWithLifecycle()
    val verticalCropBias by hairViewModel.comparisonVerticalCropBias.collectAsStateWithLifecycle()
    val showAlignmentGrid by hairViewModel.showAlignmentGrid.collectAsStateWithLifecycle()

    when (val state = hairHubState) {
        HairHubUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = PrimaryAccent, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Loading hair health records...",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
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
                    title = "Unable to Load Hair Health",
                    accentColor = ErrorRose
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ErrorRose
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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("hair_recovery_hub_root"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Clean minimal top section strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = SecondaryBackground
                ) {
                    FlowRow(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HairModuleTab.entries.forEach { tab ->
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SoftLavenderSurface,
                                    selectedLabelColor = PrimaryAccent,
                                    selectedLeadingIconColor = PrimaryAccent
                                ),
                                modifier = Modifier.testTag("hair_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = CardBorder)

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("hair_recovery_hub_list"),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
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
                        HairModuleTab.OVERVIEW -> item {
                            HairOverviewSimpleSection(
                                todayDateKey = state.todayDateKey,
                                journalEntries = state.journalEntries,
                                treatments = state.treatments,
                                weeklyAdherencePercent = weeklyAdherencePct,
                                onOpenPhotoJournal = { activeTab = HairModuleTab.PHOTO_JOURNAL },
                                onOpenCareRoutine = { activeTab = HairModuleTab.CARE_ROUTINE },
                                onOpenHairAi = { activeTab = HairModuleTab.HAIR_AI },
                                modifier = Modifier.widthIn(max = 760.dp)
                            )
                        }

                        HairModuleTab.PHOTO_JOURNAL -> {
                            item {
                                Box(modifier = Modifier.widthIn(max = 760.dp)) {
                                    HairJournalSection(
                                        todayDateKey = state.todayDateKey,
                                        journalEntries = state.journalEntries,
                                        onSaveEntry = { entry -> hairViewModel.saveJournalEntry(entry) },
                                        onDeleteEntry = { id -> hairViewModel.deleteJournalEntry(id) },
                                        onSelectForComparison = { entry ->
                                            hairViewModel.selectRightComparisonEntry(entry.id)
                                        }
                                    )
                                }
                            }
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

                        HairModuleTab.NUTRITION_LOG -> item {
                            Box(modifier = Modifier.widthIn(max = 760.dp)) {
                                HairNutritionLogSection(
                                    fullProfile = fullProfile,
                                    todayEntries = nutritionHubState.todayEntries,
                                    todayAggregated = todayAggregated,
                                    evaluations = nutrientEvaluations,
                                    onLogFood = { slot, food, grams, label, qty ->
                                        nutritionViewModel.logFoodItem(slot, food, grams, label, qty)
                                    }
                                )
                            }
                        }

                        HairModuleTab.CARE_ROUTINE -> item {
                            Box(modifier = Modifier.widthIn(max = 760.dp)) {
                                HairTreatmentTrackerSection(
                                    todayDateKey = state.todayDateKey,
                                    treatments = state.treatments,
                                    weeklyAdherencePercent = weeklyAdherencePct,
                                    treatmentRemindersEnabled = workoutUiState.notificationPrefs.treatmentRemindersEnabled,
                                    onToggleTreatmentReminders = { enabled ->
                                        val updated: NotificationPreferencesDoc =
                                            workoutUiState.notificationPrefs.copy(treatmentRemindersEnabled = enabled)
                                        workoutViewModel.updateNotificationPreferences(updated)
                                    },
                                    onSaveTreatment = { hairViewModel.saveTreatment(it) },
                                    onToggleTodayCompletion = { hairViewModel.toggleTreatmentDoseForToday(it) },
                                    onDeleteTreatment = { hairViewModel.deleteTreatment(it) }
                                )
                            }
                        }

                        HairModuleTab.HAIR_AI -> item {
                            val hairMessages = remember(workoutUiState.assistantMessages) {
                                workoutUiState.assistantMessages.filter { msg ->
                                    msg.safetyTags.contains("DOMAIN_HAIR")
                                }
                            }
                            val activePersonalPlan by nutritionViewModel.personalSevenDayPlan.collectAsStateWithLifecycle()
                            CleanAiAssistantCard(
                                title = "Hair Health Assistant",
                                subtitle = "Ask about hair-supporting nutrition, protein intake, routine consistency, or general visual comparison of your uploaded crown/hairline photos.",
                                quickPrompts = HAIR_AI_QUICK_PROMPTS,
                                messages = hairMessages,
                                isStreaming = workoutUiState.isAssistantStreaming,
                                streamingPartialText = workoutUiState.streamingPartialText,
                                lastFailedQuestion = workoutUiState.lastFailedQuestion,
                                inputPlaceholder = "Ask about hair nutrition, routine consistency, or compare photos...",
                                safetyNotice = HAIR_AI_SAFETY_NOTICE,
                                testTagPrefix = "hair_ai",
                                onSendQuestion = { query ->
                                    val attachedBitmaps = loadHairComparisonBitmapsForQuery(
                                        query = query,
                                        journalEntries = state.journalEntries
                                    )
                                    workoutViewModel.askAiHealthAssistant(
                                        question = query,
                                        fullProfile = fullProfile,
                                        todayAggregated = todayAggregated,
                                        latestHairJournal = state.journalEntries.firstOrNull(),
                                        activeTreatments = state.treatments,
                                        todayEntries = nutritionHubState.todayEntries,
                                        sevenDayLogsByDate = sevenDayMap,
                                        allHairJournalEntries = state.journalEntries,
                                        activeDietPlan = activePersonalPlan,
                                        todayCheckin = todayCheckin,
                                        isRetry = false,
                                        domainMode = "HAIR",
                                        attachedImages = attachedBitmaps
                                    )
                                },
                                onRetryQuestion = { retryQuery ->
                                    val attachedBitmaps = loadHairComparisonBitmapsForQuery(
                                        query = retryQuery,
                                        journalEntries = state.journalEntries
                                    )
                                    workoutViewModel.askAiHealthAssistant(
                                        question = retryQuery,
                                        fullProfile = fullProfile,
                                        todayAggregated = todayAggregated,
                                        latestHairJournal = state.journalEntries.firstOrNull(),
                                        activeTreatments = state.treatments,
                                        todayEntries = nutritionHubState.todayEntries,
                                        sevenDayLogsByDate = sevenDayMap,
                                        allHairJournalEntries = state.journalEntries,
                                        activeDietPlan = activePersonalPlan,
                                        todayCheckin = todayCheckin,
                                        isRetry = true,
                                        domainMode = "HAIR",
                                        attachedImages = attachedBitmaps
                                    )
                                },
                                onClearHistory = { workoutViewModel.clearChatHistory("DOMAIN_HAIR") },
                                modifier = Modifier.widthIn(max = 760.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 1. Hair Overview — Clean, focused overview:
 *    Latest progress photo, Previous progress photo, Last photo update date,
 *    and Hair-care routine completion status.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HairOverviewSimpleSection(
    todayDateKey: String,
    journalEntries: List<HairJournalEntry>,
    treatments: List<HairTreatmentRecord>,
    weeklyAdherencePercent: Int,
    onOpenPhotoJournal: () -> Unit,
    onOpenCareRoutine: () -> Unit,
    onOpenHairAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    var previewAngle by remember { mutableStateOf(HairPhotoAngle.FRONTAL) }

    val entriesWithPhotos = remember(journalEntries) {
        journalEntries
            .filter { it.uploadedPhotoCount > 0 }
            .sortedByDescending { it.dateKey }
    }
    val latestPhotoEntry = entriesWithPhotos.firstOrNull()
    val previousPhotoEntry = entriesWithPhotos.getOrNull(1)
    val lastPhotoUpdateDate = latestPhotoEntry?.dateKey ?: "No photos uploaded yet"

    val completedTodayCount = remember(treatments, todayDateKey) {
        treatments.count { it.isCompletedOn(todayDateKey) }
    }
    val routineProgress = if (treatments.isEmpty()) 0f else {
        (completedTodayCount.toFloat() / treatments.size.toFloat()).coerceIn(0f, 1f)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Progress Photos Preview Card (Latest vs Previous + Last Update Date)
        HudSystemWindow(
            title = "Hair Overview",
            accentColor = PrimaryAccent
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Last photo update: $lastPhotoUpdateDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HairPhotoAngle.entries.forEach { angle ->
                    FilterChip(
                        selected = previewAngle == angle,
                        onClick = { previewAngle = angle },
                        label = { Text(angle.shortLabel, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("overview_angle_${angle.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewPhotoTile(
                    label = "Previous Photo",
                    dateLabel = previousPhotoEntry?.dateKey ?: "Not recorded",
                    photoPath = previousPhotoEntry?.photoForAngle(previewAngle).orEmpty(),
                    modifier = Modifier.weight(1f)
                )
                OverviewPhotoTile(
                    label = "Latest Photo",
                    dateLabel = latestPhotoEntry?.dateKey ?: "Not recorded",
                    photoPath = latestPhotoEntry?.photoForAngle(previewAngle).orEmpty(),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onOpenPhotoJournal,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("overview_upload_photo_button")
            ) {
                Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Upload or Compare Photos", style = MaterialTheme.typography.labelMedium)
            }
        }

        // Hair-Care Routine Completion Card
        HudSystemWindow(
            title = "Hair-Care Routine Completion",
            accentColor = SecondaryAccent
        ) {
            if (treatments.isEmpty()) {
                Text(
                    text = "No dermatologist-recommended treatments added yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (completedTodayCount == treatments.size) SuccessGreen else PrimaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Today: $completedTodayCount / ${treatments.size} completed",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryText
                        )
                    }
                    Text(
                        text = "$weeklyAdherencePercent% (7d)",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrimaryAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { routineProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = PrimaryAccent,
                    trackColor = SubtleSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenCareRoutine,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_open_routine_button")
                ) {
                    Icon(Icons.Filled.LocalHospital, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Care Routine", style = MaterialTheme.typography.labelMedium, color = PrimaryText, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenHairAi,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_open_hair_ai_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hair AI", style = MaterialTheme.typography.labelMedium, color = PrimaryText, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun OverviewPhotoTile(
    label: String,
    dateLabel: String,
    photoPath: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryText
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SoftLavenderSurface.copy(alpha = 0.45f))
                .border(1.dp, CardBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (photoPath.isNotBlank()) {
                val model: Any = if (photoPath.startsWith("content://")) Uri.parse(photoPath) else File(photoPath)
                AsyncImage(
                    model = model,
                    contentDescription = "$label ($dateLabel)",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        tint = SecondaryText,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "No photo",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText
                    )
                }
            }
        }
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.labelSmall,
            color = SecondaryText
        )
    }
}

@Composable
private fun ClinicalAdvisoryBannerCard(advisory: ClinicalSafetyAdvisory) {
    val color = if (advisory.severity == ClinicalAdvisorySeverity.URGENT_MEDICAL_FOLLOWUP) {
        ErrorRose
    } else {
        WarningAmber
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clinical_safety_advisory_banner")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = "Medical follow-up notice",
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = advisory.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = color
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = advisory.message,
                style = MaterialTheme.typography.bodySmall,
                color = PrimaryText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = advisory.recommendedAction,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = color
            )
        }
    }
}

/**
 * Loads up to 2 chronological compressed local hair photographs (earlier first, newest last)
 * when the user asks Hair Health Assistant to compare their progress photos.
 */
private fun loadHairComparisonBitmapsForQuery(
    query: String,
    journalEntries: List<HairJournalEntry>
): List<Bitmap> {
    val lower = query.lowercase()
    val asksPhotoComparison = lower.contains("compare") ||
        lower.contains("photo") ||
        lower.contains("picture") ||
        lower.contains("crown") ||
        lower.contains("hairline") ||
        lower.contains("top")
    if (!asksPhotoComparison || journalEntries.isEmpty()) return emptyList()

    val preferredAngles = when {
        lower.contains("crown") -> listOf(HairPhotoAngle.CROWN, HairPhotoAngle.TOP_OF_HEAD, HairPhotoAngle.FRONTAL)
        lower.contains("hairline") || lower.contains("front") -> listOf(HairPhotoAngle.FRONTAL, HairPhotoAngle.TOP_OF_HEAD, HairPhotoAngle.CROWN)
        lower.contains("top") -> listOf(HairPhotoAngle.TOP_OF_HEAD, HairPhotoAngle.CROWN, HairPhotoAngle.FRONTAL)
        else -> listOf(HairPhotoAngle.CROWN, HairPhotoAngle.FRONTAL, HairPhotoAngle.TOP_OF_HEAD)
    }

    val sortedNewestFirst = journalEntries.sortedByDescending { it.dateKey }
    for (angle in preferredAngles) {
        val matchingPaths = sortedNewestFirst.mapNotNull { entry ->
            val path = entry.photoForAngle(angle)
            if (path.isNotBlank() && File(path).exists()) path else null
        }
        if (matchingPaths.isNotEmpty()) {
            // Take newest and earliest/previous photo, ordered chronologically (earlier first, newest last)
            val chosenPaths = if (matchingPaths.size >= 2) {
                listOf(matchingPaths.last(), matchingPaths.first())
            } else {
                listOf(matchingPaths.first())
            }
            val bitmaps = chosenPaths.mapNotNull { path ->
                try {
                    val decoded = BitmapFactory.decodeFile(path) ?: return@mapNotNull null
                    HairPhotoStorage.downscaleBitmap(decoded, maxDimensionPx = 768)
                } catch (_: Exception) {
                    null
                }
            }
            if (bitmaps.isNotEmpty()) return bitmaps
        }
    }
    return emptyList()
}


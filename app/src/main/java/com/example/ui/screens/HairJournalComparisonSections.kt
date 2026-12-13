package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import com.example.ui.icons.AddAPhoto
import com.example.ui.icons.GridOn
import com.example.ui.icons.PhotoLibrary
import com.example.ui.icons.RestartAlt
import com.example.ui.icons.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.HairPhotoStorage
import com.example.domain.HairJournalEntry
import com.example.domain.HairPhotoAngle
import com.example.domain.ScalpSeverityLevel
import com.example.domain.SheddingObservationLevel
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
import kotlin.math.roundToInt

/**
 * Clean Hair Photo Journal:
 * - Upload & organize Front hairline, Crown, and Top-view photos via Android Photo Picker
 * - Chronological timeline of saved entries
 * - Zero fake/sample photo generators and zero RPG/XP labels
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HairJournalSection(
    todayDateKey: String,
    journalEntries: List<HairJournalEntry>,
    onSaveEntry: (HairJournalEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onSelectForComparison: (HairJournalEntry) -> Unit
) {
    var editingEntry by remember { mutableStateOf<HairJournalEntry?>(null) }
    var showEntryModal by remember { mutableStateOf(false) }

    HudSystemWindow(
        title = "Hair Photo Journal",
        accentColor = PrimaryAccent
    ) {
        Text(
            text = "Upload Front hairline, Crown, and Top-view photos from your gallery to maintain a consistent visual timeline.",
            style = MaterialTheme.typography.bodySmall,
            color = SecondaryText
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Consistency guide tip
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SoftLavenderSurface.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = PrimaryAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "For consistent comparisons, take photos in the same room lighting, same camera distance, and with dry hair parted the same way.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PrimaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                editingEntry = HairJournalEntry(dateKey = todayDateKey)
                showEntryModal = true
            },
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryAccent,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_hair_journal_entry_button")
        ) {
            Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Photo Journal Entry", style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (journalEntries.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SubtleSurface.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "No photo entries yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryText
                    )
                    Text(
                        text = "Add your first Front hairline, Crown, or Top-view photo to start your chronological timeline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                journalEntries.forEach { entry ->
                    HairJournalEntryCard(
                        entry = entry,
                        onEdit = {
                            editingEntry = entry
                            showEntryModal = true
                        },
                        onDelete = { onDeleteEntry(entry.id) },
                        onSelectForComparison = { onSelectForComparison(entry) }
                    )
                }
            }
        }
    }

    if (showEntryModal) {
        val initial = editingEntry ?: HairJournalEntry(dateKey = todayDateKey)
        HairJournalEntryDialog(
            initialEntry = initial,
            onDismiss = { showEntryModal = false },
            onConfirm = { updated ->
                onSaveEntry(updated)
                showEntryModal = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HairJournalEntryCard(
    entry: HairJournalEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSelectForComparison: () -> Unit
) {
    val shedding = entry.sheddingEnum()
    val shedColor = when (shedding) {
        SheddingObservationLevel.NORMAL_LOW -> SuccessGreen
        SheddingObservationLevel.MODERATE -> PrimaryAccent
        SheddingObservationLevel.ELEVATED -> WarningAmber
        SheddingObservationLevel.SEVERE_PERSISTENT -> ErrorRose
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SecondaryBackground,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hair_journal_card_${entry.dateKey}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.dateKey,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText
                    )
                    Text(
                        text = "${entry.uploadedPhotoCount}/3 angles • Shedding: ${shedding.label.substringBefore("(").trim()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText
                    )
                }
                Row {
                    TextButton(onClick = onSelectForComparison) {
                        Text("Compare", style = MaterialTheme.typography.labelSmall, color = PrimaryAccent)
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("edit_journal_${entry.dateKey}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit entry",
                            tint = PrimaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("delete_journal_${entry.dateKey}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete entry",
                            tint = ErrorRose,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HairPhotoAngle.entries.forEach { angle ->
                    AnglePhotoThumbnailBox(
                        angle = angle,
                        photoPath = entry.photoForAngle(angle),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SmallBadgeChip(
                    text = "Shedding: ${shedding.label.substringBefore("(").trim()}",
                    color = shedColor
                )
                if (entry.dandruffEnum() != ScalpSeverityLevel.NONE) {
                    SmallBadgeChip(text = "Dandruff: ${entry.dandruffEnum().label}", color = WarningAmber)
                }
                if (entry.itchingEnum() != ScalpSeverityLevel.NONE) {
                    SmallBadgeChip(text = "Itching: ${entry.itchingEnum().label}", color = WarningAmber)
                }
            }

            if (entry.generalNotes.isNotBlank() || entry.scalpNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                val combinedNotes = listOf(entry.scalpNotes, entry.generalNotes)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                Text(
                    text = combinedNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
            }
        }
    }
}

@Composable
private fun AnglePhotoThumbnailBox(
    angle: HairPhotoAngle,
    photoPath: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(SoftLavenderSurface.copy(alpha = 0.4f))
                .border(1.dp, CardBorder, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (photoPath.isNotBlank()) {
                val model: Any = if (photoPath.startsWith("content://")) Uri.parse(photoPath) else File(photoPath)
                AsyncImage(
                    model = model,
                    contentDescription = "${angle.label} photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = "No photo",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = angle.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = SecondaryText
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HairJournalEntryDialog(
    initialEntry: HairJournalEntry,
    onDismiss: () -> Unit,
    onConfirm: (HairJournalEntry) -> Unit
) {
    val context = LocalContext.current
    var dateKey by remember(initialEntry) { mutableStateOf(initialEntry.dateKey) }
    var frontalPhotoRef by remember(initialEntry) { mutableStateOf(initialEntry.frontalPhotoRef) }
    var crownPhotoRef by remember(initialEntry) { mutableStateOf(initialEntry.crownPhotoRef) }
    var topPhotoRef by remember(initialEntry) { mutableStateOf(initialEntry.topPhotoRef) }

    var hairlineScore by remember(initialEntry) { mutableIntStateOf(initialEntry.hairlineVisualScore) }
    var crownScore by remember(initialEntry) { mutableIntStateOf(initialEntry.crownVisualScore) }
    var densityScore by remember(initialEntry) { mutableIntStateOf(initialEntry.densityAppearanceScore) }

    var sheddingLevel by remember(initialEntry) { mutableStateOf(initialEntry.sheddingEnum()) }
    var shedCountText by remember(initialEntry) { mutableStateOf(initialEntry.estimatedShedCount.toString()) }
    var dandruffLevel by remember(initialEntry) { mutableStateOf(initialEntry.dandruffEnum()) }
    var itchingLevel by remember(initialEntry) { mutableStateOf(initialEntry.itchingEnum()) }
    var scalpNotes by remember(initialEntry) { mutableStateOf(initialEntry.scalpNotes) }
    var generalNotes by remember(initialEntry) { mutableStateOf(initialEntry.generalNotes) }

    val frontalPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            HairPhotoStorage.persistFromUri(context, uri, "frontal")?.let { frontalPhotoRef = it }
        }
    }
    val crownPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            HairPhotoStorage.persistFromUri(context, uri, "crown")?.let { crownPhotoRef = it }
        }
    }
    val topPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            HairPhotoStorage.persistFromUri(context, uri, "top")?.let { topPhotoRef = it }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialEntry.id.isBlank()) "Add Hair Photo Entry" else "Edit Hair Photo Entry",
                style = MaterialTheme.typography.titleLarge,
                color = PrimaryText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_date_input")
                )

                Text(
                    text = "Progress Photos (Front hairline, Crown, Top view)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )

                PhotoUploadRow(
                    angleLabel = "Front hairline",
                    angleTag = "frontal",
                    currentPath = frontalPhotoRef,
                    onPickPhoto = {
                        frontalPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onClear = { frontalPhotoRef = "" }
                )

                PhotoUploadRow(
                    angleLabel = "Crown",
                    angleTag = "crown",
                    currentPath = crownPhotoRef,
                    onPickPhoto = {
                        crownPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onClear = { crownPhotoRef = "" }
                )

                PhotoUploadRow(
                    angleLabel = "Top view",
                    angleTag = "top_of_head",
                    currentPath = topPhotoRef,
                    onPickPhoto = {
                        topPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onClear = { topPhotoRef = "" }
                )

                HorizontalDivider(color = CardBorder)

                Text(
                    text = "Shedding & Scalp Observations",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SheddingObservationLevel.entries.forEach { level ->
                        FilterChip(
                            selected = sheddingLevel == level,
                            onClick = { sheddingLevel = level },
                            label = { Text(level.label.substringBefore("(").trim(), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("shedding_chip_${level.name.lowercase()}")
                        )
                    }
                }

                if (sheddingLevel.triggersMedicalFollowUp) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ErrorRose.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, ErrorRose.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = ErrorRose, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Persistent or elevated shedding should be evaluated by a dermatologist rather than assumed harmless.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorRose
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = shedCountText,
                    onValueChange = { shedCountText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Estimated daily shed count (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_shed_count_input")
                )

                Text("Dandruff", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScalpSeverityLevel.entries.forEach { level ->
                        FilterChip(
                            selected = dandruffLevel == level,
                            onClick = { dandruffLevel = level },
                            label = { Text(level.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text("Scalp Itching", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScalpSeverityLevel.entries.forEach { level ->
                        FilterChip(
                            selected = itchingLevel == level,
                            onClick = { itchingLevel = level },
                            label = { Text(level.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = generalNotes,
                    onValueChange = { generalNotes = it.take(800) },
                    label = { Text("Notes (lighting, haircut, observations)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_general_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeShedCount = shedCountText.toIntOrNull()?.coerceIn(0, 1000) ?: 50
                    onConfirm(
                        initialEntry.copy(
                            dateKey = dateKey.trim().ifEmpty { "2026-12-08" },
                            frontalPhotoRef = frontalPhotoRef,
                            crownPhotoRef = crownPhotoRef,
                            topPhotoRef = topPhotoRef,
                            hairlineVisualScore = hairlineScore,
                            crownVisualScore = crownScore,
                            densityAppearanceScore = densityScore,
                            sheddingLevel = sheddingLevel.name,
                            estimatedShedCount = safeShedCount,
                            dandruffLevel = dandruffLevel.name,
                            itchingLevel = itchingLevel.name,
                            scalpNotes = scalpNotes,
                            generalNotes = generalNotes
                        )
                    )
                },
                modifier = Modifier.testTag("save_hair_journal_confirm_button")
            ) {
                Text("Save Entry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PhotoUploadRow(
    angleLabel: String,
    angleTag: String,
    currentPath: String,
    onPickPhoto: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SubtleSurface.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = angleLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = PrimaryText
                )
                Text(
                    text = if (currentPath.isNotBlank()) "Photo attached" else "No photo selected",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (currentPath.isNotBlank()) SuccessGreen else SecondaryText
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (currentPath.isNotBlank()) {
                    TextButton(onClick = onClear) {
                        Text("Remove", style = MaterialTheme.typography.labelSmall, color = ErrorRose)
                    }
                }
                OutlinedButton(
                    onClick = onPickPhoto,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.testTag("pick_photo_$angleTag")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Choose", style = MaterialTheme.typography.labelSmall, color = PrimaryText)
                }
            }
        }
    }
}

/**
 * Clean Side-by-Side Photo Comparison with consistent synchronized framing & zoom.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HairPhotoComparisonSection(
    journalEntries: List<HairJournalEntry>,
    selectedAngle: HairPhotoAngle,
    leftEntryId: String?,
    rightEntryId: String?,
    zoomScale: Float,
    verticalCropBias: Float,
    showAlignmentGrid: Boolean,
    onSelectAngle: (HairPhotoAngle) -> Unit,
    onSelectLeftEntry: (String?) -> Unit,
    onSelectRightEntry: (String?) -> Unit,
    onZoomScaleChange: (Float) -> Unit,
    onVerticalCropBiasChange: (Float) -> Unit,
    onToggleAlignmentGrid: (Boolean) -> Unit,
    onResetCropAndZoom: () -> Unit
) {
    val chronological = remember(journalEntries) { journalEntries.sortedBy { it.dateKey } }
    val leftEntry = chronological.firstOrNull { it.id == leftEntryId } ?: chronological.firstOrNull()
    val rightEntry = chronological.firstOrNull { it.id == rightEntryId } ?: chronological.lastOrNull()

    HudSystemWindow(
        title = "Side-by-Side Photo Comparison",
        accentColor = SecondaryAccent
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SoftLavenderSurface.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("photo_comparison_scientific_boundary")
        ) {
            Text(
                text = "Photos track personal visual appearance only. They cannot measure microscopic follicle density, diagnose hair loss, or guarantee regrowth.",
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText,
                modifier = Modifier.padding(10.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HairPhotoAngle.entries.forEach { angle ->
                FilterChip(
                    selected = selectedAngle == angle,
                    onClick = { onSelectAngle(angle) },
                    label = { Text(angle.shortLabel, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("compare_angle_${angle.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (chronological.size < 2) {
            Text(
                text = "Upload photos on at least two different dates to compare earlier vs. latest views side by side.",
                style = MaterialTheme.typography.bodySmall,
                color = SecondaryText
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Earlier", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        chronological.forEach { entry ->
                            FilterChip(
                                selected = leftEntry?.id == entry.id,
                                onClick = { onSelectLeftEntry(entry.id) },
                                label = { Text(entry.dateKey.takeLast(5), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Latest", style = MaterialTheme.typography.labelSmall, color = SecondaryText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        chronological.forEach { entry ->
                            FilterChip(
                                selected = rightEntry?.id == entry.id,
                                onClick = { onSelectRightEntry(entry.id) },
                                label = { Text(entry.dateKey.takeLast(5), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ComparisonPhotoViewport(
                    title = leftEntry?.dateKey ?: "Earlier",
                    angle = selectedAngle,
                    photoPath = leftEntry?.photoForAngle(selectedAngle).orEmpty(),
                    zoomScale = zoomScale,
                    verticalCropBias = verticalCropBias,
                    showAlignmentGrid = showAlignmentGrid,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comparison_left_viewport")
                )
                ComparisonPhotoViewport(
                    title = rightEntry?.dateKey ?: "Latest",
                    angle = selectedAngle,
                    photoPath = rightEntry?.photoForAngle(selectedAngle).orEmpty(),
                    zoomScale = zoomScale,
                    verticalCropBias = verticalCropBias,
                    showAlignmentGrid = showAlignmentGrid,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comparison_right_viewport")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Zoom: ${(zoomScale * 10f).roundToInt() / 10f}x",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
                TextButton(
                    onClick = onResetCropAndZoom,
                    modifier = Modifier.testTag("reset_crop_zoom_button")
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", style = MaterialTheme.typography.labelSmall)
                }
            }
            Slider(
                value = zoomScale,
                onValueChange = onZoomScaleChange,
                valueRange = 1.0f..3.0f,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Vertical Alignment: ${verticalCropBias.roundToInt()} px",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
            Slider(
                value = verticalCropBias,
                onValueChange = onVerticalCropBiasChange,
                valueRange = -120f..120f,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.GridOn, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Alignment Grid", style = MaterialTheme.typography.bodySmall, color = PrimaryText)
                }
                Switch(
                    checked = showAlignmentGrid,
                    onCheckedChange = onToggleAlignmentGrid
                )
            }
        }
    }
}

@Composable
private fun ComparisonPhotoViewport(
    title: String,
    angle: HairPhotoAngle,
    photoPath: String,
    zoomScale: Float,
    verticalCropBias: Float,
    showAlignmentGrid: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryText
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SoftLavenderSurface.copy(alpha = 0.45f))
                .border(1.dp, CardBorder, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (photoPath.isNotBlank()) {
                val model: Any = if (photoPath.startsWith("content://")) Uri.parse(photoPath) else File(photoPath)
                AsyncImage(
                    model = model,
                    contentDescription = "${angle.label} on $title",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationY = verticalCropBias
                        }
                )
            } else {
                Text(
                    text = "No ${angle.shortLabel} photo",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
            }

            if (showAlignmentGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridColor = Color.White.copy(alpha = 0.45f)
                    val thirdW = size.width / 3f
                    val thirdH = size.height / 3f
                    drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth = 1.dp.toPx())
                    drawLine(gridColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokeWidth = 1.dp.toPx())
                    drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth = 1.dp.toPx())
                    drawLine(gridColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokeWidth = 1.dp.toPx())
                }
            }
        }
    }
}

@Composable
internal fun SmallBadgeChip(
    text: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import com.example.ui.theme.SystemCyan
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HairJournalSection(
    todayDateKey: String,
    journalEntries: List<HairJournalEntry>,
    onSaveEntry: (HairJournalEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onOpenComparisonForEntry: (HairJournalEntry) -> Unit
) {
    var editingEntry by remember { mutableStateOf<HairJournalEntry?>(null) }
    var showEntryModal by remember { mutableStateOf(false) }

    HudSystemWindow(
        title = "Hair Progress Journal • Photographs & Scalp Observations",
        accentColor = SubtleViolet
    ) {
        Text(
            text = "Record frontal, crown, and top-of-head progress photographs using the zero-permission Android Photo Picker along with shedding, dandruff, and itching observations.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                editingEntry = HairJournalEntry(dateKey = todayDateKey)
                showEntryModal = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_hair_journal_entry_button")
        ) {
            Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("NEW HAIR JOURNAL ENTRY (+25 XP)")
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (journalEntries.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "No Hair Journal entries logged yet.",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap 'NEW HAIR JOURNAL ENTRY' above to upload frontal, crown, and top-of-head photographs or generate reference photos to test side-by-side comparison.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                journalEntries.forEach { entry ->
                    HairJournalEntryCard(
                        entry = entry,
                        onEdit = {
                            editingEntry = entry
                            showEntryModal = true
                        },
                        onDelete = { onDeleteEntry(entry.id) },
                        onCompare = { onOpenComparisonForEntry(entry) }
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
    onCompare: () -> Unit
) {
    val shedding = entry.sheddingEnum()
    val shedColor = when (shedding) {
        SheddingObservationLevel.NORMAL_LOW -> EmeraldVitality
        SheddingObservationLevel.MODERATE -> ElectricBlue
        SheddingObservationLevel.ELEVATED -> AmberAlert
        SheddingObservationLevel.SEVERE_PERSISTENT -> MaterialTheme.colorScheme.error
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, shedColor.copy(alpha = 0.45f)),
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
                        text = "JOURNAL DATE: ${entry.dateKey}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Visual Appearance Self-Ratings • Hairline ${entry.hairlineVisualScore}/5 • Crown ${entry.crownVisualScore}/5 • Density Appearance ${entry.densityAppearanceScore}/5",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(
                        onClick = onCompare,
                        modifier = Modifier.testTag("compare_journal_${entry.dateKey}")
                    ) {
                        Icon(
                            Icons.Filled.Compare,
                            contentDescription = "Compare photos",
                            tint = SystemCyan
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_journal_${entry.dateKey}")
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Edit journal entry",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_journal_${entry.dateKey}")
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "Delete journal entry",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3 Angle Photo Thumbnails Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HairPhotoAngle.entries.forEach { angle ->
                    val path = entry.photoForAngle(angle)
                    AnglePhotoThumbnailBox(
                        angle = angle,
                        photoPath = path,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallBadgeChip(
                    text = "Shedding: ${shedding.label} (~${entry.estimatedShedCount} strands)",
                    color = shedColor
                )
                SmallBadgeChip(
                    text = "Dandruff: ${entry.dandruffEnum().label}",
                    color = if (entry.dandruffEnum() == ScalpSeverityLevel.NONE) EmeraldVitality else AmberAlert
                )
                SmallBadgeChip(
                    text = "Itching: ${entry.itchingEnum().label}",
                    color = if (entry.itchingEnum() == ScalpSeverityLevel.NONE) EmeraldVitality else AmberAlert
                )
            }

            if (entry.scalpNotes.isNotBlank() || entry.generalNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                if (entry.scalpNotes.isNotBlank()) {
                    Text(
                        text = "Scalp Note: ${entry.scalpNotes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (entry.generalNotes.isNotBlank()) {
                    Text(
                        text = "Progress Note: ${entry.generalNotes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                .height(86.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    1.dp,
                    if (photoPath.isNotBlank()) SystemCyan.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(8.dp)
                ),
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
                    text = "No ${angle.shortLabel}\nPhoto",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = angle.shortLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                text = if (initialEntry.id.isBlank()) "NEW HAIR JOURNAL ENTRY" else "EDIT HAIR JOURNAL ENTRY",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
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
                    label = { Text("Entry Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_date_input")
                )

                Text(
                    text = "1. UPLOAD PROGRESS PHOTOGRAPHS (FRONTAL, CROWN, TOP-OF-HEAD)",
                    style = MaterialTheme.typography.labelMedium,
                    color = SystemCyan
                )
                Text(
                    text = "Uses zero-permission Android Photo Picker or generates a standardized reference angle photo for emulator testing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Frontal photo upload row
                PhotoUploadRow(
                    angle = HairPhotoAngle.FRONTAL,
                    currentPath = frontalPhotoRef,
                    onPickPhoto = {
                        frontalPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onGenerateSamplePhoto = {
                        HairPhotoStorage.createReferenceAnglePhoto(
                            context = context,
                            angleCode = "FRONTAL",
                            dateKey = dateKey.ifBlank { "2026-12-08" },
                            progressionStage = hairlineScore
                        )?.let { frontalPhotoRef = it }
                    },
                    onClear = { frontalPhotoRef = "" }
                )

                // Crown photo upload row
                PhotoUploadRow(
                    angle = HairPhotoAngle.CROWN,
                    currentPath = crownPhotoRef,
                    onPickPhoto = {
                        crownPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onGenerateSamplePhoto = {
                        HairPhotoStorage.createReferenceAnglePhoto(
                            context = context,
                            angleCode = "CROWN",
                            dateKey = dateKey.ifBlank { "2026-12-08" },
                            progressionStage = crownScore
                        )?.let { crownPhotoRef = it }
                    },
                    onClear = { crownPhotoRef = "" }
                )

                // Top-of-head photo upload row
                PhotoUploadRow(
                    angle = HairPhotoAngle.TOP_OF_HEAD,
                    currentPath = topPhotoRef,
                    onPickPhoto = {
                        topPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onGenerateSamplePhoto = {
                        HairPhotoStorage.createReferenceAnglePhoto(
                            context = context,
                            angleCode = "TOP_OF_HEAD",
                            dateKey = dateKey.ifBlank { "2026-12-08" },
                            progressionStage = densityScore
                        )?.let { topPhotoRef = it }
                    },
                    onClear = { topPhotoRef = "" }
                )

                HorizontalDivider()

                Text(
                    text = "2. VISUAL APPEARANCE SELF-OBSERVATION (1 = Baseline Concern, 5 = Strong Visual Coverage)",
                    style = MaterialTheme.typography.labelMedium,
                    color = SubtleViolet
                )
                VisualScoreSelectorRow(
                    label = "Hairline Appearance",
                    score = hairlineScore,
                    onScoreChange = { hairlineScore = it }
                )
                VisualScoreSelectorRow(
                    label = "Crown Appearance",
                    score = crownScore,
                    onScoreChange = { crownScore = it }
                )
                VisualScoreSelectorRow(
                    label = "Overall Density Appearance (Visual Only)",
                    score = densityScore,
                    onScoreChange = { densityScore = it }
                )

                HorizontalDivider()

                Text(
                    text = "3. DAILY SHEDDING OBSERVATIONS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SheddingObservationLevel.entries.forEach { level ->
                        FilterChip(
                            selected = sheddingLevel == level,
                            onClick = { sheddingLevel = level },
                            label = { Text(level.label) },
                            modifier = Modifier.testTag("shedding_chip_${level.name.lowercase()}")
                        )
                    }
                }
                if (sheddingLevel.triggersMedicalFollowUp) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.WarningAmber,
                                contentDescription = "Clinical follow-up warning",
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Clinical Safety Warning: Do not assume increased or severe shedding is harmless initial shedding. Consult your dermatologist for persistent or heavy shedding.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = shedCountText,
                    onValueChange = { shedCountText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Estimated Daily Shed Count (strands observed)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_shed_count_input")
                )

                HorizontalDivider()

                Text(
                    text = "4. SCALP CONDITION (DANDRUFF & ITCHING)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Dandruff / Flaking Severity:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScalpSeverityLevel.entries.forEach { level ->
                        FilterChip(
                            selected = dandruffLevel == level,
                            onClick = { dandruffLevel = level },
                            label = { Text(level.label) },
                            modifier = Modifier.testTag("dandruff_chip_${level.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = "Scalp Itching / Irritation Severity:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScalpSeverityLevel.entries.forEach { level ->
                        FilterChip(
                            selected = itchingLevel == level,
                            onClick = { itchingLevel = level },
                            label = { Text(level.label) },
                            modifier = Modifier.testTag("itching_chip_${level.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = scalpNotes,
                    onValueChange = { scalpNotes = it.take(400) },
                    label = { Text("Scalp Condition Notes (optional)") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("journal_scalp_notes_input")
                )

                OutlinedTextField(
                    value = generalNotes,
                    onValueChange = { generalNotes = it.take(800) },
                    label = { Text("General Hair Journal Notes (optional)") },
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
                Text("SAVE JOURNAL ENTRY")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL")
            }
        }
    )
}

@Composable
private fun PhotoUploadRow(
    angle: HairPhotoAngle,
    currentPath: String,
    onPickPhoto: () -> Unit,
    onGenerateSamplePhoto: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = angle.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (currentPath.isNotBlank()) {
                    TextButton(onClick = onClear) {
                        Text("Clear", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onPickPhoto,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pick_photo_${angle.name.lowercase()}")
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Photo Picker")
                }
                OutlinedButton(
                    onClick = onGenerateSamplePhoto,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sample_photo_${angle.name.lowercase()}")
                ) {
                    Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ref Photo")
                }
            }
            if (currentPath.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Saved: ${currentPath.substringAfterLast("/")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldVitality
                )
            }
        }
    }
}

@Composable
private fun VisualScoreSelectorRow(
    label: String,
    score: Int,
    onScoreChange: (Int) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$score / 5",
                style = MaterialTheme.typography.labelMedium,
                color = SystemCyan
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..5).forEach { value ->
                FilterChip(
                    selected = score == value,
                    onClick = { onScoreChange(value) },
                    label = { Text("$value") }
                )
            }
        }
    }
}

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
        title = "Side-by-Side Photograph Comparison & Chronological Progress",
        accentColor = SystemCyan
    ) {
        // Mandatory Scientific Boundary Notice
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SubtleViolet.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, SubtleViolet.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("photo_comparison_scientific_boundary")
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "SCIENTIFIC & CLINICAL BOUNDARY",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SubtleViolet
                )
                Text(
                    text = "Photographs and visual ratings are for personal chronological appearance tracking only. This system never claims to measure actual microscopic follicle density (hairs/cm²) or diagnose pattern baldness or alopecia from photographs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Angle selector chips
        Text(
            text = "SELECT PHOTOGRAPH ANGLE:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HairPhotoAngle.entries.forEach { angle ->
                FilterChip(
                    selected = selectedAngle == angle,
                    onClick = { onSelectAngle(angle) },
                    label = { Text(angle.label) },
                    modifier = Modifier.testTag("compare_angle_${angle.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (chronological.isEmpty()) {
            Text(
                text = "Log at least one Hair Journal entry with photographs to use side-by-side comparison and crop/zoom controls.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            // Date selectors for Left (Earlier / Baseline) and Right (Later / Follow-up)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LEFT (BASELINE / EARLIER DATE)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SystemCyan
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        chronological.forEach { entry ->
                            FilterChip(
                                selected = leftEntry?.id == entry.id,
                                onClick = { onSelectLeftEntry(entry.id) },
                                label = { Text(entry.dateKey) },
                                modifier = Modifier.testTag("left_date_chip_${entry.dateKey}")
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RIGHT (LATER / CURRENT DATE)",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldVitality
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        chronological.forEach { entry ->
                            FilterChip(
                                selected = rightEntry?.id == entry.id,
                                onClick = { onSelectRightEntry(entry.id) },
                                label = { Text(entry.dateKey) },
                                modifier = Modifier.testTag("right_date_chip_${entry.dateKey}")
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Side-by-Side Comparison Viewports with Synchronized Crop & Zoom
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ComparisonPhotoViewport(
                    title = "BASELINE: ${leftEntry?.dateKey ?: "N/A"}",
                    angle = selectedAngle,
                    photoPath = leftEntry?.photoForAngle(selectedAngle).orEmpty(),
                    visualScore = when (selectedAngle) {
                        HairPhotoAngle.FRONTAL -> leftEntry?.hairlineVisualScore ?: 0
                        HairPhotoAngle.CROWN -> leftEntry?.crownVisualScore ?: 0
                        HairPhotoAngle.TOP_OF_HEAD -> leftEntry?.densityAppearanceScore ?: 0
                    },
                    zoomScale = zoomScale,
                    verticalCropBias = verticalCropBias,
                    showAlignmentGrid = showAlignmentGrid,
                    accentColor = SystemCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comparison_left_viewport")
                )

                ComparisonPhotoViewport(
                    title = "COMPARISON: ${rightEntry?.dateKey ?: "N/A"}",
                    angle = selectedAngle,
                    photoPath = rightEntry?.photoForAngle(selectedAngle).orEmpty(),
                    visualScore = when (selectedAngle) {
                        HairPhotoAngle.FRONTAL -> rightEntry?.hairlineVisualScore ?: 0
                        HairPhotoAngle.CROWN -> rightEntry?.crownVisualScore ?: 0
                        HairPhotoAngle.TOP_OF_HEAD -> rightEntry?.densityAppearanceScore ?: 0
                    },
                    zoomScale = zoomScale,
                    verticalCropBias = verticalCropBias,
                    showAlignmentGrid = showAlignmentGrid,
                    accentColor = EmeraldVitality,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comparison_right_viewport")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Consistent Crop & Zoom Controls Card
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CONSISTENT CROP & ZOOM CONTROLS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = onResetCropAndZoom,
                            modifier = Modifier.testTag("reset_crop_zoom_button")
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset 1.0x")
                        }
                    }

                    Text(
                        text = "Synchronized Zoom: ${(zoomScale * 10f).roundToInt() / 10f}x",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = zoomScale,
                        onValueChange = onZoomScaleChange,
                        valueRange = 1.0f..3.0f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comparison_zoom_slider")
                    )

                    Text(
                        text = "Vertical Crop Framing Alignment: ${verticalCropBias.roundToInt()} px",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = verticalCropBias,
                        onValueChange = onVerticalCropBiasChange,
                        valueRange = -120f..120f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("comparison_crop_bias_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.GridOn,
                                contentDescription = null,
                                tint = SystemCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Consistent Framing Alignment Grid",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = showAlignmentGrid,
                            onCheckedChange = onToggleAlignmentGrid,
                            modifier = Modifier.testTag("comparison_grid_switch")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Chronological Progress Timeline Strip
            Text(
                text = "CHRONOLOGICAL PROGRESS TIMELINE (${chronological.size} DATE RECORD(S))",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                chronological.forEachIndexed { idx, entry ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectRightEntry(entry.id) }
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
                                    text = "#${idx + 1} • ${entry.dateKey} (${entry.uploadedPhotoCount}/3 angles photographed)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Hairline ${entry.hairlineVisualScore}/5 • Crown ${entry.crownVisualScore}/5 • Visual Density ${entry.densityAppearanceScore}/5 • Shedding: ${entry.sheddingEnum().label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun ComparisonPhotoViewport(
    title: String,
    angle: HairPhotoAngle,
    photoPath: String,
    visualScore: Int,
    zoomScale: Float,
    verticalCropBias: Float,
    showAlignmentGrid: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.5.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (photoPath.isNotBlank()) {
                val model: Any = if (photoPath.startsWith("content://")) Uri.parse(photoPath) else File(photoPath)
                AsyncImage(
                    model = model,
                    contentDescription = "$title ${angle.label} comparison photo",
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
                    text = "No ${angle.shortLabel} photo\non this date",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (showAlignmentGrid) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridColor = SystemCyan.copy(alpha = 0.35f)
                    val thirdW = size.width / 3f
                    val thirdH = size.height / 3f
                    for (i in 1..2) {
                        drawLine(
                            color = gridColor,
                            start = Offset(thirdW * i, 0f),
                            end = Offset(thirdW * i, size.height),
                            strokeWidth = 1.5f
                        )
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, thirdH * i),
                            end = Offset(size.width, thirdH * i),
                            strokeWidth = 1.5f
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "${angle.shortLabel} Visual Rating: $visualScore / 5",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun SmallBadgeChip(
    text: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

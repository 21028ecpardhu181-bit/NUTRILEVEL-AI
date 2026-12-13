package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import com.example.ui.icons.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FoodCompositionCatalog
import com.example.domain.ConfidenceTier
import com.example.domain.FoodCatalogItem
import com.example.domain.FoodScanDraft
import com.example.domain.FullHealthProfile
import com.example.domain.MealSlot
import com.example.domain.NutrientEngine
import com.example.domain.PreparationMethod
import com.example.domain.ScannerMode
import com.example.ui.components.HudSystemWindow
import com.example.ui.components.NutrientTargetChip
import com.example.ui.theme.AmberAlert
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.PrimaryAccent
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryAccent
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftLavenderSurface
import com.example.ui.theme.SubtleSurface
import com.example.ui.theme.SubtleViolet
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScannerResultConfirmationView(
    draft: FoodScanDraft,
    fullProfile: FullHealthProfile,
    customCatalog: List<FoodCatalogItem>,
    capturedBitmap: Bitmap? = null,
    onUpdateDishName: (String) -> Unit,
    onUpdateMealSlot: (MealSlot) -> Unit,
    onUpdatePreparationMethod: (PreparationMethod) -> Unit,
    onUpdateTotalGrams: (Double) -> Unit,
    onUpdateIngredientGrams: (String, Double) -> Unit,
    onRemoveIngredient: (String) -> Unit,
    onAddCatalogIngredient: (FoodCatalogItem, Double) -> Unit,
    onUpdatePackagedCorrection: (String, String, Double, String, String) -> Unit,
    onConfirmAndLog: () -> Unit,
    onAddToMealPlan: (Int, MealSlot) -> Unit = { _, _ -> },
    onScanAnother: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dishNameInput by remember(draft.dishName) { mutableStateOf(draft.dishName) }
    var totalGramsInput by remember(draft.effectiveTotalGrams) {
        mutableStateOf(draft.effectiveTotalGrams.roundToInt().toString())
    }
    var showAddIngredientDialog by remember { mutableStateOf(false) }
    var showBarcodeEditDialog by remember { mutableStateOf(false) }
    var showAddToPlanDialog by remember { mutableStateOf(false) }
    var showQuickPortionDialog by remember { mutableStateOf(false) }

    val confidenceColor = when (draft.confidenceTier) {
        ConfidenceTier.HIGH -> EmeraldVitality
        ConfidenceTier.MEDIUM -> ElectricBlue
        ConfidenceTier.LOW -> AmberAlert
        ConfidenceTier.UNRECOGNIZED -> MaterialTheme.colorScheme.error
    }

    val userAllergies = remember(fullProfile) {
        (fullProfile.lifestyle.allergies + fullProfile.lifestyle.intolerances)
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Estimate Confirmation & Low-Confidence Notice
        if (draft.scanSourceMode == ScannerMode.CAMERA || draft.scanSourceMode == ScannerMode.IMAGE_UPLOAD) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SoftLavenderSurface.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Estimate notice",
                            tint = PrimaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Image nutrition estimates require confirmation before saving. Verify the dish name, serving weight, and preparation method below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryText
                        )
                    }
                }
            }
        }

        if (draft.isLowConfidence || !draft.portionEstimationSupported) {
            item {
                HudSystemWindow(
                    title = if (draft.isLowConfidence) {
                        "Low-Confidence Recognition — Verification Required"
                    } else {
                        "Portion Weight Verification Required"
                    },
                    accentColor = AmberAlert,
                    modifier = Modifier.widthIn(max = 760.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Warning",
                            tint = AmberAlert,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = if (draft.isLowConfidence) {
                                "Identification confidence is ${draft.confidencePercent}%. Please verify or adjust the identified food name, ingredients, and serving weight before logging."
                            } else {
                                "Exact portion weight could not be measured visually from the image alone. Please confirm or edit the serving grams below before logging."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 2. Graphical Nutrition Result Summary (Photo Preview + Calorie Donut + Macro Progress + Distribution)
        item {
            GraphicalScannerSummaryCard(
                draft = draft,
                fullProfile = fullProfile,
                capturedBitmap = capturedBitmap
            )
        }

        // 3. Identified Food Header, Confidence & Meal Slot Selection
        item {
            HudSystemWindow(
                title = "Scanner Result & User Confirmation",
                accentColor = confidenceColor,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = confidenceColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, confidenceColor)
                    ) {
                        Text(
                            text = "${draft.confidencePercent}% • ${draft.confidenceTier.badgeText}",
                            style = MaterialTheme.typography.labelMedium,
                            color = confidenceColor,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("scanner_confidence_badge")
                        )
                    }
                    Text(
                        text = draft.scanSourceMode.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = dishNameInput,
                    onValueChange = {
                        dishNameInput = it
                        onUpdateDishName(it)
                    },
                    label = { Text("Identified Food Name (Editable)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_edit_food_name_input")
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = draft.confidenceNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "LOG TO MEAL SLOT",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = draft.targetMealSlot == slot,
                            onClick = { onUpdateMealSlot(slot) },
                            label = { Text(slot.label) },
                            modifier = Modifier.testTag("scanner_slot_${slot.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 3. Packaged Barcode Details & Allergen Alert (When Barcode Mode)
        if (draft.packagedBarcodeDetails != null) {
            val pkg = draft.packagedBarcodeDetails
            item {
                HudSystemWindow(
                    title = "Open Food Facts Packaged Product (${pkg.format} ${pkg.barcode})",
                    accentColor = ElectricBlue,
                    modifier = Modifier.widthIn(max = 760.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pkg.productName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Brand: ${pkg.brand} • Serving: ${pkg.servingSizeText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (pkg.nutriScoreGrade != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = EmeraldVitality.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, EmeraldVitality)
                            ) {
                                Text(
                                    text = "NUTRI-SCORE ${pkg.nutriScoreGrade}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldVitality,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Ingredients: ${pkg.ingredientsText}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    val matchingUserAllergens = pkg.allergens.filter { alg ->
                        userAllergies.any { u -> alg.lowercase().contains(u) || u.contains(alg.lowercase()) }
                    }
                    val allergenText = if (pkg.allergens.isEmpty()) {
                        "No allergens explicitly tagged on Open Food Facts record (check package label)."
                    } else {
                        "Reported Allergens: ${pkg.allergens.joinToString(", ")}"
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (matchingUserAllergens.isNotEmpty()) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                        } else {
                            AmberAlert.copy(alpha = 0.14f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (matchingUserAllergens.isNotEmpty()) MaterialTheme.colorScheme.error else AmberAlert
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = allergenText,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (matchingUserAllergens.isNotEmpty()) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    AmberAlert
                                }
                            )
                            if (matchingUserAllergens.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "ALERT: Matches your profile allergy/intolerance (${matchingUserAllergens.joinToString(", ")})!",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showBarcodeEditDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("scanner_manual_barcode_correction_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("MANUAL BARCODE LABEL CORRECTION")
                    }
                }
            }
        }

        // 4. Serving Quantity & Preparation Method Customization
        item {
            HudSystemWindow(
                title = "Serving Quantity & Preparation Method",
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = totalGramsInput,
                        onValueChange = { totalGramsInput = it },
                        label = { Text("Total Serving (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scanner_edit_total_grams_input")
                    )
                    Button(
                        onClick = {
                            val parsed = totalGramsInput.toDoubleOrNull()
                            if (parsed != null && parsed > 0.0) {
                                onUpdateTotalGrams(parsed)
                            }
                        },
                        modifier = Modifier.testTag("scanner_apply_total_grams_button"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("Apply Grams", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-25.0 to "-25 g", +25.0 to "+25 g", +50.0 to "+50 g").forEach { (delta, label) ->
                        OutlinedButton(
                            onClick = {
                                val next = (draft.effectiveTotalGrams + delta).coerceAtLeast(10.0)
                                totalGramsInput = next.roundToInt().toString()
                                onUpdateTotalGrams(next)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "PREPARATION METHOD (DETERMINISTIC OIL/FAT ADJUSTMENT)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreparationMethod.entries.forEach { method ->
                        FilterChip(
                            selected = draft.preparationMethod == method,
                            onClick = { onUpdatePreparationMethod(method) },
                            label = { Text(method.label) },
                            modifier = Modifier.testTag("prep_method_${method.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = draft.preparationMethod.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 5. Identified Ingredients List (Edit Quantities, Remove, or Add Ingredients)
        item {
            HudSystemWindow(
                title = "Identified Ingredients (${draft.ingredients.size})",
                accentColor = SubtleViolet,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                draft.ingredients.forEach { ing ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ing.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${ing.sourceLabel} • Confidence ${ing.confidencePercent}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveIngredient(ing.id) },
                                    modifier = Modifier.testTag("remove_scanned_ing_${ing.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Remove ${ing.name}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Quantity: ${ing.estimatedGrams.roundToInt()} g",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateIngredientGrams(
                                                ing.id,
                                                (ing.estimatedGrams - 20.0).coerceAtLeast(5.0)
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("-20g")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateIngredientGrams(ing.id, ing.estimatedGrams + 20.0)
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("+20g")
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showAddIngredientDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_add_ingredient_button"),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    border = BorderStroke(1.dp, SubtleViolet)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Ingredient to Dish", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }

        // 6. Deterministic Macronutrients & Available Micronutrients
        item {
            HudSystemWindow(
                title = "Deterministic Nutrition Breakdown (${draft.effectiveTotalGrams.roundToInt()} g)",
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NutrientTargetChip(
                        label = "Calories",
                        value = "${draft.estimatedCalories} kcal",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    NutrientTargetChip(
                        label = "Protein",
                        value = "${NutrientEngine.formatNumber(draft.estimatedProteinG)} g",
                        accentColor = EmeraldVitality,
                        modifier = Modifier.weight(1f)
                    )
                    NutrientTargetChip(
                        label = "Carbs",
                        value = "${NutrientEngine.formatNumber(draft.estimatedCarbsG)} g",
                        accentColor = ElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NutrientTargetChip(
                        label = "Total Fat",
                        value = "${NutrientEngine.formatNumber(draft.estimatedFatG)} g",
                        accentColor = SubtleViolet,
                        modifier = Modifier.weight(1f)
                    )
                    NutrientTargetChip(
                        label = "Dietary Fibre",
                        value = draft.estimatedFiberG?.let { "${NutrientEngine.formatNumber(it)} g" } ?: "Unavailable",
                        accentColor = EmeraldVitality,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "AVAILABLE MICRONUTRIENTS (${draft.availableMicronutrients.size} REPORTED)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (draft.availableMicronutrients.isEmpty()) {
                    Text(
                        text = "No micronutrient composition data reported for this item — shown under Missing Information below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        draft.availableMicronutrients.forEach { (key, amount) ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "${key.label}: ${NutrientEngine.formatNumber(amount)} ${key.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Missing Information & Unreported Nutrients (Never fabricated as zero)
        item {
            HudSystemWindow(
                title = "Missing Information & Unreported Nutrients",
                accentColor = AmberAlert,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                if (draft.visualMissingInfoNotes.isNotEmpty()) {
                    draft.visualMissingInfoNotes.forEach { note ->
                        Text(
                            text = "• $note",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                val missingList = draft.missingNutrients
                if (missingList.isEmpty()) {
                    Text(
                        text = "Complete 35-nutrient profile verified from ICMR-NIN / USDA laboratory reference tables.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldVitality
                    )
                } else {
                    Text(
                        text = "Unreported Nutrients (${missingList.size} marked as Unavailable rather than 0): " +
                            missingList.joinToString(", ") { "${it.label} (Unavailable)" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 8. Final Confirmation Actions (Add to Food Log, Add to Meal Plan, Edit Portion, Scan Again)
        item {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onConfirmAndLog,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_scanned_food_log_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add to Food Log",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = { showAddToPlanDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scanner_add_to_meal_plan_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryAccent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add to Meal Plan",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showQuickPortionDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scanner_edit_portion_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Portion", style = MaterialTheme.typography.labelMedium, color = PrimaryText, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onScanAnother,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reset_scanner_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = SecondaryText, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan Again", style = MaterialTheme.typography.labelMedium, color = PrimaryText, maxLines = 1)
                    }
                }
            }
        }
    }

    if (showAddIngredientDialog) {
        AddCatalogIngredientDialog(
            catalog = FoodCompositionCatalog.verifiedFoods + customCatalog,
            onDismiss = { showAddIngredientDialog = false },
            onAdd = { selectedFood, grams ->
                onAddCatalogIngredient(selectedFood, grams)
                showAddIngredientDialog = false
            }
        )
    }

    if (showBarcodeEditDialog && draft.packagedBarcodeDetails != null) {
        val pkg = draft.packagedBarcodeDetails
        ManualBarcodeCorrectionDialog(
            initialBarcode = pkg.barcode,
            initialName = pkg.productName,
            initialBrand = pkg.brand,
            initialGrams = pkg.servingGrams,
            initialIngredients = pkg.ingredientsText,
            initialAllergens = pkg.allergens.joinToString(", "),
            onDismiss = { showBarcodeEditDialog = false },
            onSave = { name, brand, grams, ingText, allergensCsv ->
                onUpdatePackagedCorrection(name, brand, grams, ingText, allergensCsv)
                showBarcodeEditDialog = false
            }
        )
    }

    if (showAddToPlanDialog) {
        AddScannedDishToPlanDialog(
            dishName = draft.dishName,
            initialSlot = draft.targetMealSlot,
            onDismiss = { showAddToPlanDialog = false },
            onConfirm = { dayIdx, slot ->
                onAddToMealPlan(dayIdx, slot)
                showAddToPlanDialog = false
            }
        )
    }

    if (showQuickPortionDialog) {
        var modalGrams by remember(draft.effectiveTotalGrams) {
            mutableStateOf(draft.effectiveTotalGrams.roundToInt().toString())
        }
        AlertDialog(
            onDismissRequest = { showQuickPortionDialog = false },
            title = { Text("Edit Portion Weight", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${draft.dishName} — adjust grams to scale all nutrients proportionally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SecondaryText
                    )
                    OutlinedTextField(
                        value = modalGrams,
                        onValueChange = { modalGrams = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Serving Weight (grams)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val g = modalGrams.toDoubleOrNull()?.coerceIn(5.0, 5000.0)
                        if (g != null) {
                            totalGramsInput = g.roundToInt().toString()
                            onUpdateTotalGrams(g)
                        }
                        showQuickPortionDialog = false
                    }
                ) {
                    Text("Apply Portion")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuickPortionDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GraphicalScannerSummaryCard(
    draft: FoodScanDraft,
    fullProfile: FullHealthProfile,
    capturedBitmap: Bitmap?
) {
    val core = fullProfile.core
    val proteinKcal = (draft.estimatedProteinG * 4.0).coerceAtLeast(0.0)
    val carbsKcal = (draft.estimatedCarbsG * 4.0).coerceAtLeast(0.0)
    val fatKcal = (draft.estimatedFatG * 9.0).coerceAtLeast(0.0)
    val macroTotalKcal = (proteinKcal + carbsKcal + fatKcal).coerceAtLeast(1.0)
    val proteinPct = ((proteinKcal / macroTotalKcal) * 100.0).roundToInt()
    val carbsPct = ((carbsKcal / macroTotalKcal) * 100.0).roundToInt()
    val fatPct = (100 - proteinPct - carbsPct).coerceAtLeast(0)

    HudSystemWindow(
        title = "Visual Nutrition Summary",
        accentColor = PrimaryAccent,
        modifier = Modifier
            .widthIn(max = 760.dp)
            .testTag("scanner_graphical_nutrition_card")
    ) {
        if (capturedBitmap != null &&
            (draft.scanSourceMode == ScannerMode.CAMERA || draft.scanSourceMode == ScannerMode.IMAGE_UPLOAD)
        ) {
            Image(
                bitmap = capturedBitmap.asImageBitmap(),
                contentDescription = "Scanned food preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Calorie Breakdown Donut Chart + Macro Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(106.dp)) {
                    val strokeWidth = 14.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = SubtleSurface,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    val pSweep = (proteinKcal / macroTotalKcal * 360.0).toFloat()
                    val cSweep = (carbsKcal / macroTotalKcal * 360.0).toFloat()
                    val fSweep = (360f - pSweep - cSweep).coerceAtLeast(0f)

                    var startAngle = -90f
                    if (pSweep > 0.5f) {
                        drawArc(
                            color = SuccessGreen,
                            startAngle = startAngle,
                            sweepAngle = pSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        startAngle += pSweep
                    }
                    if (cSweep > 0.5f) {
                        drawArc(
                            color = PrimaryAccent,
                            startAngle = startAngle,
                            sweepAngle = cSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        startAngle += cSweep
                    }
                    if (fSweep > 0.5f) {
                        drawArc(
                            color = WarningAmber,
                            startAngle = startAngle,
                            sweepAngle = fSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${draft.estimatedCalories}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryText
                    )
                    Text(
                        text = "kcal",
                        style = MaterialTheme.typography.labelSmall,
                        color = SecondaryText
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = draft.dishName.ifBlank { "Scanned Dish" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryText
                )
                Text(
                    text = "Calorie breakdown (${draft.effectiveTotalGrams.roundToInt()} g est.)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SecondaryText
                )
                MacroLegendDotRow(
                    label = "Protein",
                    grams = "${NutrientEngine.formatNumber(draft.estimatedProteinG)} g",
                    pct = "$proteinPct%",
                    color = SuccessGreen
                )
                MacroLegendDotRow(
                    label = "Carbs",
                    grams = "${NutrientEngine.formatNumber(draft.estimatedCarbsG)} g",
                    pct = "$carbsPct%",
                    color = PrimaryAccent
                )
                MacroLegendDotRow(
                    label = "Fat",
                    grams = "${NutrientEngine.formatNumber(draft.estimatedFatG)} g",
                    pct = "$fatPct%",
                    color = WarningAmber
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Macronutrient Distribution Stacked Bar
        Text(
            text = "Macronutrient Distribution",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryText
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(SubtleSurface)
        ) {
            if (proteinPct > 0) {
                Box(
                    modifier = Modifier
                        .weight(proteinPct.toFloat())
                        .fillMaxSize()
                        .background(SuccessGreen)
                )
            }
            if (carbsPct > 0) {
                Box(
                    modifier = Modifier
                        .weight(carbsPct.toFloat())
                        .fillMaxSize()
                        .background(PrimaryAccent)
                )
            }
            if (fatPct > 0) {
                Box(
                    modifier = Modifier
                        .weight(fatPct.toFloat())
                        .fillMaxSize()
                        .background(WarningAmber)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = CardBorder)
        Spacer(modifier = Modifier.height(10.dp))

        // Share of User's Daily Targets (Macro Progress Indicators)
        Text(
            text = "Share of Your Daily Targets",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = PrimaryText
        )
        Spacer(modifier = Modifier.height(6.dp))
        ScannerTargetProgressRow(
            label = "Calories",
            amountText = "${draft.estimatedCalories} / ${core.targetCalories} kcal",
            fraction = (draft.estimatedCalories.toFloat() / core.targetCalories.coerceAtLeast(1)).coerceIn(0f, 1f),
            color = PrimaryAccent
        )
        Spacer(modifier = Modifier.height(6.dp))
        ScannerTargetProgressRow(
            label = "Protein",
            amountText = "${NutrientEngine.formatNumber(draft.estimatedProteinG)} / ${core.targetProteinG} g",
            fraction = (draft.estimatedProteinG.toFloat() / core.targetProteinG.coerceAtLeast(1)).coerceIn(0f, 1f),
            color = SuccessGreen
        )
        Spacer(modifier = Modifier.height(6.dp))
        ScannerTargetProgressRow(
            label = "Carbohydrates",
            amountText = "${NutrientEngine.formatNumber(draft.estimatedCarbsG)} / ${core.targetCarbsG} g",
            fraction = (draft.estimatedCarbsG.toFloat() / core.targetCarbsG.coerceAtLeast(1)).coerceIn(0f, 1f),
            color = SecondaryAccent
        )
        Spacer(modifier = Modifier.height(6.dp))
        ScannerTargetProgressRow(
            label = "Fat",
            amountText = "${NutrientEngine.formatNumber(draft.estimatedFatG)} / ${core.targetFatG} g",
            fraction = (draft.estimatedFatG.toFloat() / core.targetFatG.coerceAtLeast(1)).coerceIn(0f, 1f),
            color = WarningAmber
        )
        draft.estimatedFiberG?.let { fib ->
            Spacer(modifier = Modifier.height(6.dp))
            ScannerTargetProgressRow(
                label = "Dietary Fibre",
                amountText = "${NutrientEngine.formatNumber(fib)} / ${core.targetFiberG} g",
                fraction = (fib.toFloat() / core.targetFiberG.coerceAtLeast(1)).coerceIn(0f, 1f),
                color = SuccessGreen
            )
        }
    }
}

@Composable
private fun MacroLegendDotRow(
    label: String,
    grams: String,
    pct: String,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = PrimaryText
            )
        }
        Text(
            text = "$grams ($pct)",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = SecondaryText
        )
    }
}

@Composable
private fun ScannerTargetProgressRow(
    label: String,
    amountText: String,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PrimaryText
            )
            Text(
                text = "$amountText (${(fraction * 100f).roundToInt()}%)",
                style = MaterialTheme.typography.labelSmall,
                color = SecondaryText
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = SubtleSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddScannedDishToPlanDialog(
    dishName: String,
    initialSlot: MealSlot,
    onDismiss: () -> Unit,
    onConfirm: (Int, MealSlot) -> Unit
) {
    val defaultDay = remember {
        try {
            LocalDate.now().dayOfWeek.value.coerceIn(1, 7)
        } catch (_: Exception) {
            1
        }
    }
    var selectedDay by remember { mutableIntStateOf(defaultDay) }
    var selectedSlot by remember { mutableStateOf(initialSlot) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to 7-Day Meal Plan", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Add \"$dishName\" as an optional meal in your personal diet plan:",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                Text("Select Day", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (1..7).forEach { dayNum ->
                        FilterChip(
                            selected = selectedDay == dayNum,
                            onClick = { selectedDay = dayNum },
                            label = { Text("Day $dayNum", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Select Meal Slot", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MealSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedDay, selectedSlot) },
                modifier = Modifier.testTag("confirm_scanner_add_to_plan_button")
            ) {
                Text("Add to Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddCatalogIngredientDialog(
    catalog: List<FoodCatalogItem>,
    onDismiss: () -> Unit,
    onAdd: (FoodCatalogItem, Double) -> Unit
) {
    var filterQuery by remember { mutableStateOf("") }
    var selectedItem by remember { mutableStateOf(catalog.first()) }
    var gramsText by remember(selectedItem) {
        mutableStateOf(selectedItem.defaultMeasure.gramsPerUnit.roundToInt().toString())
    }

    val filtered = remember(filterQuery, catalog) {
        if (filterQuery.isBlank()) catalog.take(10)
        else catalog.filter { it.name.contains(filterQuery.trim(), ignoreCase = true) }.take(10)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Ingredient to Scanned Dish") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    label = { Text("Search ICMR-NIN / USDA Ingredient") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                filtered.take(5).forEach { item ->
                    Surface(
                        onClick = { selectedItem = item },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selectedItem.foodId == item.foodId) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selectedItem.foodId == item.foodId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${item.name} (${item.defaultMeasure.label})",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = { Text("Weight (grams)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val g = gramsText.toDoubleOrNull()?.coerceIn(5.0, 2000.0)
                        ?: selectedItem.defaultMeasure.gramsPerUnit
                    onAdd(selectedItem, g)
                }
            ) {
                Text("ADD INGREDIENT")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}

@Composable
private fun ManualBarcodeCorrectionDialog(
    initialBarcode: String,
    initialName: String,
    initialBrand: String,
    initialGrams: Double,
    initialIngredients: String,
    initialAllergens: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var brand by remember { mutableStateOf(initialBrand) }
    var grams by remember { mutableStateOf(initialGrams.roundToInt().toString()) }
    var ingredients by remember { mutableStateOf(initialIngredients) }
    var allergens by remember { mutableStateOf(initialAllergens) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual Packaged Product Correction ($initialBarcode)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = grams,
                    onValueChange = { grams = it },
                    label = { Text("Serving Size (grams)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ingredients,
                    onValueChange = { ingredients = it },
                    label = { Text("Package Ingredients") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = allergens,
                    onValueChange = { allergens = it },
                    label = { Text("Allergens (comma-separated, e.g. Peanuts, Milk, Soy)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        brand,
                        grams.toDoubleOrNull() ?: initialGrams,
                        ingredients,
                        allergens
                    )
                }
            ) {
                Text("SAVE CORRECTION")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}

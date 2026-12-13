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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import com.example.ui.icons.CloudDownload
import com.example.ui.icons.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FoodCompositionCatalog
import com.example.domain.CustomRecipeRecord
import com.example.domain.FoodCatalogItem
import com.example.domain.FoodCategory
import com.example.domain.FoodSourceType
import com.example.domain.HouseholdMeasure
import com.example.domain.MealSlot
import com.example.domain.NutrientEngine
import com.example.domain.NutrientKey
import com.example.ui.components.HudSystemWindow
import com.example.ui.theme.CardBorder
import com.example.ui.theme.PrimaryAccent
import com.example.ui.theme.PrimaryText
import com.example.ui.theme.SecondaryAccent
import com.example.ui.theme.SecondaryBackground
import com.example.ui.theme.SecondaryText
import com.example.ui.theme.SoftLavenderSurface
import kotlin.math.roundToInt

/**
 * Clean, distraction-free Food Search & Log screen used inside Daily Food Log.
 * Connects to verified local ICMR-NIN/USDA catalog, live USDA/Open Food Facts search,
 * and user's saved custom foods/recipes — stripped of budget clutter and gaming XP labels.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoodSearchAndLogSubScreen(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: FoodCategory?,
    onSelectCategory: (FoodCategory?) -> Unit,
    selectedSource: FoodSourceType?,
    onSelectSource: (FoodSourceType?) -> Unit,
    searchResults: List<FoodCatalogItem>,
    isSearchingRemote: Boolean,
    remoteSearchNote: String?,
    onSearchRemoteDatabases: () -> Unit,
    onLogFood: (MealSlot, FoodCatalogItem, Double, String, Double) -> Unit,
    customRecipes: List<CustomRecipeRecord>,
    onCreateHomemadeRecipe: (String, Boolean, String, Double, List<Pair<FoodCatalogItem, Double>>) -> Unit,
    onCreateCustomFood: (String, Boolean, String, Double, Map<String, Double>) -> Unit,
    onDeleteCustomRecipe: (String) -> Unit,
    onBackToLog: () -> Unit = {}
) {
    var selectedFoodForPortion by remember { mutableStateOf<FoodCatalogItem?>(null) }
    var showRecipeBuilder by remember { mutableStateOf(false) }
    var showCustomFoodBuilder by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            HudSystemWindow(
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onBackToLog,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("back_to_food_log_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Back to Food Log", style = MaterialTheme.typography.labelMedium)
                    }
                    Text(
                        text = "Search & Add Food",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryText
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        label = { Text("Search foods", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("food_search_input")
                    )
                    Button(
                        onClick = onSearchRemoteDatabases,
                        enabled = !isSearchingRemote,
                        modifier = Modifier.testTag("search_remote_api_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (isSearchingRemote) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.CloudDownload, contentDescription = "Search online databases", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Online", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }

                if (remoteSearchNote != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = remoteSearchNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = PrimaryAccent
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All", style = MaterialTheme.typography.labelSmall) }
                    )
                    FoodCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showRecipeBuilder = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_recipe_builder_button"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(Icons.Filled.RestaurantMenu, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Create Recipe", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { showCustomFoodBuilder = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_custom_food_button"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Custom Food", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }

        if (customRecipes.isNotEmpty()) {
            item {
                HudSystemWindow(
                    title = "Saved Recipes & Custom Foods (${customRecipes.size})",
                    accentColor = SecondaryAccent,
                    modifier = Modifier.widthIn(max = 760.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        customRecipes.forEach { recipe ->
                            val catItem = recipe.toCatalogItem()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(recipe.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "${recipe.servingLabel} (${recipe.servingGrams.roundToInt()} g)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SecondaryText
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Button(
                                        onClick = { selectedFoodForPortion = catItem },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Add", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                    IconButton(onClick = { onDeleteCustomRecipe(recipe.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete recipe", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        items(searchResults, key = { it.foodId }) { item ->
            val kcal100 = item.nutrientsPer100g[NutrientKey.CALORIES.key]?.roundToInt() ?: 0
            val prot100 = item.nutrientsPer100g[NutrientKey.PROTEIN.key] ?: 0.0
            val carb100 = item.nutrientsPer100g[NutrientKey.CARBS.key] ?: 0.0
            val fat100 = item.nutrientsPer100g[NutrientKey.TOTAL_FAT.key] ?: 0.0

            Surface(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = SecondaryBackground,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = PrimaryText
                        )
                        Text(
                            text = "${item.sourceType.label} • ${item.defaultMeasure.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryAccent
                        )
                        Text(
                            text = "Per 100g: $kcal100 kcal • P ${prot100}g • C ${carb100}g • F ${fat100}g",
                            style = MaterialTheme.typography.labelSmall,
                            color = SecondaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { selectedFoodForPortion = item },
                        modifier = Modifier.testTag("select_food_${item.foodId}"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Log", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
    }

    selectedFoodForPortion?.let { foodItem ->
        PortionSelectionDialog(
            food = foodItem,
            onDismiss = { selectedFoodForPortion = null },
            onConfirmLog = { slot, grams, measureLbl, qty ->
                onLogFood(slot, foodItem, grams, measureLbl, qty)
                selectedFoodForPortion = null
            }
        )
    }

    if (showRecipeBuilder) {
        HomemadeRecipeBuilderDialog(
            onDismiss = { showRecipeBuilder = false },
            onSaveRecipe = { name, isVeg, servingLbl, servingG, ingredients ->
                onCreateHomemadeRecipe(name, isVeg, servingLbl, servingG, ingredients)
                showRecipeBuilder = false
            }
        )
    }

    if (showCustomFoodBuilder) {
        CustomFoodBuilderDialog(
            onDismiss = { showCustomFoodBuilder = false },
            onSaveCustomFood = { name, isVeg, servingLbl, servingG, nutrientMap ->
                onCreateCustomFood(name, isVeg, servingLbl, servingG, nutrientMap)
                showCustomFoodBuilder = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortionSelectionDialog(
    food: FoodCatalogItem,
    initialSlot: MealSlot = MealSlot.BREAKFAST,
    initialGrams: Double = food.defaultMeasure.gramsPerUnit,
    confirmButtonLabel: String = "Add to Log",
    onDismiss: () -> Unit,
    onConfirmLog: (MealSlot, Double, String, Double) -> Unit
) {
    var selectedSlot by remember { mutableStateOf(initialSlot) }
    var useDirectGrams by remember { mutableStateOf(false) }
    var selectedMeasure by remember { mutableStateOf<HouseholdMeasure>(food.defaultMeasure) }
    var quantityText by remember { mutableStateOf("1.0") }
    var directGramsText by remember { mutableStateOf(initialGrams.roundToInt().toString()) }

    val computedGrams = if (useDirectGrams) {
        directGramsText.toDoubleOrNull()?.coerceIn(1.0, 5000.0) ?: 100.0
    } else {
        val qty = quantityText.toDoubleOrNull()?.coerceIn(0.1, 100.0) ?: 1.0
        NutrientEngine.gramsForMeasure(selectedMeasure.gramsPerUnit, qty)
    }

    val scaledPreview = remember(food, computedGrams) {
        NutrientEngine.scalePer100g(food.nutrientsPer100g, computedGrams)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(food.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = food.sourceType.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = PrimaryAccent
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Meal", style = MaterialTheme.typography.labelMedium, color = SecondaryText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !useDirectGrams,
                        onClick = { useDirectGrams = false },
                        label = { Text("Serving Measure") }
                    )
                    FilterChip(
                        selected = useDirectGrams,
                        onClick = { useDirectGrams = true },
                        label = { Text("Grams") }
                    )
                }

                if (!useDirectGrams) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        food.householdMeasures.forEach { measure ->
                            FilterChip(
                                selected = selectedMeasure == measure,
                                onClick = { selectedMeasure = measure },
                                label = { Text(measure.label) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Quantity (e.g. 1, 1.5, 2)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = directGramsText,
                        onValueChange = { directGramsText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                        label = { Text("Portion Weight (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portion_direct_grams_input")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SoftLavenderSurface.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val kcal = scaledPreview[NutrientKey.CALORIES.key]?.roundToInt() ?: 0
                        val p = scaledPreview[NutrientKey.PROTEIN.key] ?: 0.0
                        val c = scaledPreview[NutrientKey.CARBS.key] ?: 0.0
                        val f = scaledPreview[NutrientKey.TOTAL_FAT.key] ?: 0.0
                        val fib = scaledPreview[NutrientKey.DIETARY_FIBER.key]?.let { "${it}g" } ?: "Unavailable"
                        Text(
                            text = "Estimated nutrition (${computedGrams.roundToInt()} g)",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryAccent
                        )
                        Text(
                            text = "$kcal kcal • Protein ${p}g • Carbs ${c}g • Fat ${f}g • Fibre $fib",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryText
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = if (useDirectGrams) computedGrams else (quantityText.toDoubleOrNull() ?: 1.0)
                    val lbl = if (useDirectGrams) "${computedGrams.roundToInt()} g" else selectedMeasure.label
                    onConfirmLog(selectedSlot, computedGrams, lbl, qty)
                },
                modifier = Modifier.testTag("confirm_portion_log_button")
            ) {
                Text(confirmButtonLabel)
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
private fun HomemadeRecipeBuilderDialog(
    onDismiss: () -> Unit,
    onSaveRecipe: (String, Boolean, String, Double, List<Pair<FoodCatalogItem, Double>>) -> Unit
) {
    var recipeName by remember { mutableStateOf("") }
    var servingLabel by remember { mutableStateOf("1 bowl / serving") }
    var servingGramsText by remember { mutableStateOf("220") }
    var isVegetarian by remember { mutableStateOf(true) }
    val selectedIngredients = remember {
        mutableStateListOf<Pair<FoodCatalogItem, Double>>(
            FoodCompositionCatalog.verifiedFoods[0] to 150.0,
            FoodCompositionCatalog.verifiedFoods[6] to 100.0
        )
    }
    var selectedToAdd by remember { mutableStateOf(FoodCompositionCatalog.verifiedFoods[2]) }
    var gramsToAddText by remember { mutableStateOf("100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Homemade Recipe", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = recipeName,
                    onValueChange = { recipeName = it.take(70) },
                    label = { Text("Recipe Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = servingLabel,
                        onValueChange = { servingLabel = it.take(40) },
                        label = { Text("Serving Label") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = servingGramsText,
                        onValueChange = { servingGramsText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Serving (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Vegetarian Recipe", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isVegetarian, onCheckedChange = { isVegetarian = it })
                }

                Text("Ingredients (${selectedIngredients.size})", style = MaterialTheme.typography.labelMedium, color = PrimaryAccent)
                selectedIngredients.forEachIndexed { idx, (item, grams) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• ${item.name} (${grams.roundToInt()} g)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        IconButton(onClick = { selectedIngredients.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.Close, contentDescription = "Remove ingredient", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            val currentIdx = FoodCompositionCatalog.verifiedFoods.indexOf(selectedToAdd)
                            val nextIdx = (currentIdx + 1) % FoodCompositionCatalog.verifiedFoods.size
                            selectedToAdd = FoodCompositionCatalog.verifiedFoods[nextIdx]
                        },
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text(selectedToAdd.name.take(22), style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(
                        value = gramsToAddText,
                        onValueChange = { gramsToAddText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("g") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                    IconButton(
                        onClick = {
                            val g = gramsToAddText.toDoubleOrNull()?.coerceIn(5.0, 2000.0) ?: 100.0
                            if (selectedIngredients.size < 15) {
                                selectedIngredients.add(selectedToAdd to g)
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add ingredient")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val srvG = servingGramsText.toDoubleOrNull()?.coerceIn(10.0, 2000.0) ?: 200.0
                    onSaveRecipe(recipeName, isVegetarian, servingLabel, srvG, selectedIngredients.toList())
                },
                enabled = recipeName.isNotBlank() && selectedIngredients.isNotEmpty()
            ) {
                Text("Save Recipe")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CustomFoodBuilderDialog(
    onDismiss: () -> Unit,
    onSaveCustomFood: (String, Boolean, String, Double, Map<String, Double>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var servingLabel by remember { mutableStateOf("1 serving") }
    var servingGramsText by remember { mutableStateOf("100") }
    var isVeg by remember { mutableStateOf(true) }
    var kcalText by remember { mutableStateOf("200") }
    var proteinText by remember { mutableStateOf("10") }
    var carbsText by remember { mutableStateOf("25") }
    var fatText by remember { mutableStateOf("6") }
    var fiberText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Food (Per 100g)", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Leave unknown nutrients blank — they will be recorded as Unavailable instead of zero.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SecondaryText
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(70) },
                    label = { Text("Food Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = servingLabel,
                        onValueChange = { servingLabel = it.take(40) },
                        label = { Text("Serving Label") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = servingGramsText,
                        onValueChange = { servingGramsText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Grams") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kcalText,
                        onValueChange = { kcalText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                        label = { Text("Calories/100g *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Protein (g)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Carbs (g)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Fat (g)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = fiberText,
                    onValueChange = { fiberText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                    label = { Text("Fibre (g, optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Vegetarian", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isVeg, onCheckedChange = { isVeg = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val map = LinkedHashMap<String, Double>()
                    kcalText.toDoubleOrNull()?.let { map[NutrientKey.CALORIES.key] = it }
                    proteinText.toDoubleOrNull()?.let { map[NutrientKey.PROTEIN.key] = it }
                    carbsText.toDoubleOrNull()?.let { map[NutrientKey.CARBS.key] = it }
                    fatText.toDoubleOrNull()?.let { map[NutrientKey.TOTAL_FAT.key] = it }
                    fiberText.toDoubleOrNull()?.let { map[NutrientKey.DIETARY_FIBER.key] = it }
                    val srvG = servingGramsText.toDoubleOrNull()?.coerceIn(5.0, 2000.0) ?: 100.0
                    onSaveCustomFood(name, isVeg, servingLabel, srvG, map)
                },
                enabled = name.isNotBlank() && kcalText.toDoubleOrNull() != null
            ) {
                Text("Save Custom Food")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVitality
import com.example.ui.theme.SubtleViolet
import kotlin.math.roundToInt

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
    onDeleteCustomRecipe: (String) -> Unit
) {
    var selectedFoodForPortion by remember { mutableStateOf<FoodCatalogItem?>(null) }
    var showRecipeBuilder by remember { mutableStateOf(false) }
    var showCustomFoodBuilder by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            HudSystemWindow(
                title = "Food Database Search & Portion Logger",
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        label = { Text("Search Indian, International, Raw, Cooked, or Packaged Foods") },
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
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("search_remote_api_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (isSearchingRemote) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.CloudDownload, contentDescription = "Search USDA & Open Food Facts", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("LIVE API")
                        }
                    }
                }

                if (remoteSearchNote != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = remoteSearchNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("SOURCE FILTER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedSource == null,
                        onClick = { onSelectSource(null) },
                        label = { Text("All Sources") }
                    )
                    FoodSourceType.entries.forEach { src ->
                        FilterChip(
                            selected = selectedSource == src,
                            onClick = { onSelectSource(if (selectedSource == src) null else src) },
                            label = { Text(src.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text("FOOD CATEGORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("All Categories") }
                    )
                    FoodCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                            label = { Text(cat.label) }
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
                            .minimumInteractiveComponentSize()
                            .testTag("open_recipe_builder_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CREATE RECIPE", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { showCustomFoodBuilder = true },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("open_custom_food_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CUSTOM FOOD", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (customRecipes.isNotEmpty()) {
            item {
                HudSystemWindow(
                    title = "Saved Homemade Recipes & Custom Foods (${customRecipes.size})",
                    accentColor = SubtleViolet,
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
                                    Text(recipe.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${recipe.servingLabel} (${recipe.servingGrams.roundToInt()} g) • ${recipe.ingredientSummary.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Button(
                                        onClick = { selectedFoodForPortion = catItem },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("LOG")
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
            val ironStr = item.nutrientsPer100g[NutrientKey.IRON.key]?.let { "${it} mg Fe" } ?: "Fe Unavailable"

            Surface(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${item.subtitle} • Default: ${item.defaultMeasure.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Per 100g: $kcal100 kcal | P ${prot100}g | C ${carb100}g | F ${fat100}g | $ironStr",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Documented nutrients: ${item.nutrientsPer100g.size}/35 (${item.dataConfidenceNote})",
                            style = MaterialTheme.typography.labelSmall,
                            color = SubtleViolet
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = { selectedFoodForPortion = item },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("select_food_${item.foodId}"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("LOG")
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
    confirmButtonLabel: String = "ADD TO LOG (+15 XP)",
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
                Text(food.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MEAL SLOT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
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
                        label = { Text("Household Measure") }
                    )
                    FilterChip(
                        selected = useDirectGrams,
                        onClick = { useDirectGrams = true },
                        label = { Text("Enter Grams Directly") }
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
                        label = { Text("Servings Quantity (e.g. 1, 1.5, 2)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = directGramsText,
                        onValueChange = { directGramsText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) },
                        label = { Text("Portion Weight in Grams (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("portion_direct_grams_input")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "PROPORTIONAL CALCULATION (${computedGrams.roundToInt()} g)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val kcal = scaledPreview[NutrientKey.CALORIES.key]?.roundToInt() ?: 0
                        val p = scaledPreview[NutrientKey.PROTEIN.key] ?: 0.0
                        val c = scaledPreview[NutrientKey.CARBS.key] ?: 0.0
                        val f = scaledPreview[NutrientKey.TOTAL_FAT.key] ?: 0.0
                        val fib = scaledPreview[NutrientKey.DIETARY_FIBER.key]?.let { "${it}g" } ?: "Unavailable"
                        Text(
                            text = "$kcal kcal • Protein ${p}g • Carbs ${c}g • Fat ${f}g • Fibre $fib",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        val fe = scaledPreview[NutrientKey.IRON.key]?.let { "${it} mg" } ?: "Unavailable"
                        val zn = scaledPreview[NutrientKey.ZINC.key]?.let { "${it} mg" } ?: "Unavailable"
                        val b7 = scaledPreview[NutrientKey.VITAMIN_B7.key]?.let { "${it} mcg" } ?: "Unavailable"
                        Text(
                            text = "Iron: $fe • Zinc: $zn • Biotin (B7): $b7",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldVitality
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
                Text("CANCEL")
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
                    label = { Text("Recipe Name (e.g. Dal Brown Rice Bowl) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = servingLabel,
                        onValueChange = { servingLabel = it.take(40) },
                        label = { Text("Serving Measure") },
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

                Text("RECIPE INGREDIENTS (${selectedIngredients.size})", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                selectedIngredients.forEachIndexed { idx, (item, grams) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• ${item.name} (${grams.roundToInt()} g)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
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
                Text("SAVE RECIPE (+25 XP)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}

@Composable
private fun CustomFoodBuilderDialog(
    onDismiss: () -> Unit,
    onSaveCustomFood: (String, Boolean, String, Double, Map<String, Double>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var servingLabel by remember { mutableStateOf("1 pack / serving") }
    var servingGramsText by remember { mutableStateOf("100") }
    var isVeg by remember { mutableStateOf(true) }
    var kcalText by remember { mutableStateOf("220") }
    var proteinText by remember { mutableStateOf("12") }
    var carbsText by remember { mutableStateOf("28") }
    var fatText by remember { mutableStateOf("6") }
    var fiberText by remember { mutableStateOf("") }
    var ironText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Food (Per 100g Label)", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Leave unknown micronutrients blank — NutriLevel AI will mark them as Unavailable rather than zero.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(70) },
                    label = { Text("Custom Food Name *") },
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
                        label = { Text("Total Fat (g)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fiberText,
                        onValueChange = { fiberText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Fibre (g, opt)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ironText,
                        onValueChange = { ironText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Iron (mg, opt)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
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
                    ironText.toDoubleOrNull()?.let { map[NutrientKey.IRON.key] = it }
                    val srvG = servingGramsText.toDoubleOrNull()?.coerceIn(5.0, 2000.0) ?: 100.0
                    onSaveCustomFood(name, isVeg, servingLabel, srvG, map)
                },
                enabled = name.isNotBlank() && kcalText.toDoubleOrNull() != null
            ) {
                Text("SAVE CUSTOM FOOD (+25 XP)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL") }
        }
    )
}

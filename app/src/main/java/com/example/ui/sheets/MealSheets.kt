package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.IngredientItem
import com.example.model.MealSlot
import com.example.model.PlannedMeal
import com.example.model.SavedRecipe
import com.example.model.WeekUtils
import com.example.ui.components.portionWordPl
import com.example.ui.components.ServingsStepper
import com.example.ui.components.SlotBadge
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealDetailCookingSheet(
    meal: PlannedMeal,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onServingsDelta: (Int) -> Unit,
    onToggleIngredientMissing: (Int) -> Unit,
    onAddIngredientToShopping: (IngredientItem) -> Unit,
    onAddMissingToShopping: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val checkedSteps = remember(meal.id) { mutableStateListOf<Int>() }

    // Built-in kitchen timer
    var timerSecondsLeft by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerSecondsLeft > 0) {
            delay(1000L)
            timerSecondsLeft--
            if (timerSecondsLeft == 0) {
                timerRunning = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                SlotBadge(slot = meal.mealSlot)
                TextButton(onClick = {
                    onDismiss()
                    onEdit()
                }) {
                    Text("Edytuj posiłek")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = meal.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${WeekUtils.dayNamePl(meal.dayOfWeek)} • ${meal.prepMinutes} min przygotowania",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Servings scaling panel
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Column {
                        Text(
                            text = "Liczba porcji",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Składniki przeliczają się automatycznie",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ServingsStepper(
                        servings = meal.servings,
                        onDecrease = { onServingsDelta(-1) },
                        onIncrease = { onServingsDelta(1) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Kitchen Timer Card (Creative Cooking Companion)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = "Minutnik kuchenny",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (timerSecondsLeft > 0) {
                                    val mins = timerSecondsLeft / 60
                                    val secs = timerSecondsLeft % 60
                                    String.format("Minutnik: %02d:%02d", mins, secs)
                                } else {
                                    "Minutnik kuchenny"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        if (timerSecondsLeft > 0) {
                            Row {
                                IconButton(onClick = { timerRunning = !timerRunning }) {
                                    Icon(
                                        imageVector = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (timerRunning) "Pauza" else "Start"
                                    )
                                }
                                IconButton(onClick = {
                                    timerRunning = false
                                    timerSecondsLeft = 0
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Resetuj minutnik"
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 10, 15, 25).forEach { mins ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    timerSecondsLeft = mins * 60
                                    timerRunning = true
                                },
                                label = { Text("${mins} min") }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Ingredients checklist
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Składniki (${meal.servings} ${portionWordPl(meal.servings)})",
                    style = MaterialTheme.typography.titleLarge
                )
                if (meal.ingredients.isNotEmpty()) {
                    TextButton(onClick = onAddMissingToShopping) {
                        Icon(
                            imageVector = Icons.Rounded.AddShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (meal.missingCount > 0) "Dodaj brakujące" else "Wszystko na listę")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            meal.ingredients.forEachIndexed { index, ing ->
                val qty = ing.formattedScaledQuantity(meal.servings, meal.baseServings)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (ing.missing) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onToggleIngredientMissing(index) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (ing.missing) Icons.Rounded.RadioButtonUnchecked else Icons.Rounded.CheckCircle,
                                contentDescription = if (ing.missing) "Brakuje" else "Mam w domu",
                                tint = if (ing.missing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = ing.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = if (ing.missing) "Brakuje w kuchni" else "Mam w domu",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ing.missing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (qty.isNotEmpty()) {
                                Text(
                                    text = qty,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onAddIngredientToShopping(ing) }) {
                                Icon(
                                    imageVector = Icons.Outlined.AddShoppingCart,
                                    contentDescription = "Dodaj ${ing.name} do listy zakupów",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Przepis krok po kroku",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Dotknij krok, aby odhaczyć podczas gotowania.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            val steps = meal.recipe
                .split("\n")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            if (steps.isEmpty()) {
                Text(
                    text = "Brak zapisanego przepisu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                steps.forEachIndexed { idx, stepText ->
                    val done = idx in checkedSteps
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (done) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (done) checkedSteps.remove(idx) else checkedSteps.add(idx)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stepText,
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealEditorSheet(
    initialMeal: PlannedMeal?,
    weekKey: String,
    defaultDay: Int,
    defaultSlot: MealSlot,
    savedRecipes: List<SavedRecipe>,
    onDismiss: () -> Unit,
    onSave: (PlannedMeal, Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = initialMeal != null

    var title by remember(initialMeal) { mutableStateOf(initialMeal?.title ?: "") }
    var selectedDay by remember(initialMeal) { mutableIntStateOf(initialMeal?.dayOfWeek ?: defaultDay) }
    var selectedSlot by remember(initialMeal) { mutableStateOf(initialMeal?.mealSlot ?: defaultSlot) }
    var servings by remember(initialMeal) { mutableIntStateOf(initialMeal?.servings ?: 2) }
    var prepMinutesText by remember(initialMeal) { mutableStateOf((initialMeal?.prepMinutes ?: 30).toString()) }
    var recipeText by remember(initialMeal) { mutableStateOf(initialMeal?.recipe ?: "") }
    var notesText by remember(initialMeal) { mutableStateOf(initialMeal?.notes ?: "") }
    var alsoSaveToRecipes by remember(initialMeal) { mutableStateOf(!isEditing) }

    val ingredientsList = remember(initialMeal) {
        mutableStateListOf<IngredientItem>().apply {
            if (initialMeal != null && initialMeal.ingredients.isNotEmpty()) {
                addAll(
                    initialMeal.ingredients.map { ing ->
                        ing.copy(
                            amount = ing.scaledAmount(initialMeal.servings, initialMeal.baseServings)
                        )
                    }
                )
            }
        }
    }

    // Quick add single ingredient fields
    var newIngName by remember { mutableStateOf("") }
    var newIngAmount by remember { mutableStateOf("") }
    var newIngUnit by remember { mutableStateOf("g") }
    var quickPasteText by remember { mutableStateOf("") }
    var showQuickPaste by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = if (isEditing) "Edytuj posiłek" else "Nowy posiłek",
                style = MaterialTheme.typography.headlineMedium
            )

            // Quick fill from Recipe Book when creating new meal
            if (!isEditing && savedRecipes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Lub wybierz z Książki Przepisów:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(savedRecipes.take(12)) { rec ->
                        FilterChip(
                            selected = title == rec.title,
                            onClick = {
                                title = rec.title
                                selectedSlot = rec.slotEnum
                                servings = rec.baseServings
                                prepMinutesText = rec.prepMinutes.toString()
                                recipeText = rec.recipe
                                ingredientsList.clear()
                                ingredientsList.addAll(rec.ingredients.map { it.copy(missing = false) })
                                alsoSaveToRecipes = false
                            },
                            label = { Text(rec.title) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nazwa potrawy (np. Kotlet Schabowy)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_title_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text("Pora dnia", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MealSlot.entries.forEach { slot ->
                    FilterChip(
                        selected = selectedSlot == slot,
                        onClick = { selectedSlot = slot },
                        label = { Text(slot.labelPl) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text("Dzień tygodnia", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { day ->
                    FilterChip(
                        selected = selectedDay == day,
                        onClick = { selectedDay = day },
                        label = { Text(WeekUtils.dayShortPl(day)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text("Liczba porcji", style = MaterialTheme.typography.labelLarge)
                    ServingsStepper(
                        servings = servings,
                        onDecrease = { if (servings > 1) servings-- },
                        onIncrease = { if (servings < 20) servings++ }
                    )
                }
                OutlinedTextField(
                    value = prepMinutesText,
                    onValueChange = { prepMinutesText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Czas (min)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.width(120.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Składniki", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { showQuickPaste = !showQuickPaste }) {
                    Text(if (showQuickPaste) "Ukryj szybkie wklejanie" else "Wklej po przecinku")
                }
            }

            if (showQuickPaste) {
                OutlinedTextField(
                    value = quickPasteText,
                    onValueChange = { quickPasteText = it },
                    label = { Text("np. schab, bułka tarta, mąka, jajko, ziemniaki") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = {
                        val parsed = quickPasteText.split(",", ";", "\n")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .map { IngredientItem(name = it, amount = 1.0, unit = "porcja", missing = false) }
                        ingredientsList.addAll(parsed)
                        quickPasteText = ""
                        showQuickPaste = false
                    },
                    enabled = quickPasteText.isNotBlank()
                ) {
                    Text("Dodaj składniki z tekstu")
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Existing ingredients chips/rows
            ingredientsList.forEachIndexed { idx, ing ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        val qty = ing.formattedScaledQuantity(servings, servings)
                        Text(
                            text = if (qty.isNotEmpty()) "${ing.name} — $qty" else ing.name,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = ing.missing,
                                onClick = {
                                    ingredientsList[idx] = ing.copy(missing = !ing.missing)
                                },
                                label = { Text(if (ing.missing) "Brakuje" else "Mam") }
                            )
                            IconButton(onClick = { ingredientsList.removeAt(idx) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Usuń składnik",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Add single ingredient row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = newIngName,
                    onValueChange = { newIngName = it },
                    label = { Text("Składnik") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.6f)
                        .testTag("new_ingredient_name")
                )
                OutlinedTextField(
                    value = newIngAmount,
                    onValueChange = { newIngAmount = it.replace(',', '.') },
                    label = { Text("Ilość") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = newIngUnit,
                    onValueChange = { newIngUnit = it },
                    label = { Text("Jedn.") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.8f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = {
                    val clean = newIngName.trim()
                    if (clean.isNotEmpty()) {
                        val amt = newIngAmount.toDoubleOrNull() ?: 1.0
                        ingredientsList.add(
                            IngredientItem(
                                name = clean,
                                amount = amt.coerceAtLeast(0.0),
                                unit = newIngUnit.trim(),
                                missing = false
                            )
                        )
                        newIngName = ""
                        newIngAmount = ""
                    }
                },
                enabled = newIngName.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("add_ingredient_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Dodaj składnik")
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = recipeText,
                onValueChange = { recipeText = it },
                label = { Text("Przepis (np. Steki schabowe rozbić tłuczkiem...)") },
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_recipe_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = notesText,
                onValueChange = { notesText = it },
                label = { Text("Notatki / wskazówka (opcjonalnie)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (!isEditing) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { alsoSaveToRecipes = !alsoSaveToRecipes }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = alsoSaveToRecipes,
                        onCheckedChange = { alsoSaveToRecipes = it }
                    )
                    Text(
                        text = "Zapisz ten przepis również w Książce Przepisów",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val model = PlannedMeal(
                        id = initialMeal?.id ?: "",
                        userId = initialMeal?.userId ?: "",
                        weekKey = initialMeal?.weekKey ?: weekKey,
                        dayOfWeek = selectedDay,
                        slot = selectedSlot.name,
                        title = title.trim(),
                        servings = servings,
                        baseServings = servings,
                        prepMinutes = prepMinutesText.toIntOrNull() ?: 30,
                        ingredients = ingredientsList.toList(),
                        recipe = recipeText.trim(),
                        notes = notesText.trim(),
                        createdAt = initialMeal?.createdAt,
                        updatedAt = initialMeal?.updatedAt
                    )
                    onSave(model, alsoSaveToRecipes)
                },
                enabled = title.trim().isNotEmpty(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_meal_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isEditing) "Zapisz zmiany" else "Dodaj do jadłospisu",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MoveOrCopyMealSheet(
    meal: PlannedMeal,
    currentWeekMeals: List<PlannedMeal>,
    onDismiss: () -> Unit,
    onConfirm: (targetWeekKey: String, targetDay: Int, targetSlot: MealSlot, copyInsteadOfMove: Boolean, swapTarget: PlannedMeal?) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var targetWeekKey by remember(meal) { mutableStateOf(meal.weekKey) }
    var targetDay by remember(meal) { mutableIntStateOf(meal.dayOfWeek) }
    var targetSlot by remember(meal) { mutableStateOf(meal.mealSlot) }

    val nextWeekKey = remember(meal.weekKey) { WeekUtils.shiftWeekKey(meal.weekKey, 1) }

    val occupant = remember(targetWeekKey, targetDay, targetSlot, currentWeekMeals) {
        if (targetWeekKey == meal.weekKey) {
            currentWeekMeals.firstOrNull {
                it.dayOfWeek == targetDay && it.mealSlot == targetSlot && it.id != meal.id
            }
        } else null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Przenieś lub skopiuj posiłek",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = meal.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text("Tydzień", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = targetWeekKey == meal.weekKey,
                    onClick = { targetWeekKey = meal.weekKey },
                    label = { Text(WeekUtils.weekTitleLabel(meal.weekKey)) }
                )
                FilterChip(
                    selected = targetWeekKey == nextWeekKey,
                    onClick = { targetWeekKey = nextWeekKey },
                    label = { Text(WeekUtils.weekTitleLabel(nextWeekKey)) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Docelowy dzień", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { day ->
                    FilterChip(
                        selected = targetDay == day,
                        onClick = { targetDay = day },
                        label = { Text(WeekUtils.dayShortPl(day)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Docelowa pora dnia", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MealSlot.entries.forEach { slot ->
                    FilterChip(
                        selected = targetSlot == slot,
                        onClick = { targetSlot = slot },
                        label = { Text(slot.labelPl) }
                    )
                }
            }

            if (occupant != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "W tym miejscu jest już „${occupant.title}”. Przeniesienie zamieni posiłki miejscami.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        onConfirm(targetWeekKey, targetDay, targetSlot, true, null)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Skopiuj")
                }

                Button(
                    onClick = {
                        onConfirm(targetWeekKey, targetDay, targetSlot, false, occupant)
                    },
                    enabled = !(targetWeekKey == meal.weekKey && targetDay == meal.dayOfWeek && targetSlot == meal.mealSlot),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("confirm_move_button")
                ) {
                    Icon(
                        imageVector = if (occupant != null) Icons.Rounded.SwapHoriz else Icons.AutoMirrored.Rounded.DriveFileMove,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (occupant != null) "Zamień" else "Przenieś")
                }
            }
        }
    }
}

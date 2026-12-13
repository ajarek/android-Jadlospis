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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MealSlot
import com.example.model.SavedRecipe
import com.example.model.WeekUtils
import com.example.ui.components.portionWordPl
import com.example.ui.UiState
import com.example.ui.components.ServingsStepper
import com.example.ui.components.SlotBadge

@Composable
fun RecipesScreen(
    recipesState: UiState<List<SavedRecipe>>,
    searchQuery: String,
    selectedDayForPlanning: Int,
    onSearchQueryChange: (String) -> Unit,
    onToggleFavorite: (SavedRecipe) -> Unit,
    onDeleteRecipe: (SavedRecipe) -> Unit,
    onPlanRecipe: (SavedRecipe, dayOfWeek: Int, slot: MealSlot, servings: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var slotFilter by remember { mutableStateOf<MealSlot?>(null) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var recipeToPlan by remember { mutableStateOf<SavedRecipe?>(null) }

    if (recipeToPlan != null) {
        val target = recipeToPlan!!
        PlanRecipeDialog(
            recipe = target,
            defaultDay = selectedDayForPlanning,
            onDismiss = { recipeToPlan = null },
            onConfirm = { day, slot, servings ->
                onPlanRecipe(target, day, slot, servings)
                recipeToPlan = null
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(
                    text = "Książka przepisów",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Szukaj potrawy lub składnika (np. schab)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recipe_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = slotFilter == null && !onlyFavorites,
                            onClick = {
                                slotFilter = null
                                onlyFavorites = false
                            },
                            label = { Text("Wszystkie") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = onlyFavorites,
                            onClick = { onlyFavorites = !onlyFavorites },
                            label = { Text("Ulubione") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                    items(MealSlot.entries) { slot ->
                        FilterChip(
                            selected = slotFilter == slot,
                            onClick = { slotFilter = if (slotFilter == slot) null else slot },
                            label = { Text(slot.labelPl) }
                        )
                    }
                }
            }

            when (recipesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(recipesState.message, color = MaterialTheme.colorScheme.error)
                    }
                }

                is UiState.Success -> {
                    val q = searchQuery.trim().lowercase()
                    val filtered = recipesState.data.filter { recipe ->
                        val matchesSlot = slotFilter == null || recipe.slotEnum == slotFilter
                        val matchesFav = !onlyFavorites || recipe.favorite
                        val matchesQuery = q.isEmpty() ||
                            recipe.title.lowercase().contains(q) ||
                            recipe.ingredients.any { it.name.lowercase().contains(q) }
                        matchesSlot && matchesFav && matchesQuery
                    }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Brak pasujących przepisów. Dodaj nowe danie w planerze tygodnia!",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filtered, key = { it.id }) { recipe ->
                                RecipeBookCard(
                                    recipe = recipe,
                                    onToggleFavorite = { onToggleFavorite(recipe) },
                                    onDelete = { onDeleteRecipe(recipe) },
                                    onPlan = { recipeToPlan = recipe }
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
private fun RecipeBookCard(
    recipe: SavedRecipe,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onPlan: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SlotBadge(slot = recipe.slotEnum)
                    if (recipe.prepMinutes > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${recipe.prepMinutes} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Row {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (recipe.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (recipe.favorite) "Usuń z ulubionych" else "Dodaj do ulubionych",
                            tint = if (recipe.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Usuń przepis",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = recipe.title,
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Składniki (${recipe.baseServings} ${portionWordPl(recipe.baseServings)}): " +
                    recipe.ingredients.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (recipe.recipe.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = recipe.recipe,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onPlan,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("plan_recipe_${recipe.id}")
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Zaplanuj w tym tygodniu")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanRecipeDialog(
    recipe: SavedRecipe,
    defaultDay: Int,
    onDismiss: () -> Unit,
    onConfirm: (day: Int, slot: MealSlot, servings: Int) -> Unit,
) {
    var selectedDay by remember { mutableIntStateOf(defaultDay) }
    var selectedSlot by remember { mutableStateOf(recipe.slotEnum) }
    var servings by remember { mutableIntStateOf(recipe.baseServings) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Zaplanuj: ${recipe.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Dzień tygodnia", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..7).forEach { day ->
                        FilterChip(
                            selected = selectedDay == day,
                            onClick = { selectedDay = day },
                            label = { Text(WeekUtils.dayShortPl(day)) }
                        )
                    }
                }

                Text("Pora dnia", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot.shortPl) }
                        )
                    }
                }

                Text("Liczba porcji", style = MaterialTheme.typography.labelLarge)
                ServingsStepper(
                    servings = servings,
                    onDecrease = { if (servings > 1) servings-- },
                    onIncrease = { if (servings < 20) servings++ }
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedDay, selectedSlot, servings) }) {
                Text("Dodaj do planu")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}

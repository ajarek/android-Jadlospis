package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.IngredientItem
import com.example.model.MealSlot
import com.example.model.PlannedMeal
import com.example.model.WeekUtils
import com.example.ui.theme.BreakfastBgDark
import com.example.ui.theme.BreakfastBgLight
import com.example.ui.theme.BreakfastFgDark
import com.example.ui.theme.BreakfastFgLight
import com.example.ui.theme.DinnerBgDark
import com.example.ui.theme.DinnerBgLight
import com.example.ui.theme.DinnerFgDark
import com.example.ui.theme.DinnerFgLight
import com.example.ui.theme.LunchBgDark
import com.example.ui.theme.LunchBgLight
import com.example.ui.theme.LunchFgDark
import com.example.ui.theme.LunchFgLight

@Composable
fun slotColors(slot: MealSlot): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when (slot) {
        MealSlot.SNIADANIE -> if (dark) BreakfastBgDark to BreakfastFgDark else BreakfastBgLight to BreakfastFgLight
        MealSlot.OBIAD -> if (dark) LunchBgDark to LunchFgDark else LunchBgLight to LunchFgLight
        MealSlot.KOLACJA -> if (dark) DinnerBgDark to DinnerFgDark else DinnerBgLight to DinnerFgLight
    }
}

fun slotIcon(slot: MealSlot) = when (slot) {
    MealSlot.SNIADANIE -> Icons.Rounded.WbSunny
    MealSlot.OBIAD -> Icons.Rounded.Restaurant
    MealSlot.KOLACJA -> Icons.Rounded.NightsStay
}

@Composable
fun SlotBadge(slot: MealSlot, modifier: Modifier = Modifier) {
    val (bg, fg) = slotColors(slot)
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = slotIcon(slot),
                contentDescription = slot.labelPl,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = slot.labelPl,
                style = MaterialTheme.typography.labelMedium,
                color = fg
            )
        }
    }
}

@Composable
fun WeekDayStrip(
    weekKey: String,
    selectedDay: Int,
    meals: List<PlannedMeal>,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayWeek = WeekUtils.currentWeekKey()
    val todayDay = WeekUtils.todayDayOfWeek()

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items((1..7).toList()) { day ->
            val dayMeals = meals.filter { it.dayOfWeek == day }
            val hasBreakfast = dayMeals.any { it.mealSlot == MealSlot.SNIADANIE }
            val hasLunch = dayMeals.any { it.mealSlot == MealSlot.OBIAD }
            val hasDinner = dayMeals.any { it.mealSlot == MealSlot.KOLACJA }
            val selected = day == selectedDay
            val isToday = weekKey == todayWeek && day == todayDay

            val containerColor = when {
                selected -> MaterialTheme.colorScheme.primary
                isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                else -> MaterialTheme.colorScheme.surface
            }
            val contentColor = when {
                selected -> MaterialTheme.colorScheme.onPrimary
                isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = containerColor,
                border = if (!selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                modifier = Modifier
                    .width(64.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectDay(day) }
                    .testTag("day_chip_$day")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                ) {
                    Text(
                        text = WeekUtils.dayShortPl(day),
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor,
                        fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = WeekUtils.dayDateShort(weekKey, day),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = if (selected) 0.9f else 0.7f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SlotDot(active = hasBreakfast, selected = selected, activeColor = MaterialTheme.colorScheme.tertiary)
                        SlotDot(active = hasLunch, selected = selected, activeColor = MaterialTheme.colorScheme.primary)
                        SlotDot(active = hasDinner, selected = selected, activeColor = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotDot(active: Boolean, selected: Boolean, activeColor: Color) {
    val dotColor = when {
        !active -> (if (selected) Color.White else MaterialTheme.colorScheme.outline).copy(alpha = 0.25f)
        selected -> Color.White
        else -> activeColor
    }
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(dotColor)
    )
}

@Composable
fun ServingsStepper(
    servings: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            IconButton(
                onClick = onDecrease,
                enabled = servings > 1,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("servings_decrease")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Zmniejsz liczbę porcji",
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "$servings ${portionWordPl(servings)}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            IconButton(
                onClick = onIncrease,
                enabled = servings < 20,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("servings_increase")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Zwiększ liczbę porcji",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

fun portionWordPl(count: Int): String = when {
    count == 1 -> "porcja"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "porcje"
    else -> "porcji"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealBlockCard(
    meal: PlannedMeal,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onServingsDelta: (Int) -> Unit,
    onToggleIngredientMissing: (Int) -> Unit,
    onAddIngredientToShopping: (IngredientItem) -> Unit,
    onAddMissingToShopping: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var recipeExpanded by remember(meal.id) { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable { onOpenDetail() }
            .testTag("meal_card_${meal.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top metadata row: Slot badge + prep time + quick actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SlotBadge(slot = meal.mealSlot)
                    if (meal.prepMinutes > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = "Czas przygotowania",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${meal.prepMinutes} min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMove,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("move_meal_${meal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.DriveFileMove,
                            contentDescription = "Przenieś lub skopiuj posiłek",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_meal_${meal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edytuj posiłek",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_meal_${meal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Usuń posiłek",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Dish Title
            Text(
                text = meal.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Servings Stepper row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Składniki (${meal.ingredients.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ServingsStepper(
                    servings = meal.servings,
                    onDecrease = { onServingsDelta(-1) },
                    onIncrease = { onServingsDelta(1) }
                )
            }

            if (meal.servings != meal.baseServings) {
                Text(
                    text = "Przeliczono automatycznie z przepisu na ${meal.baseServings} ${portionWordPl(meal.baseServings)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Ingredients list with missing toggles and "+ Do zakupów"
            if (meal.ingredients.isEmpty()) {
                Text(
                    text = "Brak wpisanych składników. Kliknij Edytuj, aby dodać.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    meal.ingredients.forEachIndexed { index, ingredient ->
                        val qtyText = ingredient.formattedScaledQuantity(meal.servings, meal.baseServings)
                        val label = if (qtyText.isNotEmpty()) "${ingredient.name} • $qtyText" else ingredient.name

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (ingredient.missing) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                if (ingredient.missing) MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleIngredientMissing(index) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                            ) {
                                Icon(
                                    imageVector = if (ingredient.missing) Icons.Rounded.ShoppingCart else Icons.Rounded.CheckCircle,
                                    contentDescription = if (ingredient.missing) "Brakuje składnika" else "Składnik w domu",
                                    tint = if (ingredient.missing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (ingredient.missing) FontWeight.SemiBold else FontWeight.Normal
                                )
                                IconButton(
                                    onClick = { onAddIngredientToShopping(ingredient) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddShoppingCart,
                                        contentDescription = "Dodaj ${ingredient.name} do listy zakupów",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Dotknij składnik, aby oznaczyć brak, lub koszyk, aby dodać go do zakupów.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            // Recipe preview & expandable block
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { recipeExpanded = !recipeExpanded }
                    .padding(vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = "Przepis",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Przepis",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (recipeExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (recipeExpanded) "Zwiń przepis" else "Rozwiń przepis",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!recipeExpanded && meal.recipe.isNotBlank()) {
                Text(
                    text = meal.recipe,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            AnimatedVisibility(visible = recipeExpanded) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = meal.recipe.ifBlank { "Brak opisu przygotowania." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (meal.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Wskazówka: ${meal.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer CTAs
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (meal.ingredients.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = onAddMissingToShopping,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_missing_btn_${meal.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddShoppingCart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val label = if (meal.missingCount > 0) {
                            "Dodaj brakujące (${meal.missingCount})"
                        } else {
                            "Wszystko do zakupów"
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpenDetail,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_cooking_mode_${meal.id}")
                ) {
                    Text(
                        text = "Gotuj",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun EmptySlotCard(
    slot: MealSlot,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = slotColors(slot)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onAddClick() }
            .testTag("empty_slot_${slot.name.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = slotIcon(slot),
                        contentDescription = slot.labelPl,
                        tint = fg,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = slot.labelPl,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Dotknij, aby zaplanować potrawę",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AssistChip(
                onClick = onAddClick,
                label = { Text("Dodaj") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    }
}

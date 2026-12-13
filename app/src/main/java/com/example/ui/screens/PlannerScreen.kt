package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarViewDay
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IngredientItem
import com.example.model.MealSlot
import com.example.model.PlannedMeal
import com.example.model.WeekUtils
import com.example.ui.components.portionWordPl
import com.example.ui.PlannerViewMode
import com.example.ui.UiState
import com.example.ui.components.EmptySlotCard
import com.example.ui.components.MealBlockCard
import com.example.ui.components.SlotBadge
import com.example.ui.components.WeekDayStrip

@Composable
fun PlannerScreen(
    weekKey: String,
    selectedDay: Int,
    viewMode: PlannerViewMode,
    mealsState: UiState<List<PlannedMeal>>,
    onSelectDay: (Int) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onJumpToCurrentWeek: () -> Unit,
    onViewModeChange: (PlannerViewMode) -> Unit,
    onLoadSampleWeek: () -> Unit,
    onAddMeal: (day: Int, slot: MealSlot) -> Unit,
    onOpenDetail: (PlannedMeal) -> Unit,
    onEditMeal: (PlannedMeal) -> Unit,
    onMoveMeal: (PlannedMeal) -> Unit,
    onDeleteMeal: (PlannedMeal) -> Unit,
    onServingsDelta: (PlannedMeal, Int) -> Unit,
    onToggleIngredientMissing: (PlannedMeal, Int) -> Unit,
    onAddIngredientToShopping: (PlannedMeal, IngredientItem) -> Unit,
    onAddMissingToShopping: (PlannedMeal) -> Unit,
    modifier: Modifier = Modifier,
) {
    var mealPendingDelete by remember { mutableStateOf<PlannedMeal?>(null) }

    if (mealPendingDelete != null) {
        val target = mealPendingDelete!!
        AlertDialog(
            onDismissRequest = { mealPendingDelete = null },
            title = { Text("Usunąć posiłek?") },
            text = {
                Text("Czy na pewno chcesz usunąć „${target.title}” z dnia ${WeekUtils.dayNamePl(target.dayOfWeek)}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMeal(target)
                        mealPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_meal_button")
                ) {
                    Text("Usuń")
                }
            },
            dismissButton = {
                TextButton(onClick = { mealPendingDelete = null }) {
                    Text("Anuluj")
                }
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
            // Week switcher + Day/Week view toggle
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        IconButton(
                            onClick = { onShiftWeek(-1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("prev_week_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Poprzedni tydzień"
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onJumpToCurrentWeek() }
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = WeekUtils.weekTitleLabel(weekKey),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = WeekUtils.weekDateRangeLabel(weekKey),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { onShiftWeek(1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("next_week_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Następny tydzień"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.weight(1f)
                    ) {
                        SegmentedButton(
                            selected = viewMode == PlannerViewMode.DAY,
                            onClick = { onViewModeChange(PlannerViewMode.DAY) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarViewDay,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("mode_day_button")
                        ) {
                            Text("Widok dnia")
                        }
                        SegmentedButton(
                            selected = viewMode == PlannerViewMode.WEEK,
                            onClick = { onViewModeChange(PlannerViewMode.WEEK) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarViewWeek,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("mode_week_button")
                        ) {
                            Text("Cały tydzień")
                        }
                    }

                    if (weekKey != WeekUtils.currentWeekKey()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = onJumpToCurrentWeek,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Today,
                                contentDescription = "Wróć do bieżącego tygodnia",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            when (mealsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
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
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                text = mealsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val meals = mealsState.data

                    if (viewMode == PlannerViewMode.DAY) {
                        WeekDayStrip(
                            weekKey = weekKey,
                            selectedDay = selectedDay,
                            meals = meals,
                            onSelectDay = onSelectDay,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )

                        val dayMeals = meals.filter { it.dayOfWeek == selectedDay }

                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column {
                                        Text(
                                            text = WeekUtils.dayNamePl(selectedDay),
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = "${dayMeals.size} zaplanowane posiłki • ${WeekUtils.dayDateShort(weekKey, selectedDay)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (meals.isEmpty()) {
                                        FilledTonalButton(
                                            onClick = onLoadSampleWeek,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.testTag("load_sample_week_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Przykładowy tydzień")
                                        }
                                    }
                                }
                            }

                            MealSlot.entries.forEach { slot ->
                                val slotMeals = dayMeals.filter { it.mealSlot == slot }
                                if (slotMeals.isEmpty()) {
                                    item(key = "empty_${selectedDay}_${slot.name}") {
                                        EmptySlotCard(
                                            slot = slot,
                                            onAddClick = { onAddMeal(selectedDay, slot) }
                                        )
                                    }
                                } else {
                                    items(
                                        items = slotMeals,
                                        key = { it.id.ifBlank { "${it.dayOfWeek}_${it.slot}_${it.title}" } }
                                    ) { meal ->
                                        MealBlockCard(
                                            meal = meal,
                                            onOpenDetail = { onOpenDetail(meal) },
                                            onEdit = { onEditMeal(meal) },
                                            onMove = { onMoveMeal(meal) },
                                            onDelete = { mealPendingDelete = meal },
                                            onServingsDelta = { delta -> onServingsDelta(meal, delta) },
                                            onToggleIngredientMissing = { idx -> onToggleIngredientMissing(meal, idx) },
                                            onAddIngredientToShopping = { ing -> onAddIngredientToShopping(meal, ing) },
                                            onAddMissingToShopping = { onAddMissingToShopping(meal) }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Full Week 7-Day Matrix Overview
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 6.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (meals.isEmpty()) {
                                item {
                                    EmptyWeekBanner(onLoadSampleWeek = onLoadSampleWeek)
                                }
                            }

                            items((1..7).toList(), key = { "week_day_$it" }) { day ->
                                val dayMeals = meals.filter { it.dayOfWeek == day }
                                WeekOverviewDayCard(
                                    weekKey = weekKey,
                                    day = day,
                                    dayMeals = dayMeals,
                                    onSelectDay = {
                                        onSelectDay(day)
                                        onViewModeChange(PlannerViewMode.DAY)
                                    },
                                    onAddToSlot = { slot -> onAddMeal(day, slot) },
                                    onOpenMeal = onOpenDetail,
                                    onMoveMeal = onMoveMeal,
                                    onDeleteMeal = { mealPendingDelete = it }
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
private fun EmptyWeekBanner(onLoadSampleWeek: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Image(
                painter = painterResource(id = R.drawable.img_culinary_hero),
                contentDescription = "Inspiracja kulinarna",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Ten tydzień jest jeszcze pusty",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Dodaj własne dania lub wczytaj gotowy jadłospis startowy (m.in. Kotlet Schabowy, Zupę pomidorową i Owsiankę).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onLoadSampleWeek,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Wypełnij przykładowym jadłospisem")
            }
        }
    }
}

@Composable
private fun WeekOverviewDayCard(
    weekKey: String,
    day: Int,
    dayMeals: List<PlannedMeal>,
    onSelectDay: () -> Unit,
    onAddToSlot: (MealSlot) -> Unit,
    onOpenMeal: (PlannedMeal) -> Unit,
    onMoveMeal: (PlannedMeal) -> Unit,
    onDeleteMeal: (PlannedMeal) -> Unit,
) {
    val isToday = weekKey == WeekUtils.currentWeekKey() && day == WeekUtils.todayDayOfWeek()

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isToday) 1.5.dp else 1.dp,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectDay() }
                    .padding(vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = WeekUtils.dayNamePl(day),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = WeekUtils.dayDateShort(weekKey, day),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isToday) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Dziś",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                TextButton(onClick = onSelectDay) {
                    Text("Otwórz dzień")
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            MealSlot.entries.forEach { slot ->
                val slotMeals = dayMeals.filter { it.mealSlot == slot }
                if (slotMeals.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onAddToSlot(slot) }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SlotBadge(slot = slot)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Brak — dotknij, aby dodać",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Dodaj ${slot.labelPl}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    slotMeals.forEach { meal ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenMeal(meal) }
                                .padding(vertical = 6.dp, horizontal = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                SlotBadge(slot = slot)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = meal.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${meal.servings} ${portionWordPl(meal.servings)} • ${meal.ingredients.size} składników",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(
                                    onClick = { onMoveMeal(meal) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.DriveFileMove,
                                        contentDescription = "Przenieś",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteMeal(meal) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Usuń",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MealPlannerRepository
import com.example.model.IngredientItem
import com.example.model.MealSlot
import com.example.model.PlannedMeal
import com.example.model.SavedRecipe
import com.example.model.ShoppingCategory
import com.example.model.ShoppingItem
import com.example.model.WeekUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PlannerViewMode {
    DAY,
    WEEK
}

class MealPlannerViewModel(
    private val repository: MealPlannerRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _selectedWeekKey = MutableStateFlow(WeekUtils.currentWeekKey())
    val selectedWeekKey: StateFlow<String> = _selectedWeekKey.asStateFlow()

    private val _selectedDayOfWeek = MutableStateFlow(WeekUtils.todayDayOfWeek())
    val selectedDayOfWeek: StateFlow<Int> = _selectedDayOfWeek.asStateFlow()

    private val _plannerViewMode = MutableStateFlow(PlannerViewMode.DAY)
    val plannerViewMode: StateFlow<PlannerViewMode> = _plannerViewMode.asStateFlow()

    private val _recipeSearchQuery = MutableStateFlow("")
    val recipeSearchQuery: StateFlow<String> = _recipeSearchQuery.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureStarterDataIfNeeded(currentUserId, _selectedWeekKey.value)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val mealsState: StateFlow<UiState<List<PlannedMeal>>> = _selectedWeekKey
        .flatMapLatest { weekKey ->
            repository.observeMealsForWeek(currentUserId, weekKey)
                .map<List<PlannedMeal>, UiState<List<PlannedMeal>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.w(TAG, "Error observing meals", root)
                    emit(UiState.Error(root.localizedMessage ?: "Nie udało się wczytać jadłospisu."))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val recipesState: StateFlow<UiState<List<SavedRecipe>>> = repository.observeRecipes(currentUserId)
        .map<List<SavedRecipe>, UiState<List<SavedRecipe>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing recipes", root)
            emit(UiState.Error(root.localizedMessage ?: "Nie udało się wczytać przepisów."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val shoppingItemsState: StateFlow<UiState<List<ShoppingItem>>> = repository.observeShoppingItems(currentUserId)
        .map<List<ShoppingItem>, UiState<List<ShoppingItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing shopping items", root)
            emit(UiState.Error(root.localizedMessage ?: "Nie udało się wczytać listy zakupów."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun selectDay(dayOfWeek: Int) {
        _selectedDayOfWeek.value = dayOfWeek.coerceIn(1, 7)
    }

    fun shiftWeek(deltaWeeks: Int) {
        _selectedWeekKey.value = WeekUtils.shiftWeekKey(_selectedWeekKey.value, deltaWeeks)
    }

    fun jumpToCurrentWeek() {
        _selectedWeekKey.value = WeekUtils.currentWeekKey()
        _selectedDayOfWeek.value = WeekUtils.todayDayOfWeek()
    }

    fun setPlannerViewMode(mode: PlannerViewMode) {
        _plannerViewMode.value = mode
    }

    fun setRecipeSearchQuery(query: String) {
        _recipeSearchQuery.value = query
    }

    fun loadSampleWeek() {
        viewModelScope.launch {
            val result = repository.loadSampleWeek(currentUserId, _selectedWeekKey.value)
            emitFeedback(result, "Załadowano przykładowy jadłospis na ten tydzień")
        }
    }

    fun saveMeal(meal: PlannedMeal, alsoSaveToRecipes: Boolean) {
        viewModelScope.launch {
            val isNew = meal.id.isBlank()
            val result = repository.saveMeal(meal, alsoSaveToRecipes)
            val msg = if (isNew) "Dodano posiłek: ${meal.title}" else "Zapisano zmiany: ${meal.title}"
            emitFeedback(result, msg)
        }
    }

    fun deleteMeal(meal: PlannedMeal) {
        viewModelScope.launch {
            val result = repository.deleteMeal(meal.id)
            emitFeedback(result, "Usunięto posiłek: ${meal.title}")
        }
    }

    fun updateServings(meal: PlannedMeal, delta: Int) {
        val next = (meal.servings + delta).coerceIn(1, 20)
        if (next == meal.servings) return
        viewModelScope.launch {
            val result = repository.updateMealServings(meal.id, next)
            if (result.isFailure) {
                _snackbarMessages.emit("Nie udało się zmienić liczby porcji.")
            }
        }
    }

    fun toggleIngredientMissing(meal: PlannedMeal, index: Int) {
        viewModelScope.launch {
            val result = repository.toggleIngredientMissing(meal, index)
            if (result.isFailure) {
                _snackbarMessages.emit("Nie udało się zaktualizować składnika.")
            }
        }
    }

    fun addSingleIngredientToShoppingList(
        meal: PlannedMeal,
        ingredient: IngredientItem,
    ) {
        val currentShopping = (shoppingItemsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            val result = repository.addIngredientToShoppingList(
                ingredient = ingredient,
                servings = meal.servings,
                baseServings = meal.baseServings,
                sourceMealTitle = meal.title,
                existingItems = currentShopping
            )
            emitFeedback(result, "Dodano „${ingredient.name}” do listy zakupów")
        }
    }

    fun addMissingFromMealToShoppingList(meal: PlannedMeal, onlyMarkedMissing: Boolean) {
        val currentShopping = (shoppingItemsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            val result = repository.addMissingIngredientsFromMeal(
                meal = meal,
                onlyMarkedMissing = onlyMarkedMissing,
                existingItems = currentShopping
            )
            result.onSuccess { addedCount ->
                if (addedCount == 0) {
                    _snackbarMessages.emit("Brak składników do dodania")
                } else {
                    _snackbarMessages.emit("Dodano $addedCount składników z „${meal.title}” do zakupów")
                }
            }.onFailure {
                _snackbarMessages.emit("Nie udało się dodać składników do listy zakupów.")
            }
        }
    }

    fun addWeekMissingToShoppingList(onlyMarkedMissing: Boolean) {
        val weekMeals = (mealsState.value as? UiState.Success)?.data ?: emptyList()
        val currentShopping = (shoppingItemsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            val result = repository.addAllMissingFromWeek(
                meals = weekMeals,
                onlyMarkedMissing = onlyMarkedMissing,
                existingItems = currentShopping
            )
            result.onSuccess { count ->
                if (count == 0) {
                    _snackbarMessages.emit(
                        if (onlyMarkedMissing) "Żaden składnik nie jest oznaczony jako brakujący"
                        else "Brak zaplanowanych posiłków w tym tygodniu"
                    )
                } else {
                    _snackbarMessages.emit("Dodano $count pozycji z planu tygodnia do listy zakupów")
                }
            }.onFailure {
                _snackbarMessages.emit("Błąd podczas uzupełniania listy zakupów.")
            }
        }
    }

    fun moveOrCopyMeal(
        meal: PlannedMeal,
        targetWeekKey: String,
        targetDay: Int,
        targetSlot: MealSlot,
        copyInsteadOfMove: Boolean,
        swapTargetMeal: PlannedMeal?,
    ) {
        viewModelScope.launch {
            val result = repository.moveOrCopyMeal(
                meal = meal,
                targetWeekKey = targetWeekKey,
                targetDay = targetDay,
                targetSlot = targetSlot,
                copyInsteadOfMove = copyInsteadOfMove,
                swapTargetMeal = swapTargetMeal
            )
            val actionWord = when {
                copyInsteadOfMove -> "Skopiowano"
                swapTargetMeal != null -> "Zamieniono miejsca"
                else -> "Przeniesiono"
            }
            emitFeedback(
                result,
                "$actionWord: ${meal.title} → ${WeekUtils.dayNamePl(targetDay)} (${targetSlot.labelPl})"
            )
        }
    }

    fun addManualShoppingItem(
        name: String,
        amount: Double,
        unit: String,
        category: ShoppingCategory,
    ) {
        viewModelScope.launch {
            val result = repository.addManualShoppingItem(name, amount, unit, category)
            emitFeedback(result, "Dodano do zakupów: $name")
        }
    }

    fun toggleShoppingItem(item: ShoppingItem) {
        viewModelScope.launch {
            val result = repository.toggleShoppingItem(item)
            if (result.isFailure) {
                _snackbarMessages.emit("Nie udało się zaktualizować pozycji.")
            }
        }
    }

    fun deleteShoppingItem(item: ShoppingItem) {
        viewModelScope.launch {
            val result = repository.deleteShoppingItem(item.id)
            emitFeedback(result, "Usunięto: ${item.name}")
        }
    }

    fun clearCheckedShoppingItems() {
        val items = (shoppingItemsState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            val result = repository.clearCheckedShoppingItems(items)
            emitFeedback(result, "Wyczyszczono kupione produkty")
        }
    }

    fun toggleRecipeFavorite(recipe: SavedRecipe) {
        viewModelScope.launch {
            repository.toggleRecipeFavorite(recipe)
        }
    }

    fun deleteRecipe(recipe: SavedRecipe) {
        viewModelScope.launch {
            val result = repository.deleteRecipe(recipe.id)
            emitFeedback(result, "Usunięto przepis: ${recipe.title}")
        }
    }

    fun planRecipeToWeek(
        recipe: SavedRecipe,
        dayOfWeek: Int,
        slot: MealSlot,
        servings: Int,
    ) {
        viewModelScope.launch {
            val result = repository.planRecipeToWeek(
                recipe = recipe,
                weekKey = _selectedWeekKey.value,
                dayOfWeek = dayOfWeek,
                slot = slot,
                servings = servings
            )
            emitFeedback(
                result,
                "Zaplanowano „${recipe.title}” na ${WeekUtils.dayNamePl(dayOfWeek)} (${slot.labelPl})"
            )
        }
    }

    private suspend fun <T> emitFeedback(result: Result<T>, successMessage: String) {
        if (result.isSuccess) {
            _snackbarMessages.emit(successMessage)
        } else {
            val err = result.exceptionOrNull()?.localizedMessage ?: "Wystąpił błąd zapisu."
            _snackbarMessages.emit(err)
        }
    }

    private companion object {
        const val TAG = "MealPlannerVM"
    }
}

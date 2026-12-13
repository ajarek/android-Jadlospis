package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.MealPlannerRepository
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.model.MealSlot
import com.example.model.PlannedMeal
import com.example.ui.MealPlannerViewModel
import com.example.ui.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.RecipesScreen
import com.example.ui.screens.ShoppingListScreen
import com.example.ui.sheets.MealDetailCookingSheet
import com.example.ui.sheets.MealEditorSheet
import com.example.ui.sheets.MoveOrCopyMealSheet
import com.example.ui.theme.JadlospisTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JadlospisTheme {
                AppNavigation()
            }
        }
    }
}

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    PLANNER("Jadłospis", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "tab_planner"),
    SHOPPING("Zakupy", Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart, "tab_shopping"),
    RECIPES("Przepisy", Icons.AutoMirrored.Rounded.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "tab_recipes"),
}

@Composable
fun AppNavigation() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            JadlospisMainShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JadlospisMainShell(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
) {
    val viewModel: MealPlannerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MealPlannerViewModel(
                    repository = MealPlannerRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val weekKey by viewModel.selectedWeekKey.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDayOfWeek.collectAsStateWithLifecycle()
    val viewMode by viewModel.plannerViewMode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.recipeSearchQuery.collectAsStateWithLifecycle()
    val mealsState by viewModel.mealsState.collectAsStateWithLifecycle()
    val recipesState by viewModel.recipesState.collectAsStateWithLifecycle()
    val shoppingState by viewModel.shoppingItemsState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var activeTab by remember { mutableStateOf(AppTab.PLANNER) }
    var showAccountDialog by remember { mutableStateOf(false) }

    // Sheet states
    var detailMealId by remember { mutableStateOf<String?>(null) }
    var editorMeal by remember { mutableStateOf<PlannedMeal?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editorDefaultDay by remember { mutableStateOf(selectedDay) }
    var editorDefaultSlot by remember { mutableStateOf(MealSlot.OBIAD) }
    var moveMeal by remember { mutableStateOf<PlannedMeal?>(null) }

    val allWeekMeals = (mealsState as? UiState.Success)?.data ?: emptyList()
    val savedRecipes = (recipesState as? UiState.Success)?.data ?: emptyList()
    val shoppingPendingCount = ((shoppingState as? UiState.Success)?.data ?: emptyList()).count { !it.checked }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text("Konto Google") },
            text = {
                Column {
                    if (!userDisplayName.isNullOrBlank()) {
                        Text(userDisplayName, style = MaterialTheme.typography.titleMedium)
                    }
                    if (!userEmail.isNullOrBlank()) {
                        Text(
                            userEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Twój jadłospis, przepisy i lista zakupów są synchronizowane w chmurze.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAccountDialog = false
                        signOutUser(credentialManager, scope)
                    },
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Wyloguj się")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("Zamknij")
                }
            }
        )
    }

    // Live-observed detail sheet so scaling/toggles reflect immediately
    val liveDetailMeal = detailMealId?.let { id -> allWeekMeals.firstOrNull { it.id == id } }
    if (liveDetailMeal != null) {
        MealDetailCookingSheet(
            meal = liveDetailMeal,
            onDismiss = { detailMealId = null },
            onEdit = {
                editorMeal = liveDetailMeal
                editorDefaultDay = liveDetailMeal.dayOfWeek
                editorDefaultSlot = liveDetailMeal.mealSlot
                showEditor = true
            },
            onServingsDelta = { delta -> viewModel.updateServings(liveDetailMeal, delta) },
            onToggleIngredientMissing = { idx -> viewModel.toggleIngredientMissing(liveDetailMeal, idx) },
            onAddIngredientToShopping = { ing -> viewModel.addSingleIngredientToShoppingList(liveDetailMeal, ing) },
            onAddMissingToShopping = { viewModel.addMissingFromMealToShoppingList(liveDetailMeal, true) }
        )
    }

    if (showEditor) {
        MealEditorSheet(
            initialMeal = editorMeal,
            weekKey = weekKey,
            defaultDay = editorDefaultDay,
            defaultSlot = editorDefaultSlot,
            savedRecipes = savedRecipes,
            onDismiss = { showEditor = false },
            onSave = { model, alsoSaveToRecipes ->
                viewModel.saveMeal(model, alsoSaveToRecipes)
                showEditor = false
            }
        )
    }

    val targetMoveMeal = moveMeal
    if (targetMoveMeal != null) {
        MoveOrCopyMealSheet(
            meal = targetMoveMeal,
            currentWeekMeals = allWeekMeals,
            onDismiss = { moveMeal = null },
            onConfirm = { targetWeek, targetDay, targetSlot, copyInstead, swapTarget ->
                viewModel.moveOrCopyMeal(
                    meal = targetMoveMeal,
                    targetWeekKey = targetWeek,
                    targetDay = targetDay,
                    targetSlot = targetSlot,
                    copyInsteadOfMove = copyInstead,
                    swapTargetMeal = swapTarget
                )
                moveMeal = null
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Text(
                            text = "Jadłospis",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { showAccountDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Konto użytkownika",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            },
            floatingActionButton = {
                if (activeTab == AppTab.PLANNER) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editorMeal = null
                            editorDefaultDay = selectedDay
                            editorDefaultSlot = MealSlot.OBIAD
                            showEditor = true
                        },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Nowy posiłek") },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_meal")
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        shoppingPendingCount = shoppingPendingCount
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        shoppingPendingCount = shoppingPendingCount
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        AppTab.PLANNER -> PlannerScreen(
                            weekKey = weekKey,
                            selectedDay = selectedDay,
                            viewMode = viewMode,
                            mealsState = mealsState,
                            onSelectDay = viewModel::selectDay,
                            onShiftWeek = viewModel::shiftWeek,
                            onJumpToCurrentWeek = viewModel::jumpToCurrentWeek,
                            onViewModeChange = viewModel::setPlannerViewMode,
                            onLoadSampleWeek = viewModel::loadSampleWeek,
                            onAddMeal = { day, slot ->
                                editorMeal = null
                                editorDefaultDay = day
                                editorDefaultSlot = slot
                                showEditor = true
                            },
                            onOpenDetail = { meal -> detailMealId = meal.id },
                            onEditMeal = { meal ->
                                editorMeal = meal
                                editorDefaultDay = meal.dayOfWeek
                                editorDefaultSlot = meal.mealSlot
                                showEditor = true
                            },
                            onMoveMeal = { meal -> moveMeal = meal },
                            onDeleteMeal = viewModel::deleteMeal,
                            onServingsDelta = viewModel::updateServings,
                            onToggleIngredientMissing = viewModel::toggleIngredientMissing,
                            onAddIngredientToShopping = viewModel::addSingleIngredientToShoppingList,
                            onAddMissingToShopping = { meal ->
                                viewModel.addMissingFromMealToShoppingList(meal, onlyMarkedMissing = true)
                            }
                        )

                        AppTab.SHOPPING -> ShoppingListScreen(
                            shoppingState = shoppingState,
                            onToggleItem = viewModel::toggleShoppingItem,
                            onDeleteItem = viewModel::deleteShoppingItem,
                            onClearChecked = viewModel::clearCheckedShoppingItems,
                            onAddWeekMissing = viewModel::addWeekMissingToShoppingList,
                            onAddManualItem = viewModel::addManualShoppingItem
                        )

                        AppTab.RECIPES -> RecipesScreen(
                            recipesState = recipesState,
                            searchQuery = searchQuery,
                            selectedDayForPlanning = selectedDay,
                            onSearchQueryChange = viewModel::setRecipeSearchQuery,
                            onToggleFavorite = viewModel::toggleRecipeFavorite,
                            onDeleteRecipe = viewModel::deleteRecipe,
                            onPlanRecipe = { recipe, day, slot, servings ->
                                viewModel.planRecipeToWeek(recipe, day, slot, servings)
                                viewModel.selectDay(day)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    shoppingPendingCount: Int,
) {
    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == AppTab.SHOPPING && shoppingPendingCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (shoppingPendingCount > 99) "99+" else shoppingPendingCount.toString())
                }
            }
        ) {
            Icon(imageVector = iconVector, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = iconVector, contentDescription = tab.label)
    }
}

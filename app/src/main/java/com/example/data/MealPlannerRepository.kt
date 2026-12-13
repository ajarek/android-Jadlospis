package com.example.data

import android.content.Context
import com.example.R
import com.example.model.IngredientItem
import com.example.model.MealSlot
import com.example.model.PlannedMeal
import com.example.model.SavedRecipe
import com.example.model.ShoppingCategory
import com.example.model.ShoppingItem
import com.example.model.StarterMeals
import com.example.model.guessShoppingCategory
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

class MealPlannerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Użytkownik musi być zalogowany przez Google.")
    }

    private fun mealsCollection(userId: String) =
        db.collection("users").document(userId).collection("meals")

    private fun recipesCollection(userId: String) =
        db.collection("users").document(userId).collection("recipes")

    private fun shoppingCollection(userId: String) =
        db.collection("users").document(userId).collection("shopping_items")

    fun observeMealsForWeek(userId: String, weekKey: String): Flow<List<PlannedMeal>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Niezgodność użytkownika sesji." }
        val path = "users/$uid/meals"
        emitAll(
            mealsCollection(uid)
                .whereEqualTo("weekKey", weekKey)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PlannedMeal::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy({ it.dayOfWeek }, { it.mealSlot.sortOrder }, { it.title }))
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecipes(userId: String): Flow<List<SavedRecipe>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Niezgodność użytkownika sesji." }
        val path = "users/$uid/recipes"
        emitAll(
            recipesCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedRecipe::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareByDescending<SavedRecipe> { it.favorite }.thenBy { it.title })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeShoppingItems(userId: String): Flow<List<ShoppingItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Niezgodność użytkownika sesji." }
        val path = "users/$uid/shopping_items"
        emitAll(
            shoppingCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ShoppingItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<ShoppingItem> { it.checked }
                            .thenBy { it.categoryEnum.sortOrder }
                            .thenBy { it.name.lowercase() }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureStarterDataIfNeeded(userId: String, currentWeekKey: String): Result<Unit> {
        val userDocPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Niezgodność użytkownika sesji." }
            val userDocRef = db.collection("users").document(uid)
            val snapshot = userDocRef.get().await()
            if (snapshot.exists()) {
                return Result.success(Unit)
            }

            val batch = db.batch()
            batch.set(
                userDocRef,
                mapOf(
                    "userId" to uid,
                    "seededStarter" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            StarterMeals.starterMealsForWeek(uid, currentWeekKey).forEach { meal ->
                val ref = mealsCollection(uid).document()
                batch.set(ref, buildMealCreatePayload(uid, meal))
            }

            StarterMeals.starterRecipes(uid).forEach { recipe ->
                val ref = recipesCollection(uid).document()
                batch.set(ref, buildRecipeCreatePayload(uid, recipe))
            }

            // Seed 3 initial missing items from Kotlet Schabowy so shopping list is immediately useful
            listOf(
                Triple("bułka tarta", 80.0, "g") to "Kotlet Schabowy",
                Triple("ziemniaki", 500.0, "g") to "Kotlet Schabowy",
                Triple("surówka", 250.0, "g") to "Kotlet Schabowy",
            ).forEach { (itemTriple, mealTitle) ->
                val (name, amount, unit) = itemTriple
                val ref = shoppingCollection(uid).document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "name" to name,
                        "amount" to amount,
                        "unit" to unit,
                        "category" to guessShoppingCategory(name).name,
                        "checked" to false,
                        "sourceMealTitle" to mealTitle,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocPath)
            Result.failure(e)
        }
    }

    suspend fun loadSampleWeek(userId: String, weekKey: String): Result<Unit> {
        val path = "users/$userId/meals"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Niezgodność użytkownika sesji." }
            val batch = db.batch()
            StarterMeals.starterMealsForWeek(uid, weekKey).forEach { meal ->
                val ref = mealsCollection(uid).document()
                batch.set(ref, buildMealCreatePayload(uid, meal))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMeal(meal: PlannedMeal, alsoSaveToRecipes: Boolean): Result<Unit> {
        val cleanTitle = meal.title.trim().take(120)
        require(cleanTitle.isNotEmpty()) { "Nazwa potrawy nie może być pusta." }
        val cleanIngredients = meal.ingredients
            .filter { it.name.trim().isNotEmpty() }
            .take(40)
            .map { it.copy(name = it.name.trim().take(100), unit = it.unit.trim().take(30), amount = it.amount.coerceAtLeast(0.0)) }

        var path = "users/${auth.currentUser?.uid ?: "unknown"}/meals"
        return try {
            val uid = requireUserId()
            val normalizedMeal = meal.copy(
                userId = uid,
                title = cleanTitle,
                dayOfWeek = meal.dayOfWeek.coerceIn(1, 7),
                servings = meal.servings.coerceIn(1, 20),
                baseServings = meal.baseServings.coerceIn(1, 20),
                prepMinutes = meal.prepMinutes.coerceIn(0, 600),
                ingredients = cleanIngredients,
                recipe = meal.recipe.trim().take(5000),
                notes = meal.notes.trim().take(500),
            )

            if (normalizedMeal.id.isBlank()) {
                val docRef = mealsCollection(uid).document()
                path = docRef.path
                docRef.set(buildMealCreatePayload(uid, normalizedMeal)).await()
            } else {
                val docRef = mealsCollection(uid).document(normalizedMeal.id)
                path = docRef.path
                val updateMap = mutableMapOf<String, Any>(
                    "weekKey" to normalizedMeal.weekKey.take(16),
                    "dayOfWeek" to normalizedMeal.dayOfWeek,
                    "slot" to normalizedMeal.mealSlot.name,
                    "title" to normalizedMeal.title,
                    "servings" to normalizedMeal.servings,
                    "baseServings" to normalizedMeal.baseServings,
                    "prepMinutes" to normalizedMeal.prepMinutes,
                    "ingredients" to normalizedMeal.ingredients.map { it.toFirestoreMap() },
                    "recipe" to normalizedMeal.recipe,
                    "notes" to normalizedMeal.notes,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updateMap).await()
            }

            if (alsoSaveToRecipes) {
                val recipeRef = recipesCollection(uid).document()
                val recipeModel = SavedRecipe(
                    userId = uid,
                    title = normalizedMeal.title,
                    defaultSlot = normalizedMeal.mealSlot.name,
                    baseServings = normalizedMeal.baseServings,
                    prepMinutes = normalizedMeal.prepMinutes,
                    ingredients = normalizedMeal.ingredients.map { it.copy(missing = false) },
                    recipe = normalizedMeal.recipe,
                    favorite = false
                )
                recipeRef.set(buildRecipeCreatePayload(uid, recipeModel)).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (meal.id.isBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMeal(mealId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unknown"}/meals/$mealId"
        return try {
            val uid = requireUserId()
            require(mealId.isNotBlank()) { "Brak ID posiłku do usunięcia." }
            val docRef = mealsCollection(uid).document(mealId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMealServings(mealId: String, newServings: Int): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unknown"}/meals/$mealId"
        return try {
            val uid = requireUserId()
            require(mealId.isNotBlank()) { "Brak ID posiłku." }
            val clamped = newServings.coerceIn(1, 20)
            val docRef = mealsCollection(uid).document(mealId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "servings" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleIngredientMissing(meal: PlannedMeal, index: Int): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unknown"}/meals/${meal.id}"
        return try {
            val uid = requireUserId()
            require(meal.id.isNotBlank()) { "Brak ID posiłku." }
            if (index !in meal.ingredients.indices) return Result.success(Unit)
            val updatedList = meal.ingredients.mapIndexed { idx, ing ->
                if (idx == index) ing.copy(missing = !ing.missing) else ing
            }
            val docRef = mealsCollection(uid).document(meal.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "ingredients" to updatedList.map { it.toFirestoreMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun moveOrCopyMeal(
        meal: PlannedMeal,
        targetWeekKey: String,
        targetDay: Int,
        targetSlot: MealSlot,
        copyInsteadOfMove: Boolean,
        swapTargetMeal: PlannedMeal? = null,
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unknown"}/meals"
        return try {
            val uid = requireUserId()
            val clampedDay = targetDay.coerceIn(1, 7)
            val cleanWeek = targetWeekKey.take(16)
            val batch = db.batch()

            if (copyInsteadOfMove) {
                val newRef = mealsCollection(uid).document()
                val copied = meal.copy(
                    id = "",
                    userId = uid,
                    weekKey = cleanWeek,
                    dayOfWeek = clampedDay,
                    slot = targetSlot.name
                )
                batch.set(newRef, buildMealCreatePayload(uid, copied))
            } else {
                require(meal.id.isNotBlank()) { "Brak ID posiłku do przeniesienia." }
                val sourceRef = mealsCollection(uid).document(meal.id)
                batch.update(
                    sourceRef,
                    mapOf(
                        "weekKey" to cleanWeek,
                        "dayOfWeek" to clampedDay,
                        "slot" to targetSlot.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (swapTargetMeal != null && swapTargetMeal.id.isNotBlank() && swapTargetMeal.id != meal.id) {
                    val targetRef = mealsCollection(uid).document(swapTargetMeal.id)
                    batch.update(
                        targetRef,
                        mapOf(
                            "weekKey" to meal.weekKey.take(16),
                            "dayOfWeek" to meal.dayOfWeek.coerceIn(1, 7),
                            "slot" to meal.mealSlot.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addIngredientToShoppingList(
        ingredient: IngredientItem,
        servings: Int,
        baseServings: Int,
        sourceMealTitle: String,
        existingItems: List<ShoppingItem>,
    ): Result<Unit> {
        return addIngredientsBatchToShoppingList(
            itemsToAdd = listOf(
                Triple(
                    ingredient.name,
                    ingredient.scaledAmount(servings, baseServings),
                    ingredient.unit
                ) to sourceMealTitle
            ),
            existingItems = existingItems
        ).map { Unit }
    }

    suspend fun addMissingIngredientsFromMeal(
        meal: PlannedMeal,
        onlyMarkedMissing: Boolean,
        existingItems: List<ShoppingItem>,
    ): Result<Int> {
        val candidates = if (onlyMarkedMissing && meal.ingredients.any { it.missing }) {
            meal.ingredients.filter { it.missing }
        } else {
            meal.ingredients
        }
        val payload = candidates.map { ing ->
            Triple(
                ing.name,
                ing.scaledAmount(meal.servings, meal.baseServings),
                ing.unit
            ) to meal.title
        }
        return addIngredientsBatchToShoppingList(payload, existingItems)
    }

    suspend fun addAllMissingFromWeek(
        meals: List<PlannedMeal>,
        onlyMarkedMissing: Boolean,
        existingItems: List<ShoppingItem>,
    ): Result<Int> {
        val list = mutableListOf<Pair<Triple<String, Double, String>, String>>()
        meals.forEach { meal ->
            val picked = if (onlyMarkedMissing) {
                meal.ingredients.filter { it.missing }
            } else {
                meal.ingredients
            }
            picked.forEach { ing ->
                list += Triple(
                    ing.name,
                    ing.scaledAmount(meal.servings, meal.baseServings),
                    ing.unit
                ) to meal.title
            }
        }
        return addIngredientsBatchToShoppingList(list, existingItems)
    }

    private suspend fun addIngredientsBatchToShoppingList(
        itemsToAdd: List<Pair<Triple<String, Double, String>, String>>,
        existingItems: List<ShoppingItem>,
    ): Result<Int> {
        val path = "users/${auth.currentUser?.uid ?: "unknown"}/shopping_items"
        return try {
            val uid = requireUserId()
            if (itemsToAdd.isEmpty()) return Result.success(0)

            // Aggregate incoming items by lowercase (name + unit)
            data class Aggregated(
                val displayName: String,
                var amount: Double,
                val unit: String,
                val sources: MutableSet<String>,
            )

            val grouped = linkedMapOf<String, Aggregated>()
            itemsToAdd.forEach { (triple, source) ->
                val cleanName = triple.first.trim().take(120)
                if (cleanName.isEmpty()) return@forEach
                val cleanUnit = triple.third.trim().take(30)
                val key = "${cleanName.lowercase()}|${cleanUnit.lowercase()}"
                val existingAgg = grouped[key]
                if (existingAgg == null) {
                    grouped[key] = Aggregated(
                        displayName = cleanName,
                        amount = triple.second.coerceAtLeast(0.0),
                        unit = cleanUnit,
                        sources = mutableSetOf<String>().apply { if (source.isNotBlank()) add(source) }
                    )
                } else {
                    existingAgg.amount += triple.second.coerceAtLeast(0.0)
                    if (source.isNotBlank()) existingAgg.sources.add(source)
                }
            }

            val batch = db.batch()
            var count = 0
            grouped.forEach { (key, agg) ->
                val matchingExisting = existingItems.firstOrNull { item ->
                    !item.checked &&
                        "${item.name.trim().lowercase()}|${item.unit.trim().lowercase()}" == key
                }
                val roundedAmount = ((agg.amount * 100.0).roundToInt() / 100.0).coerceIn(0.0, 100000.0)
                if (matchingExisting != null && matchingExisting.id.isNotBlank()) {
                    val newAmount = ((matchingExisting.amount + roundedAmount) * 100.0).roundToInt() / 100.0
                    val mergedSource = listOf(matchingExisting.sourceMealTitle, agg.sources.joinToString(", "))
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                        .take(120)
                    val ref = shoppingCollection(uid).document(matchingExisting.id)
                    batch.update(
                        ref,
                        mapOf(
                            "amount" to newAmount.coerceIn(0.0, 100000.0),
                            "sourceMealTitle" to mergedSource,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val ref = shoppingCollection(uid).document()
                    val payload = mutableMapOf<String, Any>(
                        "userId" to uid,
                        "name" to agg.displayName,
                        "amount" to roundedAmount,
                        "unit" to agg.unit,
                        "category" to guessShoppingCategory(agg.displayName).name,
                        "checked" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    val src = agg.sources.joinToString(", ").take(120)
                    if (src.isNotBlank()) {
                        payload["sourceMealTitle"] = src
                    }
                    batch.set(ref, payload)
                }
                count++
            }

            batch.commit().await()
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addManualShoppingItem(
        name: String,
        amount: Double,
        unit: String,
        category: ShoppingCategory,
    ): Result<Unit> {
        val cleanName = name.trim().take(120)
        require(cleanName.isNotEmpty()) { "Nazwa produktu nie może być pusta." }
        var path = "users/${auth.currentUser?.uid ?: "unknown"}/shopping_items"
        return try {
            val uid = requireUserId()
            val ref = shoppingCollection(uid).document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "amount" to amount.coerceIn(0.0, 100000.0),
                    "unit" to unit.trim().take(30),
                    "category" to category.name,
                    "checked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleShoppingItem(item: ShoppingItem): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unknown"}/shopping_items/${item.id}"
        return try {
            val uid = requireUserId()
            require(item.id.isNotBlank()) { "Brak ID produktu." }
            val ref = shoppingCollection(uid).document(item.id)
            path = ref.path
            ref.update(
                mapOf(
                    "checked" to !item.checked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingItem(itemId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unknown"}/shopping_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank())
            val ref = shoppingCollection(uid).document(itemId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCheckedShoppingItems(items: List<ShoppingItem>): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unknown"}/shopping_items"
        return try {
            val uid = requireUserId()
            val checked = items.filter { it.checked && it.id.isNotBlank() }
            if (checked.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            checked.forEach { batch.delete(shoppingCollection(uid).document(it.id)) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRecipeFavorite(recipe: SavedRecipe): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unknown"}/recipes/${recipe.id}"
        return try {
            val uid = requireUserId()
            require(recipe.id.isNotBlank())
            val ref = recipesCollection(uid).document(recipe.id)
            path = ref.path
            ref.update(
                mapOf(
                    "favorite" to !recipe.favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecipe(recipeId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unknown"}/recipes/$recipeId"
        return try {
            val uid = requireUserId()
            require(recipeId.isNotBlank())
            val ref = recipesCollection(uid).document(recipeId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun planRecipeToWeek(
        recipe: SavedRecipe,
        weekKey: String,
        dayOfWeek: Int,
        slot: MealSlot,
        servings: Int,
    ): Result<Unit> {
        val meal = PlannedMeal(
            userId = recipe.userId,
            weekKey = weekKey,
            dayOfWeek = dayOfWeek,
            slot = slot.name,
            title = recipe.title,
            servings = servings.coerceIn(1, 20),
            baseServings = recipe.baseServings.coerceIn(1, 20),
            prepMinutes = recipe.prepMinutes,
            ingredients = recipe.ingredients.map { it.copy(missing = false) },
            recipe = recipe.recipe,
            notes = ""
        )
        return saveMeal(meal, alsoSaveToRecipes = false)
    }

    private fun buildMealCreatePayload(uid: String, meal: PlannedMeal): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "weekKey" to meal.weekKey.take(16),
            "dayOfWeek" to meal.dayOfWeek.coerceIn(1, 7),
            "slot" to meal.mealSlot.name,
            "title" to meal.title.trim().take(120),
            "servings" to meal.servings.coerceIn(1, 20),
            "baseServings" to meal.baseServings.coerceIn(1, 20),
            "prepMinutes" to meal.prepMinutes.coerceIn(0, 600),
            "ingredients" to meal.ingredients.take(40).map { it.toFirestoreMap() },
            "recipe" to meal.recipe.trim().take(5000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val notesClean = meal.notes.trim().take(500)
        if (notesClean.isNotEmpty()) {
            map["notes"] = notesClean
        }
        return map
    }

    private fun buildRecipeCreatePayload(uid: String, recipe: SavedRecipe): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to recipe.title.trim().take(120),
        "defaultSlot" to recipe.slotEnum.name,
        "baseServings" to recipe.baseServings.coerceIn(1, 20),
        "prepMinutes" to recipe.prepMinutes.coerceIn(0, 600),
        "ingredients" to recipe.ingredients.take(40).map { it.toFirestoreMap() },
        "recipe" to recipe.recipe.trim().take(5000),
        "favorite" to recipe.favorite,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

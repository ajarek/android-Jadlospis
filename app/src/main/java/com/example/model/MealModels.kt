package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToInt

enum class MealSlot(
    val labelPl: String,
    val shortPl: String,
    val sortOrder: Int,
) {
    SNIADANIE("Śniadanie", "Śniad.", 0),
    OBIAD("Obiad", "Obiad", 1),
    KOLACJA("Kolacja", "Kolacja", 2);

    companion object {
        fun fromRaw(raw: String?): MealSlot =
            entries.firstOrNull { it.name == raw } ?: OBIAD
    }
}

enum class ShoppingCategory(
    val labelPl: String,
    val sortOrder: Int,
) {
    WARZYWA("Warzywa i owoce", 0),
    MIESO("Mięso i ryby", 1),
    NABIAL("Nabiał i jajka", 2),
    PIECZYWO("Pieczywo i suche", 3),
    INNE("Przyprawy i inne", 4);

    companion object {
        fun fromRaw(raw: String?): ShoppingCategory =
            entries.firstOrNull { it.name == raw } ?: INNE
    }
}

@Keep
@IgnoreExtraProperties
data class IngredientItem(
    val name: String = "",
    val amount: Double = 0.0,
    val unit: String = "",
    val missing: Boolean = false,
) {
    fun scaledAmount(servings: Int, baseServings: Int): Double {
        if (amount <= 0.0) return 0.0
        val safeBase = baseServings.coerceAtLeast(1)
        val raw = amount * servings.toDouble() / safeBase.toDouble()
        return (raw * 100.0).roundToInt() / 100.0
    }

    fun formattedScaledQuantity(servings: Int, baseServings: Int): String {
        val scaled = scaledAmount(servings, baseServings)
        return formatQuantity(scaled, unit)
    }

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(100),
        "amount" to amount.coerceAtLeast(0.0),
        "unit" to unit.trim().take(30),
        "missing" to missing
    )
}

@Keep
@IgnoreExtraProperties
data class PlannedMeal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weekKey: String = "",
    val dayOfWeek: Int = 1,
    val slot: String = MealSlot.OBIAD.name,
    val title: String = "",
    val servings: Int = 2,
    val baseServings: Int = 2,
    val prepMinutes: Int = 30,
    val ingredients: List<IngredientItem> = emptyList(),
    val recipe: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val mealSlot: MealSlot
        get() = MealSlot.fromRaw(slot)

    val missingCount: Int
        get() = ingredients.count { it.missing }
}

@Keep
@IgnoreExtraProperties
data class SavedRecipe(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val defaultSlot: String = MealSlot.OBIAD.name,
    val baseServings: Int = 2,
    val prepMinutes: Int = 30,
    val ingredients: List<IngredientItem> = emptyList(),
    val recipe: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val slotEnum: MealSlot
        get() = MealSlot.fromRaw(defaultSlot)
}

@Keep
@IgnoreExtraProperties
data class ShoppingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val amount: Double = 0.0,
    val unit: String = "",
    val category: String = ShoppingCategory.INNE.name,
    val checked: Boolean = false,
    val sourceMealTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ShoppingCategory
        get() = ShoppingCategory.fromRaw(category)

    val formattedAmount: String
        get() = formatQuantity(amount, unit)
}

fun formatQuantity(amount: Double, unit: String): String {
    if (amount <= 0.0) return unit.trim()
    val rounded = (amount * 100.0).roundToInt() / 100.0
    val numText = if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        rounded.toString().trimEnd('0').trimEnd('.').replace('.', ',')
    }
    val cleanUnit = unit.trim()
    return if (cleanUnit.isEmpty()) numText else "$numText $cleanUnit"
}

fun guessShoppingCategory(ingredientName: String): ShoppingCategory {
    val lower = ingredientName.lowercase()
    return when {
        listOf(
            "schab", "kurczak", "indyk", "wołow", "wieprz", "mięs", "boczek",
            "szynk", "kiełbas", "ryb", "łosoś", "dorsz", "tuńczyk", "krewet"
        ).any { lower.contains(it) } -> ShoppingCategory.MIESO

        listOf(
            "ziemniak", "marchew", "pietrusz", "seler", "cebul", "czosn", "pomidor",
            "ogór", "papryk", "sałat", "surów", "kapust", "szpinak", "szczypior",
            "koper", "natka", "brokuł", "cukini", "bakłaż", "jabłk", "banan",
            "borów", "truskaw", "cytryn", "awokado", "rzodkiew", "por", "burak"
        ).any { lower.contains(it) } -> ShoppingCategory.WARZYWA

        listOf(
            "jaj", "mlek", "masł", "śmietan", "twaróg", "ser", "mozzarell",
            "parmezan", "jogurt", "kefir", "maślank", "feta"
        ).any { lower.contains(it) } -> ShoppingCategory.NABIAL

        listOf(
            "chleb", "bułk", "bagiet", "mąk", "makaron", "ryż", "kasz",
            "płatk", "owsian", "tortill", "grzank", "pieczyw", "drożdż"
        ).any { lower.contains(it) } -> ShoppingCategory.PIECZYWO

        else -> ShoppingCategory.INNE
    }
}

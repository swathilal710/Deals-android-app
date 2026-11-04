package com.scampy_hippos.deals.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pantry_items")
data class PantryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ingredientName: String,
    val quantity: String, // e.g., "2", "0.5" - items saved before units existed may hold "2 lbs"
    val addedAtTimestamp: Long = System.currentTimeMillis(),
    val unit: String = "" // one of PantryUnits.all, or "" for a plain count
)

/** The amount as shown to the user, e.g. "2 lb", "6", or "" when no amount was given. */
fun PantryItemEntity.amountText(): String = formatAmount(quantity, unit)

/** "2" + "lb" -> "2 lb"; either part may be blank. Also used for grocery list items typed in by hand. */
fun formatAmount(quantity: String, unit: String): String =
    listOf(quantity.trim(), unit.trim()).filter { it.isNotBlank() }.joinToString(" ")

/** Units the user can pick for a pantry item. */
object PantryUnits {
    const val NONE = ""

    val all = listOf(NONE, "g", "kg", "ml", "L", "oz", "lb", "cup", "tbsp", "tsp", "can", "bag", "box", "bottle", "pack")

    private val aliases = mapOf(
        "gram" to "g", "grams" to "g",
        "kilogram" to "kg", "kilograms" to "kg", "kgs" to "kg",
        "millilitre" to "ml", "milliliter" to "ml", "millilitres" to "ml", "milliliters" to "ml",
        "l" to "L", "litre" to "L", "liter" to "L", "litres" to "L", "liters" to "L",
        "ounce" to "oz", "ounces" to "oz",
        "lbs" to "lb", "pound" to "lb", "pounds" to "lb",
        "cups" to "cup",
        "tablespoon" to "tbsp", "tablespoons" to "tbsp",
        "teaspoon" to "tsp", "teaspoons" to "tsp",
        "cans" to "can", "bags" to "bag", "boxes" to "box", "bottles" to "bottle",
        "packs" to "pack", "package" to "pack", "packages" to "pack"
    )

    /** Shown in the unit picker; NONE reads as "No unit". */
    fun label(unit: String): String = if (unit == NONE) "No unit" else unit

    /** The unit [text] names ("lbs" -> "lb", "Cups" -> "cup"), or null if it isn't one we know. */
    fun match(text: String): String? {
        val word = text.trim()
        all.firstOrNull { it.isNotEmpty() && it == word }?.let { return it }
        val lower = word.lowercase()
        return all.firstOrNull { it.isNotEmpty() && it.lowercase() == lower } ?: aliases[lower]
    }

    /**
     * Splits a written amount ("2 lbs", "3cans", a recipe's "3/4 cup" or "1 1/2 cups") into
     * ("2", "lb"). Anything else ("Leftovers", "a pinch") comes back unchanged with no unit.
     */
    fun splitAmount(text: String): Pair<String, String> {
        val trimmed = text.trim()
        val parts = Regex("""^(\d+(?:[.,/]\d+)?(?:\s+\d+/\d+)?)\s*(\D.*)$""").find(trimmed) ?: return trimmed to NONE
        val unit = match(parts.groupValues[2]) ?: return trimmed to NONE
        return parts.groupValues[1] to unit
    }
}

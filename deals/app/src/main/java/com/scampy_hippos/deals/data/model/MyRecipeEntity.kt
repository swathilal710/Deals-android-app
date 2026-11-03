package com.scampy_hippos.deals.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A recipe the user wrote themselves (Recipes hub -> My Recipes). Device-only, like cart and favourites. */
@Entity(tableName = "my_recipes")
data class MyRecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "",
    val ingredients: List<LocalIngredient> = emptyList(),
    /** One step per line, like TheMealDB's instructions, so the Recipe screen numbers them the same way. */
    val instructions: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

private const val MY_RECIPE_PREFIX = "my_"

/** My Recipes share the Recipe screen with TheMealDB recipes; this prefix keeps their ids apart. */
fun myRecipeMealId(id: Long): String = "$MY_RECIPE_PREFIX$id"

/** The My Recipes id behind a Recipe-screen id, or null for a TheMealDB recipe. */
fun myRecipeIdOf(mealId: String): Long? =
    mealId.takeIf { it.startsWith(MY_RECIPE_PREFIX) }?.removePrefix(MY_RECIPE_PREFIX)?.toLongOrNull()

/** The shape the Recipe screen shows. */
fun MyRecipeEntity.toFavoriteEntity(): FavoriteRecipeEntity = FavoriteRecipeEntity(
    mealId = myRecipeMealId(id),
    title = title,
    thumbnail = "",
    category = category.ifBlank { "Unknown" },
    area = "",
    instructions = instructions,
    ingredients = ingredients
)

/** What the add / edit form holds. [cleaned] is what gets saved. */
data class MyRecipeDraft(
    val title: String = "",
    val category: String = "",
    val ingredients: List<LocalIngredient> = listOf(LocalIngredient("", "")),
    val instructions: String = ""
) {
    /** A recipe needs a name; everything else is optional. */
    val canSave: Boolean get() = title.isNotBlank()

    /** Trimmed, with empty ingredient rows and blank lines in the steps dropped. */
    fun cleaned(): MyRecipeDraft = MyRecipeDraft(
        title = title.trim(),
        category = category.trim(),
        ingredients = ingredients
            .map { LocalIngredient(it.name.trim(), it.measure.trim()) }
            .filter { it.name.isNotEmpty() },
        instructions = instructions.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
    )

    companion object {
        fun from(recipe: MyRecipeEntity) = MyRecipeDraft(
            title = recipe.title,
            category = recipe.category,
            ingredients = recipe.ingredients.ifEmpty { listOf(LocalIngredient("", "")) },
            instructions = recipe.instructions
        )
    }
}

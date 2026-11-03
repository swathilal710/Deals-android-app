package com.scampy_hippos.deals.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One entry on the cover app's Notifications screen: every push notification ("You have a new
 * recipe suggestion") adds one, with a random TheMealDB recipe. Device-only, like cart and favourites.
 * A blank [mealId] means the recipe hasn't been fetched yet (e.g. the phone was offline).
 */
@Entity(tableName = "recipe_notifications")
data class RecipeNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val receivedAt: Long = System.currentTimeMillis(),
    val mealId: String = "",
    val title: String = "",
    val thumbnail: String = "",
    val category: String = "",
    val area: String = "",
    val instructions: String = "",
    val ingredients: List<LocalIngredient> = emptyList(),
    val seen: Boolean = false
) {
    val isPending: Boolean get() = mealId.isBlank()
}

/** Fills a pending suggestion with [meal], keeping when it arrived and whether it's been seen. */
fun RecipeNotificationEntity.withRecipe(meal: Meal): RecipeNotificationEntity {
    val recipe = meal.toFavoriteEntity()
    return copy(
        mealId = recipe.mealId,
        title = recipe.title,
        thumbnail = recipe.thumbnail,
        category = recipe.category,
        area = recipe.area,
        instructions = recipe.instructions,
        ingredients = recipe.ingredients
    )
}

/** The shape RecipeScreen opens. */
fun RecipeNotificationEntity.toFavoriteEntity(): FavoriteRecipeEntity = FavoriteRecipeEntity(
    mealId = mealId,
    title = title,
    thumbnail = thumbnail,
    category = category,
    area = area,
    instructions = instructions,
    ingredients = ingredients
)

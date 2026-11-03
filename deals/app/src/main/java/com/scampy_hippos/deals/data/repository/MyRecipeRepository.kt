package com.scampy_hippos.deals.data.repository

import com.scampy_hippos.deals.data.database.MyRecipeDao
import com.scampy_hippos.deals.data.model.MyRecipeDraft
import com.scampy_hippos.deals.data.model.MealType
import com.scampy_hippos.deals.data.model.MyRecipeEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Recipes the user wrote themselves. Stored on the phone only - nothing is uploaded. */
class MyRecipeRepository @Inject constructor(
    private val dao: MyRecipeDao
) {

    /** Most recently edited first. */
    val recipes: Flow<List<MyRecipeEntity>> = dao.getAll()

    suspend fun get(id: Long): MyRecipeEntity? = dao.getById(id)

    /**
     * Saves [draft] as a new recipe, or over recipe [id] when editing. Returns the saved recipe,
     * or null if the draft has no name (or the recipe being edited was deleted meanwhile).
     */
    suspend fun save(id: Long?, draft: MyRecipeDraft, now: Long = System.currentTimeMillis()): MyRecipeEntity? {
        val clean = draft.cleaned()
        if (!clean.canSave) return null

        if (id == null) {
            val recipe = MyRecipeEntity(
                title = clean.title,
                category = clean.category,
                ingredients = clean.ingredients,
                instructions = clean.instructions,
                createdAt = now,
                updatedAt = now
            )
            return recipe.copy(id = dao.insert(recipe))
        }

        val existing = dao.getById(id) ?: return null
        val updated = existing.copy(
            title = clean.title,
            category = clean.category,
            ingredients = clean.ingredients,
            instructions = clean.instructions,
            updatedAt = now
        )
        dao.update(updated)
        return updated
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    companion object {
        /**
         * My Recipes for a Search-screen query, worked out on the phone (works offline too):
         *  - a meal type ("Dessert", "Breakfast"...) -> recipes whose category is that type or one of its TheMealDB categories
         *  - an ingredient list ("eggs, rice" from "You can make...") -> recipes using the most of them
         *  - anything else -> every word appears in the name, category or ingredients; name matches first
         */
        fun matching(recipes: List<MyRecipeEntity>, query: String): List<MyRecipeEntity> {
            val q = query.trim()
            if (q.isEmpty()) return emptyList()

            MealType.fromQuery(q)?.let { type ->
                val categories = (type.categories + type.label).map { it.lowercase() }
                return recipes.filter { it.category.trim().lowercase() in categories }
            }

            RecipeRepository.parseIngredientList(q)?.let { wanted ->
                return recipes
                    .map { recipe -> recipe to wanted.count { usesIngredient(recipe, it) } }
                    .filter { it.second > 0 }
                    .sortedByDescending { it.second }   // stable, so ties keep the newest-edited first
                    .map { it.first }
            }

            val words = q.lowercase().split(Regex("\\s+"))
            val (byName, byRest) = recipes
                .filter { recipe ->
                    val text = (listOf(recipe.title, recipe.category) + recipe.ingredients.map { it.name })
                        .joinToString(" ").lowercase()
                    words.all { it in text }
                }
                .partition { recipe -> words.all { it in recipe.title.lowercase() } }
            return byName + byRest
        }

        private fun usesIngredient(recipe: MyRecipeEntity, ingredient: String): Boolean {
            val wanted = ingredient.trim().lowercase()
            if (wanted.isEmpty()) return false
            // "egg" finds "Eggs", and "large eggs" finds "eggs"
            return recipe.ingredients.any { have ->
                val name = have.name.trim().lowercase()
                name.isNotEmpty() && (wanted in name || name in wanted)
            }
        }
    }
}

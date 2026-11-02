package com.scampy_hippos.deals.data.repository

import com.scampy_hippos.deals.data.remote.MealApiService
import javax.inject.Inject
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.MealType
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.database.FavoriteRecipeDao
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow

class RecipeRepository @Inject constructor(
    private val favoriteRecipeDao: FavoriteRecipeDao,
    private val apiService: MealApiService
) {

    // Exposes real-time list of favorites directly to the UI
    val allFavorites: Flow<List<FavoriteRecipeEntity>> = favoriteRecipeDao.getAllFavorites()

    fun checkIsFavorite(mealId: String): Flow<Boolean> {
        return favoriteRecipeDao.isRecipeFavorite(mealId)
    }

    suspend fun saveToFavorites(recipe: FavoriteRecipeEntity) {
        favoriteRecipeDao.insertFavorite(recipe)
    }

    suspend fun removeFromFavorites(mealId: String) {
        favoriteRecipeDao.deleteFavoriteById(mealId)
    }

    /**
     * Recipes whose name matches [keyword], followed by recipes that use it as an ingredient.
     * Both searches run at once; if only one of them fails, the other's results are still returned.
     * Ingredient matches only carry an id, name and thumbnail - see [lookupRecipe].
     */
    suspend fun searchRecipes(keyword: String): List<Meal> = coroutineScope {
        val byName = async { runCatching { apiService.searchRecipes(keyword).meals.orEmpty() } }
        // TheMealDB writes multi-word ingredients with underscores ("chicken_breast")
        val ingredient = keyword.trim().lowercase().replace(Regex("\\s+"), "_")
        val byIngredient = async { runCatching { apiService.filterByIngredient(ingredient).meals.orEmpty() } }

        val nameResult = byName.await()
        val ingredientResult = byIngredient.await()
        if (nameResult.isFailure && ingredientResult.isFailure) throw nameResult.exceptionOrNull()!!

        mergeSearchResults(nameResult.getOrDefault(emptyList()), ingredientResult.getOrDefault(emptyList()))
    }

    /**
     * Up to [limit] recipes that use the most of [ingredients] (e.g. what's in the pantry, newest
     * first). TheMealDB's free filter takes one ingredient at a time, so the first few are each
     * searched and recipes are ranked by how many of them they use. Failed searches are skipped.
     * Results only carry an id, name and thumbnail - see [lookupRecipe].
     */
    suspend fun recipesUsing(ingredients: List<String>, limit: Int): List<Meal> = coroutineScope {
        val queries = ingredients
            .map { it.trim().lowercase().replace(Regex("\\s+"), "_") }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_INGREDIENT_SEARCHES)
        val perIngredient = queries
            .map { query -> async { runCatching { apiService.filterByIngredient(query).meals.orEmpty() }.getOrDefault(emptyList()) } }
            .awaitAll()
        rankByIngredientMatches(perIngredient, limit)
    }

    /**
     * Recipes for a meal type, from its TheMealDB categories mixed in turn (so Dinner isn't all
     * chicken first). Throws only if every category fails, e.g. offline.
     */
    suspend fun recipesForMealType(type: MealType): List<Meal> = coroutineScope {
        val perCategory = type.categories
            .map { category -> async { runCatching { apiService.filterByCategory(category).meals.orEmpty() } } }
            .awaitAll()
        if (perCategory.all { it.isFailure }) throw perCategory.first().exceptionOrNull()!!
        interleave(perCategory.map { it.getOrDefault(emptyList()) })
    }

    /** Up to [count] different random recipes (fewer if some requests fail). */
    suspend fun randomRecipes(count: Int): List<Meal> = coroutineScope {
        List(count) { async { runCatching { apiService.randomRecipe().meals?.firstOrNull() }.getOrNull() } }
            .awaitAll()
            .filterNotNull()
            .filter { it.idMeal.isNotBlank() }
            .distinctBy { it.idMeal }
    }

    /** The full recipe (ingredients, instructions, category...), or null if TheMealDB doesn't have it. */
    suspend fun lookupRecipe(mealId: String): Meal? =
        apiService.lookupRecipe(mealId).meals?.firstOrNull { it.idMeal.isNotBlank() }

    companion object {
        /** One from each list in turn, skipping repeats and recipes without an id. */
        fun interleave(lists: List<List<Meal>>): List<Meal> {
            val result = LinkedHashMap<String, Meal>()
            val longest = lists.maxOfOrNull { it.size } ?: 0
            for (i in 0 until longest) {
                lists.forEach { list ->
                    list.getOrNull(i)?.takeIf { it.idMeal.isNotBlank() }?.let { result.putIfAbsent(it.idMeal, it) }
                }
            }
            return result.values.toList()
        }

        // Keeps the number of requests small - each pantry ingredient is one search
        const val MAX_INGREDIENT_SEARCHES = 5

        /**
         * The search for "You can make...": the first few [ingredients] as "eggs, rice, spinach".
         * Blank if there are none.
         */
        fun ingredientListQuery(ingredients: List<String>): String =
            ingredients.map { it.trim() }.filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .take(MAX_INGREDIENT_SEARCHES)
                .joinToString(", ")

        /**
         * The ingredients in a comma-separated search like "eggs, rice", or null for an ordinary
         * search (no comma, or fewer than two ingredients once blanks are dropped).
         */
        fun parseIngredientList(query: String): List<String>? {
            if (',' !in query) return null
            val ingredients = query.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            return ingredients.takeIf { it.size >= 2 }
        }

        /**
         * Recipes appearing in the most of the per-ingredient result lists come first; ties keep
         * the order they were first seen (so the newest pantry items win).
         */
        fun rankByIngredientMatches(perIngredient: List<List<Meal>>, limit: Int): List<Meal> {
            val firstSeen = LinkedHashMap<String, Meal>()
            val matches = HashMap<String, Int>()
            perIngredient.forEach { meals ->
                meals.filter { it.idMeal.isNotBlank() }.distinctBy { it.idMeal }.forEach { meal ->
                    firstSeen.putIfAbsent(meal.idMeal, meal)
                    matches[meal.idMeal] = (matches[meal.idMeal] ?: 0) + 1
                }
            }
            return firstSeen.values.sortedByDescending { matches[it.idMeal] ?: 0 }.take(limit)
        }

        /**
         * Name matches first, then ingredient matches not already listed.
         * Drops entries without an id - they can't be favourited (it's the Room primary key).
         */
        fun mergeSearchResults(byName: List<Meal>, byIngredient: List<Meal>): List<Meal> =
            (byName + byIngredient)
                .filter { it.idMeal.isNotBlank() }
                .distinctBy { it.idMeal }
    }
}

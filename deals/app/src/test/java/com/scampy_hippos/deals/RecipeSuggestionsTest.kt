package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.database.FavoriteRecipeDao
import com.scampy_hippos.deals.data.model.FavoriteRecipeEntity
import com.scampy_hippos.deals.data.model.Meal
import com.scampy_hippos.deals.data.model.MealResponse
import com.scampy_hippos.deals.data.remote.MealApiService
import com.scampy_hippos.deals.data.repository.RecipeRepository
import com.scampy_hippos.deals.viewmodel.coverVM.RecipeSuggestionsViewModel.Companion.pickSuggestions
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.Mockito.mock
import java.io.IOException

/** The home screen's "You can make..." recipes. */
class RecipeSuggestionsTest {

    private fun meal(id: String) = Meal(rawId = id, rawTitle = "Recipe $id")

    /** TheMealDB's ingredient filter, answering from [byIngredient]; listed ingredients in [failing] act offline. */
    private class FakeMealApi(
        private val byIngredient: Map<String, List<Meal>> = emptyMap(),
        private val failing: Set<String> = emptySet(),
        private val randoms: List<Meal?> = emptyList()
    ) : MealApiService {
        val searched = mutableListOf<String>()
        private var randomIndex = 0

        override suspend fun searchRecipes(keyword: String) = MealResponse(null)

        override suspend fun filterByIngredient(ingredient: String): MealResponse {
            synchronized(searched) { searched += ingredient }
            if (ingredient in failing) throw IOException("offline")
            return MealResponse(byIngredient[ingredient])
        }

        override suspend fun lookupRecipe(mealId: String) = MealResponse(null)

        override suspend fun filterByCategory(category: String) = MealResponse(null)

        override suspend fun randomRecipe(): MealResponse {
            val next = synchronized(this) { randoms.getOrNull(randomIndex++) }
            return MealResponse(next?.let { listOf(it) })
        }
    }

    private fun repository(api: MealApiService) = RecipeRepository(mock(FavoriteRecipeDao::class.java), api)

    private fun ids(meals: List<Meal>) = meals.map { it.idMeal }

    // ------------------------------------------------------------------ ranking

    @Test
    fun recipesUsingMorePantryItemsComeFirst() {
        val ranked = RecipeRepository.rankByIngredientMatches(
            listOf(
                listOf(meal("a"), meal("b")),          // eggs
                listOf(meal("b"), meal("c")),          // spinach
                listOf(meal("b"), meal("c"), meal("d")) // cheese
            ),
            limit = 3
        )
        assertEquals(listOf("b", "c", "a"), ids(ranked))
    }

    @Test
    fun tiesKeepTheNewestPantryItemsRecipesFirst() {
        val ranked = RecipeRepository.rankByIngredientMatches(listOf(listOf(meal("x")), listOf(meal("y"))), limit = 2)
        assertEquals(listOf("x", "y"), ids(ranked))
    }

    @Test
    fun aRecipeListedTwiceForOneIngredientOnlyCountsOnce() {
        val ranked = RecipeRepository.rankByIngredientMatches(
            listOf(listOf(meal("a"), meal("a")), listOf(meal("b")), listOf(meal("b"))),
            limit = 2
        )
        assertEquals(listOf("b", "a"), ids(ranked))
    }

    // ------------------------------------------------------------------ searching the pantry

    @Test
    fun pantryNamesAreSearchedTheWayTheMealDbExpects() = runBlocking {
        val api = FakeMealApi()
        repository(api).recipesUsing(listOf("  Chicken Breast ", "EGGS", "eggs", ""), limit = 3)
        assertEquals(setOf("chicken_breast", "eggs"), api.searched.toSet())
        assertEquals(2, api.searched.size)
    }

    @Test
    fun onlyTheNewestFewIngredientsAreSearched() = runBlocking {
        val api = FakeMealApi()
        repository(api).recipesUsing((1..10).map { "item$it" }, limit = 3)
        assertEquals((1..RecipeRepository.MAX_INGREDIENT_SEARCHES).map { "item$it" }.toSet(), api.searched.toSet())
    }

    @Test
    fun aFailedSearchIsSkippedNotFatal() = runBlocking {
        val api = FakeMealApi(byIngredient = mapOf("rice" to listOf(meal("r"))), failing = setOf("eggs"))
        assertEquals(listOf("r"), ids(repository(api).recipesUsing(listOf("eggs", "rice"), limit = 3)))
    }

    @Test
    fun randomRecipesSkipRepeatsAndFailures() = runBlocking {
        val api = FakeMealApi(randoms = listOf(meal("1"), meal("1"), null, meal("2")))
        assertEquals(setOf("1", "2"), ids(repository(api).randomRecipes(4)).toSet())
    }

    // ------------------------------------------------------------------ filling the three windows

    private fun entity(id: String) = FavoriteRecipeEntity(
        mealId = id, title = id, thumbnail = "", category = "", area = "", instructions = "", ingredients = emptyList()
    )

    @Test
    fun pantryMatchesComeBeforeFavourites() {
        val picked = pickSuggestions(listOf(entity("p1")), listOf(entity("f1"), entity("f2"), entity("f3")))
        assertEquals(listOf("p1", "f1", "f2"), picked.map { it.mealId })
    }

    @Test
    fun aRecipeIsNeverShownTwice() {
        val picked = pickSuggestions(listOf(entity("a"), entity("b")), listOf(entity("b"), entity("c")))
        assertEquals(listOf("a", "b", "c"), picked.map { it.mealId })
    }

    @Test
    fun neverMoreThanThree() {
        val picked = pickSuggestions((1..5).map { entity("p$it") }, emptyList())
        assertEquals(3, picked.size)
    }
}
